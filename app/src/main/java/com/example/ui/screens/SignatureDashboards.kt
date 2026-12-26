package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CockpitConfig
import com.example.model.DockSlotConfig
import com.example.model.SpeedUnit
import com.example.system.ObdDeviceOption
import com.example.system.launchAppByPackage
import com.example.ui.components.ClockAndMusicHeaderChip
import com.example.ui.components.CompactTopActions
import com.example.ui.components.FixedShortcutSlotButton
import com.example.ui.components.GearBadgePill
import com.example.ui.components.ObdDevicePickerDialog
import com.example.ui.components.OverspeedWarningBanner
import com.example.ui.components.SignatureThemeDockBar
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.formatClockTime
import com.example.ui.components.formatTurkishDate
import com.example.ui.components.resolveDashboardTelemetry
import com.example.ui.components.resolveNowPlayingSummary
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 1) ZEN MINIMAL: Tesla / Polestar inspired calm ultra-clean cockpit with curved horizon arc,
 *    generous whitespace, live equalizer music card, trip pill, and 4 fixed quick shortcuts.
 */
@Composable
fun ZenMinimalDashboard(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenMedia: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onResetTrip: () -> Unit,
    onSetFixedShortcut: (Int, String, String) -> Unit,
    onConnectObd: (String, String) -> Unit,
    onDisconnectObd: () -> Unit,
    onListPairedObd: () -> List<ObdDeviceOption>,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit
) {
    val cfg = uiState.config
    val obd = uiState.obdTelemetry
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val accent = tokens.primary
    val fg = tokens.onSurface
    val muted = tokens.muted
    val isLight = tokens.isLight

    var showObdDialog by remember { mutableStateOf(false) }
    var pickingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    val telemetry = resolveDashboardTelemetry(uiState)
    val speedVal = telemetry.displayedSpeed
    val hasSpeed = telemetry.hasSpeedSource
    val limitKmh = telemetry.limitKmh
    val roadLabel = telemetry.roadLabel
    val isOverspeed = telemetry.isOverspeed
    val unitLabel = if (cfg.speedUnit == SpeedUnit.KMH) "km/s" else "mph"
    val maxGauge = if (cfg.speedUnit == SpeedUnit.KMH) 200f else 130f
    val speedFrac = (speedVal / maxGauge).coerceIn(0f, 1f)

    val clockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h) {
        formatClockTime(uiState.currentTimeMillis, cfg.clock24h)
    }
    val dateText = remember(uiState.currentTimeMillis / 60000) {
        formatTurkishDate(uiState.currentTimeMillis, "d MMMM EEEE")
    }
    val tripTimeStr = telemetry.tripTimeStr
    val tripDistStr = telemetry.tripDistStr

    val musicAppPkg = uiState.nowPlaying.packageName.ifBlank { cfg.defaultMusicAppPackage }
    val songTitle = uiState.nowPlaying.title.ifBlank {
        uiState.playlist.getOrNull(uiState.currentTrackIndex)?.title.orEmpty()
    }.ifBlank { "Müzik Hazır" }
    val songArtist = uiState.nowPlaying.artist.ifBlank {
        if (uiState.isMediaPlaying) "Şimdi Çalıyor" else "Oynatmak için dokunun"
    }

    val eqAnim = rememberInfiniteTransition(label = "zen_eq")
    val eqPhase by eqAnim.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to tokens.background,
                    1f to if (isLight) tokens.surface else tokens.surface.copy(alpha = 0.85f)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth > maxHeight
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(clockText, style = MaterialTheme.typography.headlineSmall, color = fg, fontWeight = FontWeight.Light)
                        Text(dateText, style = MaterialTheme.typography.bodySmall, color = muted)
                        if (obd.isConnected || telemetry.gearText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = buildString {
                                        if (telemetry.gearText.isNotBlank()) {
                                            append("V:${telemetry.gearText}")
                                            if (telemetry.isGearEstimated) append(" (TAHMİNİ)")
                                        }
                                        if (obd.isConnected) {
                                            obd.batteryVoltage?.let { append(" • ${String.format(Locale.US, "%.1fV", it)}") }
                                            obd.coolantTempC?.let { append(" • ${it}°C") }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    CompactTopActions(
                        isObdConnected = obd.isConnected,
                        tint = fg,
                        accent = accent,
                        onOpenObd = { showObdDialog = true },
                        onOpenApps = onOpenApps,
                        onOpenThemes = onOpenThemes,
                        onOpenSettings = onOpenSettings
                    )
                }

                if (isOverspeed) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OverspeedWarningBanner()
                    }
                }

                val speedCluster: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(onClick = onRequestGps)
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(if (isWide) 220.dp else 188.dp)) {
                                val stroke = 8.dp.toPx()
                                val inset = stroke / 2f + 8.dp.toPx()
                                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                val tl = Offset(inset, inset)
                                drawArc(
                                    color = muted.copy(alpha = 0.18f),
                                    startAngle = 150f,
                                    sweepAngle = 240f,
                                    useCenter = false,
                                    topLeft = tl,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (isOverspeed) Color(0xFFEF4444) else accent,
                                    startAngle = 150f,
                                    sweepAngle = 240f * speedFrac,
                                    useCenter = false,
                                    topLeft = tl,
                                    size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (!hasSpeed) "--" else speedVal.roundToInt().toString(),
                                    fontSize = if (isWide) 74.sp else 60.sp,
                                    lineHeight = if (isWide) 76.sp else 62.sp,
                                    fontWeight = FontWeight.ExtraLight,
                                    color = if (isOverspeed) Color(0xFFEF4444) else fg,
                                    maxLines = 1
                                )
                                Text(unitLabel, style = MaterialTheme.typography.titleSmall, color = muted)
                                if (telemetry.gearText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    GearBadgePill(
                                        gearText = telemetry.gearText,
                                        isEstimated = telemetry.isGearEstimated,
                                        accent = accent,
                                        compact = true
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (cfg.speedLimitEnabled) {
                                SpeedLimitSignBadge(
                                    limitKmh = limitKmh,
                                    roadLabel = roadLabel,
                                    isOverspeed = isOverspeed,
                                    sizeDp = 74.dp
                                )
                            }
                            Surface(
                                onClick = onResetTrip,
                                shape = RoundedCornerShape(16.dp),
                                color = tokens.surface.copy(alpha = if (isLight) 0.9f else 0.72f),
                                border = BorderStroke(0.75.dp, muted.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text("$tripTimeStr  •  $tripDistStr", style = MaterialTheme.typography.titleSmall, color = fg, fontWeight = FontWeight.SemiBold)
                                    Text("Sıfırlamak için dokun", style = MaterialTheme.typography.labelSmall, color = muted)
                                }
                            }
                        }
                    }
                }

                val mediaCard: @Composable (Modifier) -> Unit = { mod ->
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = tokens.surface.copy(alpha = if (isLight) 0.96f else 0.80f),
                        border = BorderStroke(0.85.dp, muted.copy(alpha = 0.16f)),
                        modifier = mod
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMedia),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ŞİMDİ ÇALIYOR", style = MaterialTheme.typography.labelSmall, color = accent, letterSpacing = 1.5.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(songTitle, style = MaterialTheme.typography.headlineSmall, color = fg, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(songArtist, style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                // Subtle animated equalizer bars
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.height(28.dp).padding(start = 10.dp)
                                ) {
                                    for (i in 0 until 5) {
                                        val hFrac = if (uiState.isMediaPlaying) {
                                            (0.32f + 0.65f * ((sin(eqPhase + i * 1.15f) + 1f) / 2f))
                                        } else 0.22f
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .fillMaxHeight(hFrac)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onPrevTrack) {
                                    Icon(Icons.Filled.SkipPrevious, "Önceki", tint = fg, modifier = Modifier.size(32.dp))
                                }
                                Surface(
                                    onClick = onPlayPause,
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Oynat/Duraklat",
                                            tint = if (isLight) Color.White else Color.Black,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = onNextTrack) {
                                    Icon(Icons.Filled.SkipNext, "Sonraki", tint = fg, modifier = Modifier.size(32.dp))
                                }
                                if (musicAppPkg.isNotBlank()) {
                                    IconButton(onClick = { launchAppByPackage(context, musicAppPkg) }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, "Uygulamayı Aç", tint = accent)
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        speedCluster(Modifier.weight(1.05f).fillMaxHeight())
                        mediaCard(Modifier.weight(1f).fillMaxHeight(0.76f))
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        speedCluster(Modifier.weight(1.15f).fillMaxWidth())
                        mediaCard(Modifier.weight(0.85f).fillMaxWidth())
                    }
                }

                // Sleek floating bottom shortcut bar
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tokens.surface.copy(alpha = if (isLight) 0.94f else 0.78f),
                    border = BorderStroke(0.75.dp, muted.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val fixed = cfg.fixedQuickShortcuts
                        for (i in 0 until 4) {
                            FixedShortcutSlotButton(
                                slot = fixed.getOrNull(i),
                                sizeDp = 48.dp,
                                accent = accent,
                                onAssign = { pickingShortcutSlot = i },
                                onNotify = onNotify
                            )
                        }
                    }
                }
            }
        }
    }

    if (showObdDialog) {
        ObdDevicePickerDialog(obd, onListPairedObd, onConnectObd, onDisconnectObd) { showObdDialog = false }
    }
    pickingShortcutSlot?.let { slotIdx ->
        InstalledAppPickerDialog("Sabit Kısayol #${slotIdx + 1}", onDismiss = { pickingShortcutSlot = null }) { app ->
            onSetFixedShortcut(slotIdx, app.packageName, app.label)
            pickingShortcutSlot = null
        }
    }
}

