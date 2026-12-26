package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppScreen
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.CustomizeTab
import com.example.model.DockAppId
import com.example.model.DockPosition
import com.example.model.DockSlotConfig
import com.example.model.LayoutMode
import com.example.model.SpeedUnit
import com.example.model.WidgetId
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.ui.components.CarSilhouetteFxOverlay
import com.example.ui.components.ClimateWidget
import com.example.ui.components.ClockAndMusicHeaderChip
import com.example.ui.components.ClockDateWidget
import com.example.ui.components.CockpitCard
import com.example.ui.components.CockpitDock
import com.example.ui.components.CompassAltitudeWidget
import com.example.ui.components.MediaControlWidget
import com.example.ui.components.NotesPreviewWidget
import com.example.ui.components.OverspeedWarningBanner
import com.example.ui.components.QuickShortcutsWidget
import com.example.ui.components.SpeedGaugeWidget
import com.example.ui.components.SpeedLimitSignBadge
import com.example.ui.components.VehicleStatusWidget
import com.example.ui.components.formatClockTime
import com.example.ui.components.formatTurkishDate
import com.example.ui.components.resolveDashboardTelemetry
import com.example.ui.components.resolveLightsOn
import com.example.ui.components.resolveNowPlayingSummary
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.viewmodel.CockpitUiState
import java.util.Locale
import kotlin.math.roundToInt

enum class ResolvedLayout(val label: String) {
    WIDE("Yatay"),
    SPLIT("Bölünmüş"),
    COMPACT("Dikey")
}

