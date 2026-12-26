package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreset
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.CockpitFont
import com.example.model.DockAppId
import com.example.model.DockPosition
import com.example.model.GaugeStyle
import com.example.model.IconShapeStyle
import com.example.model.LayoutMode
import com.example.ui.components.DockSlotIconVisual
import com.example.ui.components.shapeForIconStyle
import com.example.model.RoadContextMode
import com.example.model.SpeedUnit
import com.example.model.VehicleLightsMode
import com.example.model.WidgetId
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import com.example.system.ObdDeviceOption
import com.example.ui.components.CockpitCard
import com.example.ui.components.ObdDevicePickerDialog
import com.example.ui.components.gearBandsLabel
import com.example.ui.components.resolveDashboardTelemetry
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.fontFamilyFor
import com.example.viewmodel.CockpitUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun SectionHeader(title: String) {
    val tokens = LocalCockpitTokens.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = tokens.onSurface,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun CollapsibleSectionCard(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    badgeColor: Color? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalCockpitTokens.current
    var expanded by remember(title) { mutableStateOf(initiallyExpanded) }
    val resolvedBadgeColor = badgeColor ?: tokens.primary

    CockpitCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (leadingIcon != null) leadingIcon()
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!badge.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = resolvedBadgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = resolvedBadgeColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (!subtitle.isNullOrBlank() && !expanded) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = if (expanded) tokens.primary else tokens.muted,
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 2.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = tokens.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (selected) tokens.primary else tokens.muted.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ThemesQuickTab(
    uiState: CockpitUiState,
    onSelectPreset: (ThemePreset) -> Unit,
    onOpenFullThemes: () -> Unit,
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

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Tema Aileleri (${families.size} kategori • ${uiState.allPresets.size} tema)")
                TextButton(
                    onClick = onOpenFullThemes,
                    modifier = Modifier.testTag("settings_open_full_themes_button")
                ) {
                    Icon(Icons.Filled.OpenInFull, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Tümünü Gör")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                families.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { family ->
                            val activeChild = family.presets.firstOrNull { it.id == uiState.config.activePresetId }
                            val selected = activeChild != null
                            val cover = activeChild ?: family.presets.first()
                            val primary = Color(cover.primaryHex)

                            Surface(
                                onClick = {
                                    if (family.presets.size == 1) onSelectPreset(family.presets.first())
                                    else selectedFamily = family
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.surface.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_family_${family.id}")
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                    ) {
                                        ThemeMiniSchematic(
                                            preset = cover,
                                            category = family.category,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            family.presets.take(5).forEach { v ->
                                                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(v.primaryHex)))
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = primary,
                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                        ) {
                                            Text(
                                                text = family.badge ?: family.category.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = readableOnColor(primary),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Aktif",
                                                tint = tokens.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            text = family.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) tokens.primary else tokens.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (activeChild != null) activeChild.name else "${family.presets.size} tema",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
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

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Tema Kodu Paylaşımı & Yedek")
            Text(
                text = "Tüm renk, widget ve yerleşim ayarlarınızı tek bir kodla saklayın veya başka bir araca aktarın.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { exportedCode = onExportCode() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dışa Aktar")
                }
                Button(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kod Yükle")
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
                OutlinedTextField(
                    value = code,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AKCA CAR Tema", code))
                    onNotify("Tema kodu panoya kopyalandı")
                    exportedCode = null
                }) {
                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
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
}

@Composable
fun AppearanceTab(
    uiState: CockpitUiState,
    onAccent: (Long) -> Unit,
    onCustomColors: (primary: Long?, secondary: Long?, bg: Long?, surface: Long?, isLight: Boolean?) -> Unit,
    onSelectWallpaper: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    if (cfg.activePresetId == "digital_cluster" || cfg.activePresetId.startsWith("cluster_")) {
        DigitalClusterCustomizeCard(
            config = cfg,
            onAccent = onAccent,
            onMutate = onMutate
        )
    }

    CollapsibleSectionCard(
        title = "Ana Vurgu Rengi",
        subtitle = "Tema vurgu tonunu seçin",
        initiallyExpanded = true
    ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuiltInCatalog.accentSwatches.forEach { (name, hex) ->
                    val selected = cfg.effectivePrimary() == Color(hex)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { onAccent(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = name,
                                tint = if (Color(hex).luminance() > 0.55f) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
    }

    CollapsibleSectionCard(
        title = "İkincil Renk & Arka Plan",
        subtitle = "Gradyan ve zemin rengi",
        initiallyExpanded = false
    ) {
            SectionHeader("İkincil Renk (Gradyan)")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuiltInCatalog.accentSwatches.forEach { (name, hex) ->
                    val selected = cfg.effectiveSecondary() == Color(hex)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { onCustomColors(null, hex, null, null, null) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Filled.Check, name, tint = if (Color(hex).luminance() > 0.55f) Color.Black else Color.White)
                        }
                    }
                }
            }

            SectionHeader("Arka Plan Zemini")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuiltInCatalog.bgSwatches.forEach { (name, hex) ->
                    val c = Color(hex)
                    val selected = cfg.effectiveBg() == c
                    val surfaceAuto = if (c.luminance() > 0.5f) 0xFFFFFFFFL else (hex + 0x000A0C10L).coerceAtMost(0xFF282C34L)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c)
                            .clickable {
                                onCustomColors(null, null, hex, surfaceAuto, c.luminance() > 0.5f)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Filled.Check, name, tint = if (c.luminance() > 0.5f) Color.Black else Color.White)
                        }
                    }
                }
            }
    }

    CollapsibleSectionCard(
        title = "Duvar Kağıdı",
        subtitle = "Hazır arkaplan veya galeri fotoğrafı",
        initiallyExpanded = false
    ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuiltInCatalog.wallpapers.forEach { wp ->
                    val selected = cfg.wallpaperId == wp.id
                    Surface(
                        onClick = { onSelectWallpaper(wp.id) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) tokens.primary else tokens.muted.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.size(width = 112.dp, height = 70.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
                            if (wp.drawableRes != null) {
                                Image(
                                    painter = painterResource(wp.drawableRes),
                                    contentDescription = wp.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = wp.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_custom_wallpaper_button")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Galeriden Kendi Fotoğrafını Seç")
            }
    }

    CollapsibleSectionCard(
        title = "Kartlar & Işık Efektleri",
        subtitle = "Karartma, saydamlık, köşe ve parlama",
        initiallyExpanded = false
    ) {
            LabeledSlider(
                label = "Duvar Kağıdı Karartma",
                valueText = "${(cfg.wallpaperDim * 100).roundToInt()}%",
                value = cfg.wallpaperDim,
                range = 0f..0.8f
            ) { v -> onMutate { it.copy(wallpaperDim = v) } }

            LabeledSlider(
                label = "Kart Saydamlığı",
                valueText = "${(cfg.cardOpacity * 100).roundToInt()}%",
                value = cfg.cardOpacity,
                range = 0.35f..1f
            ) { v -> onMutate { it.copy(cardOpacity = v) } }

            LabeledSlider(
                label = "Köşe Yumuşaklığı",
                valueText = "${cfg.cornerRadiusDp} dp",
                value = cfg.cornerRadiusDp.toFloat(),
                range = 4f..32f
            ) { v -> onMutate { it.copy(cornerRadiusDp = v.roundToInt()) } }

            LabeledSlider(
                label = "Çerçeve Parlama",
                valueText = "${(cfg.borderGlow * 100).roundToInt()}%",
                value = cfg.borderGlow,
                range = 0f..1f
            ) { v -> onMutate { it.copy(borderGlow = v) } }

            SwitchRow(
                label = "Ortam Işığı Gradyanı",
                checked = cfg.ambientGlowEnabled,
                onCheckedChange = { checked -> onMutate { it.copy(ambientGlowEnabled = checked) } }
            )
    }
}

@Composable
fun LayoutTab(
    uiState: CockpitUiState,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    CollapsibleSectionCard(
        title = "Auto-Layout (Otomatik Ekran Uyumu)",
        subtitle = cfg.layoutMode.label,
        initiallyExpanded = true
    ) {
            Text(
                text = "Her multimedya boyutuna (7\"-12.3\", yatay, kare, dikey) otomatik uyum sağlar. İsterseniz yerleşimi sabitleyebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LayoutMode.entries.forEach { mode ->
                    OptionPill(
                        label = mode.label,
                        selected = cfg.layoutMode == mode,
                        onClick = { onMutate { it.copy(layoutMode = mode) } }
                    )
                }
            }
            Text(
                text = cfg.layoutMode.description,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primary
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.background.copy(alpha = 0.7f))
                    .padding(10.dp)
            ) {
                when (cfg.layoutMode) {
                    LayoutMode.WIDE, LayoutMode.AUTO -> Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(tokens.primary.copy(alpha = 0.25f)))
                        Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(tokens.secondary.copy(alpha = 0.28f)))
                            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(tokens.muted.copy(alpha = 0.28f)))
                        }
                    }
                    LayoutMode.SPLIT -> Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(tokens.primary.copy(alpha = 0.25f)))
                        Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(tokens.secondary.copy(alpha = 0.25f)))
                    }
                    LayoutMode.COMPACT -> Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(tokens.primary.copy(alpha = 0.25f)))
                        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(tokens.secondary.copy(alpha = 0.25f)))
                    }
                }
            }
    }

    CollapsibleSectionCard(
        title = "Ana Panel & Izgara",
        subtitle = if (cfg.unifiedHeroStage) "Birleşik panel" else "Ayrı widget kartları",
        initiallyExpanded = false
    ) {
            SwitchRow(
                label = "Birleşik Ana Panel (Saat + Hız)",
                subtitle = "Kapatırsanız saat ve hız ayrı widget kartlarına bölünür ve serbestçe sıralanır",
                checked = cfg.unifiedHeroStage,
                onCheckedChange = { checked -> onMutate { it.copy(unifiedHeroStage = checked) } }
            )
            if (cfg.unifiedHeroStage) {
                SwitchRow(
                    label = "Tarih Satırını Göster",
                    checked = cfg.heroShowDate,
                    onCheckedChange = { checked -> onMutate { it.copy(heroShowDate = checked) } }
                )
                SwitchRow(
                    label = "Hız Çubuğunu Göster",
                    checked = cfg.heroShowSpeedBar,
                    onCheckedChange = { checked -> onMutate { it.copy(heroShowSpeedBar = checked) } }
                )
            }
            SwitchRow(
                label = "Tam Ekran (Üst & Alt Barı Gizle)",
                subtitle = "Araç multimedyasında bildirim ve navigasyon çubuklarını gizler. Gerekirse kenardan kaydırıp görebilirsiniz.",
                checked = cfg.immersiveFullscreen,
                onCheckedChange = { checked -> onMutate { it.copy(immersiveFullscreen = checked) } }
            )
    }

    CollapsibleSectionCard(
        title = "Ölçek & Boşluklar",
        subtitle = "%${(cfg.uiScale * 100).roundToInt()} • ${cfg.widgetSpacingDp} dp",
        initiallyExpanded = false
    ) {
            LabeledSlider(
                label = "Metin & Gösterge Ölçeği",
                valueText = "${(cfg.uiScale * 100).roundToInt()}%",
                value = cfg.uiScale,
                range = 0.85f..1.2f
            ) { v -> onMutate { it.copy(uiScale = v) } }

            LabeledSlider(
                label = "Kartlar Arası Boşluk",
                valueText = "${cfg.widgetSpacingDp} dp",
                value = cfg.widgetSpacingDp.toFloat(),
                range = 6f..20f
            ) { v -> onMutate { it.copy(widgetSpacingDp = v.roundToInt()) } }
    }

    CollapsibleSectionCard(
        title = "Dock Konumu & Boyutları",
        subtitle = "${cfg.dockPosition.label} • ${cfg.dockIconSizeDp} dp simge",
        initiallyExpanded = false
    ) {
            SectionHeader("Dock Konumu")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockPosition.entries.forEach { pos ->
                    OptionPill(
                        label = pos.label,
                        selected = cfg.dockPosition == pos,
                        onClick = { onMutate { it.copy(dockPosition = pos) } }
                    )
                }
            }

            SectionHeader("İkon Şekli")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconShapeStyle.entries.forEach { style ->
                    val selected = cfg.iconShape == style
                    Surface(
                        onClick = { onMutate { it.copy(iconShape = style) } },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) tokens.primary.copy(alpha = 0.2f) else tokens.muted.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, if (selected) tokens.primary else Color.Transparent)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(shapeForIconStyle(style))
                                    .background(if (selected) tokens.primary else tokens.muted.copy(alpha = 0.35f))
                            )
                            Text(style.label, style = MaterialTheme.typography.labelSmall, color = tokens.onSurface)
                        }
                    }
                }
            }

            SwitchRow(
                label = "Dock Yazı Etiketleri",
                checked = cfg.showDockLabels,
                onCheckedChange = { checked -> onMutate { it.copy(showDockLabels = checked) } }
            )

            SectionHeader("Dock Boyutları (Tüm Temalar)")
            Text(
                text = "Eklediğiniz dock uygulamaları ve boyut ayarları tüm temalarda sabit kalır (odak temaları hariç).",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            LabeledSlider(
                label = "Simge Boyutu",
                valueText = "${cfg.dockIconSizeDp} dp",
                value = cfg.dockIconSizeDp.toFloat().coerceIn(36f, 72f),
                range = 36f..72f
            ) { v -> onMutate { it.copy(dockIconSizeDp = v.roundToInt()) } }

            LabeledSlider(
                label = "Alt Çubuk Dikey Dolgu",
                valueText = "${cfg.dockVerticalPaddingDp} dp",
                value = cfg.dockVerticalPaddingDp.toFloat().coerceIn(2f, 16f),
                range = 2f..16f
            ) { v -> onMutate { it.copy(dockVerticalPaddingDp = v.roundToInt()) } }

            LabeledSlider(
                label = "Simge Aralığı",
                valueText = "${cfg.dockItemSpacingDp} dp",
                value = cfg.dockItemSpacingDp.toFloat().coerceIn(0f, 20f),
                range = 0f..20f
            ) { v -> onMutate { it.copy(dockItemSpacingDp = v.roundToInt()) } }
    }
}