/**
 * 2) RETRO SYNTHWAVE: 80s Outrun animated neon perspective grid + glowing horizon sun +
 *    chunky digital speed + speed limit sign + music strip + 4 fixed shortcuts.
 */
@Composable
fun RetroSynthDashboard(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenMedia: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSetFixedShortcut: (Int, String, String) -> Unit,
    onConnectObd: (String, String) -> Unit,
    onDisconnectObd: () -> Unit,
    onListPairedObd: () -> List<ObdDeviceOption>,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit,
    onDockSlotClick: (DockSlotConfig) -> Unit = {},
    onCustomizeDock: () -> Unit = {}
) {
    val cfg = uiState.config
    val obd = uiState.obdTelemetry
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val accent = tokens.primary
    val secondary = tokens.secondary

    var showObdDialog by remember { mutableStateOf(false) }
    var pickingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    val telemetry = resolveDashboardTelemetry(uiState)
    val speedVal = telemetry.displayedSpeed
    val hasSpeed = telemetry.hasSpeedSource
    val limitKmh = telemetry.limitKmh
    val roadLabel = telemetry.roadLabel
    val isOverspeed = telemetry.isOverspeed
    val unitLabel = telemetry.speedUnitLabel
    val musicAppPkg = uiState.nowPlaying.packageName.ifBlank { cfg.defaultMusicAppPackage }
    val clockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h) {
        formatClockTime(uiState.currentTimeMillis, cfg.clock24h)
    }

    val scrollAnim = rememberInfiniteTransition(label = "synth_grid")
    val gridOffset by scrollAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "grid_offset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to tokens.background,
                    0.56f to tokens.surface,
                    1f to Color.Black
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Animated retro perspective horizon grid + glowing sun
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.58f
            val sunR = (minOf(w, h) * 0.20f).coerceIn(72f, 150f)

            // Horizon glow sun
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(secondary, accent, Color.Transparent),
                    startY = horizonY - sunR,
                    endY = horizonY + sunR * 0.2f
                ),
                radius = sunR,
                center = Offset(w / 2f, horizonY - sunR * 0.12f),
                alpha = 0.28f
            )

            // Horizon beam
            drawLine(
                color = accent.copy(alpha = 0.72f),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 2.dp.toPx()
            )

            // Converging perspective rays
            val vpX = w / 2f
            val rays = 14
            for (i in -rays..rays) {
                val bottomX = vpX + i * (w / 10f)
                drawLine(
                    color = accent.copy(alpha = 0.26f),
                    start = Offset(vpX + i * (w / 90f), horizonY),
                    end = Offset(bottomX, h),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Scrolling horizontal grid lines
            val rows = 8
            for (i in 0 until rows) {
                val t = ((i + gridOffset) / rows).coerceIn(0f, 1f)
                val y = horizonY + (h - horizonY) * (t * t)
                drawLine(
                    color = secondary.copy(alpha = 0.12f + t * 0.30f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }

        val (retroSongTitle, retroSongSubtitle) = resolveNowPlayingSummary(uiState)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClockAndMusicHeaderChip(
                        clockText = clockText,
                        songTitle = retroSongTitle,
                        songSubtitle = retroSongSubtitle,
                        isPlaying = uiState.isMediaPlaying,
                        accent = accent,
                        tint = Color.White,
                        clockFontFamily = tokens.displayFont,
                        surfaceColor = tokens.surface.copy(alpha = 0.65f),
                        borderColor = accent.copy(alpha = 0.35f),
                        onOpenMedia = onOpenMedia,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp)
                    )
                    CompactTopActions(
                        isObdConnected = obd.isConnected,
                        tint = Color.White,
                        accent = accent,
                        onOpenObd = { showObdDialog = true },
                        onOpenApps = onOpenApps,
                        onOpenThemes = onOpenThemes,
                        onOpenSettings = onOpenSettings
                    )
                }
                if (obd.isConnected) {
                    Text(
                        text = buildString {
                            if (telemetry.gearText.isNotBlank()) {
                                append("V:${telemetry.gearText}")
                                if (telemetry.isGearEstimated) append(" (T)")
                            }
                            obd.rpm?.let {
                                if (isNotEmpty()) append(" • ")
                                append("$it RPM")
                            }
                            obd.batteryVoltage?.let {
                                if (isNotEmpty()) append(" • ")
                                append(String.format(Locale.US, "%.1fV", it))
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            if (isOverspeed) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OverspeedWarningBanner()
                }
            }

            // Center giant retro speed + glowing sign
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.clickable(onClick = onRequestGps)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (!hasSpeed) "--" else speedVal.roundToInt().toString(),
                            fontFamily = tokens.displayFont,
                            fontSize = 104.sp,
                            lineHeight = 106.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = if (isOverspeed) Color(0xFFFB7185) else Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = unitLabel,
                            fontFamily = tokens.displayFont,
                            fontSize = 18.sp,
                            letterSpacing = 5.sp,
                            color = secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (telemetry.gearText.isNotBlank()) {
                        GearBadgePill(
                            gearText = telemetry.gearText,
                            isEstimated = telemetry.isGearEstimated,
                            accent = accent,
                            compact = false
                        )
                    }
                }

                if (cfg.speedLimitEnabled) {
                    SpeedLimitSignBadge(
                        limitKmh = limitKmh,
                        roadLabel = roadLabel,
                        isOverspeed = isOverspeed,
                        sizeDp = 98.dp
                    )
                }
            }

            SignatureThemeDockBar(
                items = cfg.dockItems,
                iconShape = cfg.iconShape,
                iconSizeDp = cfg.dockIconSizeDp,
                verticalPaddingDp = cfg.dockVerticalPaddingDp,
                itemSpacingDp = cfg.dockItemSpacingDp,
                showLabels = cfg.showDockLabels,
                isPlaying = uiState.isMediaPlaying,
                accent = accent,
                onSlotClick = onDockSlotClick,
                onCustomizeDock = onCustomizeDock,
                onOpenMedia = onOpenMedia,
                onPrevTrack = onPrevTrack,
                onPlayPause = onPlayPause,
                onNextTrack = onNextTrack
            )
        }
    }

    if (showObdDialog) {
        ObdDevicePickerDialog(obd, onListPairedObd, onConnectObd, onDisconnectObd) { showObdDialog = false }
    }
    pickingShortcutSlot?.let { slotIdx ->
        InstalledAppPickerDialog("Sabit Kısayol #${slotIdx + 1}", onDismiss = { pickingShortcutSlot = null }) { app ->
            onSetFixedShortcut(slotIdx, app.packageName, app.label)
            pickingShortcutSlot = null
        }
    }
}