@Composable
fun CockpitWallpaperBackground(
    config: CockpitConfig,
    modifier: Modifier = Modifier,
    speedKmh: Float = 0f,
    currentTimeMillis: Long = System.currentTimeMillis(),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val isDark = isSystemInDarkTheme()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        when {
            config.wallpaperId == BuiltInCatalog.WALLPAPER_CUSTOM && !config.customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = config.customWallpaperUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            BuiltInCatalog.wallpaperDrawable(config.wallpaperId) != null -> {
                Image(
                    painter = painterResource(BuiltInCatalog.wallpaperDrawable(config.wallpaperId)!!),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (config.wallpaperId == "digital_cluster") {
            CarSilhouetteFxOverlay(
                speedKmh = speedKmh,
                lightsOn = resolveLightsOn(config, isDark, currentTimeMillis),
                leftDoorOpen = config.vehicleLeftDoorOpen,
                rightDoorOpen = config.vehicleRightDoorOpen,
                trunkOpen = config.vehicleTrunkOpen,
                hazardsOn = config.vehicleHazardsOn,
                accent = tokens.primary,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (tokens.ambientGlowEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                tokens.primary.copy(alpha = if (tokens.isLight) 0.06f else 0.09f)
                            )
                        )
                    )
            )
        }

        if (config.wallpaperId != BuiltInCatalog.WALLPAPER_NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (tokens.isLight) {
                            Color.White.copy(alpha = config.wallpaperDim * 0.88f)
                        } else {
                            Color.Black.copy(alpha = config.wallpaperDim)
                        }
                    )
            )
        }

        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onDisableGps: () -> Unit,
    onDockAppClick: (DockAppId) -> Unit,
    onDockSlotClick: (DockSlotConfig) -> Unit,
    onAddBuiltInDockSlot: (DockAppId) -> Unit,
    onSaveDockSlot: (DockSlotConfig) -> Unit,
    onRemoveDockSlot: (String) -> Unit,
    onMoveDockSlot: (String, Int) -> Unit,
    onResetDock: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenCustomizeTab: (CustomizeTab) -> Unit,
    onOpenApps: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenMessages: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleEditMode: () -> Unit,
    onCycleTheme: () -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onAddWidget: (WidgetId) -> Unit,
    onRemoveWidget: (WidgetId) -> Unit,
    onReplaceWidget: (oldWidget: WidgetId, newWidget: WidgetId) -> Unit,
    onMoveVisibleWidget: (WidgetId, Int) -> Unit,
    onToggleUnifiedHero: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onVolumeSlider: (Float) -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onToggleShortcutApp: (DockAppId) -> Unit,
    onMoveShortcutApp: (DockAppId, Int) -> Unit,
    onAddExternalDockApp: (packageName: String, label: String) -> Unit = { _, _ -> },
    onAddExternalShortcut: (packageName: String, label: String) -> Unit = { _, _ -> },
    onRemoveShortcutSlot: (String) -> Unit = {},
    onMoveShortcutSlot: (String, Int) -> Unit = { _, _ -> },
    onTempChange: (Float, Float) -> Unit,
    onFanChange: (Int) -> Unit,
    onToggleAc: () -> Unit,
    onResetTrip: () -> Unit = {},
    onSetFixedShortcut: (Int, String, String) -> Unit = { _, _, _ -> },
    onClearFixedShortcut: (Int) -> Unit = {},
    onConnectObd: (String, String) -> Unit = { _, _ -> },
    onDisconnectObd: () -> Unit = {},
    onListPairedObd: () -> List<com.example.system.ObdDeviceOption> = { emptyList() }
) {
    val config = uiState.config
    val tokens = LocalCockpitTokens.current
    var showDockCustomizer by remember { mutableStateOf(false) }
    var dockInitialEditSlot by remember { mutableStateOf<DockSlotConfig?>(null) }
    val openDockCustomizer: () -> Unit = {
        dockInitialEditSlot = null
        showDockCustomizer = true
    }
    val renderSharedDockDialog: @Composable () -> Unit = {
        if (showDockCustomizer) {
            DockCustomizerDialog(
                config = config,
                initialEditSlot = dockInitialEditSlot,
                onDismiss = {
                    showDockCustomizer = false
                    dockInitialEditSlot = null
                },
                onMutate = onMutate,
                onAddBuiltIn = onAddBuiltInDockSlot,
                onSaveSlot = onSaveDockSlot,
                onRemoveSlot = onRemoveDockSlot,
                onMoveSlot = onMoveDockSlot,
                onResetDock = onResetDock,
                onAddExternalApp = onAddExternalDockApp
            )
        }
    }

    if (!uiState.isEditMode) {
        val presetId = config.activePresetId
        when {
            presetId == "digital_cluster" || presetId.startsWith("cluster_") -> {
                DigitalClusterDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onCycleDimmer = {
                        val nextDim = when {
                            config.nightDimmer < 0.1f -> 0.28f
                            config.nightDimmer < 0.4f -> 0.55f
                            else -> 0f
                        }
                        onMutate { it.copy(nightDimmer = nextDim) }
                    },
                    onResetTrip = onResetTrip,
                    onAccent = { hex ->
                        onMutate { it.copy(useCustomColors = true, customPrimaryHex = hex) }
                    },
                    onMutate = onMutate,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onDockSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer
                )
                renderSharedDockDialog()
                return
            }
            presetId.startsWith("analog_") -> {
                AnalogTwinDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onListPairedObd = onListPairedObd,
                    onMutate = onMutate,
                    onNotify = {},
                    onDockSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer
                )
                renderSharedDockDialog()
                return
            }
            presetId == "digital_hud" || presetId.startsWith("hud_") -> {
                DigitalHudDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onListPairedObd = onListPairedObd,
                    onMutate = onMutate,
                    onNotify = {},
                    onDockSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer
                )
                renderSharedDockDialog()
                return
            }
            presetId.startsWith("zen_") -> {
                ZenMinimalDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onResetTrip = onResetTrip,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onListPairedObd = onListPairedObd,
                    onMutate = onMutate,
                    onNotify = {}
                )
                return
            }
            presetId.startsWith("synth_") -> {
                RetroSynthDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onListPairedObd = onListPairedObd,
                    onMutate = onMutate,
                    onNotify = {},
                    onDockSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer
                )
                renderSharedDockDialog()
                return
            }
            presetId.startsWith("rally_") -> {
                RallyChronoDashboard(
                    uiState = uiState,
                    onRequestGps = onRequestGps,
                    onOpenApps = onOpenApps,
                    onOpenSettings = onOpenCustomize,
                    onOpenThemes = onOpenThemes,
                    onOpenMedia = onOpenMedia,
                    onPlayPause = onPlayPause,
                    onPrevTrack = onPrevTrack,
                    onNextTrack = onNextTrack,
                    onResetTrip = onResetTrip,
                    onSetFixedShortcut = onSetFixedShortcut,
                    onConnectObd = onConnectObd,
                    onDisconnectObd = onDisconnectObd,
                    onListPairedObd = onListPairedObd,
                    onMutate = onMutate,
                    onNotify = {},
                    onDockSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer
                )
                renderSharedDockDialog()
                return
            }
            presetId.startsWith("glass2_") ||
                presetId.startsWith("s5_") ||
                presetId.startsWith("circle_") ||
                presetId.startsWith("butterfly_") ||
                presetId.startsWith("n6_") ||
                presetId.startsWith("n7_") ||
                presetId.startsWith("n2_") ||
                presetId.startsWith("bento_") ||
                presetId.startsWith("card_") ||
                presetId.startsWith("line_") ||
                presetId.startsWith("s1_") ||
                presetId.startsWith("v1_") -> {
                MapCockpitThemeScreen(
                    presetId = presetId,
                    uiState = uiState,
                    actions = CockpitThemeActions(
                        onRequestGps = onRequestGps,
                        onOpenApps = onOpenApps,
                        onOpenSettings = onOpenCustomize,
                        onOpenThemes = onOpenThemes,
                        onOpenMedia = onOpenMedia,
                        onPlayPause = onPlayPause,
                        onPrevTrack = onPrevTrack,
                        onNextTrack = onNextTrack,
                        onVolumeChange = onVolumeChange,
                        onResetTrip = onResetTrip,
                        onDockSlotClick = onDockSlotClick,
                        onCustomizeDock = openDockCustomizer,
                        onConnectObd = onConnectObd,
                        onDisconnectObd = onDisconnectObd,
                        onListPairedObd = onListPairedObd,
                        onMutate = onMutate
                    )
                )
                renderSharedDockDialog()
                return
            }
            presetId.startsWith("n4_") ||
                presetId.startsWith("n3_") ||
                presetId.startsWith("n5_") ||
                presetId.startsWith("style3d_") ||
                presetId.startsWith("orbit_") ||
                presetId.startsWith("bigicon_") ||
                presetId.startsWith("s4_") ||
                presetId.startsWith("classic_") && presetId != "classic_gt" ||
                presetId.startsWith("flexure_") ||
                presetId.startsWith("glass3d_") -> {
                GaugeCockpitThemeScreen(
                    presetId = presetId,
                    uiState = uiState,
                    actions = CockpitThemeActions(
                        onRequestGps = onRequestGps,
                        onOpenApps = onOpenApps,
                        onOpenSettings = onOpenCustomize,
                        onOpenThemes = onOpenThemes,
                        onOpenMedia = onOpenMedia,
                        onPlayPause = onPlayPause,
                        onPrevTrack = onPrevTrack,
                        onNextTrack = onNextTrack,
                        onVolumeChange = onVolumeChange,
                        onResetTrip = onResetTrip,
                        onDockSlotClick = onDockSlotClick,
                        onCustomizeDock = openDockCustomizer,
                        onConnectObd = onConnectObd,
                        onDisconnectObd = onDisconnectObd,
                        onListPairedObd = onListPairedObd,
                        onMutate = onMutate
                    )
                )
                renderSharedDockDialog()
                return
            }
        }
    }
    val haptics = LocalHapticFeedback.current
    val activePresetName = uiState.allPresets.firstOrNull { it.id == config.activePresetId }?.name
        ?: "Özel Tema"

    val telemetry = resolveDashboardTelemetry(uiState)
    val obdSpeedKmh = telemetry.obdSpeedKmh
    val effectiveLimitKmh = telemetry.limitKmh
    val isOverspeed = telemetry.isOverspeed
    val signRoadLabel = telemetry.roadLabel
    val headerClockText = remember(uiState.currentTimeMillis / 1000, config.clock24h, config.showSeconds) {
        formatClockTime(uiState.currentTimeMillis, config.clock24h, config.showSeconds)
    }
    val (headerSongTitle, headerSongSubtitle) = resolveNowPlayingSummary(uiState)

    val orderedWidgets = config.widgetOrder.filter { it in config.enabledWidgets }
    val disabledWidgets = WidgetId.entries.filter { it !in config.enabledWidgets }
    val isEdit = uiState.isEditMode

    var swapTargetWidget by remember { mutableStateOf<WidgetId?>(null) }
    var showAddWidgetDialog by remember { mutableStateOf(false) }
    var inlineEditTarget by remember { mutableStateOf<InlineEditTarget?>(null) }

    val openInline: (InlineEditTarget) -> Unit = { target ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        inlineEditTarget = target
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDeviceLandscape = maxWidth > maxHeight
        val resolved = when (config.layoutMode) {
            LayoutMode.WIDE -> ResolvedLayout.WIDE
            LayoutMode.SPLIT -> ResolvedLayout.SPLIT
            LayoutMode.COMPACT -> ResolvedLayout.COMPACT
            LayoutMode.AUTO -> when {
                isDeviceLandscape -> ResolvedLayout.WIDE
                maxWidth >= 560.dp -> ResolvedLayout.SPLIT
                else -> ResolvedLayout.COMPACT
            }
        }

        val effectiveDockPosition = when {
            config.dockPosition == DockPosition.LEFT && resolved == ResolvedLayout.COMPACT -> DockPosition.BOTTOM
            config.dockPosition == DockPosition.RIGHT && resolved == ResolvedLayout.COMPACT -> DockPosition.BOTTOM
            else -> config.dockPosition
        }

        val renderEditableWidget: @Composable (WidgetId, Modifier, Int, Int) -> Unit = { widgetId, mod, idx, total ->
            Box(modifier = mod) {
                when (widgetId) {
                    WidgetId.CLOCK -> ClockDateWidget(
                        config = config,
                        currentTimeMillis = uiState.currentTimeMillis,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.CLOCK) })
                    )
                    WidgetId.SPEED -> SpeedGaugeWidget(
                        config = config,
                        gps = uiState.gpsTelemetry,
                        onRequestGps = onRequestGps,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.SPEED) }),
                        effectiveLimitKmh = effectiveLimitKmh,
                        isOverspeed = isOverspeed,
                        overrideSpeedKmh = obdSpeedKmh,
                        gearText = telemetry.gearText,
                        isGearEstimated = telemetry.isGearEstimated
                    )
                    WidgetId.MEDIA -> MediaControlWidget(
                        isPlaying = uiState.isMediaPlaying,
                        volumeFraction = uiState.volumeFraction,
                        trackTitle = uiState.playlist.getOrNull(uiState.currentTrackIndex)?.title,
                        defaultMusicAppLabel = uiState.config.defaultMusicAppLabel,
                        nowPlaying = uiState.nowPlaying,
                        hasMediaListenerAccess = uiState.hasMediaListenerAccess,
                        onOpenFullPlayer = if (isEdit) null else onOpenMedia,
                        onPlayPause = onPlayPause,
                        onPrev = onPrevTrack,
                        onNext = onNextTrack,
                        onVolumeDown = { onVolumeChange(-1) },
                        onVolumeUp = { onVolumeChange(1) },
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.MEDIA) })
                    )
                    WidgetId.CLIMATE -> ClimateWidget(
                        config = config,
                        onTempChange = onTempChange,
                        onFanChange = onFanChange,
                        onToggleAc = onToggleAc,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.CLIMATE) })
                    )
                    WidgetId.SHORTCUTS -> QuickShortcutsWidget(
                        shortcutItems = config.effectiveShortcutItems,
                        onSlotClick = onDockSlotClick,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.SHORTCUTS) })
                    )
                    WidgetId.COMPASS -> CompassAltitudeWidget(
                        gps = uiState.gpsTelemetry,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.COMPASS) })
                    )
                    WidgetId.MAP -> com.example.ui.components.EmbeddedLiveMapPanel(
                        gps = uiState.gpsTelemetry,
                        defaultMapAppPackage = config.defaultMapAppPackage,
                        defaultMapAppLabel = config.defaultMapAppLabel,
                        accent = tokens.primary,
                        isLightMap = config.isLightTheme,
                        compact = resolved == ResolvedLayout.COMPACT,
                        onRequestGps = onRequestGps,
                        modifier = Modifier.fillMaxSize()
                    )
                    WidgetId.NOTES -> NotesPreviewWidget(
                        notes = uiState.quickNotes,
                        onOpenMessages = if (isEdit) ({}) else onOpenMessages,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.NOTES) })
                    )
                    WidgetId.VEHICLE_INFO -> VehicleStatusWidget(
                        config = config,
                        activePresetName = activePresetName,
                        modifier = Modifier.fillMaxSize(),
                        onLongClick = if (isEdit) null else ({ openInline(InlineEditTarget.VEHICLE) })
                    )
                }

                if (isEdit) {
                    WidgetEditOverlay(
                        widget = widgetId,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < total - 1,
                        onMoveUp = { onMoveVisibleWidget(widgetId, -1) },
                        onMoveDown = { onMoveVisibleWidget(widgetId, 1) },
                        onSwap = { swapTargetWidget = widgetId },
                        onRemove = { onRemoveWidget(widgetId) }
                    )
                }
            }
        }

        val mainContent: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                MinimalTopBar(
                    activePresetName = activePresetName,
                    isFocusMode = uiState.isFocusMode,
                    isEditMode = isEdit,
                    clockText = headerClockText,
                    songTitle = headerSongTitle,
                    songSubtitle = headerSongSubtitle,
                    isMediaPlaying = uiState.isMediaPlaying,
                    onOpenMedia = onOpenMedia,
                    onCycleTheme = onCycleTheme,
                    onToggleFocusMode = onToggleFocusMode,
                    onToggleEditMode = onToggleEditMode,
                    onAddWidgetClick = { showAddWidgetDialog = true },
                    onOpenThemes = onOpenThemes,
                    onOpenCustomize = onOpenCustomize,
                    onLongClickBrand = if (isEdit) null else ({ openInline(InlineEditTarget.GREETING) })
                )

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

                if (uiState.isDownloadingAppUpdate || uiState.isInstallingAppUpdate) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.primary.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.appUpdateStatusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.onSurface
                                )
                                if (uiState.isDownloadingAppUpdate) {
                                    Text(
                                        text = "%${uiState.appUpdateProgress}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (uiState.isDownloadingAppUpdate) {
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { (uiState.appUpdateProgress / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = tokens.primary
                                )
                            } else {
                                androidx.compose.material3.LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = tokens.primary
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = uiState.isFocusMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "focus_transition",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { focus ->
                    if (focus) {
                        FocusDrivingStage(
                            uiState = uiState,
                            onRequestGps = onRequestGps,
                            onPlayPause = onPlayPause,
                            onPrevTrack = onPrevTrack,
                            onNextTrack = onNextTrack,
                            onExitFocus = onToggleFocusMode,
                            effectiveLimitKmh = effectiveLimitKmh,
                            signRoadLabel = signRoadLabel,
                            isOverspeed = isOverspeed,
                            overrideSpeedKmh = obdSpeedKmh
                        )
                    } else {
                        val hasHeroPair = config.unifiedHeroStage &&
                            WidgetId.CLOCK in orderedWidgets &&
                            WidgetId.SPEED in orderedWidgets
                        val railWidgets = orderedWidgets.filter { it != WidgetId.CLOCK && it != WidgetId.SPEED }

                        if (resolved == ResolvedLayout.WIDE && hasHeroPair) {
                            val railPages = railWidgets.chunked(3).ifEmpty { listOf(emptyList()) }
                            val pagerState = rememberPagerState(pageCount = { railPages.size })

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                            ) {
                                Box(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                                    HeroStagePanel(
                                        config = config,
                                        currentTimeMillis = uiState.currentTimeMillis,
                                        gps = uiState.gpsTelemetry,
                                        onRequestGps = onRequestGps,
                                        modifier = Modifier.fillMaxSize(),
                                        onLongClickGreeting = if (isEdit) null else ({ openInline(InlineEditTarget.GREETING) }),
                                        onLongClickClock = if (isEdit) null else ({ openInline(InlineEditTarget.CLOCK) }),
                                        onLongClickSpeed = if (isEdit) null else ({ openInline(InlineEditTarget.SPEED) }),
                                        effectiveLimitKmh = effectiveLimitKmh,
                                        signRoadLabel = signRoadLabel,
                                        isOverspeed = isOverspeed,
                                        overrideSpeedKmh = obdSpeedKmh
                                    )
                                    if (isEdit) {
                                        HeroEditOverlay(
                                            onSplitCards = onToggleUnifiedHero,
                                            onOpenGaugeSettings = { onOpenCustomizeTab(CustomizeTab.GAUGES) },
                                            onOpenLayoutSettings = { onOpenCustomizeTab(CustomizeTab.LAYOUT) }
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    ) { pageIdx ->
                                        val pageItems = railPages[pageIdx]
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                                        ) {
                                            if (pageItems.isEmpty() && isEdit) {
                                                AddWidgetSlotCard(
                                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                                    onClick = { showAddWidgetDialog = true }
                                                )
                                            } else {
                                                pageItems.forEach { w ->
                                                    val globalIdx = orderedWidgets.indexOf(w)
                                                    renderEditableWidget(
                                                        w,
                                                        Modifier.weight(1f).fillMaxWidth(),
                                                        globalIdx,
                                                        orderedWidgets.size
                                                    )
                                                }
                                                if (isEdit && pageItems.size < 3 && disabledWidgets.isNotEmpty()) {
                                                    AddWidgetSlotCard(
                                                        modifier = Modifier.fillMaxWidth().height(56.dp),
                                                        onClick = { showAddWidgetDialog = true }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (railPages.size > 1) {
                                        PageDots(count = railPages.size, current = pagerState.currentPage)
                                    }
                                }
                            }
                        } else if (hasHeroPair && resolved == ResolvedLayout.COMPACT) {
                            val bottomPages = railWidgets.chunked(2).ifEmpty { listOf(emptyList()) }
                            val pagerState = rememberPagerState(pageCount = { bottomPages.size })

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                            ) {
                                Box(modifier = Modifier.weight(1.1f).fillMaxWidth()) {
                                    HeroStagePanel(
                                        config = config,
                                        currentTimeMillis = uiState.currentTimeMillis,
                                        gps = uiState.gpsTelemetry,
                                        onRequestGps = onRequestGps,
                                        modifier = Modifier.fillMaxSize(),
                                        onLongClickGreeting = if (isEdit) null else ({ openInline(InlineEditTarget.GREETING) }),
                                        onLongClickClock = if (isEdit) null else ({ openInline(InlineEditTarget.CLOCK) }),
                                        onLongClickSpeed = if (isEdit) null else ({ openInline(InlineEditTarget.SPEED) }),
                                        effectiveLimitKmh = effectiveLimitKmh,
                                        signRoadLabel = signRoadLabel,
                                        isOverspeed = isOverspeed,
                                        overrideSpeedKmh = obdSpeedKmh
                                    )
                                    if (isEdit) {
                                        HeroEditOverlay(
                                            onSplitCards = onToggleUnifiedHero,
                                            onOpenGaugeSettings = { onOpenCustomizeTab(CustomizeTab.GAUGES) },
                                            onOpenLayoutSettings = { onOpenCustomizeTab(CustomizeTab.LAYOUT) }
                                        )
                                    }
                                }
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .fillMaxWidth()
                                ) { pageIdx ->
                                    val pageItems = bottomPages[pageIdx]
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                                    ) {
                                        if (pageItems.isEmpty() && isEdit) {
                                            AddWidgetSlotCard(
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                onClick = { showAddWidgetDialog = true }
                                            )
                                        } else {
                                            pageItems.forEach { w ->
                                                val globalIdx = orderedWidgets.indexOf(w)
                                                renderEditableWidget(
                                                    w,
                                                    Modifier.weight(1f).fillMaxWidth(),
                                                    globalIdx,
                                                    orderedWidgets.size
                                                )
                                            }
                                            if (isEdit && pageItems.size < 2 && disabledWidgets.isNotEmpty()) {
                                                AddWidgetSlotCard(
                                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                                    onClick = { showAddWidgetDialog = true }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (bottomPages.size > 1) {
                                    PageDots(count = bottomPages.size, current = pagerState.currentPage)
                                }
                            }
                        } else {
                            // Fully modular free grid: every widget (including Clock & Speed!) moves, swaps, adds, removes freely
                            val pages = orderedWidgets.chunked(4).ifEmpty { listOf(emptyList()) }
                            val pagerState = rememberPagerState(pageCount = { pages.size })
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) { pageIdx ->
                                    val pageItems = pages[pageIdx]
                                    val top = pageItems.take(2)
                                    val bot = pageItems.drop(2)
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                                        ) {
                                            top.forEach { w ->
                                                val gIdx = orderedWidgets.indexOf(w)
                                                renderEditableWidget(w, Modifier.weight(1f).fillMaxHeight(), gIdx, orderedWidgets.size)
                                            }
                                            if (top.size == 1 && isEdit) {
                                                AddWidgetSlotCard(Modifier.weight(1f).fillMaxHeight()) { showAddWidgetDialog = true }
                                            } else if (top.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                        if (bot.isNotEmpty() || (isEdit && pageItems.size == 2)) {
                                            Row(
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                                            ) {
                                                bot.forEach { w ->
                                                    val gIdx = orderedWidgets.indexOf(w)
                                                    renderEditableWidget(w, Modifier.weight(1f).fillMaxHeight(), gIdx, orderedWidgets.size)
                                                }
                                                if (bot.size == 1 && isEdit) {
                                                    AddWidgetSlotCard(Modifier.weight(1f).fillMaxHeight()) { showAddWidgetDialog = true }
                                                } else if (bot.isEmpty() && isEdit) {
                                                    AddWidgetSlotCard(Modifier.weight(1f).fillMaxHeight()) { showAddWidgetDialog = true }
                                                } else if (bot.size == 1) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pages.size > 1) {
                                    PageDots(count = pages.size, current = pagerState.currentPage)
                                }
                            }
                        }
                    }
                }

                if (!uiState.isFocusMode && (effectiveDockPosition == DockPosition.BOTTOM || effectiveDockPosition == DockPosition.FLOATING)) {
                    CockpitDock(
                        items = config.dockItems,
                        position = effectiveDockPosition,
                        iconShape = config.iconShape,
                        iconSizeDp = config.dockIconSizeDp,
                        showLabels = config.showDockLabels,
                        currentScreen = AppScreen.DASHBOARD,
                        isEditMode = isEdit,
                        verticalPaddingDp = config.dockVerticalPaddingDp,
                        itemSpacingDp = config.dockItemSpacingDp,
                        onSlotClick = onDockSlotClick,
                        onCustomizeDock = openDockCustomizer,
                        onEditSlot = { slot ->
                            dockInitialEditSlot = slot
                            showDockCustomizer = true
                        }
                    )
                }
            }
        }

        when {
            !uiState.isFocusMode && effectiveDockPosition == DockPosition.LEFT -> Row(modifier = Modifier.fillMaxSize()) {
                CockpitDock(
                    items = config.dockItems,
                    position = DockPosition.LEFT,
                    iconShape = config.iconShape,
                    iconSizeDp = config.dockIconSizeDp,
                    showLabels = config.showDockLabels,
                    currentScreen = AppScreen.DASHBOARD,
                    isEditMode = isEdit,
                    verticalPaddingDp = config.dockVerticalPaddingDp,
                    itemSpacingDp = config.dockItemSpacingDp,
                    onSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer,
                    onEditSlot = { slot ->
                        dockInitialEditSlot = slot
                        showDockCustomizer = true
                    },
                    modifier = Modifier.padding(start = 8.dp)
                )
                mainContent(Modifier.weight(1f))
            }
            !uiState.isFocusMode && effectiveDockPosition == DockPosition.RIGHT -> Row(modifier = Modifier.fillMaxSize()) {
                mainContent(Modifier.weight(1f))
                CockpitDock(
                    items = config.dockItems,
                    position = DockPosition.RIGHT,
                    iconShape = config.iconShape,
                    iconSizeDp = config.dockIconSizeDp,
                    showLabels = config.showDockLabels,
                    currentScreen = AppScreen.DASHBOARD,
                    isEditMode = isEdit,
                    verticalPaddingDp = config.dockVerticalPaddingDp,
                    itemSpacingDp = config.dockItemSpacingDp,
                    onSlotClick = onDockSlotClick,
                    onCustomizeDock = openDockCustomizer,
                    onEditSlot = { slot ->
                        dockInitialEditSlot = slot
                        showDockCustomizer = true
                    },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            else -> mainContent(Modifier.fillMaxSize())
        }
    }

    // Dialog: Swap any active widget with any other widget
    swapTargetWidget?.let { oldWidget ->
        AlertDialog(
            onDismissRequest = { swapTargetWidget = null },
            title = { Text("${oldWidget.label} yerine ne olsun?") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetId.entries.filter { it != oldWidget }) { candidate ->
                        val activeNow = candidate in config.enabledWidgets
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.primary.copy(alpha = if (activeNow) 0.08f else 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onReplaceWidget(oldWidget, candidate)
                                    swapTargetWidget = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.label, style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                                    Text(candidate.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                }
                                if (activeNow) {
                                    Text("Yer değiştir", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                                } else {
                                    Text("Ekle", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapTargetWidget = null }) { Text("Kapat") }
            }
        )
    }

    // Dialog: Add a widget (including optional Climate panel!)
    if (showAddWidgetDialog) {
        AlertDialog(
            onDismissRequest = { showAddWidgetDialog = false },
            title = { Text("Widget Ekle") },
            text = {
                if (disabledWidgets.isEmpty()) {
                    Text(
                        "Tüm widget'lar zaten ekranda ekli. Kartların üzerindeki Değiştir veya Kaldır düğmelerini kullanabilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(disabledWidgets) { candidate ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.primary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddWidget(candidate)
                                        showAddWidgetDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(candidate.label, style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                                        Text(candidate.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.muted)
                                    }
                                    Icon(Icons.Filled.Add, contentDescription = "Ekle", tint = tokens.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddWidgetDialog = false }) { Text("Kapat") }
            }
        )
    }

    inlineEditTarget?.let { target ->
        InlineEditDialogHost(
            target = target,
            uiState = uiState,
            onDismiss = { inlineEditTarget = null },
            onMutate = onMutate,
            onRequestGps = onRequestGps,
            onDisableGps = onDisableGps,
            onVolumeSlider = onVolumeSlider,
            onOpenMedia = onOpenMedia,
            onAddNote = onAddNote,
            onDeleteNote = onDeleteNote,
            onToggleShortcutApp = onToggleShortcutApp,
            onMoveShortcutApp = onMoveShortcutApp,
            onAddExternalShortcut = onAddExternalShortcut,
            onRemoveShortcutSlot = onRemoveShortcutSlot,
            onMoveShortcutSlot = onMoveShortcutSlot,
            onSwapWidget = { widget ->
                inlineEditTarget = null
                swapTargetWidget = widget
            },
            onRemoveWidget = { widget ->
                onRemoveWidget(widget)
                inlineEditTarget = null
            }
        )
    }

    renderSharedDockDialog()
}

@Composable
private fun WidgetEditOverlay(
    widget: WidgetId,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSwap: () -> Unit,
    onRemove: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(tokens.cornerRadius))
            .background(tokens.background.copy(alpha = 0.62f))
            .padding(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.primary,
            modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
        ) {
            Text(
                text = widget.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.background(tokens.surface.copy(alpha = 0.9f), CircleShape)
            ) {
                Icon(Icons.Filled.ArrowUpward, "Yukarı Taşı", tint = if (canMoveUp) tokens.primary else tokens.muted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.background(tokens.surface.copy(alpha = 0.9f), CircleShape)
            ) {
                Icon(Icons.Filled.ArrowDownward, "Aşağı Taşı", tint = if (canMoveDown) tokens.primary else tokens.muted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onSwap,
                modifier = Modifier
                    .background(tokens.primary, CircleShape)
                    .testTag("swap_widget_${widget.name.lowercase()}")
            ) {
                Icon(Icons.Filled.SwapHoriz, "Değiştir", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .background(tokens.surface.copy(alpha = 0.9f), CircleShape)
                    .testTag("remove_widget_${widget.name.lowercase()}")
            ) {
                Icon(Icons.Filled.Close, "Kaldır", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HeroEditOverlay(
    onSplitCards: () -> Unit,
    onOpenGaugeSettings: () -> Unit,
    onOpenLayoutSettings: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(tokens.cornerRadius))
            .background(tokens.background.copy(alpha = 0.62f))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Ana Panel (Saat + Hız)",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.onSurface,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onSplitCards,
                    shape = RoundedCornerShape(50),
                    color = tokens.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.ViewAgenda, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text("Kartlara Böl", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Surface(
                    onClick = onOpenGaugeSettings,
                    shape = RoundedCornerShape(50),
                    color = tokens.surface.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = "Gösterge",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
                Surface(
                    onClick = onOpenLayoutSettings,
                    shape = RoundedCornerShape(50),
                    color = tokens.surface.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = "Yerleşim",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddWidgetSlotCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(tokens.cornerRadius),
        color = tokens.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, tokens.primary.copy(alpha = 0.55f)),
        modifier = modifier.testTag("add_widget_slot")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.DashboardCustomize, null, tint = tokens.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Widget Ekle", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeroStagePanel(
    config: CockpitConfig,
    currentTimeMillis: Long,
    gps: com.example.model.GpsTelemetry,
    onRequestGps: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClickGreeting: (() -> Unit)? = null,
    onLongClickClock: (() -> Unit)? = null,
    onLongClickSpeed: (() -> Unit)? = null,
    effectiveLimitKmh: Int = config.speedLimitFallbackKmh,
    signRoadLabel: String = "",
    isOverspeed: Boolean = false,
    overrideSpeedKmh: Float? = null
) {
    val tokens = LocalCockpitTokens.current
    val timeStr = remember(currentTimeMillis / 1000, config.clock24h, config.showSeconds) {
        formatClockTime(currentTimeMillis, config.clock24h, config.showSeconds)
    }
    val dateStr = remember(currentTimeMillis / 60000) {
        formatTurkishDate(currentTimeMillis, "d MMMM EEEE")
    }

    val isPreview = config.previewSpeedMode
    val rawKmh = when {
        isPreview -> config.previewSpeedKmh.toFloat()
        overrideSpeedKmh != null -> overrideSpeedKmh
        gps.hasFix -> gps.speedMps * 3.6f
        else -> 0f
    }
    val hasSpeedSource = isPreview || overrideSpeedKmh != null || gps.hasFix
    val calibratedKmh = config.applySpeedOffset(rawKmh)
    val speedVal = if (config.speedUnit == SpeedUnit.KMH) calibratedKmh else calibratedKmh * 0.621371f
    val speedText = if (!hasSpeedSource) "--" else speedVal.roundToInt().toString()
    val maxGauge = if (config.speedUnit == SpeedUnit.KMH) 220f else 140f
    val progress = (speedVal / maxGauge).coerceIn(0f, 1f)

    CockpitCard(
        modifier = modifier.testTag("hero_stage_card"),
        contentPadding = 22,
        onClick = { if (!gps.isTracking && !isPreview) onRequestGps() },
        onLongClick = onLongClickGreeting
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTightHeight = maxHeight < 250.dp
            val isLargeHero = maxWidth >= 380.dp && maxHeight >= 300.dp
            val clockSize = if (isLargeHero) {
                (minOf(maxWidth.value * 0.25f, maxHeight.value * 0.28f) * tokens.uiScale).coerceIn(64f, 152f)
            } else {
                (if (isTightHeight) 42f else 62f) * tokens.uiScale
            }
            val speedSize = if (isLargeHero) {
                (minOf(maxWidth.value * 0.22f, maxHeight.value * 0.25f) * tokens.uiScale).coerceIn(58f, 136f)
            } else {
                (if (isTightHeight) 46f else 72f) * tokens.uiScale
            }
            val dateSize = (if (isLargeHero) (clockSize * 0.22f).coerceIn(18f, 28f) else 15f).sp
            val unitSize = (if (isLargeHero) (speedSize * 0.24f).coerceIn(17f, 28f) else 14f).sp
            val headerIconDp = if (isLargeHero) 38.dp else 28.dp
            val headerTextSp = (if (isLargeHero) 18f else 14f).sp
            val barHeightDp = if (isLargeHero) 9.dp else 5.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showGreeting) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = onLongClickGreeting
                                )
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isLargeHero) 12.dp else 8.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_akca_icon),
                                contentDescription = "AKCA CAR",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(headerIconDp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "${config.carModel}  •  ${config.driverName}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = headerTextSp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (config.speedLimitEnabled) {
                            SpeedLimitSignBadge(
                                limitKmh = effectiveLimitKmh,
                                roadLabel = "",
                                isOverspeed = isOverspeed,
                                sizeDp = if (isLargeHero) 62.dp else 48.dp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                isPreview -> StatusAmber.copy(alpha = 0.16f)
                                gps.hasFix -> StatusGreen.copy(alpha = 0.16f)
                                else -> tokens.primary.copy(alpha = 0.12f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isLargeHero) 14.dp else 10.dp, vertical = if (isLargeHero) 7.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (gps.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                                    contentDescription = null,
                                    tint = when {
                                        isPreview -> StatusAmber
                                        gps.hasFix -> StatusGreen
                                        else -> tokens.muted
                                    },
                                    modifier = Modifier.size(if (isLargeHero) 16.dp else 12.dp)
                                )
                                Text(
                                    text = if (isPreview) "ÖNİZLEME" else gps.statusText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = if (isLargeHero) 14.sp else 11.sp
                                    ),
                                    color = when {
                                        isPreview -> StatusAmber
                                        gps.hasFix -> StatusGreen
                                        else -> tokens.muted
                                    }
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(if (isLargeHero) 6.dp else 2.dp),
                    horizontalAlignment = if (isLargeHero) Alignment.CenterHorizontally else Alignment.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onLongClickClock
                        )
                        .padding(vertical = if (isLargeHero) 8.dp else 4.dp)
                        .testTag("hero_clock_region")
                ) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = clockSize.sp,
                            lineHeight = (clockSize * 1.02f).sp,
                            letterSpacing = (-2).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tokens.onSurface,
                        maxLines = 1
                    )
                    if (config.heroShowDate) {
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = dateSize,
                                fontWeight = FontWeight.Medium
                            ),
                            color = tokens.muted,
                            maxLines = 1
                        )
                    }
                }

                if (config.heroShowSpeedBar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { if (!gps.isTracking && !isPreview) onRequestGps() },
                                onLongClick = onLongClickSpeed
                            )
                            .padding(vertical = 4.dp)
                            .testTag("hero_speed_region")
                    ) {
                        when (config.gaugeStyle) {
                            com.example.model.GaugeStyle.SPORT_ARC, com.example.model.GaugeStyle.DUAL_CHRONO -> {
                                val isDual = config.gaugeStyle == com.example.model.GaugeStyle.DUAL_CHRONO
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(if (isLargeHero) 128.dp else 94.dp)
                                    ) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            val strokeW = (size.minDimension * if (isDual) 0.07f else 0.095f).coerceAtLeast(6f)
                                            val inset = strokeW / 2f + 4.dp.toPx()
                                            val arcSize = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2)
                                            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
                                            drawArc(
                                                color = tokens.muted.copy(alpha = 0.2f),
                                                startAngle = 135f,
                                                sweepAngle = 270f,
                                                useCenter = false,
                                                topLeft = tl,
                                                size = arcSize,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                            )
                                            drawArc(
                                                brush = Brush.sweepGradient(listOf(tokens.primary, tokens.secondary, tokens.primary)),
                                                startAngle = 135f,
                                                sweepAngle = 270f * progress,
                                                useCenter = false,
                                                topLeft = tl,
                                                size = arcSize,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                            )
                                            if (isDual) {
                                                val innerInset = inset + strokeW * 1.45f
                                                val innerSize = androidx.compose.ui.geometry.Size(size.width - innerInset * 2, size.height - innerInset * 2)
                                                drawArc(
                                                    color = tokens.secondary.copy(alpha = 0.26f),
                                                    startAngle = 160f,
                                                    sweepAngle = 220f,
                                                    useCenter = false,
                                                    topLeft = androidx.compose.ui.geometry.Offset(innerInset, innerInset),
                                                    size = innerSize,
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(3.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                                )
                                                drawArc(
                                                    color = tokens.secondary,
                                                    startAngle = 160f,
                                                    sweepAngle = 220f * (0.18f + progress * 0.72f).coerceIn(0f, 1f),
                                                    useCenter = false,
                                                    topLeft = androidx.compose.ui.geometry.Offset(innerInset, innerInset),
                                                    size = innerSize,
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(3.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                                )
                                            }
                                        }
                                        Text(
                                            text = speedText,
                                            fontSize = (if (isLargeHero) 30f else 22f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (isDual) "ÇİFT KRONO • ${config.speedUnit.label.uppercase()}" else "SPOR YAY • ${config.speedUnit.label.uppercase()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = tokens.primary
                                        )
                                        Text(
                                            text = if (!gps.hasFix && !isPreview) (if (gps.hasPermission) "Sinyal bekleniyor" else "GPS için dokun") else "Canlı hız göstergesi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.muted
                                        )
                                    }
                                }
                            }
                            com.example.model.GaugeStyle.HORIZON_BAR -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Text(
                                            text = speedText,
                                            style = MaterialTheme.typography.displayLarge.copy(
                                                fontSize = speedSize.sp,
                                                lineHeight = speedSize.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = tokens.primary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = config.speedUnit.label.uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.muted,
                                            modifier = Modifier.padding(bottom = 10.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(if (isLargeHero) 16.dp else 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val segs = 16
                                        for (i in 0 until segs) {
                                            val active = i < (progress * segs).roundToInt()
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(
                                                        if (active) (if (i >= 12) tokens.secondary else tokens.primary)
                                                        else tokens.muted.copy(alpha = 0.18f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            com.example.model.GaugeStyle.DIGITAL_MINIMAL -> {
                                Column(verticalArrangement = Arrangement.spacedBy(if (isLargeHero) 12.dp else 8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(if (tokens.isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f))
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(if (isLargeHero) 12.dp else 8.dp)
                                        ) {
                                            Text(
                                                text = speedText,
                                                style = MaterialTheme.typography.displayLarge.copy(
                                                    fontSize = speedSize.sp,
                                                    lineHeight = speedSize.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = tokens.primary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = config.speedUnit.label.uppercase(),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontSize = unitSize,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = tokens.muted,
                                                modifier = Modifier.padding(bottom = if (isLargeHero) 14.dp else 10.dp)
                                            )
                                        }
                                        if (!gps.hasFix && !isPreview) {
                                            Text(
                                                text = if (gps.hasPermission) "Sinyal bekleniyor" else "GPS için dokun",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = if (isLargeHero) 16.sp else 12.sp
                                                ),
                                                color = tokens.muted,
                                                modifier = Modifier.padding(bottom = if (isLargeHero) 14.dp else 10.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(barHeightDp)
                                            .clip(CircleShape)
                                            .background(tokens.muted.copy(alpha = 0.18f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress.coerceAtLeast(0.03f))
                                                .height(barHeightDp)
                                                .clip(CircleShape)
                                                .background(Brush.horizontalGradient(listOf(tokens.primary, tokens.secondary)))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusDrivingStage(
    uiState: CockpitUiState,
    onRequestGps: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onExitFocus: () -> Unit,
    effectiveLimitKmh: Int = uiState.config.speedLimitFallbackKmh,
    signRoadLabel: String = "",
    isOverspeed: Boolean = false,
    overrideSpeedKmh: Float? = null
) {
    val config = uiState.config
    val tokens = LocalCockpitTokens.current
    val timeStr = remember(uiState.currentTimeMillis / 1000, config.clock24h) {
        formatClockTime(uiState.currentTimeMillis, config.clock24h)
    }
    val rawKmh = when {
        config.previewSpeedMode -> config.previewSpeedKmh.toFloat()
        overrideSpeedKmh != null -> overrideSpeedKmh
        uiState.gpsTelemetry.hasFix -> uiState.gpsTelemetry.speedMps * 3.6f
        else -> 0f
    }
    val hasSpeedSource = config.previewSpeedMode || overrideSpeedKmh != null || uiState.gpsTelemetry.hasFix
    val calibratedKmh = config.applySpeedOffset(rawKmh)
    val speedVal = if (config.speedUnit == SpeedUnit.KMH) calibratedKmh else calibratedKmh * 0.621371f
    val speedText = if (!hasSpeedSource) "--" else speedVal.roundToInt().toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_akca_icon),
                contentDescription = "AKCA CAR",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Text(
                text = timeStr,
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.muted
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier.testTag("focus_speed_area")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = speedText,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 112.sp, lineHeight = 116.sp),
                    color = if (isOverspeed) Color(0xFFFB7185) else tokens.onSurface
                )
                Text(
                    text = if (config.previewSpeedMode) "${config.speedUnit.label.uppercase()} • ÖNİZLEME" else config.speedUnit.label.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.primary
                )
                if (!hasSpeedSource) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        onClick = onRequestGps,
                        shape = RoundedCornerShape(50),
                        color = tokens.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "GPS'i Etkinleştir",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            if (config.speedLimitEnabled) {
                SpeedLimitSignBadge(
                    limitKmh = effectiveLimitKmh,
                    roadLabel = signRoadLabel,
                    isOverspeed = isOverspeed,
                    sizeDp = 100.dp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            IconButton(onClick = onPrevTrack) {
                Icon(Icons.Filled.SkipPrevious, "Önceki Parça", tint = tokens.onSurface, modifier = Modifier.size(32.dp))
            }
            Surface(
                onClick = onPlayPause,
                shape = CircleShape,
                color = tokens.primary
            ) {
                Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Oynat veya Duraklat",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            IconButton(onClick = onNextTrack) {
                Icon(Icons.Filled.SkipNext, "Sonraki Parça", tint = tokens.onSurface, modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                onClick = onExitFocus,
                shape = RoundedCornerShape(50),
                color = tokens.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, tokens.muted.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "Çıkış",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.onSurface,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { i ->
            val active = current == i
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(5.dp)
                    .width(if (active) 18.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (active) tokens.primary else tokens.muted.copy(alpha = 0.35f))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalTopBar(
    activePresetName: String,
    isFocusMode: Boolean,
    isEditMode: Boolean,
    clockText: String,
    songTitle: String,
    songSubtitle: String,
    isMediaPlaying: Boolean,
    onOpenMedia: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleEditMode: () -> Unit,
    onAddWidgetClick: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenCustomize: () -> Unit,
    onLongClickBrand: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val showWideLabels = maxWidth >= 560.dp
        val isCarWide = maxWidth >= 700.dp
        val pillTextSize = if (isCarWide) 14.sp else 11.sp
        val pillPadV = if (isCarWide) 9.dp else 7.dp
        val iconSize = if (isCarWide) 24.dp else 20.dp
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCarWide) 12.dp else 8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCarWide) 10.dp else 8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = onLongClickBrand
                            )
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_akca_icon),
                            contentDescription = "AKCA CAR Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (isCarWide) 42.dp else 32.dp)
                                .clip(RoundedCornerShape(if (isCarWide) 11.dp else 9.dp))
                        )
                        Text(
                            text = "AKCA CAR",
                            style = if (isCarWide) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Surface(
                        onClick = onCycleTheme,
                        shape = RoundedCornerShape(50),
                        color = tokens.surface.copy(alpha = 0.65f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (tokens.isLight) 0.0f else 0.08f)),
                        modifier = Modifier.testTag("quick_cycle_theme_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isCarWide) 14.dp else 10.dp, vertical = if (isCarWide) 8.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCarWide) 11.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary)
                            )
                            Text(
                                text = activePresetName,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = pillTextSize),
                                color = tokens.muted,
                                maxLines = 1
                            )
                        }
                    }
                    if (!isFocusMode && isCarWide) {
                        ClockAndMusicHeaderChip(
                            clockText = clockText,
                            songTitle = songTitle,
                            songSubtitle = songSubtitle,
                            isPlaying = isMediaPlaying,
                            accent = tokens.primary,
                            tint = tokens.onSurface,
                            compact = true,
                            surfaceColor = tokens.surface.copy(alpha = 0.72f),
                            borderColor = tokens.primary.copy(alpha = 0.25f),
                            onOpenMedia = onOpenMedia,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCarWide) 8.dp else 6.dp)
                ) {
                    if (isEditMode) {
                    IconButton(
                        onClick = onAddWidgetClick,
                        modifier = Modifier.testTag("top_add_widget_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Widget Ekle", tint = tokens.primary, modifier = Modifier.size(iconSize + 2.dp))
                    }
                }
                Surface(
                    onClick = onOpenCustomize,
                    shape = RoundedCornerShape(50),
                    color = tokens.primary.copy(alpha = 0.14f),
                    border = BorderStroke(0.85.dp, tokens.primary.copy(alpha = 0.38f)),
                    modifier = Modifier.testTag("top_customize_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCarWide) 16.dp else if (showWideLabels) 13.dp else 10.dp, vertical = pillPadV),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Tema Ayarları",
                            tint = tokens.primary,
                            modifier = Modifier.size(if (isCarWide) 19.dp else 16.dp)
                        )
                        Text(
                            text = if (showWideLabels) "Tema Ayarları" else "Ayarlar",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = pillTextSize),
                            color = tokens.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = onToggleEditMode,
                    shape = RoundedCornerShape(50),
                    color = if (isEditMode) tokens.primary else tokens.surface.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (tokens.isLight) 0.0f else 0.08f)),
                    modifier = Modifier.testTag("top_edit_mode_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCarWide) 15.dp else 11.dp, vertical = pillPadV),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditMode) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = if (isEditMode) "Bitti" else "Düzenle",
                            tint = if (isEditMode) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                            modifier = Modifier.size(if (isCarWide) 18.dp else 14.dp)
                        )
                        Text(
                            text = if (isEditMode) "Bitti" else "Düzenle",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = pillTextSize),
                            color = if (isEditMode) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFocusMode,
                    modifier = Modifier.testTag("focus_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = "Sürüş Odak Modu",
                        tint = if (isFocusMode) tokens.primary else tokens.muted,
                        modifier = Modifier.size(iconSize)
                    )
                }
                    IconButton(onClick = onOpenThemes, modifier = Modifier.testTag("top_themes_button")) {
                        Icon(Icons.Filled.Palette, "Tema Galerisi", tint = tokens.onSurface, modifier = Modifier.size(iconSize))
                    }
                }
            }
            if (!isFocusMode && !isCarWide) {
                ClockAndMusicHeaderChip(
                    clockText = clockText,
                    songTitle = songTitle,
                    songSubtitle = songSubtitle,
                    isPlaying = isMediaPlaying,
                    accent = tokens.primary,
                    tint = tokens.onSurface,
                    compact = true,
                    surfaceColor = tokens.surface.copy(alpha = 0.72f),
                    borderColor = tokens.primary.copy(alpha = 0.25f),
                    onOpenMedia = onOpenMedia,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
