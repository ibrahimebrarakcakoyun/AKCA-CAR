package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnalogTwinDashboard(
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
    val accent = tokens.primary
    val secondary = tokens.secondary
    val context = LocalContext.current

    var showObdDialog by remember { mutableStateOf(false) }
    var pickingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    val telemetry = resolveDashboardTelemetry(uiState)
    val speedDisplay = telemetry.displayedSpeed
    val speedUnitLabel = telemetry.speedUnitLabel
    val maxDialSpeed = if (cfg.speedUnit == SpeedUnit.KMH) 240f else 150f
    val animatedSpeed by animateFloatAsState(
        targetValue = speedDisplay.coerceIn(0f, maxDialSpeed),
        animationSpec = spring(stiffness = 140f, dampingRatio = 0.8f),
        label = "analog_speed"
    )
    val rpmVal = (obd.rpm ?: 0).coerceIn(0, 8000)
    val animatedRpm by animateFloatAsState(
        targetValue = rpmVal.toFloat(),
        animationSpec = spring(stiffness = 140f, dampingRatio = 0.8f),
        label = "analog_rpm"
    )

    val effectiveLimitKmh = telemetry.limitKmh
    val isOverspeed = telemetry.isOverspeed
    val signRoadLabel = telemetry.roadLabel

    val musicAppPkg = uiState.nowPlaying.packageName.ifBlank { cfg.defaultMusicAppPackage }
    val clockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h) {
        formatClockTime(uiState.currentTimeMillis, cfg.clock24h)
    }
    val dateText = remember(uiState.currentTimeMillis / 60000) {
        formatTurkishDate(uiState.currentTimeMillis, "d MMMM EEEE")
    }
    val batteryText = obd.batteryVoltage?.let { String.format(Locale.US, "%.1fV", it) }
    val coolantText = obd.coolantTempC?.let { "${it}°C" }
    val gearText = telemetry.gearText
    val isGearEstimated = telemetry.isGearEstimated

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    0f to tokens.surface.copy(alpha = 0.92f),
                    0.75f to tokens.background,
                    1f to Color.Black
                )
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            val isWide = maxWidth > maxHeight
            val dialSize = (if (obd.isConnected) {
                if (isWide) min(maxHeight.value * 0.68f, maxWidth.value * 0.34f) else maxWidth.value * 0.44f
            } else {
                if (isWide) min(maxHeight.value * 0.72f, maxWidth.value * 0.40f) else maxWidth.value * 0.64f
            }).coerceIn(130f, 340f).dp

            val (songTitle, songSubtitle) = resolveNowPlayingSummary(uiState)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top strip: always show Clock + Music info; OBD chips appear in a slim row below when connected
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClockAndMusicHeaderChip(
                            clockText = clockText,
                            songTitle = songTitle,
                            songSubtitle = songSubtitle,
                            isPlaying = uiState.isMediaPlaying,
                            accent = accent,
                            tint = Color.White,
                            compact = !isWide,
                            surfaceColor = tokens.surface.copy(alpha = 0.72f),
                            borderColor = accent.copy(alpha = 0.25f),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.surface.copy(alpha = 0.55f))
                                .clickable { showObdDialog = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            TelemetryChip("Vites:", gearText, Color.White)
                            if (coolantText != null) {
                                TelemetryChip("Motor:", coolantText, Color(0xFFFBBF24))
                            }
                            if (batteryText != null) {
                                TelemetryChip("Akü:", batteryText, Color(0xFF34D399))
                            }
                        }
                    }
                }

                // Main Analog Dial(s) + Speed Limit Sign (OBD dials/gear hidden when disconnected)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isOverspeed) {
                        OverspeedWarningBanner(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp)
                        )
                    }

                    if (cfg.speedLimitEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 6.dp, top = 4.dp)
                        ) {
                            SpeedLimitSignBadge(
                                limitKmh = effectiveLimitKmh,
                                roadLabel = signRoadLabel,
                                isOverspeed = isOverspeed,
                                sizeDp = if (isWide) 98.dp else 76.dp
                            )
                        }
                    }

                    if (obd.isConnected) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnalogDialCanvas(
                                title = "HIZ",
                                valueText = animatedSpeed.roundToInt().toString(),
                                unitText = speedUnitLabel,
                                fraction = (animatedSpeed / maxDialSpeed).coerceIn(0f, 1f),
                                accent = accent,
                                needleColor = Color.White,
                                dialSize = dialSize,
                                modifier = Modifier.clickable(onClick = onRequestGps)
                            )

                            // Center Gear Indicator Box (OBD connected only)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = tokens.surface,
                                border = BorderStroke(2.dp, accent.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .size(width = (dialSize * 0.34f).coerceIn(58.dp, 96.dp), height = (dialSize * 0.40f).coerceIn(66.dp, 110.dp))
                                    .clickable { showObdDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = gearText,
                                        fontSize = (dialSize.value * 0.19f).coerceIn(26f, 54f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            AnalogDialCanvas(
                                title = "RPM",
                                valueText = animatedRpm.roundToInt().toString(),
                                unitText = "DEVİR",
                                fraction = (animatedRpm / 8000f).coerceIn(0f, 1f),
                                accent = secondary,
                                needleColor = secondary,
                                dialSize = dialSize,
                                modifier = Modifier.clickable { showObdDialog = true }
                            )
                        }
                    } else {
                        // Clean single analog speedometer hero layout (zero OBD data visible)
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnalogDialCanvas(
                                    title = "HIZ",
                                    valueText = if (!cfg.previewSpeedMode && !uiState.gpsTelemetry.hasFix) "--" else animatedSpeed.roundToInt().toString(),
                                    unitText = speedUnitLabel,
                                    fraction = (animatedSpeed / maxDialSpeed).coerceIn(0f, 1f),
                                    accent = accent,
                                    needleColor = Color.White,
                                    dialSize = dialSize,
                                    modifier = Modifier.clickable(onClick = onRequestGps)
                                )
                                if (gearText.isNotBlank()) {
                                    GearBadgePill(
                                        gearText = gearText,
                                        isEstimated = isGearEstimated,
                                        accent = accent,
                                        compact = dialSize < 190.dp,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = (dialSize * 0.04f).coerceAtLeast(2.dp))
                                    )
                                }
                            }
                            if (isWide) {
                                Column(
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(end = 16.dp)
                                ) {
                                    Text(
                                        text = uiState.nowPlaying.title.ifBlank { cfg.carModel },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = uiState.nowPlaying.artist.ifBlank {
                                            if (cfg.previewSpeedMode) "Önizleme modu aktif"
                                            else if (uiState.gpsTelemetry.hasFix) "Canlı GPS hızı aktif"
                                            else "GPS için kadrana dokunun"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = accent.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        val altText = if (uiState.gpsTelemetry.hasFix) "${uiState.gpsTelemetry.altitudeMeters.roundToInt()} m" else "--"
                                        val headingText = if (uiState.gpsTelemetry.hasFix) "${cfg.applyCompassOffset(uiState.gpsTelemetry.bearingDegrees).roundToInt()}°" else "--"
                                        TelemetryChip("Rakım:", altText, Color.White)
                                        TelemetryChip("Yön:", headingText, accent)
                                    }
                                }
                            }
                        }
                    }
                }

                // Unified customizable dock bar (shared across all non-focus themes)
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
    }

    if (showObdDialog) {
        ObdDevicePickerDialog(
            obdTelemetry = obd,
            onListPaired = onListPairedObd,
            onConnect = onConnectObd,
            onDisconnect = onDisconnectObd,
            onDismiss = { showObdDialog = false }
        )
    }

    pickingShortcutSlot?.let { slotIdx ->
        InstalledAppPickerDialog(
            title = "Sabit Kısayol #${slotIdx + 1}",
            onDismiss = { pickingShortcutSlot = null },
            onSelect = { app ->
                onSetFixedShortcut(slotIdx, app.packageName, app.label)
                pickingShortcutSlot = null
            }
        )
    }
}

