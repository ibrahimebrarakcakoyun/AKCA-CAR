package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Terrain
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ClusterCenterMode
import com.example.model.CockpitConfig
import com.example.model.SpeedUnit
import com.example.ui.components.CarBrandLogoGraphic
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

private data class ClusterGeometry(
    val bezelLeft: Dp,
    val bezelRight: Dp,
    val bezelTop: Dp,
    val bezelBot: Dp,
    val bezelW: Dp,
    val bezelH: Dp,
    val wingMidY: Dp,
    val wingHalfH: Dp,
    val wingOuterW: Dp,
    val leftWingCx: Dp,
    val rightWingCx: Dp,
    val innerBoxW: Dp,
    val innerBoxH: Dp,
    val isLandscape: Boolean,
    val isWide: Boolean
)

@Composable
fun DigitalClusterDashboard(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenMedia: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onCycleDimmer: () -> Unit,
    onResetTrip: () -> Unit,
    onAccent: (Long) -> Unit = {},
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit = {}
) {
    val config = uiState.config
    val tokens = LocalCockpitTokens.current
    val accent = if (tokens.isLight) Color.White else tokens.primary
    val textColor = Color(config.clusterTextHex)
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val timePattern = when {
        config.clock24h && config.showSeconds -> "HH:mm:ss"
        config.clock24h -> "HH:mm"
        config.showSeconds -> "hh:mm:ss"
        else -> "hh:mm"
    }
    val clockText = remember(uiState.currentTimeMillis, timePattern) {
        SimpleDateFormat(timePattern, trLocale).format(Date(uiState.currentTimeMillis))
    }
    val dateText = remember(uiState.currentTimeMillis) {
        SimpleDateFormat("EEEE, d MMMM", trLocale).format(Date(uiState.currentTimeMillis))
    }

    val speedFactor = config.speedUnit.factor
    val speedUnitLabel = if (config.speedUnit == SpeedUnit.KMH) "Km/S" else "MPH"
    val hasSpeed = config.previewSpeedMode || uiState.gpsTelemetry.hasFix
    val displayedSpeed = when {
        config.previewSpeedMode -> config.previewSpeedKmh * (if (config.speedUnit == SpeedUnit.KMH) 1f else 0.621371f)
        uiState.gpsTelemetry.hasFix -> uiState.gpsTelemetry.speedMps * speedFactor
        else -> 0f
    }
    val speedString = if (hasSpeed) {
        if (displayedSpeed < 10f) String.format(Locale.US, "%.1f", displayedSpeed)
        else displayedSpeed.roundToInt().toString()
    } else {
        "0.0"
    }

    val bearing = uiState.gpsTelemetry.bearingDegrees.roundToInt()
    val compassDir = remember(bearing) { bearingToTurkishDir(bearing) }
    val altitudeText = if (uiState.gpsTelemetry.hasFix) "${uiState.gpsTelemetry.altitudeMeters.roundToInt()} m" else "0 m"

    val tripElapsedSec = ((SystemClock.elapsedRealtime() - uiState.tripStartElapsedMs) / 1000L).coerceAtLeast(0L)
    val tripMinutes = tripElapsedSec / 60L
    val tripSeconds = tripElapsedSec % 60L
    val tripTimeStr = String.format(Locale.US, "%02d:%02d", tripMinutes, tripSeconds)

    val distMeters = uiState.tripDistanceMeters
    val tripDistanceStr = if (distMeters >= 1000.0) {
        String.format(Locale.US, "%.1f km", distMeters / 1000.0)
    } else {
        "${distMeters.roundToInt()} m"
    }
    val maxSpeedConverted = uiState.maxSpeedKmh * (if (config.speedUnit == SpeedUnit.KMH) 1f else 0.621371f)
    val maxSpeedStr = if (maxSpeedConverted > 0.1f) {
        String.format(Locale.US, "%.1f", maxSpeedConverted)
    } else {
        "0.0"
    }

    val songTitle = uiState.nowPlaying.title.ifBlank {
        uiState.playlist.getOrNull(uiState.currentTrackIndex)?.title.orEmpty()
    }.ifBlank {
        if (config.defaultMusicAppLabel.isNotBlank()) config.defaultMusicAppLabel else "Medya Hazır"
    }
    val songSubtitle = uiState.nowPlaying.artist.ifBlank {
        if (uiState.hasMediaListenerAccess) "Şarkı bilgisi bekleniyor"
        else "Müzik için dokunun"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val isLandscape = w > h
            val isWide = w >= 680.dp && h >= 440.dp

            // Shared exact geometry so Canvas bezel/wings and overlaid data NEVER misalign!
            val bezelLeft = if (isLandscape) (w * 0.068f).coerceAtLeast(48.dp) else 10.dp
            val bezelRight = w - bezelLeft
            val bezelTop = if (isLandscape) (h * 0.06f).coerceIn(10.dp, 28.dp) else (h * 0.11f)
            val bezelBot = if (isLandscape) (h - 62.dp).coerceAtMost(h * 0.83f) else (h * 0.82f)
            val bezelW = bezelRight - bezelLeft
            val bezelH = bezelBot - bezelTop

            val wingMidY = bezelTop + bezelH * if (isLandscape) 0.56f else 0.55f
            val wingHalfH = (bezelH * if (isLandscape) 0.37f else 0.33f)
            val wingOuterW = (bezelW * if (isLandscape) 0.295f else 0.35f)
            val wingInsetPad = bezelW * 0.032f
            val leftWingCx = bezelLeft + wingInsetPad + wingOuterW * 0.48f
            val rightWingCx = bezelRight - wingInsetPad - wingOuterW * 0.48f

            // Generous clear interior box strictly inside the innermost wing pinstripe
            val innerBoxW = wingOuterW * 0.68f
            val innerBoxH = wingHalfH * 1.18f

            val geom = ClusterGeometry(
                bezelLeft = bezelLeft,
                bezelRight = bezelRight,
                bezelTop = bezelTop,
                bezelBot = bezelBot,
                bezelW = bezelW,
                bezelH = bezelH,
                wingMidY = wingMidY,
                wingHalfH = wingHalfH,
                wingOuterW = wingOuterW,
                leftWingCx = leftWingCx,
                rightWingCx = rightWingCx,
                innerBoxW = innerBoxW,
                innerBoxH = innerBoxH,
                isLandscape = isLandscape,
                isWide = isWide
            )

            val showRoadBackdrop = config.clusterCenterMode == ClusterCenterMode.CAR_ROAD ||
                (config.clusterShowRoad && config.clusterCenterMode != ClusterCenterMode.NONE)

            // 1. Optional road + matte coupe backdrop blended into OLED black
            if (showRoadBackdrop) {
                val roadAlpha = if (config.clusterCenterMode == ClusterCenterMode.CAR_ROAD) 1f else 0.38f
                Box(
                    modifier = Modifier
                        .offset(x = bezelLeft, y = bezelTop)
                        .size(width = bezelW, height = bezelH)
                        .clip(RoundedCornerShape(bezelH * 0.26f))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_wp_digital_cluster),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(roadAlpha)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.94f),
                                    0.32f to Color.Black.copy(alpha = 0.48f),
                                    0.64f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.85f)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to Color.Black,
                                    0.24f to Color.Black.copy(alpha = 0.55f),
                                    0.36f to Color.Transparent,
                                    0.64f to Color.Transparent,
                                    0.76f to Color.Black.copy(alpha = 0.55f),
                                    1f to Color.Black
                                )
                            )
                    )
                }
            }

            // 2. Outer metallic bezel & symmetric chamfered diamond wings drawn from exact ClusterGeometry
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDigitalClusterWings(geom = geom, accent = accent)
            }

            // 3. Top-Center Clock, Date & Now Playing (strictly inside upper bezel)
            val centerZoneW = (bezelW * 0.38f).coerceAtLeast(150.dp)
            val clockSp = (bezelH.value * if (isWide) 0.115f else 0.105f).coerceIn(22f, 44f).sp
            val dateSp = (bezelH.value * 0.036f).coerceIn(10f, 14f).sp
            val songSp = (bezelH.value * 0.052f).coerceIn(12f, 20f).sp
            val subSp = (bezelH.value * 0.036f).coerceIn(10f, 14f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(x = (w - centerZoneW) / 2f, y = bezelTop + bezelH * 0.04f)
                    .width(centerZoneW)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenMedia)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = clockSp,
                        lineHeight = clockSp * 1.05f,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = textColor,
                    maxLines = 1
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = dateSp, lineHeight = dateSp * 1.15f),
                    color = textColor.copy(alpha = 0.68f),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height((bezelH * 0.015f).coerceIn(2.dp, 8.dp)))
                Text(
                    text = songTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = songSp,
                        lineHeight = songSp * 1.1f,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = songSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = subSp, lineHeight = subSp * 1.1f),
                    color = textColor.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // 4. Upper-shoulder GPS & Compass (inside bezel shoulders)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .offset(x = bezelLeft + bezelW * 0.085f, y = bezelTop + bezelH * 0.06f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onRequestGps)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (uiState.gpsTelemetry.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                    contentDescription = "GPS",
                    tint = if (uiState.gpsTelemetry.hasFix) Color(0xFF4ADE80) else textColor.copy(alpha = 0.55f),
                    modifier = Modifier.size(if (isWide) 18.dp else 15.dp)
                )
                Text(
                    text = if (uiState.gpsTelemetry.hasFix) "GPS" else "GPS Aç",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isWide) 12.sp else 10.sp),
                    color = textColor.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .offset(x = bezelRight - bezelW * 0.21f, y = bezelTop + bezelH * 0.06f)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = "Pusula",
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (isWide) 18.dp else 15.dp)
                )
                Text(
                    text = if (uiState.gpsTelemetry.hasFix) "$bearing° $compassDir" else "--°",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isWide) 12.sp else 10.sp),
                    color = textColor.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            // 5. Center interactive car / brand logo / custom logo stage
            val centerLogoSize = (min(bezelH.value * 0.42f, bezelW.value * 0.22f) * config.clusterLogoScale)
                .coerceIn(56f, 220f).dp
            val centerStageTop = bezelTop + bezelH * 0.42f
            val centerStageH = (bezelBot - centerStageTop - 6.dp).coerceAtLeast(60.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = (w - centerZoneW) / 2f, y = centerStageTop)
                    .size(width = centerZoneW, height = centerStageH)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showCustomizeDialog = true }
                    .testTag("cluster_center_stage")
            ) {
                when (config.clusterCenterMode) {
                    ClusterCenterMode.BRAND_LOGO -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(centerLogoSize)
                                .background(
                                    Brush.radialGradient(
                                        0f to accent.copy(alpha = 0.24f),
                                        0.72f to Color.Transparent
                                    ),
                                    CircleShape
                                )
                        ) {
                            CarBrandLogoGraphic(
                                brandId = config.clusterBrandId,
                                tint = textColor,
                                accent = accent,
                                cornerRadius = 18.dp,
                                modifier = Modifier.size(centerLogoSize * 0.84f)
                            )
                        }
                    }
                    ClusterCenterMode.CUSTOM_LOGO -> {
                        if (!config.clusterCustomLogoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = config.clusterCustomLogoUri,
                                contentDescription = "Özel Orta Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(centerLogoSize)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Text(
                                text = "Logo seçmek için dokunun",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    ClusterCenterMode.CAR_ROAD, ClusterCenterMode.NONE -> {
                        // Tapping the road/car still opens quick customize dialog!
                    }
                }
            }

            // 6. LEFT WING: Speed strictly DEAD-CENTER inside the left wing frame
            val speedFontSp = min(innerBoxH.value * 0.44f, innerBoxW.value * 0.38f).coerceIn(22f, 70f).sp
            val unitFontSp = (speedFontSp.value * 0.29f).coerceIn(10f, 18f).sp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = leftWingCx - innerBoxW / 2f, y = wingMidY - innerBoxH / 2f)
                    .size(width = innerBoxW, height = innerBoxH)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onRequestGps)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = speedString,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = speedFontSp,
                            lineHeight = speedFontSp * 1.0f,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = speedUnitLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = unitFontSp,
                            lineHeight = unitFontSp * 1.1f
                        ),
                        color = accent.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (config.previewSpeedMode) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "ÖNİZLEME",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color(0xFFF59E0B),
                            maxLines = 1
                        )
                    }
                }
            }

            // 7. RIGHT WING: Trip Stats strictly DEAD-CENTER inside the right wing frame (never clips!)
            val statValSp = min(innerBoxH.value * 0.20f, innerBoxW.value * 0.125f).coerceIn(11f, 26f).sp
            val statLblSp = (statValSp.value * 0.54f).coerceIn(8f, 12f).sp
            val statGap = (innerBoxH * 0.06f).coerceIn(3.dp, 12.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = rightWingCx - innerBoxW / 2f, y = wingMidY - innerBoxH / 2f)
                    .size(width = innerBoxW, height = innerBoxH)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onResetTrip)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(statGap, Alignment.CenterVertically),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                ) {
                    ClusterStatRow("SÜRE", tripTimeStr, textColor, statLblSp.value, statValSp.value)
                    ClusterStatRow("MESAFE", tripDistanceStr, textColor, statLblSp.value, statValSp.value)
                    ClusterStatRow("MAKS", maxSpeedStr, textColor, statLblSp.value, statValSp.value)
                }
            }

            // 8. Outer corner controls (strictly outside the bezel)
            IconButton(
                onClick = onOpenApps,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 6.dp)
                    .testTag("cluster_apps_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = "Uygulamalar",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(if (isWide) 28.dp else 24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp, top = 6.dp)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("cluster_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Ayarlar",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(if (isWide) 28.dp else 24.dp)
                    )
                }
                IconButton(
                    onClick = { showCustomizeDialog = true },
                    modifier = Modifier.testTag("cluster_customize_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ColorLens,
                        contentDescription = "Renk ve Logo",
                        tint = accent.copy(alpha = 0.92f),
                        modifier = Modifier.size(if (isWide) 26.dp else 22.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onRequestGps)
                    .padding(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Terrain,
                    contentDescription = "Rakım",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(if (isWide) 22.dp else 18.dp)
                )
                Text(
                    text = altitudeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isWide) 12.sp else 10.sp),
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onCycleDimmer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 6.dp)
                    .testTag("cluster_dimmer_button")
            ) {
                Icon(
                    imageVector = if (config.nightDimmer > 0.1f) Icons.Filled.BrightnessLow else Icons.Filled.LightMode,
                    contentDescription = "Parlaklık",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(if (isWide) 26.dp else 22.dp)
                )
            }

            // 9. Bottom sleek media transport bar centered cleanly BELOW the bezel
            val bottomBandH = (h - bezelBot).coerceAtLeast(56.dp)
            val playSize = (bottomBandH - 10.dp).coerceIn(48.dp, 56.dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (isWide) 24.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(bottomBandH)
                    .padding(bottom = 2.dp)
            ) {
                IconButton(onClick = onOpenMedia) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Müzik Oynatıcı",
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(if (isWide) 26.dp else 22.dp)
                    )
                }
                IconButton(onClick = onPrevTrack) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Önceki",
                        tint = Color.White,
                        modifier = Modifier.size(if (isWide) 32.dp else 26.dp)
                    )
                }
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(playSize)
                        .border(2.dp, accent.copy(alpha = 0.92f), CircleShape)
                        .testTag("cluster_play_pause_button")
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
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Sonraki",
                        tint = Color.White,
                        modifier = Modifier.size(if (isWide) 32.dp else 26.dp)
                    )
                }
                IconButton(onClick = onOpenThemes) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Temalar",
                        tint = accent.copy(alpha = 0.9f),
                        modifier = Modifier.size(if (isWide) 26.dp else 22.dp)
                    )
                }
            }
        }
    }

    if (showCustomizeDialog) {
        DigitalClusterCustomizeDialog(
            config = config,
            onAccent = onAccent,
            onMutate = onMutate,
            onOpenThemes = onOpenThemes,
            onDismiss = { showCustomizeDialog = false }
        )
    }
}