@Composable
fun GaugesAndFontTab(
    uiState: CockpitUiState,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Hız Göstergesi Stili")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GaugeStyle.entries.forEach { style ->
                    OptionPill(
                        label = style.label,
                        selected = cfg.gaugeStyle == style,
                        onClick = { onMutate { it.copy(gaugeStyle = style) } }
                    )
                }
            }

            SectionHeader("Hız Birimi")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeedUnit.entries.forEach { unit ->
                    OptionPill(
                        label = unit.label.uppercase(),
                        selected = cfg.speedUnit == unit,
                        onClick = { onMutate { it.copy(speedUnit = unit) } }
                    )
                }
            }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Yazı Tipi (Kokpit Fontu)")
            CockpitFont.entries.forEach { font ->
                val selected = cfg.fontFamily == font
                Surface(
                    onClick = { onMutate { it.copy(fontFamily = font) } },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tokens.primary.copy(alpha = 0.16f) else tokens.muted.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (selected) tokens.primary else Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${font.label}  •  128 km/s",
                            fontFamily = fontFamilyFor(font),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface
                        )
                        if (selected) {
                            Icon(Icons.Filled.Check, null, tint = tokens.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Saat & Karşılama")
            SwitchRow(
                label = "24 Saat Formatı",
                checked = cfg.clock24h,
                onCheckedChange = { checked -> onMutate { it.copy(clock24h = checked) } }
            )
            SwitchRow(
                label = "Saniyeyi Göster",
                checked = cfg.showSeconds,
                onCheckedChange = { checked -> onMutate { it.copy(showSeconds = checked) } }
            )
            SwitchRow(
                label = "Karşılama Satırı",
                checked = cfg.showGreeting,
                onCheckedChange = { checked -> onMutate { it.copy(showGreeting = checked) } }
            )
            OutlinedTextField(
                value = cfg.driverName,
                onValueChange = { v -> onMutate { it.copy(driverName = v.take(24)) } },
                label = { Text("Sürücü Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cfg.carModel,
                onValueChange = { v -> onMutate { it.copy(carModel = v.take(32)) } },
                label = { Text("Araç Modeli / Kokpit Adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetsAndDockTab(
    uiState: CockpitUiState,
    onToggleWidget: (WidgetId) -> Unit,
    onMoveWidget: (WidgetId, Int) -> Unit,
    onToggleShortcutApp: (DockAppId) -> Unit,
    onMoveShortcutApp: (DockAppId, Int) -> Unit,
    onToggleDockApp: (DockAppId) -> Unit,
    onMoveDockApp: (DockAppId, Int) -> Unit,
    onOpenDockCustomizer: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAddExternalShortcut: (packageName: String, label: String) -> Unit = { _, _ -> },
    onRemoveShortcutSlot: (String) -> Unit = {},
    onMoveShortcutSlot: (String, Int) -> Unit = { _, _ -> },
    onSetFixedShortcut: (index: Int, packageName: String, label: String) -> Unit = { _, _, _ -> },
    onClearFixedShortcut: (index: Int) -> Unit = {}
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader("Ana Ekran Widget'ları & Sıra")
            Text(
                text = "İstediğiniz widget'ı açın, kapatın veya sıralayın. Klima paneli opsiyoneldir; dijital kliması olmayan araçlarda kapalı bırakabilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            cfg.widgetOrder.forEachIndexed { idx, widget ->
                val enabled = widget in cfg.enabledWidgets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(widget.label, style = MaterialTheme.typography.bodyLarge, color = tokens.onSurface)
                        Text(widget.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                    }
                    IconButton(onClick = { onMoveWidget(widget, -1) }, enabled = idx > 0) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Yukarı Taşı", tint = if (idx > 0) tokens.primary else tokens.muted.copy(alpha = 0.3f))
                    }
                    IconButton(onClick = { onMoveWidget(widget, 1) }, enabled = idx < cfg.widgetOrder.lastIndex) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Aşağı Taşı", tint = if (idx < cfg.widgetOrder.lastIndex) tokens.primary else tokens.muted.copy(alpha = 0.3f))
                    }
                    Switch(checked = enabled, onCheckedChange = { onToggleWidget(widget) })
                }
            }
            SwitchRow(
                label = "Birleşik Ana Panel",
                subtitle = "Saat ve hızı tek kartta birleştir (kapalıysa her biri bağımsız taşınır)",
                checked = cfg.unifiedHeroStage,
                onCheckedChange = { checked -> onMutate { it.copy(unifiedHeroStage = checked) } }
            )
        }
    }

    var showShortcutAppPicker by remember { mutableStateOf(false) }
    val activeShortcuts = cfg.effectiveShortcutItems
    val addedExternalShortcuts = remember(activeShortcuts) {
        activeShortcuts.mapNotNull { it.appPackageName.takeIf(String::isNotBlank) }.toSet()
    }
    val activeBuiltInShortcuts = remember(activeShortcuts) {
        activeShortcuts.mapNotNull { it.builtInApp }.toSet()
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader("Hızlı Kısayollar Kartı (${activeShortcuts.size}/4)")
            Text(
                text = "Kısayol kartına cihazdaki herhangi bir uygulamayı (Spotify, YouTube, Haritalar...) veya AKCA aracını ekleyin.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            Button(
                onClick = { showShortcutAppPicker = true },
                enabled = activeShortcuts.size < 4,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (activeShortcuts.size < 4) "Yüklü Uygulama Ekle"
                    else "Dolu (4/4) — Önce birini kaldırın"
                )
            }
            activeShortcuts.forEachIndexed { idx, slot ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, tokens.muted.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockSlotIconVisual(
                            slot = slot,
                            isSelected = false,
                            shape = shapeForIconStyle(cfg.iconShape),
                            sizeDp = 34.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slot.effectiveLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (slot.isExternalApp) "Cihaz uygulaması" else "Tema içi araç",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (slot.isExternalApp) tokens.primary else tokens.muted
                            )
                        }
                        IconButton(onClick = { onMoveShortcutSlot(slot.id, -1) }, enabled = idx > 0) {
                            Icon(Icons.Filled.ArrowUpward, "Yukarı", tint = if (idx > 0) tokens.primary else tokens.muted.copy(alpha = 0.3f))
                        }
                        IconButton(onClick = { onMoveShortcutSlot(slot.id, 1) }, enabled = idx < activeShortcuts.lastIndex) {
                            Icon(Icons.Filled.ArrowDownward, "Aşağı", tint = if (idx < activeShortcuts.lastIndex) tokens.primary else tokens.muted.copy(alpha = 0.3f))
                        }
                        IconButton(
                            onClick = { onRemoveShortcutSlot(slot.id) },
                            enabled = activeShortcuts.size > 1
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                "Kaldır",
                                tint = if (activeShortcuts.size > 1) Color(0xFFEF4444) else tokens.muted.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
            if (activeShortcuts.size < 4) {
                Text("Hazır Tema İçi Araç Ekle", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DockAppId.entries.filter { it != DockAppId.HOME && it !in activeBuiltInShortcuts }.forEach { app ->
                        Surface(
                            onClick = { onToggleShortcutApp(app) },
                            shape = RoundedCornerShape(50),
                            color = tokens.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "+ ${app.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShortcutAppPicker) {
        InstalledAppPickerDialog(
            title = "Hızlı Kısayol Uygulaması Seç",
            alreadyAddedPackages = addedExternalShortcuts,
            onDismiss = { showShortcutAppPicker = false },
            onSelect = { app ->
                onAddExternalShortcut(app.packageName, app.label)
                showShortcutAppPicker = false
            }
        )
    }

    var fixedSlotToPick by remember { mutableStateOf<Int?>(null) }
    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("4 Sabit Kısayol (Tüm Temalarda)")
            Text(
                text = "Seçtiğiniz 4 uygulama tema değiştirseniz bile Dijital Kokpit, Analog Çift Kadran ve Spor HUD temalarında alt barın sağında ve solunda sabit kalır.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            (0 until 4).forEach { idx ->
                val slot = cfg.fixedQuickShortcuts.getOrNull(idx)
                val sideLabel = if (idx < 2) "Sol ${idx + 1}" else "Sağ ${idx - 1}"
                val hasApp = !slot?.appPackageName.isNullOrBlank()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surface.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, if (hasApp) tokens.primary.copy(alpha = 0.35f) else tokens.muted.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = sideLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(44.dp)
                        )
                        Text(
                            text = if (hasApp) slot?.effectiveLabel.orEmpty() else "Boş — Uygulama Seç",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hasApp) tokens.onSurface else tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { fixedSlotToPick = idx }) {
                            Text(if (hasApp) "Değiştir" else "Seç")
                        }
                        if (hasApp) {
                            IconButton(onClick = { onClearFixedShortcut(idx) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Temizle", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    fixedSlotToPick?.let { slotIdx ->
        InstalledAppPickerDialog(
            title = "Sabit Kısayol #${slotIdx + 1} Seç",
            alreadyAddedPackages = emptySet(),
            onDismiss = { fixedSlotToPick = null },
            onSelect = { app ->
                onSetFixedShortcut(slotIdx, app.packageName, app.label)
                fixedSlotToPick = null
            }
        )
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Alt Çubuk (Dock) Özelleştirme")
            Text(
                text = "Alt çubuğa cihazdaki herhangi bir yüklü uygulamayı (Spotify, YouTube, Haritalar...) ekleyebilir, sıralayabilir, kaldırabilir veya özel simge seçebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            androidx.compose.material3.Button(
                onClick = onOpenDockCustomizer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Alt Çubuğu Tamamen Düzenle (${cfg.dockItems.size} öğe)")
            }
            Text(
                text = "İpucu: Ana ekrandaki alt çubuğun herhangi bir simgesine uzun basarak da doğrudan düzenleme penceresini açabilirsiniz.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primary
            )
        }
    }
}

@Composable
fun ScreensTab(
    uiState: CockpitUiState,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onPreviewBootSplash: () -> Unit,
    onPreviewScreensaver: () -> Unit
) {
    val cfg = uiState.config
    BootSplashSettingsCard(
        config = cfg,
        onMutate = onMutate,
        onPreviewBootSplash = onPreviewBootSplash
    )
    ScreensaverSettingsCard(
        config = cfg,
        onMutate = onMutate,
        onPreviewScreensaver = onPreviewScreensaver
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaOnlyTab(
    uiState: CockpitUiState,
    onVolumeSlider: (Float) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit
) {
    val cfg = uiState.config

    DefaultMusicAppCard(
        config = cfg,
        hasMediaListenerAccess = uiState.hasMediaListenerAccess,
        onMutate = onMutate,
        onNotify = onNotify
    )

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader("Sistem Medya Sesi")
            LabeledSlider(
                label = "Ses Seviyesi",
                valueText = "${(uiState.volumeFraction * 100).roundToInt()}%",
                value = uiState.volumeFraction,
                range = 0f..1f,
                onValueChange = onVolumeSlider
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedAndSafetyTab(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onDisableGps: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    CollapsibleSectionCard(
        title = "Canlı GPS Hız Ölçer & Sapma Ayarı",
        subtitle = uiState.gpsTelemetry.statusText,
        badge = if (uiState.gpsTelemetry.hasFix) "AKTİF" else null,
        badgeColor = StatusGreen,
        initiallyExpanded = true
    ) {
            SwitchRow(
                label = uiState.gpsTelemetry.statusText,
                subtitle = "Hız, rakım, yön ve yolculuk verisi için cihaz GPS'ini kullanır",
                checked = cfg.gpsSpeedEnabled,
                onCheckedChange = { enabled -> if (enabled) onRequestGps() else onDisableGps() }
            )
            if (uiState.gpsTelemetry.hasFix) {
                Text(
                    text = "Canlı bağlantı aktif",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusGreen
                )
            }
            val sign = if (cfg.speedOffsetPercent > 0f) "+" else ""
            LabeledSlider(
                label = "Hız Sapma Kalibrasyonu",
                valueText = "$sign${cfg.speedOffsetPercent.roundToInt()}%",
                value = cfg.speedOffsetPercent,
                range = -15f..15f
            ) { v -> onMutate { it.copy(speedOffsetPercent = v.roundToInt().toFloat()) } }
            Text(
                text = "GPS hızını aracınızın kadranına eşitlemek için % sapma değeri girebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
    }

    CollapsibleSectionCard(
        title = "Varsayılan Harita Uygulaması",
        subtitle = cfg.defaultMapAppLabel.ifBlank { "Otomatik (Sistem Seçici)" },
        badge = if (cfg.defaultMapAppPackage.isNotBlank()) "SEÇİLİ" else null,
        badgeColor = StatusGreen,
        initiallyExpanded = true
    ) {
        DefaultMapAppContent(
            config = cfg,
            onMutate = onMutate,
            onNotify = onNotify
        )
    }

    // Traffic Sign Speed Limit & Overspeed Warning card (strictly automatic: online GPS, offline cache)
    CollapsibleSectionCard(
        title = "Hız Tabelası & Aşırı Hız Uyarısı",
        subtitle = "${cfg.speedLimitRefreshIntervalSec} sn yenileme • ${cfg.roadContextMode.label}",
        badge = if (cfg.speedLimitEnabled) "${uiState.roadSpeedLimit.limitKmh.takeIf { it > 0 } ?: cfg.speedLimitFallbackKmh}" else "KAPALI",
        initiallyExpanded = false
    ) {
            SwitchRow(
                label = "Hız Tabelasını ve Uyarıyı Göster",
                subtitle = "İnternette canlı GPS, internet yokken otomatik offline önbellek kullanılır",
                checked = cfg.speedLimitEnabled,
                onCheckedChange = { on -> onMutate { it.copy(speedLimitEnabled = on) } }
            )
            if (cfg.speedLimitEnabled) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.primary.copy(alpha = 0.10f),
                    border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sl = uiState.roadSpeedLimit
                    val metaParts = buildList {
                        add("${sl.limitKmh} km/s")
                        if (sl.connectionType.isNotBlank()) add(sl.connectionType)
                        if (sl.roadLabel.isNotBlank()) add(sl.roadLabel)
                        if (sl.countryCode.isNotBlank()) add(sl.countryCode)
                        if (sl.isFromLiveMap) {
                            if (sl.roadClassLabel.isNotBlank()) add(sl.roadClassLabel)
                            add(if (sl.isExplicitSign) "Harita Tabelası" else "Yol Sınıfı")
                        }
                    }.joinToString(" • ")
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = when {
                                sl.isFromLiveMap -> "Otomatik Durum: Canlı GPS ($metaParts)"
                                sl.isOfflineFallback -> "Otomatik Durum: Offline ($metaParts)"
                                else -> "Otomatik Durum: ${sl.roadLabel.ifBlank { "GPS sinyali bekleniyor" }}" +
                                    if (sl.connectionType.isNotBlank()) " • ${sl.connectionType}" else ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurface
                        )
                        val detailParts = buildList {
                            if (sl.roadName.isNotBlank()) add(sl.roadName)
                            if (sl.reasonHint.isNotBlank()) add(sl.reasonHint)
                        }.joinToString(" • ")
                        if (detailParts.isNotBlank() && sl.isFromLiveMap) {
                            Text(
                                text = detailParts,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted
                            )
                        }
                    }
                }
                Text("Sorgu Yenileme Süresi (Saniye)", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2, 3, 5, 8).forEach { sec ->
                        OptionPill(
                            label = "$sec sn",
                            selected = cfg.speedLimitRefreshIntervalSec == sec,
                            onClick = { onMutate { it.copy(speedLimitRefreshIntervalSec = sec) } }
                        )
                    }
                }
                Text(
                    text = "Yol değişikliği mesafeye değil süreye bağlı olarak sorgulanır. SIM kartsız multimedyalarda Wi-Fi, Bluetooth, USB veya mobil internet otomatik kullanılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
                Text("Yol Ortamı (Dünya Geneli)", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoadContextMode.entries.forEach { mode ->
                        OptionPill(
                            label = mode.label,
                            selected = cfg.roadContextMode == mode,
                            onClick = { onMutate { it.copy(roadContextMode = mode) } }
                        )
                    }
                }
                Text(
                    text = "Otomatik mod; mahalle/yerleşim sınırı, sokak/kavşak yoğunluğu, kaldırım/geçit ve gerçek fiziki orta refüj geometrisini birlikte analiz eder. Tek yönlü şehir içi cadde ve bulvarlar bölünmüş yol sayılmaz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
                Text("Şehir İçi Bölünmüş Yol Varsayılanı (km/s)", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(50, 70, 80, 82, 90).forEach { lim ->
                        OptionPill(
                            label = "$lim",
                            selected = cfg.urbanDividedLimitKmh == lim,
                            onClick = { onMutate { it.copy(urbanDividedLimitKmh = lim) } }
                        )
                    }
                }
                Text(
                    text = "Yalnızca açık hız tabelası olmayan şehir içi ana arter/çevre yollarında (D-400, D-817 vb.) kullanılır. Normal şehir içi yollar, caddeler ve bulvarlar varsayılan olarak 50 km/s gösterilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
                Text("Uyarı Toleransı (+km/s)", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 5, 10, 15).forEach { tol ->
                        OptionPill(
                            label = "+$tol",
                            selected = cfg.speedLimitToleranceKmh == tol,
                            onClick = { onMutate { it.copy(speedLimitToleranceKmh = tol) } }
                        )
                    }
                }
                SwitchRow(
                    label = "Sesli Aşırı Hız İkazı",
                    subtitle = "Müzik sesini kısarak alarm kanalından güçlü uyarı çalar",
                    checked = cfg.speedLimitSoundAlert,
                    onCheckedChange = { on -> onMutate { it.copy(speedLimitSoundAlert = on) } }
                )
                val alertContext = LocalContext.current
                OutlinedButton(
                    onClick = { com.example.system.OverspeedAlertAudio.play(alertContext) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_overspeed_sound_button")
                ) {
                    Text("Uyarı Sesini Test Et")
                }
            }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleObdTab(
    uiState: CockpitUiState,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onConnectObd: (address: String, name: String) -> Unit = { _, _ -> },
    onDisconnectObd: () -> Unit = {},
    onListPairedObd: () -> List<ObdDeviceOption> = { emptyList() }
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current
    val telemetry = resolveDashboardTelemetry(uiState)
    var showObdPicker by remember { mutableStateOf(false) }

    // Real OBD-II Bluetooth ELM327 card
    val obd = uiState.obdTelemetry
    CollapsibleSectionCard(
        title = "OBD-II Bluetooth Araç Verileri",
        subtitle = obd.statusText,
        badge = if (obd.isConnected) "BAĞLI" else null,
        badgeColor = StatusGreen,
        leadingIcon = {
            Icon(
                imageVector = if (obd.isConnected) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                contentDescription = null,
                tint = if (obd.isConnected) StatusGreen else tokens.primary,
                modifier = Modifier.size(20.dp)
            )
        },
        initiallyExpanded = false
    ) {
            Text(
                text = obd.statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (obd.isConnected) StatusGreen else tokens.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showObdPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (obd.isConnected) "Cihaz Değiştir" else "OBD-II Bağlan")
                }
                if (obd.isConnected) {
                    OutlinedButton(onClick = onDisconnectObd) {
                        Text("Kes")
                    }
                }
            }
            SwitchRow(
                label = "Açılışta Otomatik Bağlan",
                subtitle = cfg.obdDeviceName.ifBlank { "Henüz kayıtlı OBD cihazı yok" },
                checked = cfg.obdAutoConnect,
                onCheckedChange = { on -> onMutate { it.copy(obdAutoConnect = on) } }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val items = listOf(
                    "Akü" to (obd.batteryVoltage?.let { String.format(Locale.US, "%.1fV", it) } ?: "--"),
                    "Motor" to (obd.coolantTempC?.let { "$it°C" } ?: "--"),
                    "Devir" to (obd.rpm?.let { "$it" } ?: "--"),
                    "Vites" to obd.estimatedGear,
                    "Yük" to (obd.engineLoadPct?.let { "%$it" } ?: "--"),
                    "Gaz" to (obd.throttlePct?.let { "%$it" } ?: "--"),
                    "Yakıt" to (obd.fuelLevelPct?.let { "%$it" } ?: "--"),
                    "Emme" to (obd.intakeTempC?.let { "$it°C" } ?: "--")
                )
                items.forEach { (k, v) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surface.copy(alpha = 0.72f),
                        border = BorderStroke(0.75.dp, tokens.muted.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(k, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                            Text(v, style = MaterialTheme.typography.titleSmall, color = tokens.onSurface, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
    }

    if (showObdPicker) {
        ObdDevicePickerDialog(
            obdTelemetry = obd,
            onListPaired = onListPairedObd,
            onConnect = onConnectObd,
            onDisconnect = onDisconnectObd,
            onDismiss = { showObdPicker = false }
        )
    }

    // Speed-based gear estimation card when OBD-II is disconnected
    CollapsibleSectionCard(
        title = "Vites Göstergesi (OBD Yokken)",
        subtitle = "${cfg.forwardGearCount} İleri / ${cfg.reverseGearCount} Geri",
        badge = if (telemetry.gearText.isNotBlank()) {
            if (telemetry.isGearEstimated) "V:${telemetry.gearText} • TAHMİNİ" else "V:${telemetry.gearText} • OBD"
        } else null,
        initiallyExpanded = true
    ) {
            SwitchRow(
                label = "Hıza Göre Tahmini Vites Göster",
                subtitle = "OBD bağlı değilken hız aralıklarından vites tahmini yapılır",
                checked = cfg.gearIndicatorEnabled,
                onCheckedChange = { on -> onMutate { it.copy(gearIndicatorEnabled = on) } }
            )
            if (cfg.gearIndicatorEnabled) {
                SwitchRow(
                    label = "Dururken Boş (N) Göster",
                    checked = cfg.showNeutralWhenStopped,
                    onCheckedChange = { on -> onMutate { it.copy(showNeutralWhenStopped = on) } }
                )
                Text("İleri Vites Sayısı", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 5, 6, 7, 8).forEach { g ->
                        OptionPill(
                            label = "$g İleri",
                            selected = cfg.forwardGearCount == g,
                            onClick = { onMutate { it.copy(forwardGearCount = g) } }
                        )
                    }
                }
                Text("Geri Vites Sayısı", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2).forEach { r ->
                        OptionPill(
                            label = "$r Geri",
                            selected = cfg.reverseGearCount == r,
                            onClick = { onMutate { it.copy(reverseGearCount = r) } }
                        )
                    }
                }
                Text("Hız - Vites Tablosu (${cfg.forwardGearCount} İleri / ${cfg.reverseGearCount} Geri)", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gearBandsLabel(cfg.forwardGearCount).forEach { (range, label) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.surface.copy(alpha = 0.72f),
                            border = BorderStroke(0.75.dp, tokens.muted.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(range, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.onSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
    }

    // Car silhouette lights, doors, trunk & hazards (honestly labeled manual/preview controls)
    CollapsibleSectionCard(
        title = "Araç Silüeti & Işıklar",
        subtitle = "Park/gece farları, kapı, bagaj ve dörtlü testi",
        badge = "MANUEL / ÖNİZLEME",
        badgeColor = StatusAmber,
        initiallyExpanded = false
    ) {
            Text(
                text = "Standart ELM327 OBD-II kapı, bagaj ve far verisi yayınlamadığı için park lambaları gece/karartmaya göre otomatik yanar; kapı ve dörtlü kontrolleri manuel/önizlemedir.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            Text("Park / Gece Lambaları", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleLightsMode.entries.forEach { mode ->
                    OptionPill(
                        label = mode.label,
                        selected = cfg.vehicleLightsMode == mode,
                        onClick = { onMutate { it.copy(vehicleLightsMode = mode) } }
                    )
                }
            }
            Text("Kapı, Bagaj & Dörtlü Testi", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OptionPill(
                    label = if (cfg.vehicleLeftDoorOpen) "Sol Kapı: Açık" else "Sol Kapı",
                    selected = cfg.vehicleLeftDoorOpen,
                    onClick = { onMutate { it.copy(vehicleLeftDoorOpen = !it.vehicleLeftDoorOpen) } }
                )
                OptionPill(
                    label = if (cfg.vehicleRightDoorOpen) "Sağ Kapı: Açık" else "Sağ Kapı",
                    selected = cfg.vehicleRightDoorOpen,
                    onClick = { onMutate { it.copy(vehicleRightDoorOpen = !it.vehicleRightDoorOpen) } }
                )
                OptionPill(
                    label = if (cfg.vehicleTrunkOpen) "Bagaj: Açık" else "Bagaj",
                    selected = cfg.vehicleTrunkOpen,
                    onClick = { onMutate { it.copy(vehicleTrunkOpen = !it.vehicleTrunkOpen) } }
                )
                OptionPill(
                    label = if (cfg.vehicleHazardsOn) "Dörtlü: Açık" else "Dörtlü Flaşör",
                    selected = cfg.vehicleHazardsOn,
                    onClick = { onMutate { it.copy(vehicleHazardsOn = !it.vehicleHazardsOn) } }
                )
            }
    }

    CollapsibleSectionCard(
        title = "Gösterge Önizleme Testi",
        subtitle = if (cfg.previewSpeedMode) "${cfg.previewSpeedKmh} km/s test aktif" else "Park halinde hız testi",
        badge = "ÖNİZLEME",
        badgeColor = StatusAmber,
        initiallyExpanded = false
    ) {
            Text(
                text = "Park halindeyken hız göstergesi tasarımını test etmek için kullanılır. Gerçek GPS verisi değildir.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
            SwitchRow(
                label = "Önizleme Modunu Aç",
                checked = cfg.previewSpeedMode,
                onCheckedChange = { on -> onMutate { it.copy(previewSpeedMode = on) } }
            )
            if (cfg.previewSpeedMode) {
                LabeledSlider(
                    label = "Test Hızı",
                    valueText = "${cfg.previewSpeedKmh} km/s",
                    value = cfg.previewSpeedKmh.toFloat(),
                    range = 0f..220f
                ) { v -> onMutate { it.copy(previewSpeedKmh = v.roundToInt()) } }
            }
    }
}

@Composable
fun SystemAndSensorsTab(
    uiState: CockpitUiState,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onCheckUpdates: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onResetAll: () -> Unit,
    onOpenGuide: () -> Unit = {}
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current
    var showResetConfirm by remember { mutableStateOf(false) }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Kullanım Rehberi & Yenilikler", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                Text(
                    text = "Özelliklerin nerede olduğunu ve nasıl kullanıldığını adım adım görün",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
            OutlinedButton(
                onClick = onOpenGuide,
                modifier = Modifier.testTag("open_app_guide_button")
            ) {
                Text("Rehberi Aç")
            }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text("Varsayılan Ana Ekran", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                Text(
                    text = if (uiState.isDefaultLauncher) "AKCA CAR şu an varsayılan başlatıcı" else "Ana Ekran tuşunda otomatik açılması için seçin",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.isDefaultLauncher) StatusGreen else tokens.muted
                )
            }
            if (!uiState.isDefaultLauncher) {
                Button(
                    onClick = onRequestDefaultLauncher,
                    modifier = Modifier.testTag("set_default_launcher_button")
                ) {
                    Text("Varsayılan Yap")
                }
            } else {
                OutlinedButton(
                    onClick = onRequestDefaultLauncher,
                    modifier = Modifier.testTag("change_default_launcher_button")
                ) {
                    Text("Değiştir")
                }
            }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader("Gece Ekran Karartıcı")
            LabeledSlider(
                label = "Uygulama İçi Karartma",
                valueText = "${(cfg.nightDimmer * 100).roundToInt()}%",
                value = cfg.nightDimmer,
                range = 0f..0.7f
            ) { v -> onMutate { it.copy(nightDimmer = v) } }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Güncellemeler")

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
                    if (uiState.isCheckingAppUpdate || uiState.isDownloadingAppUpdate || uiState.isInstallingAppUpdate) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = tokens.primary)
                    } else {
                        Icon(Icons.Filled.CloudSync, null, tint = tokens.primary)
                    }
                    Column {
                        Text("Uygulama Güncellemesi", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        Text(uiState.appUpdateStatusText, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                    }
                }
                val pending = uiState.availableAppUpdate
                val busy = uiState.isCheckingAppUpdate || uiState.isDownloadingAppUpdate || uiState.isInstallingAppUpdate
                if (pending != null && !busy) {
                    Button(
                        onClick = onInstallAppUpdate,
                        modifier = Modifier.testTag("install_app_update_button")
                    ) {
                        Text("Güncelle")
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheckAppUpdate,
                        enabled = !busy,
                        modifier = Modifier.testTag("check_app_update_button")
                    ) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kontrol Et")
                    }
                }
            }

            if (uiState.isDownloadingAppUpdate) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (uiState.appUpdateProgress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.primary
                )
            } else if (uiState.isInstallingAppUpdate) {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.primary
                )
            }

            androidx.compose.material3.HorizontalDivider(color = tokens.muted.copy(alpha = 0.2f))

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
                    if (uiState.isCheckingUpdates) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = tokens.primary)
                    } else {
                        Icon(Icons.Filled.CloudSync, null, tint = tokens.muted)
                    }
                    Column {
                        Text("Tema Kataloğu Sürümü", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        Text(uiState.updateStatusMessage, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                    }
                }
                OutlinedButton(onClick = onCheckUpdates, enabled = !uiState.isCheckingUpdates) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Yenile")
                }
            }
        }
    }

    OutlinedButton(
        onClick = { showResetConfirm = true },
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("reset_all_config_button")
    ) {
        Text("Tüm Ayarları Varsayılana Sıfırla", color = Color(0xFFEF4444))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Ayarları Sıfırla") },
            text = { Text("Tüm tema, renk, kısayol ve dock düzenlemeleriniz varsayılana dönecek. Emin misiniz?") },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("İptal") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    }
                ) {
                    Text("Evet, Sıfırla")
                }
            }
        )
    }
}
