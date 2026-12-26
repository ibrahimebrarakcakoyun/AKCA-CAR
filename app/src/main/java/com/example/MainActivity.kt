package com.example

import android.Manifest
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppScreen
import com.example.ui.screens.AppsDrawerScreen
import com.example.ui.screens.BootSplashScreen
import com.example.ui.screens.CockpitWallpaperBackground
import com.example.ui.screens.CustomizerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InThemeBrowserScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.NavCompassScreen
import com.example.ui.screens.PhoneDialerScreen
import com.example.ui.screens.QuickMessagesScreen
import com.example.ui.components.AppGuideCatalog
import com.example.ui.components.AppGuideDialog
import com.example.ui.components.GuideTarget
import com.example.ui.screens.ScreensaverOverlay
import com.example.ui.screens.ThemesGalleryScreen
import com.example.system.DefaultLauncherHelper
import com.example.ui.theme.AkcaCarTheme
import com.example.viewmodel.CockpitViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MainActivity : ComponentActivity() {

    private val viewModel: CockpitViewModel by viewModels()
    private val lastInteractionElapsedMs = MutableStateFlow(SystemClock.elapsedRealtime())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lastInteractionElapsedMs.value = SystemClock.elapsedRealtime()
        setContent {
            AkcaCarRoot(
                viewModel = viewModel,
                lastInteractionFlow = lastInteractionElapsedMs,
                onRecordInteraction = { lastInteractionElapsedMs.value = SystemClock.elapsedRealtime() }
            )
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastInteractionElapsedMs.value = SystemClock.elapsedRealtime()
    }

    override fun onResume() {
        super.onResume()
        lastInteractionElapsedMs.value = SystemClock.elapsedRealtime()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        viewModel.flushPersistentState()
        super.onPause()
    }

    override fun onStop() {
        viewModel.flushPersistentState()
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun AkcaCarRoot(
    viewModel: CockpitViewModel,
    lastInteractionFlow: StateFlow<Long>,
    onRecordInteraction: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lastInteractionMs by lastInteractionFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val defaultLauncherResult = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherStatus(showFeedback = true)
    }
    val requestDefaultLauncher: () -> Unit = {
        val launched = runCatching {
            defaultLauncherResult.launch(DefaultLauncherHelper.buildRequestDefaultLauncherIntent(context))
            true
        }.getOrDefault(false)
        if (!launched) {
            DefaultLauncherHelper.openFallbackHomeSettings(context)
        }
    }

    val requestGps: () -> Unit = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(
        uiState.config.screensaverEnabled,
        uiState.config.screensaverTimeoutSec,
        uiState.showScreensaver,
        uiState.showBootSplash,
        uiState.isEditMode,
        uiState.availableAppUpdate,
        uiState.showDefaultLauncherPrompt,
        lastInteractionMs
    ) {
        if (
            !uiState.config.screensaverEnabled ||
            uiState.showScreensaver ||
            uiState.showBootSplash ||
            uiState.isEditMode ||
            uiState.availableAppUpdate != null ||
            uiState.showDefaultLauncherPrompt
        ) {
            return@LaunchedEffect
        }
        val timeoutMs = uiState.config.screensaverTimeoutSec.coerceIn(15, 900) * 1000L
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - lastInteractionFlow.value
            val remaining = timeoutMs - elapsed
            if (remaining <= 0L) {
                viewModel.showScreensaverNow()
                break
            }
            delay(remaining.coerceAtMost(2000L))
        }
    }

    // Always keep BackHandler active on a home launcher so Android 13-17 predictive back
    // never drops the callback when transitioning between Dashboard and sub-screens.
    BackHandler(enabled = true) {
        if (uiState.showScreensaver) {
            onRecordInteraction()
        }
        viewModel.navigateBack()
    }

    val view = androidx.compose.ui.platform.LocalView.current
    val useDarkSystemBars = uiState.isConfigLoaded &&
        !uiState.showBootSplash &&
        !uiState.showScreensaver &&
        uiState.config.isLightTheme
    val hideSystemBars = uiState.config.immersiveFullscreen
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useDarkSystemBars
            controller.isAppearanceLightNavigationBars = useDarkSystemBars
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hideSystemBars) {
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    AkcaCarTheme(config = uiState.config) {
        var guideDismissedThisSession by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        var forceShowGuide by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        val shouldAutoShowGuide = uiState.isConfigLoaded &&
            !uiState.showBootSplash &&
            !uiState.showScreensaver &&
            !uiState.showDefaultLauncherPrompt &&
            uiState.availableAppUpdate == null &&
            uiState.config.guideDismissedVersion < AppGuideCatalog.CURRENT_GUIDE_VERSION &&
            !guideDismissedThisSession

        val bootStage = when {
            !uiState.isConfigLoaded -> 0
            uiState.showBootSplash -> 1
            else -> 2
        }
        Crossfade(
            targetState = bootStage,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 280),
            label = "boot_stage_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { stage ->
            when (stage) {
                0 -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF050811))
                )
                1 -> BootSplashScreen(
                    config = uiState.config,
                    currentTimeMillis = uiState.currentTimeMillis,
                    onFinished = {
                        onRecordInteraction()
                        viewModel.dismissBootSplash()
                    }
                )
                else -> CockpitWallpaperBackground(
                    config = uiState.config,
                    speedKmh = com.example.ui.components.resolveDashboardTelemetry(uiState).calibratedKmh,
                    currentTimeMillis = uiState.currentTimeMillis
                ) {
                    Crossfade(
                        targetState = uiState.currentScreen,
                        label = "screen_crossfade",
                        modifier = Modifier.fillMaxSize()
                    ) { screen ->
                when (screen) {
                    AppScreen.DASHBOARD -> DashboardScreen(
                        uiState = uiState,
                        onRequestGps = requestGps,
                        onDisableGps = { viewModel.setGpsSpeedEnabled(false) },
                        onDockAppClick = viewModel::onDockAppClicked,
                        onDockSlotClick = viewModel::onDockSlotClicked,
                        onAddBuiltInDockSlot = viewModel::addBuiltInDockSlot,
                        onSaveDockSlot = viewModel::saveDockSlot,
                        onRemoveDockSlot = viewModel::removeDockSlot,
                        onMoveDockSlot = viewModel::moveDockSlot,
                        onResetDock = viewModel::resetDockToDefault,
                        onOpenThemes = { viewModel.navigateTo(AppScreen.THEMES) },
                        onOpenCustomize = { viewModel.navigateTo(AppScreen.CUSTOMIZE) },
                        onOpenCustomizeTab = viewModel::openCustomizeAt,
                        onOpenApps = { viewModel.navigateTo(AppScreen.APPS) },
                        onOpenMedia = { viewModel.navigateTo(AppScreen.MEDIA) },
                        onOpenMessages = { viewModel.navigateTo(AppScreen.MESSAGES) },
                        onToggleFocusMode = viewModel::toggleFocusMode,
                        onToggleEditMode = viewModel::toggleEditMode,
                        onCycleTheme = viewModel::cycleTheme,
                        onMutate = viewModel::mutateConfig,
                        onAddWidget = viewModel::addWidget,
                        onRemoveWidget = viewModel::removeWidget,
                        onReplaceWidget = viewModel::replaceWidget,
                        onMoveVisibleWidget = viewModel::moveVisibleWidget,
                        onToggleUnifiedHero = {
                            viewModel.mutateConfig { it.copy(unifiedHeroStage = !it.unifiedHeroStage) }
                        },
                        onPlayPause = viewModel::togglePlayPause,
                        onPrevTrack = viewModel::previousTrack,
                        onNextTrack = viewModel::nextTrack,
                        onVolumeChange = viewModel::adjustVolume,
                        onVolumeSlider = viewModel::setVolumeFraction,
                        onAddNote = viewModel::addQuickNote,
                        onDeleteNote = viewModel::deleteQuickNote,
                        onToggleShortcutApp = viewModel::toggleShortcutApp,
                        onMoveShortcutApp = viewModel::moveShortcutApp,
                        onAddExternalDockApp = viewModel::addExternalAppToDock,
                        onAddExternalShortcut = viewModel::addExternalAppToShortcuts,
                        onRemoveShortcutSlot = viewModel::removeShortcutSlot,
                        onMoveShortcutSlot = viewModel::moveShortcutSlot,
                        onTempChange = { left, right ->
                            viewModel.mutateConfig {
                                it.copy(
                                    climateTempLeft = (it.climateTempLeft + left).coerceIn(16f, 30f),
                                    climateTempRight = (it.climateTempRight + right).coerceIn(16f, 30f)
                                )
                            }
                        },
                        onFanChange = { level ->
                            viewModel.mutateConfig { it.copy(climateFanLevel = level) }
                        },
                        onToggleAc = {
                            viewModel.mutateConfig { it.copy(climateAcOn = !it.climateAcOn) }
                        },
                        onResetTrip = viewModel::resetTripStats,
                        onSetFixedShortcut = viewModel::setFixedQuickShortcut,
                        onClearFixedShortcut = viewModel::clearFixedQuickShortcut,
                        onConnectObd = viewModel::connectObd,
                        onDisconnectObd = viewModel::disconnectObd,
                        onListPairedObd = viewModel::listPairedObdDevices
                    )

                    AppScreen.NAV -> NavCompassScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onRequestGps = requestGps,
                        onMutate = viewModel::mutateConfig,
                        onNotify = viewModel::showMessage
                    )

                    AppScreen.MEDIA -> MediaPlayerScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onAddLocalTracks = viewModel::addLocalTracks,
                        onSelectTrackIndex = viewModel::selectTrackAt,
                        onPlayPause = viewModel::togglePlayPause,
                        onPrev = viewModel::previousTrack,
                        onNext = viewModel::nextTrack,
                        onSeek = viewModel::seekMediaTo,
                        onVolumeSlider = viewModel::setVolumeFraction,
                        onMutate = viewModel::mutateConfig,
                        onNotify = viewModel::showMessage
                    )

                    AppScreen.PHONE -> PhoneDialerScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onSaveNumber = viewModel::saveRecentNumber
                    )

                    AppScreen.MESSAGES -> QuickMessagesScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onAddNote = viewModel::addQuickNote,
                        onDeleteNote = viewModel::deleteQuickNote,
                        onNotify = viewModel::showMessage
                    )

                    AppScreen.BROWSER -> InThemeBrowserScreen(
                        onBack = viewModel::navigateBack,
                        initialUrl = uiState.browserInitialUrl,
                        isActive = screen == uiState.currentScreen && !uiState.showScreensaver
                    )

                    AppScreen.THEMES -> ThemesGalleryScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onSelectPreset = viewModel::applyPreset,
                        onOpenCustomize = { viewModel.openCustomizeAt(com.example.model.CustomizeTab.APPEARANCE) },
                        onCheckUpdates = { viewModel.checkCatalogUpdates(silent = false) },
                        onExportCode = viewModel::exportPresetCode,
                        onImportCode = viewModel::importPresetCode,
                        onNotify = viewModel::showMessage
                    )

                    AppScreen.CUSTOMIZE -> CustomizerScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onSelectTab = viewModel::selectCustomizeTab,
                        onSelectPreset = viewModel::applyPreset,
                        onOpenFullThemes = { viewModel.navigateTo(AppScreen.THEMES) },
                        onExportCode = viewModel::exportPresetCode,
                        onImportCode = viewModel::importPresetCode,
                        onNotify = viewModel::showMessage,
                        onAccent = viewModel::updateAccent,
                        onCustomColors = viewModel::updateCustomColors,
                        onSelectWallpaper = viewModel::selectWallpaper,
                        onCustomWallpaperUri = viewModel::setCustomWallpaperUri,
                        onMutate = viewModel::mutateConfig,
                        onToggleWidget = viewModel::toggleWidget,
                        onMoveWidget = viewModel::moveWidget,
                        onToggleShortcutApp = viewModel::toggleShortcutApp,
                        onMoveShortcutApp = viewModel::moveShortcutApp,
                        onToggleDockApp = viewModel::toggleDockApp,
                        onMoveDockApp = viewModel::moveDockApp,
                        onAddBuiltInDockSlot = viewModel::addBuiltInDockSlot,
                        onSaveDockSlot = viewModel::saveDockSlot,
                        onRemoveDockSlot = viewModel::removeDockSlot,
                        onMoveDockSlot = viewModel::moveDockSlot,
                        onResetDock = viewModel::resetDockToDefault,
                        onAddExternalDockApp = viewModel::addExternalAppToDock,
                        onAddExternalShortcut = viewModel::addExternalAppToShortcuts,
                        onRemoveShortcutSlot = viewModel::removeShortcutSlot,
                        onMoveShortcutSlot = viewModel::moveShortcutSlot,
                        onRequestGps = requestGps,
                        onDisableGps = { viewModel.setGpsSpeedEnabled(false) },
                        onVolumeSlider = viewModel::setVolumeFraction,
                        onCheckUpdates = { viewModel.checkCatalogUpdates(silent = false) },
                        onCheckAppUpdate = { viewModel.checkAppUpdate(silent = false) },
                        onInstallAppUpdate = {
                            uiState.availableAppUpdate?.let(viewModel::downloadAndInstallAppUpdate)
                        },
                        onRequestDefaultLauncher = requestDefaultLauncher,
                        onPreviewBootSplash = viewModel::previewBootSplash,
                        onPreviewScreensaver = {
                            onRecordInteraction()
                            viewModel.showScreensaverNow()
                        },
                        onResetAll = viewModel::resetConfig,
                        onSetFixedShortcut = viewModel::setFixedQuickShortcut,
                        onClearFixedShortcut = viewModel::clearFixedQuickShortcut,
                        onConnectObd = viewModel::connectObd,
                        onDisconnectObd = viewModel::disconnectObd,
                        onListPairedObd = viewModel::listPairedObdDevices,
                        onOpenGuide = { forceShowGuide = true }
                    )

                    AppScreen.APPS -> AppsDrawerScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onLaunchApp = viewModel::onDockAppClicked,
                        onOpenThemes = { viewModel.navigateTo(AppScreen.THEMES) },
                        onOpenCustomize = { viewModel.navigateTo(AppScreen.CUSTOMIZE) },
                        onAddToDock = { app -> viewModel.addExternalAppToDock(app.packageName, app.label) },
                        onAddToShortcuts = { app -> viewModel.addExternalAppToShortcuts(app.packageName, app.label) },
                        onNotify = viewModel::showMessage
                    )
                }
            }

            if (uiState.config.nightDimmer > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = uiState.config.nightDimmer))
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp)
            )

            if (!uiState.showBootSplash && !uiState.showScreensaver) uiState.availableAppUpdate?.let { updateInfo ->
                val busy = uiState.isDownloadingAppUpdate || uiState.isInstallingAppUpdate
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        if (!updateInfo.mandatory && !busy) {
                            viewModel.dismissAppUpdateDialog()
                        }
                    },
                    title = {
                        androidx.compose.material3.Text("Yeni Sürüm Hazır (v${updateInfo.versionName})")
                    },
                    text = {
                        androidx.compose.foundation.layout.Column(
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.Text(updateInfo.notes)
                            if (uiState.isDownloadingAppUpdate) {
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { (uiState.appUpdateProgress / 100f).coerceIn(0f, 1f) }
                                )
                                androidx.compose.material3.Text("İndiriliyor... %${uiState.appUpdateProgress}")
                            } else if (uiState.isInstallingAppUpdate) {
                                androidx.compose.material3.LinearProgressIndicator()
                                androidx.compose.material3.Text("Uygulama içinde kuruluyor...")
                            }
                        }
                    },
                    dismissButton = if (!updateInfo.mandatory && !busy) {
                        {
                            androidx.compose.material3.TextButton(onClick = viewModel::dismissAppUpdateDialog) {
                                androidx.compose.material3.Text("Daha Sonra")
                            }
                        }
                    } else null,
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = { viewModel.downloadAndInstallAppUpdate(updateInfo) },
                            enabled = !busy
                        ) {
                            androidx.compose.material3.Text(
                                when {
                                    uiState.isDownloadingAppUpdate -> "İndiriliyor..."
                                    uiState.isInstallingAppUpdate -> "Kuruluyor..."
                                    else -> "İndir ve Kur"
                                }
                            )
                        }
                    }
                )
            }

            if (!uiState.showBootSplash && !uiState.showScreensaver && uiState.showDefaultLauncherPrompt && uiState.availableAppUpdate == null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = viewModel::dismissDefaultLauncherPrompt,
                    title = {
                        androidx.compose.material3.Text("Varsayılan Ana Ekran Yap")
                    },
                    text = {
                        androidx.compose.material3.Text(
                            "AKCA CAR cihaz açılışında ve Ana Ekran tuşuna bastığınızda otomatik açılsın mı?"
                        )
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = viewModel::dismissDefaultLauncherPrompt) {
                            androidx.compose.material3.Text("Şimdi Değil")
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = {
                                viewModel.dismissDefaultLauncherPrompt()
                                requestDefaultLauncher()
                            }
                        ) {
                            androidx.compose.material3.Text("Varsayılan Yap")
                        }
                    }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.showScreensaver && !uiState.showBootSplash,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut()
            ) {
                ScreensaverOverlay(
                    config = uiState.config,
                    gpsTelemetry = uiState.gpsTelemetry,
                    currentTimeMillis = uiState.currentTimeMillis,
                    nowPlaying = uiState.nowPlaying,
                    onWake = {
                        onRecordInteraction()
                        viewModel.dismissScreensaver()
                    }
                )
            }

            if (forceShowGuide || shouldAutoShowGuide) {
                val closeGuide: (Boolean) -> Unit = { dontShowAgain ->
                    if (dontShowAgain) {
                        viewModel.mutateConfig {
                            it.copy(guideDismissedVersion = AppGuideCatalog.CURRENT_GUIDE_VERSION)
                        }
                    }
                    guideDismissedThisSession = true
                    forceShowGuide = false
                }
                AppGuideDialog(
                    initialFilterNewOnly = !forceShowGuide && uiState.config.guideDismissedVersion > 0,
                    onClose = closeGuide,
                    onNavigateTarget = { target, dontShowAgain ->
                        closeGuide(dontShowAgain)
                        when (target) {
                            GuideTarget.THEMES -> viewModel.navigateTo(AppScreen.THEMES)
                            GuideTarget.MEDIA -> viewModel.navigateTo(AppScreen.MEDIA)
                            GuideTarget.SETTINGS_SPEED -> viewModel.openCustomizeAt(com.example.model.CustomizeTab.SPEED_SAFETY)
                            GuideTarget.SETTINGS_VEHICLE -> viewModel.openCustomizeAt(com.example.model.CustomizeTab.VEHICLE_OBD)
                            GuideTarget.SETTINGS_MEDIA -> viewModel.openCustomizeAt(com.example.model.CustomizeTab.MEDIA_NAV)
                            GuideTarget.SETTINGS_LAYOUT -> viewModel.openCustomizeAt(com.example.model.CustomizeTab.LAYOUT)
                            GuideTarget.NONE -> Unit
                        }
                    }
                )
            }
                }
            }
        }
    }
}
