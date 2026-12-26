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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EmbeddedLiveMapPanel
import com.example.ui.components.GearBadgePill
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.bearingToShortTurkishDir
import com.example.viewmodel.CockpitUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dispatcher for the 12 new themes that prominently integrate [EmbeddedLiveMapPanel].
 * All themes strictly respect Wi-Fi/BT/USB/Cellular detection, default map app launch,
 * default music app playback, persistent dock, clock+music header, and estimated gear.
 */
@Composable
fun MapCockpitThemeScreen(
    presetId: String,
    uiState: CockpitUiState,
    actions: CockpitThemeActions
) {
    val cfg = uiState.config
    val accent = cfg.effectivePrimary()
    val secondary = cfg.effectiveSecondary()
    val bgBrush = Brush.verticalGradient(
        listOf(cfg.effectiveBg(), Color(0xFF04060A), cfg.effectiveSurface().copy(alpha = 0.7f))
    )

    CockpitShowcaseScaffold(
        uiState = uiState,
        accent = accent,
        secondaryAccent = secondary,
        bgBrush = bgBrush,
        actions = actions
    ) { telemetry, clockText, dateText, songTitle, songSubtitle, isOnline, netLabel, openMap ->
        when {
            presetId.startsWith("glass2_") -> Glass2Layout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("s5_") -> S5AngledLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("circle_") -> CirclePortalLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("butterfly_") -> ButterflyWingLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("n6_") -> N6PanoramicMapLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("n7_") -> N7SlantedLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("n2_") -> N2BinnacleLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("bento_") -> BentoSplitLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("card_") -> CardTrioLayout(uiState, telemetry, clockText, dateText, accent, actions, openMap)
            presetId.startsWith("line_") -> LineStealthLayout(uiState, telemetry, accent, actions, openMap)
            presetId.startsWith("s1_") -> S1OrbitHubLayout(uiState, telemetry, accent, actions, openMap)
            else -> V1SteelSplitMapLayout(uiState, telemetry, accent, actions, openMap)
        }
    }
}

/** 1. Theme Glass2 — Hexagonal left map, center speed + EQ + rear car, hex right album art. */
@Composable
private fun Glass2Layout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = hexPortalShape(0.10f),
            borderStroke = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
            compact = true,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.05f).fillMaxHeight()
        )
        Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
            RearCarPerspectiveStage(
                uiState = uiState,
                speedKmh = telemetry.calibratedKmh,
                accent = accent,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 56.dp, speedFontSize = 46)
                RainbowEqualizerBars(
                    isPlaying = uiState.isMediaPlaying,
                    modifier = Modifier.fillMaxWidth(0.9f).height(34.dp)
                )
            }
        }
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = hexPortalShape(0.10f),
            showControls = true,
            modifier = Modifier.weight(1.05f).fillMaxHeight()
        )
    }
}

/** 2. Theme S5 — Slanted left map, center speed + orange underline + limit, right album + EQ. */
@Composable
private fun S5AngledLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = angledWingShape(slantLeft = true, slantFraction = 0.08f),
            borderStroke = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
            compact = false,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.2f).fillMaxHeight()
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.weight(0.85f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 64.dp, speedFontSize = 52)
                Box(modifier = Modifier.fillMaxWidth(0.75f).height(3.dp).background(accent))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SÜRE", fontSize = 9.sp, color = Color.White.copy(alpha = 0.6f))
                        Text(telemetry.tripTimeStr, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MESAFE", fontSize = 9.sp, color = Color.White.copy(alpha = 0.6f))
                        Text(telemetry.tripDistStr, fontSize = 13.sp, color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = angledWingShape(slantLeft = false, slantFraction = 0.08f),
            showControls = false,
            showEqualizer = true,
            modifier = Modifier.weight(1.1f).fillMaxHeight()
        )
    }
}