/**
 * 3) RALLY CHRONO: WRC / GT3 motorsport telemetry dash with slanted giant speed readout,
 *    top LED warning bar, bold stopwatch blocks (SÜRE / MESAFE / MAKS / RAKIM),
 *    prominent speed limit sign, and OBD strip ONLY when connected.
 */
@Composable
fun RallyChronoDashboard(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenMedia: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onResetTrip: () -> Unit,
    onSetFixedShortcut: (Int, String, String) -> Unit,
    onConnectObd: (String, String) -> Unit,
    onDisconnectObd: () -> Unit,
    onListPairedObd: () -> List<ObdDeviceOption>,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit,
    onDockSlotClick: (DockSlotConfig) -> Unit = {},
    onCustomizeDock: () -> Unit = {}
) {
    val cfg = uiState.config
    val obd = uiState.obdTelemetry
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val accent = tokens.primary
    val secondary = tokens.secondary

    var showObdDialog by remember { mutableStateOf(false) }
    var pickingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    val telemetry = resolveDashboardTelemetry(uiState)
    val speedVal = telemetry.displayedSpeed
    val hasSpeed = telemetry.hasSpeedSource
    val limitKmh = telemetry.limitKmh
    val roadLabel = telemetry.roadLabel
    val isOverspeed = telemetry.isOverspeed
    val unitLabel = telemetry.speedUnitLabel

    val tripTimeStr = telemetry.tripTimeStr
    val tripDistStr = telemetry.tripDistStr
    val maxSpdStr = String.format(
        Locale.US,
        "%.0f",
        uiState.maxSpeedKmh * if (cfg.speedUnit == SpeedUnit.KMH) 1f else 0.621371f
    )
    val altStr = if (uiState.gpsTelemetry.hasFix) "${uiState.gpsTelemetry.altitudeMeters.roundToInt()}m" else "--"
    val musicAppPkg = uiState.nowPlaying.packageName.ifBlank { cfg.defaultMusicAppPackage }
    val ledProgress = ((speedVal / (if (cfg.speedUnit == SpeedUnit.KMH) 200f else 130f)).coerceIn(0f, 1f))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Motorsport LED Speed/Overspeed Bar + Quick Actions
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val segs = 20
                    for (i in 0 until segs) {
                        val lit = i < (ledProgress * segs).roundToInt() || (isOverspeed && i % 2 == 0)
                        val c = when {
                            isOverspeed -> Color(0xFFEF4444)
                            i >= 15 -> secondary
                            i >= 10 -> Color(0xFFF59E0B)
                            else -> accent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (lit) c else Color.White.copy(alpha = 0.08f))
                        )
                    }
                }
                val rallyClockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h) {
                    formatClockTime(uiState.currentTimeMillis, cfg.clock24h)
                }
                val (rallySongTitle, rallySongSubtitle) = resolveNowPlayingSummary(uiState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "RALLİ KRONO",
                            fontFamily = tokens.displayFont,
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        ClockAndMusicHeaderChip(
                            clockText = rallyClockText,
                            songTitle = rallySongTitle,
                            songSubtitle = rallySongSubtitle,
                            isPlaying = uiState.isMediaPlaying,
                            accent = accent,
                            tint = Color.White,
                            compact = true,
                            clockFontFamily = tokens.displayFont,
                            surfaceColor = tokens.surface.copy(alpha = 0.85f),
                            borderColor = accent.copy(alpha = 0.32f),
                            onOpenMedia = onOpenMedia,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    CompactTopActions(
                        isObdConnected = obd.isConnected,
                        tint = Color.White,
                        accent = accent,
                        onOpenObd = { showObdDialog = true },
                        onOpenApps = onOpenApps,
                        onOpenThemes = onOpenThemes,
                        onOpenSettings = onOpenSettings
                    )
                }
                if (obd.isConnected || telemetry.gearText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = buildString {
                                if (telemetry.gearText.isNotBlank()) {
                                    append("V:${telemetry.gearText}")
                                    if (telemetry.isGearEstimated) append(" (TAHMİNİ)")
                                }
                                if (obd.isConnected) {
                                    obd.rpm?.let { append(" | $it RPM") }
                                    obd.coolantTempC?.let { append(" | ${it}°C") }
                                    obd.batteryVoltage?.let { append(" | ${String.format(Locale.US, "%.1fV", it)}") }
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (isOverspeed) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OverspeedWarningBanner()
                }
            }

            // Middle: Big Beveled Speed + Stopwatch Grid + Sign
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(2.dp, if (isOverspeed) Color(0xFFEF4444) else accent.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(0.86f)
                        .clickable(onClick = onRequestGps)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize().padding(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (!hasSpeed) "--" else speedVal.roundToInt().toString(),
                                fontFamily = tokens.displayFont,
                                fontSize = 90.sp,
                                lineHeight = 92.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                color = if (isOverspeed) Color(0xFFFB7185) else Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = unitLabel,
                                fontFamily = tokens.displayFont,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                                letterSpacing = 3.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (telemetry.gearText.isNotBlank()) {
                            GearBadgePill(
                                gearText = telemetry.gearText,
                                isEstimated = telemetry.isGearEstimated,
                                accent = accent,
                                compact = false
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(0.86f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RallyStatBlock("SÜRE", tripTimeStr, accent, tokens.surface, Modifier.weight(1f).fillMaxHeight(), onClick = onResetTrip)
                        RallyStatBlock("MESAFE", tripDistStr, Color.White, tokens.surface, Modifier.weight(1f).fillMaxHeight(), onClick = onResetTrip)
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RallyStatBlock("MAKS", maxSpdStr, secondary, tokens.surface, Modifier.weight(1f).fillMaxHeight(), onClick = onResetTrip)
                        RallyStatBlock("RAKIM", altStr, Color(0xFF34D399), tokens.surface, Modifier.weight(1f).fillMaxHeight(), onClick = onRequestGps)
                    }
                }

                if (cfg.speedLimitEnabled) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        SpeedLimitSignBadge(
                            limitKmh = limitKmh,
                            roadLabel = roadLabel,
                            isOverspeed = isOverspeed,
                            sizeDp = 96.dp
                        )
                        Spacer(Modifier.height(6.dp))
                        IconButton(onClick = onResetTrip) {
                            Icon(Icons.Filled.Refresh, "Yolculuğu Sıfırla", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
            }

            SignatureThemeDockBar(
                items = cfg.dockItems,
                iconShape = cfg.iconShape,
                iconSizeDp = cfg.dockIconSizeDp,
                verticalPaddingDp = cfg.dockVerticalPaddingDp,
                itemSpacingDp = cfg.dockItemSpacingDp,
                showLabels = cfg.showDockLabels,
                isPlaying = uiState.isMediaPlaying,
                accent = accent,
                onSlotClick = onDockSlotClick,
                onCustomizeDock = onCustomizeDock,
                onOpenMedia = onOpenMedia,
                onPrevTrack = onPrevTrack,
                onPlayPause = onPlayPause,
                onNextTrack = onNextTrack
            )
        }
    }

    if (showObdDialog) {
        ObdDevicePickerDialog(obd, onListPairedObd, onConnectObd, onDisconnectObd) { showObdDialog = false }
    }
    pickingShortcutSlot?.let { slotIdx ->
        InstalledAppPickerDialog("Sabit Kısayol #${slotIdx + 1}", onDismiss = { pickingShortcutSlot = null }) { app ->
            onSetFixedShortcut(slotIdx, app.packageName, app.label)
            pickingShortcutSlot = null
        }
    }
}

@Composable
private fun RallyStatBlock(
    label: String,
    value: String,
    valueColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.56f), letterSpacing = 1.sp)
            Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}
