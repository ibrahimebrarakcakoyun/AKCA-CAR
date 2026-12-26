package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CockpitConfig
import com.example.model.DockSlotConfig
import com.example.system.ObdDeviceOption
import com.example.system.RoadSpeedLimitService
import com.example.system.launchDefaultMapApp
import com.example.ui.components.CarSilhouetteFxOverlay
import com.example.ui.components.ClockAndMusicHeaderChip
import com.example.ui.components.CompactTopActions
import com.example.ui.components.DashboardTelemetrySnapshot
import com.example.ui.components.GearBadgePill
import com.example.ui.components.ObdDevicePickerDialog
import com.example.ui.components.OverspeedWarningBanner
import com.example.ui.components.SignatureThemeDockBar
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.formatClockTime
import com.example.ui.components.formatTurkishDate
import com.example.ui.components.iconForDockApp
import com.example.ui.components.resolveDashboardTelemetry
import com.example.ui.components.resolveLightsOn
import com.example.ui.components.resolveNowPlayingSummary
import com.example.viewmodel.CockpitUiState
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Common callback bundle shared by all 22 integrated cockpit themes.
 */
data class CockpitThemeActions(
    val onRequestGps: () -> Unit,
    val onOpenApps: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenThemes: () -> Unit,
    val onOpenMedia: () -> Unit,
    val onPlayPause: () -> Unit,
    val onPrevTrack: () -> Unit,
    val onNextTrack: () -> Unit,
    val onVolumeChange: (Int) -> Unit,
    val onResetTrip: () -> Unit,
    val onDockSlotClick: (DockSlotConfig) -> Unit,
    val onCustomizeDock: () -> Unit,
    val onConnectObd: (String, String) -> Unit,
    val onDisconnectObd: () -> Unit,
    val onListPairedObd: () -> List<ObdDeviceOption>,
    val onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit
)

/**
 * Shared scaffold frame enforcing AKCA CAR standing rules across all 22 new themes:
 * - Edge-to-edge status/nav bar insets
 * - Persistent Clock + Now-Playing Music header chip (tappable to open media)
 * - Live network badge (Wi-Fi / Bluetooth / USB / Cellular aware)
 * - Overspeed banner whenever speed > limit + tolerance
 * - Persistent customizable Dock bar (`SignatureThemeDockBar`) at bottom
 * - Integrated OBD Bluetooth picker dialog
 */