@Composable
private fun ClusterStatRow(
    label: String,
    value: String,
    textColor: Color,
    labelSizeSp: Float,
    valueSizeSp: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = labelSizeSp.sp,
                lineHeight = (labelSizeSp * 1.1f).sp,
                letterSpacing = 0.6.sp
            ),
            color = textColor.copy(alpha = 0.58f),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = valueSizeSp.sp,
                lineHeight = (valueSizeSp * 1.05f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun DrawScope.drawDigitalClusterWings(geom: ClusterGeometry, accent: Color) {
    val left = geom.bezelLeft.toPx()
    val right = geom.bezelRight.toPx()
    val top = geom.bezelTop.toPx()
    val bot = geom.bezelBot.toPx()
    val bw = geom.bezelW.toPx()
    val bh = geom.bezelH.toPx()
    val midY = (top + bot) * 0.5f
    val shoulder = bw * 0.16f

    // 1. Outer metallic cluster bezel
    val bezelPath = Path().apply {
        moveTo(left + shoulder, top)
        lineTo(right - shoulder, top)
        cubicTo(right - bw * 0.06f, top, right, top + bh * 0.10f, right, midY - bh * 0.10f)
        lineTo(right, midY + bh * 0.10f)
        cubicTo(right, bot - bh * 0.08f, right - bw * 0.06f, bot, right - shoulder, bot)
        lineTo(left + shoulder, bot)
        cubicTo(left + bw * 0.06f, bot, left, bot - bh * 0.08f, left, midY + bh * 0.10f)
        lineTo(left, midY - bh * 0.10f)
        cubicTo(left, top + bh * 0.10f, left + bw * 0.06f, top, left + shoulder, top)
        close()
    }
    drawPath(
        path = bezelPath,
        brush = Brush.verticalGradient(
            0f to accent.copy(alpha = 0.62f),
            0.5f to accent.copy(alpha = 0.24f),
            1f to accent.copy(alpha = 0.52f)
        ),
        style = Stroke(
            width = if (geom.isWide) 2.5.dp.toPx() else 1.8.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // 2. Symmetric beveled hexagonal wing frames wrapping EXACTLY around the left/right data boxes
    val cy = geom.wingMidY.toPx()
    val hh = geom.wingHalfH.toPx()
    val hw = geom.wingOuterW.toPx() * 0.5f
    val lCx = geom.leftWingCx.toPx()
    val rCx = geom.rightWingCx.toPx()

    val layers = if (geom.isWide) 6 else 4
    val step = if (geom.isWide) 4.5.dp.toPx() else 3.2.dp.toPx()

    for (i in 0 until layers) {
        val inset = i * step
        val curHw = (hw - inset).coerceAtLeast(16f)
        val curHh = (hh - inset).coerceAtLeast(16f)
        val flatY = curHh * 0.44f
        val chamferX = curHw * 0.34f
        val alpha = (0.52f - i * 0.075f).coerceAtLeast(0.10f)
        val strokeW = if (i == 0) 1.8.dp.toPx() else 1.1.dp.toPx()

        val leftWing = Path().apply {
            moveTo(lCx - curHw + chamferX, cy - curHh)
            lineTo(lCx + curHw - chamferX * 0.55f, cy - curHh)
            lineTo(lCx + curHw, cy)
            lineTo(lCx + curHw - chamferX * 0.55f, cy + curHh)
            lineTo(lCx - curHw + chamferX, cy + curHh)
            lineTo(lCx - curHw, cy + flatY)
            lineTo(lCx - curHw, cy - flatY)
            close()
        }
        drawPath(
            path = leftWing,
            color = accent.copy(alpha = alpha),
            style = Stroke(width = strokeW, join = StrokeJoin.Round)
        )

        val rightWing = Path().apply {
            moveTo(rCx + curHw - chamferX, cy - curHh)
            lineTo(rCx - curHw + chamferX * 0.55f, cy - curHh)
            lineTo(rCx - curHw, cy)
            lineTo(rCx - curHw + chamferX * 0.55f, cy + curHh)
            lineTo(rCx + curHw - chamferX, cy + curHh)
            lineTo(rCx + curHw, cy + flatY)
            lineTo(rCx + curHw, cy - flatY)
            close()
        }
        drawPath(
            path = rightWing,
            color = accent.copy(alpha = alpha),
            style = Stroke(width = strokeW, join = StrokeJoin.Round)
        )
    }

    // Subtle top horizon highlight line
    drawLine(
        color = accent.copy(alpha = 0.28f),
        start = Offset(left + bw * 0.33f, top + 2.dp.toPx()),
        end = Offset(right - bw * 0.33f, top + 2.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun bearingToTurkishDir(deg: Int): String = when (((deg % 360) + 360) % 360) {
    in 0..22, in 338..360 -> "K"
    in 23..67 -> "KD"
    in 68..112 -> "D"
    in 113..157 -> "GD"
    in 158..202 -> "G"
    in 203..247 -> "GB"
    in 248..292 -> "B"
    else -> "KB"
}
