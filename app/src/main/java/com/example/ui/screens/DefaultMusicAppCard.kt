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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CockpitConfig
import com.example.system.MusicAppOption
import com.example.system.launchAppByPackage
import com.example.system.loadInstalledMusicApps
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import java.util.Locale

@Composable
fun DefaultMusicAppCard(
    config: CockpitConfig,
    hasMediaListenerAccess: Boolean = false,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var showPicker by remember { mutableStateOf(false) }

    val selectedLabel = config.defaultMusicAppLabel.ifBlank { "Otomatik (Aktif Medya)" }
    val hasExplicitApp = config.defaultMusicAppPackage.isNotBlank()

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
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
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = tokens.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Varsayılan Müzik Uygulaması",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Seçili: $selectedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "Ana ekran ve medya kontrol tuşları doğrudan seçtiğiniz müzik uygulamasını (Spotify, YouTube Music, Deezer, Poweramp, VLC vb.) yönetir.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_default_music_app_button")
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uygulama Seç")
                }

                if (hasExplicitApp) {
                    OutlinedButton(
                        onClick = {
                            if (!launchAppByPackage(context, config.defaultMusicAppPackage)) {
                                onNotify("$selectedLabel açılamadı")
                            }
                        },
                        modifier = Modifier.testTag("open_default_music_app_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aç")
                    }
                }
            }

            val hasListenerAccess = hasMediaListenerAccess
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surface.copy(alpha = 0.7f),
                border = BorderStroke(0.75.dp, if (hasListenerAccess) tokens.primary.copy(alpha = 0.35f) else tokens.muted.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (hasListenerAccess) "Şarkı Bilgisi Gösterimi: Aktif" else "Şarkı Bilgisi Gösterimi: Kapalı",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasListenerAccess) tokens.primary else tokens.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Çalan şarkı adı, sanatçı ve albüm kapağını medya kontrolcüsünde ve ekran koruyucuda göstermek için.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            com.example.system.MediaNotificationListener.openNotificationAccessSettings(context)
                            onNotify("Listeden AKCA CAR için erişimi açın")
                        },
                        modifier = Modifier.testTag("open_media_listener_settings_btn")
                    ) {
                        Text(if (hasListenerAccess) "Ayarlar" else "İzni Aç")
                    }
                }
            }
        }
    }

    if (showPicker) {
        MusicAppPickerDialog(
            selectedPackage = config.defaultMusicAppPackage,
            onDismiss = { showPicker = false },
            onSelect = { pkg, label ->
                onMutate {
                    it.copy(
                        defaultMusicAppPackage = pkg,
                        defaultMusicAppLabel = label
                    )
                }
                showPicker = false
            }
        )
    }
}

@Composable
fun MusicAppPickerDialog(
    selectedPackage: String,
    onDismiss: () -> Unit,
    onSelect: (packageName: String, label: String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

    var searchQuery by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<MusicAppOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        apps = loadInstalledMusicApps(context)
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
        title = { Text("Varsayılan Müzik Uygulaması Seç") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Spotify, YouTube Music, VLC...") },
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

                // Default automatic option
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
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Otomatik (Aktif Medya)", style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                            Text("En son çalan uygulamayı kontrol eder", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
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
                                            text = if (app.isDetectedMusicApp) "Müzik / Medya Uygulaması" else "Yüklü Uygulama",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (app.isDetectedMusicApp) tokens.primary else tokens.muted,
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
