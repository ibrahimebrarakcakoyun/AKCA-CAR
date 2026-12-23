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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SpeedUnit
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    onResetTrip: () -> Unit
) {
    val config = uiState.config
    val tokens = LocalCockpitTokens.current
    val accent = if (tokens.isLight) Color.White else tokens.primary
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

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
        "--"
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
            val isLandscape = maxWidth > maxHeight
            val isWide = maxWidth >= 680.dp

            // Road + matte coupe backdrop seamlessly faded into OLED black
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isWide) 64.dp else 12.dp,
                        vertical = if (isLandscape) 42.dp else 96.dp
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.img_wp_digital_cluster),
                    contentDescription = "Dijital Kokpit Yolu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(if (isWide) 80.dp else 36.dp))
                )
                // Edge vignettes to melt road into pure OLED black
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.92f),
                                0.34f to Color.Black.copy(alpha = 0.45f),
                                0.62f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.92f)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = 0.88f),
                                0.28f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                )
            }

            // Iconic layered bevel cluster bezel & diamond wings
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDigitalClusterWings(accent = accent, isWide = isWide)
            }

            // Outer corner actions
            IconButton(
                onClick = onOpenApps,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 8.dp)
                    .testTag("cluster_apps_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = "Uygulamalar",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (isWide) 32.dp else 26.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 8.dp)
                    .testTag("cluster_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Ayarlar",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (isWide) 32.dp else 26.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 14.dp)
                    .clickable(onClick = onRequestGps)
            ) {
                Icon(
                    imageVector = Icons.Filled.Terrain,
                    contentDescription = "Rakım",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(if (isWide) 24.dp else 20.dp)
                )
                Text(
                    text = altitudeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = if (isWide) 14.sp else 12.sp),
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            IconButton(
                onClick = onCycleDimmer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp)
                    .testTag("cluster_dimmer_button")
            ) {
                Icon(
                    imageVector = if (config.nightDimmer > 0.1f) Icons.Filled.BrightnessLow else Icons.Filled.LightMode,
                    contentDescription = "Parlaklık",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (isWide) 30.dp else 24.dp)
                )
            }

            // Main cluster interior content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isWide) 52.dp else 16.dp,
                        vertical = if (isLandscape) 14.dp else 44.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top cluster center: Clock, date, and Now Playing song title/artist
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left shoulder GPS indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = if (isWide) 20.dp else 8.dp)
                            .clickable(onClick = onRequestGps)
                    ) {
                        Icon(
                            imageVector = if (uiState.gpsTelemetry.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                            contentDescription = "GPS",
                            tint = if (uiState.gpsTelemetry.hasFix) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(if (isWide) 20.dp else 16.dp)
                        )
                        Text(
                            text = if (uiState.gpsTelemetry.hasFix) "GPS" else "GPS Aç",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isWide) 13.sp else 11.sp),
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    // Center clock & now playing
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(2f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenMedia)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = if (isWide) 44.sp else 34.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = if (isWide) 14.sp else 12.sp),
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(if (isWide) 6.dp else 4.dp))
                        Text(
                            text = songTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (isWide) 21.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = songSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = if (isWide) 14.sp else 12.sp),
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Right shoulder Compass heading
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = if (isWide) 20.dp else 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = "Pusula",
                            tint = accent.copy(alpha = 0.8f),
                            modifier = Modifier.size(if (isWide) 20.dp else 16.dp)
                        )
                        Text(
                            text = if (uiState.gpsTelemetry.hasFix) "$bearing° $compassDir" else "--°",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isWide) 13.sp else 11.sp),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                // Middle row: Left speed wing | Center open road | Right trip stats wing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left wing: Giant Speed
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onRequestGps)
                    ) {
                        Text(
                            text = speedString,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = if (isWide) 76.sp else 48.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = speedUnitLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = if (isWide) 20.sp else 14.sp),
                            color = accent.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Medium
                        )
                        if (config.previewSpeedMode) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "ÖNİZLEME",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF59E0B)
                            )
                        }
                    }

                    // Center transparent spacer so road & sports coupe shine through
                    Spacer(modifier = Modifier.weight(if (isWide) 1.35f else 0.7f))

                    // Right wing: Trip Telemetry
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(if (isWide) 12.dp else 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (isWide) 28.dp else 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onResetTrip)
                            .padding(6.dp)
                    ) {
                        ClusterStatRow("SÜRE", tripTimeStr, isWide)
                        ClusterStatRow("MESAFE", tripDistanceStr, isWide)
                        ClusterStatRow("MAKS", maxSpeedStr, isWide)
                    }
                }

                // Bottom sleek media transport bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isWide) 26.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp, bottom = if (isWide) 4.dp else 8.dp)
                ) {
                    IconButton(onClick = onOpenMedia) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Müzik Oynatıcı",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(if (isWide) 28.dp else 24.dp)
                        )
                    }
                    IconButton(onClick = onPrevTrack) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Önceki",
                            tint = Color.White,
                            modifier = Modifier.size(if (isWide) 34.dp else 28.dp)
                        )
                    }
                    Surface(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(if (isWide) 60.dp else 52.dp)
                            .border(2.dp, accent.copy(alpha = 0.9f), CircleShape)
                            .testTag("cluster_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (uiState.isMediaPlaying) "Duraklat" else "Oynat",
                                tint = Color.White,
                                modifier = Modifier.size(if (isWide) 34.dp else 28.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNextTrack) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Sonraki",
                            tint = Color.White,
                            modifier = Modifier.size(if (isWide) 34.dp else 28.dp)
                        )
                    }
                    IconButton(onClick = onOpenThemes) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Temalar",
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(if (isWide) 28.dp else 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClusterStatRow(label: String, value: String, isWide: Boolean) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (isWide) 12.sp else 10.sp,
                letterSpacing = 0.8.sp
            ),
            color = Color.White.copy(alpha = 0.56f),
            modifier = Modifier.width(if (isWide) 56.dp else 44.dp),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (isWide) 28.sp else 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

