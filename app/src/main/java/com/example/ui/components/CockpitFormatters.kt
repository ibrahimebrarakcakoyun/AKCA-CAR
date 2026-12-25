package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SpeedUnit
import com.example.viewmodel.CockpitUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

val TurkishLocale: Locale = Locale.forLanguageTag("tr-TR")

fun formatClockTime(timeMillis: Long, clock24h: Boolean, showSeconds: Boolean = false): String {
    val pattern = when {
        clock24h && showSeconds -> "HH:mm:ss"
        clock24h -> "HH:mm"
        showSeconds -> "hh:mm:ss"
        else -> "hh:mm"
    }
    return SimpleDateFormat(pattern, TurkishLocale).format(Date(timeMillis))
}

fun formatTurkishDate(timeMillis: Long, pattern: String = "d MMMM EEEE"): String =
    SimpleDateFormat(pattern, TurkishLocale)
        .format(Date(timeMillis))
        .replaceFirstChar { it.titlecase(TurkishLocale) }

fun formatTripDuration(tripStartElapsedMs: Long): String {
    val sec = ((SystemClock.elapsedRealtime() - tripStartElapsedMs) / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L)
}

fun formatTripDistance(distanceMeters: Double): String =
    if (distanceMeters >= 1000.0) String.format(Locale.US, "%.1f km", distanceMeters / 1000.0)
    else "${distanceMeters.roundToInt()} m"

fun bearingToShortTurkishDir(deg: Int): String = when (((deg % 360) + 360) % 360) {
    in 0..22, in 338..360 -> "K"
    in 23..67 -> "KD"
    in 68..112 -> "D"
    in 113..157 -> "GD"
    in 158..202 -> "G"
    in 203..247 -> "GB"
    in 248..292 -> "B"
    else -> "KB"
}

data class DashboardTelemetrySnapshot(
    val obdSpeedKmh: Float?,
    val calibratedKmh: Float,
    val displayedSpeed: Float,
    val speedUnitLabel: String,
    val hasSpeedSource: Boolean,
    val limitKmh: Int,
    val roadLabel: String,
    val isLiveMap: Boolean,
    val isOverspeed: Boolean,
    val tripTimeStr: String,
    val tripDistStr: String,
    val maxSpeedStr: String,
    val gearText: String = "",
    val isGearEstimated: Boolean = false
)

/**
 * Estimates forward gear from vehicle speed (km/h) when OBD-II is disconnected.
 * The 5-speed bands match the user's exact reference table:
 * 0-20: 1., 20-40: 2., 40-60: 3., 60-80: 4., 80+: 5.
 */
fun estimateGearFromSpeed(
    kmh: Float,
    forwardGears: Int = 5,
    showNeutralWhenStopped: Boolean = true
): String {
    if (kmh < 1.5f && showNeutralWhenStopped) return "N"
    return when (forwardGears.coerceIn(4, 8)) {
        4 -> when {
            kmh <= 25f -> "1"
            kmh <= 50f -> "2"
            kmh <= 75f -> "3"
            else -> "4"
        }
        5 -> when {
            kmh <= 20f -> "1"
            kmh <= 40f -> "2"
            kmh <= 60f -> "3"
            kmh <= 80f -> "4"
            else -> "5"
        }
        6 -> when {
            kmh <= 20f -> "1"
            kmh <= 40f -> "2"
            kmh <= 60f -> "3"
            kmh <= 80f -> "4"
            kmh <= 110f -> "5"
            else -> "6"
        }
        7 -> when {
            kmh <= 18f -> "1"
            kmh <= 35f -> "2"
            kmh <= 55f -> "3"
            kmh <= 75f -> "4"
            kmh <= 100f -> "5"
            kmh <= 130f -> "6"
            else -> "7"
        }
        else -> when {
            kmh <= 16f -> "1"
            kmh <= 32f -> "2"
            kmh <= 50f -> "3"
            kmh <= 70f -> "4"
            kmh <= 95f -> "5"
            kmh <= 120f -> "6"
            kmh <= 145f -> "7"
            else -> "8"
        }
    }
}

fun gearBandsLabel(forwardGears: Int): List<Pair<String, String>> = when (forwardGears.coerceIn(4, 8)) {
    4 -> listOf(
        "0-25 km" to "1. Vites",
        "25-50 km" to "2. Vites",
        "50-75 km" to "3. Vites",
        "75 üstü" to "4. Vites"
    )
    5 -> listOf(
        "0-20 km" to "1. Vites",
        "20-40 km" to "2. Vites",
        "40-60 km" to "3. Vites",
        "60-80 km" to "4. Vites",
        "80 üstü" to "5. Vites"
    )
    6 -> listOf(
        "0-20 km" to "1. Vites",
        "20-40 km" to "2. Vites",
        "40-60 km" to "3. Vites",
        "60-80 km" to "4. Vites",
        "80-110 km" to "5. Vites",
        "110 üstü" to "6. Vites"
    )
    7 -> listOf(
        "0-18 km" to "1. Vites",
        "18-35 km" to "2. Vites",
        "35-55 km" to "3. Vites",
        "55-75 km" to "4. Vites",
        "75-100 km" to "5. Vites",
        "100-130 km" to "6. Vites",
        "130 üstü" to "7. Vites"
    )
    else -> listOf(
        "0-16 km" to "1. Vites",
        "16-32 km" to "2. Vites",
        "32-50 km" to "3. Vites",
        "50-70 km" to "4. Vites",
        "70-95 km" to "5. Vites",
        "95-120 km" to "6. Vites",
        "120-145 km" to "7. Vites",
        "145 üstü" to "8. Vites"
    )
}

/**
 * Single source of truth for speed, automatic online/offline road speed limit,
 * overspeed flag, and formatted trip metrics across all dashboard themes.
 */