@Composable
fun CockpitShowcaseScaffold(
    uiState: CockpitUiState,
    accent: Color,
    secondaryAccent: Color,
    bgBrush: Brush,
    actions: CockpitThemeActions,
    showBottomDockBar: Boolean = true,
    content: @Composable (
        telemetry: DashboardTelemetrySnapshot,
        clockText: String,
        dateText: String,
        songTitle: String,
        songSubtitle: String,
        isOnline: Boolean,
        netLabel: String,
        openDefaultMap: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val cfg = uiState.config
    val telemetry = resolveDashboardTelemetry(uiState)
    val clockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h, cfg.showSeconds) {
        formatClockTime(uiState.currentTimeMillis, cfg.clock24h, cfg.showSeconds)
    }
    val dateText = remember(uiState.currentTimeMillis / 60_000) {
        formatTurkishDate(uiState.currentTimeMillis, "d MMM EEE")
    }
    val (songTitle, songSubtitle) = resolveNowPlayingSummary(uiState)
    var showObdDialog by remember { mutableStateOf(false) }

    var isOnline by remember { mutableStateOf(false) }
    var netLabel by remember { mutableStateOf("...") }
    LaunchedEffect(Unit) {
        while (true) {
            val (on, type) = RoadSpeedLimitService.detectNetworkInfo(context)
            isOnline = on
            netLabel = if (on) type else "Çevrimdışı"
            delay(6000L)
        }
    }

    val openDefaultMap: () -> Unit = {
        val gps = uiState.gpsTelemetry
        val hasFix = gps.hasFix && !(gps.latitude == 0.0 && gps.longitude == 0.0)
        launchDefaultMapApp(
            context = context,
            packageName = cfg.defaultMapAppPackage,
            latitude = if (hasFix) gps.latitude else null,
            longitude = if (hasFix) gps.longitude else null,
            label = "Konumum"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Mandatory Top Bar: Clock + Music Info + Net Status + Date + OBD/Apps/Themes/Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClockAndMusicHeaderChip(
                    clockText = clockText,
                    songTitle = songTitle,
                    songSubtitle = songSubtitle,
                    isPlaying = uiState.isMediaPlaying,
                    accent = accent,
                    tint = Color.White,
                    onOpenMedia = actions.onOpenMedia,
                    compact = true,
                    surfaceColor = Color.Black.copy(alpha = 0.42f),
                    borderColor = accent.copy(alpha = 0.34f),
                    modifier = Modifier.weight(1f, fill = false)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(
                        0.7.dp,
                        if (isOnline) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFFF59E0B).copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            contentDescription = netLabel,
                            tint = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = netLabel.take(10),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Text(
                    text = dateText,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1
                )

                CompactTopActions(
                    isObdConnected = uiState.obdTelemetry.isConnected,
                    tint = Color.White,
                    accent = accent,
                    onOpenObd = { showObdDialog = true },
                    onOpenApps = actions.onOpenApps,
                    onOpenThemes = actions.onOpenThemes,
                    onOpenSettings = actions.onOpenSettings
                )
            }

            if (telemetry.isOverspeed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OverspeedWarningBanner()
                }
            }

            // Main theme canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                content(telemetry, clockText, dateText, songTitle, songSubtitle, isOnline, netLabel, openDefaultMap)
            }

            // Persistent customizable Dock bar (all non-focus themes)
            if (showBottomDockBar) {
                SignatureThemeDockBar(
                    items = cfg.dockItems,
                    iconShape = cfg.iconShape,
                    iconSizeDp = cfg.dockIconSizeDp,
                    verticalPaddingDp = cfg.dockVerticalPaddingDp,
                    itemSpacingDp = cfg.dockItemSpacingDp,
                    showLabels = cfg.showDockLabels,
                    isPlaying = uiState.isMediaPlaying,
                    accent = accent,
                    onSlotClick = actions.onDockSlotClick,
                    onCustomizeDock = actions.onCustomizeDock,
                    onOpenMedia = actions.onOpenMedia,
                    onPrevTrack = actions.onPrevTrack,
                    onPlayPause = actions.onPlayPause,
                    onNextTrack = actions.onNextTrack,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (showObdDialog) {
            ObdDevicePickerDialog(
                obdTelemetry = uiState.obdTelemetry,
                onListPaired = actions.onListPairedObd,
                onConnect = actions.onConnectObd,
                onDisconnect = actions.onDisconnectObd,
                onDismiss = { showObdDialog = false }
            )
        }
    }
}

/**
 * Custom angled shapes used in Glass2, S5, N7, Line, 3D Glass themes.
 */
fun angledWingShape(slantLeft: Boolean = true, slantFraction: Float = 0.14f): Shape = GenericShape { size, _ ->
    val s = size.width * slantFraction
    if (slantLeft) {
        moveTo(0f, 0f)
        lineTo(size.width, s * 0.55f)
        lineTo(size.width - s * 0.45f, size.height - s * 0.35f)
        lineTo(0f, size.height)
    } else {
        moveTo(0f, s * 0.55f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(s * 0.45f, size.height - s * 0.35f)
    }
    close()
}

fun hexPortalShape(cutFraction: Float = 0.14f): Shape = GenericShape { size, _ ->
    val cx = size.width * cutFraction
    val cy = size.height * cutFraction
    moveTo(cx, 0f)
    lineTo(size.width - cx, 0f)
    lineTo(size.width, cy)
    lineTo(size.width, size.height - cy)
    lineTo(size.width - cx, size.height)
    lineTo(cx, size.height)
    lineTo(0f, size.height - cy)
    lineTo(0f, cy)
    close()
}

fun octagonHudShape(): Shape = GenericShape { size, _ ->
    val c = size.minDimension * 0.16f
    moveTo(c, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height - c)
    lineTo(size.width - c, size.height)
    lineTo(c, size.height)
    lineTo(0f, size.height - c)
    lineTo(0f, c)
    close()
}

/**
 * Animated rainbow spectrum equalizer bars (gentle idle breath when paused, energetic when playing).
 */
@Composable
fun RainbowEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 28,
    accentOverride: Color? = null
) {
    val infinite = rememberInfiniteTransition(label = "rainbow_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(if (isPlaying) 900 else 2800, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = 2.dp.toPx()
        val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val center = (barCount - 1) / 2f

        for (i in 0 until barCount) {
            val dist = abs(i - center) / center.coerceAtLeast(1f)
            val env = (1f - dist * 0.72f).coerceIn(0.22f, 1f)
            val wave = if (isPlaying) {
                (0.45f + 0.55f * abs(sin(phase + i * 0.55f) * cos(phase * 0.7f - i * 0.3f)))
            } else {
                0.18f + 0.14f * abs(sin(phase + i * 0.35f))
            }
            val barH = (h * env * wave).coerceAtLeast(3f)
            val hue = (i.toFloat() / barCount.toFloat()) * 320f
            val color = accentOverride?.copy(alpha = 0.72f + 0.28f * env)
                ?: Color.hsv(hue = hue, saturation = 0.88f, value = 1f)

            val x = i * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, h - barH),
                size = Size(barW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)
            )
            // Subtle reflection shadow at base
            drawRect(
                color = color.copy(alpha = 0.18f),
                topLeft = Offset(x, h - barH * 0.25f),
                size = Size(barW, barH * 0.25f)
            )
        }
    }
}