private fun DrawScope.drawDigitalClusterWings(accent: Color, isWide: Boolean) {
    val w = size.width
    val h = size.height
    val topY = h * if (isWide) 0.08f else 0.14f
    val botY = h * if (isWide) 0.82f else 0.80f
    val midY = (topY + botY) * 0.5f
    val outerPadX = w * if (isWide) 0.03f else 0.015f
    val shoulderX = w * if (isWide) 0.22f else 0.20f

    // Outer metallic cockpit bezel
    val bezelPath = Path().apply {
        moveTo(shoulderX, topY)
        lineTo(w - shoulderX, topY)
        cubicTo(w * 0.86f, topY, w - outerPadX, topY + h * 0.08f, w - outerPadX, midY * 0.86f)
        lineTo(w - outerPadX, midY * 1.12f)
        cubicTo(w - outerPadX, botY - h * 0.02f, w * 0.86f, botY, w - shoulderX, botY)
        lineTo(shoulderX, botY)
        cubicTo(w * 0.14f, botY, outerPadX, botY - h * 0.02f, outerPadX, midY * 1.12f)
        lineTo(outerPadX, midY * 0.86f)
        cubicTo(outerPadX, topY + h * 0.08f, w * 0.14f, topY, shoulderX, topY)
        close()
    }
    drawPath(
        path = bezelPath,
        brush = Brush.verticalGradient(
            0f to accent.copy(alpha = 0.55f),
            0.5f to accent.copy(alpha = 0.22f),
            1f to accent.copy(alpha = 0.45f)
        ),
        style = Stroke(width = if (isWide) 2.5.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Layered concentric wing contour pinstripes (left & right)
    val layers = if (isWide) 7 else 5
    for (i in 0 until layers) {
        val inset = i * (if (isWide) 8.dp.toPx() else 5.dp.toPx())
        val alpha = (0.48f - i * 0.06f).coerceAtLeast(0.08f)
        val strokeW = (if (isWide) 1.5.dp.toPx() else 1.1.dp.toPx())

        val leftWing = Path().apply {
            moveTo(w * 0.20f - inset * 0.4f, topY + h * 0.09f + inset * 0.65f)
            lineTo(w * 0.34f - inset * 0.85f, midY)
            lineTo(w * 0.20f - inset * 0.4f, botY - h * 0.07f - inset * 0.65f)
            lineTo(outerPadX + w * 0.055f + inset * 0.65f, midY)
            close()
        }
        drawPath(
            path = leftWing,
            color = accent.copy(alpha = alpha),
            style = Stroke(width = strokeW, join = StrokeJoin.Round)
        )

        val rightWing = Path().apply {
            moveTo(w * 0.80f + inset * 0.4f, topY + h * 0.09f + inset * 0.65f)
            lineTo(w * 0.66f + inset * 0.85f, midY)
            lineTo(w * 0.80f + inset * 0.4f, botY - h * 0.07f - inset * 0.65f)
            lineTo(w - outerPadX - w * 0.055f - inset * 0.65f, midY)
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
        color = accent.copy(alpha = 0.25f),
        start = Offset(w * 0.34f, topY + 2.dp.toPx()),
        end = Offset(w * 0.66f, topY + 2.dp.toPx()),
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
