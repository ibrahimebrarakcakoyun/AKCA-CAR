package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.cockpitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "akcacar_cockpit_prefs"
)

class CockpitPreferencesRepository(private val context: Context) {

    private val updater = RemoteCatalogUpdater()

    private object Keys {
        val CONFIG_JSON = stringPreferencesKey("cockpit_config_json")
        val REMOTE_PRESETS_JSON = stringPreferencesKey("remote_presets_json")
        val CATALOG_VERSION = stringPreferencesKey("catalog_version")
        val CATALOG_LAST_CHECK = longPreferencesKey("catalog_last_check")
        val RECENT_NUMBERS_JSON = stringPreferencesKey("recent_numbers_json")
        val QUICK_NOTES_JSON = stringPreferencesKey("quick_notes_json")
    }

    val configFlow: Flow<CockpitConfig> = context.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.CONFIG_JSON]
        if (raw.isNullOrBlank()) CockpitConfig()
        else runCatching { CockpitConfig.fromJson(JSONObject(raw)) }.getOrElse { CockpitConfig() }
    }

    val remotePresetsFlow: Flow<List<ThemePreset>> = context.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.REMOTE_PRESETS_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { updater.parseRemotePresets(JSONArray(raw)) }.getOrElse { emptyList() }
    }

    val syncMetaFlow: Flow<CatalogSyncMeta> = context.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.REMOTE_PRESETS_JSON]
        val count = if (raw.isNullOrBlank()) 0 else runCatching { JSONArray(raw).length() }.getOrDefault(0)
        CatalogSyncMeta(
            version = prefs[Keys.CATALOG_VERSION] ?: "1.0.0",
            lastCheckedMillis = prefs[Keys.CATALOG_LAST_CHECK] ?: 0L,
            remotePresetCount = count
        )
    }

    val recentNumbersFlow: Flow<List<String>> = context.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_NUMBERS_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) add(arr.optString(i)) }
        }.getOrElse { emptyList() }
    }

    val quickNotesFlow: Flow<List<String>> = context.cockpitDataStore.data.map { prefs ->
        val raw = prefs[Keys.QUICK_NOTES_JSON] ?: return@map BuiltInCatalog.defaultQuickNotes
        runCatching {
            val arr = JSONArray(raw)
            buildList { for (i in 0 until arr.length()) add(arr.optString(i)) }
                .ifEmpty { BuiltInCatalog.defaultQuickNotes }
        }.getOrElse { BuiltInCatalog.defaultQuickNotes }
    }

    suspend fun saveConfig(config: CockpitConfig) {
        context.cockpitDataStore.edit { prefs ->
            prefs[Keys.CONFIG_JSON] = config.toJson().toString()
        }
    }

    suspend fun saveRecentNumbers(numbers: List<String>) {
        context.cockpitDataStore.edit { prefs ->
            prefs[Keys.RECENT_NUMBERS_JSON] = JSONArray(numbers.take(15)).toString()
        }
    }

    suspend fun saveQuickNotes(notes: List<String>) {
        context.cockpitDataStore.edit { prefs ->
            prefs[Keys.QUICK_NOTES_JSON] = JSONArray(notes.take(20)).toString()
        }
    }

    suspend fun saveRemoteCatalog(version: String, presets: List<ThemePreset>) {
        context.cockpitDataStore.edit { prefs ->
            prefs[Keys.CATALOG_VERSION] = version
            prefs[Keys.CATALOG_LAST_CHECK] = System.currentTimeMillis()
            if (presets.isNotEmpty()) {
                prefs[Keys.REMOTE_PRESETS_JSON] = updater.serializeRemotePresets(presets)
            }
        }
    }

    suspend fun touchLastChecked() {
        context.cockpitDataStore.edit { prefs ->
            prefs[Keys.CATALOG_LAST_CHECK] = System.currentTimeMillis()
        }
    }

    suspend fun resetAllConfig() {
        context.cockpitDataStore.edit { prefs ->
            prefs.remove(Keys.CONFIG_JSON)
        }
    }
}
