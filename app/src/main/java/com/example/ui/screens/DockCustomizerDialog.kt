package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppScreen
import com.example.model.CockpitConfig
import com.example.model.DockAppId
import com.example.model.DockPosition
import com.example.model.DockSlotConfig
import com.example.model.IconShapeStyle
import com.example.ui.components.DockIconCatalog
import com.example.ui.components.DockSlotIconVisual
import com.example.ui.components.shapeForIconStyle
import com.example.ui.theme.LocalCockpitTokens
import java.io.File
import java.io.FileOutputStream

private fun persistPickedIconToAppStorage(context: Context, uri: Uri, slotId: String): String? = runCatching {
    val dir = File(context.filesDir, "dock_icons").apply { mkdirs() }
    val safeName = slotId.replace(Regex("[^a-zA-Z0-9_-]"), "_") + "_" + System.currentTimeMillis() + ".png"
    val dest = File(dir, safeName)
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output ->
            input.copyTo(output)
        }
    } ?: return null
    Uri.fromFile(dest).toString()
}.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockCustomizerDialog(
    config: CockpitConfig,
    initialEditSlot: DockSlotConfig? = null,
    onDismiss: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAddBuiltIn: (DockAppId) -> Unit,
    onSaveSlot: (DockSlotConfig) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onMoveSlot: (String, Int) -> Unit,
    onResetDock: () -> Unit,
    onAddExternalApp: (packageName: String, label: String) -> Unit = { pkg, label ->
        onSaveSlot(DockSlotConfig.forExternalApp(pkg, label))
    }
) {
    val tokens = LocalCockpitTokens.current
    var editingSlot by remember(initialEditSlot) { mutableStateOf(initialEditSlot) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }

    val activeBuiltIns = remember(config.dockItems) {
        config.dockItems.mapNotNull { it.builtInApp }.toSet()
    }
    val addedExternalPackages = remember(config.dockItems) {
        config.dockItems.mapNotNull { it.appPackageName.takeIf(String::isNotBlank) }.toSet()
    }
    val availableBuiltIns = DockAppId.entries.filter { it !in activeBuiltIns }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Alt Çubuk (Dock) Düzenle", fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = onResetDock,
                    modifier = Modifier.testTag("dock_reset_default_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sıfırla")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live mini preview strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface.copy(alpha = 0.85f),
                    border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        config.dockItems.forEachIndexed { idx, slot ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        isCreatingNew = false
                                        editingSlot = slot
                                    }
                                    .padding(4.dp)
                            ) {
                                DockSlotIconVisual(
                                    slot = slot,
                                    isSelected = idx == 0,
                                    shape = shapeForIconStyle(config.iconShape),
                                    sizeDp = 38.dp
                                )
                                if (config.showDockLabels) {
                                    Text(
                                        text = slot.effectiveLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Add installed app / custom shortcut buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showAppPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dock_add_installed_app_btn")
                    ) {
                        Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Yüklü Uygulama Ekle")
                    }
                    OutlinedButton(
                        onClick = {
                            isCreatingNew = true
                            editingSlot = DockSlotConfig(
                                id = "custom:${System.currentTimeMillis()}",
                                builtInApp = null,
                                targetScreen = AppScreen.BROWSER,
                                customLabel = "",
                                iconKey = "star",
                                webUrl = "https://"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dock_add_custom_shortcut_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Özel Simge / Web Bağlantısı")
                    }
                }

                HorizontalDivider(color = tokens.muted.copy(alpha = 0.2f))

                // Active dock items list
                Text(
                    text = "Aktif Öğeler (${config.dockItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    config.dockItems.forEachIndexed { idx, slot ->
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
                                    shape = shapeForIconStyle(config.iconShape),
                                    sizeDp = 34.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slot.effectiveLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            slot.isExternalApp -> "Cihaz uygulaması"
                                            slot.webUrl.isNotBlank() -> slot.webUrl.removePrefix("https://").removePrefix("http://")
                                            else -> DockSlotConfig.targetLabel(slot.effectiveTargetScreen)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (slot.isExternalApp) tokens.primary else tokens.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveSlot(slot.id, -1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowUpward,
                                        contentDescription = "Önceye Taşı",
                                        tint = if (idx > 0) tokens.primary else tokens.muted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveSlot(slot.id, 1) },
                                    enabled = idx < config.dockItems.lastIndex
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowDownward,
                                        contentDescription = "Sonraya Taşı",
                                        tint = if (idx < config.dockItems.lastIndex) tokens.primary else tokens.muted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isCreatingNew = false
                                        editingSlot = slot
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Simge ve Adı Düzenle",
                                        tint = tokens.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveSlot(slot.id) },
                                    enabled = config.dockItems.size > 1
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Kaldır",
                                        tint = if (config.dockItems.size > 1) Color(0xFFEF4444) else tokens.muted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Built-in apps not yet in the dock
                if (availableBuiltIns.isNotEmpty()) {
                    HorizontalDivider(color = tokens.muted.copy(alpha = 0.2f))
                    Text(
                        text = "Hazır Tema İçi Öğe Ekle",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableBuiltIns.forEach { app ->
                            Surface(
                                onClick = { onAddBuiltIn(app) },
                                shape = RoundedCornerShape(50),
                                color = tokens.primary.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = DockIconCatalog.resolveIcon("", app),
                                        contentDescription = null,
                                        tint = tokens.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.onSurface
                                    )
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                // Dock appearance controls
                HorizontalDivider(color = tokens.muted.copy(alpha = 0.2f))
                Text(
                    text = "Çubuk Görünümü",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.primary
                )

                Text("Konum", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DockPosition.entries.forEach { pos ->
                        val active = config.dockPosition == pos
                        Surface(
                            onClick = { onMutate { it.copy(dockPosition = pos) } },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.primary else tokens.surface
                        ) {
                            Text(
                                text = pos.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Text("Simge Şekli", style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconShapeStyle.entries.forEach { shape ->
                        val active = config.iconShape == shape
                        Surface(
                            onClick = { onMutate { it.copy(iconShape = shape) } },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.primary else tokens.surface
                        ) {
                            Text(
                                text = shape.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Simge Etiketlerini Göster", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                    Switch(
                        checked = config.showDockLabels,
                        onCheckedChange = { checked -> onMutate { it.copy(showDockLabels = checked) } }
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Simge Boyutu", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        Text("${config.dockIconSizeDp} dp", style = MaterialTheme.typography.labelMedium, color = tokens.primary)
                    }
                    Slider(
                        value = config.dockIconSizeDp.toFloat().coerceIn(36f, 72f),
                        onValueChange = { v -> onMutate { it.copy(dockIconSizeDp = v.toInt()) } },
                        valueRange = 36f..72f
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Alt Çubuk Dikey Dolgu", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        Text("${config.dockVerticalPaddingDp} dp", style = MaterialTheme.typography.labelMedium, color = tokens.primary)
                    }
                    Slider(
                        value = config.dockVerticalPaddingDp.toFloat().coerceIn(2f, 16f),
                        onValueChange = { v -> onMutate { it.copy(dockVerticalPaddingDp = v.toInt()) } },
                        valueRange = 2f..16f
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Simge Aralığı", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        Text("${config.dockItemSpacingDp} dp", style = MaterialTheme.typography.labelMedium, color = tokens.primary)
                    }
                    Slider(
                        value = config.dockItemSpacingDp.toFloat().coerceIn(0f, 20f),
                        onValueChange = { v -> onMutate { it.copy(dockItemSpacingDp = v.toInt()) } },
                        valueRange = 0f..20f
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tamam") }
        }
    )

    editingSlot?.let { slot ->
        DockSlotEditorDialog(
            initial = slot,
            isNew = isCreatingNew,
            shapeStyle = config.iconShape,
            canDelete = !isCreatingNew && config.dockItems.size > 1,
            onDismiss = {
                editingSlot = null
                isCreatingNew = false
            },
            onSave = { updated ->
                onSaveSlot(updated)
                editingSlot = null
                isCreatingNew = false
            },
            onDelete = {
                onRemoveSlot(slot.id)
                editingSlot = null
                isCreatingNew = false
            }
        )
    }

    if (showAppPicker) {
        InstalledAppPickerDialog(
            title = "Alt Çubuğa Uygulama Ekle",
            alreadyAddedPackages = addedExternalPackages,
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                onAddExternalApp(app.packageName, app.label)
                showAppPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockSlotEditorDialog(
    initial: DockSlotConfig,
    isNew: Boolean,
    shapeStyle: IconShapeStyle,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (DockSlotConfig) -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current

    var label by remember(initial.id) { mutableStateOf(initial.customLabel.ifBlank { if (isNew) "" else initial.effectiveLabel }) }
    var iconKey by remember(initial.id) { mutableStateOf(initial.iconKey.ifBlank { initial.builtInApp?.let(DockIconCatalog::defaultKeyFor) ?: "star" }) }
    var customIconUri by remember(initial.id) { mutableStateOf(initial.customIconUri) }
    var targetScreen by remember(initial.id) { mutableStateOf(initial.effectiveTargetScreen) }
    var webUrl by remember(initial.id) { mutableStateOf(initial.webUrl) }
    var appPackageName by remember(initial.id) { mutableStateOf(initial.appPackageName) }
    var showBindAppPicker by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = persistPickedIconToAppStorage(context, uri, initial.id)
            if (savedPath != null) {
                customIconUri = savedPath
            }
        }
    }

    val previewSlot = initial.copy(
        customLabel = label,
        iconKey = iconKey,
        customIconUri = customIconUri,
        targetScreen = targetScreen,
        webUrl = webUrl,
        appPackageName = appPackageName
    )

    val selectableScreens = listOf(
        AppScreen.DASHBOARD to "Ana",
        AppScreen.NAV to "Navigasyon",
        AppScreen.MEDIA to "Müzik",
        AppScreen.PHONE to "Telefon",
        AppScreen.MESSAGES to "Notlar",
        AppScreen.BROWSER to "Web",
        AppScreen.THEMES to "Temalar",
        AppScreen.CUSTOMIZE to "Ayarlar",
        AppScreen.APPS to "Tümü"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNew) "Özel Simge Ekle" else "${initial.effectiveLabel} Düzenle",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live icon preview + gallery picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DockSlotIconVisual(
                        slot = previewSlot,
                        isSelected = customIconUri == null && !DockIconCatalog.isBrandLogo(iconKey, initial.builtInApp),
                        shape = shapeForIconStyle(shapeStyle),
                        sizeDp = 60.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dock_pick_gallery_icon_btn")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galeriden Simge Seç", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!customIconUri.isNullOrBlank()) {
                            TextButton(
                                onClick = { customIconUri = null }
                            ) {
                                Text("Özel Görseli Kaldır", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444))
                            }
                        }
                    }
                }

                // Name input
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 20) label = it },
                    label = { Text("Simge Adı") },
                    placeholder = { Text("Örn: Radyo, YouTube, Kamera") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dock_slot_label_input")
                )

                // Target app or section selector (for custom items)
                if (initial.builtInApp == null) {
                    Text("Cihazdaki Uygulama", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                    OutlinedButton(
                        onClick = { showBindAppPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dock_slot_bind_app_btn")
                    ) {
                        Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (appPackageName.isNotBlank()) "Uygulamayı Değiştir" else "Cihazdaki Uygulamayı Seç",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (appPackageName.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = appPackageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { appPackageName = "" }) {
                                Text("Kaldır", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEF4444))
                            }
                        }
                    } else {
                        Text("Dokununca Açılacak Bölüm", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectableScreens.forEach { (screen, title) ->
                                val active = targetScreen == screen
                                Surface(
                                    onClick = { targetScreen = screen },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) tokens.primary else tokens.surface
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        if (targetScreen == AppScreen.BROWSER) {
                            OutlinedTextField(
                                value = webUrl,
                                onValueChange = { if (it.length <= 240) webUrl = it },
                                label = { Text("Tema İçi Web Adresi (İsteğe bağlı)") },
                                placeholder = { Text("https://www.google.com") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 34-symbol icon picker grid
                Text("Hazır Simgeler", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DockIconCatalog.options.forEach { option ->
                        val active = customIconUri == null && iconKey == option.key
                        Surface(
                            onClick = {
                                customIconUri = null
                                iconKey = option.key
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) tokens.primary else tokens.surface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 0.75.dp,
                                color = if (active) tokens.primary else tokens.muted.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (option.isBrandLogo) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_akca_icon),
                                        contentDescription = option.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else if (option.icon != null) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (canDelete) {
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alt Çubuktan Kaldır", color = Color(0xFFEF4444))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = if (appPackageName.isBlank() && targetScreen == AppScreen.BROWSER) {
                        val trimmed = webUrl.trim()
                        if (trimmed == "https://" || trimmed == "http://") "" else trimmed
                    } else ""
                    val finalLabel = label.trim().ifBlank {
                        initial.builtInApp?.label ?: DockSlotConfig.targetLabel(targetScreen)
                    }
                    onSave(
                        initial.copy(
                            customLabel = finalLabel,
                            iconKey = iconKey,
                            customIconUri = customIconUri,
                            targetScreen = if (initial.builtInApp == null) targetScreen else initial.effectiveTargetScreen,
                            webUrl = cleanUrl,
                            appPackageName = if (initial.builtInApp == null) appPackageName else ""
                        )
                    )
                },
                modifier = Modifier.testTag("dock_slot_save_btn")
            ) {
                Text(if (isNew) "Ekle" else "Kaydet")
            }
        }
    )

    if (showBindAppPicker) {
        InstalledAppPickerDialog(
            title = "Uygulama Seç",
            onDismiss = { showBindAppPicker = false },
            onSelect = { app ->
                appPackageName = app.packageName
                label = app.label.take(20)
                customIconUri = null
                showBindAppPicker = false
            }
        )
    }
}
