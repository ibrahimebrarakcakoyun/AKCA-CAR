package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GpsTelemetry
import com.example.system.RoadSpeedLimitService
import com.example.system.launchDefaultMapApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private const val DEFAULT_LAT = 41.0082
private const val DEFAULT_LON = 28.9784
private const val TILE_DP = 256f

private object NativeMapTileCache {
    private val memory = object : LruCache<String, ImageBitmap>(110) {}
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun getMemory(key: String): ImageBitmap? = synchronized(memory) { memory.get(key) }

    fun putMemory(key: String, bitmap: ImageBitmap) {
        synchronized(memory) { memory.put(key, bitmap) }
    }

    private fun tileFile(context: Context, key: String): File {
        val dir = File(context.cacheDir, "map_tiles")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$key.png")
    }

    fun readDisk(context: Context, key: String): ImageBitmap? = runCatching {
        val file = tileFile(context, key)
        if (!file.exists() || file.length() < 64L) return null
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val img = bmp.asImageBitmap()
        putMemory(key, img)
        img
    }.getOrNull()

    suspend fun fetchTile(
        context: Context,
        isLight: Boolean,
        z: Int,
        x: Int,
        y: Int,
        allowNetwork: Boolean
    ): ImageBitmap? {
        val styleKey = if (isLight) "l" else "d"
        val key = "${styleKey}_${z}_${x}_${y}"
        getMemory(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            readDisk(context, key)?.let { return@withContext it }
            if (!allowNetwork) return@withContext null
            if (!inFlight.add(key)) return@withContext null
            try {
                val primaryUrl = if (isLight) {
                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png"
                } else {
                    "https://a.basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
                }
                val fallbackUrl = "https://tile.openstreetmap.org/$z/$x/$y.png"
                val bytes = downloadBytes(primaryUrl) ?: downloadBytes(fallbackUrl) ?: return@withContext null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                runCatching { tileFile(context, key).writeBytes(bytes) }
                val img = bmp.asImageBitmap()
                putMemory(key, img)
                img
            } finally {
                inFlight.remove(key)
            }
        }
    }