@Composable
fun DigitalHudDashboard(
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
    val accent = tokens.primary
    val secondary = tokens.secondary
    val context = LocalContext.current

    var showObdDialog by remember { mutableStateOf(false) }
    var pickingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    val clockText = remember(uiState.currentTimeMillis / 1000, cfg.clock24h) {
        formatClockTime(uiState.currentTimeMillis, cfg.clock24h)
    }
    val dateText = remember(uiState.currentTimeMillis / 60000) {
        formatTurkishDate(uiState.currentTimeMillis, "d MMMM EEEE")
    }

    val telemetry = resolveDashboardTelemetry(uiState)
    val speedDisplay = telemetry.displayedSpeed
    val speedUnitLabel = telemetry.speedUnitLabel
    val rpmFrac = if (obd.isConnected) ((obd.rpm ?: 0) / 8000f).coerceIn(0f, 1f) else 0f
    val effectiveLimitKmh = telemetry.limitKmh
    val isOverspeed = telemetry.isOverspeed
    val signRoadLabel = telemetry.roadLabel
    val musicAppPkg = uiState.nowPlaying.packageName.ifBlank { cfg.defaultMusicAppPackage }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to tokens.background,
                    0.55f to tokens.surface.copy(alpha = 0.72f),
                    1f to tokens.background
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val (hudSongTitle, hudSongSubtitle) = resolveNowPlayingSummary(uiState)
            // Top bar (+ segmented RPM shift strip ONLY when OBD is connected)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClockAndMusicHeaderChip(
                        clockText = clockText,
                        songTitle = hudSongTitle,
                        songSubtitle = hudSongSubtitle,
                        isPlaying = uiState.isMediaPlaying,
                        accent = accent,
                        tint = Color.White,
                        clockFontFamily = tokens.displayFont,
                        surfaceColor = tokens.surface.copy(alpha = 0.72f),
                        borderColor = accent.copy(alpha = 0.28f),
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
                    Row(
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val bars = 24
                        for (i in 0 until bars) {
                            val lit = i < (rpmFrac * bars).roundToInt()
                            val barColor = when {
                                i >= 19 -> secondary
                                i >= 14 -> Color(0xFFF59E0B)
                                else -> accent
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (lit) barColor else Color.White.copy(alpha = 0.08f))
                            )
                        }
                    }
                } else {
                    // Subtle HUD accent divider when OBD is disconnected
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, accent.copy(alpha = 0.55f), secondary.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )
                    )
                }
            }

            if (isOverspeed) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OverspeedWarningBanner()
                }
            }

            // Middle: Big Digital Speed + Sign (+ OBD Grid ONLY when OBD is connected)
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1.2f).clickable(onClick = onRequestGps),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (!cfg.previewSpeedMode && !uiState.gpsTelemetry.hasFix && !obd.isConnected) "--" else speedDisplay.roundToInt().toString(),
                            fontFamily = tokens.displayFont,
                            fontSize = if (obd.isConnected) 90.sp else 108.sp,
                            lineHeight = if (obd.isConnected) 92.sp else 110.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isOverspeed) Color(0xFFFB7185) else Color.White,
                            maxLines = 1
                        )
                        if (telemetry.gearText.isNotBlank()) {
                            GearBadgePill(
                                gearText = telemetry.gearText,
                                isEstimated = telemetry.isGearEstimated,
                                accent = accent,
                                compact = false
                            )
                        }
                    }
                    Text(
                        text = speedUnitLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    if (!obd.isConnected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$clockText  •  $dateText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                    }
                }

                if (cfg.speedLimitEnabled) {
                    SpeedLimitSignBadge(
                        limitKmh = effectiveLimitKmh,
                        roadLabel = signRoadLabel,
                        isOverspeed = isOverspeed,
                        sizeDp = 104.dp
                    )
                }

                if (obd.isConnected) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudMetricTile("AKÜ", obd.batteryVoltage?.let { String.format(Locale.US, "%.1fV", it) } ?: "--", Color(0xFF34D399), Modifier.weight(1f))
                            HudMetricTile("MOTOR", obd.coolantTempC?.let { "${it}°C" } ?: "--", Color(0xFFFBBF24), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudMetricTile("RPM", obd.rpm?.toString() ?: "--", accent, Modifier.weight(1f))
                            HudMetricTile("YÜK", obd.engineLoadPct?.let { "%$it" } ?: "--", Color.White, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudMetricTile("GAZ", obd.throttlePct?.let { "%$it" } ?: "--", secondary, Modifier.weight(1f))
                            HudMetricTile("YAKIT", obd.fuelLevelPct?.let { "%$it" } ?: "--", Color(0xFF38BDF8), Modifier.weight(1f))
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
        ObdDevicePickerDialog(
            obdTelemetry = obd,
            onListPaired = onListPairedObd,
            onConnect = onConnectObd,
            onDisconnect = onDisconnectObd,
            onDismiss = { showObdDialog = false }
        )
    }

    pickingShortcutSlot?.let { slotIdx ->
        InstalledAppPickerDialog(
            title = "Sabit Kısayol #${slotIdx + 1}",
            onDismiss = { pickingShortcutSlot = null },
            onSelect = { app ->
                onSetFixedShortcut(slotIdx, app.packageName, app.label)
                pickingShortcutSlot = null
            }
        )
    }
}

