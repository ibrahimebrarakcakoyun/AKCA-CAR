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
import java.util.Locale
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
    val countryCode: String = "",
    val isPhysicallyDivided: Boolean = false,
    val roadClassLabel: String = "",
    val roadName: String = "",
    val reasonHint: String = "",
    val connectionType: String = ""
)

/**
 * Worldwide high-accuracy road speed limit resolver.
 * - Strictly distinguishes TRUE physical divided carriageways (explicit median/divider tags or
 *   parallel opposite-direction oneway twin ways) from ordinary one-way or 4-lane city streets.
 * - Combines Overpass road geometry/tags (110 m, up to 60 ways) with a lightweight cached
 *   Nominatim area-context lookup (~400 m tile) to reliably distinguish urban settlements
 *   (mahalle/suburb/neighbourhood/quarter/buildings) from open intercity highways worldwide —
 *   even when roads lack `lit`/`sidewalk` tags or lie inside metropolitan province boundaries.
 * - Inside urban areas without an explicit `maxspeed` sign, normal `primary`, `secondary`,
 *   `tertiary`, and boulevard roads default to the country's urban limit (50 km/h in TR/EU),
 *   preventing false 80/82/90 readings on 50 km/h city roads. Only explicit signs or genuine
 *   low-friction divided `trunk`/express/numbered arterial bypasses use `urbanDividedLimitKmh`.
 * - Falls back cleanly to Nominatim reverse geocoding if all Overpass mirrors rate-limit/timeout,
 *   and ONLY displays OFFLINE when the device genuinely has no active network transport.
 */
object RoadSpeedLimitService {
    private const val TAG = "RoadSpeedLimit"
    private const val PREFS_NAME = "akca_speed_limit_cache"
    private const val KEY_TILES = "tiles_v5"
    private const val MAX_PERSISTED_TILES = 800
    private const val TILE_SCALE = 5500.0 // ~20 m per road cache cell
    private const val AREA_TILE_SCALE = 275.0 // ~400 m per settlement area cell
    private const val AREA_CACHE_TTL_MS = 30L * 60L * 1000L
    private const val AREA_QUERY_MIN_INTERVAL_MS = 6_000L
    private const val DEFAULT_REFRESH_INTERVAL_SEC = 3
    private const val TURN_QUERY_COOLDOWN_MS = 1_500L
    private const val RETRY_AFTER_FAIL_MS = 2_500L
    private const val OFFLINE_PROBE_INTERVAL_MS = 8_000L
    private const val TURN_ANGLE_TRIGGER_DEG = 25f
    private const val LOCAL_WAY_POOL_RADIUS_M = 95f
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

    private val RESIDENTIAL_CLASS_HIGHWAYS = setOf("residential", "living_street")

    private val URBAN_NAME_KEYWORDS = listOf(
        "bulvar", "blv", "cadde", "cad.", "cd.", "sokak", "sokağ", "sok.", "sk.",
        "meydan", "mahalle", "mah.", "çarşı", "carsi", "pasaj", "çıkmaz", "cikmaz",
        "street", " st.", " st ", "avenue", "ave.", "boulevard", "strasse", "straße",
        "str.", "rue ", "via ", "viale", "corso", "calle", "avenida", "av. ", "platz",
        "lane", "court", "place", "terrace", "gasse", "laan", "weg ", "rua "
    )

    private val INTERCITY_NAME_KEYWORDS = listOf(
        "çevre yolu", "cevre yolu", "otoyol", "ekspres", "transit", "bypass", "ring road",
        "highway", "motorway", "autobahn", "autoroute", "autostrada", "autopista"
    )

    // Matches numbered national/international arterial refs (D-400, D817, E91, O-52, A1, B9, M4, N10, I-95, US-101)
    // Intentionally excludes Turkish provincial road numbers like "31-26" which default to urban 50 in settlements.
    private val NATIONAL_HIGHWAY_REF_REGEX = Regex(
        """\b(D|E|O|A|B|M|N|R|I|US|SR|SH)[- ]?\d{1,4}\b""",
        RegexOption.IGNORE_CASE
    )

    private val POSITIVE_DIVIDER_VALUES = setOf(
        "yes", "true", "1", "median", "barrier", "jersey_barrier", "concrete",
        "grass", "hedge", "kerb", "curb", "ditch", "railing", "guard_rail", "wall",
        "tree_row", "trees", "bollard", "planter", "bump", "flush"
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
        PROFILE_BY_CODE[code.uppercase(Locale.US)] ?: GLOBAL_PROFILE

    private data class AreaContext(
        val countryCode: String,
        val isUrbanSettlement: Boolean,
        val isCityOrTownOnly: Boolean,
        val isRuralPlace: Boolean,
        val placeLabel: String,
        val fetchedAtMs: Long
    )

    private data class RoadSegmentSnapshot(
        val explicitLimitKmh: Int?,
        val inheritedLimitKmh: Int?,
        val zoneType: String,
        val highway: String,
        val isPhysicallyDivided: Boolean,
        val isExpressway: Boolean,
        val hasNationalHighwayRef: Boolean,
        val hasUrbanFriction: Boolean,
        val hasStrongUrbanFriction: Boolean,
        val isUrbanDetected: Boolean,
        val roadRef: String,
        val roadName: String,
        val countryCode: String,
        val reasonHint: String
    )

    private data class CachedWayGeom(
        val pointsLat: DoubleArray,
        val pointsLon: DoubleArray,
        val midLat: Double,
        val midLon: Double,
        val mainBearingDeg: Float?,
        val highway: String,
        val serviceType: String,
        val isOnewayForward: Boolean,
        val isOnewayReverse: Boolean,
        val hasExplicitDivider: Boolean,
        val isExpressway: Boolean,
        val explicitForward: Int?,
        val explicitBackward: Int?,
        val explicitDefault: Int?,
        val advisoryLimit: Int?,
        val zoneType: String,
        val wayUrbanScore: Int,
        val hasPedestrianTags: Boolean,
        val hasSidewalk: Boolean,
        val hasTrafficCalmingOrCrossing: Boolean,
        val hasUrbanNameKeyword: Boolean,
        val hasIntercityNameKeyword: Boolean,
        val roadRef: String,
        val hasNationalHighwayRef: Boolean,
        val roadName: String,
        val normalizedName: String,
        val detectedCountry: String?
    )

    private data class LocalWayPool(
        val centerLat: Double,
        val centerLon: Double,
        val fetchedAtMs: Long,
        val ways: List<CachedWayGeom>,
        val nearbyResidentialCount: Int,
        val nearbyDistinctNames: Int,
        val hasNearbyRoundabout: Boolean,
        val hasNearbyLowSpeedSign: Boolean,
        val fallbackCountryCode: String
    )

    private val tileCache = ConcurrentHashMap<String, RoadSegmentSnapshot>()
    private val areaContextCache = ConcurrentHashMap<String, AreaContext>()
    private val fetchInFlight = AtomicBoolean(false)
    private val areaFetchInFlight = AtomicBoolean(false)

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
    private var lastAreaQueryMs: Long = 0L
    @Volatile
    private var lastFetchFailed: Boolean = false
    @Volatile
    private var lastWireProbeSuccess: Boolean = false
    @Volatile
    private var lastConnectionType: String = ""
    @Volatile
    private var lastOfflineProbeMs: Long = 0L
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
                val inh = obj.optInt("i", 0).takeIf { it in 20..180 }
                tileCache[key] = RoadSegmentSnapshot(
                    explicitLimitKmh = exp,
                    inheritedLimitKmh = inh,
                    zoneType = obj.optString("z", ""),
                    highway = obj.optString("h", "unclassified"),
                    isPhysicallyDivided = obj.optBoolean("d", false),
                    isExpressway = obj.optBoolean("x", false),
                    hasNationalHighwayRef = obj.optBoolean("n", false),
                    hasUrbanFriction = obj.optBoolean("f", false),
                    hasStrongUrbanFriction = obj.optBoolean("sf", false),
                    isUrbanDetected = obj.optBoolean("u", true),
                    roadRef = obj.optString("r", ""),
                    roadName = obj.optString("rn", ""),
                    countryCode = obj.optString("c", "INTL"),
                    reasonHint = obj.optString("rh", "")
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
                        put("i", v.inheritedLimitKmh ?: 0)
                        put("z", v.zoneType)
                        put("h", v.highway)
                        put("d", v.isPhysicallyDivided)
                        put("x", v.isExpressway)
                        put("n", v.hasNationalHighwayRef)
                        put("f", v.hasUrbanFriction)
                        put("sf", v.hasStrongUrbanFriction)
                        put("u", v.isUrbanDetected)
                        put("r", v.roadRef)
                        put("rn", v.roadName)
                        put("c", v.countryCode)
                        put("rh", v.reasonHint)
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
     * Detects active internet transport across ALL multimedia-relevant links:
     * Wi-Fi, Bluetooth tethering, USB tethering, Ethernet, VPN, and Cellular.
     * Checks both `activeNetwork` and `allNetworks` without requiring `NET_CAPABILITY_VALIDATED`,
     * since SIM-less car head units tethered via Wi-Fi or Bluetooth often keep `VALIDATED` false.
     */
    fun detectNetworkInfo(context: Context): Pair<Boolean, String> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to ""
        val candidates = buildList {
            cm.activeNetwork?.let { add(it) }
            @Suppress("DEPRECATION")
            cm.allNetworks.forEach { if (it !in this) add(it) }
        }
        var fallbackTransport: String? = null
        for (network in candidates) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            val transportLabel = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_USB) -> "USB"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> null
            } ?: continue