    private fun downloadBytes(urlString: String): ByteArray? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 6000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AKCA-CAR-Launcher/1.0 (Android)")
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

private fun lonToWorldX(lon: Double, z: Int, tilePx: Float): Double =
    (lon + 180.0) / 360.0 * 2.0.pow(z) * tilePx

private fun latToWorldY(lat: Double, z: Int, tilePx: Float): Double {
    val r = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * 2.0.pow(z) * tilePx
}

private fun worldXToLon(x: Double, z: Int, tilePx: Float): Double =
    x / (2.0.pow(z) * tilePx) * 360.0 - 180.0

private fun worldYToLat(y: Double, z: Int, tilePx: Float): Double {
    val n = PI - 2.0 * PI * y / (2.0.pow(z) * tilePx)
    return Math.toDegrees(atan(0.5 * (exp(n) - exp(-n)))).coerceIn(-85.0, 85.0)
}

/**
 * 100% Native Jetpack Compose Slippy Map (ZERO WebView — immune to Chromium renderer crashes!).
 *
 * Uses CartoDB Dark Matter / Voyager HTTPS tiles with OpenStreetMap fallback, in-memory + disk
 * caching (so previously driven roads remain visible offline), smooth touch pan & zoom, rotating
 * vehicle marker, Wi-Fi/Bluetooth/USB/Ethernet/VPN/Cellular detection, and a 1-tap launcher for
 * the user's chosen default map app.
 */
@Composable
fun EmbeddedLiveMapPanel(
    gps: GpsTelemetry,
    defaultMapAppPackage: String,
    defaultMapAppLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
    isLightMap: Boolean = false,
    shape: Shape = RoundedCornerShape(18.dp),
    borderStroke: BorderStroke? = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    compact: Boolean = false,
    showOverlayControls: Boolean = true,
    onRequestGps: (() -> Unit)? = null,
    onOpenMapApp: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val tilePx = remember(density) { (TILE_DP * (density.density / 2f).coerceIn(0.85f, 1.35f)).coerceIn(192f, 320f) }

    var isOnline by remember { mutableStateOf(false) }
    var netLabel by remember { mutableStateOf("Kontrol ediliyor") }
    var zoomLevel by remember { mutableIntStateOf(if (compact) 14 else 15) }
    var followCar by remember { mutableStateOf(true) }

    val hasFix = gps.hasFix && !(gps.latitude == 0.0 && gps.longitude == 0.0)
    val carLat = if (hasFix) gps.latitude else DEFAULT_LAT
    val carLon = if (hasFix) gps.longitude else DEFAULT_LON
    val bearing = if (hasFix) gps.bearingDegrees else 0f

    var centerLat by remember { mutableDoubleStateOf(carLat) }
    var centerLon by remember { mutableDoubleStateOf(carLon) }
    var canvasWidthPx by remember { mutableIntStateOf(0) }
    var canvasHeightPx by remember { mutableIntStateOf(0) }
    var tileVersion by remember { mutableIntStateOf(0) }

    // Keep map centered on vehicle when follow mode is active
    LaunchedEffect(carLat, carLon, followCar) {
        if (followCar) {
            centerLat = carLat
            centerLon = carLon
        }
    }

    // Monitor live network across Wi-Fi, Bluetooth, USB, Ethernet, VPN, and Cellular
    LaunchedEffect(Unit) {
        var wasOnline = false
        while (true) {
            val (online, type) = RoadSpeedLimitService.detectNetworkInfo(context)
            isOnline = online
            netLabel = if (online) type else "Çevrimdışı"
            if (online && !wasOnline) {
                tileVersion++
            }
            wasOnline = online
            delay(4000L)
        }
    }

    // Compute visible tile keys & load missing tiles asynchronously
    val visibleTiles = remember(centerLat, centerLon, zoomLevel, canvasWidthPx, canvasHeightPx, tilePx) {
        if (canvasWidthPx <= 0 || canvasHeightPx <= 0) return@remember emptyList<Triple<Int, Int, Int>>()
        val cx = lonToWorldX(centerLon, zoomLevel, tilePx)
        val cy = latToWorldY(centerLat, zoomLevel, tilePx)
        val left = cx - canvasWidthPx / 2.0
        val top = cy - canvasHeightPx / 2.0
        val tx0 = floor(left / tilePx).toInt()
        val tx1 = floor((left + canvasWidthPx) / tilePx).toInt()
        val ty0 = floor(top / tilePx).toInt()
        val ty1 = floor((top + canvasHeightPx) / tilePx).toInt()
        val maxT = 1 shl zoomLevel
        buildList {
            for (tx in tx0..tx1) {
                for (ty in ty0..ty1) {
                    if (ty in 0 until maxT) {
                        val wtx = ((tx % maxT) + maxT) % maxT
                        add(Triple(zoomLevel, wtx, ty))
                    }
                }
            }
        }
    }

    var hasAnyLoadedTile by remember { mutableStateOf(false) }

    LaunchedEffect(visibleTiles, isOnline, isLightMap, tileVersion) {
        if (visibleTiles.isEmpty()) return@LaunchedEffect
        val stylePrefix = if (isLightMap) "l" else "d"
        var anyFound = false
        val missing = visibleTiles.filter { (z, x, y) ->
            val found = NativeMapTileCache.getMemory("${stylePrefix}_${z}_${x}_${y}") != null
            if (found) anyFound = true
            !found
        }
        if (anyFound) hasAnyLoadedTile = true
        if (missing.isEmpty()) return@LaunchedEffect

        val loaded = withContext(Dispatchers.IO) {
            missing.map { (z, x, y) ->
                async {
                    NativeMapTileCache.fetchTile(context, isLightMap, z, x, y, allowNetwork = isOnline) != null
                }
            }.awaitAll()
        }
        if (loaded.any { it }) {
            hasAnyLoadedTile = true
            tileVersion++
        }
    }

    val openExternalMap: () -> Unit = {
        if (onOpenMapApp != null) {
            onOpenMapApp()
        } else {
            launchDefaultMapApp(
                context = context,
                packageName = defaultMapAppPackage,
                latitude = if (hasFix) gps.latitude else null,
                longitude = if (hasFix) gps.longitude else null,
                label = "Konumum"
            )
        }
    }

    val mapBgColor = if (isLightMap) Color(0xFFE5E9F0) else Color(0xFF0A0F18)
    val gridColor = if (isLightMap) Color(0xFFCBD5E1) else Color(0xFF1E293B)

    Surface(
        shape = shape,
        color = mapBgColor,
        border = borderStroke,
        modifier = modifier
            .clip(shape)
            .onSizeChanged {
                canvasWidthPx = it.width
                canvasHeightPx = it.height
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val renderVersion = tileVersion
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(zoomLevel, tilePx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            followCar = false
                            val cx = lonToWorldX(centerLon, zoomLevel, tilePx) - dragAmount.x
                            val cy = latToWorldY(centerLat, zoomLevel, tilePx) - dragAmount.y
                            centerLon = worldXToLon(cx, zoomLevel, tilePx)
                            centerLat = worldYToLat(cy, zoomLevel, tilePx)
                        }
                    }
            ) {
                // Reference renderVersion so newly downloaded tiles trigger a clean redraw
                @Suppress("UNUSED_VARIABLE")
                val v = renderVersion

                val w = size.width
                val h = size.height
                val cx = lonToWorldX(centerLon, zoomLevel, tilePx)
                val cy = latToWorldY(centerLat, zoomLevel, tilePx)
                val left = cx - w / 2.0
                val top = cy - h / 2.0

                // Subtle placeholder grid behind tiles
                val step = (tilePx / 2f).coerceAtLeast(64f)
                var gx = (-(left % step)).toFloat()
                while (gx < w) {
                    drawLine(gridColor.copy(alpha = 0.45f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    gx += step
                }
                var gy = (-(top % step)).toFloat()
                while (gy < h) {
                    drawLine(gridColor.copy(alpha = 0.45f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    gy += step
                }

                // Draw cached Slippy Map tiles
                val tx0 = floor(left / tilePx).toInt()
                val tx1 = floor((left + w) / tilePx).toInt()
                val ty0 = floor(top / tilePx).toInt()
                val ty1 = floor((top + h) / tilePx).toInt()
                val maxT = 1 shl zoomLevel
                val stylePrefix = if (isLightMap) "l" else "d"
                val tileSizeInt = tilePx.roundToInt() + 1

                for (tx in tx0..tx1) {
                    for (ty in ty0..ty1) {
                        if (ty !in 0 until maxT) continue
                        val wtx = ((tx % maxT) + maxT) % maxT
                        val bmp = NativeMapTileCache.getMemory("${stylePrefix}_${zoomLevel}_${wtx}_${ty}") ?: continue
                        val dstX = (tx * tilePx - left).roundToInt()
                        val dstY = (ty * tilePx - top).roundToInt()
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(tileSizeInt, tileSizeInt)
                        )
                    }
                }

                // Draw vehicle GPS pulse ring & rotating arrow
                val carX = (lonToWorldX(carLon, zoomLevel, tilePx) - left).toFloat()
                val carY = (latToWorldY(carLat, zoomLevel, tilePx) - top).toFloat()
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = 22.dp.toPx(),
                    center = Offset(carX, carY)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.72f),
                    radius = 22.dp.toPx(),
                    center = Offset(carX, carY),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                rotate(degrees = bearing, pivot = Offset(carX, carY)) {
                    val s = 12.dp.toPx()
                    val arrow = Path().apply {
                        moveTo(carX, carY - s)
                        lineTo(carX + s * 0.78f, carY + s * 0.85f)
                        lineTo(carX, carY + s * 0.42f)
                        lineTo(carX - s * 0.78f, carY + s * 0.85f)
                        close()
                    }
                    drawPath(arrow, color = accent)
                    drawPath(
                        arrow,
                        color = if (isLightMap) Color(0xFF0F172A) else Color.White,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // Offline fallback banner (shown prominently only when offline AND no tiles cached yet)
            if (!isOnline && !hasAnyLoadedTile) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xB805080F))
                        .clickable { openExternalMap() }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = "İnternet yok",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(if (compact) 20.dp else 26.dp)
                        )
                        Text(
                            text = if (compact) "Çevrimdışı" else "Harita Çevrimdışı",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (!compact) {
                            Text(
                                text = "Wi-Fi / Bluetooth internet bağlanınca yüklenir",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 2
                            )
                        }
                        if (defaultMapAppLabel.isNotBlank() || !compact) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.25f),
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = defaultMapAppLabel.ifBlank { "Harita Aç" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Top status pill (connection type + GPS status)
            if (showOverlayControls) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (compact) 6.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC0A0E17),
                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                                contentDescription = netLabel,
                                tint = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    isOnline && compact -> netLabel.take(6)
                                    isOnline -> netLabel
                                    hasAnyLoadedTile -> "Önbellek"
                                    else -> "Çevrimdışı"
                                },
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (!hasFix && !compact) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xCCF59E0B).copy(alpha = 0.85f),
                            modifier = Modifier.clickable { onRequestGps?.invoke() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GpsFixed,
                                    contentDescription = "GPS bekleniyor",
                                    tint = Color(0xFF0A0E17),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "GPS Bekleniyor",
                                    fontSize = 10.sp,
                                    color = Color(0xFF0A0E17),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Zoom, recenter, and 1-tap launch default map app controls
            if (showOverlayControls) {
                if (compact) {
                    Surface(
                        onClick = openExternalMap,
                        shape = CircleShape,
                        color = Color(0xCC0A0E17),
                        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(48.dp)
                            .testTag("embedded_map_open_compact_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Varsayılan Haritada Aç",
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC0A0E17),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel + 1).coerceAtMost(18) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Yakınlaştır", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC0A0E17),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            IconButton(
                                onClick = { zoomLevel = (zoomLevel - 1).coerceAtLeast(3) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Uzaklaştır", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC0A0E17),
                            border = BorderStroke(0.7.dp, accent.copy(alpha = 0.55f))
                        ) {
                            IconButton(
                                onClick = {
                                    followCar = true
                                    centerLat = carLat
                                    centerLon = carLon
                                    if (!hasFix) onRequestGps?.invoke()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = "Konuma Odaklan", tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasFix) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xBB0A0E17)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.4f, %.4f", carLat, carLon),
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Box(modifier = Modifier.size(1.dp))
                        }

                        Surface(
                            onClick = openExternalMap,
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.9f),
                            modifier = Modifier.testTag("embedded_map_open_default_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = null,
                                    tint = Color(0xFF0A0E17),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = defaultMapAppLabel.ifBlank { "Harita Aç" },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0A0E17),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