/** 3. Theme Circle — Circular orange-ring map left, giant analog clock + rear car center, circular album right. */
@Composable
private fun CirclePortalLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                val d = minOf(maxWidth, maxHeight).coerceIn(110.dp, 220.dp)
                EmbeddedLiveMapPanel(
                    gps = uiState.gpsTelemetry,
                    defaultMapAppPackage = cfg.defaultMapAppPackage,
                    defaultMapAppLabel = cfg.defaultMapAppLabel,
                    accent = accent,
                    shape = CircleShape,
                    borderStroke = BorderStroke(2.5.dp, accent),
                    compact = true,
                    onRequestGps = actions.onRequestGps,
                    onOpenMapApp = openMap,
                    modifier = Modifier.size(d)
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                    color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
                if (telemetry.gearText.isNotBlank()) {
                    GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                }
            }
        }

        // Giant analog clock flanked by volume & rear car
        Box(modifier = Modifier.weight(1.25f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            AnalogClockDial(
                timeMillis = uiState.currentTimeMillis,
                accent = accent,
                modifier = Modifier.fillMaxHeight(0.95f).padding(4.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 86.dp, height = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            ) {
                RearCarPerspectiveStage(uiState, telemetry.calibratedKmh, accent, Modifier.fillMaxSize())
            }
            VolumeButtonsPair(accent, actions.onVolumeChange, vertical = true, modifier = Modifier.align(Alignment.CenterStart))
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 50.dp)
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                val d = minOf(maxWidth, maxHeight).coerceIn(110.dp, 220.dp)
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
}

/** 4. Theme Butterfly — Center circular live map above blue perspective road + rear car + EQ. */
@Composable
private fun ButterflyWingLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Left blue wing: media & speed
        Surface(
            shape = angledWingShape(slantLeft = true, slantFraction = 0.1f),
            color = Color(0xFF0A182E).copy(alpha = 0.78f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 58.dp, speedFontSize = 44)
                ThemeAlbumArtCard(
                    uiState = uiState,
                    accent = accent,
                    actions = actions,
                    showControls = true,
                    modifier = Modifier.fillMaxWidth().height(110.dp)
                )
            }
        }

        // Center circular map floating above blue road + rear car
        Column(
            modifier = Modifier.weight(1.25f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.weight(1.15f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val d = minOf(maxWidth, maxHeight).coerceIn(110.dp, 220.dp)
                EmbeddedLiveMapPanel(
                    gps = uiState.gpsTelemetry,
                    defaultMapAppPackage = cfg.defaultMapAppPackage,
                    defaultMapAppLabel = cfg.defaultMapAppLabel,
                    accent = accent,
                    shape = CircleShape,
                    borderStroke = BorderStroke(2.2.dp, accent),
                    compact = true,
                    onRequestGps = actions.onRequestGps,
                    onOpenMapApp = openMap,
                    modifier = Modifier.size(d)
                )
            }
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth(0.85f).height(20.dp))
            RearCarPerspectiveStage(
                uiState = uiState,
                speedKmh = telemetry.calibratedKmh,
                accent = accent,
                modifier = Modifier
                    .weight(0.75f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            )
        }

        // Right blue wing: dock apps
        Surface(
            shape = angledWingShape(slantLeft = false, slantFraction = 0.1f),
            color = Color(0xFF0A182E).copy(alpha = 0.78f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.weight(0.9f).fillMaxHeight()
        ) {
            ThemeDockAppList(
                items = cfg.dockItems,
                accent = accent,
                onSlotClick = actions.onDockSlotClick,
                maxItems = 5,
                modifier = Modifier.fillMaxSize().padding(10.dp)
            )
        }
    }
}

/** 5. N6 Theme — Top 62% panoramic live map with telemetry strip; bottom 38% red control deck. */
@Composable
private fun N6PanoramicMapLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.weight(1.55f).fillMaxWidth()) {
            EmbeddedLiveMapPanel(
                gps = uiState.gpsTelemetry,
                defaultMapAppPackage = cfg.defaultMapAppPackage,
                defaultMapAppLabel = cfg.defaultMapAppLabel,
                accent = accent,
                compact = false,
                onRequestGps = actions.onRequestGps,
                onOpenMapApp = openMap,
                modifier = Modifier.fillMaxSize()
            )
            // Bottom telemetry overlay strip inside map
            Surface(
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                color = Color(0xDD0B0607),
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                        color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (telemetry.gearText.isNotBlank()) {
                        GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                    }
                    SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 42.dp)
                    Column {
                        Text("YOLCULUK", fontSize = 9.sp, color = Color.White.copy(alpha = 0.6f))
                        Text("${telemetry.tripDistStr} • ${telemetry.tripTimeStr}", fontSize = 11.sp, color = Color.White)
                    }
                }
            }
        }
        // Bottom dark-red deck
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF1A090C),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.weight(0.95f).fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemeDockAppList(
                    items = cfg.dockItems,
                    accent = accent,
                    onSlotClick = actions.onDockSlotClick,
                    maxItems = 3,
                    modifier = Modifier.weight(0.9f).fillMaxHeight()
                )
                // Round media D-pad
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF281014))
                        .border(2.dp, accent.copy(alpha = 0.7f), CircleShape)
                ) {
                    IconButton(onClick = actions.onPrevTrack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                        Icon(Icons.Filled.SkipPrevious, "Önceki", tint = Color.White)
                    }
                    IconButton(onClick = actions.onNextTrack, modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)) {
                        Icon(Icons.Filled.SkipNext, "Sonraki", tint = Color.White)
                    }
                    Surface(
                        onClick = actions.onPlayPause,
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                if (uiState.isMediaPlaying) "Duraklat" else "Oynat",
                                tint = Color.White
                            )
                        }
                    }
                }
                ThemeAlbumArtCard(
                    uiState = uiState,
                    accent = accent,
                    actions = actions,
                    showControls = false,
                    showEqualizer = true,
                    modifier = Modifier.weight(1.1f).fillMaxHeight()
                )
            }
        }
    }
}

