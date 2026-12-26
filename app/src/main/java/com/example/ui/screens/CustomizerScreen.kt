package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.CustomizeTab
import com.example.model.DockAppId
import com.example.model.DockSlotConfig
import com.example.model.ThemePreset
import com.example.model.WidgetId
import com.example.system.ObdDeviceOption
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState

private fun iconForCustomizeTab(tab: CustomizeTab): ImageVector = when (tab) {
    CustomizeTab.TEMALAR -> Icons.Filled.Palette
    CustomizeTab.APPEARANCE -> Icons.Filled.ColorLens
    CustomizeTab.LAYOUT -> Icons.Filled.Dashboard
    CustomizeTab.GAUGES -> Icons.Filled.Speed
    CustomizeTab.SPEED_SAFETY -> Icons.Filled.GpsFixed
    CustomizeTab.VEHICLE_OBD -> Icons.Filled.DirectionsCar
    CustomizeTab.MEDIA_NAV -> Icons.Filled.MusicNote
    CustomizeTab.WIDGETS -> Icons.Filled.Widgets
    CustomizeTab.SCREENS -> Icons.Filled.Bedtime
    CustomizeTab.SYSTEM -> Icons.Filled.Settings
}

private val SETTINGS_GROUPS: List<Pair<String, List<CustomizeTab>>> = listOf(
    "TASARIM & GÖRÜNÜM" to listOf(
        CustomizeTab.TEMALAR,
        CustomizeTab.APPEARANCE,
        CustomizeTab.LAYOUT,
        CustomizeTab.GAUGES
    ),
    "SÜRÜŞ & GÜVENLİK" to listOf(
        CustomizeTab.SPEED_SAFETY,
        CustomizeTab.VEHICLE_OBD
    ),
    "MEDYA & KISAYOLLAR" to listOf(
        CustomizeTab.MEDIA_NAV,
        CustomizeTab.WIDGETS
    ),
    "SİSTEM" to listOf(
        CustomizeTab.SCREENS,
        CustomizeTab.SYSTEM
    )
)

private fun shortGroupLabel(groupTitle: String): String = when (groupTitle) {
    "TASARIM & GÖRÜNÜM" -> "Tasarım"
    "SÜRÜŞ & GÜVENLİK" -> "Sürüş"
    "MEDYA & KISAYOLLAR" -> "Medya"
    else -> "Sistem"
}

