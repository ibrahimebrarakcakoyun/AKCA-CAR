package com.example.system

import android.content.Context
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class RoadSpeedLimitInfo(
    val limitKmh: Int,
    val roadLabel: String,
    val isFromLiveMap: Boolean,
    val isOfflineFallback: Boolean = false
)

/**
 * Fetches exact road-segment speed limits from OpenStreetMap Overpass API using geometry distance
 * and travel-direction matching so local Turkish limits (e.g., 82 km/h vs 80 km/h on adjacent
 * sections in Hatay) are preserved accurately. Caches high-resolution tiles persistently on disk
 * for seamless offline fallback when connectivity drops.
 */
object RoadSpeedLimitService {
    private const val PREFS_NAME = "akca_speed_limit_cache"
    private const val KEY_TILES = "tiles_v2"
    private const val MAX_PERSISTED_TILES = 600
    private const val TILE_SCALE = 2500.0 // ~44 m per tile cell for crisp segment transitions
    private const val MIN_QUERY_DISTANCE_M = 35f
    private const val MIN_QUERY_INTERVAL_MS = 6_000L

    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private val NON_DRIVABLE_HIGHWAYS = setOf(
        "footway", "path", "cycleway", "steps", "pedestrian",
        "service", "track", "construction", "proposed", "corridor", "bridleway"
    )

    private val tileCache = ConcurrentHashMap<String, RoadSpeedLimitInfo>()
    @Volatile
    private var lastQueryLat: Double? = null
    @Volatile
    private var lastQueryLon: Double? = null
    @Volatile
    private var lastQueryMs: Long = 0L
    @Volatile
    private var diskLoaded = false