/**
 * Crisp analog watch dial with customizable ring, numerals, tick marks, and smooth hands.
 */
@Composable
fun AnalogClockDial(
    timeMillis: Long,
    accent: Color,
    modifier: Modifier = Modifier,
    ringColor: Color = accent,
    bgColor: Color = Color(0xFF070A10),
    showNumerals: Boolean = true,
    showDigitalTime: String? = null
) {
    val cal = remember(timeMillis / 1000) {
        Calendar.getInstance().apply { this.timeInMillis = timeMillis }
    }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), bgColor),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.9f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = r * 0.72f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )

            // 60 tick marks
            for (i in 0 until 60) {
                val isMajor = i % 5 == 0
                val ang = Math.toRadians(i * 6.0 - 90.0)
                val inner = r * if (isMajor) 0.84f else 0.91f
                val outer = r * 0.96f
                drawLine(
                    color = if (isMajor) Color.White.copy(alpha = 0.92f) else accent.copy(alpha = 0.45f),
                    start = Offset(cx + (inner * cos(ang)).toFloat(), cy + (inner * sin(ang)).toFloat()),
                    end = Offset(cx + (outer * cos(ang)).toFloat(), cy + (outer * sin(ang)).toFloat()),
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            if (showNumerals) {
                val paint = Paint().apply {
                    isAntiAlias = true
                    color = Color.White.toArgb()
                    textSize = (r * 0.18f).coerceIn(14f, 42f)
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                for (n in 1..12) {
                    val ang = Math.toRadians(n * 30.0 - 90.0)
                    val tx = cx + (r * 0.70f * cos(ang)).toFloat()
                    val ty = cy + (r * 0.70f * sin(ang)).toFloat() + paint.textSize * 0.36f
                    drawContext.canvas.nativeCanvas.drawText(n.toString(), tx, ty, paint)
                }
            }

            // Hour hand
            val hrAng = Math.toRadians(((hour + minute / 60.0) * 30.0) - 90.0)
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx + (r * 0.48f * cos(hrAng)).toFloat(), cy + (r * 0.48f * sin(hrAng)).toFloat()),
                strokeWidth = 4.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Minute hand
            val minAng = Math.toRadians(((minute + second / 60.0) * 6.0) - 90.0)
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(cx, cy),
                end = Offset(cx + (r * 0.68f * cos(minAng)).toFloat(), cy + (r * 0.68f * sin(minAng)).toFloat()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Second hand
            val secAng = Math.toRadians((second * 6.0) - 90.0)
            drawLine(
                color = accent,
                start = Offset(cx - (r * 0.12f * cos(secAng)).toFloat(), cy - (r * 0.12f * sin(secAng)).toFloat()),
                end = Offset(cx + (r * 0.76f * cos(secAng)).toFloat(), cy + (r * 0.76f * sin(secAng)).toFloat()),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = accent, radius = 5.dp.toPx(), center = Offset(cx, cy))
        }
        if (showDigitalTime != null) {
            Text(
                text = showDigitalTime,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
            )
        }
    }
}

