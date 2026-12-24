package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.CockpitConfig
import com.example.model.CockpitFont
import com.example.model.DockAppId
import com.example.model.GaugeStyle
import com.example.model.LayoutMode
import com.example.model.SpeedUnit
import com.example.model.WidgetId
import com.example.ui.components.DockSlotIconVisual
import com.example.ui.components.shapeForIconStyle
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import java.util.Locale
import kotlin.math.roundToInt

enum class InlineEditTarget {
    GREETING,
    CLOCK,
    SPEED,
    CLIMATE,
    MEDIA,
    SHORTCUTS,
    COMPASS,
    NOTES,
    VEHICLE
}

private val trEditLocale: Locale = Locale.forLanguageTag("tr-TR")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineEditDialogHost(
    target: InlineEditTarget,
    uiState: CockpitUiState,
    onDismiss: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onRequestGps: () -> Unit,
    onDisableGps: () -> Unit,
    onVolumeSlider: (Float) -> Unit,
    onOpenMedia: () -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onToggleShortcutApp: (DockAppId) -> Unit,
    onMoveShortcutApp: (DockAppId, Int) -> Unit,
    onAddExternalShortcut: (packageName: String, label: String) -> Unit = { _, _ -> },
    onRemoveShortcutSlot: (String) -> Unit = {},
    onMoveShortcutSlot: (String, Int) -> Unit = { _, _ -> },
    onSwapWidget: (WidgetId) -> Unit,
    onRemoveWidget: (WidgetId) -> Unit
) {
    val cfg = uiState.config
    val tokens = LocalCockpitTokens.current

    val linkedWidget: WidgetId? = when (target) {
        InlineEditTarget.GREETING -> null
        InlineEditTarget.CLOCK -> WidgetId.CLOCK
        InlineEditTarget.SPEED -> WidgetId.SPEED
        InlineEditTarget.CLIMATE -> WidgetId.CLIMATE
        InlineEditTarget.MEDIA -> WidgetId.MEDIA
        InlineEditTarget.SHORTCUTS -> WidgetId.SHORTCUTS
        InlineEditTarget.COMPASS -> WidgetId.COMPASS
        InlineEditTarget.NOTES -> WidgetId.NOTES
        InlineEditTarget.VEHICLE -> WidgetId.VEHICLE_INFO
    }

    val widgetActionBar: @Composable () -> Unit = {
        if (linkedWidget != null && linkedWidget in cfg.enabledWidgets) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        onDismiss()
                        onSwapWidget(linkedWidget)
                    },
                    shape = RoundedCornerShape(50),
                    color = tokens.primary.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.SwapHoriz, null, tint = tokens.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Değiştir", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                    }
                }
                Surface(
                    onClick = {
                        onRemoveWidget(linkedWidget)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFEF4444).copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Delete, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Kaldır", style = MaterialTheme.typography.labelLarge, color = Color(0xFFEF4444))
                    }
                }
            }
        }
    }

    when (target) {
        InlineEditTarget.GREETING, InlineEditTarget.VEHICLE -> {
            var carDraft by remember(cfg.carModel) { mutableStateOf(cfg.carModel) }
            var driverDraft by remember(cfg.driverName) { mutableStateOf(cfg.driverName) }

            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(if (target == InlineEditTarget.VEHICLE) "Araç Özeti Düzenle" else "Araç & Sürücü Bilgisi") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = carDraft,
                            onValueChange = { carDraft = it.take(32) },
                            label = { Text("Araç Adı / Modeli") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = driverDraft,
                            onValueChange = { driverDraft = it.take(24) },
                            label = { Text("Sürücü Adı") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (target == InlineEditTarget.VEHICLE) {
                            Text("Yerleşim Modu", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LayoutMode.entries.forEach { mode ->
                                    QuickChoiceChip(
                                        label = mode.label,
                                        selected = cfg.layoutMode == mode,
                                        onClick = { onMutate { it.copy(layoutMode = mode) } }
                                    )
                                }
                            }
                        } else {
                            QuickSwitchRow(
                                label = "Ana panelde göster",
                                checked = cfg.showGreeting,
                                onCheckedChange = { c -> onMutate { it.copy(showGreeting = c) } }
                            )
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onMutate {
                            it.copy(
                                carModel = carDraft.trim().ifEmpty { "AKCA CAR Kokpit" },
                                driverName = driverDraft.trim().ifEmpty { "Sürücü" }
                            )
                        }
                        onDismiss()
                    }) { Text("Kaydet") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
            )
        }

        InlineEditTarget.CLOCK -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Saat & Tarih Ayarı") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickSwitchRow("24 Saat Formatı", cfg.clock24h) { c -> onMutate { it.copy(clock24h = c) } }
                        QuickSwitchRow("Saniyeyi Göster", cfg.showSeconds) { c -> onMutate { it.copy(showSeconds = c) } }
                        QuickSwitchRow("Tarih Satırını Göster", cfg.heroShowDate) { c -> onMutate { it.copy(heroShowDate = c) } }
                        Text("Yazı Tipi", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CockpitFont.entries.forEach { font ->
                                QuickChoiceChip(
                                    label = font.label.substringBefore(" "),
                                    selected = cfg.fontFamily == font,
                                    onClick = { onMutate { it.copy(fontFamily = font) } }
                                )
                            }
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )
        }

        InlineEditTarget.SPEED -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Hız Göstergesi Düzenle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeedUnit.entries.forEach { unit ->
                                QuickChoiceChip(
                                    label = unit.label.uppercase(),
                                    selected = cfg.speedUnit == unit,
                                    onClick = { onMutate { it.copy(speedUnit = unit) } }
                                )
                            }
                        }
                        Text("Gösterge Stili", style = MaterialTheme.typography.labelLarge, color = tokens.muted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GaugeStyle.entries.forEach { style ->
                                QuickChoiceChip(
                                    label = style.label,
                                    selected = cfg.gaugeStyle == style,
                                    onClick = { onMutate { it.copy(gaugeStyle = style) } }
                                )
                            }
                        }
                        QuickSwitchRow("Canlı GPS Hızı", cfg.gpsSpeedEnabled) { enabled ->
                            if (enabled) onRequestGps() else onDisableGps()
                        }
                        val sign = if (cfg.speedOffsetPercent > 0f) "+" else ""
                        Text(
                            text = "Hız Sapma Kalibrasyonu: $sign${cfg.speedOffsetPercent.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primary
                        )
                        Slider(
                            value = cfg.speedOffsetPercent,
                            valueRange = -15f..15f,
                            onValueChange = { v -> onMutate { it.copy(speedOffsetPercent = v.roundToInt().toFloat()) } }
                        )
                        QuickSwitchRow("Hız Tabelası & Uyarı", cfg.speedLimitEnabled) { enabled ->
                            onMutate { it.copy(speedLimitEnabled = enabled) }
                        }
                        QuickSwitchRow("Önizleme Test Hızı", cfg.previewSpeedMode) { enabled ->
                            onMutate { it.copy(previewSpeedMode = enabled) }
                        }
                        if (cfg.previewSpeedMode) {
                            Text("Test Hızı: ${cfg.previewSpeedKmh} km/s", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                            Slider(
                                value = cfg.previewSpeedKmh.toFloat(),
                                valueRange = 0f..220f,
                                onValueChange = { v -> onMutate { it.copy(previewSpeedKmh = v.roundToInt()) } }
                            )
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )
        }

        InlineEditTarget.CLIMATE -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Klima Hızlı Düzenleme") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Sol Sıcaklık: ${String.format(trEditLocale, "%.1f°C", cfg.climateTempLeft)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onSurface
                        )
                        Slider(
                            value = cfg.climateTempLeft,
                            valueRange = 16f..30f,
                            steps = 27,
                            onValueChange = { v -> onMutate { it.copy(climateTempLeft = (v * 2f).roundToInt() / 2f) } }
                        )
                        Text(
                            text = "Sağ Sıcaklık: ${String.format(trEditLocale, "%.1f°C", cfg.climateTempRight)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.onSurface
                        )
                        Slider(
                            value = cfg.climateTempRight,
                            valueRange = 16f..30f,
                            steps = 27,
                            onValueChange = { v -> onMutate { it.copy(climateTempRight = (v * 2f).roundToInt() / 2f) } }
                        )
                        Text("Fan Seviyesi: F${cfg.climateFanLevel}", style = MaterialTheme.typography.labelLarge, color = tokens.onSurface)
                        Slider(
                            value = cfg.climateFanLevel.toFloat(),
                            valueRange = 0f..5f,
                            steps = 4,
                            onValueChange = { v -> onMutate { it.copy(climateFanLevel = v.roundToInt()) } }
                        )
                        QuickSwitchRow("A/C Açık", cfg.climateAcOn) { on -> onMutate { it.copy(climateAcOn = on) } }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )
        }

        InlineEditTarget.MEDIA -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Medya & Ses Ayarı") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Sistem Sesi: ${(uiState.volumeFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = tokens.onSurface)
                        Slider(
                            value = uiState.volumeFraction,
                            valueRange = 0f..1f,
                            onValueChange = onVolumeSlider
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenMedia()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tam Medya Oynatıcıyı Aç")
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
            )
        }

        InlineEditTarget.SHORTCUTS -> {
            var showShortcutAppPicker by remember { mutableStateOf(false) }
            val activeShortcuts = cfg.effectiveShortcutItems
            val addedExternalPackages = remember(activeShortcuts) {
                activeShortcuts.mapNotNull { it.appPackageName.takeIf(String::isNotBlank) }.toSet()
            }
            val activeBuiltIns = remember(activeShortcuts) {
                activeShortcuts.mapNotNull { it.builtInApp }.toSet()
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Hızlı Kısayolları Düzenle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Kartta görünecek 1–4 kısayolu seçin. Cihazdaki herhangi bir uygulamayı ekleyebilirsiniz.",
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
                                if (activeShortcuts.size < 4) "Yüklü Uygulama Ekle (${activeShortcuts.size}/4)"
                                else "Dolu (4/4) — Önce birini kaldırın"
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(activeShortcuts.size, key = { activeShortcuts[it].id }) { idx ->
                                val slot = activeShortcuts[idx]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.surface.copy(alpha = 0.72f),
                                    border = BorderStroke(0.75.dp, tokens.muted.copy(alpha = 0.2f)),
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
                                            sizeDp = 30.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = slot.effectiveLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onMoveShortcutSlot(slot.id, -1) },
                                            enabled = idx > 0
                                        ) {
                                            Icon(Icons.Filled.ArrowUpward, "Yukarı", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveShortcutSlot(slot.id, 1) },
                                            enabled = idx < activeShortcuts.lastIndex
                                        ) {
                                            Icon(Icons.Filled.ArrowDownward, "Aşağı", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onRemoveShortcutSlot(slot.id) },
                                            enabled = activeShortcuts.size > 1
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                "Kaldır",
                                                tint = if (activeShortcuts.size > 1) Color(0xFFEF4444) else tokens.muted.copy(alpha = 0.3f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (activeShortcuts.size < 4) {
                            Text("Hazır AKCA Araçları", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DockAppId.entries.filter { it != DockAppId.HOME && it !in activeBuiltIns }.forEach { app ->
                                    Surface(
                                        onClick = { onToggleShortcutApp(app) },
                                        shape = RoundedCornerShape(50),
                                        color = tokens.primary.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "+ ${app.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )

            if (showShortcutAppPicker) {
                InstalledAppPickerDialog(
                    title = "Hızlı Kısayol Uygulaması Seç",
                    alreadyAddedPackages = addedExternalPackages,
                    onDismiss = { showShortcutAppPicker = false },
                    onSelect = { app ->
                        onAddExternalShortcut(app.packageName, app.label)
                        showShortcutAppPicker = false
                    }
                )
            }
        }

        InlineEditTarget.COMPASS -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Pusula & Rakım Ayarı") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Durum: ${uiState.gpsTelemetry.statusText}", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        QuickSwitchRow("Canlı GPS Takibi", cfg.gpsSpeedEnabled) { enabled ->
                            if (enabled) onRequestGps() else onDisableGps()
                        }
                        Text(
                            text = "Yazılımsal Sapma: ${cfg.compassOffsetDeg.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-15, -1, 1, 15).forEach { delta ->
                                QuickChoiceChip(
                                    label = if (delta > 0) "+${delta}°" else "${delta}°",
                                    selected = false,
                                    onClick = {
                                        onMutate { c ->
                                            c.copy(compassOffsetDeg = (c.compassOffsetDeg + delta).coerceIn(-180f, 180f))
                                        }
                                    }
                                )
                            }
                        }
                        QuickSwitchRow("Sürüşte GPS ile Hizala", cfg.compassAutoGpsAlign) { enabled ->
                            onMutate { it.copy(compassAutoGpsAlign = enabled) }
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )
        }

        InlineEditTarget.NOTES -> {
            var draft by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Hızlı Notları Düzenle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it.take(120) },
                                placeholder = { Text("Yeni not yaz...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (draft.isNotBlank()) {
                                        onAddNote(draft.trim())
                                        draft = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Add, "Not Ekle", tint = tokens.primary)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(uiState.quickNotes) { note ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteNote(note) }) {
                                        Icon(Icons.Filled.Delete, "Sil", tint = tokens.muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        widgetActionBar()
                    }
                },
                confirmButton = { Button(onClick = onDismiss) { Text("Tamam") } }
            )
        }
    }
}

@Composable
private fun QuickSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun QuickChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (selected) tokens.primary else tokens.muted.copy(alpha = 0.22f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}