    fun initPersistentCache(context: Context) {
        if (diskLoaded) return
        diskLoaded = true
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_TILES, null) ?: return
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("k")
                val limit = obj.optInt("l", 0)
                val label = obj.optString("r", "")
                if (key.isNotBlank() && limit in 20..160) {
                    tileCache[key] = RoadSpeedLimitInfo(
                        limitKmh = limit,
                        roadLabel = label,
                        isFromLiveMap = true,
                        isOfflineFallback = false
                    )
                }
            }
        }
    }

    private fun persistTileCache(context: Context) {
        runCatching {
            val entries = tileCache.entries.take(MAX_PERSISTED_TILES)
            val arr = JSONArray()
            entries.forEach { (k, v) ->
                arr.put(
                    JSONObject().apply {
                        put("k", k)
                        put("l", v.limitKmh)
                        put("r", v.roadLabel)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TILES, arr.toString())
                .apply()
        }
    }

    fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrElse {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@getOrElse false
            val active = cm.activeNetwork ?: return@getOrElse false
            val caps = cm.getNetworkCapabilities(active) ?: return@getOrElse false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun tileKey(lat: Double, lon: Double): String {
        val rLat = (lat * TILE_SCALE).roundToInt()
        val rLon = (lon * TILE_SCALE).roundToInt()
        return "$rLat:$rLon"
    }

    fun getCachedFor(lat: Double, lon: Double): RoadSpeedLimitInfo? = tileCache[tileKey(lat, lon)]

    suspend fun resolveSpeedLimit(
        context: Context,
        lat: Double,
        lon: Double,
        fallbackKmh: Int,
        bearingDegrees: Float? = null,
        forceRefresh: Boolean = false
    ): RoadSpeedLimitInfo? {
        initPersistentCache(context)
        val key = tileKey(lat, lon)
        val online = isNetworkAvailable(context)

        if (!online) {
            val cached = tileCache[key]
            return if (cached != null) {
                cached.copy(
                    roadLabel = cached.roadLabel.ifBlank { "ÖNBELLEK" },
                    isFromLiveMap = false,
                    isOfflineFallback = true
                )
            } else {
                RoadSpeedLimitInfo(
                    limitKmh = fallbackKmh,
                    roadLabel = "OFFLINE",
                    isFromLiveMap = false,
                    isOfflineFallback = true
                )
            }
        }

        if (!forceRefresh) {
            tileCache[key]?.let {
                return it.copy(isFromLiveMap = true, isOfflineFallback = false)
            }
        }

        val now = System.currentTimeMillis()
        val prevLat = lastQueryLat
        val prevLon = lastQueryLon
        if (!forceRefresh && prevLat != null && prevLon != null && now - lastQueryMs < MIN_QUERY_INTERVAL_MS) {
            val out = FloatArray(1)
            Location.distanceBetween(prevLat, prevLon, lat, lon, out)
            if (out[0] < MIN_QUERY_DISTANCE_M) return null
        }

        lastQueryLat = lat
        lastQueryLon = lon
        lastQueryMs = now

        val fetched = withContext(Dispatchers.IO) {
            val query = "[out:json][timeout:6];way(around:40,$lat,$lon)[\"highway\"];out tags geom 12;"
            val encoded = URLEncoder.encode(query, "UTF-8")

            for (endpoint in OVERPASS_ENDPOINTS) {
                val result = fetchFromEndpoint(endpoint, encoded, lat, lon, bearingDegrees)
                if (result != null) {
                    tileCache[key] = result
                    persistTileCache(context)
                    return@withContext result
                }
            }
            null
        }

        return fetched ?: tileCache[key]?.copy(
            isFromLiveMap = false,
            isOfflineFallback = true
        ) ?: RoadSpeedLimitInfo(
            limitKmh = fallbackKmh,
            roadLabel = "GPS HAZIR",
            isFromLiveMap = false,
            isOfflineFallback = true
        )
    }

    private data class WayCandidate(
        val effectiveDistM: Double,
        val rawDistM: Double,
        val hasExplicitLimit: Boolean,
        val info: RoadSpeedLimitInfo
    )

    private fun fetchFromEndpoint(
        endpoint: String,
        encodedQuery: String,
        lat: Double,
        lon: Double,
        bearingDegrees: Float?
    ): RoadSpeedLimitInfo? = runCatching {
        val url = URL("$endpoint?data=$encodedQuery")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 5500
            requestMethod = "GET"
            setRequestProperty("User-Agent", "AKCA-CAR-Launcher/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = JSONObject(body).optJSONArray("elements") ?: return@runCatching null
            if (elements.length() == 0) return@runCatching null

            val candidates = ArrayList<WayCandidate>(elements.length())
            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val tags = el.optJSONObject("tags") ?: continue
                val highway = tags.optString("highway", "")
                if (highway.isBlank() || highway in NON_DRIVABLE_HIGHWAYS) continue

                val geom = el.optJSONArray("geometry")
                val (rawDist, segBearing) = nearestSegmentInfo(lat, lon, geom)
                val diffDeg = if (bearingDegrees != null && segBearing != null) {
                    bearingDiffDeg(bearingDegrees, segBearing)
                } else null

                val oneway = tags.optString("oneway", "").lowercase()
                val isOnewayForward = oneway == "yes" || oneway == "1" || oneway == "true" ||
                    ((highway == "motorway" || highway == "motorway_link") && oneway != "no")
                val isOnewayReverse = oneway == "-1" || oneway == "reverse"

                // Strongly penalize the opposing carriageway on divided roads so 82/80 sides don't mix
                val dirPenalty = when {
                    diffDeg == null -> 0.0
                    isOnewayForward && diffDeg > 110f -> 35.0
                    isOnewayReverse && diffDeg < 70f -> 35.0
                    else -> 0.0
                }

                val isBackward = diffDeg != null && diffDeg > 90f
                val explicitLimit = extractExplicitMaxSpeed(tags, isBackward)
                val zoneLimit = extractTurkishZoneLimit(tags)
                val (defaultLimit, defaultLabel) = turkishDefaultForHighway(highway)

                val limit = explicitLimit ?: zoneLimit ?: defaultLimit
                val ref = tags.optString("ref", "").trim().take(12)
                val roadLabel = if (ref.isNotBlank() && ref.length <= 10) ref else defaultLabel

                candidates.add(
                    WayCandidate(
                        effectiveDistM = rawDist + dirPenalty,
                        rawDistM = rawDist,
                        hasExplicitLimit = explicitLimit != null,
                        info = RoadSpeedLimitInfo(
                            limitKmh = limit,
                            roadLabel = roadLabel,
                            isFromLiveMap = true,
                            isOfflineFallback = false
                        )
                    )
                )
            }

            if (candidates.isEmpty()) return@runCatching null
            candidates.sortBy { it.effectiveDistM }
            val closest = candidates.first()

            // If a road segment very close (within 8 m) has an explicit OSM maxspeed tag, prefer it
            val preferredExplicit = if (!closest.hasExplicitLimit) {
                candidates.firstOrNull {
                    it.hasExplicitLimit && it.effectiveDistM <= closest.effectiveDistM + 8.0
                }
            } else null

            (preferredExplicit ?: closest).info
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun extractExplicitMaxSpeed(tags: JSONObject, isBackward: Boolean): Int? {
        val dirKey = if (isBackward) "maxspeed:backward" else "maxspeed:forward"
        val order = listOf(
            "maxspeed:motorcar",
            "maxspeed:car",
            dirKey,
            "maxspeed"
        )
        for (k in order) {
            val parsed = parseMaxSpeed(tags.optString(k, ""))
            if (parsed != null) return parsed
        }
        return null
    }

    private fun extractTurkishZoneLimit(tags: JSONObject): Int? {
        val typeRaw = (tags.optString("maxspeed:type").ifBlank { tags.optString("source:maxspeed") })
            .trim()
            .uppercase()
        return when (typeRaw) {
            "TR:MOTORWAY" -> 130
            "TR:TRUNK" -> 110
            "TR:RURAL" -> 90
            "TR:URBAN" -> 50
            else -> null
        }
    }

    private fun nearestSegmentInfo(lat: Double, lon: Double, geom: JSONArray?): Pair<Double, Float?> {
        if (geom == null || geom.length() == 0) return 40.0 to null
        if (geom.length() == 1) {
            val pt = geom.optJSONObject(0) ?: return 40.0 to null
            val out = FloatArray(1)
            Location.distanceBetween(lat, lon, pt.optDouble("lat"), pt.optDouble("lon"), out)
            return out[0].toDouble() to null
        }
        var minDist = Double.MAX_VALUE
        var bestBearing: Float? = null
        for (j in 0 until geom.length() - 1) {
            val a = geom.optJSONObject(j) ?: continue
            val b = geom.optJSONObject(j + 1) ?: continue
            val aLat = a.optDouble("lat")
            val aLon = a.optDouble("lon")
            val bLat = b.optDouble("lat")
            val bLon = b.optDouble("lon")
            val d = pointToSegmentMeters(lat, lon, aLat, aLon, bLat, bLon)
            if (d < minDist) {
                minDist = d
                bestBearing = segmentBearingDeg(aLat, aLon, bLat, bLon)
            }
        }
        return if (minDist == Double.MAX_VALUE) 40.0 to null else minDist to bestBearing
    }

    private fun pointToSegmentMeters(
        lat: Double,
        lon: Double,
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val cosLat = cos(Math.toRadians(lat))
        val mPerDegLat = 111_132.0
        val mPerDegLon = 111_320.0 * cosLat
        val px = (lon - lon1) * mPerDegLon
        val py = (lat - lat1) * mPerDegLat
        val vx = (lon2 - lon1) * mPerDegLon
        val vy = (lat2 - lat1) * mPerDegLat
        val lenSq = vx * vx + vy * vy
        val t = if (lenSq < 1e-6) 0.0 else ((px * vx + py * vy) / lenSq).coerceIn(0.0, 1.0)
        val dx = px - t * vx
        val dy = py - t * vy
        return sqrt(dx * dx + dy * dy)
    }

    private fun segmentBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val midLatRad = Math.toRadians((lat1 + lat2) * 0.5)
        val dx = (lon2 - lon1) * cos(midLatRad)
        val dy = lat2 - lat1
        val deg = Math.toDegrees(atan2(dx, dy)).toFloat()
        return (deg + 360f) % 360f
    }

    private fun bearingDiffDeg(a: Float, b: Float): Float {
        val d = abs((a - b) % 360f)
        return if (d > 180f) 360f - d else d
    }

    private fun parseMaxSpeed(raw: String): Int? {
        val cleaned = raw.trim().uppercase()
        if (cleaned.isBlank()) return null
        val num = Regex("""\d{2,3}""").find(cleaned)?.value?.toIntOrNull() ?: return null
        val kmh = if (cleaned.contains("MPH")) (num * 1.60934f).roundToInt() else num
        return kmh.takeIf { it in 20..160 }
    }

    private fun turkishDefaultForHighway(highway: String): Pair<Int, String> = when (highway) {
        "motorway", "motorway_link" -> 130 to "OTOYOL"
        "trunk", "trunk_link" -> 110 to "BÖLÜNMÜŞ YOL"
        "primary", "primary_link" -> 90 to "DEVLET YOLU"
        "secondary", "secondary_link" -> 90 to "İL YOLU"
        "tertiary", "tertiary_link" -> 70 to "BAĞLANTI YOLU"
        "residential", "living_street", "unclassified" -> 50 to "ŞEHİR İÇİ"
        else -> 50 to "ŞEHİR İÇİ"
    }
}