/**
 * Crisp analog speedometer dial (0–200/220 km/h) with glowing progress arc, tick marks, needle,
 * centered digital readout, AND speedometer-anchored GearBadgePill (`TAHMİNİ` when OBD disconnected).
 */
@Composable
fun AnalogSpeedometerDial(
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    modifier: Modifier = Modifier,
    maxScale: Float = 220f,
    showLimitSign: Boolean = true,
    gearVisible: Boolean = true
) {
    val speed = telemetry.displayedSpeed.coerceIn(0f, maxScale)
    val frac = (speed / maxScale).coerceIn(0f, 1f)
    val dialColor = if (telemetry.isOverspeed) Color(0xFFEF4444) else accent

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 6.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            val startDeg = 135f
            val sweepDeg = 270f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dialColor.copy(alpha = 0.2f), Color(0xFF06090F)),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = dialColor.copy(alpha = 0.72f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5.dp.toPx())
            )
            // Track arc
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(cx - r * 0.88f, cy - r * 0.88f),
                size = Size(r * 1.76f, r * 1.76f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            // Active speed arc
            drawArc(
                color = dialColor,
                startAngle = startDeg,
                sweepAngle = sweepDeg * frac,
                useCenter = false,
                topLeft = Offset(cx - r * 0.88f, cy - r * 0.88f),
                size = Size(r * 1.76f, r * 1.76f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            // Ticks
            val majorCount = 11
            for (i in 0..(majorCount * 2)) {
                val isMajor = i % 2 == 0
                val ang = Math.toRadians((startDeg + (i.toFloat() / (majorCount * 2)) * sweepDeg).toDouble())
                val inner = r * if (isMajor) 0.72f else 0.79f
                val outer = r * 0.84f
                drawLine(
                    color = if (isMajor) Color.White.copy(alpha = 0.88f) else dialColor.copy(alpha = 0.5f),
                    start = Offset(cx + (inner * cos(ang)).toFloat(), cy + (inner * sin(ang)).toFloat()),
                    end = Offset(cx + (outer * cos(ang)).toFloat(), cy + (outer * sin(ang)).toFloat()),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx()
                )
            }
            // Needle
            val nAng = Math.toRadians((startDeg + frac * sweepDeg).toDouble())
            drawLine(
                color = if (telemetry.isOverspeed) Color(0xFFFB7185) else dialColor,
                start = Offset(cx, cy),
                end = Offset(cx + (r * 0.70f * cos(nAng)).toFloat(), cy + (r * 0.70f * sin(nAng)).toFloat()),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(cx, cy))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = telemetry.displayedSpeed.roundToInt().toString(),
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                maxLines = 1
            )
            Text(
                text = telemetry.speedUnitLabel,
                fontSize = 10.sp,
                color = dialColor.copy(alpha = 0.9f),
                fontWeight = FontWeight.Bold
            )
            if (gearVisible && telemetry.gearText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                GearBadgePill(
                    gearText = telemetry.gearText,
                    isEstimated = telemetry.isGearEstimated,
                    accent = dialColor,
                    compact = true
                )
            }
        }

        if (showLimitSign) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                SpeedLimitSignBadge(
                    limitKmh = telemetry.limitKmh,
                    roadLabel = "",
                    isOverspeed = telemetry.isOverspeed,
                    sizeDp = 50.dp
                )
            }
        }
    }
}