@Composable
fun BottomShortcutMediaBar(
    uiState: CockpitUiState,
    accent: Color,
    musicAppPkg: String,
    onOpenMedia: () -> Unit,
    onPrevTrack: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onAssignShortcut: (Int) -> Unit,
    onOpenMusicApp: () -> Unit,
    onNotify: (String) -> Unit,
    playSize: Dp = 50.dp
) {
    val fixed = uiState.config.fixedQuickShortcuts
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FixedShortcutSlotButton(slot = fixed.getOrNull(0), sizeDp = 48.dp, accent = accent, onAssign = { onAssignShortcut(0) }, onNotify = onNotify)
        FixedShortcutSlotButton(slot = fixed.getOrNull(1), sizeDp = 48.dp, accent = accent, onAssign = { onAssignShortcut(1) }, onNotify = onNotify)

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenMedia) {
                Icon(Icons.Filled.MusicNote, "Müzik Ekranı", tint = Color.White.copy(alpha = 0.85f))
            }
            IconButton(onClick = onPrevTrack) {
                Icon(Icons.Filled.SkipPrevious, "Önceki", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Surface(
                onClick = onPlayPause,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(playSize)
                    .border(2.dp, accent.copy(alpha = 0.92f), CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (uiState.isMediaPlaying) "Duraklat" else "Oynat",
                        tint = Color.White,
                        modifier = Modifier.size(playSize * 0.56f)
                    )
                }
            }
            IconButton(onClick = onNextTrack) {
                Icon(Icons.Filled.SkipNext, "Sonraki", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            if (musicAppPkg.isNotBlank()) {
                IconButton(onClick = onOpenMusicApp) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, "Müzik Uygulamasını Aç", tint = accent.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                }
            }
        }

        FixedShortcutSlotButton(slot = fixed.getOrNull(2), sizeDp = 48.dp, accent = accent, onAssign = { onAssignShortcut(2) }, onNotify = onNotify)
        FixedShortcutSlotButton(slot = fixed.getOrNull(3), sizeDp = 48.dp, accent = accent, onAssign = { onAssignShortcut(3) }, onNotify = onNotify)
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, valueColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.62f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HudMetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val tokens = LocalCockpitTokens.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.56f))
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun AnalogDialCanvas(
    title: String,
    valueText: String,
    unitText: String,
    fraction: Float,
    accent: Color,
    needleColor: Color,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(dialSize)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = min(w, h) / 2f - 8.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    0f to tokens.surface.copy(alpha = 0.95f),
                    0.82f to tokens.background,
                    1f to Color.Black
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )

            val startAngle = 135f
            val sweepTotal = 270f
            val arcInset = 10.dp.toPx()
            val arcSize = Size((r - arcInset) * 2, (r - arcInset) * 2)
            val topLeft = Offset(cx - (r - arcInset), cy - (r - arcInset))

            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            if (fraction > 0.01f) {
                drawArc(
                    color = accent,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Tick marks
            for (i in 0..10) {
                val ang = (startAngle + (sweepTotal / 10f) * i) * (PI / 180.0)
                val isRed = i >= 9
                val outerR = r - 18.dp.toPx()
                val innerR = outerR - if (i % 2 == 0) 14.dp.toPx() else 8.dp.toPx()
                drawLine(
                    color = if (isRed) Color(0xFFEF4444) else Color.White.copy(alpha = 0.72f),
                    start = Offset(cx + (innerR * cos(ang)).toFloat(), cy + (innerR * sin(ang)).toFloat()),
                    end = Offset(cx + (outerR * cos(ang)).toFloat(), cy + (outerR * sin(ang)).toFloat()),
                    strokeWidth = if (i % 2 == 0) 3.dp.toPx() else 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Needle
            val needleAng = (startAngle + sweepTotal * fraction) * (PI / 180.0)
            val needleLen = r - 20.dp.toPx()
            drawLine(
                color = needleColor,
                start = Offset(cx, cy),
                end = Offset(cx + (needleLen * cos(needleAng)).toFloat(), cy + (needleLen * sin(needleAng)).toFloat()),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = accent, radius = 11.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = Color(0xFF0A0A0C), radius = 6.dp.toPx(), center = Offset(cx, cy))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(vertical = dialSize * 0.16f),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = Color.White.copy(alpha = 0.56f)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    fontSize = (dialSize.value * 0.18f).coerceIn(22f, 44f).sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = unitText,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