/** 6. N7 Theme — Left slanted app rail, center slanted map, right album top + speed bottom. */
@Composable
private fun N7SlantedLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeDockAppList(
            items = cfg.dockItems,
            accent = accent,
            onSlotClick = actions.onDockSlotClick,
            maxItems = 5,
            modifier = Modifier.width(122.dp).fillMaxHeight()
        )
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = angledWingShape(slantLeft = true, slantFraction = 0.06f),
            borderStroke = BorderStroke(1.8.dp, accent),
            compact = false,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.45f).fillMaxHeight()
        )
        Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                showControls = true,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            Surface(
                shape = angledWingShape(slantLeft = false, slantFraction = 0.08f),
                color = Color(0xFF1A090B),
                border = BorderStroke(1.8.dp, accent),
                modifier = Modifier.weight(0.95f).fillMaxWidth()
            ) {
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 58.dp, speedFontSize = 48, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/** 7. N2 Theme — Green analog/digital center binnacle overlapping curved map left & album right. */
@Composable
private fun N2BinnacleLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = RoundedCornerShape(topStart = 80.dp, bottomStart = 20.dp, topEnd = 16.dp, bottomEnd = 16.dp),
            borderStroke = BorderStroke(1.6.dp, accent.copy(alpha = 0.7f)),
            compact = true,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.1f).fillMaxHeight(0.9f)
        )
        Column(
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnalogSpeedometerDial(
                telemetry = telemetry,
                accent = accent,
                modifier = Modifier.weight(1f).padding(4.dp)
            )
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth(0.9f).height(20.dp))
        }
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = RoundedCornerShape(topEnd = 80.dp, bottomEnd = 20.dp, topStart = 16.dp, bottomStart = 16.dp),
            showControls = true,
            modifier = Modifier.weight(1.1f).fillMaxHeight(0.9f)
        )
    }
}

/** 8. Split Bento / Pro — Asymmetric glass bento: big left map, top-right info, bottom-right speed + car. */
@Composable
private fun BentoSplitLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    val gps = uiState.gpsTelemetry
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EmbeddedLiveMapPanel(
            gps = gps,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            compact = false,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.4f).fillMaxHeight()
        )
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF171628),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.weight(0.75f).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.LocationOn, null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (gps.hasFix) "Konum Aktif" else "GPS Bekleniyor",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Rakım: ${if (gps.hasFix) "${gps.altitudeMeters.roundToInt()} m" else "--"}  •  Yön: ${bearingToShortTurkishDir(gps.bearingDegrees.roundToInt())}",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 52.dp)
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF171628),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1.1f).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    SpeedWithGearAndSign(telemetry, accent, signSizeDp = 50.dp, speedFontSize = 44)
                    ThemeAlbumArtCard(
                        uiState = uiState,
                        accent = accent,
                        actions = actions,
                        showControls = true,
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

/** 9. Theme Card — Clean 3-column modern cards: left brand+speed+compass, center live map, right media. */
@Composable
private fun CardTrioLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    clockText: String,
    dateText: String,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF121824),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.weight(0.95f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = cfg.carModel.ifBlank { "AKCA CAR" },
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SpeedWithGearAndSign(telemetry, accent, signSizeDp = 62.dp, speedFontSize = 50)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Explore, null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        "${bearingToShortTurkishDir(uiState.gpsTelemetry.bearingDegrees.roundToInt())} • ${uiState.gpsTelemetry.bearingDegrees.roundToInt()}°",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = RoundedCornerShape(20.dp),
            compact = false,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.35f).fillMaxHeight()
        )
        Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF121824),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.weight(0.6f).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(clockText, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text(dateText, color = accent, fontSize = 11.sp)
                }
            }
            ThemeAlbumArtCard(
                uiState = uiState,
                accent = accent,
                actions = actions,
                shape = RoundedCornerShape(20.dp),
                showControls = true,
                modifier = Modifier.weight(1.2f).fillMaxWidth()
            )
        }
    }
}