/**
 * Rear-view car silhouette stage with xenon lights, red LED taillights, speed-reactive highway streaks,
 * and honest manual door/trunk/hazard preview animations via [CarSilhouetteFxOverlay].
 */
@Composable
fun RearCarPerspectiveStage(
    uiState: CockpitUiState,
    speedKmh: Float,
    accent: Color,
    modifier: Modifier = Modifier,
    gridColor: Color = accent.copy(alpha = 0.35f)
) {
    val cfg = uiState.config
    val isDark = isSystemInDarkTheme()
    val lightsOn = resolveLightsOn(cfg, isDark, uiState.currentTimeMillis)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Perspective glowing highway grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.44f
            for (i in -6..6) {
                val bottomX = w * 0.5f + i * (w * 0.12f)
                val topX = w * 0.5f + i * (w * 0.015f)
                drawLine(
                    color = gridColor,
                    start = Offset(topX, horizonY),
                    end = Offset(bottomX, h),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
            for (j in 0..5) {
                val t = (j / 5f)
                val y = horizonY + (h - horizonY) * (t * t)
                drawLine(
                    color = gridColor.copy(alpha = 0.25f + t * 0.6f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        // Rear car coupe photo from bundled drawable + live CarSilhouetteFxOverlay
        Image(
            painter = painterResource(R.drawable.img_wp_digital_cluster),
            contentDescription = "Araç silüeti",
            contentScale = ContentScale.Crop,
            alpha = 0.86f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent, Color.Black.copy(alpha = 0.35f))
                    )
                )
        )
        CarSilhouetteFxOverlay(
            speedKmh = speedKmh,
            lightsOn = lightsOn,
            leftDoorOpen = cfg.vehicleLeftDoorOpen,
            rightDoorOpen = cfg.vehicleRightDoorOpen,
            trunkOpen = cfg.vehicleTrunkOpen,
            hazardsOn = cfg.vehicleHazardsOn,
            accent = accent,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Album art + live track info + optional embedded play/pause/prev/next controls.
 */
@Composable
fun ThemeAlbumArtCard(
    uiState: CockpitUiState,
    accent: Color,
    actions: CockpitThemeActions,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    showControls: Boolean = true,
    showEqualizer: Boolean = false
) {
    val (title, subtitle) = resolveNowPlayingSummary(uiState)
    val artBitmap = remember(uiState.nowPlaying.albumArt) {
        uiState.nowPlaying.albumArt?.asImageBitmap()
    }

    Surface(
        shape = shape,
        color = Color(0xFF0A0E17).copy(alpha = 0.86f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = actions.onOpenMedia)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.34f), Color(0xFF060910))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.55f),
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showEqualizer) {
                    RainbowEqualizerBars(
                        isPlaying = uiState.isMediaPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showControls) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = actions.onPrevTrack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.SkipPrevious, "Önceki", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Surface(
                            onClick = actions.onPlayPause,
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.28f),
                            border = BorderStroke(1.5.dp, accent),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (uiState.isMediaPlaying) "Duraklat" else "Oynat",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        IconButton(onClick = actions.onNextTrack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.SkipNext, "Sonraki", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact vertical app list bound directly to `config.dockItems` so user-added apps stay consistent.
 */
@Composable
fun ThemeDockAppList(
    items: List<DockSlotConfig>,
    accent: Color,
    onSlotClick: (DockSlotConfig) -> Unit,
    modifier: Modifier = Modifier,
    maxItems: Int = 5,
    showLabels: Boolean = true,
    rowColor: Color = Color.Black.copy(alpha = 0.36f)
) {
    val shown = items.take(maxItems)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        shown.forEach { slot ->
            val iconBitmap = if (slot.isExternalApp) rememberInstalledAppIcon(slot.appPackageName) else null
            Surface(
                onClick = { onSlotClick(slot) },
                shape = RoundedCornerShape(12.dp),
                color = rowColor,
                border = BorderStroke(0.9.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = slot.effectiveLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                    } else if (slot.builtInApp != null) {
                        Icon(
                            imageVector = iconForDockApp(slot.builtInApp),
                            contentDescription = slot.effectiveLabel,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = slot.effectiveLabel,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (showLabels) {
                        Text(
                            text = slot.effectiveLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Circular metallic app pod used in Big Icon, S1 Orbit, Classic, V1, and Glass themes.
 */
@Composable
fun MetallicAppPod(
    slot: DockSlotConfig,
    accent: Color,
    sizeDp: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false
) {
    val iconBitmap = if (slot.isExternalApp) rememberInstalledAppIcon(slot.appPackageName) else null
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color(0xFF10151E),
            border = BorderStroke(2.2.dp, accent.copy(alpha = 0.8f)),
            shadowElevation = 6.dp,
            modifier = Modifier.size(sizeDp.coerceAtLeast(48.dp))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.28f), Color(0xFF0A0D14))
                        )
                    )
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = slot.effectiveLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(sizeDp * 0.62f)
                            .clip(CircleShape)
                    )
                } else if (slot.builtInApp != null) {
                    Icon(
                        imageVector = iconForDockApp(slot.builtInApp),
                        contentDescription = slot.effectiveLabel,
                        tint = Color.White,
                        modifier = Modifier.size(sizeDp * 0.44f)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = slot.effectiveLabel,
                        tint = Color.White,
                        modifier = Modifier.size(sizeDp * 0.44f)
                    )
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = slot.effectiveLabel,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact digital speed + anchored gear + enlarged speed limit sign block used across themes.
 */
@Composable
fun SpeedWithGearAndSign(
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    modifier: Modifier = Modifier,
    signSizeDp: Dp = 66.dp,
    speedFontSize: Int = 54
) {
    val speedColor = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = telemetry.displayedSpeed.roundToInt().toString(),
                    fontSize = speedFontSize.sp,
                    fontWeight = FontWeight.Black,
                    color = speedColor,
                    lineHeight = (speedFontSize + 2).sp,
                    maxLines = 1
                )
                Text(
                    text = telemetry.speedUnitLabel,
                    fontSize = 11.sp,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            if (telemetry.gearText.isNotBlank()) {
                GearBadgePill(
                    gearText = telemetry.gearText,
                    isEstimated = telemetry.isGearEstimated,
                    accent = if (telemetry.isOverspeed) Color(0xFFEF4444) else accent,
                    compact = true
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SpeedLimitSignBadge(
            limitKmh = telemetry.limitKmh,
            roadLabel = telemetry.roadLabel,
            isOverspeed = telemetry.isOverspeed,
            sizeDp = signSizeDp
        )
    }
}

/**
 * Compact volume +/- buttons pair.
 */
@Composable
fun VolumeButtonsPair(
    accent: Color,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = false
) {
    val content: @Composable () -> Unit = {
        Surface(
            onClick = { onVolumeChange(1) },
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.VolumeUp, "Ses Aç", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Surface(
            onClick = { onVolumeChange(-1) },
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.VolumeDown, "Ses Kıs", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (vertical) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    } else {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}