@Composable
fun CustomizerScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onSelectTab: (CustomizeTab) -> Unit,
    onSelectPreset: (ThemePreset) -> Unit,
    onOpenFullThemes: () -> Unit,
    onExportCode: () -> String,
    onImportCode: (String) -> Boolean,
    onNotify: (String) -> Unit,
    onAccent: (Long) -> Unit,
    onCustomColors: (primary: Long?, secondary: Long?, bg: Long?, surface: Long?, isLight: Boolean?) -> Unit,
    onSelectWallpaper: (String) -> Unit,
    onCustomWallpaperUri: (String) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onToggleWidget: (WidgetId) -> Unit,
    onMoveWidget: (WidgetId, Int) -> Unit,
    onToggleShortcutApp: (DockAppId) -> Unit,
    onMoveShortcutApp: (DockAppId, Int) -> Unit,
    onToggleDockApp: (DockAppId) -> Unit,
    onMoveDockApp: (DockAppId, Int) -> Unit,
    onAddBuiltInDockSlot: (DockAppId) -> Unit,
    onSaveDockSlot: (DockSlotConfig) -> Unit,
    onRemoveDockSlot: (String) -> Unit,
    onMoveDockSlot: (String, Int) -> Unit,
    onResetDock: () -> Unit,
    onAddExternalDockApp: (packageName: String, label: String) -> Unit = { _, _ -> },
    onAddExternalShortcut: (packageName: String, label: String) -> Unit = { _, _ -> },
    onRemoveShortcutSlot: (String) -> Unit = {},
    onMoveShortcutSlot: (String, Int) -> Unit = { _, _ -> },
    onRequestGps: () -> Unit,
    onDisableGps: () -> Unit,
    onVolumeSlider: (Float) -> Unit,
    onCheckUpdates: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    onInstallAppUpdate: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onPreviewBootSplash: () -> Unit,
    onPreviewScreensaver: () -> Unit,
    onResetAll: () -> Unit,
    onSetFixedShortcut: (index: Int, packageName: String, label: String) -> Unit = { _, _, _ -> },
    onClearFixedShortcut: (index: Int) -> Unit = {},
    onConnectObd: (address: String, name: String) -> Unit = { _, _ -> },
    onDisconnectObd: () -> Unit = {},
    onListPairedObd: () -> List<ObdDeviceOption> = { emptyList() },
    onOpenGuide: () -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    var showDockCustomizer by remember { mutableStateOf(false) }
    val activePresetName = uiState.allPresets.firstOrNull { it.id == uiState.config.activePresetId }?.name
        ?: "Özel Tema"
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onCustomWallpaperUri(uri.toString())
        }
    }

    val renderActiveTabContent: @Composable () -> Unit = {
        when (uiState.customizeTab) {
            CustomizeTab.TEMALAR -> ThemesQuickTab(
                uiState = uiState,
                onSelectPreset = onSelectPreset,
                onOpenFullThemes = onOpenFullThemes,
                onExportCode = onExportCode,
                onImportCode = onImportCode,
                onNotify = onNotify
            )

            CustomizeTab.APPEARANCE -> AppearanceTab(
                uiState = uiState,
                onAccent = onAccent,
                onCustomColors = onCustomColors,
                onSelectWallpaper = onSelectWallpaper,
                onPickPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onMutate = onMutate
            )

            CustomizeTab.LAYOUT -> LayoutTab(
                uiState = uiState,
                onMutate = onMutate
            )

            CustomizeTab.GAUGES -> GaugesAndFontTab(
                uiState = uiState,
                onMutate = onMutate
            )

            CustomizeTab.WIDGETS -> WidgetsAndDockTab(
                uiState = uiState,
                onToggleWidget = onToggleWidget,
                onMoveWidget = onMoveWidget,
                onToggleShortcutApp = onToggleShortcutApp,
                onMoveShortcutApp = onMoveShortcutApp,
                onToggleDockApp = onToggleDockApp,
                onMoveDockApp = onMoveDockApp,
                onOpenDockCustomizer = { showDockCustomizer = true },
                onMutate = onMutate,
                onAddExternalShortcut = onAddExternalShortcut,
                onRemoveShortcutSlot = onRemoveShortcutSlot,
                onMoveShortcutSlot = onMoveShortcutSlot,
                onSetFixedShortcut = onSetFixedShortcut,
                onClearFixedShortcut = onClearFixedShortcut
            )

            CustomizeTab.SCREENS -> ScreensTab(
                uiState = uiState,
                onMutate = onMutate,
                onPreviewBootSplash = onPreviewBootSplash,
                onPreviewScreensaver = onPreviewScreensaver
            )

            CustomizeTab.SPEED_SAFETY -> SpeedAndSafetyTab(
                uiState = uiState,
                onRequestGps = onRequestGps,
                onDisableGps = onDisableGps,
                onMutate = onMutate,
                onNotify = onNotify
            )

            CustomizeTab.VEHICLE_OBD -> VehicleObdTab(
                uiState = uiState,
                onMutate = onMutate,
                onConnectObd = onConnectObd,
                onDisconnectObd = onDisconnectObd,
                onListPairedObd = onListPairedObd
            )

            CustomizeTab.MEDIA_NAV -> MediaOnlyTab(
                uiState = uiState,
                onVolumeSlider = onVolumeSlider,
                onMutate = onMutate,
                onNotify = onNotify
            )

            CustomizeTab.SYSTEM -> SystemAndSensorsTab(
                uiState = uiState,
                onMutate = onMutate,
                onCheckUpdates = onCheckUpdates,
                onCheckAppUpdate = onCheckAppUpdate,
                onInstallAppUpdate = onInstallAppUpdate,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
                onResetAll = onResetAll,
                onOpenGuide = onOpenGuide
            )
        }
    }

    if (showDockCustomizer) {
        DockCustomizerDialog(
            config = uiState.config,
            onDismiss = { showDockCustomizer = false },
            onMutate = onMutate,
            onAddBuiltIn = onAddBuiltInDockSlot,
            onSaveSlot = onSaveDockSlot,
            onRemoveSlot = onRemoveDockSlot,
            onMoveSlot = onMoveDockSlot,
            onResetDock = onResetDock,
            onAddExternalApp = onAddExternalDockApp
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Calm automotive header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("customize_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = tokens.onSurface)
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
                    text = "Tema & Kokpit Ayarları",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${uiState.customizeTab.label} • ${uiState.customizeTab.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onResetAll,
                shape = RoundedCornerShape(50),
                color = tokens.surface.copy(alpha = 0.72f),
                border = BorderStroke(0.75.dp, tokens.muted.copy(alpha = 0.24f)),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("studio_reset_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Sıfırla", tint = tokens.muted, modifier = Modifier.size(16.dp))
                    Text("Sıfırla", style = MaterialTheme.typography.labelSmall, color = tokens.onSurface)
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                // Landscape / Head-Unit 2-Pane Categorized Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiveThemeMiniPreview(
                            config = uiState.config,
                            presetName = activePresetName,
                            onClick = { onSelectTab(CustomizeTab.TEMALAR) }
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        val activeGroupTitle = remember(uiState.customizeTab) {
                            SETTINGS_GROUPS.firstOrNull { uiState.customizeTab in it.second }?.first
                                ?: SETTINGS_GROUPS.first().first
                        }
                        var expandedGroups by remember { mutableStateOf(setOf(activeGroupTitle)) }
                        LaunchedEffect(activeGroupTitle) {
                            if (activeGroupTitle !in expandedGroups) {
                                expandedGroups = expandedGroups + activeGroupTitle
                            }
                        }
                        SETTINGS_GROUPS.forEach { (groupTitle, tabs) ->
                            val isExpanded = groupTitle in expandedGroups
                            val containsActive = uiState.customizeTab in tabs
                            Surface(
                                onClick = {
                                    expandedGroups = if (isExpanded) {
                                        expandedGroups - groupTitle
                                    } else {
                                        expandedGroups + groupTitle
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (containsActive) {
                                    tokens.primary.copy(alpha = 0.12f)
                                } else {
                                    tokens.surface.copy(alpha = 0.62f)
                                },
                                border = BorderStroke(
                                    width = if (containsActive) 1.dp else 0.75.dp,
                                    color = if (containsActive) {
                                        tokens.primary.copy(alpha = 0.42f)
                                    } else {
                                        tokens.muted.copy(alpha = 0.22f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_group_${shortGroupLabel(groupTitle).lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (containsActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.primary)
                                            )
                                        }
                                        Text(
                                            text = groupTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (containsActive) tokens.primary else tokens.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${tabs.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.muted
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                                            tint = if (containsActive) tokens.primary else tokens.muted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                                ) {
                                    tabs.forEach { tab ->
                                        CategorySidebarItem(
                                            tab = tab,
                                            selected = tab == uiState.customizeTab,
                                            onClick = { onSelectTab(tab) }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Right detail pane
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryPaneHeader(
                            tab = uiState.customizeTab,
                            activePresetName = activePresetName
                        )
                        renderActiveTabContent()
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            } else {
                // Portrait / Compact Layout: 4 clean top groups + active group's sub-tabs
                val activeGroup = SETTINGS_GROUPS.firstOrNull { uiState.customizeTab in it.second }
                    ?: SETTINGS_GROUPS.first()
                Column(modifier = Modifier.fillMaxSize()) {
                    // Row 1: 4 main category groups (always fits on screen without scrolling!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SETTINGS_GROUPS.forEach { (groupTitle, tabs) ->
                            val isActiveGroup = groupTitle == activeGroup.first
                            Surface(
                                onClick = {
                                    if (!isActiveGroup) onSelectTab(tabs.first())
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActiveGroup) tokens.primary else tokens.surface.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActiveGroup) tokens.primary else tokens.muted.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = shortGroupLabel(groupTitle),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isActiveGroup) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActiveGroup) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Only the 2-4 sub-categories inside the selected group
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeGroup.second.forEach { tab ->
                            val selected = tab == uiState.customizeTab
                            Surface(
                                onClick = { onSelectTab(tab) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) tokens.primary.copy(alpha = 0.18f) else tokens.surface.copy(alpha = 0.56f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) tokens.primary else tokens.muted.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = iconForCustomizeTab(tab),
                                        contentDescription = null,
                                        tint = if (selected) tokens.primary else tokens.muted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) tokens.primary else tokens.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiveThemeMiniPreview(
                            config = uiState.config,
                            presetName = activePresetName,
                            onClick = { onSelectTab(CustomizeTab.TEMALAR) }
                        )
                        renderActiveTabContent()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySidebarItem(
    tab: CustomizeTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) tokens.primary.copy(alpha = 0.16f) else tokens.surface.copy(alpha = 0.56f),
        border = BorderStroke(
            width = if (selected) 1.25.dp else 0.75.dp,
            color = if (selected) tokens.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = if (tokens.isLight) 0.0f else 0.07f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tab_${tab.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) tokens.primary else tokens.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForCustomizeTab(tab),
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) tokens.primary else tokens.onSurface,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tab.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryPaneHeader(
    tab: CustomizeTab,
    activePresetName: String
) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = iconForCustomizeTab(tab),
                contentDescription = null,
                tint = tokens.primary,
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tab.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.primary.copy(alpha = 0.14f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tokens.primary)
                )
                Text(
                    text = activePresetName,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveThemeMiniPreview(
    config: CockpitConfig,
    presetName: String,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val wpDrawable = BuiltInCatalog.wallpaperDrawable(config.wallpaperId)

    Surface(
        shape = RoundedCornerShape(tokens.cornerRadius.coerceAtMost(20.dp)),
        color = tokens.background,
        border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(tokens.cornerRadius.coerceAtMost(20.dp)))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                config.wallpaperId == BuiltInCatalog.WALLPAPER_CUSTOM && !config.customWallpaperUri.isNullOrBlank() -> {
                    AsyncImage(
                        model = config.customWallpaperUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpDrawable != null -> {
                    Image(
                        painter = painterResource(wpDrawable),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (tokens.isLight) Color.White.copy(alpha = 0.35f)
                        else Color.Black.copy(alpha = 0.42f)
                    )
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape((config.cornerRadiusDp * 0.45f).coerceIn(4f, 14f).dp))
                            .background(tokens.surface.copy(alpha = config.cardOpacity))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "14:25",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(tokens.primary)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.surface.copy(alpha = config.cardOpacity))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = presetName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.surface.copy(alpha = config.cardOpacity))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "${config.enabledWidgets.size} widget",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
