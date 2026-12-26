package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import com.example.model.CockpitConfig
import com.example.model.SpeedUnit
import com.example.ui.components.CockpitCard
import com.example.ui.components.OverspeedWarningBanner
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.resolveDashboardTelemetry
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusGreen
import com.example.viewmodel.CockpitUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
private fun InThemeHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("in_theme_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = tokens.onSurface)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = tokens.onSurface, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
fun NavCompassScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onRequestGps: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit = {},
    onNotify: (String) -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    val gps = uiState.gpsTelemetry
    val cfg = uiState.config
    val rawBearing = gps.bearingDegrees
    val bearing = cfg.applyCompassOffset(rawBearing)
    val telemetry = resolveDashboardTelemetry(uiState)
    val speedVal = telemetry.displayedSpeed
    val activeLimit = telemetry.limitKmh
    val isOverspeed = telemetry.isOverspeed

    val cardinal = when {
        !gps.hasFix && cfg.compassOffsetDeg == 0f -> "--"
        bearing.roundToInt() in 338..360 || bearing.roundToInt() in 0..22 -> "KUZEY"
        bearing.roundToInt() in 23..67 -> "KUZEYDOĞU"
        bearing.roundToInt() in 68..112 -> "DOĞU"
        bearing.roundToInt() in 113..157 -> "GÜNEYDOĞU"
        bearing.roundToInt() in 158..202 -> "GÜNEY"
        bearing.roundToInt() in 203..247 -> "GÜNEYBATI"
        bearing.roundToInt() in 248..292 -> "BATI"
        else -> "KUZEYBATI"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        InThemeHeader(
            title = "Navigasyon & GPS",
            subtitle = "Canlı pusula, yazılımsal kalibrasyon ve hız tabelası",
            onBack = onBack
        ) {
            if (!gps.hasFix) {
                Button(onClick = onRequestGps, modifier = Modifier.padding(end = 8.dp)) {
                    Icon(Icons.Filled.GpsFixed, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GPS Aç")
                }
            }
        }

        if (isOverspeed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                OverspeedWarningBanner()
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            val compassCard: @Composable (Modifier) -> Unit = { mod ->
                CockpitCard(modifier = mod, contentPadding = 14) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val sizeDp = minOf(maxWidth, maxHeight).coerceIn(110.dp, 230.dp)
                            Canvas(modifier = Modifier.size(sizeDp)) {
                                val r = size.minDimension / 2f - 10.dp.toPx()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(
                                    color = tokens.muted.copy(alpha = 0.18f),
                                    radius = r,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                for (i in 0 until 24) {
                                    val ang = (i * 15.0 - 90.0) * (PI / 180.0)
                                    val major = i % 6 == 0
                                    val inner = r - if (major) 14.dp.toPx() else 7.dp.toPx()
                                    drawLine(
                                        color = if (major) tokens.primary else tokens.muted.copy(alpha = 0.4f),
                                        start = Offset(cx + (inner * cos(ang)).toFloat(), cy + (inner * sin(ang)).toFloat()),
                                        end = Offset(cx + (r * cos(ang)).toFloat(), cy + (r * sin(ang)).toFloat()),
                                        strokeWidth = if (major) 3.dp.toPx() else 1.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                val needleAng = (bearing.toDouble() - 90.0) * (PI / 180.0)
                                val tipX = cx + ((r - 22.dp.toPx()) * cos(needleAng)).toFloat()
                                val tipY = cy + ((r - 22.dp.toPx()) * sin(needleAng)).toFloat()
                                drawLine(
                                    color = tokens.primary,
                                    start = Offset(cx, cy),
                                    end = Offset(tipX, tipY),
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(color = tokens.primary, radius = 6.dp.toPx(), center = Offset(cx, cy))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (gps.hasFix || cfg.compassOffsetDeg != 0f) "${bearing.roundToInt()}°" else "--°",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = tokens.onSurface
                                )
                                Text(cardinal, style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                            }
                        }

                        // Software compass calibration (no shaking required on bolted head units!)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pusula Kalibrasyonu (${cfg.compassOffsetDeg.roundToInt()}°)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Kuzeye Sıfırla",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val newOffset = ((-rawBearing) % 360f).let {
                                                if (it > 180f) it - 360f else if (it < -180f) it + 360f else it
                                            }
                                            onMutate { c -> c.copy(compassOffsetDeg = newOffset.roundToInt().toFloat()) }
                                            onNotify("Mevcut yön Kuzey (0°) olarak kalibre edildi")
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(-15, -1, 1, 15).forEach { delta ->
                                    Surface(
                                        onClick = {
                                            onMutate { c ->
                                                val next = (c.compassOffsetDeg + delta).coerceIn(-180f, 180f)
                                                c.copy(compassOffsetDeg = next)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (delta > 0) "+${delta}°" else "${delta}°",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = cfg.compassOffsetDeg,
                                onValueChange = { v -> onMutate { c -> c.copy(compassOffsetDeg = v.roundToInt().toFloat()) } },
                                valueRange = -180f..180f
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sürüşte GPS Yönüyle Otomatik Hizala",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = cfg.compassAutoGpsAlign,
                                    onCheckedChange = { checked -> onMutate { c -> c.copy(compassAutoGpsAlign = checked) } }
                                )
                            }
                        }
                    }
                }
            }

            val statsCard: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                    CockpitCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (gps.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                                        contentDescription = null,
                                        tint = if (gps.hasFix) StatusGreen else tokens.muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(gps.statusText, style = MaterialTheme.typography.labelLarge, color = if (gps.hasFix) StatusGreen else tokens.muted)
                                }
                                Text(
                                    text = if (gps.hasFix || cfg.previewSpeedMode) "${speedVal.roundToInt()} ${cfg.speedUnit.label}" else "-- ${cfg.speedUnit.label}",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (isOverspeed) Color(0xFFFB7185) else tokens.primary
                                )
                                val offsetTag = if (cfg.speedOffsetPercent != 0f) {
                                    " • Sapma: ${if (cfg.speedOffsetPercent > 0f) "+" else ""}${cfg.speedOffsetPercent.roundToInt()}%"
                                } else ""
                                Text(
                                    text = (if (cfg.previewSpeedMode) "Önizleme hızı" else "Canlı GPS hızı") + offsetTag,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                            }
                            if (cfg.speedLimitEnabled) {
                                SpeedLimitSignBadge(
                                    limitKmh = activeLimit,
                                    roadLabel = telemetry.roadLabel,
                                    isOverspeed = isOverspeed,
                                    sizeDp = 82.dp
                                )
                            }
                        }
                    }
                    CockpitCard(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Konum & Araç Durumu", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                                val obd = uiState.obdTelemetry
                                if (obd.isConnected) {
                                    Text(
                                        text = buildString {
                                            obd.batteryVoltage?.let { append("Akü: ${String.format(Locale.US, "%.1fV", it)}") }
                                            obd.coolantTempC?.let {
                                                if (isNotEmpty()) append(" • ")
                                                append("${it}°C")
                                            }
                                            if (isEmpty()) append("OBD Bağlı")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusGreen
                                    )
                                }
                            }
                            Text(
                                text = if (gps.hasFix) {
                                    String.format(Locale.US, "Enlem: %.5f  •  Boylam: %.5f", gps.latitude, gps.longitude)
                                } else "Koordinat için açık alanda GPS sinyali bekleniyor",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                Column {
                                    Text("RAKIM", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                    Text(if (gps.hasFix) "${gps.altitudeMeters.roundToInt()} m" else "--", style = MaterialTheme.typography.titleLarge, color = tokens.onSurface)
                                }
                                Column {
                                    Text("HASSASİYET", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                    Text(if (gps.hasFix) "±${gps.accuracyMeters.roundToInt()} m" else "--", style = MaterialTheme.typography.titleLarge, color = tokens.onSurface)
                                }
                                if (uiState.obdTelemetry.isConnected) {
                                    Column {
                                        Text("VİTES", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                        Text(uiState.obdTelemetry.estimatedGear, style = MaterialTheme.typography.titleLarge, color = tokens.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val liveMapCard: @Composable (Modifier) -> Unit = { mod ->
                com.example.ui.components.EmbeddedLiveMapPanel(
                    gps = gps,
                    defaultMapAppPackage = cfg.defaultMapAppPackage,
                    defaultMapAppLabel = cfg.defaultMapAppLabel,
                    accent = tokens.primary,
                    isLightMap = cfg.isLightTheme,
                    compact = false,
                    onRequestGps = onRequestGps,
                    modifier = mod
                )
            }

            if (isLandscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                    liveMapCard(Modifier.weight(1.35f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                        compassCard(Modifier.weight(1.1f).fillMaxWidth())
                        statsCard(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                    liveMapCard(Modifier.weight(1.25f).fillMaxWidth())
                    statsCard(Modifier.weight(0.9f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun PhoneDialerScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onSaveNumber: (String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    var dialNumber by remember { mutableStateOf("") }
    var activeCallNumber by remember { mutableStateOf<String?>(null) }

    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        InThemeHeader(
            title = "Telefon & Tuş Takımı",
            subtitle = "Tema içi numara paneli ve hızlı geçmiş",
            onBack = onBack
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            val keypadCard: @Composable (Modifier) -> Unit = { mod ->
                CockpitCard(modifier = mod, contentPadding = 14) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.background.copy(alpha = 0.55f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeCallNumber?.let { "Kaydedildi: $it" } ?: dialNumber.ifEmpty { "Numara girin" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (dialNumber.isEmpty() && activeCallNumber == null) tokens.muted else tokens.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (activeCallNumber != null) activeCallNumber = null
                                else if (dialNumber.isNotEmpty()) dialNumber = dialNumber.dropLast(1)
                            }) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, "Sil", tint = tokens.muted)
                            }
                        }

                        keys.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { digit ->
                                    Surface(
                                        onClick = {
                                            activeCallNumber = null
                                            if (dialNumber.length < 18) dialNumber += digit
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.primary.copy(alpha = 0.11f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(digit, style = MaterialTheme.typography.headlineMedium, color = tokens.onSurface)
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (dialNumber.isNotBlank()) {
                                    onSaveNumber(dialNumber)
                                    activeCallNumber = dialNumber
                                    dialNumber = ""
                                }
                            },
                            enabled = dialNumber.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dialer_save_button")
                        ) {
                            Icon(Icons.Filled.Call, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Numarayı Kaydet / Hazırla")
                        }
                    }
                }
            }

            val recentsCard: @Composable (Modifier) -> Unit = { mod ->
                CockpitCard(modifier = mod, contentPadding = 14) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.History, null, tint = tokens.primary, modifier = Modifier.size(18.dp))
                            Text("Son Numaralar", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        }
                        if (uiState.recentNumbers.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Henüz kayıtlı numara yok", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(uiState.recentNumbers) { num ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = tokens.muted.copy(alpha = 0.09f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { dialNumber = num }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(num, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                                            Icon(Icons.Filled.Call, null, tint = tokens.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                    keypadCard(Modifier.weight(1.1f).fillMaxHeight())
                    recentsCard(Modifier.weight(0.9f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)) {
                    keypadCard(Modifier.weight(1.5f).fillMaxWidth())
                    recentsCard(Modifier.weight(0.8f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun QuickMessagesScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        InThemeHeader(
            title = "Hızlı Mesaj & Notlar",
            subtitle = "Tema içinde hazır sürüş mesajları ve notlar",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CockpitCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(120) },
                        placeholder = { Text("Yeni hızlı mesaj / not yaz...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onAddNote(draft.trim())
                                draft = ""
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.quickNotes) { note ->
                    CockpitCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("AKCA CAR Not", note))
                                onNotify("Mesaj panoya kopyalandı")
                            }) {
                                Icon(Icons.Filled.ContentCopy, "Kopyala", tint = tokens.primary)
                            }
                            IconButton(onClick = { onDeleteNote(note) }) {
                                Icon(Icons.Filled.Delete, "Sil", tint = tokens.muted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InThemeBrowserScreen(
    onBack: () -> Unit,
    initialUrl: String? = null,
    isActive: Boolean = true
) {
    val tokens = LocalCockpitTokens.current
    val normalizedStart = remember(initialUrl) {
        val raw = initialUrl?.trim().orEmpty()
        when {
            raw.isBlank() -> "https://www.google.com"
            raw.startsWith("https://") || raw.startsWith("http://") -> raw
            raw.contains(".") -> "https://$raw"
            else -> "https://www.google.com/search?q=${raw.replace(" ", "+")}"
        }
    }
    var urlInput by remember(normalizedStart) { mutableStateOf(normalizedStart) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canWebGoBack by remember { mutableStateOf(false) }

    BackHandler(enabled = isActive && canWebGoBack) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            canWebGoBack = wv.canGoBack()
        } else {
            onBack()
        }
    }

    val bookmarks = listOf(
        "Google" to "https://www.google.com",
        "Hava Durumu" to "https://www.mgm.gov.tr",
        "Wikipedia" to "https://tr.wikipedia.org"
    )

    fun loadUrlNormalized(raw: String) {
        val target = raw.trim().let {
            when {
                it.startsWith("https://") || it.startsWith("http://") -> it
                it.contains(".") -> "https://$it"
                else -> "https://www.google.com/search?q=${it.replace(" ", "+")}"
            }
        }
        urlInput = target
        webViewRef?.loadUrl(target)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        InThemeHeader(
            title = "Tema İçi Tarayıcı",
            subtitle = "Harici tarayıcıya çıkmadan gezin",
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri", tint = tokens.onSurface)
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, "İleri", tint = tokens.onSurface)
            }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { loadUrlNormalized(urlInput) }) {
                Icon(Icons.Filled.Language, "Git", tint = tokens.primary)
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Filled.Refresh, "Yenile", tint = tokens.muted)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bookmarks.forEach { (label, url) ->
                Surface(
                    onClick = { loadUrlNormalized(url) },
                    shape = RoundedCornerShape(50),
                    color = tokens.surface.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        var rendererCrashed by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(tokens.cornerRadius))
                .background(if (rendererCrashed) tokens.surface else Color.White)
        ) {
            if (rendererCrashed) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Tarayıcı motoru yeniden başlatılmalı",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { rendererCrashed = false }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Yeniden Yükle")
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val nextUrl = request?.url?.toString() ?: return false
                                    return if (nextUrl.startsWith("https://") || nextUrl.startsWith("http://")) {
                                        urlInput = nextUrl
                                        false
                                    } else {
                                        true // Stay strictly inside AKCA CAR!
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    canWebGoBack = view?.canGoBack() == true
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: android.webkit.RenderProcessGoneDetail?
                                ): Boolean {
                                    rendererCrashed = true
                                    runCatching {
                                        (view?.parent as? android.view.ViewGroup)?.removeView(view)
                                        view?.destroy()
                                    }
                                    webViewRef = null
                                    return true
                                }
                            }
                            loadUrl(urlInput)
                            webViewRef = this
                        }
                    },
                    onRelease = { wv ->
                        runCatching {
                            wv.stopLoading()
                            wv.removeAllViews()
                            wv.destroy()
                        }
                        if (webViewRef === wv) webViewRef = null
                    }
                )
            }
        }
    }
}
