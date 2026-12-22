package com.example.data

import com.example.BuildConfig
import com.example.model.BuiltInCatalog
import com.example.model.CockpitFont
import com.example.model.GaugeStyle
import com.example.model.IconShapeStyle
import com.example.model.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class CatalogSyncMeta(
    val version: String = "1.0.0",
    val lastCheckedMillis: Long = 0L,
    val remotePresetCount: Int = 0
)

sealed interface CatalogUpdateResult {
    data class Updated(val version: String, val presets: List<ThemePreset>) : CatalogUpdateResult
    data class UpToDate(val version: String) : CatalogUpdateResult
    data object LocalOnly : CatalogUpdateResult
    data class Failed(val message: String) : CatalogUpdateResult
}

/**
 * Fetches pure declarative JSON theme catalog updates from a private HTTPS endpoint
 * configured via BuildConfig secrets. No executable code or APK binaries are ever downloaded,
 * and no hosting provider details are surfaced anywhere in the UI.
 */
class RemoteCatalogUpdater {

    suspend fun checkForUpdates(currentVersion: String): CatalogUpdateResult =
        withContext(Dispatchers.IO) {
            val endpoint = BuildConfig.CONTENT_MANIFEST_URL.trim()
            if (endpoint.isEmpty() || !endpoint.startsWith("https://")) {
                return@withContext CatalogUpdateResult.LocalOnly
            }

            var connection: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Accept", "application/json")
                    val auth = BuildConfig.CONTENT_MANIFEST_AUTH.trim()
                    if (auth.isNotEmpty() && auth != "UNCONFIGURED") {
                        setRequestProperty("Authorization", "Bearer $auth")
                    }
                }

                val status = connection.responseCode
                if (status !in 200..299) {
                    return@withContext CatalogUpdateResult.Failed("Sunucu bağlantısına şu an ulaşılamıyor")
                }

                val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8))
                    .use { it.readText() }

                val root = JSONObject(body)
                val version = root.optString("version", currentVersion).take(16)
                val presetArray = root.optJSONArray("themes") ?: JSONArray()
                val parsed = parseRemotePresets(presetArray)

                if (version == currentVersion && parsed.isEmpty()) {
                    CatalogUpdateResult.UpToDate(version)
                } else {
                    CatalogUpdateResult.Updated(version = version, presets = parsed)
                }
            } catch (_: Exception) {
                CatalogUpdateResult.Failed("Sunucu bağlantısı kurulamadı, yerel temalar kullanılıyor")
            } finally {
                connection?.disconnect()
            }
        }

    fun parseRemotePresets(array: JSONArray): List<ThemePreset> {
        val result = mutableListOf<ThemePreset>()
        for (i in 0 until array.length().coerceAtMost(24)) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id", "").trim()
            val name = item.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            if (!id.matches(Regex("^[a-z0-9_\\-]{2,32}$"))) continue

            val primaryHex = parseColorHex(item.optString("primary", "#38BDF8"), 0xFF38BDF8)
            val secondaryHex = parseColorHex(item.optString("secondary", "#818CF8"), 0xFF818CF8)
            val bgHex = parseColorHex(item.optString("background", "#0A0E17"), 0xFF0A0E17)
            val surfaceHex = parseColorHex(item.optString("surface", "#121A2A"), 0xFF121A2A)

            val wallpaperRaw = item.optString("wallpaper", BuiltInCatalog.WALLPAPER_NONE)
            val safeWallpaper = if (BuiltInCatalog.wallpapers.any { it.id == wallpaperRaw }) {
                wallpaperRaw
            } else {
                BuiltInCatalog.WALLPAPER_NONE
            }

            result.add(
                ThemePreset(
                    id = "ext_$id",
                    name = name.take(28),
                    subtitle = item.optString("subtitle", "Çevrimiçi tema paketi").take(48),
                    isLight = item.optBoolean("isLight", false),
                    primaryHex = primaryHex,
                    secondaryHex = secondaryHex,
                    backgroundHex = bgHex,
                    surfaceHex = surfaceHex,
                    wallpaperId = safeWallpaper,
                    defaultGauge = GaugeStyle.entries.firstOrNull {
                        it.name == item.optString("gauge")
                    } ?: GaugeStyle.SPORT_ARC,
                    defaultFont = CockpitFont.entries.firstOrNull {
                        it.name == item.optString("font")
                    } ?: CockpitFont.CHAKRA_PETCH,
                    defaultIconShape = IconShapeStyle.entries.firstOrNull {
                        it.name == item.optString("iconShape")
                    } ?: IconShapeStyle.SQUIRCLE,
                    defaultCornerRadius = item.optInt("cornerRadius", 20).coerceIn(4, 32),
                    defaultGlow = item.optDouble("glow", 0.45).toFloat().coerceIn(0f, 1f),
                    defaultCardOpacity = item.optDouble("cardOpacity", 0.78).toFloat().coerceIn(0.35f, 1f)
                )
            )
        }
        return result
    }

    fun serializeRemotePresets(presets: List<ThemePreset>): String {
        val arr = JSONArray()
        presets.forEach { preset ->
            arr.put(
                JSONObject().apply {
                    put("id", preset.id.removePrefix("ext_"))
                    put("name", preset.name)
                    put("subtitle", preset.subtitle)
                    put("isLight", preset.isLight)
                    put("primary", String.format("#%06X", (0xFFFFFF and preset.primaryHex.toInt())))
                    put("secondary", String.format("#%06X", (0xFFFFFF and preset.secondaryHex.toInt())))
                    put("background", String.format("#%06X", (0xFFFFFF and preset.backgroundHex.toInt())))
                    put("surface", String.format("#%06X", (0xFFFFFF and preset.surfaceHex.toInt())))
                    put("wallpaper", preset.wallpaperId)
                    put("gauge", preset.defaultGauge.name)
                    put("font", preset.defaultFont.name)
                    put("iconShape", preset.defaultIconShape.name)
                    put("cornerRadius", preset.defaultCornerRadius)
                    put("glow", preset.defaultGlow.toDouble())
                    put("cardOpacity", preset.defaultCardOpacity.toDouble())
                }
            )
        }
        return arr.toString()
    }

    private fun parseColorHex(raw: String, fallback: Long): Long = runCatching {
        val clean = raw.trim().removePrefix("#")
        when (clean.length) {
            6 -> ("FF$clean").toLong(16)
            8 -> clean.toLong(16)
            else -> fallback
        }
    }.getOrDefault(fallback)
}
