package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuiltInCatalog
import com.example.model.ThemePreset
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState

@Composable
fun ThemesGalleryScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onSelectPreset: (ThemePreset) -> Unit,
    onOpenCustomize: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportCode: () -> String,
    onImportCode: (String) -> Boolean,
    onNotify: (String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var exportedCode by remember { mutableStateOf<String?>(null) }

    var selectedFamily by remember { mutableStateOf<BuiltInCatalog.ThemeFamily?>(null) }
    val families = remember(uiState.allPresets) { BuiltInCatalog.groupIntoFamilies(uiState.allPresets) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("themes_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = tokens.onSurface
                )
            }
            Image(
                painter = painterResource(R.drawable.ic_akca_icon),
                contentDescription = "AKCA CAR Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tema Koleksiyonu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${families.size} tema ailesi • ${uiState.allPresets.size} varyasyon",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
            Surface(
                onClick = onOpenCustomize,
                shape = RoundedCornerShape(50),
                color = tokens.primary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("themes_open_settings_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Tema Ayarları",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.primary,
                        maxLines = 1
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 210.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(families, key = { it.id }) { family ->
                val isFamilyActive = family.presets.any { it.id == uiState.config.activePresetId }
                val activeChild = family.presets.firstOrNull { it.id == uiState.config.activePresetId }
                ThemeFamilyCard(
                    family = family,
                    activePreset = activeChild,
                    isSelected = isFamilyActive,
                    onClick = {
                        if (family.presets.size == 1) {
                            onSelectPreset(family.presets.first())
                        } else {
                            selectedFamily = family
                        }
                    }
                )
            }

            // Neutral content catalog sync card (no hosting source wording anywhere)
            item(span = { GridItemSpan(maxLineSpan) }) {
                CockpitCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = tokens.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        tint = tokens.primary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Tema Paketi Güncelleme",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.onSurface
                                )
                                Text(
                                    text = uiState.updateStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !uiState.isCheckingUpdates,
                            modifier = Modifier.testTag("check_catalog_updates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kontrol Et")
                        }
                    }
                }
            }

            // Preset Share / Import Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                CockpitCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Kişisel Tema Kodu Paylaşımı",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface
                        )
                        Text(
                            text = "Mevcut tüm renk, yerleşim ve gösterge ayarlarını tek bir kodla yedekleyin veya başka cihaza aktarın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    exportedCode = onExportCode()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_preset_button")
                            ) {
                                Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dışa Aktar")
                            }
                            Button(
                                onClick = { showImportDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_preset_button")
                            ) {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kod Yükle")
                            }
                        }
                    }
                }
            }
        }
    }

    if (exportedCode != null) {
        val code = exportedCode!!
        AlertDialog(
            onDismissRequest = { exportedCode = null },
            title = { Text("Tema Kodu Hazır") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Bu kodu kopyalayıp saklayabilir veya başka bir cihazdaki AKCA CAR'a yükleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AKCA CAR Tema", code))
                    onNotify("Tema kodu panoya kopyalandı")
                    exportedCode = null
                }) {
                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kopyala")
                }
            },
            dismissButton = {
                TextButton(onClick = { exportedCode = null }) { Text("Kapat") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Tema Kodu Yükle") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("AD1:...") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (onImportCode(importText)) {
                        importText = ""
                        showImportDialog = false
                    }
                }) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("İptal") }
            }
        )
    }
    selectedFamily?.let { family ->
        ThemeFamilyPickerDialog(
            family = family,
            activePresetId = uiState.config.activePresetId,
            onSelect = { preset ->
                onSelectPreset(preset)
                selectedFamily = null
            },
            onDismiss = { selectedFamily = null }
        )
    }
}

@Composable
fun ThemeFamilyPickerDialog(
    family: BuiltInCatalog.ThemeFamily,
    activePresetId: String,
    onSelect: (ThemePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(family.title, fontWeight = FontWeight.Bold)
                    family.badge?.let { badge ->
                        Surface(shape = RoundedCornerShape(50), color = tokens.primary) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${family.presets.size} varyasyon • Seçmek için dokunun",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                family.presets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { preset ->
                            Box(modifier = Modifier.weight(1f)) {
                                ThemePreviewCard(
                                    preset = preset,
                                    isSelected = preset.id == activePresetId,
                                    onClick = { onSelect(preset) }
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )
}

@Composable
private fun ThemeFamilyCard(
    family: BuiltInCatalog.ThemeFamily,
    activePreset: ThemePreset?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val cover = activePreset ?: family.presets.first()
    val primary = Color(cover.primaryHex)
    val secondary = Color(cover.secondaryHex)
    val bg = Color(cover.backgroundHex)
    val surf = Color(cover.surfaceHex)
    val wp = BuiltInCatalog.wallpaperDrawable(cover.wallpaperId)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_family_${family.id}"),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .background(bg)
            ) {
                if (wp != null) {
                    Image(
                        painter = painterResource(wp),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(surf.copy(alpha = 0.84f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(primary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(secondary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        family.badge?.let { badge ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tokens.primary
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = "${family.presets.size} varyasyon",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tokens.primary,
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(11.dp))
                                Text("AKTİF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = family.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (activePreset != null) "Aktif: ${activePreset.name}" else family.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activePreset != null) tokens.primary else tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    family.presets.take(6).forEach { variant ->
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(variant.primaryHex))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    preset: ThemePreset,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val primary = Color(preset.primaryHex)
    val secondary = Color(preset.secondaryHex)
    val bg = Color(preset.backgroundHex)
    val surf = Color(preset.surfaceHex)
    val wp = BuiltInCatalog.wallpaperDrawable(preset.wallpaperId)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
        )
    ) {
        Column {
            // Live miniature cockpit preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(bg)
            ) {
                if (wp != null) {
                    Image(
                        painter = painterResource(wp),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                ) {
                    // Mini cards inside preview
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(surf.copy(alpha = 0.82f))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(primary)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(if (preset.isLight) Color(0xFF334155) else Color.White.copy(alpha = 0.7f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(surf.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(primary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(secondary)
                                )
                            }
                        }
                    }

                    // Active badge top-right only when selected
                    if (isSelected) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tokens.primary,
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(11.dp))
                                Text("AKTİF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(primary, secondary, bg, surf).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }
        }
    }
}
