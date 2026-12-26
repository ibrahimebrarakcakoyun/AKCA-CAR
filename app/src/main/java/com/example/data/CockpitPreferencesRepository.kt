package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.ThemePreset
import com.example.system.LocalTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private val Context.cockpitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "akcacar_cockpit_prefs"
)

data class PersistedTripStats(
    val distanceMeters: Double = 0.0,
    val maxSpeedKmh: Float = 0f
)

data class PersistedSnapshot(
    val config: CockpitConfig,
    val remotePresets: List<ThemePreset>,
    val syncMeta: CatalogSyncMeta,
    val recentNumbers: List<String>,
    val quickNotes: List<String>,
    val tripStats: PersistedTripStats,
    val playlist: List<LocalTrack>,
    val revision: Long
)

/**
 * Multi-layer, power-loss-safe persistence tailored for Android car multimedia head units
 * (which frequently experience abrupt ACC power cuts and abrupt process kills on shutdown).
 *
 * Every configuration change is written atomically to:
 *  1) Primary SharedPreferences (`commit()` synchronous flush)
 *  2) Device-Protected Storage SharedPreferences (`commit()` — survives early boot pre-unlock)
 *  3) Atomic file mirror + `.bak` shadow file (`fsync()` + temp rename)
 *  4) Jetpack DataStore (kept in sync for reactive compatibility)
 *
 * On startup, the repository compares monotonic `revision` numbers across ALL mirrors,
 * recovers the newest valid copy even if one mirror is truncated/corrupt, and self-heals the rest.
 */
class CockpitPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    private val updater = RemoteCatalogUpdater()
    private val writeLock = Any()

    private val backupPrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(BACKUP_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val deviceProtectedPrefs: SharedPreferences? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                appContext.createDeviceProtectedStorageContext()
                    .getSharedPreferences(DP_BACKUP_PREFS_NAME, Context.MODE_PRIVATE)
            }.getOrNull()
        } else null
    }

    private val configFile: File by lazy { File(appContext.filesDir, CONFIG_FILE_NAME) }
    private val configBackupFile: File by lazy { File(appContext.filesDir, CONFIG_BACKUP_FILE_NAME) }

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("cockpit_config_json")
        val CONFIG_REVISION = longPreferencesKey("cockpit_config_revision")
        val REMOTE_PRESETS_JSON = stringPreferencesKey("remote_presets_json")
        val CATALOG_VERSION = stringPreferencesKey("catalog_version")
        val CATALOG_LAST_CHECK = longPreferencesKey("catalog_last_check")
        val RECENT_NUMBERS_JSON = stringPreferencesKey("recent_numbers_json")
        val QUICK_NOTES_JSON = stringPreferencesKey("quick_notes_json")
        val TRIP_STATS_JSON = stringPreferencesKey("trip_stats_json")
        val PLAYLIST_JSON = stringPreferencesKey("playlist_json")
    }

    private companion object {
        const val TAG = "CockpitPrefsRepo"
        const val BACKUP_PREFS_NAME = "akcacar_cockpit_backup"
        const val DP_BACKUP_PREFS_NAME = "akcacar_cockpit_dp_backup"
        const val CONFIG_FILE_NAME = "akcacar_config.json"
        const val CONFIG_BACKUP_FILE_NAME = "akcacar_config.bak"

        const val SP_CONFIG_JSON = "config_json"
        const val SP_CONFIG_REVISION = "config_revision"
        const val SP_REMOTE_PRESETS = "remote_presets_json"
        const val SP_CATALOG_VERSION = "catalog_version"
        const val SP_CATALOG_LAST_CHECK = "catalog_last_check"
        const val SP_RECENT_NUMBERS = "recent_numbers_json"
        const val SP_QUICK_NOTES = "quick_notes_json"
        const val SP_TRIP_STATS = "trip_stats_json"
        const val SP_PLAYLIST = "playlist_json"
    }

    val configFlow: Flow<CockpitConfig> = appContext.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.CONFIG_JSON]
        parseConfig(raw) ?: loadConfigSync().first
    }

    val remotePresetsFlow: Flow<List<ThemePreset>> = appContext.cockpitDataStore.data.map { prefs ->
        parseRemotePresets(prefs[Keys.REMOTE_PRESETS_JSON]) ?: loadRemotePresetsSync()
    }

    val syncMetaFlow: Flow<CatalogSyncMeta> = appContext.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.REMOTE_PRESETS_JSON]
        val count = if (raw.isNullOrBlank()) 0 else runCatching { JSONArray(raw).length() }.getOrDefault(0)
        CatalogSyncMeta(
            version = prefs[Keys.CATALOG_VERSION] ?: backupPrefs.getString(SP_CATALOG_VERSION, "1.0.0") ?: "1.0.0",
            lastCheckedMillis = prefs[Keys.CATALOG_LAST_CHECK] ?: backupPrefs.getLong(SP_CATALOG_LAST_CHECK, 0L),
            remotePresetCount = if (count > 0) count else loadRemotePresetsSync().size
        )
    }

    val recentNumbersFlow: Flow<List<String>> = appContext.cockpitDataStore.data.map { prefs ->
        parseStringList(prefs[Keys.RECENT_NUMBERS_JSON]) ?: loadRecentNumbersSync()
    }

    val quickNotesFlow: Flow<List<String>> = appContext.cockpitDataStore.data.map { prefs ->
        parseStringList(prefs[Keys.QUICK_NOTES_JSON])?.ifEmpty { BuiltInCatalog.defaultQuickNotes }
            ?: loadQuickNotesSync()
    }

    /**
     * Loads the newest valid snapshot immediately from synchronous backups so cold boot
     * displays the user's exact theme, dock, and settings on the very first frame.
     */
    fun loadSnapshotSync(): PersistedSnapshot {
        val (config, revision) = loadConfigSync()
        val remotePresets = loadRemotePresetsSync()
        val syncMeta = CatalogSyncMeta(
            version = readStringMirror(SP_CATALOG_VERSION) ?: "1.0.0",
            lastCheckedMillis = readLongMirror(SP_CATALOG_LAST_CHECK),
            remotePresetCount = remotePresets.size
        )
        return PersistedSnapshot(
            config = config,
            remotePresets = remotePresets,
            syncMeta = syncMeta,
            recentNumbers = loadRecentNumbersSync(),
            quickNotes = loadQuickNotesSync(),
            tripStats = loadTripStatsSync(),
            playlist = loadPlaylistSync(),
            revision = revision
        )
    }

    /**
     * Reconciles all synchronous mirrors with DataStore after startup and self-heals any stale
     * or corrupted mirror (e.g. after a sudden power cut during a write).
     */
    suspend fun reconcileAndLoadSnapshot(): PersistedSnapshot {
        val syncSnap = loadSnapshotSync()
        val dsPrefs = runCatching { appContext.cockpitDataStore.data.first() }.getOrNull()

        val dsConfigRaw = dsPrefs?.get(Keys.CONFIG_JSON)
        val dsRevision = dsPrefs?.get(Keys.CONFIG_REVISION) ?: if (!dsConfigRaw.isNullOrBlank()) 1L else 0L
        val dsConfig = parseConfig(dsConfigRaw)

        val winningConfig: CockpitConfig
        val winningRevision: Long
        if (dsConfig != null && dsRevision > syncSnap.revision) {
            winningConfig = dsConfig
            winningRevision = dsRevision
            writeConfigMirrorsLocked(winningConfig.toJson().toString(), winningRevision)
        } else {
            winningConfig = syncSnap.config
            winningRevision = syncSnap.revision
            if (winningRevision > 0L && (dsConfig == null || dsRevision < winningRevision)) {
                runCatching {
                    appContext.cockpitDataStore.edit { prefs ->
                        prefs[Keys.CONFIG_JSON] = winningConfig.toJson().toString()
                        prefs[Keys.CONFIG_REVISION] = winningRevision
                    }
                }
            }
        }

        val remotePresets = parseRemotePresets(dsPrefs?.get(Keys.REMOTE_PRESETS_JSON))
            ?.takeIf { it.isNotEmpty() }
            ?: syncSnap.remotePresets
        if (remotePresets.isNotEmpty() && syncSnap.remotePresets.isEmpty()) {
            writeMirrorString(SP_REMOTE_PRESETS, updater.serializeRemotePresets(remotePresets))
        }

        val recentNumbers = parseStringList(dsPrefs?.get(Keys.RECENT_NUMBERS_JSON))
            ?.takeIf { it.isNotEmpty() }
            ?: syncSnap.recentNumbers
        if (recentNumbers.isNotEmpty() && syncSnap.recentNumbers.isEmpty()) {
            writeMirrorString(SP_RECENT_NUMBERS, JSONArray(recentNumbers.take(15)).toString())
        }

        val quickNotes = parseStringList(dsPrefs?.get(Keys.QUICK_NOTES_JSON))
            ?.takeIf { it.isNotEmpty() }
            ?: syncSnap.quickNotes

        val tripStats = parseTripStats(dsPrefs?.get(Keys.TRIP_STATS_JSON))
            ?.let { dsTrip ->
                PersistedTripStats(
                    distanceMeters = maxOf(dsTrip.distanceMeters, syncSnap.tripStats.distanceMeters),
                    maxSpeedKmh = maxOf(dsTrip.maxSpeedKmh, syncSnap.tripStats.maxSpeedKmh)
                )
            } ?: syncSnap.tripStats

        val playlist = parsePlaylist(dsPrefs?.get(Keys.PLAYLIST_JSON))
            ?.takeIf { it.isNotEmpty() }
            ?: syncSnap.playlist

        val dsVersion = dsPrefs?.get(Keys.CATALOG_VERSION)
        val dsLastCheck = dsPrefs?.get(Keys.CATALOG_LAST_CHECK) ?: 0L
        val syncMeta = CatalogSyncMeta(
            version = dsVersion?.ifBlank { null } ?: syncSnap.syncMeta.version,
            lastCheckedMillis = maxOf(dsLastCheck, syncSnap.syncMeta.lastCheckedMillis),
            remotePresetCount = remotePresets.size
        )

        return PersistedSnapshot(
            config = winningConfig,
            remotePresets = remotePresets,
            syncMeta = syncMeta,
            recentNumbers = recentNumbers,
            quickNotes = quickNotes,
            tripStats = tripStats,
            playlist = playlist,
            revision = winningRevision
        )
    }

    /**
     * Synchronously commits the full config to all durable local mirrors before returning.
     * Safe to invoke from `onPause()` / `onStop()` or `Dispatchers.IO`.
     */
    fun saveConfigSync(config: CockpitConfig): Long {
        val json = config.toJson().toString()
        synchronized(writeLock) {
            val nextRev = maxOf(
                backupPrefs.getLong(SP_CONFIG_REVISION, 0L),
                deviceProtectedPrefs?.getLong(SP_CONFIG_REVISION, 0L) ?: 0L,
                readFileEnvelope(configFile)?.first ?: 0L,
                readFileEnvelope(configBackupFile)?.first ?: 0L
            ) + 1L
            writeConfigMirrorsLocked(json, nextRev)
            return nextRev
        }
    }

    suspend fun saveConfig(config: CockpitConfig) {
        val rev = saveConfigSync(config)
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.CONFIG_JSON] = config.toJson().toString()
                prefs[Keys.CONFIG_REVISION] = rev
            }
        }.onFailure {
            Log.w(TAG, "DataStore config write failed (mirrors remain intact): ${it.message}")
        }
    }

    fun saveTripStatsSync(distanceMeters: Double, maxSpeedKmh: Float) {
        val payload = JSONObject().apply {
            put("distanceMeters", distanceMeters.coerceAtLeast(0.0))
            put("maxSpeedKmh", maxSpeedKmh.coerceAtLeast(0f).toDouble())
        }.toString()
        writeMirrorString(SP_TRIP_STATS, payload)
    }

    suspend fun saveTripStats(distanceMeters: Double, maxSpeedKmh: Float) {
        saveTripStatsSync(distanceMeters, maxSpeedKmh)
        val payload = JSONObject().apply {
            put("distanceMeters", distanceMeters.coerceAtLeast(0.0))
            put("maxSpeedKmh", maxSpeedKmh.coerceAtLeast(0f).toDouble())
        }.toString()
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.TRIP_STATS_JSON] = payload
            }
        }
    }

    fun savePlaylistSync(playlist: List<LocalTrack>) {
        val arr = JSONArray()
        playlist.take(200).forEach { track ->
            arr.put(
                JSONObject().apply {
                    put("uri", track.uriString)
                    put("title", track.title)
                }
            )
        }
        writeMirrorString(SP_PLAYLIST, arr.toString())
    }

    suspend fun savePlaylist(playlist: List<LocalTrack>) {
        savePlaylistSync(playlist)
        val arr = JSONArray()
        playlist.take(200).forEach { track ->
            arr.put(
                JSONObject().apply {
                    put("uri", track.uriString)
                    put("title", track.title)
                }
            )
        }
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.PLAYLIST_JSON] = arr.toString()
            }
        }
    }

    fun saveRecentNumbersSync(numbers: List<String>) {
        writeMirrorString(SP_RECENT_NUMBERS, JSONArray(numbers.take(15)).toString())
    }

    suspend fun saveRecentNumbers(numbers: List<String>) {
        saveRecentNumbersSync(numbers)
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.RECENT_NUMBERS_JSON] = JSONArray(numbers.take(15)).toString()
            }
        }
    }

    fun saveQuickNotesSync(notes: List<String>) {
        writeMirrorString(SP_QUICK_NOTES, JSONArray(notes.take(20)).toString())
    }

    suspend fun saveQuickNotes(notes: List<String>) {
        saveQuickNotesSync(notes)
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.QUICK_NOTES_JSON] = JSONArray(notes.take(20)).toString()
            }
        }
    }

    suspend fun saveRemoteCatalog(version: String, presets: List<ThemePreset>) {
        val now = System.currentTimeMillis()
        val serialized = if (presets.isNotEmpty()) updater.serializeRemotePresets(presets) else null
        synchronized(writeLock) {
            backupPrefs.edit().apply {
                putString(SP_CATALOG_VERSION, version)
                putLong(SP_CATALOG_LAST_CHECK, now)
                if (serialized != null) putString(SP_REMOTE_PRESETS, serialized)
            }.commit()
            deviceProtectedPrefs?.edit()?.apply {
                putString(SP_CATALOG_VERSION, version)
                putLong(SP_CATALOG_LAST_CHECK, now)
                if (serialized != null) putString(SP_REMOTE_PRESETS, serialized)
            }?.commit()
        }
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.CATALOG_VERSION] = version
                prefs[Keys.CATALOG_LAST_CHECK] = now
                if (serialized != null) {
                    prefs[Keys.REMOTE_PRESETS_JSON] = serialized
                }
            }
        }
    }

    suspend fun touchLastChecked() {
        val now = System.currentTimeMillis()
        synchronized(writeLock) {
            backupPrefs.edit().putLong(SP_CATALOG_LAST_CHECK, now).commit()
            deviceProtectedPrefs?.edit()?.putLong(SP_CATALOG_LAST_CHECK, now)?.commit()
        }
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs[Keys.CATALOG_LAST_CHECK] = now
            }
        }
    }

    suspend fun resetAllConfig() {
        synchronized(writeLock) {
            backupPrefs.edit()
                .remove(SP_CONFIG_JSON)
                .remove(SP_CONFIG_REVISION)
                .commit()
            deviceProtectedPrefs?.edit()
                ?.remove(SP_CONFIG_JSON)
                ?.remove(SP_CONFIG_REVISION)
                ?.commit()
            runCatching { if (configFile.exists()) configFile.delete() }
            runCatching { if (configBackupFile.exists()) configBackupFile.delete() }
        }
        runCatching {
            appContext.cockpitDataStore.edit { prefs ->
                prefs.remove(Keys.CONFIG_JSON)
                prefs.remove(Keys.CONFIG_REVISION)
            }
        }
    }

    // ---- Internal mirror helpers ----

    private fun writeConfigMirrorsLocked(configJson: String, revision: Long) {
        // 1) Primary SharedPreferences (sync commit)
        runCatching {
            backupPrefs.edit()
                .putString(SP_CONFIG_JSON, configJson)
                .putLong(SP_CONFIG_REVISION, revision)
                .commit()
        }
        // 2) Device-protected SharedPreferences (sync commit for early boot)
        runCatching {
            deviceProtectedPrefs?.edit()
                ?.putString(SP_CONFIG_JSON, configJson)
                ?.putLong(SP_CONFIG_REVISION, revision)
                ?.commit()
        }
        // 3) Atomic JSON file + `.bak` shadow file with fsync
        val envelope = JSONObject().apply {
            put("revision", revision)
            put("savedAtMs", System.currentTimeMillis())
            put("config", JSONObject(configJson))
        }.toString()
        writeAtomicFile(configFile, configBackupFile, envelope)
    }

    private fun writeAtomicFile(target: File, backup: File, content: String) {
        runCatching {
            val parent = target.parentFile ?: return
            if (!parent.exists()) parent.mkdirs()
            val temp = File(parent, "${target.name}.tmp")
            FileOutputStream(temp).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (target.exists() && target.length() > 8L) {
                runCatching {
                    if (backup.exists()) backup.delete()
                    target.copyTo(backup, overwrite = true)
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }.onFailure {
            Log.w(TAG, "Atomic config mirror write failed: ${it.message}")
        }
    }

    private fun writeMirrorString(key: String, value: String) {
        synchronized(writeLock) {
            runCatching { backupPrefs.edit().putString(key, value).commit() }
            runCatching { deviceProtectedPrefs?.edit()?.putString(key, value)?.commit() }
        }
    }

    private fun readStringMirror(key: String): String? {
        return backupPrefs.getString(key, null)?.takeIf { it.isNotBlank() }
            ?: deviceProtectedPrefs?.getString(key, null)?.takeIf { it.isNotBlank() }
    }

    private fun readLongMirror(key: String): Long {
        return maxOf(
            backupPrefs.getLong(key, 0L),
            deviceProtectedPrefs?.getLong(key, 0L) ?: 0L
        )
    }

    private fun loadConfigSync(): Pair<CockpitConfig, Long> {
        val candidates = mutableListOf<Pair<Long, CockpitConfig>>()

        readPrefsCandidate(backupPrefs)?.let { candidates.add(it) }
        deviceProtectedPrefs?.let { dp -> readPrefsCandidate(dp)?.let { candidates.add(it) } }
        readFileEnvelope(configFile)?.let { candidates.add(it) }
        readFileEnvelope(configBackupFile)?.let { candidates.add(it) }

        val best = candidates.maxByOrNull { it.first }
        if (best != null) {
            return best.second to best.first
        }
        return CockpitConfig() to 0L
    }

    private fun readPrefsCandidate(prefs: SharedPreferences): Pair<Long, CockpitConfig>? {
        val raw = prefs.getString(SP_CONFIG_JSON, null) ?: return null
        val cfg = parseConfig(raw) ?: return null
        val rev = prefs.getLong(SP_CONFIG_REVISION, 1L).coerceAtLeast(1L)
        return rev to cfg
    }

    private fun readFileEnvelope(file: File): Pair<Long, CockpitConfig>? = runCatching {
        if (!file.exists() || file.length() < 8L) return null
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val rev = root.optLong("revision", 1L).coerceAtLeast(1L)
        val cfgObj = root.optJSONObject("config") ?: root
        val cfg = CockpitConfig.fromJson(cfgObj)
        rev to cfg
    }.getOrNull()

    private fun loadRemotePresetsSync(): List<ThemePreset> =
        parseRemotePresets(readStringMirror(SP_REMOTE_PRESETS)) ?: emptyList()

    private fun loadRecentNumbersSync(): List<String> =
        parseStringList(readStringMirror(SP_RECENT_NUMBERS)) ?: emptyList()

    private fun loadQuickNotesSync(): List<String> =
        parseStringList(readStringMirror(SP_QUICK_NOTES))?.ifEmpty { BuiltInCatalog.defaultQuickNotes }
            ?: BuiltInCatalog.defaultQuickNotes

    private fun loadTripStatsSync(): PersistedTripStats =
        parseTripStats(readStringMirror(SP_TRIP_STATS)) ?: PersistedTripStats()

    private fun loadPlaylistSync(): List<LocalTrack> =
        parsePlaylist(readStringMirror(SP_PLAYLIST)) ?: emptyList()

    private fun parseConfig(raw: String?): CockpitConfig? {
        if (raw.isNullOrBlank()) return null
        return runCatching { CockpitConfig.fromJson(JSONObject(raw)) }.getOrNull()
    }

    private fun parseRemotePresets(raw: String?): List<ThemePreset>? {
        if (raw.isNullOrBlank()) return null
        return runCatching { updater.parseRemotePresets(JSONArray(raw)) }.getOrNull()
    }

    private fun parseStringList(raw: String?): List<String>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrNull()
    }

    private fun parseTripStats(raw: String?): PersistedTripStats? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            PersistedTripStats(
                distanceMeters = obj.optDouble("distanceMeters", 0.0).coerceAtLeast(0.0),
                maxSpeedKmh = obj.optDouble("maxSpeedKmh", 0.0).toFloat().coerceAtLeast(0f)
            )
        }.getOrNull()
    }

    private fun parsePlaylist(raw: String?): List<LocalTrack>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri", "")
                    val title = obj.optString("title", "")
                    if (uri.isNotBlank()) add(LocalTrack(uri, title.ifBlank { "Ses Dosyası" }))
                }
            }
        }.getOrNull()
    }
}
