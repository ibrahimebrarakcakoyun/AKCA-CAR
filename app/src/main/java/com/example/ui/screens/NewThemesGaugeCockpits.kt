package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DashboardTelemetrySnapshot
import com.example.ui.components.GearBadgePill
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.bearingToShortTurkishDir
import com.example.viewmodel.CockpitUiState
import kotlin.math.roundToInt

/**
 * Dispatcher for the 10 new analog, metallic, 3D, neon wave, and big-icon cockpit themes.
 * All obey AKCA CAR standing rules: clock + live music header, strict default music app,
 * persistent customizable dock, speedometer-anchored estimated gear, enlarged speed limit sign,
 * and car silhouette FX where appropriate.
 */
@Composable
fun GaugeCockpitThemeScreen(
    presetId: String,
    uiState: CockpitUiState,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    val accent = cfg.effectivePrimary()
    val secondary = cfg.effectiveSecondary()
    val bgBrush = Brush.verticalGradient(
        listOf(cfg.effectiveBg(), Color(0xFF040507), cfg.effectiveSurface().copy(alpha = 0.85f))
    )

    CockpitShowcaseScaffold(
        uiState = uiState,
        accent = accent,
        secondaryAccent = secondary,
        bgBrush = bgBrush,
        actions = actions
    ) { telemetry, clockText, dateText, songTitle, songSubtitle, _, netLabel, _ ->
        when {
            presetId.startsWith("n4_") -> N4MatrixLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("n3_") -> N3ArmorHudLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("n5_") -> N5TwinDialLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("style3d_") -> Style3DEmeraldLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("orbit_") -> OrbitRedArcLayout(uiState, telemetry, clockText, dateText, accent, actions)
            presetId.startsWith("bigicon_") -> BigIconTurbineLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("s4_") -> S4TwinWingLayout(uiState, telemetry, clockText, dateText, netLabel, accent, actions)
            presetId.startsWith("classic_") -> ClassicObsidianLayout(uiState, telemetry, accent, actions)
            presetId.startsWith("flexure_") -> FlexureNeonWaveLayout(uiState, telemetry, accent, actions)
            else -> Glass3DChromeLayout(uiState, telemetry, accent, actions)
        }
    }
}

/** 13. N4 Theme — Red-outlined matrix grid: left 5-row apps, center red analog clock + EQ, right tall album art. */
@Composable
private fun N4MatrixLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF0E0505),
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier.weight(0.9f).fillMaxHeight()
        ) {
            ThemeDockAppList(
                items = cfg.dockItems,
                accent = accent,
                onSlotClick = actions.onDockSlotClick,
                maxItems = 5,
                modifier = Modifier.fillMaxSize().padding(8.dp)
            )
        }
        Column(Modifier.weight(1.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0E0505),
                border = BorderStroke(1.5.dp, accent),
                modifier = Modifier.weight(1.3f).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AnalogClockDial(uiState.currentTimeMillis, accent, modifier = Modifier.weight(1f).fillMaxHeight())
                    SpeedWithGearAndSign(telemetry, accent, signSizeDp = 56.dp, speedFontSize = 42, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0E0505),
                border = BorderStroke(1.5.dp, accent),
                modifier = Modifier.weight(0.55f).fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                    RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxSize())
                }
            }
        }
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = RoundedCornerShape(10.dp),
            showControls = true,
            modifier = Modifier.weight(0.95f).fillMaxHeight()
        )
    }
}

/** 14. N3 Theme — Brushed metallic red-trimmed armor HUD with octagon rear car + right clock + vol bar. */
@Composable
private fun N3ArmorHudLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeDockAppList(
            items = cfg.dockItems,
            accent = accent,
            onSlotClick = actions.onDockSlotClick,
            maxItems = 5,
            rowColor = Color(0xFF20222A),
            modifier = Modifier.weight(0.85f).fillMaxHeight()
        )
        Box(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxHeight()
                .clip(octagonHudShape())
                .border(2.2.dp, accent, octagonHudShape())
        ) {
            RearCarPerspectiveStage(uiState, telemetry.calibratedKmh, accent, Modifier.fillMaxSize())
            Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 52.dp, speedFontSize = 44)
            }
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = actions.onPrevTrack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Önceki", tint = Color.White)
                }
                Surface(onClick = actions.onPlayPause, shape = CircleShape, color = accent, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Oynat/Duraklat", tint = Color.White)
                    }
                }
                IconButton(onClick = actions.onNextTrack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, "Sonraki", tint = Color.White)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1D2028),
            border = BorderStroke(1.8.dp, Color(0xFF94A3B8)),
            modifier = Modifier.weight(0.95f).fillMaxHeight()
        ) {
            AnalogClockDial(uiState.currentTimeMillis, accent, modifier = Modifier.fillMaxSize().padding(12.dp))
        }
        VolumeButtonsPair(accent, actions.onVolumeChange, vertical = true)
    }
}