/** 10. Theme Line — Stealth cyan HUD with center map spotlight + speed overlay, left slanted album. */
@Composable
private fun LineStealthLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = angledWingShape(slantLeft = true, slantFraction = 0.10f),
            showControls = true,
            showEqualizer = true,
            modifier = Modifier.weight(0.95f).fillMaxHeight()
        )
        Box(modifier = Modifier.weight(1.5f).fillMaxHeight()) {
            EmbeddedLiveMapPanel(
                gps = uiState.gpsTelemetry,
                defaultMapAppPackage = cfg.defaultMapAppPackage,
                defaultMapAppLabel = cfg.defaultMapAppLabel,
                accent = accent,
                shape = RoundedCornerShape(28.dp),
                borderStroke = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
                compact = false,
                onRequestGps = actions.onRequestGps,
                onOpenMapApp = openMap,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xBB030A14),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Speed, null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                        color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (telemetry.gearText.isNotBlank()) {
                        GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                    }
                    SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 42.dp)
                }
            }
        }
        Surface(
            shape = angledWingShape(slantLeft = false, slantFraction = 0.10f),
            color = Color(0xFF0A1624).copy(alpha = 0.85f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.weight(0.85f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = cfg.carModel.ifBlank { "AKCA" },
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Filled.Explore, null, tint = accent, modifier = Modifier.size(42.dp))
                Text(
                    "${bearingToShortTurkishDir(uiState.gpsTelemetry.bearingDegrees.roundToInt())} • ${uiState.gpsTelemetry.bearingDegrees.roundToInt()}°",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(telemetry.tripDistStr, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
            }
        }
    }
}

/** 11. Theme S1 — Center large red-ringed clock orbited by dock app pods, left map wing, right album wing. */
@Composable
private fun S1OrbitHubLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = RoundedCornerShape(topStart = 70.dp, bottomStart = 70.dp, topEnd = 16.dp, bottomEnd = 16.dp),
            borderStroke = BorderStroke(1.6.dp, accent.copy(alpha = 0.75f)),
            compact = true,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1f).fillMaxHeight(0.88f)
        )
        Column(
            modifier = Modifier.weight(1.35f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val radius = minOf(maxWidth, maxHeight) * 0.42f
                AnalogClockDial(
                    timeMillis = uiState.currentTimeMillis,
                    accent = accent,
                    modifier = Modifier.size(radius * 1.55f)
                )
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${telemetry.displayedSpeed.roundToInt()} ${telemetry.speedUnitLabel}",
                            color = if (telemetry.isOverspeed) Color(0xFFFB7185) else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (telemetry.gearText.isNotBlank()) {
                            GearBadgePill(telemetry.gearText, telemetry.isGearEstimated, accent, compact = true)
                        }
                        SpeedLimitSignBadge(telemetry.limitKmh, "", telemetry.isOverspeed, sizeDp = 42.dp)
                    }
                }
            }
            RainbowEqualizerBars(uiState.isMediaPlaying, modifier = Modifier.fillMaxWidth(0.85f).height(22.dp))
        }
        ThemeAlbumArtCard(
            uiState = uiState,
            accent = accent,
            actions = actions,
            shape = RoundedCornerShape(topEnd = 70.dp, bottomEnd = 70.dp, topStart = 16.dp, bottomStart = 16.dp),
            showControls = true,
            modifier = Modifier.weight(1f).fillMaxHeight(0.88f)
        )
    }
}

/** 12. Theme V1 — Left curved metallic panel with blue-arc speedometer + vertical app column; right full live map. */
@Composable
private fun V1SteelSplitMapLayout(
    uiState: CockpitUiState,
    telemetry: com.example.ui.components.DashboardTelemetrySnapshot,
    accent: Color,
    actions: CockpitThemeActions,
    openMap: () -> Unit
) {
    val cfg = uiState.config
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 52.dp, bottomEnd = 52.dp),
            color = Color(0xFF101A2B),
            border = BorderStroke(1.8.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier.weight(1.05f).fillMaxHeight()
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnalogSpeedometerDial(
                        telemetry = telemetry,
                        accent = accent,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    Text(
                        "${telemetry.tripDistStr} • ${telemetry.tripTimeStr}",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    cfg.dockItems.take(5).forEach { slot ->
                        MetallicAppPod(
                            slot = slot,
                            accent = accent,
                            sizeDp = 48.dp,
                            onClick = { actions.onDockSlotClick(slot) }
                        )
                    }
                }
            }
        }
        EmbeddedLiveMapPanel(
            gps = uiState.gpsTelemetry,
            defaultMapAppPackage = cfg.defaultMapAppPackage,
            defaultMapAppLabel = cfg.defaultMapAppLabel,
            accent = accent,
            shape = RoundedCornerShape(20.dp),
            compact = false,
            onRequestGps = actions.onRequestGps,
            onOpenMapApp = openMap,
            modifier = Modifier.weight(1.35f).fillMaxHeight()
        )
    }
}
