package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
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
    val maxSpeedStr: String
)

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
        maxSpeedStr = maxStr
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