/** 15. N5 Theme — Dual-dial motorsport dash: left analog speedo, center rear car + media, right analog clock. */
@Composable
private fun N5TwinDialLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        AnalogSpeedometerDial(
            telemetry = telemetry,
            accent = if (telemetry.isOverspeed) Color(0xFFEF4444) else Color(0xFF38BDF8),
            modifier = Modifier.weight(1.1f).fillMaxHeight(0.92f)
        )
        Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RearCarPerspectiveStage(
                uiState = uiState,
                speedKmh = telemetry.calibratedKmh,
                accent = accent,
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            )
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                showControls = true,
                modifier = Modifier.weight(0.75f).fillMaxWidth()
            )
        }
        AnalogClockDial(
            timeMillis = uiState.currentTimeMillis,
            accent = accent,
            modifier = Modifier.weight(1.1f).fillMaxHeight(0.92f)
        )
    }
}

/** 16. 3D Emerald Style — Green perspective grid: circular album disc left, rainbow EQ + speed center, green clock right. */
@Composable
private fun Style3DEmeraldLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(120.dp, 230.dp)
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                shape = CircleShape,
                showControls = true,
                modifier = Modifier.size(d)
            )
        }
        Column(
            modifier = Modifier.weight(1.1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            SpeedWithGearAndSign(telemetry, accent, signSizeDp = 64.dp, speedFontSize = 50)
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth().height(42.dp))
        }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(120.dp, 230.dp)
            AnalogClockDial(uiState.currentTimeMillis, accent, modifier = Modifier.size(d))
        }
    }
}

/** 17. Orbit Red Arc — Big circular red clock left, 5 fanned curved app rows right, EQ bottom. */
@Composable
private fun OrbitRedArcLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    clockText: String,
    dateText: String,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                val d = minOf(maxWidth, maxHeight).coerceIn(120.dp, 230.dp)
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF140508),
                    border = BorderStroke(3.dp, accent),
                    modifier = Modifier.size(d)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(clockText, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
                        Text(dateText, color = accent, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (telemetry.gearText.isNotBlank()) {
                                GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                            }
                        }
                    }
                }
            }
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth(0.9f).height(24.dp))
        }
        Column(
            modifier = Modifier.weight(1.25f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val offsets = listOf(18.dp, 6.dp, 0.dp, 6.dp, 18.dp)
            cfg.dockItems.take(5).forEachIndexed { idx, slot ->
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(start = offsets.getOrElse(idx) { 0.dp })) {
                    ThemeDockAppList(
                        items = listOf(slot),
                        accent = accent,
                        onSlotClick = actions.onDockSlotClick,
                        maxItems = 1,
                        rowColor = Color(0xFF23080D),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        Column(
            modifier = Modifier.width(84.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SpeedLimitSignBadge(telemetry.limitKmh, telemetry.roadLabel, telemetry.isOverspeed, sizeDp = 64.dp)
            VolumeButtonsPair(accent, actions.onVolumeChange, vertical = true)
        }
    }
}

/** 18. Big Icon Turbine — 5 huge arched concentric metallic circular app pods + speed/limit corner. */
@Composable
private fun BigIconTurbineLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    val items = cfg.dockItems.take(5)
    val sizes = listOf(66.dp, 82.dp, 108.dp, 82.dp, 66.dp)
    val yOffsets = listOf(22.dp, 8.dp, (-6).dp, 8.dp, 22.dp)

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                    color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )
                if (telemetry.gearText.isNotBlank()) {
                    GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                }
            }
            SpeedLimitSignBadge(telemetry.limitKmh, telemetry.roadLabel, telemetry.isOverspeed, sizeDp = 58.dp)
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, slot ->
                MetallicAppPod(
                    slot = slot,
                    accent = accent,
                    sizeDp = sizes.getOrElse(idx) { 74.dp },
                    showLabel = true,
                    onClick = { actions.onDockSlotClick(slot) },
                    modifier = Modifier.offset(y = yOffsets.getOrElse(idx) { 0.dp })
                )
            }
        }
    }
}

