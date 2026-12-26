package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CockpitConfig
import com.example.system.MapAppOption
import com.example.system.RoadSpeedLimitService
import com.example.system.launchDefaultMapApp
import com.example.system.loadInstalledMapApps
import com.example.ui.theme.LocalCockpitTokens
import java.util.Locale

@Composable
fun DefaultMapAppContent(
    config: CockpitConfig,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }

    val selectedLabel = config.defaultMapAppLabel.ifBlank { "Sistem Seçici (Otomatik)" }
    val hasExplicitApp = config.defaultMapAppPackage.isNotBlank()
    val (isOnline, netType) = remember(Unit) { RoadSpeedLimitService.detectNetworkInfo(context) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    tint = tokens.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Seçili: $selectedLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ana ekran canlı haritasına dokunduğunuzda bu uygulama açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
        }

        // Honest connectivity chip acknowledging Wi-Fi, Bluetooth, USB, Ethernet, VPN, and Cellular
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isOnline) Color(0xFF10B981).copy(alpha = 0.14f) else Color(0xFFF59E0B).copy(alpha = 0.14f),
            border = BorderStroke(
                0.75.dp,
                if (isOnline) Color(0xFF10B981).copy(alpha = 0.38f) else Color(0xFFF59E0B).copy(alpha = 0.38f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = if (isOnline) Color(0xFF10B981) else Color(0xFFF59E0B),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isOnline) {
                        "Bağlantı Aktif: $netType (Wi-Fi / Bluetooth / USB / Hücresel destekli)"
                    } else {
                        "İnternet yok — Wi-Fi veya Bluetooth internet paylaşınca canlı harita otomatik yüklenir"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onSurface
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showPicker = true },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("pick_default_map_app_button")
            ) {
                Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Harita Uygulaması Seç")
            }

            if (hasExplicitApp) {
                OutlinedButton(
                    onClick = {
                        if (!launchDefaultMapApp(context, config.defaultMapAppPackage)) {
                            onNotify("$selectedLabel açılamadı")
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_default_map_app_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aç")
                }
            }
        }
    }

    if (showPicker) {
        MapAppPickerDialog(
            selectedPackage = config.defaultMapAppPackage,
            onDismiss = { showPicker = false },
            onSelect = { pkg, label ->
                onMutate {
                    it.copy(
                        defaultMapAppPackage = pkg,
                        defaultMapAppLabel = label
                    )
                }
                showPicker = false
            }
        )
    }
}

@Composable
fun MapAppPickerDialog(
    selectedPackage: String,
    onDismiss: () -> Unit,
    onSelect: (packageName: String, label: String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

    var searchQuery by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<MapAppOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        apps = loadInstalledMapApps(context)
        loading = false
    }

    val normalized = remember(searchQuery, trLocale) { searchQuery.trim().lowercase(trLocale) }
    val filtered by remember(apps, normalized) {
        derivedStateOf {
            if (normalized.isEmpty()) apps
            else apps.filter {
                it.label.lowercase(trLocale).contains(normalized) ||
                    it.packageName.lowercase(trLocale).contains(normalized)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Varsayılan Harita Uygulaması") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Google Maps, Yandex, Waze, OsmAnd...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    onClick = { onSelect("", "") },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedPackage.isBlank()) tokens.primary.copy(alpha = 0.16f) else tokens.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedPackage.isBlank()) tokens.primary else tokens.muted.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sistem Seçici (Otomatik)", style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                            Text("Varsayılan Android harita uygulamasını açar", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                        }
                        if (selectedPackage.isBlank()) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Seçili", tint = tokens.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                if (loading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Yüklü uygulamalar taranıyor...", style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isSelected = selectedPackage == app.packageName
                            Surface(
                                onClick = { onSelect(app.packageName, app.label) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) tokens.primary.copy(alpha = 0.16f) else tokens.surface.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (app.iconBitmap != null) {
                                        Image(
                                            bitmap = app.iconBitmap,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(Icons.Filled.Apps, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(28.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.onSurface,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (app.isDetectedMapApp) "Harita / Navigasyon Uygulaması" else "Yüklü Uygulama",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (app.isDetectedMapApp) tokens.primary else tokens.muted,
                                            maxLines = 1
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Seçili", tint = tokens.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Eşleşen uygulama bulunamadı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}
