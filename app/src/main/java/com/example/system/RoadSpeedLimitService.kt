package com.example.system

import android.content.Context
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.model.RoadContextMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class RoadSpeedLimitInfo(
    val limitKmh: Int,
    val roadLabel: String,
    val isFromLiveMap: Boolean,
    val isOfflineFallback: Boolean = false,
    val isUrban: Boolean = false,
    val isExplicitSign: Boolean = false,
    val countryCode: String = ""
)

/**
 * Worldwide fast-response road speed limit resolver.
 * - Uses a fast single-statement OpenStreetMap Overpass query across 4 mirror endpoints to avoid
 *   HTTP 429/504 timeouts, keeping a 95 m road polyline pool in RAM for < 1 ms turn switching.
 * - Automatically falls back to OSM Nominatim reverse geocoding (~200 ms) if Overpass mirrors
 *   are temporarily slow or rate-limiting, so an online device never falsely falls back to OFFLINE.
 * - Only reports OFFLINE when the device genuinely has no internet connection.
 */
object RoadSpeedLimitService {
    private const val TAG = "RoadSpeedLimit"
    private const val PREFS_NAME = "akca_speed_limit_cache"
    private const val KEY_TILES = "tiles_v4"
    private const val MAX_PERSISTED_TILES = 800
    private const val TILE_SCALE = 5500.0 // ~20 m per tile cell
    private const val MIN_QUERY_DISTANCE_M = 35f
    private const val MIN_QUERY_INTERVAL_MS = 5_000L
    private const val TURN_QUERY_COOLDOWN_MS = 4_000L
    private const val RETRY_AFTER_FAIL_MS = 4_500L
    private const val TURN_ANGLE_TRIGGER_DEG = 28f
    private const val LOCAL_WAY_POOL_RADIUS_M = 85f
    private const val LOCAL_POOL_REFRESH_AT_M = 48f
    private const val LOCAL_MATCH_MAX_DIST_M = 30.0
    private const val USER_AGENT = "AkcaCarLauncher/1.0 (https://akcacar.app; android)"

    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://lz4.overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private val NON_DRIVABLE_HIGHWAYS = setOf(
        "footway", "path", "cycleway", "steps", "pedestrian",
        "track", "construction", "proposed", "corridor", "bridleway"
    )

    private val URBAN_NAME_KEYWORDS = listOf(
        "bulvar", "blv", "cadde", "cad.", "cd.", "sokak", "sokağ", "sk.", "meydan",
        "mahalle", "mah.", "street", " st", "avenue", "ave.", "boulevard", "strasse",
        "straße", "str.", "rue ", "via ", "viale", "corso", "calle", "avenida", "av. "
    )

    private data class CountrySpeedProfile(
        val code: String,
        val urbanNormal: Int,
        val urbanDivided: Int,
        val ruralSingle: Int,
        val ruralDivided: Int,
        val trunk: Int,
        val motorway: Int,
        val livingStreet: Int = 20
    )

    private data class CountryBox(
        val minLat: Double,
        val maxLat: Double,
        val minLon: Double,
        val maxLon: Double,
        val profile: CountrySpeedProfile
    )

    private val GLOBAL_PROFILE = CountrySpeedProfile("INTL", 50, 70, 90, 100, 110, 120, 20)

    private val COUNTRY_BOXES = listOf(
        CountryBox(50.75, 53.56, 3.35, 7.23, CountrySpeedProfile("NL", 50, 70, 80, 100, 100, 100, 15)),
        CountryBox(49.49, 51.51, 2.54, 6.41, CountrySpeedProfile("BE", 50, 70, 70, 90, 120, 120, 20)),
        CountryBox(45.81, 47.81, 5.95, 10.50, CountrySpeedProfile("CH", 50, 60, 80, 100, 100, 120, 20)),
        CountryBox(46.37, 49.02, 9.53, 17.17, CountrySpeedProfile("AT", 50, 70, 100, 100, 100, 130, 20)),
        CountryBox(54.55, 57.76, 8.07, 12.70, CountrySpeedProfile("DK", 50, 70, 80, 90, 90, 130, 15)),
        CountryBox(34.80, 41.75, 19.37, 28.25, CountrySpeedProfile("GR", 50, 70, 90, 110, 110, 130, 20)),
        CountryBox(41.23, 44.22, 22.35, 28.61, CountrySpeedProfile("BG", 50, 70, 90, 100, 120, 140, 20)),
        CountryBox(43.61, 48.27, 20.26, 29.72, CountrySpeedProfile("RO", 50, 70, 90, 100, 100, 130, 20)),
        CountryBox(35.80, 42.15, 25.60, 44.85, CountrySpeedProfile("TR", 50, 82, 90, 110, 110, 130, 20)),
        CountryBox(47.27, 55.06, 5.86, 15.05, CountrySpeedProfile("DE", 50, 70, 100, 100, 120, 130, 10)),
        CountryBox(41.33, 51.09, -5.14, 9.56, CountrySpeedProfile("FR", 50, 70, 80, 110, 110, 130, 20)),
        CountryBox(49.85, 60.86, -8.65, 1.77, CountrySpeedProfile("GB", 48, 64, 96, 112, 112, 112, 16)),
        CountryBox(35.49, 47.09, 6.62, 18.52, CountrySpeedProfile("IT", 50, 70, 90, 110, 110, 130, 20)),
        CountryBox(36.00, 43.79, -9.30, 3.33, CountrySpeedProfile("ES", 50, 70, 90, 100, 100, 120, 20)),
        CountryBox(49.00, 54.84, 14.12, 24.15, CountrySpeedProfile("PL", 50, 70, 90, 100, 120, 140, 20)),
        CountryBox(55.33, 69.06, 10.96, 24.17, CountrySpeedProfile("SE", 50, 70, 70, 100, 100, 120, 10)),
        CountryBox(57.95, 71.19, 4.65, 31.08, CountrySpeedProfile("NO", 50, 70, 80, 90, 100, 110, 10)),
        CountryBox(59.80, 70.09, 20.55, 31.59, CountrySpeedProfile("FI", 50, 70, 80, 100, 100, 120, 20)),
        CountryBox(44.38, 52.38, 22.13, 40.23, CountrySpeedProfile("UA", 50, 70, 90, 110, 110, 130, 20)),
        CountryBox(22.63, 26.08, 51.58, 56.38, CountrySpeedProfile("AE", 60, 80, 100, 120, 120, 140, 20)),
        CountryBox(16.37, 32.16, 34.57, 55.67, CountrySpeedProfile("SA", 50, 80, 100, 120, 120, 140, 20)),
        CountryBox(24.00, 45.55, 122.93, 145.82, CountrySpeedProfile("JP", 40, 60, 60, 80, 80, 100, 20)),
        CountryBox(41.18, 81.86, 27.30, 180.0, CountrySpeedProfile("RU", 60, 80, 90, 110, 110, 110, 20)),
        CountryBox(14.53, 32.72, -118.40, -86.71, CountrySpeedProfile("MX", 50, 70, 90, 110, 110, 110, 20)),
        CountryBox(-33.75, 5.27, -73.98, -34.79, CountrySpeedProfile("BR", 50, 70, 80, 100, 100, 110, 20)),
        CountryBox(24.39, 49.38, -125.00, -66.93, CountrySpeedProfile("US", 40, 72, 88, 105, 105, 112, 24)),
        CountryBox(41.68, 83.11, -141.00, -52.62, CountrySpeedProfile("CA", 50, 70, 80, 100, 100, 110, 30)),
        CountryBox(-43.65, -10.68, 113.15, 153.64, CountrySpeedProfile("AU", 50, 70, 100, 100, 100, 110, 20))
    )

    private val PROFILE_BY_CODE: Map<String, CountrySpeedProfile> =
        (COUNTRY_BOXES.map { it.profile } + GLOBAL_PROFILE).associateBy { it.code }

    private fun profileForLocation(lat: Double, lon: Double): CountrySpeedProfile =
        COUNTRY_BOXES.firstOrNull { lat in it.minLat..it.maxLat && lon in it.minLon..it.maxLon }?.profile
            ?: GLOBAL_PROFILE

    private fun profileForCode(code: String): CountrySpeedProfile =
        PROFILE_BY_CODE[code.uppercase()] ?: GLOBAL_PROFILE

    private data class RoadSegmentSnapshot(
        val explicitLimitKmh: Int?,
        val zoneType: String,
        val highway: String,
        val isDivided: Boolean,
        val isUrbanDetected: Boolean,
        val roadRef: String,
        val countryCode: String
    )

    private data class CachedWayGeom(
        val pointsLat: DoubleArray,
        val pointsLon: DoubleArray,
        val highway: String,
        val isOnewayForward: Boolean,
        val isOnewayReverse: Boolean,
        val isDivided: Boolean,
        val explicitForward: Int?,
        val explicitBackward: Int?,
        val explicitDefault: Int?,
        val zoneType: String,
        val wayUrbanScore: Int,
        val roadRef: String,
        val detectedCountry: String?
    )

    private data class LocalWayPool(
        val centerLat: Double,
        val centerLon: Double,
        val fetchedAtMs: Long,
        val ways: List<CachedWayGeom>,
        val nearbyUrbanStreets: Int,
        val fallbackCountryCode: String
    )

    private val tileCache = ConcurrentHashMap<String, RoadSegmentSnapshot>()
    private val fetchInFlight = AtomicBoolean(false)

    @Volatile
    private var localWayPool: LocalWayPool? = null
    @Volatile
    private var lastResolvedSnapshot: RoadSegmentSnapshot? = null
    @Volatile
    private var lastResolvedWasLive: Boolean = false
    @Volatile
    private var lastQueryLat: Double? = null
    @Volatile
    private var lastQueryLon: Double? = null
    @Volatile
    private var lastQueryBearing: Float? = null
    @Volatile
    private var lastQueryMs: Long = 0L
    @Volatile
    private var lastFetchFailed: Boolean = false
    @Volatile
    private var preferredEndpointIdx: Int = 0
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
                if (key.isBlank()) continue
                val exp = obj.optInt("e", 0).takeIf { it in 20..180 }
                tileCache[key] = RoadSegmentSnapshot(
                    explicitLimitKmh = exp,
                    zoneType = obj.optString("z", ""),
                    highway = obj.optString("h", "unclassified"),
                    isDivided = obj.optBoolean("d", false),
                    isUrbanDetected = obj.optBoolean("u", false),
                    roadRef = obj.optString("r", ""),
                    countryCode = obj.optString("c", "INTL")
                )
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
                        put("e", v.explicitLimitKmh ?: 0)
                        put("z", v.zoneType)
                        put("h", v.highway)
                        put("d", v.isDivided)
                        put("u", v.isUrbanDetected)
                        put("r", v.roadRef)
                        put("c", v.countryCode)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TILES, arr.toString())
                .apply()
        }
    }

    /**
     * Checks active network transport without strictly requiring NET_CAPABILITY_VALIDATED,
     * which can stay false on car head units, hotspots, and some carrier networks even when
     * HTTPS traffic succeeds.
     */
    fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
    }.getOrDefault(false)

    private fun tileKey(lat: Double, lon: Double): String {
        val rLat = (lat * TILE_SCALE).roundToInt()
        val rLon = (lon * TILE_SCALE).roundToInt()
        return "$rLat:$rLon"
    }

    fun reevaluateCurrent(
        contextMode: RoadContextMode,
        urbanDividedLimitKmh: Int
    ): RoadSpeedLimitInfo? {
        val snap = lastResolvedSnapshot ?: return null
        return evaluateSnapshot(
            snap = snap,
            isFromLiveMap = lastResolvedWasLive,
            isOfflineFallback = !lastResolvedWasLive,
            contextMode = contextMode,
            urbanDividedLimitKmh = urbanDividedLimitKmh
        )
    }

    fun getCachedFor(
        lat: Double,
        lon: Double,
        contextMode: RoadContextMode = RoadContextMode.AUTO,
        urbanDividedLimitKmh: Int = 82
    ): RoadSpeedLimitInfo? = tileCache[tileKey(lat, lon)]?.let {
        evaluateSnapshot(
            snap = it,
            isFromLiveMap = true,
            isOfflineFallback = false,
            contextMode = contextMode,
            urbanDividedLimitKmh = urbanDividedLimitKmh
        )
    }

    suspend fun resolveSpeedLimit(
        context: Context,
        lat: Double,
        lon: Double,
        fallbackKmh: Int,
        bearingDegrees: Float? = null,
        contextMode: RoadContextMode = RoadContextMode.AUTO,
        urbanDividedLimitKmh: Int = 82,
        forceRefresh: Boolean = false
    ): RoadSpeedLimitInfo? {
        initPersistentCache(context)
        val key = tileKey(lat, lon)
        val online = isNetworkAvailable(context)
        val localProfile = profileForLocation(lat, lon)

        // 1) Instant local match against nearby road polylines already in RAM (< 1 ms on every turn!)
        val pool = localWayPool
        val distFromPool = pool?.let { distanceMeters(it.centerLat, it.centerLon, lat, lon) } ?: Float.MAX_VALUE
        val instantSnap = if (pool != null && distFromPool <= LOCAL_WAY_POOL_RADIUS_M) {
            matchFromPool(pool, lat, lon, bearingDegrees)
        } else null

        if (instantSnap != null) {
            lastResolvedSnapshot = instantSnap
            lastResolvedWasLive = online
            tileCache[key] = instantSnap
            val instantInfo = evaluateSnapshot(
                snap = instantSnap,
                isFromLiveMap = online,
                isOfflineFallback = !online,
                contextMode = contextMode,
                urbanDividedLimitKmh = urbanDividedLimitKmh
            )
            val needPoolRefresh = online && (forceRefresh || distFromPool >= LOCAL_POOL_REFRESH_AT_M)
            if (!needPoolRefresh) {
                return instantInfo
            }
            if (shouldTriggerNetworkQuery(lat, lon, bearingDegrees, forceRefresh) && fetchInFlight.compareAndSet(false, true)) {
                markQueryStarted(lat, lon, bearingDegrees)
                val fetched = try {
                    withContext(Dispatchers.IO) {
                        fetchOnlineSnapshot(context, lat, lon, bearingDegrees, localProfile.code)
                    }
                } finally {
                    fetchInFlight.set(false)
                }
                if (fetched != null) {
                    lastFetchFailed = false
                    lastResolvedSnapshot = fetched
                    lastResolvedWasLive = true
                    tileCache[key] = fetched
                    persistTileCache(context)
                    return evaluateSnapshot(fetched, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh)
                } else {
                    lastFetchFailed = true
                }
            }
            return instantInfo
        }

        // 2) Device genuinely has NO internet -> offline cache / profile fallback
        if (!online) {
            val cached = tileCache[key]
            return if (cached != null) {
                lastResolvedSnapshot = cached
                lastResolvedWasLive = false
                evaluateSnapshot(cached, isFromLiveMap = false, isOfflineFallback = true, contextMode, urbanDividedLimitKmh)
            } else {
                val offlineLimit = when (contextMode) {
                    RoadContextMode.URBAN -> localProfile.urbanNormal
                    RoadContextMode.HIGHWAY -> localProfile.ruralSingle
                    RoadContextMode.AUTO -> fallbackKmh
                }
                RoadSpeedLimitInfo(
                    limitKmh = offlineLimit,
                    roadLabel = when (contextMode) {
                        RoadContextMode.URBAN -> "Ş.İÇİ • OFFLINE"
                        RoadContextMode.HIGHWAY -> "UZUN YOL • OFFLINE"
                        RoadContextMode.AUTO -> "OFFLINE"
                    },
                    isFromLiveMap = false,
                    isOfflineFallback = true,
                    isUrban = contextMode == RoadContextMode.URBAN,
                    isExplicitSign = false,
                    countryCode = localProfile.code
                )
            }
        }

        // 3) Online: avoid overlapping / rapid-fire requests that cause HTTP 429
        if (!shouldTriggerNetworkQuery(lat, lon, bearingDegrees, forceRefresh)) {
            return tileCache[key]?.let {
                lastResolvedSnapshot = it
                lastResolvedWasLive = true
                evaluateSnapshot(it, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh)
            }
        }
        if (!fetchInFlight.compareAndSet(false, true)) return null
        markQueryStarted(lat, lon, bearingDegrees)

        val fetchedSnap = try {
            withContext(Dispatchers.IO) {
                fetchOnlineSnapshot(context, lat, lon, bearingDegrees, localProfile.code)
            }
        } finally {
            fetchInFlight.set(false)
        }

        return if (fetchedSnap != null) {
            lastFetchFailed = false
            lastResolvedSnapshot = fetchedSnap
            lastResolvedWasLive = true
            tileCache[key] = fetchedSnap
            persistTileCache(context)
            evaluateSnapshot(fetchedSnap, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh)
        } else {
            lastFetchFailed = true
            // IMPORTANT: Device IS online! Never falsely show OFFLINE when servers briefly rate-limit/timeout.
            val prev = tileCache[key] ?: lastResolvedSnapshot
            if (prev != null) {
                evaluateSnapshot(prev, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh)
            } else {
                RoadSpeedLimitInfo(
                    limitKmh = when (contextMode) {
                        RoadContextMode.URBAN -> localProfile.urbanNormal
                        RoadContextMode.HIGHWAY -> localProfile.ruralSingle
                        RoadContextMode.AUTO -> fallbackKmh
                    },
                    roadLabel = "BAĞLANIYOR",
                    isFromLiveMap = false,
                    isOfflineFallback = false,
                    isUrban = contextMode == RoadContextMode.URBAN,
                    countryCode = localProfile.code
                )
            }
        }
    }

    private fun shouldTriggerNetworkQuery(
        lat: Double,
        lon: Double,
        bearingDegrees: Float?,
        forceRefresh: Boolean
    ): Boolean {
        if (forceRefresh) return true
        val prevLat = lastQueryLat ?: return true
        val prevLon = lastQueryLon ?: return true
        val elapsed = System.currentTimeMillis() - lastQueryMs
        if (lastFetchFailed) {
            return elapsed >= RETRY_AFTER_FAIL_MS
        }
        val prevBearing = lastQueryBearing
        val turnedSharply = bearingDegrees != null && prevBearing != null &&
            bearingDiffDeg(bearingDegrees, prevBearing) >= TURN_ANGLE_TRIGGER_DEG
        if (turnedSharply && elapsed >= TURN_QUERY_COOLDOWN_MS) return true
        if (elapsed < MIN_QUERY_INTERVAL_MS) return false
        return distanceMeters(prevLat, prevLon, lat, lon) >= MIN_QUERY_DISTANCE_M
    }

    private fun markQueryStarted(lat: Double, lon: Double, bearingDegrees: Float?) {
        lastQueryLat = lat
        lastQueryLon = lon
        lastQueryBearing = bearingDegrees
        lastQueryMs = System.currentTimeMillis()
    }

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, out)
        return out[0]
    }

    /**
     * Tries fast single-statement Overpass mirrors first (rotated by preferredEndpointIdx),
     * then falls back immediately to OSM Nominatim reverse geocoding (~200 ms) so live road
     * class / urban-vs-highway / country code works even if Overpass is rate-limiting.
     */
    private fun fetchOnlineSnapshot(
        context: Context,
        lat: Double,
        lon: Double,
        bearingDegrees: Float?,
        fallbackCountryCode: String
    ): RoadSegmentSnapshot? {
        val query = "[out:json][timeout:8];way(around:95,$lat,$lon)[\"highway\"~\"^(motorway|motorway_link|trunk|trunk_link|primary|primary_link|secondary|secondary_link|tertiary|tertiary_link|unclassified|residential|living_street|service)$\"];out tags geom 30;"
        val encoded = URLEncoder.encode(query, "UTF-8")
        val startIdx = preferredEndpointIdx
        for (offset in OVERPASS_ENDPOINTS.indices) {
            val idx = (startIdx + offset) % OVERPASS_ENDPOINTS.size
            val endpoint = OVERPASS_ENDPOINTS[idx]
            val pool = fetchPoolFromEndpoint(endpoint, encoded, lat, lon, fallbackCountryCode)
            if (pool != null) {
                preferredEndpointIdx = idx
                localWayPool = pool
                return matchFromPool(pool, lat, lon, bearingDegrees)?.also { snap ->
                    tileCache[tileKey(lat, lon)] = snap
                    persistTileCache(context)
                }
            }
        }
        // All Overpass mirrors failed or throttled -> fast Nominatim reverse geocode fallback
        return fetchFromNominatimFallback(lat, lon, fallbackCountryCode)
    }

    private fun fetchFromNominatimFallback(
        lat: Double,
        lon: Double,
        fallbackCountryCode: String
    ): RoadSegmentSnapshot? = runCatching {
        val url = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=17&addressdetails=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 5000
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Log.w(TAG, "Nominatim HTTP $code")
                return@runCatching null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val category = json.optString("category", "")
            val type = json.optString("type", "")
            val address = json.optJSONObject("address")
            val roadName = (address?.optString("road") ?: json.optString("name", "")).lowercase()
            val countryCode = address?.optString("country_code")?.uppercase()
                ?.takeIf { it.length == 2 && PROFILE_BY_CODE.containsKey(it) }
                ?: fallbackCountryCode

            val highway = if (category == "highway" && type.isNotBlank() && type !in NON_DRIVABLE_HIGHWAYS) {
                type
            } else {
                when {
                    roadName.contains("otoyol") || roadName.contains("motorway") -> "motorway"
                    roadName.contains("bulvar") || roadName.contains("boulevard") -> "primary"
                    roadName.contains("cadde") || roadName.contains("avenue") -> "secondary"
                    roadName.contains("sokak") || roadName.contains("street") -> "residential"
                    else -> "unclassified"
                }
            }

            val hasUrbanPlace = address != null && (
                address.optString("city").isNotBlank() ||
                    address.optString("town").isNotBlank() ||
                    address.optString("suburb").isNotBlank() ||
                    address.optString("neighbourhood").isNotBlank() ||
                    address.optString("quarter").isNotBlank()
                )
            val isUrbanDetected = hasUrbanPlace ||
                highway in setOf("residential", "living_street", "service") ||
                URBAN_NAME_KEYWORDS.any { roadName.contains(it) }
            val isDivided = highway == "trunk" || highway == "motorway" || roadName.contains("bulvar")

            RoadSegmentSnapshot(
                explicitLimitKmh = null,
                zoneType = "",
                highway = highway,
                isDivided = isDivided,
                isUrbanDetected = isUrbanDetected && highway != "motorway" && highway != "motorway_link",
                roadRef = "",
                countryCode = countryCode
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchPoolFromEndpoint(
        endpoint: String,
        encodedQuery: String,
        centerLat: Double,
        centerLon: Double,
        fallbackCountryCode: String
    ): LocalWayPool? = runCatching {
        val url = URL("$endpoint?data=$encodedQuery")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 7000
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Log.w(TAG, "Overpass $endpoint HTTP $code")
                return@runCatching null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val elements = JSONObject(body).optJSONArray("elements") ?: return@runCatching null
            if (elements.length() == 0) return@runCatching null

            val ways = ArrayList<CachedWayGeom>(30)
            var nearbyUrbanStreets = 0

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                if (el.optString("type", "") != "way") continue
                val tags = el.optJSONObject("tags") ?: continue
                val highway = tags.optString("highway", "")
                if (highway.isBlank() || highway in NON_DRIVABLE_HIGHWAYS) continue
                if (highway in setOf("residential", "living_street", "service")) {
                    nearbyUrbanStreets++
                }

                val geom = el.optJSONArray("geometry") ?: continue
                val n = geom.length()
                if (n == 0) continue
                val lats = DoubleArray(n)
                val lons = DoubleArray(n)
                for (j in 0 until n) {
                    val pt = geom.optJSONObject(j) ?: continue
                    lats[j] = pt.optDouble("lat")
                    lons[j] = pt.optDouble("lon")
                }

                val oneway = tags.optString("oneway", "").lowercase()
                val isOnewayForward = oneway == "yes" || oneway == "1" || oneway == "true" ||
                    ((highway == "motorway" || highway == "motorway_link") && oneway != "no")
                val isOnewayReverse = oneway == "-1" || oneway == "reverse"

                val lanes = tags.optString("lanes", "").toIntOrNull() ?: 0
                val isDivided = isOnewayForward || isOnewayReverse ||
                    tags.optString("dual_carriageway", "").equals("yes", true) ||
                    lanes >= 4 || (highway == "trunk" || highway == "motorway")

                val carOverride = parseMaxSpeed(tags.optString("maxspeed:motorcar", ""))
                    ?: parseMaxSpeed(tags.optString("maxspeed:car", ""))
                val expFwd = carOverride ?: parseMaxSpeed(tags.optString("maxspeed:forward", ""))
                val expBwd = carOverride ?: parseMaxSpeed(tags.optString("maxspeed:backward", ""))
                val expDef = carOverride ?: parseMaxSpeed(tags.optString("maxspeed", ""))

                val zoneType = (tags.optString("maxspeed:type").ifBlank { tags.optString("source:maxspeed") }).trim()
                val zoneCountry = zoneType.substringBefore(":", "")
                    .uppercase()
                    .takeIf { it.length == 2 && PROFILE_BY_CODE.containsKey(it) }

                val nameLower = tags.optString("name", "").lowercase()
                var urbanScore = 0
                if (highway in setOf("residential", "living_street", "unclassified", "service")) urbanScore += 3
                if (tags.optString("lit", "").equals("yes", true)) urbanScore += 1
                val sidewalk = tags.optString("sidewalk", "").lowercase()
                if (sidewalk.isNotBlank() && sidewalk != "no" && sidewalk != "none") urbanScore += 2
                if (URBAN_NAME_KEYWORDS.any { nameLower.contains(it) }) urbanScore += 2

                val ref = tags.optString("ref", "").trim().take(10)

                ways.add(
                    CachedWayGeom(
                        pointsLat = lats,
                        pointsLon = lons,
                        highway = highway,
                        isOnewayForward = isOnewayForward,
                        isOnewayReverse = isOnewayReverse,
                        isDivided = isDivided,
                        explicitForward = expFwd,
                        explicitBackward = expBwd,
                        explicitDefault = expDef,
                        zoneType = zoneType,
                        wayUrbanScore = urbanScore,
                        roadRef = ref,
                        detectedCountry = zoneCountry
                    )
                )
            }

            if (ways.isEmpty()) return@runCatching null
            LocalWayPool(
                centerLat = centerLat,
                centerLon = centerLon,
                fetchedAtMs = System.currentTimeMillis(),
                ways = ways,
                nearbyUrbanStreets = nearbyUrbanStreets,
                fallbackCountryCode = fallbackCountryCode
            )
        } finally {
            conn.disconnect()
        }
    }.onFailure {
        Log.w(TAG, "Overpass $endpoint error: ${it.javaClass.simpleName}: ${it.message}")
    }.getOrNull()

    private fun matchFromPool(
        pool: LocalWayPool,
        lat: Double,
        lon: Double,
        bearingDegrees: Float?
    ): RoadSegmentSnapshot? {
        var bestWay: CachedWayGeom? = null
        var bestScore = Double.MAX_VALUE
        var bestRawDist = Double.MAX_VALUE
        var bestExplicit: Int? = null
        var bestHasExplicit = false

        var bestExpWay: CachedWayGeom? = null
        var bestExpScore = Double.MAX_VALUE
        var bestExpLimit: Int? = null

        for (way in pool.ways) {
            val (rawDist, segBearing) = nearestSegmentInfo(lat, lon, way.pointsLat, way.pointsLon)
            if (rawDist > LOCAL_MATCH_MAX_DIST_M) continue

            val diffDeg = if (bearingDegrees != null && segBearing != null) {
                bearingDiffDeg(bearingDegrees, segBearing)
            } else null

            val alignPenalty = when {
                diffDeg == null -> 0.0
                way.isOnewayForward && diffDeg > 110f -> 35.0
                way.isOnewayReverse && diffDeg < 70f -> 35.0
                diffDeg in 55f..125f -> 10.0
                else -> 0.0
            }
            val servicePenalty = if (way.highway == "service") 5.5 else 0.0
            val score = rawDist + alignPenalty + servicePenalty
            val isBackward = diffDeg != null && diffDeg > 90f
            val expLimit = if (isBackward) (way.explicitBackward ?: way.explicitDefault)
            else (way.explicitForward ?: way.explicitDefault)

            if (score < bestScore) {
                bestScore = score
                bestRawDist = rawDist
                bestWay = way
                bestExplicit = expLimit
                bestHasExplicit = expLimit != null
            }
            if (expLimit != null && score < bestExpScore) {
                bestExpScore = score
                bestExpWay = way
                bestExpLimit = expLimit
            }
        }

        val closest = bestWay ?: return null
        val chosen = if (!bestHasExplicit && bestExpWay != null && bestExpScore <= bestScore + 6.0 && bestRawDist > 3.0) {
            bestExpWay
        } else closest
        val chosenExplicit = if (chosen === bestExpWay) bestExpLimit else bestExplicit

        var totalUrbanScore = chosen.wayUrbanScore
        if (pool.nearbyUrbanStreets >= 2) totalUrbanScore += 2
        if (pool.nearbyUrbanStreets >= 5) totalUrbanScore += 2

        val isUrbanDetected = when {
            chosen.highway == "motorway" || chosen.highway == "motorway_link" -> false
            chosen.zoneType.uppercase().endsWith(":URBAN") -> true
            chosen.zoneType.uppercase().endsWith(":RURAL") -> false
            else -> totalUrbanScore >= 3
        }

        return RoadSegmentSnapshot(
            explicitLimitKmh = chosenExplicit,
            zoneType = chosen.zoneType,
            highway = chosen.highway,
            isDivided = chosen.isDivided,
            isUrbanDetected = isUrbanDetected,
            roadRef = chosen.roadRef,
            countryCode = chosen.detectedCountry ?: pool.fallbackCountryCode
        )
    }

    private fun evaluateSnapshot(
        snap: RoadSegmentSnapshot,
        isFromLiveMap: Boolean,
        isOfflineFallback: Boolean,
        contextMode: RoadContextMode,
        urbanDividedLimitKmh: Int
    ): RoadSpeedLimitInfo {
        val profile = profileForCode(snap.countryCode)
        val effectiveUrban = when (contextMode) {
            RoadContextMode.URBAN -> true
            RoadContextMode.HIGHWAY -> false
            RoadContextMode.AUTO -> snap.isUrbanDetected
        }
        val zoneResolved = resolveZoneTypeLimit(snap.zoneType, profile)
        val (limit, envLabel, isExplicit) = when {
            snap.explicitLimitKmh != null -> Triple(
                snap.explicitLimitKmh,
                if (effectiveUrban) "Ş.İÇİ" else "UZUN YOL",
                true
            )
            zoneResolved != null && contextMode == RoadContextMode.AUTO -> Triple(
                zoneResolved.first,
                zoneResolved.second,
                false
            )
            effectiveUrban -> urbanLimitForHighway(snap.highway, snap.isDivided, profile, urbanDividedLimitKmh)
            else -> highwayLimitForHighway(snap.highway, snap.isDivided, profile)
        }

        val roadLabel = when {
            snap.roadRef.isNotBlank() && snap.roadRef.length <= 8 -> "${snap.roadRef} • $envLabel"
            isOfflineFallback -> "$envLabel • OFFLINE"
            else -> envLabel
        }

        return RoadSpeedLimitInfo(
            limitKmh = limit,
            roadLabel = roadLabel,
            isFromLiveMap = isFromLiveMap,
            isOfflineFallback = isOfflineFallback,
            isUrban = effectiveUrban,
            isExplicitSign = isExplicit,
            countryCode = profile.code
        )
    }

    private fun urbanLimitForHighway(
        highway: String,
        isDivided: Boolean,
        profile: CountrySpeedProfile,
        userUrbanDividedKmh: Int
    ): Triple<Int, String, Boolean> {
        val urbanDivided = if (profile.code == "TR") userUrbanDividedKmh.coerceIn(40, 110) else profile.urbanDivided
        return when (highway) {
            "motorway", "motorway_link" -> Triple(profile.motorway, "OTOYOL", false)
            "trunk", "trunk_link" -> Triple(urbanDivided, "Ş.İÇİ BÖLÜNMÜŞ", false)
            "primary", "primary_link" -> {
                if (isDivided) Triple(urbanDivided, "Ş.İÇİ BÖLÜNMÜŞ", false)
                else Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
            }
            "secondary", "secondary_link" -> {
                if (isDivided) Triple(minOf(urbanDivided, profile.urbanDivided), "Ş.İÇİ ANA YOL", false)
                else Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
            }
            "service" -> Triple(minOf(30, profile.urbanNormal), "ARA YOL", false)
            "living_street" -> Triple(profile.livingStreet, "YAYA BÖLGESİ", false)
            else -> Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
        }
    }

    private fun highwayLimitForHighway(
        highway: String,
        isDivided: Boolean,
        profile: CountrySpeedProfile
    ): Triple<Int, String, Boolean> = when (highway) {
        "motorway", "motorway_link" -> Triple(profile.motorway, "OTOYOL", false)
        "trunk", "trunk_link" -> Triple(profile.trunk, "BÖLÜNMÜŞ YOL", false)
        "primary", "primary_link" -> {
            if (isDivided) Triple(profile.ruralDivided, "BÖLÜNMÜŞ YOL", false)
            else Triple(profile.ruralSingle, "DEVLET YOLU", false)
        }
        "secondary", "secondary_link" -> {
            if (isDivided) Triple(profile.ruralDivided, "BÖLÜNMÜŞ YOL", false)
            else Triple(profile.ruralSingle, "İL YOLU", false)
        }
        "tertiary", "tertiary_link" -> Triple(profile.ruralSingle, "UZUN YOL", false)
        "service" -> Triple(minOf(30, profile.urbanNormal), "ARA YOL", false)
        "living_street" -> Triple(profile.livingStreet, "YERLEŞİM", false)
        else -> Triple(profile.urbanNormal, "YERLEŞİM", false)
    }

    private fun resolveZoneTypeLimit(zoneType: String, fallbackProfile: CountrySpeedProfile): Pair<Int, String>? {
        val cleaned = zoneType.trim().uppercase()
        if (cleaned.isBlank() || !cleaned.contains(":")) return null
        val parts = cleaned.split(":", limit = 2)
        val country = profileForCode(parts[0]).takeIf { parts[0].length == 2 } ?: fallbackProfile
        val kind = parts[1]
        return when {
            kind == "MOTORWAY" -> country.motorway to "OTOYOL"
            kind == "TRUNK" || kind == "NSL_DUAL" || kind == "EXPRESSWAY" -> country.trunk to "BÖLÜNMÜŞ YOL"
            kind == "RURAL" || kind == "NSL_SINGLE" -> country.ruralSingle to "UZUN YOL"
            kind == "URBAN" -> country.urbanNormal to "ŞEHİR İÇİ"
            kind == "LIVING_STREET" -> country.livingStreet to "YAYA BÖLGESİ"
            kind.startsWith("ZONE") -> {
                val zNum = Regex("""\d{2,3}""").find(kind)?.value?.toIntOrNull()
                if (zNum != null && zNum in 10..100) zNum to "BÖLGE $zNum" else null
            }
            else -> null
        }
    }

    private fun nearestSegmentInfo(
        lat: Double,
        lon: Double,
        lats: DoubleArray,
        lons: DoubleArray
    ): Pair<Double, Float?> {
        val n = lats.size
        if (n == 0) return 999.0 to null
        if (n == 1) return distanceMeters(lat, lon, lats[0], lons[0]).toDouble() to null
        var minDist = Double.MAX_VALUE
        var bestBearing: Float? = null
        for (j in 0 until n - 1) {
            val d = pointToSegmentMeters(lat, lon, lats[j], lons[j], lats[j + 1], lons[j + 1])
            if (d < minDist) {
                minDist = d
                bestBearing = segmentBearingDeg(lats[j], lons[j], lats[j + 1], lons[j + 1])
            }
        }
        return if (minDist == Double.MAX_VALUE) 999.0 to null else minDist to bestBearing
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
        return kmh.takeIf { it in 20..180 }
    }
}