fun resolveDashboardTelemetry(uiState: CockpitUiState): DashboardTelemetrySnapshot {
    val cfg = uiState.config
    val obd = uiState.obdTelemetry
    val obdSpeed = if (obd.isConnected) obd.speedKmh?.toFloat() else null
    val rawKmh = when {
        cfg.previewSpeedMode -> cfg.previewSpeedKmh.toFloat()
        obdSpeed != null -> obdSpeed
        uiState.gpsTelemetry.hasFix -> uiState.gpsTelemetry.speedMps * 3.6f
        else -> 0f
    }
    val hasSource = cfg.previewSpeedMode || obdSpeed != null || uiState.gpsTelemetry.hasFix
    val calibrated = cfg.applySpeedOffset(rawKmh)
    val unitFactor = if (cfg.speedUnit == SpeedUnit.KMH) 1f else 0.621371f
    val display = calibrated * unitFactor
    val unitLabel = if (cfg.speedUnit == SpeedUnit.KMH) "KM/S" else "MPH"

    val info = uiState.roadSpeedLimit
    val limitKmh = if (info.limitKmh > 0) info.limitKmh else cfg.speedLimitFallbackKmh
    val roadLabel = when {
        info.isFromLiveMap -> info.roadLabel
        info.isOfflineFallback -> when {
            info.roadLabel.contains("OFFLINE", ignoreCase = true) -> info.roadLabel
            info.roadLabel.isNotBlank() -> "${info.roadLabel} • OFFLINE"
            else -> "OFFLINE"
        }
        else -> info.roadLabel.ifBlank { "GPS" }
    }
    val overspeed = cfg.speedLimitEnabled && calibrated > limitKmh + cfg.speedLimitToleranceKmh
    val maxConverted = uiState.maxSpeedKmh * unitFactor
    val maxStr = if (maxConverted > 0.1f) String.format(Locale.US, "%.1f", maxConverted) else "0.0"

    val hasObdGear = obd.isConnected && obd.estimatedGear.isNotBlank() && obd.estimatedGear != "--"
    val (gearText, isGearEstimated) = when {
        hasObdGear -> obd.estimatedGear to false
        cfg.gearIndicatorEnabled -> estimateGearFromSpeed(
            kmh = calibrated,
            forwardGears = cfg.forwardGearCount,
            showNeutralWhenStopped = cfg.showNeutralWhenStopped
        ) to true
        else -> "" to false
    }

    return DashboardTelemetrySnapshot(
        obdSpeedKmh = obdSpeed,
        calibratedKmh = calibrated,
        displayedSpeed = display,
        speedUnitLabel = unitLabel,
        hasSpeedSource = hasSource,
        limitKmh = limitKmh,
        roadLabel = roadLabel,
        isLiveMap = info.isFromLiveMap,
        isOverspeed = overspeed,
        tripTimeStr = formatTripDuration(uiState.tripStartElapsedMs),
        tripDistStr = formatTripDistance(uiState.tripDistanceMeters),
        maxSpeedStr = maxStr,
        gearText = gearText,
        isGearEstimated = isGearEstimated
    )
}

@Composable
fun CompactTopActions(
    isObdConnected: Boolean,
    tint: Color,
    accent: Color,
    onOpenObd: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onOpenObd) {
            Icon(
                imageVector = if (isObdConnected) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                contentDescription = "OBD",
                tint = if (isObdConnected) Color(0xFF10B981) else tint.copy(alpha = 0.56f)
            )
        }
        IconButton(onClick = onOpenApps) {
            Icon(Icons.Filled.Apps, "Uygulamalar", tint = tint.copy(alpha = 0.84f))
        }
        IconButton(onClick = onOpenThemes) {
            Icon(Icons.Filled.Palette, "Temalar", tint = accent)
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, "Ayarlar", tint = tint.copy(alpha = 0.84f))
        }
    }
}

fun resolveNowPlayingSummary(uiState: CockpitUiState): Pair<String, String> {
    val cfg = uiState.config
    val localTitle = uiState.playlist.getOrNull(uiState.currentTrackIndex)?.title.orEmpty()
    val title = uiState.nowPlaying.title.ifBlank { localTitle }.ifBlank {
        cfg.defaultMusicAppLabel.ifBlank { "Müzik Hazır" }
    }
    val subtitle = uiState.nowPlaying.artist.ifBlank {
        when {
            uiState.isMediaPlaying -> "Şimdi Çalıyor"
            cfg.defaultMusicAppPackage.isNotBlank() -> "Oynatmak için dokunun"
            else -> "Müzik için dokunun"
        }
    }
    return title to subtitle
}

@Composable
fun ClockAndMusicHeaderChip(
    clockText: String,
    songTitle: String,
    songSubtitle: String = "",
    isPlaying: Boolean,
    accent: Color,
    tint: Color,
    onOpenMedia: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    clockFontFamily: FontFamily? = null,
    surfaceColor: Color = Color.Black.copy(alpha = 0.28f),
    borderColor: Color = tint.copy(alpha = 0.16f)
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = "Saat $clockText, müzik $songTitle"
            }
            .testTag("header_clock_music_chip")
            .clickable(onClick = onOpenMedia)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 6.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            Text(
                text = clockText,
                fontFamily = clockFontFamily,
                fontSize = if (compact) 16.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                color = if (clockFontFamily != null) accent else tint,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(if (compact) 18.dp else 24.dp)
                    .background(tint.copy(alpha = 0.22f))
            )
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = if (isPlaying) accent else tint.copy(alpha = 0.58f),
                modifier = Modifier.size(if (compact) 15.dp else 18.dp)
            )
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = songTitle,
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                    color = tint,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact && songSubtitle.isNotBlank()) {
                    Text(
                        text = songSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

