package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val appIconCache = ConcurrentHashMap<String, ImageBitmap>()

@Volatile
private var cachedInstalledApps: List<InstalledAppInfo>? = null

@Volatile
private var cachedMusicApps: List<MusicAppOption>? = null

private const val CACHE_PREFS = "installed_apps_cache_v1"
private const val KEY_APPS_JSON = "apps_json"

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val iconBitmap: ImageBitmap?
) {
    val uniqueKey: String get() = "$packageName/$activityName"
}

/**
 * Loads installed launchable apps with in-memory AND disk metadata caching so the launcher
 * never rescans PackageManager on every screen open. Pass forceRefresh = true to rescan.
 */
suspend fun loadInstalledApps(
    context: Context,
    forceRefresh: Boolean = false
): List<InstalledAppInfo> {
    if (!forceRefresh) {
        cachedInstalledApps?.let { return it }
    }
    return withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
        if (!forceRefresh) {
            val savedRaw = prefs.getString(KEY_APPS_JSON, null)
            if (!savedRaw.isNullOrBlank()) {
                val restored = parseAppsFromJson(context, savedRaw)
                if (restored.isNotEmpty()) {
                    cachedInstalledApps = restored
                    return@withContext restored
                }
            }
        }

        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val seen = HashSet<String>()
        val turkishCollator = Collator.getInstance(Locale.forLanguageTag("tr-TR")).apply {
            strength = Collator.PRIMARY
        }

        val list = resolveInfos
            .mapNotNull { info ->
                val act = info.activityInfo ?: return@mapNotNull null
                val pkg = act.packageName ?: return@mapNotNull null
                val actName = act.name ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val key = "$pkg/$actName"
                if (!seen.add(key)) return@mapNotNull null

                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?: pkg
                val icon = appIconCache[pkg] ?: runCatching {
                    info.loadIcon(pm)?.toBitmap(width = 128, height = 128)?.asImageBitmap()
                }.getOrNull()?.also { appIconCache[pkg] = it }

                InstalledAppInfo(
                    label = label,
                    packageName = pkg,
                    activityName = actName,
                    iconBitmap = icon
                )
            }
            .sortedWith { a, b -> turkishCollator.compare(a.label, b.label) }

        cachedInstalledApps = list
        cachedMusicApps = null
        saveAppsToPrefs(prefs, list)
        list
    }
}

private fun saveAppsToPrefs(prefs: android.content.SharedPreferences, apps: List<InstalledAppInfo>) {
    runCatching {
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(JSONObject().apply {
                put("label", app.label)
                put("pkg", app.packageName)
                put("act", app.activityName)
            })
        }
        prefs.edit().putString(KEY_APPS_JSON, arr.toString()).apply()
    }
}

private fun parseAppsFromJson(context: Context, raw: String): List<InstalledAppInfo> = runCatching {
    val pm = context.packageManager
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val pkg = obj.optString("pkg").trim()
            val act = obj.optString("act").trim()
            val label = obj.optString("label").trim().ifBlank { pkg }
            if (pkg.isEmpty() || act.isEmpty()) continue
            val icon = appIconCache[pkg] ?: runCatching {
                pm.getApplicationIcon(pkg).toBitmap(width = 128, height = 128).asImageBitmap()
            }.getOrNull()?.also { appIconCache[pkg] = it }
            add(InstalledAppInfo(label = label, packageName = pkg, activityName = act, iconBitmap = icon))
        }
    }
}.getOrDefault(emptyList())

fun clearInstalledAppsCache(context: Context) {
    cachedInstalledApps = null
    cachedMusicApps = null
    appIconCache.clear()
    context.applicationContext.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
        .edit().clear().apply()
}

fun launchInstalledApp(context: Context, app: InstalledAppInfo): Boolean {
    val explicit = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setClassName(app.packageName, app.activityName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
    if (runCatching { context.startActivity(explicit) }.isSuccess) return true

    val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } ?: return false
    return runCatching { context.startActivity(fallback) }.isSuccess
}

data class MusicAppOption(
    val label: String,
    val packageName: String,
    val iconBitmap: ImageBitmap?,
    val isDetectedMusicApp: Boolean
)

private val knownMusicKeywords = listOf(
    "music", "spotify", "youtube", "ytmusic", "deezer", "soundcloud",
    "fizy", "muud", "poweramp", "vlc", "aimp", "tunein", "radio",
    "tidal", "apple", "audio", "podcast", "player", "media", "musicolet",
    "pulsar", "foobar", "blackplayer", "napster", "audiomack", "shazam"
)

suspend fun loadInstalledMusicApps(
    context: Context,
    forceRefresh: Boolean = false
): List<MusicAppOption> {
    if (!forceRefresh) {
        cachedMusicApps?.let { return it }
    }
    return withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val mediaIntent = Intent(Intent.ACTION_MEDIA_BUTTON)
        val mediaReceivers = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryBroadcastReceivers(mediaIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryBroadcastReceivers(mediaIntent, 0)
            }
        }.getOrDefault(emptyList())
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()

        val launcherApps = loadInstalledApps(context, forceRefresh = forceRefresh)
        val turkishCollator = Collator.getInstance(Locale.forLanguageTag("tr-TR")).apply {
            strength = Collator.PRIMARY
        }

        val seenPackages = HashSet<String>()
        val result = launcherApps
            .filter { it.packageName != selfPackage && seenPackages.add(it.packageName) }
            .map { app ->
                val lowerPkg = app.packageName.lowercase(Locale.ROOT)
                val lowerLabel = app.label.lowercase(Locale.ROOT)
                val isMusic = app.packageName in mediaReceivers ||
                    knownMusicKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }
                MusicAppOption(
                    label = app.label,
                    packageName = app.packageName,
                    iconBitmap = app.iconBitmap,
                    isDetectedMusicApp = isMusic
                )
            }
            .sortedWith { a, b ->
                when {
                    a.isDetectedMusicApp && !b.isDetectedMusicApp -> -1
                    !a.isDetectedMusicApp && b.isDetectedMusicApp -> 1
                    else -> turkishCollator.compare(a.label, b.label)
                }
            }
        cachedMusicApps = result
        result
    }
}

fun launchAppByPackage(context: Context, packageName: String): Boolean {
    if (packageName.isBlank()) return false
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } ?: return false
    return runCatching { context.startActivity(intent) }.isSuccess
}

suspend fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
    if (packageName.isBlank()) return null
    appIconCache[packageName]?.let { return it }
    return withContext(Dispatchers.IO) {
        val loaded = runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(width = 128, height = 128)
                .asImageBitmap()
        }.getOrNull()
        if (loaded != null) {
            appIconCache[packageName] = loaded
        }
        loaded
    }
}
