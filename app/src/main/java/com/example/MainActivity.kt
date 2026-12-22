package com.example

import android.Manifest
import android.os.Bundle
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppScreen
import com.example.ui.screens.AppsDrawerScreen
import com.example.ui.screens.CockpitWallpaperBackground
import com.example.ui.screens.CustomizerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InThemeBrowserScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.NavCompassScreen
import com.example.ui.screens.PhoneDialerScreen
import com.example.ui.screens.QuickMessagesScreen
import com.example.ui.screens.ThemesGalleryScreen
import com.example.ui.theme.AkcaCarTheme
import com.example.viewmodel.CockpitViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CockpitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AkcaCarRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun AkcaCarRoot(viewModel: CockpitViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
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

    BackHandler(enabled = uiState.currentScreen != AppScreen.DASHBOARD || uiState.isEditMode) {
        viewModel.navigateBack()
    }

    AkcaCarTheme(config = uiState.config) {
        CockpitWallpaperBackground(config = uiState.config) {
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
                        }
                    )

                    AppScreen.NAV -> NavCompassScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onRequestGps = requestGps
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
                        onVolumeSlider = viewModel::setVolumeFraction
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
                        initialUrl = uiState.browserInitialUrl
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
                        onRequestGps = requestGps,
                        onDisableGps = { viewModel.setGpsSpeedEnabled(false) },
                        onVolumeSlider = viewModel::setVolumeFraction,
                        onCheckUpdates = { viewModel.checkCatalogUpdates(silent = false) },
                        onResetAll = viewModel::resetConfig
                    )

                    AppScreen.APPS -> AppsDrawerScreen(
                        uiState = uiState,
                        onBack = viewModel::navigateBack,
                        onLaunchApp = viewModel::onDockAppClicked,
                        onOpenThemes = { viewModel.navigateTo(AppScreen.THEMES) },
                        onOpenCustomize = { viewModel.navigateTo(AppScreen.CUSTOMIZE) }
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
        }
    }
}