            if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return true to transportLabel
            }
            // Some BT/USB tethering stacks on Android head units omit NET_CAPABILITY_INTERNET
            if (fallbackTransport == null &&
                (transportLabel == "Bluetooth" || transportLabel == "USB" || transportLabel == "Wi-Fi" || transportLabel == "Ethernet")
            ) {
                fallbackTransport = transportLabel
            }
        }
        if (fallbackTransport != null) return true to fallbackTransport
        false to ""
    }.getOrDefault(false to "")

    fun isNetworkAvailable(context: Context): Boolean = detectNetworkInfo(context).first

    private fun tileKey(lat: Double, lon: Double): String {
        val rLat = (lat * TILE_SCALE).roundToInt()
        val rLon = (lon * TILE_SCALE).roundToInt()
        return "$rLat:$rLon"
    }

    private fun areaTileKey(lat: Double, lon: Double): String {
        val rLat = (lat * AREA_TILE_SCALE).roundToInt()
        val rLon = (lon * AREA_TILE_SCALE).roundToInt()
        return "$rLat:$rLon"
    }

    private fun getFreshAreaContext(lat: Double, lon: Double): AreaContext? {
        val ctx = areaContextCache[areaTileKey(lat, lon)] ?: return null
        return if (System.currentTimeMillis() - ctx.fetchedAtMs <= AREA_CACHE_TTL_MS) ctx else null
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
            urbanDividedLimitKmh = urbanDividedLimitKmh,
            connectionType = lastConnectionType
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
            urbanDividedLimitKmh = urbanDividedLimitKmh,
            connectionType = lastConnectionType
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
        refreshIntervalSec: Int = DEFAULT_REFRESH_INTERVAL_SEC,
        forceRefresh: Boolean = false
    ): RoadSpeedLimitInfo? {
        initPersistentCache(context)
        val key = tileKey(lat, lon)
        val (transportUp, transportLabel) = detectNetworkInfo(context)
        val now = System.currentTimeMillis()
        val effectiveConnLabel = when {
            transportUp -> transportLabel
            lastWireProbeSuccess -> "Wi-Fi/BT"
            else -> ""
        }
        val effectivelyOnline = transportUp || lastWireProbeSuccess
        val allowOfflineProbe = !transportUp && (forceRefresh || now - lastOfflineProbeMs >= OFFLINE_PROBE_INTERVAL_MS)
        val safeIntervalMs = refreshIntervalSec.coerceIn(2, 15) * 1000L

        val localProfile = profileForLocation(lat, lon)
        val cachedArea = getFreshAreaContext(lat, lon)

        // 1) Instant local match against nearby road polylines already in RAM (< 1 ms on every turn!)
        val pool = localWayPool
        val distFromPool = pool?.let { distanceMeters(it.centerLat, it.centerLon, lat, lon) } ?: Float.MAX_VALUE
        val instantSnap = if (pool != null && distFromPool <= LOCAL_WAY_POOL_RADIUS_M) {
            matchFromPool(pool, lat, lon, bearingDegrees, cachedArea)
        } else null

        if (instantSnap != null) {
            lastResolvedSnapshot = instantSnap
            lastResolvedWasLive = effectivelyOnline
            lastConnectionType = effectiveConnLabel
            tileCache[key] = instantSnap
            val instantInfo = evaluateSnapshot(
                snap = instantSnap,
                isFromLiveMap = effectivelyOnline,
                isOfflineFallback = !effectivelyOnline,
                contextMode = contextMode,
                urbanDividedLimitKmh = urbanDividedLimitKmh,
                connectionType = effectiveConnLabel
            )
            // Refresh settlement AreaContext if missing/stale (cached ~400 m, rate-limited 6 s)
            val needAreaRefresh = (effectivelyOnline || allowOfflineProbe) && cachedArea == null &&
                (now - lastAreaQueryMs >= maxOf(AREA_QUERY_MIN_INTERVAL_MS, safeIntervalMs))
            // Pure TIME-BASED refresh: always refreshes after refreshIntervalSec even at low speed or after turning
            val needTimeRefresh = (effectivelyOnline || allowOfflineProbe) &&
                shouldTriggerNetworkQuery(bearingDegrees, safeIntervalMs, forceRefresh)

            if (!needTimeRefresh && !needAreaRefresh) {
                return instantInfo
            }
            if (needAreaRefresh && areaFetchInFlight.compareAndSet(false, true)) {
                lastAreaQueryMs = now
                if (!transportUp) lastOfflineProbeMs = now
                val fetchedArea = try {
                    withContext(Dispatchers.IO) {
                        fetchAreaContextFromNominatim(lat, lon, localProfile.code)
                    }
                } finally {
                    areaFetchInFlight.set(false)
                }
                if (fetchedArea != null) {
                    lastWireProbeSuccess = true
                    val activeConn = if (transportUp) transportLabel else "Wi-Fi/BT"
                    lastConnectionType = activeConn
                    areaContextCache[areaTileKey(lat, lon)] = fetchedArea
                    val refined = pool?.let { matchFromPool(it, lat, lon, bearingDegrees, fetchedArea) }
                    if (refined != null) {
                        lastResolvedSnapshot = refined
                        lastResolvedWasLive = true
                        tileCache[key] = refined
                        persistTileCache(context)
                        return evaluateSnapshot(refined, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh, activeConn)
                    }
                }
            }
            if (needTimeRefresh && fetchInFlight.compareAndSet(false, true)) {
                markQueryStarted(lat, lon, bearingDegrees)
                if (!transportUp) lastOfflineProbeMs = now
                val fetched = try {
                    withContext(Dispatchers.IO) {
                        fetchOnlineSnapshot(context, lat, lon, bearingDegrees, localProfile.code)
                    }
                } finally {
                    fetchInFlight.set(false)
                }
                if (fetched != null) {
                    lastFetchFailed = false
                    lastWireProbeSuccess = true
                    val activeConn = if (transportUp) transportLabel else "Wi-Fi/BT"
                    lastConnectionType = activeConn
                    lastResolvedSnapshot = fetched
                    lastResolvedWasLive = true
                    tileCache[key] = fetched
                    persistTileCache(context)
                    return evaluateSnapshot(fetched, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh, activeConn)
                } else {
                    lastFetchFailed = true
                    if (!transportUp) lastWireProbeSuccess = false
                }
            }
            return instantInfo
        }

        // 2) No active transport AND not time for a throttled wire probe -> offline cache / profile fallback
        if (!transportUp && !allowOfflineProbe) {
            val cached = tileCache[key]
            return if (cached != null) {
                lastResolvedSnapshot = cached
                lastResolvedWasLive = false
                lastConnectionType = ""
                evaluateSnapshot(cached, isFromLiveMap = false, isOfflineFallback = true, contextMode, urbanDividedLimitKmh, "")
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
                    countryCode = localProfile.code,
                    reasonHint = "Wi-Fi / Bluetooth / mobil internet yok",
                    connectionType = ""
                )
            }
        }

        // 3) Online (or throttled BT/Wi-Fi probe): avoid overlapping requests
        if (transportUp && !shouldTriggerNetworkQuery(bearingDegrees, safeIntervalMs, forceRefresh)) {
            return tileCache[key]?.let {
                lastResolvedSnapshot = it
                lastResolvedWasLive = true
                lastConnectionType = effectiveConnLabel
                evaluateSnapshot(it, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh, effectiveConnLabel)
            }
        }
        if (!fetchInFlight.compareAndSet(false, true)) return null
        markQueryStarted(lat, lon, bearingDegrees)
        if (!transportUp) lastOfflineProbeMs = now

        val fetchedSnap = try {
            withContext(Dispatchers.IO) {
                fetchOnlineSnapshot(context, lat, lon, bearingDegrees, localProfile.code)
            }
        } finally {
            fetchInFlight.set(false)
        }

        return if (fetchedSnap != null) {
            lastFetchFailed = false
            lastWireProbeSuccess = true
            val activeConn = if (transportUp) transportLabel else "Wi-Fi/BT"
            lastConnectionType = activeConn
            lastResolvedSnapshot = fetchedSnap
            lastResolvedWasLive = true
            tileCache[key] = fetchedSnap
            persistTileCache(context)
            evaluateSnapshot(fetchedSnap, isFromLiveMap = true, isOfflineFallback = false, contextMode, urbanDividedLimitKmh, activeConn)
        } else {
            lastFetchFailed = true
            if (!transportUp) {
                lastWireProbeSuccess = false
                lastConnectionType = ""
            }
            val prev = tileCache[key] ?: lastResolvedSnapshot
            if (prev != null) {
                evaluateSnapshot(
                    prev,
                    isFromLiveMap = transportUp,
                    isOfflineFallback = !transportUp,
                    contextMode,
                    urbanDividedLimitKmh,
                    if (transportUp) transportLabel else ""
                )
            } else {
                RoadSpeedLimitInfo(
                    limitKmh = when (contextMode) {
                        RoadContextMode.URBAN -> localProfile.urbanNormal
                        RoadContextMode.HIGHWAY -> localProfile.ruralSingle
                        RoadContextMode.AUTO -> fallbackKmh
                    },
                    roadLabel = if (transportUp) "BAĞLANIYOR" else "OFFLINE",
                    isFromLiveMap = false,
                    isOfflineFallback = !transportUp,
                    isUrban = contextMode == RoadContextMode.URBAN,
                    countryCode = localProfile.code,
                    reasonHint = if (transportUp) "Harita sunucusuna bağlanılıyor ($transportLabel)" else "İnternet bağlantısı yok",
                    connectionType = if (transportUp) transportLabel else ""
                )
            }
        }
    }

    /**
     * Pure time-based query trigger (in seconds, NOT meters traveled),
     * with faster cooldown on sharp turns (>= 25°) so road changes are caught immediately.
     */
    private fun shouldTriggerNetworkQuery(
        bearingDegrees: Float?,
        refreshIntervalMs: Long,
        forceRefresh: Boolean
    ): Boolean {
        if (forceRefresh) return true
        if (lastQueryMs == 0L) return true
        val elapsed = System.currentTimeMillis() - lastQueryMs
        if (lastFetchFailed) {
            return elapsed >= RETRY_AFTER_FAIL_MS
        }
        val prevBearing = lastQueryBearing
        val turnedSharply = bearingDegrees != null && prevBearing != null &&
            bearingDiffDeg(bearingDegrees, prevBearing) >= TURN_ANGLE_TRIGGER_DEG
        if (turnedSharply && elapsed >= TURN_QUERY_COOLDOWN_MS) return true
        return elapsed >= refreshIntervalMs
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
     * enriches with cached Nominatim AreaContext (~400 m tile) for accurate settlement detection,
     * and falls back cleanly to Nominatim reverse geocoding if Overpass is temporarily unavailable.
     */
    private fun fetchOnlineSnapshot(
        context: Context,
        lat: Double,
        lon: Double,
        bearingDegrees: Float?,
        fallbackCountryCode: String
    ): RoadSegmentSnapshot? {
        var areaCtx = getFreshAreaContext(lat, lon)
        val now = System.currentTimeMillis()
        if (areaCtx == null && now - lastAreaQueryMs >= AREA_QUERY_MIN_INTERVAL_MS && areaFetchInFlight.compareAndSet(false, true)) {
            lastAreaQueryMs = now
            areaCtx = try {
                fetchAreaContextFromNominatim(lat, lon, fallbackCountryCode)
            } finally {
                areaFetchInFlight.set(false)
            }
            if (areaCtx != null) {
                areaContextCache[areaTileKey(lat, lon)] = areaCtx
            }
        }

        val query = "[out:json][timeout:8];way(around:110,$lat,$lon)[\"highway\"~\"^(motorway|motorway_link|trunk|trunk_link|primary|primary_link|secondary|secondary_link|tertiary|tertiary_link|unclassified|residential|living_street|service)$\"];out tags geom 60;"
        val encoded = URLEncoder.encode(query, "UTF-8")
        val startIdx = preferredEndpointIdx
        for (offset in OVERPASS_ENDPOINTS.indices) {
            val idx = (startIdx + offset) % OVERPASS_ENDPOINTS.size
            val endpoint = OVERPASS_ENDPOINTS[idx]
            val pool = fetchPoolFromEndpoint(endpoint, encoded, lat, lon, areaCtx?.countryCode ?: fallbackCountryCode)
            if (pool != null) {
                preferredEndpointIdx = idx
                localWayPool = pool
                return matchFromPool(pool, lat, lon, bearingDegrees, areaCtx)?.also { snap ->
                    tileCache[tileKey(lat, lon)] = snap
                    persistTileCache(context)
                }
            }
        }
        // All Overpass mirrors failed or throttled -> Nominatim reverse geocode fallback
        return fetchFromNominatimFallback(lat, lon, fallbackCountryCode)
    }

    private fun parseNominatimAreaContext(json: JSONObject, fallbackCountryCode: String): AreaContext {
        val category = json.optString("category", "").lowercase(Locale.US)
        val address = json.optJSONObject("address")
        val roadName = (address?.optString("road") ?: json.optString("name", "")).lowercase(Locale.forLanguageTag("tr-TR"))
        val countryCode = address?.optString("country_code")?.uppercase(Locale.US)
            ?.takeIf { it.length == 2 && PROFILE_BY_CODE.containsKey(it) }
            ?: fallbackCountryCode

        val subUrbanName = address?.let {
            it.optString("neighbourhood").ifBlank {
                it.optString("quarter").ifBlank {
                    it.optString("suburb").ifBlank {
                        it.optString("borough").ifBlank {
                            it.optString("city_block").ifBlank {
                                it.optString("residential").ifBlank {
                                    it.optString("commercial").ifBlank {
                                        it.optString("retail")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }.orEmpty()

        val hasUrbanCategory = category in setOf("building", "shop", "amenity", "office", "tourism", "leisure")
        val isUrbanSettlement = subUrbanName.isNotBlank() || hasUrbanCategory

        val cityOrTown = address?.let {
            it.optString("city").ifBlank {
                it.optString("town").ifBlank {
                    it.optString("municipality")
                }
            }
        }.orEmpty()

        val villageOrHamlet = address?.let {
            it.optString("village").ifBlank {
                it.optString("hamlet").ifBlank {
                    it.optString("isolated_dwelling").ifBlank {
                        it.optString("farm")
                    }
                }
            }
        }.orEmpty()

        val hasStreetWord = URBAN_NAME_KEYWORDS.any { roadName.contains(it) }
        val isCityOrTownOnly = !isUrbanSettlement && cityOrTown.isNotBlank()
        val isRuralPlace = !isUrbanSettlement && (villageOrHamlet.isNotBlank() || (category == "landuse" && !hasStreetWord))
        val placeLabel = subUrbanName.ifBlank { villageOrHamlet }.ifBlank { cityOrTown }

        return AreaContext(
            countryCode = countryCode,
            isUrbanSettlement = isUrbanSettlement,
            isCityOrTownOnly = isCityOrTownOnly,
            isRuralPlace = isRuralPlace,
            placeLabel = placeLabel,
            fetchedAtMs = System.currentTimeMillis()
        )
    }

    private fun fetchAreaContextFromNominatim(
        lat: Double,
        lon: Double,
        fallbackCountryCode: String
    ): AreaContext? = runCatching {
        val url = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=18&addressdetails=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 3500
            readTimeout = 4500
            requestMethod = "GET"
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Log.w(TAG, "Nominatim area HTTP $code")
                return@runCatching null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseNominatimAreaContext(JSONObject(body), fallbackCountryCode)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchFromNominatimFallback(
        lat: Double,
        lon: Double,
        fallbackCountryCode: String
    ): RoadSegmentSnapshot? = runCatching {
        val url = URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=18&addressdetails=1")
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
                Log.w(TAG, "Nominatim fallback HTTP $code")
                return@runCatching null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val areaCtx = parseNominatimAreaContext(json, fallbackCountryCode)
            areaContextCache[areaTileKey(lat, lon)] = areaCtx

            val category = json.optString("category", "").lowercase(Locale.US)
            val type = json.optString("type", "").lowercase(Locale.US)
            val address = json.optJSONObject("address")
            val rawRoadName = (address?.optString("road") ?: json.optString("name", "")).trim()
            val roadLower = rawRoadName.lowercase(Locale.forLanguageTag("tr-TR"))

            val highway = if (category == "highway" && type.isNotBlank() && type !in NON_DRIVABLE_HIGHWAYS) {
                type
            } else {
                when {
                    roadLower.contains("otoyol") || roadLower.contains("motorway") -> "motorway"
                    roadLower.contains("çevre yolu") || roadLower.contains("cevre yolu") || roadLower.contains("bypass") -> "trunk"
                    roadLower.contains("bulvar") || roadLower.contains("boulevard") -> "primary"
                    roadLower.contains("cadde") || roadLower.contains("avenue") -> "secondary"
                    roadLower.contains("sokak") || roadLower.contains("street") -> "residential"
                    else -> "unclassified"
                }
            }

            val hasUrbanWord = URBAN_NAME_KEYWORDS.any { roadLower.contains(it) }
            val hasIntercityWord = INTERCITY_NAME_KEYWORDS.any { roadLower.contains(it) }
            val isUrbanDetected = when {
                highway == "motorway" || highway == "motorway_link" -> false
                highway in RESIDENTIAL_CLASS_HIGHWAYS || highway == "service" -> true
                areaCtx.isUrbanSettlement -> true
                areaCtx.isCityOrTownOnly && hasUrbanWord -> true
                hasIntercityWord && !areaCtx.isUrbanSettlement -> false
                hasUrbanWord && !areaCtx.isRuralPlace -> true
                else -> false
            }

            // NEVER force "bulvar" or normal city roads to divided highway in fallback mode!
            val isPhysicallyDivided = highway == "motorway" || highway == "motorway_link" ||
                (highway == "trunk" && !isUrbanDetected)

            val reason = when {
                areaCtx.isUrbanSettlement && areaCtx.placeLabel.isNotBlank() -> "Yedek konum • ${areaCtx.placeLabel}"
                isUrbanDetected -> "Yedek konum • Şehir içi yol"
                else -> "Yedek konum • Şehir dışı"
            }

            RoadSegmentSnapshot(
                explicitLimitKmh = null,
                inheritedLimitKmh = null,
                zoneType = "",
                highway = highway,
                isPhysicallyDivided = isPhysicallyDivided,
                isExpressway = highway == "trunk" && hasIntercityWord,
                hasNationalHighwayRef = false,
                hasUrbanFriction = isUrbanDetected && highway != "trunk",
                hasStrongUrbanFriction = isUrbanDetected && hasUrbanWord && highway != "trunk",
                isUrbanDetected = isUrbanDetected,
                roadRef = "",
                roadName = rawRoadName.take(36),
                countryCode = areaCtx.countryCode,
                reasonHint = reason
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

            val ways = ArrayList<CachedWayGeom>(60)
            val distinctNames = HashSet<String>()
            var nearbyResidentialCount = 0
            var hasNearbyRoundabout = false
            var hasNearbyLowSpeedSign = false

            val trLocale = Locale.forLanguageTag("tr-TR")

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                if (el.optString("type", "") != "way") continue
                val tags = el.optJSONObject("tags") ?: continue
                val highway = tags.optString("highway", "").lowercase(Locale.US)
                if (highway.isBlank() || highway in NON_DRIVABLE_HIGHWAYS) continue

                val serviceType = tags.optString("service", "").lowercase(Locale.US)
                val geom = el.optJSONArray("geometry") ?: continue
                val n = geom.length()
                if (n == 0) continue
                val lats = DoubleArray(n)
                val lons = DoubleArray(n)
                var sumLat = 0.0
                var sumLon = 0.0
                for (j in 0 until n) {
                    val pt = geom.optJSONObject(j) ?: continue
                    val ptLat = pt.optDouble("lat")
                    val ptLon = pt.optDouble("lon")
                    lats[j] = ptLat
                    lons[j] = ptLon
                    sumLat += ptLat
                    sumLon += ptLon
                }
                val midLat = sumLat / n
                val midLon = sumLon / n
                val mainBearing = if (n >= 2) segmentBearingDeg(lats[0], lons[0], lats[n - 1], lons[n - 1]) else null

                if (highway in RESIDENTIAL_CLASS_HIGHWAYS) {
                    nearbyResidentialCount++
                }
                if (tags.optString("junction", "").equals("roundabout", true)) {
                    hasNearbyRoundabout = true
                }

                val oneway = tags.optString("oneway", "").lowercase(Locale.US)
                val isOnewayForward = oneway == "yes" || oneway == "1" || oneway == "true" ||
                    ((highway == "motorway" || highway == "motorway_link") && oneway != "no")
                val isOnewayReverse = oneway == "-1" || oneway == "reverse"

                // ONLY explicit physical median/divider tags count here.
                // Standalone `oneway=yes` or `lanes>=4` MUST NOT mark a city street as divided!
                val dualCarriageway = tags.optString("dual_carriageway", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES
                val dividerTag = tags.optString("divider", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES
                val medianTag = tags.optString("median", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES
                val separationTag = tags.optString("separation", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES ||
                    tags.optString("separation:left", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES ||
                    tags.optString("separation:right", "").lowercase(Locale.US) in POSITIVE_DIVIDER_VALUES
                val hasExplicitDivider = dualCarriageway || dividerTag || medianTag || separationTag ||
                    highway == "motorway" || highway == "motorway_link"

                val isExpressway = tags.optString("expressway", "").equals("yes", true) ||
                    tags.optString("motorroad", "").equals("yes", true)

                val carOverride = parseMaxSpeed(tags.optString("maxspeed:motorcar", ""))
                    ?: parseMaxSpeed(tags.optString("maxspeed:car", ""))
                val expFwd = carOverride ?: parseMaxSpeed(tags.optString("maxspeed:forward", ""))
                val expBwd = carOverride ?: parseMaxSpeed(tags.optString("maxspeed:backward", ""))
                val expDef = carOverride ?: parseMaxSpeed(tags.optString("maxspeed", ""))
                val advisory = parseMaxSpeed(tags.optString("maxspeed:advisory", ""))

                val minWaySpeed = listOfNotNull(expFwd, expBwd, expDef, advisory).minOrNull()
                if (minWaySpeed != null && minWaySpeed <= 50) {
                    hasNearbyLowSpeedSign = true
                }

                val zoneType = (tags.optString("maxspeed:type").ifBlank { tags.optString("source:maxspeed") }).trim()
                val zoneCountry = zoneType.substringBefore(":", "")
                    .uppercase(Locale.US)
                    .takeIf { it.length == 2 && PROFILE_BY_CODE.containsKey(it) }

                val rawName = tags.optString("name", "").trim()
                val nameLower = rawName.lowercase(trLocale)
                val normalizedName = normalizeRoadName(rawName)
                if (normalizedName.isNotBlank()) {
                    distinctNames.add(normalizedName)
                }

                val litYes = tags.optString("lit", "").equals("yes", true)
                val sidewalkVal = tags.optString("sidewalk", "").lowercase(Locale.US)
                val hasSidewalk = (sidewalkVal.isNotBlank() && sidewalkVal != "no" && sidewalkVal != "none" && sidewalkVal != "separate") ||
                    tags.optString("sidewalk:left", "").lowercase(Locale.US) in setOf("yes", "both") ||
                    tags.optString("sidewalk:right", "").lowercase(Locale.US) in setOf("yes", "both") ||
                    tags.optString("sidewalk:both", "").lowercase(Locale.US) in setOf("yes", "separate")

                val hasParking = tags.optString("parking:lane", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("parking:left", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("parking:right", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("parking:both", "").let { it.isNotBlank() && it != "no" }
                val hasCycleway = tags.optString("cycleway", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("cycleway:left", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("cycleway:right", "").let { it.isNotBlank() && it != "no" }
                val hasTrafficCalmingOrCrossing = tags.optString("traffic_calming", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("crossing", "").let { it.isNotBlank() && it != "no" } ||
                    tags.optString("pedestrian", "").equals("yes", true) ||
                    tags.optString("zone:traffic", "").contains("urban", true) ||
                    tags.optString("busway", "").let { it.isNotBlank() && it != "no" }

                val hasUrbanNameKeyword = URBAN_NAME_KEYWORDS.any { nameLower.contains(it) }
                val hasIntercityNameKeyword = INTERCITY_NAME_KEYWORDS.any { nameLower.contains(it) }

                var wayUrbanScore = 0
                if (highway in RESIDENTIAL_CLASS_HIGHWAYS) wayUrbanScore += 4
                if (highway == "service" && serviceType != "driveway") wayUrbanScore += 3
                if (highway == "unclassified") wayUrbanScore += 1
                if (litYes) wayUrbanScore += 2
                if (hasSidewalk) wayUrbanScore += 3
                if (hasParking || hasCycleway) wayUrbanScore += 2
                if (hasTrafficCalmingOrCrossing) wayUrbanScore += 3
                if (hasUrbanNameKeyword) wayUrbanScore += 3
                if (minWaySpeed != null && minWaySpeed <= 50) wayUrbanScore += 4
                if (zoneType.uppercase(Locale.US).contains("ZONE")) wayUrbanScore += 4
                if (hasIntercityNameKeyword && !hasSidewalk && !hasTrafficCalmingOrCrossing) wayUrbanScore -= 3

                val ref = tags.optString("ref", "").trim().take(12)
                val hasNationalHighwayRef = ref.isNotBlank() && NATIONAL_HIGHWAY_REF_REGEX.containsMatchIn(ref)

                ways.add(
                    CachedWayGeom(
                        pointsLat = lats,
                        pointsLon = lons,
                        midLat = midLat,
                        midLon = midLon,
                        mainBearingDeg = mainBearing,
                        highway = highway,
                        serviceType = serviceType,
                        isOnewayForward = isOnewayForward,
                        isOnewayReverse = isOnewayReverse,
                        hasExplicitDivider = hasExplicitDivider,
                        isExpressway = isExpressway,
                        explicitForward = expFwd,
                        explicitBackward = expBwd,
                        explicitDefault = expDef,
                        advisoryLimit = advisory,
                        zoneType = zoneType,
                        wayUrbanScore = wayUrbanScore,
                        hasPedestrianTags = hasSidewalk || hasParking || hasCycleway || hasTrafficCalmingOrCrossing,
                        hasSidewalk = hasSidewalk,
                        hasTrafficCalmingOrCrossing = hasTrafficCalmingOrCrossing,
                        hasUrbanNameKeyword = hasUrbanNameKeyword,
                        hasIntercityNameKeyword = hasIntercityNameKeyword,
                        roadRef = ref,
                        hasNationalHighwayRef = hasNationalHighwayRef,
                        roadName = rawName.take(36),
                        normalizedName = normalizedName,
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
                nearbyResidentialCount = nearbyResidentialCount,
                nearbyDistinctNames = distinctNames.size,
                hasNearbyRoundabout = hasNearbyRoundabout,
                hasNearbyLowSpeedSign = hasNearbyLowSpeedSign,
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
        bearingDegrees: Float?,
        areaCtx: AreaContext?
    ): RoadSegmentSnapshot? {
        var bestWay: CachedWayGeom? = null
        var bestScore = Double.MAX_VALUE
        var bestRawDist = Double.MAX_VALUE
        var bestSegBearing: Float? = null
        var bestExplicit: Int? = null
        var bestHasExplicit = false

        var bestExpWay: CachedWayGeom? = null
        var bestExpScore = Double.MAX_VALUE
        var bestExpLimit: Int? = null
        var bestExpBearing: Float? = null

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
            val servicePenalty = when {
                way.highway == "service" && way.serviceType in setOf("parking_aisle", "driveway") -> 9.0
                way.highway == "service" -> 5.5
                else -> 0.0
            }
            val score = rawDist + alignPenalty + servicePenalty
            val isBackward = diffDeg != null && diffDeg > 90f
            val expLimit = if (isBackward) (way.explicitBackward ?: way.explicitDefault)
            else (way.explicitForward ?: way.explicitDefault)

            if (score < bestScore) {
                bestScore = score
                bestRawDist = rawDist
                bestSegBearing = segBearing
                bestWay = way
                bestExplicit = expLimit
                bestHasExplicit = expLimit != null
            }
            if (expLimit != null && score < bestExpScore) {
                bestExpScore = score
                bestExpWay = way
                bestExpLimit = expLimit
                bestExpBearing = segBearing
            }
        }

        val closest = bestWay ?: return null
        val chosen = if (!bestHasExplicit && bestExpWay != null && bestExpScore <= bestScore + 6.0 && bestRawDist > 3.0) {
            bestExpWay
        } else closest
        val chosenExplicit = if (chosen === bestExpWay) bestExpLimit else bestExplicit
        val chosenBearing = if (chosen === bestExpWay) bestExpBearing else bestSegBearing

        // 1) Check true parallel opposite-direction twin carriageway (4 m – 40 m lateral offset)
        val hasParallelOppositeTwin = detectParallelOppositeTwin(chosen, chosenBearing, pool.ways)
        val isPhysicallyDivided = chosen.hasExplicitDivider || hasParallelOppositeTwin

        // 2) Count perpendicular cross-streets & find nearby explicit limit on the exact same road name
        val crossStreetCount = countCrossStreets(chosen, chosenBearing, pool.ways, lat, lon)
        val inheritedSameRoadLimit = if (chosenExplicit == null) {
            findInheritedSameRoadLimit(chosen, chosenBearing, pool.ways, lat, lon)
        } else null

        // 3) Compute detailed urban vs rural score from 3 independent signals:
        //    (a) OSM way tags, (b) surrounding 110 m road grid geometry, (c) cached Nominatim settlement area
        var totalUrbanScore = chosen.wayUrbanScore
        val reasons = ArrayList<String>(4)

        if (chosen.hasSidewalk || chosen.hasTrafficCalmingOrCrossing) {
            reasons.add("Kaldırım/Geçit")
        }
        if (pool.nearbyResidentialCount >= 1) {
            totalUrbanScore += 2
            if (pool.nearbyResidentialCount >= 3) totalUrbanScore += 2
            if (pool.nearbyResidentialCount >= 6) totalUrbanScore += 2
            reasons.add("Sokak yoğunluğu")
        }
        if (pool.nearbyDistinctNames >= 2) {
            totalUrbanScore += 2
            if (pool.nearbyDistinctNames >= 4) totalUrbanScore += 2
        }
        if (crossStreetCount >= 2) {
            totalUrbanScore += 2
            if (crossStreetCount >= 4) totalUrbanScore += 2
            reasons.add("Kavşak ($crossStreetCount)")
        }
        if (pool.hasNearbyRoundabout) {
            totalUrbanScore += 2
        }
        if (pool.hasNearbyLowSpeedSign && chosen.highway !in setOf("motorway", "motorway_link", "trunk")) {
            totalUrbanScore += 2
        }
        if (inheritedSameRoadLimit != null && inheritedSameRoadLimit <= 50) {
            totalUrbanScore += 3
        }

        if (areaCtx != null) {
            when {
                areaCtx.isUrbanSettlement -> {
                    totalUrbanScore += 4
                    if (areaCtx.placeLabel.isNotBlank()) reasons.add(areaCtx.placeLabel)
                    else reasons.add("Yerleşim içi")
                }
                areaCtx.isCityOrTownOnly && (
                    chosen.hasUrbanNameKeyword ||
                        pool.nearbyResidentialCount >= 1 ||
                        crossStreetCount >= 1 ||
                        pool.nearbyDistinctNames >= 2
                    ) -> {
                    totalUrbanScore += 3
                    if (areaCtx.placeLabel.isNotBlank()) reasons.add(areaCtx.placeLabel)
                }
                areaCtx.isRuralPlace && !chosen.hasUrbanNameKeyword -> {
                    totalUrbanScore -= 3
                    reasons.add("Kırsal alan")
                }
            }
        }

        // Guardrail: an open numbered national highway with zero residential streets, zero cross-streets,
        // and zero urban tags is intercity — never flip it to urban by accident.
        val isOpenNumberedHighway = (chosen.highway == "trunk" || chosen.highway == "primary") &&
            chosen.hasNationalHighwayRef &&
            pool.nearbyResidentialCount == 0 &&
            crossStreetCount == 0 &&
            !chosen.hasPedestrianTags &&
            areaCtx?.isUrbanSettlement != true
        if (isOpenNumberedHighway) {
            totalUrbanScore -= 5
        }
        if (chosen.highway == "trunk" && (chosen.isExpressway || (chosenExplicit ?: 0) >= 90)) {
            totalUrbanScore -= 5
        }

        val zoneUpper = chosen.zoneType.uppercase(Locale.US)
        val isUrbanDetected = when {
            chosen.highway == "motorway" || chosen.highway == "motorway_link" -> false
            zoneUpper.endsWith(":URBAN") || zoneUpper.endsWith(":LIVING_STREET") || zoneUpper.contains(":ZONE") -> true
            zoneUpper.endsWith(":RURAL") || zoneUpper.endsWith(":MOTORWAY") -> false
            chosen.highway in RESIDENTIAL_CLASS_HIGHWAYS || chosen.highway == "service" -> true
            else -> totalUrbanScore >= 3
        }

        val hasUrbanFriction = chosen.hasPedestrianTags ||
            chosen.hasUrbanNameKeyword ||
            crossStreetCount >= 2 ||
            pool.nearbyResidentialCount >= 2 ||
            pool.hasNearbyRoundabout

        val hasStrongUrbanFriction = chosen.hasTrafficCalmingOrCrossing ||
            (chosen.hasSidewalk && (crossStreetCount >= 2 || pool.nearbyResidentialCount >= 2)) ||
            (crossStreetCount >= 4 && pool.nearbyResidentialCount >= 3) ||
            (chosen.hasUrbanNameKeyword && chosen.hasPedestrianTags && !chosen.isExpressway)

        val resolvedCountry = chosen.detectedCountry ?: areaCtx?.countryCode ?: pool.fallbackCountryCode
        val hintText = when {
            chosenExplicit != null -> "Harita tabelası ($chosenExplicit)"
            inheritedSameRoadLimit != null -> "Aynı yol tabelası ($inheritedSameRoadLimit)"
            reasons.isNotEmpty() -> reasons.take(2).joinToString(" • ")
            isPhysicallyDivided -> "Fiziki bölünmüş yol"
            else -> if (isUrbanDetected) "Şehir içi yol" else "Şehir dışı yol"
        }

        return RoadSegmentSnapshot(
            explicitLimitKmh = chosenExplicit,
            inheritedLimitKmh = inheritedSameRoadLimit,
            zoneType = chosen.zoneType,
            highway = chosen.highway,
            isPhysicallyDivided = isPhysicallyDivided,
            isExpressway = chosen.isExpressway,
            hasNationalHighwayRef = chosen.hasNationalHighwayRef,
            hasUrbanFriction = hasUrbanFriction,
            hasStrongUrbanFriction = hasStrongUrbanFriction,
            isUrbanDetected = isUrbanDetected,
            roadRef = chosen.roadRef,
            roadName = chosen.roadName,
            countryCode = resolvedCountry,
            reasonHint = hintText
        )
    }

    /**
     * Detects a TRUE dual-carriageway road by finding a parallel one-way way running in the
     * opposite direction within 4–40 m laterally (same highway class, ref, or name).
     * Single one-way city streets have NO opposite twin and return false!
     */
    private fun detectParallelOppositeTwin(
        chosen: CachedWayGeom,
        chosenBearing: Float?,
        allWays: List<CachedWayGeom>
    ): Boolean {
        if (!chosen.isOnewayForward && !chosen.isOnewayReverse) return false
        val myDir = chosenBearing ?: chosen.mainBearingDeg ?: return false
        val myEffectiveDir = if (chosen.isOnewayReverse) (myDir + 180f) % 360f else myDir
        val myGroup = highwayClassGroup(chosen.highway)

        for (other in allWays) {
            if (other === chosen) continue
            if (!other.isOnewayForward && !other.isOnewayReverse) continue
            val otherDir = other.mainBearingDeg ?: continue
            val otherEffectiveDir = if (other.isOnewayReverse) (otherDir + 180f) % 360f else otherDir

            val oppositeAngle = bearingDiffDeg(myEffectiveDir, otherEffectiveDir)
            if (oppositeAngle < 145f) continue

            val sameFamily = highwayClassGroup(other.highway) == myGroup ||
                (chosen.roadRef.isNotBlank() && chosen.roadRef.equals(other.roadRef, true)) ||
                (chosen.normalizedName.isNotBlank() && chosen.normalizedName == other.normalizedName)
            if (!sameFamily) continue

            val (distToChosen, _) = nearestSegmentInfo(other.midLat, other.midLon, chosen.pointsLat, chosen.pointsLon)
            if (distToChosen in 4.0..40.0) {
                return true
            }
        }
        return false
    }

    private fun countCrossStreets(
        chosen: CachedWayGeom,
        chosenBearing: Float?,
        allWays: List<CachedWayGeom>,
        lat: Double,
        lon: Double
    ): Int {
        val myBearing = chosenBearing ?: chosen.mainBearingDeg ?: return 0
        var count = 0
        val seenNames = HashSet<String>()
        for (other in allWays) {
            if (other === chosen) continue
            if (other.highway == "service" && other.serviceType in setOf("driveway", "parking_aisle")) continue
            if (chosen.normalizedName.isNotBlank() && other.normalizedName == chosen.normalizedName) continue
            val otherBearing = other.mainBearingDeg ?: continue
            val angle = bearingDiffDeg(myBearing, otherBearing)
            val isPerpendicular = angle in 35f..145f
            if (!isPerpendicular) continue

            val (distToCar, _) = nearestSegmentInfo(lat, lon, other.pointsLat, other.pointsLon)
            if (distToCar > 85.0) continue

            val key = other.normalizedName.ifBlank { "${other.midLat.toString().take(8)}_${other.midLon.toString().take(8)}" }
            if (seenNames.add(key)) {
                count++
            }
        }
        return count
    }

    /**
     * If the exact road segment right beneath the car lacks an explicit `maxspeed` tag,
     * checks connected/nearby segments sharing the exact same road name (or same national ref)
     * and heading within 90 m so a 50 km/h city road doesn't suddenly jump to 80/90 on an untagged block.
     */
    private fun findInheritedSameRoadLimit(
        chosen: CachedWayGeom,
        chosenBearing: Float?,
        allWays: List<CachedWayGeom>,
        lat: Double,
        lon: Double
    ): Int? {
        if (chosen.normalizedName.isBlank() && !chosen.hasNationalHighwayRef) return null
        val myBearing = chosenBearing ?: chosen.mainBearingDeg
        var bestDist = Double.MAX_VALUE
        var bestLimit: Int? = null
        val myGroup = highwayClassGroup(chosen.highway)

        for (other in allWays) {
            if (other === chosen) continue
            if (highwayClassGroup(other.highway) != myGroup) continue
            val matchesIdentity = (chosen.normalizedName.isNotBlank() && chosen.normalizedName == other.normalizedName) ||
                (chosen.hasNationalHighwayRef && chosen.roadRef.equals(other.roadRef, true))
            if (!matchesIdentity) continue

            if (myBearing != null && other.mainBearingDeg != null) {
                val angle = bearingDiffDeg(myBearing, other.mainBearingDeg)
                if (angle in 45f..135f) continue
            }

            val (d, _) = nearestSegmentInfo(lat, lon, other.pointsLat, other.pointsLon)
            if (d > 90.0) continue
            val isBackward = myBearing != null && other.mainBearingDeg != null &&
                bearingDiffDeg(myBearing, other.mainBearingDeg) > 90f
            val exp = if (isBackward) (other.explicitBackward ?: other.explicitDefault)
            else (other.explicitForward ?: other.explicitDefault)

            if (exp != null && d < bestDist) {
                bestDist = d
                bestLimit = exp
            }
        }
        return bestLimit
    }

    private fun highwayClassGroup(highway: String): String = when (highway) {
        "motorway", "motorway_link" -> "motorway"
        "trunk", "trunk_link" -> "trunk"
        "primary", "primary_link" -> "primary"
        "secondary", "secondary_link" -> "secondary"
        "tertiary", "tertiary_link" -> "tertiary"
        else -> highway
    }

    private fun normalizeRoadName(raw: String): String = raw
        .trim()
        .lowercase(Locale.forLanguageTag("tr-TR"))
        .replace(Regex("""\s+"""), " ")

    private fun evaluateSnapshot(
        snap: RoadSegmentSnapshot,
        isFromLiveMap: Boolean,
        isOfflineFallback: Boolean,
        contextMode: RoadContextMode,
        urbanDividedLimitKmh: Int,
        connectionType: String = ""
    ): RoadSpeedLimitInfo {
        val profile = profileForCode(snap.countryCode)
        val effectiveUrban = when (contextMode) {
            RoadContextMode.URBAN -> true
            RoadContextMode.HIGHWAY -> false
            RoadContextMode.AUTO -> snap.isUrbanDetected
        }
        val zoneResolved = resolveZoneTypeLimit(snap.zoneType, profile, effectiveUrban, urbanDividedLimitKmh)
        val (limit, envLabel, isExplicit) = when {
            snap.explicitLimitKmh != null -> Triple(
                snap.explicitLimitKmh,
                if (effectiveUrban) "Ş.İÇİ" else "UZUN YOL",
                true
            )
            snap.inheritedLimitKmh != null -> Triple(
                snap.inheritedLimitKmh,
                if (effectiveUrban) "Ş.İÇİ" else "UZUN YOL",
                true
            )
            zoneResolved != null && contextMode == RoadContextMode.AUTO -> Triple(
                zoneResolved.first,
                zoneResolved.second,
                false
            )
            effectiveUrban -> urbanLimitForHighway(snap, profile, urbanDividedLimitKmh)
            else -> highwayLimitForHighway(snap, profile)
        }

        val roadLabel = when {
            snap.roadRef.isNotBlank() && snap.roadRef.length <= 8 -> "${snap.roadRef} • $envLabel"
            isOfflineFallback -> "$envLabel • OFFLINE"
            else -> envLabel
        }

        val classLabel = highwayDisplayLabel(snap.highway, snap.isPhysicallyDivided)

        return RoadSpeedLimitInfo(
            limitKmh = limit,
            roadLabel = roadLabel,
            isFromLiveMap = isFromLiveMap,
            isOfflineFallback = isOfflineFallback,
            isUrban = effectiveUrban,
            isExplicitSign = isExplicit,
            countryCode = profile.code,
            isPhysicallyDivided = snap.isPhysicallyDivided,
            roadClassLabel = classLabel,
            roadName = snap.roadName,
            reasonHint = snap.reasonHint,
            connectionType = connectionType
        )
    }

    /**
     * Conservative, law-accurate urban speed resolution:
     * - Default inside ANY city/town worldwide is `profile.urbanNormal` (50 km/h in TR/EU) —
     *   even on one-way streets, 4-lane avenues, `secondary`, and ordinary divided `primary` boulevards!
     * - Only true `trunk` / explicit `expressway`/`motorroad` / low-friction physically divided
     *   numbered national highways (`D-400`, `D-817`, `E-91`, etc.) use `urbanDividedLimitKmh`.
     */
    private fun urbanLimitForHighway(
        snap: RoadSegmentSnapshot,
        profile: CountrySpeedProfile,
        userUrbanDividedKmh: Int
    ): Triple<Int, String, Boolean> {
        val urbanDivided = if (profile.code == "TR") userUrbanDividedKmh.coerceIn(40, 110) else profile.urbanDivided
        return when (snap.highway) {
            "motorway", "motorway_link" -> Triple(profile.motorway, "OTOYOL", false)
            "trunk", "trunk_link" -> {
                if (snap.hasStrongUrbanFriction) {
                    Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
                } else {
                    Triple(urbanDivided, "Ş.İÇİ BÖLÜNMÜŞ", false)
                }
            }
            "primary", "primary_link" -> {
                val qualifiesForUrbanDivided = snap.isPhysicallyDivided &&
                    !snap.hasUrbanFriction &&
                    (snap.isExpressway || snap.hasNationalHighwayRef)
                if (qualifiesForUrbanDivided) {
                    Triple(urbanDivided, "Ş.İÇİ BÖLÜNMÜŞ", false)
                } else {
                    Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
                }
            }
            "secondary", "secondary_link" -> {
                // Urban secondary streets NEVER jump to 80/82/90 without an explicit sign!
                Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
            }
            "service" -> Triple(minOf(30, profile.urbanNormal), "ARA YOL", false)
            "living_street" -> Triple(profile.livingStreet, "YAYA BÖLGESİ", false)
            else -> Triple(profile.urbanNormal, "ŞEHİR İÇİ", false)
        }
    }

    private fun highwayLimitForHighway(
        snap: RoadSegmentSnapshot,
        profile: CountrySpeedProfile
    ): Triple<Int, String, Boolean> = when (snap.highway) {
        "motorway", "motorway_link" -> Triple(profile.motorway, "OTOYOL", false)
        "trunk", "trunk_link" -> {
            if (snap.isPhysicallyDivided) Triple(profile.trunk, "BÖLÜNMÜŞ YOL", false)
            else Triple(profile.ruralSingle, "DEVLET YOLU", false)
        }
        "primary", "primary_link" -> {
            if (snap.isPhysicallyDivided) Triple(profile.ruralDivided, "BÖLÜNMÜŞ YOL", false)
            else Triple(profile.ruralSingle, "DEVLET YOLU", false)
        }
        "secondary", "secondary_link" -> {
            if (snap.isPhysicallyDivided) Triple(profile.ruralDivided, "BÖLÜNMÜŞ YOL", false)
            else Triple(profile.ruralSingle, "İL YOLU", false)
        }
        "tertiary", "tertiary_link" -> Triple(profile.ruralSingle, "UZUN YOL", false)
        "service" -> Triple(minOf(30, profile.urbanNormal), "ARA YOL", false)
        "living_street" -> Triple(profile.livingStreet, "YERLEŞİM", false)
        else -> Triple(profile.urbanNormal, "YERLEŞİM", false)
    }

    private fun highwayDisplayLabel(highway: String, isPhysicallyDivided: Boolean): String {
        val base = when (highway) {
            "motorway", "motorway_link" -> "Otoyol"
            "trunk", "trunk_link" -> "Ekspres/Ana Arter"
            "primary", "primary_link" -> "Ana Yol"
            "secondary", "secondary_link" -> "Cadde/Bağlantı"
            "tertiary", "tertiary_link" -> "Ara Ana Yol"
            "residential" -> "Sokak"
            "living_street" -> "Yaya Bölgesi"
            "service" -> "Servis Yolu"
            else -> "Yol"
        }
        return if (isPhysicallyDivided && highway != "motorway") "$base • Bölünmüş" else base
    }

    private fun resolveZoneTypeLimit(
        zoneType: String,
        fallbackProfile: CountrySpeedProfile,
        effectiveUrban: Boolean,
        userUrbanDividedKmh: Int
    ): Pair<Int, String>? {
        val cleaned = zoneType.trim().uppercase(Locale.US)
        if (cleaned.isBlank() || !cleaned.contains(":")) return null
        val parts = cleaned.split(":", limit = 2)
        val country = profileForCode(parts[0]).takeIf { parts[0].length == 2 } ?: fallbackProfile
        val kind = parts[1]
        return when {
            kind == "MOTORWAY" -> country.motorway to "OTOYOL"
            kind == "TRUNK" || kind == "NSL_DUAL" || kind == "EXPRESSWAY" -> {
                if (effectiveUrban) {
                    val urbanDiv = if (country.code == "TR") userUrbanDividedKmh.coerceIn(40, 110) else country.urbanDivided
                    urbanDiv to "Ş.İÇİ BÖLÜNMÜŞ"
                } else {
                    country.trunk to "BÖLÜNMÜŞ YOL"
                }
            }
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
        val cleaned = raw.trim().uppercase(Locale.US)
        if (cleaned.isBlank()) return null
        val num = Regex("""\d{2,3}""").find(cleaned)?.value?.toIntOrNull() ?: return null
        val kmh = if (cleaned.contains("MPH")) (num * 1.60934f).roundToInt() else num
        return kmh.takeIf { it in 20..180 }
    }
}