/** 19. Theme S4 — Blue/silver twin-wing hub: left 3 app rows, center concentric blue clock, right telemetry card. */
@Composable
private fun S4TwinWingLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    clockText: String,
    dateText: String,
    netLabel: String,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeDockAppList(
            items = cfg.dockItems,
            accent = accent,
            onSlotClick = actions.onDockSlotClick,
            maxItems = 3,
            rowColor = Color(0xFF0C1A33),
            modifier = Modifier.weight(0.95f).fillMaxHeight(0.85f)
        )
        BoxWithConstraints(modifier = Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(120.dp, 240.dp)
            AnalogClockDial(
                timeMillis = uiState.currentTimeMillis,
                accent = accent,
                bgColor = Color(0xFF071226),
                showDigitalTime = clockText,
                modifier = Modifier.size(d)
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0C1A33),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.weight(0.95f).fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 54.dp, speedFontSize = 40)
                Text(dateText, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                Text("Ağ: $netLabel", color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** 20. Theme Classic — Stealth obsidian triple circular pods: clock dial left, speedo center, album right. */
@Composable
private fun ClassicObsidianLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(115.dp, 220.dp)
            AnalogClockDial(uiState.currentTimeMillis, Color(0xFF38BDF8), modifier = Modifier.size(d))
        }
        BoxWithConstraints(modifier = Modifier.weight(1.2f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(135.dp, 250.dp)
            AnalogSpeedometerDial(telemetry, accent, modifier = Modifier.size(d))
        }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight).coerceIn(115.dp, 220.dp)
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                shape = CircleShape,
                showControls = true,
                modifier = Modifier.size(d)
            )
        }
    }
}

/** 21. Theme Flexure — Bright neon lime-green curved wave cockpit: 5 apps left, green analog speedo center, album right. */
@Composable
private fun FlexureNeonWaveLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ThemeDockAppList(
                items = cfg.dockItems,
                accent = accent,
                onSlotClick = actions.onDockSlotClick,
                maxItems = 5,
                rowColor = Color(0xFF0E1B07),
                modifier = Modifier.weight(0.95f).fillMaxHeight()
            )
            AnalogSpeedometerDial(
                telemetry = telemetry,
                accent = accent,
                maxScale = 200f,
                modifier = Modifier.weight(1.2f).fillMaxHeight()
            )
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                showControls = false,
                modifier = Modifier.weight(0.95f).fillMaxHeight()
            )
        }
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
            color = Color(0xFF0E1A07),
            border = BorderStroke(1.8.dp, accent),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(onClick = actions.onPrevTrack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Önceki", tint = accent)
                }
                Surface(onClick = actions.onPlayPause, shape = CircleShape, color = accent, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Oynat/Duraklat", tint = Color.Black)
                    }
                }
                IconButton(onClick = actions.onNextTrack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, "Sonraki", tint = accent)
                }
                RainbowEqualizerBars(uiState.isMediaPlaying, accentOverride = accent, modifier = Modifier.weight(1f).height(28.dp))
            }
        }
    }
}

/** 22. 3D Glass Chrome — Brushed-silver symmetric 3+3 beveled glass shortcuts flanking chrome circular album disc. */
@Composable
private fun Glass3DChromeLayout(
    uiState: CockpitUiState,
    telemetry: DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    val leftItems = cfg.dockItems.take(3)
    val rightItems = cfg.dockItems.drop(3).take(3).ifEmpty { cfg.dockItems.take(3) }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeDockAppList(
            items = leftItems,
            accent = accent,
            onSlotClick = actions.onDockSlotClick,
            maxItems = 3,
            rowColor = Color(0xFF232936),
            modifier = Modifier.weight(0.95f).fillMaxHeight(0.86f)
        )
        Column(
            modifier = Modifier.weight(1.25f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                val d = minOf(maxWidth, maxHeight).coerceIn(120.dp, 215.dp)
                ThemeAlbumArtCard(
                    uiState = uiState,
                    accent = accent,
                    actions = actions,
                    shape = CircleShape,
                    showControls = true,
                    modifier = Modifier.size(d)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                    color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                if (telemetry.gearText.isNotBlank()) {
                    GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                }
                SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 46.dp)
            }
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth(0.9f).height(20.dp))
        }
        ThemeDockAppList(
            items = rightItems,
            accent = accent,
            onSlotClick = actions.onDockSlotClick,
            maxItems = 3,
            rowColor = Color(0xFF232936),
            modifier = Modifier.weight(0.95f).fillMaxHeight(0.86f)
        )
    }
}
