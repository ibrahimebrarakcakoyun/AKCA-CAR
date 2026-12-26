package com.example.viewmodel

import android.app.Application
import android.location.Location
import android.os.SystemClock
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDownloadResult
import com.example.data.AppSelfUpdater
import com.example.data.AppUpdateCheckResult
import com.example.data.AppUpdateInfo
import com.example.data.CatalogSyncMeta
import com.example.data.CatalogUpdateResult
import com.example.data.CockpitPreferencesRepository
import com.example.data.RemoteCatalogUpdater
import com.example.data.UpdateInstallEvent
import com.example.data.UpdateInstallReceiver
import com.example.model.AppScreen
import com.example.model.BuiltInCatalog
import com.example.model.CockpitConfig
import com.example.model.CustomizeTab
import com.example.model.DockAppId
import com.example.model.DockSlotConfig
import com.example.model.GpsTelemetry
import com.example.model.PresetShareCodec
import com.example.model.ThemePreset
import com.example.model.WidgetId
import com.example.system.DefaultLauncherHelper
import com.example.system.GpsSpeedTracker
import com.example.system.LocalAudioPlayer
import com.example.system.LocalTrack
import com.example.system.launchAppByPackage
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import com.example.system.MediaControlAction
import com.example.system.MediaControllerHelper
import com.example.system.MediaNotificationListener
import com.example.system.NowPlayingInfo
import com.example.system.ObdBluetoothManager
import com.example.system.ObdDeviceOption
import com.example.system.ObdTelemetry
import com.example.system.RoadSpeedLimitInfo
import com.example.system.RoadSpeedLimitService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class CockpitUiState(
    val config: CockpitConfig = CockpitConfig(),
    val remotePresets: List<ThemePreset> = emptyList(),
    val syncMeta: CatalogSyncMeta = CatalogSyncMeta(),
    val isCheckingUpdates: Boolean = false,
    val updateStatusMessage: String = "Sürüm v1.0.0 • Hazır",
    val currentScreen: AppScreen = AppScreen.DASHBOARD,
    val screenBackStack: List<AppScreen> = emptyList(),
    val customizeTab: CustomizeTab = CustomizeTab.TEMALAR,
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val gpsTelemetry: GpsTelemetry = GpsTelemetry(),
    val tripStartElapsedMs: Long = SystemClock.elapsedRealtime(),
    val tripDistanceMeters: Double = 0.0,
    val maxSpeedKmh: Float = 0f,
    val volumeFraction: Float = 0.5f,
    val isMediaPlaying: Boolean = false,
    val nowPlaying: NowPlayingInfo = NowPlayingInfo(),
    val hasMediaListenerAccess: Boolean = false,
    val playlist: List<LocalTrack> = emptyList(),
    val currentTrackIndex: Int = -1,
    val mediaPositionMs: Int = 0,
    val mediaDurationMs: Int = 0,
    val recentNumbers: List<String> = emptyList(),
    val quickNotes: List<String> = BuiltInCatalog.defaultQuickNotes,
    val isFocusMode: Boolean = false,
    val isEditMode: Boolean = false,
    val browserInitialUrl: String? = null,
    val isCheckingAppUpdate: Boolean = false,
    val isDownloadingAppUpdate: Boolean = false,
    val isInstallingAppUpdate: Boolean = false,
    val appUpdateProgress: Int = 0,
    val appUpdateStatusText: String = "Sürüm v${BuildConfig.VERSION_NAME} • Hazır",
    val availableAppUpdate: AppUpdateInfo? = null,
    val isDefaultLauncher: Boolean = true,
    val showDefaultLauncherPrompt: Boolean = false,
    val showBootSplash: Boolean = false,
    val isConfigLoaded: Boolean = false,
    val showScreensaver: Boolean = false,
    val obdTelemetry: ObdTelemetry = ObdTelemetry(),
    val roadSpeedLimit: RoadSpeedLimitInfo = RoadSpeedLimitInfo(50, "GPS BEKLENİYOR", false),
    val snackbarMessage: String? = null
) {
    val allPresets: List<ThemePreset>
        get() = BuiltInCatalog.presets + remotePresets
}

class CockpitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CockpitPreferencesRepository(application)
    private val catalogUpdater = RemoteCatalogUpdater()
    private val appUpdater = AppSelfUpdater(application)
    private val gpsTracker = GpsSpeedTracker(application)
    private val mediaHelper = MediaControllerHelper(application)
    private val localPlayer = LocalAudioPlayer(application)
    private val obdManager = ObdBluetoothManager(application, viewModelScope)
    private var localNowPlaying: NowPlayingInfo? = null
    private var externalNowPlaying: NowPlayingInfo = NowPlayingInfo()
    private var lastAppUpdateCheckElapsedMs: Long = 0L
    private var lastTripLat: Double? = null
    private var lastTripLon: Double? = null
    private var lastSpeedWarningElapsedMs: Long = 0L
    private var lastTripSavedElapsedMs: Long = 0L
    private var lastTripSavedDistance: Double = 0.0
    private var lastTripSavedMaxSpeed: Float = 0f

    private companion object {
        const val UPDATE_CHECK_RESUME_INTERVAL_MS = 10L * 60L * 1000L
        const val UPDATE_CHECK_PERIODIC_INTERVAL_MS = 20L * 60L * 1000L
        const val TRIP_SAVE_INTERVAL_MS = 10_000L
        const val TRIP_SAVE_DISTANCE_DELTA_M = 20.0
    }

    private val _uiState = MutableStateFlow(
        CockpitUiState(
            volumeFraction = mediaHelper.getVolumeFraction(),
            isMediaPlaying = mediaHelper.isMusicActive(),
            hasMediaListenerAccess = MediaNotificationListener.isNotificationAccessEnabled(application)
        )
    )
    val uiState: StateFlow<CockpitUiState> = _uiState.asStateFlow()

    init {
        RoadSpeedLimitService.initPersistentCache(application)
        localPlayer.setOnCompletionListener {
            playNextLocalOrSystem()
        }

        // Instant synchronous restore from redundant power-loss-safe mirrors so cold boot
        // never flashes default theme or resets settings to zero after a reboot.
        val instantSnap = repository.loadSnapshotSync()
        lastTripSavedDistance = instantSnap.tripStats.distanceMeters
        lastTripSavedMaxSpeed = instantSnap.tripStats.maxSpeedKmh
        val isDefaultInstant = DefaultLauncherHelper.isDefaultLauncher(application)
        val (netUpInstant, netTypeInstant) = RoadSpeedLimitService.detectNetworkInfo(application)
        _uiState.update {
            it.copy(
                config = instantSnap.config,
                remotePresets = instantSnap.remotePresets,
                syncMeta = instantSnap.syncMeta,
                recentNumbers = instantSnap.recentNumbers,
                quickNotes = instantSnap.quickNotes,
                tripDistanceMeters = instantSnap.tripStats.distanceMeters,
                maxSpeedKmh = instantSnap.tripStats.maxSpeedKmh,
                playlist = instantSnap.playlist,
                isDefaultLauncher = isDefaultInstant,
                showDefaultLauncherPrompt = !isDefaultInstant,
                showBootSplash = instantSnap.config.bootSplashEnabled,
                isConfigLoaded = true,
                updateStatusMessage = "Sürüm v${instantSnap.syncMeta.version} • Yerel ve güncel",
                roadSpeedLimit = RoadSpeedLimitInfo(
                    limitKmh = instantSnap.config.speedLimitFallbackKmh,
                    roadLabel = if (netUpInstant) {
                        defaultRoadLabelForLimit(instantSnap.config.speedLimitFallbackKmh)
                    } else {
                        "OFFLINE"
                    },
                    isFromLiveMap = false,
                    isOfflineFallback = !netUpInstant,
                    connectionType = if (netUpInstant) netTypeInstant else ""
                )
            )
        }
        MediaNotificationListener.setPreferredPackage(application, instantSnap.config.defaultMusicAppPackage)

        viewModelScope.launch {
            val reconciled = withContext(Dispatchers.IO) {
                repository.reconcileAndLoadSnapshot()
            }
            val activeConfig = reconciled.config
            lastTripSavedDistance = reconciled.tripStats.distanceMeters
            lastTripSavedMaxSpeed = reconciled.tripStats.maxSpeedKmh

            _uiState.update {
                it.copy(
                    config = activeConfig,
                    remotePresets = reconciled.remotePresets,
                    syncMeta = reconciled.syncMeta,
                    recentNumbers = reconciled.recentNumbers,
                    quickNotes = reconciled.quickNotes,
                    tripDistanceMeters = maxOf(it.tripDistanceMeters, reconciled.tripStats.distanceMeters),
                    maxSpeedKmh = maxOf(it.maxSpeedKmh, reconciled.tripStats.maxSpeedKmh),
                    playlist = it.playlist.ifEmpty { reconciled.playlist },
                    updateStatusMessage = "Sürüm v${reconciled.syncMeta.version} • Yerel ve güncel"
                )
            }

            if (activeConfig.gpsSpeedEnabled && gpsTracker.hasLocationPermission()) {
                startGpsInternal()
            }
            if (activeConfig.obdAutoConnect && activeConfig.obdDeviceAddress.isNotBlank() && obdManager.hasBluetoothPermission()) {
                obdManager.connect(activeConfig.obdDeviceAddress, activeConfig.obdDeviceName.ifBlank { "OBD-II" })
            }

            MediaNotificationListener.setPreferredPackage(getApplication(), activeConfig.defaultMusicAppPackage)
            refreshMediaAccessAndSession()
            checkCatalogUpdates(silent = true)
            checkAppUpdate(silent = true)
        }

        // Observe live OBD-II Bluetooth telemetry
        viewModelScope.launch {
            obdManager.telemetry.collect { obd ->
                _uiState.update { it.copy(obdTelemetry = obd) }
            }
        }

        // Observe live MediaSession track metadata from active music apps (Spotify, YouTube Music, etc.)
        viewModelScope.launch {
            MediaNotificationListener.nowPlaying.collect { info ->
                externalNowPlaying = info
                syncNowPlayingState()
            }
        }

        // Lightweight foreground media session poll (2s) for car head units where NotificationListener callbacks drop
        viewModelScope.launch {
            while (true) {
                delay(2000L)
                if (_uiState.value.hasMediaListenerAccess) {
                    MediaNotificationListener.refresh(getApplication(), _uiState.value.config.defaultMusicAppPackage)
                }
            }
        }

        // Listen for in-process PackageInstaller session results
        viewModelScope.launch {
            UpdateInstallReceiver.events.collect { event ->
                when (event) {
                    UpdateInstallEvent.PendingUserConfirmation -> {
                        _uiState.update {
                            it.copy(
                                isDownloadingAppUpdate = false,
                                isInstallingAppUpdate = false,
                                appUpdateStatusText = "Kurulum onayı bekleniyor..."
                            )
                        }
                    }
                    UpdateInstallEvent.Succeeded -> {
                        appUpdater.clearCachedUpdate()
                        _uiState.update {
                            it.copy(
                                isDownloadingAppUpdate = false,
                                isInstallingAppUpdate = false,
                                availableAppUpdate = null,
                                appUpdateProgress = 100,
                                appUpdateStatusText = "Güncelleme tamamlandı",
                                snackbarMessage = "AKCA CAR başarıyla güncellendi"
                            )
                        }
                    }
                    is UpdateInstallEvent.Failed -> {
                        _uiState.update {
                            it.copy(
                                isDownloadingAppUpdate = false,
                                isInstallingAppUpdate = false,
                                appUpdateStatusText = event.message,
                                snackbarMessage = event.message
                            )
                        }
                    }
                }
            }
        }

        // Live clock & in-theme media progress ticker
        viewModelScope.launch {
            while (true) {
                val cal = Calendar.getInstance()
                val playingLocal = _uiState.value.currentTrackIndex >= 0 && localPlayer.isPlaying()
                val hasAccess = MediaNotificationListener.isNotificationAccessEnabled(getApplication())
                _uiState.update { state ->
                    val effectivePlaying = if (state.currentTrackIndex >= 0 && state.playlist.isNotEmpty()) {
                        playingLocal
                    } else if (hasAccess && externalNowPlaying.hasTrackInfo) {
                        externalNowPlaying.isPlaying
                    } else {
                        state.isMediaPlaying
                    }
                    state.copy(
                        currentTimeMillis = cal.timeInMillis,
                        volumeFraction = mediaHelper.getVolumeFraction(),
                        hasMediaListenerAccess = hasAccess,
                        isMediaPlaying = effectivePlaying,
                        mediaPositionMs = if (playingLocal) localPlayer.currentPositionMs() else state.mediaPositionMs,
                        mediaDurationMs = if (playingLocal) localPlayer.durationMs() else state.mediaDurationMs
                    )
                }
                delay(1000L)
            }
        }

        // Automatic periodic update scan during normal use
        viewModelScope.launch {
            while (true) {
                delay(UPDATE_CHECK_PERIODIC_INTERVAL_MS)
                if (_uiState.value.availableAppUpdate == null) {
                    checkAppUpdate(silent = true)
                }
            }
        }

        // Pure TIME-BASED speed limit refresh ticker (seconds, NOT meters) so turns & slow crawls update right away
        viewModelScope.launch {
            while (true) {
                val cfg = _uiState.value.config
                val intervalMs = cfg.speedLimitRefreshIntervalSec.coerceIn(2, 15) * 1000L
                delay(intervalMs)
                val state = _uiState.value
                val gps = state.gpsTelemetry
                if (cfg.speedLimitEnabled && gps.hasFix) {
                    val activeBearing = if (gps.speedMps * 3.6f >= 5f) gps.bearingDegrees else null
                    val info = RoadSpeedLimitService.resolveSpeedLimit(
                        context = getApplication(),
                        lat = gps.latitude,
                        lon = gps.longitude,
                        fallbackKmh = cfg.speedLimitFallbackKmh,
                        bearingDegrees = activeBearing,
                        contextMode = cfg.roadContextMode,
                        urbanDividedLimitKmh = cfg.urbanDividedLimitKmh,
                        refreshIntervalSec = cfg.speedLimitRefreshIntervalSec
                    )
                    if (info != null) {
                        _uiState.update { it.copy(roadSpeedLimit = info) }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        gpsTracker.stop()
        obdManager.disconnect()
        localPlayer.release()
        super.onCleared()
    }

    private fun pushScreen(
        state: CockpitUiState,
        target: AppScreen,
        customizeTab: CustomizeTab? = null,
        updateBrowserUrl: Boolean = false,
        browserUrl: String? = null
    ): CockpitUiState {
        val nextTab = customizeTab ?: state.customizeTab
        val nextUrl = if (updateBrowserUrl) browserUrl else state.browserInitialUrl
        if (target == AppScreen.DASHBOARD) {
            return state.copy(
                currentScreen = AppScreen.DASHBOARD,
                screenBackStack = emptyList(),
                customizeTab = nextTab,
                browserInitialUrl = nextUrl,
                isEditMode = false,
                isFocusMode = false
            )
        }
        if (target == state.currentScreen) {
            return state.copy(
                customizeTab = nextTab,
                browserInitialUrl = nextUrl,
                isEditMode = false
            )
        }
        val nextStack = (state.screenBackStack + state.currentScreen)
            .let { if (it.size > 20) it.takeLast(20) else it }
        return state.copy(
            currentScreen = target,
            screenBackStack = nextStack,
            customizeTab = nextTab,
            browserInitialUrl = nextUrl,
            isEditMode = false
        )
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { state -> pushScreen(state, screen) }
    }

    fun navigateBack() {
        _uiState.update { state ->
            when {
                state.showScreensaver -> state.copy(showScreensaver = false)
                state.showBootSplash -> state.copy(showBootSplash = false)
                state.isEditMode -> state.copy(isEditMode = false)
                state.currentScreen == AppScreen.DASHBOARD && state.isFocusMode -> state.copy(isFocusMode = false)
                state.screenBackStack.isNotEmpty() -> {
                    val prev = state.screenBackStack.last()
                    state.copy(
                        currentScreen = prev,
                        screenBackStack = state.screenBackStack.dropLast(1),
                        isEditMode = false
                    )
                }
                state.currentScreen != AppScreen.DASHBOARD -> state.copy(
                    currentScreen = AppScreen.DASHBOARD,
                    screenBackStack = emptyList(),
                    isEditMode = false
                )
                else -> state
            }
        }
    }

    fun selectCustomizeTab(tab: CustomizeTab) {
        _uiState.update { it.copy(customizeTab = tab) }
    }

    fun openCustomizeAt(tab: CustomizeTab) {
        _uiState.update { state ->
            pushScreen(state, AppScreen.CUSTOMIZE, customizeTab = tab)
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    private fun updateConfig(transform: (CockpitConfig) -> CockpitConfig) {
        var prevSnapshot = _uiState.value.config
        var nextSnapshot = prevSnapshot
        _uiState.update { state ->
            prevSnapshot = state.config
            nextSnapshot = transform(state.config)
            state.copy(config = nextSnapshot)
        }
        val prev = prevSnapshot
        val next = nextSnapshot
        if (prev.defaultMusicAppPackage != next.defaultMusicAppPackage) {
            MediaNotificationListener.setPreferredPackage(getApplication(), next.defaultMusicAppPackage)
        }
        if (prev.roadContextMode != next.roadContextMode || prev.urbanDividedLimitKmh != next.urbanDividedLimitKmh) {
            val reevaluated = RoadSpeedLimitService.reevaluateCurrent(next.roadContextMode, next.urbanDividedLimitKmh)
            if (reevaluated != null) {
                _uiState.update { it.copy(roadSpeedLimit = reevaluated) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveConfig(next)
        }
    }

    /**
     * Synchronously commits all critical launcher state (theme, dock, settings, trip odometer,
     * quick notes, recent numbers, and playlist) to durable local mirrors. Called on
     * `onPause()` / `onStop()` so sudden ignition cuts never lose user data.
     */
    fun flushPersistentState() {
        val state = _uiState.value
        if (!state.isConfigLoaded) return
        repository.saveConfigSync(state.config)
        repository.saveTripStatsSync(state.tripDistanceMeters, state.maxSpeedKmh)
        repository.saveRecentNumbersSync(state.recentNumbers)
        repository.saveQuickNotesSync(state.quickNotes)
        repository.savePlaylistSync(state.playlist)
        lastTripSavedDistance = state.tripDistanceMeters
        lastTripSavedMaxSpeed = state.maxSpeedKmh
        lastTripSavedElapsedMs = SystemClock.elapsedRealtime()
    }

    fun onAppResumed() {
        refreshMediaAccessAndSession()
        val now = SystemClock.elapsedRealtime()
        if (
            _uiState.value.isConfigLoaded &&
            _uiState.value.availableAppUpdate == null &&
            now - lastAppUpdateCheckElapsedMs >= UPDATE_CHECK_RESUME_INTERVAL_MS
        ) {
            checkAppUpdate(silent = true)
        }
    }

    private fun refreshMediaAccessAndSession() {
        val app = getApplication<Application>()
        val hasAccess = MediaNotificationListener.isNotificationAccessEnabled(app)
        _uiState.update { it.copy(hasMediaListenerAccess = hasAccess) }
        MediaNotificationListener.refresh(app, _uiState.value.config.defaultMusicAppPackage)
    }

    private fun syncNowPlayingState() {
        val hasAccess = MediaNotificationListener.isNotificationAccessEnabled(getApplication())
        val state = _uiState.value
        val localActive = state.currentTrackIndex >= 0 && state.playlist.isNotEmpty()
        val localPlaying = localActive && localPlayer.isPlaying()
        val extPlaying = hasAccess && externalNowPlaying.isPlaying && externalNowPlaying.hasTrackInfo
        // If YouTube Music / Spotify / BT starts playing, it immediately takes priority over a paused local track!
        val usingLocal = localPlaying || (localActive && !extPlaying && !externalNowPlaying.hasTrackInfo)
        val effective = when {
            usingLocal -> (localNowPlaying ?: NowPlayingInfo(
                hasAccess = hasAccess,
                isLocalSource = true,
                appLabel = "AKCA CAR",
                title = state.playlist.getOrNull(state.currentTrackIndex)?.title.orEmpty(),
                isPlaying = localPlaying,
                durationMs = localPlayer.durationMs().toLong(),
                positionMs = localPlayer.currentPositionMs().toLong()
            ))
            else -> externalNowPlaying.copy(hasAccess = hasAccess)
        }
        _uiState.update {
            it.copy(
                hasMediaListenerAccess = hasAccess,
                nowPlaying = effective,
                isMediaPlaying = if (usingLocal) localPlaying
                else if (hasAccess && externalNowPlaying.hasTrackInfo) externalNowPlaying.isPlaying
                else it.isMediaPlaying
            )
        }
    }

    private fun scheduleMediaRefreshBurst() {
        viewModelScope.launch {
            val pkg = _uiState.value.config.defaultMusicAppPackage
            for (waitMs in listOf(300L, 650L, 950L)) {
                delay(waitMs)
                MediaNotificationListener.refresh(getApplication(), pkg)
            }
        }
    }

    fun listPairedObdDevices(): List<ObdDeviceOption> = obdManager.listPairedDevices()

    fun hasBluetoothPermission(): Boolean = obdManager.hasBluetoothPermission()

    fun connectObd(address: String, name: String) {
        updateConfig { it.copy(obdDeviceAddress = address, obdDeviceName = name) }
        obdManager.connect(address, name)
    }

    fun disconnectObd() {
        obdManager.disconnect()
        showMessage("OBD-II bağlantısı kesildi")
    }

    fun setFixedQuickShortcut(slotIndex: Int, packageName: String, label: String) {
        val idx = slotIndex.coerceIn(0, 3)
        updateConfig { cfg ->
            val current = cfg.fixedQuickShortcuts.toMutableList()
            while (current.size < 4) {
                current.add(DockSlotConfig(id = "fixed_empty_${current.size}", customLabel = ""))
            }
            current[idx] = DockSlotConfig.forExternalApp(packageName, label)
            cfg.copy(fixedQuickShortcuts = current.take(4))
        }
        showMessage("$label sabit kısayola eklendi")
    }

    fun clearFixedQuickShortcut(slotIndex: Int) {
        val idx = slotIndex.coerceIn(0, 3)
        updateConfig { cfg ->
            val current = cfg.fixedQuickShortcuts.toMutableList()
            while (current.size < 4) {
                current.add(DockSlotConfig(id = "fixed_empty_${current.size}", customLabel = ""))
            }
            current[idx] = DockSlotConfig(id = "fixed_empty_$idx", customLabel = "")
            cfg.copy(fixedQuickShortcuts = current.take(4))
        }
    }

    private fun defaultRoadLabelForLimit(limit: Int): String = when {
        limit >= 120 -> "OTOYOL"
        limit >= 100 -> "BÖLÜNMÜŞ YOL"
        limit >= 80 -> "DEVLET YOLU"
        limit >= 65 -> "BAĞLANTI YOLU"
        else -> "ŞEHİR İÇİ"
    }

    fun toggleFocusMode() {
        _uiState.update { state ->
            val next = !state.isFocusMode
            state.copy(
                isFocusMode = next,
                isEditMode = false,
                snackbarMessage = if (next) "Sürüş odak modu açık" else "Tam kokpit görünümü"
            )
        }
    }

    fun toggleEditMode() {
        _uiState.update { state ->
            val next = !state.isEditMode
            state.copy(
                isEditMode = next,
                isFocusMode = false,
                snackbarMessage = if (next) "Düzenleme modu açık: kartları taşıyın, değiştirin veya ekleyin" else "Düzen kaydedildi"
            )
        }
    }

    fun cycleTheme() {
        val state = _uiState.value
        val presets = state.allPresets
        if (presets.size <= 1) return
        val curIdx = presets.indexOfFirst { it.id == state.config.activePresetId }
        val nextPreset = presets[(curIdx + 1) % presets.size]
        applyPreset(nextPreset)
    }

    fun applyPreset(preset: ThemePreset) {
        updateConfig { it.applyPreset(preset) }
        showMessage("${preset.name} teması uygulandı")
    }

    fun updateCustomColors(
        primaryHex: Long? = null,
        secondaryHex: Long? = null,
        bgHex: Long? = null,
        surfaceHex: Long? = null,
        isLight: Boolean? = null
    ) {
        updateConfig { cfg ->
            cfg.copy(
                useCustomColors = true,
                customPrimaryHex = primaryHex ?: cfg.customPrimaryHex,
                customSecondaryHex = secondaryHex ?: cfg.customSecondaryHex,
                customBgHex = bgHex ?: cfg.customBgHex,
                customSurfaceHex = surfaceHex ?: cfg.customSurfaceHex,
                isLightTheme = isLight ?: cfg.isLightTheme
            )
        }
    }

    fun updateAccent(primaryHex: Long) {
        updateConfig { cfg ->
            cfg.copy(
                useCustomColors = true,
                customPrimaryHex = primaryHex
            )
        }
    }

    fun selectWallpaper(wallpaperId: String) {
        updateConfig {
            it.copy(
                wallpaperId = wallpaperId,
                customWallpaperUri = null
            )
        }
    }

    fun setCustomWallpaperUri(uri: String) {
        updateConfig {
            it.copy(
                wallpaperId = BuiltInCatalog.WALLPAPER_CUSTOM,
                customWallpaperUri = uri
            )
        }
        showMessage("Özel duvar kağıdı uygulandı")
    }

    fun mutateConfig(transform: (CockpitConfig) -> CockpitConfig) {
        updateConfig(transform)
    }

    fun toggleWidget(widget: WidgetId) {
        updateConfig { cfg ->
            val nextSet = cfg.enabledWidgets.toMutableSet()
            if (widget in nextSet) {
                if (nextSet.size > 1) {
                    nextSet.remove(widget)
                } else {
                    showMessage("En az bir widget açık kalmalıdır")
                }
            } else {
                nextSet.add(widget)
            }
            cfg.copy(enabledWidgets = nextSet)
        }
    }

    fun addWidget(widget: WidgetId) {
        updateConfig { cfg ->
            val nextOrder = cfg.widgetOrder.toMutableList().apply {
                if (widget !in this) add(widget)
            }
            cfg.copy(
                widgetOrder = nextOrder,
                enabledWidgets = cfg.enabledWidgets + widget
            )
        }
        showMessage("${widget.label} eklendi")
    }

    fun removeWidget(widget: WidgetId) {
        updateConfig { cfg ->
            if (cfg.enabledWidgets.size <= 1) {
                showMessage("En az bir widget açık kalmalıdır")
                cfg
            } else {
                cfg.copy(enabledWidgets = cfg.enabledWidgets - widget)
            }
        }
    }

    fun replaceWidget(oldWidget: WidgetId, newWidget: WidgetId) {
        if (oldWidget == newWidget) return
        updateConfig { cfg ->
            val order = cfg.widgetOrder.toMutableList()
            val oldIdx = order.indexOf(oldWidget)
            val newIdx = order.indexOf(newWidget)
            if (oldIdx != -1 && newIdx != -1) {
                order[oldIdx] = newWidget
                order[newIdx] = oldWidget
            } else if (oldIdx != -1) {
                order[oldIdx] = newWidget
            } else {
                order.add(newWidget)
            }
            val nextEnabled = (cfg.enabledWidgets - oldWidget) + newWidget
            cfg.copy(widgetOrder = order, enabledWidgets = nextEnabled)
        }
        showMessage("${oldWidget.label} → ${newWidget.label}")
    }

    fun moveWidget(widget: WidgetId, direction: Int) {
        updateConfig { cfg ->
            val list = cfg.widgetOrder.toMutableList()
            val idx = list.indexOf(widget)
            val target = idx + direction
            if (idx != -1 && target in list.indices) {
                val temp = list[idx]
                list[idx] = list[target]
                list[target] = temp
            }
            cfg.copy(widgetOrder = list)
        }
    }

    fun moveVisibleWidget(widget: WidgetId, direction: Int) {
        updateConfig { cfg ->
            val order = cfg.widgetOrder.toMutableList()
            val visible = order.filter { it in cfg.enabledWidgets }
            val vIdx = visible.indexOf(widget)
            val targetVisibleIdx = vIdx + direction
            if (vIdx == -1 || targetVisibleIdx !in visible.indices) return@updateConfig cfg
            val swapWith = visible[targetVisibleIdx]
            val idxA = order.indexOf(widget)
            val idxB = order.indexOf(swapWith)
            if (idxA != -1 && idxB != -1) {
                order[idxA] = swapWith
                order[idxB] = widget
            }
            cfg.copy(widgetOrder = order)
        }
    }

    fun toggleShortcutApp(app: DockAppId) {
        updateConfig { cfg ->
            val list = cfg.effectiveShortcutItems.toMutableList()
            val existingIdx = list.indexOfFirst { !it.isExternalApp && it.builtInApp == app }
            if (existingIdx >= 0) {
                if (list.size > 1) {
                    list.removeAt(existingIdx)
                } else {
                    showMessage("Kısayol kartında en fazla 4, en az 1 düğme olabilir")
                }
            } else if (list.size < 4) {
                list.add(DockSlotConfig.forBuiltIn(app))
            } else {
                showMessage("Kısayol kartında en fazla 4 düğme olabilir")
            }
            cfg.copy(
                shortcutItems = list,
                shortcutApps = list.mapNotNull { it.builtInApp }
            )
        }
    }

    fun moveShortcutApp(app: DockAppId, direction: Int) {
        moveShortcutSlot("builtin:${app.name}", direction)
    }

    fun addExternalAppToShortcuts(packageName: String, label: String) {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isEmpty()) return
        var statusMsg: String? = null
        updateConfig { cfg ->
            val list = cfg.effectiveShortcutItems.toMutableList()
            if (list.any { it.appPackageName == cleanPkg }) {
                statusMsg = "$label zaten hızlı kısayollarda ekli"
                return@updateConfig cfg
            }
            if (list.size >= 4) {
                statusMsg = "Kısayol kartında en fazla 4 öğe olabilir. Önce birini kaldırın."
                return@updateConfig cfg
            }
            list.add(DockSlotConfig.forExternalApp(cleanPkg, label))
            statusMsg = "$label hızlı kısayollara eklendi"
            cfg.copy(
                shortcutItems = list,
                shortcutApps = list.mapNotNull { it.builtInApp }
            )
        }
        statusMsg?.let(::showMessage)
    }

    fun removeShortcutSlot(slotId: String) {
        updateConfig { cfg ->
            val list = cfg.effectiveShortcutItems
            if (list.size <= 1) {
                showMessage("Kısayol kartında en az 1 düğme kalmalıdır")
                cfg
            } else {
                val next = list.filterNot { it.id == slotId }
                cfg.copy(
                    shortcutItems = next,
                    shortcutApps = next.mapNotNull { it.builtInApp }
                )
            }
        }
    }

    fun moveShortcutSlot(slotId: String, direction: Int) {
        updateConfig { cfg ->
            val list = cfg.effectiveShortcutItems.toMutableList()
            val idx = list.indexOfFirst { it.id == slotId }
            val target = idx + direction
            if (idx != -1 && target in list.indices) {
                val temp = list[idx]
                list[idx] = list[target]
                list[target] = temp
            }
            cfg.copy(
                shortcutItems = list,
                shortcutApps = list.mapNotNull { it.builtInApp }
            )
        }
    }

    fun addExternalAppToDock(packageName: String, label: String) {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isEmpty()) return
        var statusMsg: String? = null
        updateConfig { cfg ->
            if (cfg.dockItems.any { it.appPackageName == cleanPkg }) {
                statusMsg = "$label zaten alt çubukta ekli"
                return@updateConfig cfg
            }
            val next = cfg.dockItems + DockSlotConfig.forExternalApp(cleanPkg, label)
            statusMsg = "$label alt çubuğa eklendi"
            cfg.copy(
                dockItems = next,
                dockApps = next.mapNotNull { it.builtInApp }.ifEmpty { cfg.dockApps }
            )
        }
        statusMsg?.let(::showMessage)
    }

    fun toggleDockApp(app: DockAppId) {
        updateConfig { cfg ->
            val list = cfg.dockApps.toMutableList()
            if (app in list) {
                if (list.size > 2) list.remove(app)
            } else if (list.size < 8) {
                list.add(app)
            }
            cfg.copy(dockApps = list)
        }
    }

    fun moveDockApp(app: DockAppId, direction: Int) {
        updateConfig { cfg ->
            val list = cfg.dockApps.toMutableList()
            val idx = list.indexOf(app)
            val target = idx + direction
            if (idx != -1 && target in list.indices) {
                val temp = list[idx]
                list[idx] = list[target]
                list[target] = temp
            }
            cfg.copy(dockApps = list)
        }
    }

    fun addBuiltInDockSlot(app: DockAppId) {
        updateConfig { cfg ->
            if (cfg.dockItems.any { it.builtInApp == app }) return@updateConfig cfg
            val next = cfg.dockItems + DockSlotConfig.forBuiltIn(app)
            cfg.copy(
                dockItems = next,
                dockApps = next.mapNotNull { it.builtInApp }.ifEmpty { cfg.dockApps }
            )
        }
        showMessage("${app.label} alt çubuğa eklendi")
    }

    fun saveDockSlot(slot: DockSlotConfig) {
        var added = false
        updateConfig { cfg ->
            val idx = cfg.dockItems.indexOfFirst { it.id == slot.id }
            val next = if (idx >= 0) {
                cfg.dockItems.toMutableList().apply { this[idx] = slot }
            } else {
                added = true
                cfg.dockItems + slot
            }
            cfg.copy(
                dockItems = next,
                dockApps = next.mapNotNull { it.builtInApp }.ifEmpty { cfg.dockApps }
            )
        }
        showMessage(if (added) "${slot.effectiveLabel} alt çubuğa eklendi" else "${slot.effectiveLabel} güncellendi")
    }

    fun removeDockSlot(slotId: String) {
        updateConfig { cfg ->
            if (cfg.dockItems.size <= 1) {
                showMessage("Alt çubukta en az bir simge kalmalıdır")
                cfg
            } else {
                val next = cfg.dockItems.filterNot { it.id == slotId }
                cfg.copy(
                    dockItems = next,
                    dockApps = next.mapNotNull { it.builtInApp }.ifEmpty { cfg.dockApps }
                )
            }
        }
    }

    fun moveDockSlot(slotId: String, direction: Int) {
        updateConfig { cfg ->
            val list = cfg.dockItems.toMutableList()
            val idx = list.indexOfFirst { it.id == slotId }
            val target = idx + direction
            if (idx != -1 && target in list.indices) {
                val temp = list[idx]
                list[idx] = list[target]
                list[target] = temp
            }
            cfg.copy(
                dockItems = list,
                dockApps = list.mapNotNull { it.builtInApp }.ifEmpty { cfg.dockApps }
            )
        }
    }

    fun resetDockToDefault() {
        updateConfig { cfg ->
            val defaults = DockSlotConfig.defaultList()
            cfg.copy(
                dockItems = defaults,
                dockApps = defaults.mapNotNull { it.builtInApp },
                dockIconSizeDp = 48
            )
        }
        showMessage("Alt çubuk varsayılana sıfırlandı")
    }

    fun onDockSlotClicked(slot: DockSlotConfig) {
        if (slot.isExternalApp) {
            val launched = launchAppByPackage(getApplication(), slot.appPackageName)
            if (!launched) {
                showMessage("${slot.effectiveLabel} açılamadı")
            }
            return
        }
        val target = slot.effectiveTargetScreen
        val customUrl = slot.webUrl.trim().takeIf {
            target == AppScreen.BROWSER && it.isNotEmpty()
        }
        _uiState.update { state ->
            pushScreen(
                state = state,
                target = target,
                updateBrowserUrl = target == AppScreen.BROWSER,
                browserUrl = customUrl
            )
        }
    }

    // 100% in-theme navigation — never leaves AKCA CAR to open external apps
    fun onDockAppClicked(app: DockAppId) {
        when (app) {
            DockAppId.HOME -> navigateTo(AppScreen.DASHBOARD)
            DockAppId.MAPS -> navigateTo(AppScreen.NAV)
            DockAppId.MUSIC -> navigateTo(AppScreen.MEDIA)
            DockAppId.PHONE -> navigateTo(AppScreen.PHONE)
            DockAppId.MESSAGES -> navigateTo(AppScreen.MESSAGES)
            DockAppId.BROWSER -> _uiState.update { state ->
                pushScreen(state, AppScreen.BROWSER, updateBrowserUrl = true, browserUrl = null)
            }
            DockAppId.THEMES -> navigateTo(AppScreen.THEMES)
            DockAppId.SETTINGS -> navigateTo(AppScreen.CUSTOMIZE)
            DockAppId.STUDIO -> navigateTo(AppScreen.CUSTOMIZE)
            DockAppId.APPS -> navigateTo(AppScreen.APPS)
        }
    }

    fun openDefaultMapApp() {
        val state = _uiState.value
        val gps = state.gpsTelemetry
        val hasFix = gps.hasFix && !(gps.latitude == 0.0 && gps.longitude == 0.0)
        val ok = com.example.system.launchDefaultMapApp(
            context = getApplication(),
            packageName = state.config.defaultMapAppPackage,
            latitude = if (hasFix) gps.latitude else null,
            longitude = if (hasFix) gps.longitude else null,
            label = "Konumum"
        )
        if (!ok) {
            showMessage("Harita uygulaması açılamadı. Ayarlar → Hız & Tabela'dan seçin.")
        }
    }

    fun saveRecentNumber(number: String) {
        val clean = number.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + _uiState.value.recentNumbers.filter { it != clean }).take(15)
        _uiState.update { it.copy(recentNumbers = next, snackbarMessage = "$clean kaydedildi") }
        viewModelScope.launch {
            repository.saveRecentNumbers(next)
        }
    }

    fun addQuickNote(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + _uiState.value.quickNotes.filter { it != clean }).take(20)
        _uiState.update { it.copy(quickNotes = next, snackbarMessage = "Not eklendi") }
        viewModelScope.launch {
            repository.saveQuickNotes(next)
        }
    }

    fun deleteQuickNote(note: String) {
        val next = _uiState.value.quickNotes.filter { it != note }
        _uiState.update { it.copy(quickNotes = next, snackbarMessage = "Not silindi") }
        viewModelScope.launch {
            repository.saveQuickNotes(next)
        }
    }

    fun addLocalTracks(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        val existing = _uiState.value.playlist
        val startIndex = existing.size
        val merged = existing + tracks
        _uiState.update {
            it.copy(playlist = merged, snackbarMessage = "${tracks.size} ses dosyası eklendi")
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePlaylist(merged)
        }
        if (_uiState.value.currentTrackIndex < 0) {
            selectTrackAt(startIndex)
        }
    }

    fun selectTrackAt(index: Int) {
        val list = _uiState.value.playlist
        if (index !in list.indices) return
        val track = list[index]
        _uiState.update {
            it.copy(
                currentTrackIndex = index,
                mediaPositionMs = 0,
                mediaDurationMs = 0,
                isMediaPlaying = false
            )
        }
        localNowPlaying = NowPlayingInfo(
            hasAccess = _uiState.value.hasMediaListenerAccess,
            isLocalSource = true,
            appLabel = "AKCA CAR",
            title = track.title,
            isPlaying = false
        )
        syncNowPlayingState()
        viewModelScope.launch {
            val extracted = extractLocalTrackMetadata(track)
            if (_uiState.value.currentTrackIndex == index) {
                localNowPlaying = extracted.copy(
                    hasAccess = _uiState.value.hasMediaListenerAccess,
                    isPlaying = localPlayer.isPlaying()
                )
                syncNowPlayingState()
            }
        }
        localPlayer.playUri(
            uriString = track.uriString,
            onPrepared = { dur ->
                localNowPlaying = (localNowPlaying ?: NowPlayingInfo(isLocalSource = true, appLabel = "AKCA CAR", title = track.title))
                    .copy(isPlaying = true, durationMs = dur.toLong(), positionMs = 0L)
                _uiState.update {
                    it.copy(isMediaPlaying = true, mediaDurationMs = dur, mediaPositionMs = 0)
                }
                syncNowPlayingState()
            },
            onError = { msg ->
                localNowPlaying = localNowPlaying?.copy(isPlaying = false)
                _uiState.update { it.copy(isMediaPlaying = false, snackbarMessage = msg) }
                syncNowPlayingState()
            }
        )
    }

    private suspend fun extractLocalTrackMetadata(track: LocalTrack): NowPlayingInfo = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(getApplication<Application>(), track.uriString.toUri())
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()
                ?.takeIf { it.isNotEmpty() } ?: track.title
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()
                .orEmpty()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()
                .orEmpty()
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val artBytes = runCatching { retriever.embeddedPicture }.getOrNull()
            val art = artBytes?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
            NowPlayingInfo(
                isLocalSource = true,
                appLabel = "AKCA CAR",
                title = title,
                artist = artist,
                album = album,
                albumArt = art,
                durationMs = duration.coerceAtLeast(0L)
            )
        } catch (_: Exception) {
            NowPlayingInfo(isLocalSource = true, appLabel = "AKCA CAR", title = track.title)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun seekMediaTo(positionMs: Int) {
        if (_uiState.value.currentTrackIndex >= 0) {
            localPlayer.seekTo(positionMs)
            _uiState.update { it.copy(mediaPositionMs = positionMs) }
        } else {
            MediaNotificationListener.seekExternal(
                getApplication(),
                positionMs.toLong(),
                _uiState.value.config.defaultMusicAppPackage
            )
        }
    }

    fun togglePlayPause() {
        val app = getApplication<Application>()
        val state = _uiState.value
        val localPlaying = state.currentTrackIndex >= 0 && state.playlist.isNotEmpty() && localPlayer.isPlaying()
        val extPlaying = (state.hasMediaListenerAccess && externalNowPlaying.isPlaying) ||
            (!state.hasMediaListenerAccess && state.isMediaPlaying)

        // 1) If local track is actively playing -> pause it
        if (localPlaying) {
            val nowPlaying = localPlayer.togglePlayPause()
            localNowPlaying = localNowPlaying?.copy(isPlaying = nowPlaying)
            _uiState.update { it.copy(isMediaPlaying = nowPlaying) }
            syncNowPlayingState()
            return
        }

        // 2) If an external app is actively playing -> pause that active session
        if (extPlaying) {
            val activePkg = externalNowPlaying.packageName.ifBlank { state.config.defaultMusicAppPackage }
            val handled = MediaNotificationListener.dispatchControl(
                app,
                MediaControlAction.PLAY_PAUSE,
                activePkg,
                strictTargetOnly = false
            )
            if (!handled) {
                mediaHelper.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, activePkg, strictTargetOnly = false)
                _uiState.update { it.copy(isMediaPlaying = false) }
            }
            scheduleMediaRefreshBurst()
            return
        }

        // 3) Nothing is currently playing -> start ONLY from the user's DEFAULT music app!
        val defaultPkg = state.config.defaultMusicAppPackage.trim()
        val defaultLabel = state.config.defaultMusicAppLabel.ifBlank { "Varsayılan müzik uygulaması" }
        if (defaultPkg.isNotEmpty()) {
            val handledBySession = MediaNotificationListener.dispatchControl(
                app,
                MediaControlAction.PLAY_PAUSE,
                defaultPkg,
                strictTargetOnly = true
            )
            val handledByButton = if (!handledBySession) {
                mediaHelper.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, defaultPkg, strictTargetOnly = true)
            } else true

            scheduleMediaRefreshBurst()

            viewModelScope.launch {
                if (!handledByButton) {
                    // Default app has no active session/receiver -> open the app directly and nudge play
                    val launched = launchAppByPackage(app, defaultPkg)
                    if (launched) {
                        showMessage("$defaultLabel açılıyor...")
                        delay(1100L)
                        MediaNotificationListener.refresh(app, defaultPkg)
                        val started = MediaNotificationListener.dispatchControl(
                            app,
                            MediaControlAction.PLAY_PAUSE,
                            defaultPkg,
                            strictTargetOnly = true
                        )
                        if (!started) {
                            mediaHelper.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, defaultPkg, strictTargetOnly = true)
                        }
                        scheduleMediaRefreshBurst()
                    } else {
                        showMessage("$defaultLabel açılamadı")
                    }
                    return@launch
                }

                // Targeted command was dispatched -> verify within 850 ms if playback actually began
                delay(850L)
                MediaNotificationListener.refresh(app, defaultPkg)
                val nowActive = (externalNowPlaying.packageName == defaultPkg && externalNowPlaying.isPlaying) ||
                    mediaHelper.isMusicActive()
                if (!nowActive) {
                    val launched = launchAppByPackage(app, defaultPkg)
                    if (launched) {
                        showMessage("$defaultLabel başlatılıyor...")
                        delay(1100L)
                        MediaNotificationListener.refresh(app, defaultPkg)
                        MediaNotificationListener.dispatchControl(
                            app,
                            MediaControlAction.PLAY_PAUSE,
                            defaultPkg,
                            strictTargetOnly = true
                        )
                        scheduleMediaRefreshBurst()
                    }
                }
            }
        } else if (state.playlist.isNotEmpty()) {
            // No default external app configured: fall back cleanly to the user's own local playlist
            val idx = state.currentTrackIndex.coerceIn(0, state.playlist.lastIndex)
            selectTrackAt(idx)
        } else {
            showMessage("Önce Ayarlar'dan varsayılan müzik uygulamasını seçin")
        }
    }

    private fun playNextLocalOrSystem() {
        val list = _uiState.value.playlist
        val cur = _uiState.value.currentTrackIndex
        if (cur >= 0 && list.isNotEmpty() && localPlayer.isPlaying()) {
            val nextIdx = (cur + 1) % list.size
            selectTrackAt(nextIdx)
        } else {
            val state = _uiState.value
            val isCurrentlyPlaying = (state.hasMediaListenerAccess && externalNowPlaying.isPlaying) ||
                (!state.hasMediaListenerAccess && state.isMediaPlaying)
            val targetPkg = if (isCurrentlyPlaying) {
                externalNowPlaying.packageName.ifBlank { state.config.defaultMusicAppPackage }
            } else {
                state.config.defaultMusicAppPackage.trim()
            }
            if (!isCurrentlyPlaying && targetPkg.isEmpty()) {
                showMessage("Önce varsayılan müzik uygulamasını seçin")
                return
            }
            val strict = !isCurrentlyPlaying && targetPkg.isNotEmpty()
            val handled = MediaNotificationListener.dispatchControl(
                getApplication(),
                MediaControlAction.NEXT,
                targetPkg,
                strictTargetOnly = strict
            )
            if (!handled) {
                val sent = mediaHelper.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, targetPkg, strictTargetOnly = strict)
                if (!sent && strict) {
                    launchAppByPackage(getApplication(), targetPkg)
                    showMessage("${state.config.defaultMusicAppLabel.ifBlank { "Müzik uygulaması" }} açılıyor...")
                }
            }
            scheduleMediaRefreshBurst()
        }
    }

    fun nextTrack() {
        playNextLocalOrSystem()
    }

    fun previousTrack() {
        val list = _uiState.value.playlist
        val cur = _uiState.value.currentTrackIndex
        if (cur >= 0 && list.isNotEmpty() && localPlayer.isPlaying()) {
            val prevIdx = if (cur - 1 < 0) list.lastIndex else cur - 1
            selectTrackAt(prevIdx)
        } else {
            val state = _uiState.value
            val isCurrentlyPlaying = (state.hasMediaListenerAccess && externalNowPlaying.isPlaying) ||
                (!state.hasMediaListenerAccess && state.isMediaPlaying)
            val targetPkg = if (isCurrentlyPlaying) {
                externalNowPlaying.packageName.ifBlank { state.config.defaultMusicAppPackage }
            } else {
                state.config.defaultMusicAppPackage.trim()
            }
            if (!isCurrentlyPlaying && targetPkg.isEmpty()) {
                showMessage("Önce varsayılan müzik uygulamasını seçin")
                return
            }
            val strict = !isCurrentlyPlaying && targetPkg.isNotEmpty()
            val handled = MediaNotificationListener.dispatchControl(
                getApplication(),
                MediaControlAction.PREVIOUS,
                targetPkg,
                strictTargetOnly = strict
            )
            if (!handled) {
                val sent = mediaHelper.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, targetPkg, strictTargetOnly = strict)
                if (!sent && strict) {
                    launchAppByPackage(getApplication(), targetPkg)
                    showMessage("${state.config.defaultMusicAppLabel.ifBlank { "Müzik uygulaması" }} açılıyor...")
                }
            }
            scheduleMediaRefreshBurst()
        }
    }

    fun adjustVolume(delta: Int) {
        val next = mediaHelper.adjustVolume(delta)
        _uiState.update { it.copy(volumeFraction = next) }
    }

    fun setVolumeFraction(fraction: Float) {
        val next = mediaHelper.setVolumeFraction(fraction)
        _uiState.update { it.copy(volumeFraction = next) }
    }

    fun setGpsSpeedEnabled(enabled: Boolean) {
        updateConfig { it.copy(gpsSpeedEnabled = enabled) }
        if (enabled) {
            startGpsInternal()
        } else {
            gpsTracker.stop()
            _uiState.update {
                it.copy(gpsTelemetry = GpsTelemetry(hasPermission = gpsTracker.hasLocationPermission(), statusText = "GPS Kapalı"))
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            updateConfig { it.copy(gpsSpeedEnabled = true) }
            startGpsInternal()
            showMessage("Canlı GPS hız ölçümü aktif")
        } else {
            updateConfig { it.copy(gpsSpeedEnabled = false) }
            _uiState.update {
                it.copy(
                    gpsTelemetry = GpsTelemetry(hasPermission = false, statusText = "Konum İzni Verilmedi"),
                    snackbarMessage = "Canlı hız için konum izni gerekli"
                )
            }
        }
    }

    private fun startGpsInternal() {
        val distResult = FloatArray(1)
        gpsTracker.start { telemetry ->
            var addedDist = 0.0
            if (telemetry.hasFix) {
                val prevLat = lastTripLat
                val prevLon = lastTripLon
                if (prevLat != null && prevLon != null) {
                    Location.distanceBetween(prevLat, prevLon, telemetry.latitude, telemetry.longitude, distResult)
                    val delta = distResult[0]
                    if (delta in 3f..300f) {
                        addedDist = delta.toDouble()
                    }
                }
                lastTripLat = telemetry.latitude
                lastTripLon = telemetry.longitude
            }
            val currentKmhRaw = if (telemetry.hasFix) telemetry.speedMps * 3.6f else 0f
            val cfg = _uiState.value.config
            val currentKmh = cfg.applySpeedOffset(currentKmhRaw)
            _uiState.update { state ->
                state.copy(
                    gpsTelemetry = telemetry,
                    tripDistanceMeters = state.tripDistanceMeters + addedDist,
                    maxSpeedKmh = maxOf(state.maxSpeedKmh, currentKmh)
                )
            }
            if (telemetry.hasFix && cfg.speedLimitEnabled) {
                val activeBearing = if (currentKmhRaw >= 5f) telemetry.bearingDegrees else null
                viewModelScope.launch {
                    val info = RoadSpeedLimitService.resolveSpeedLimit(
                        context = getApplication(),
                        lat = telemetry.latitude,
                        lon = telemetry.longitude,
                        fallbackKmh = cfg.speedLimitFallbackKmh,
                        bearingDegrees = activeBearing,
                        contextMode = cfg.roadContextMode,
                        urbanDividedLimitKmh = cfg.urbanDividedLimitKmh,
                        refreshIntervalSec = cfg.speedLimitRefreshIntervalSec
                    )
                    if (info != null) {
                        _uiState.update { it.copy(roadSpeedLimit = info) }
                    }
                }
            }
            val updatedTrip = _uiState.value
            val nowTripMs = SystemClock.elapsedRealtime()
            val tripDelta = updatedTrip.tripDistanceMeters - lastTripSavedDistance
            val newMax = updatedTrip.maxSpeedKmh > lastTripSavedMaxSpeed + 0.5f
            if (newMax || tripDelta >= TRIP_SAVE_DISTANCE_DELTA_M || (nowTripMs - lastTripSavedElapsedMs >= TRIP_SAVE_INTERVAL_MS && tripDelta > 0.0)) {
                lastTripSavedElapsedMs = nowTripMs
                lastTripSavedDistance = updatedTrip.tripDistanceMeters
                lastTripSavedMaxSpeed = updatedTrip.maxSpeedKmh
                val distSnap = updatedTrip.tripDistanceMeters
                val maxSnap = updatedTrip.maxSpeedKmh
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveTripStats(distSnap, maxSnap)
                }
            }
            // Loud, clear automotive overspeed chime (rate-limited every 7s)
            val hasSpeedAlertSource = telemetry.hasFix || cfg.previewSpeedMode || _uiState.value.obdTelemetry.isConnected
            if (cfg.speedLimitEnabled && cfg.speedLimitSoundAlert && hasSpeedAlertSource) {
                val limit = _uiState.value.roadSpeedLimit.limitKmh.takeIf { it > 0 } ?: cfg.speedLimitFallbackKmh
                val nowMs = SystemClock.elapsedRealtime()
                if (currentKmh > limit + cfg.speedLimitToleranceKmh && nowMs - lastSpeedWarningElapsedMs > 7000L) {
                    lastSpeedWarningElapsedMs = nowMs
                    com.example.system.OverspeedAlertAudio.play(getApplication())
                }
            }
        }
    }

    fun resetTripStats() {
        lastTripLat = null
        lastTripLon = null
        lastTripSavedDistance = 0.0
        lastTripSavedMaxSpeed = 0f
        lastTripSavedElapsedMs = SystemClock.elapsedRealtime()
        _uiState.update {
            it.copy(
                tripStartElapsedMs = SystemClock.elapsedRealtime(),
                tripDistanceMeters = 0.0,
                maxSpeedKmh = 0f,
                snackbarMessage = "Yolculuk verileri sıfırlandı"
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveTripStats(0.0, 0f)
        }
    }

    fun exportPresetCode(): String = PresetShareCodec.encode(_uiState.value.config)

    fun importPresetCode(rawCode: String): Boolean {
        val decoded = PresetShareCodec.decode(rawCode) ?: run {
            showMessage("Geçersiz tema kodu")
            return false
        }
        updateConfig { decoded }
        showMessage("Tema kodu başarıyla yüklendi")
        return true
    }

    fun resetConfig() {
        _uiState.update { it.copy(config = CockpitConfig(), isEditMode = false, snackbarMessage = "Varsayılan ayarlara dönüldü") }
        viewModelScope.launch {
            repository.resetAllConfig()
        }
    }

    fun checkCatalogUpdates(silent: Boolean = false) {
        if (_uiState.value.isCheckingUpdates) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdates = true,
                    updateStatusMessage = if (silent) it.updateStatusMessage else "Güncelleme kontrol ediliyor..."
                )
            }

            val currentVersion = _uiState.value.syncMeta.version
            when (val result = catalogUpdater.checkForUpdates(currentVersion)) {
                is CatalogUpdateResult.Updated -> {
                    repository.saveRemoteCatalog(result.version, result.presets)
                    val merged = result.presets.ifEmpty { _uiState.value.remotePresets }
                    val msg = if (result.presets.isNotEmpty()) {
                        "${result.presets.size} yeni tema paketi güncellendi (v${result.version})"
                    } else {
                        "Tema kataloğu v${result.version} sürümüne güncellendi"
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            remotePresets = merged,
                            syncMeta = CatalogSyncMeta(
                                version = result.version,
                                lastCheckedMillis = System.currentTimeMillis(),
                                remotePresetCount = merged.size
                            ),
                            updateStatusMessage = "Sürüm v${result.version} • Güncel",
                            snackbarMessage = if (silent && result.presets.isEmpty()) it.snackbarMessage else msg
                        )
                    }
                }
                is CatalogUpdateResult.UpToDate -> {
                    repository.touchLastChecked()
                    val msg = "Tüm temalar güncel (v${result.version})"
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            syncMeta = it.syncMeta.copy(lastCheckedMillis = System.currentTimeMillis()),
                            updateStatusMessage = msg,
                            snackbarMessage = if (silent) it.snackbarMessage else msg
                        )
                    }
                }
                CatalogUpdateResult.LocalOnly -> {
                    val msg = "Sürüm v$currentVersion • Yerel paket güncel"
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateStatusMessage = msg,
                            snackbarMessage = if (silent) it.snackbarMessage else msg
                        )
                    }
                }
                is CatalogUpdateResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateStatusMessage = "Sürüm v$currentVersion • Çevrimdışı",
                            snackbarMessage = if (silent) it.snackbarMessage else result.message
                        )
                    }
                }
            }
        }
    }

    fun dismissDefaultLauncherPrompt() {
        _uiState.update { it.copy(showDefaultLauncherPrompt = false) }
    }

    fun dismissBootSplash() {
        _uiState.update { it.copy(showBootSplash = false) }
    }

    fun previewBootSplash() {
        _uiState.update { it.copy(showBootSplash = true, showScreensaver = false) }
    }

    fun showScreensaverNow() {
        _uiState.update {
            if (it.showBootSplash) it else it.copy(showScreensaver = true)
        }
    }

    fun dismissScreensaver() {
        _uiState.update { it.copy(showScreensaver = false) }
    }

    fun refreshDefaultLauncherStatus(showFeedback: Boolean = false) {
        val isDefault = DefaultLauncherHelper.isDefaultLauncher(getApplication())
        _uiState.update {
            it.copy(
                isDefaultLauncher = isDefault,
                showDefaultLauncherPrompt = if (isDefault) false else it.showDefaultLauncherPrompt,
                snackbarMessage = if (showFeedback) {
                    if (isDefault) "AKCA CAR varsayılan ana ekran olarak ayarlandı"
                    else "Varsayılan ana ekran seçimi yapılmadı"
                } else it.snackbarMessage
            )
        }
    }

    fun dismissAppUpdateDialog() {
        _uiState.update { it.copy(availableAppUpdate = null) }
    }

    fun checkAppUpdate(silent: Boolean = false) {
        if (_uiState.value.isCheckingAppUpdate || _uiState.value.isDownloadingAppUpdate || _uiState.value.isInstallingAppUpdate) return
        lastAppUpdateCheckElapsedMs = SystemClock.elapsedRealtime()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingAppUpdate = true,
                    appUpdateStatusText = if (silent) it.appUpdateStatusText else "Güncelleme kontrol ediliyor..."
                )
            }
            when (val result = appUpdater.checkForUpdate()) {
                is AppUpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            isCheckingAppUpdate = false,
                            availableAppUpdate = result.info,
                            appUpdateStatusText = "Yeni sürüm hazır: v${result.info.versionName}",
                            snackbarMessage = "Yeni sürüm mevcut: v${result.info.versionName}"
                        )
                    }
                }
                is AppUpdateCheckResult.UpToDate -> {
                    val msg = "Uygulama güncel (v${result.currentVersionName})"
                    _uiState.update {
                        it.copy(
                            isCheckingAppUpdate = false,
                            availableAppUpdate = null,
                            appUpdateStatusText = msg,
                            snackbarMessage = if (silent) it.snackbarMessage else msg
                        )
                    }
                }
                AppUpdateCheckResult.NotConfigured -> {
                    val msg = "Sürüm v${BuildConfig.VERSION_NAME} • Çevrimdışı mod"
                    _uiState.update {
                        it.copy(
                            isCheckingAppUpdate = false,
                            appUpdateStatusText = msg,
                            snackbarMessage = if (silent) it.snackbarMessage else "Güncelleme sunucusu henüz tanımlanmadı"
                        )
                    }
                }
                is AppUpdateCheckResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isCheckingAppUpdate = false,
                            appUpdateStatusText = result.message,
                            snackbarMessage = if (silent) it.snackbarMessage else result.message
                        )
                    }
                }
            }
        }
    }

    fun downloadAndInstallAppUpdate(info: AppUpdateInfo) {
        if (_uiState.value.isDownloadingAppUpdate || _uiState.value.isInstallingAppUpdate) return
        if (!appUpdater.canInstallPackages()) {
            appUpdater.openInstallPermissionSettings()
            showMessage("Kurulum iznini açıp tekrar dokunun")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingAppUpdate = true,
                    isInstallingAppUpdate = false,
                    appUpdateProgress = 0,
                    appUpdateStatusText = "İndiriliyor... %0"
                )
            }
            when (val dl = appUpdater.downloadApk(info) { pct ->
                _uiState.update {
                    it.copy(
                        appUpdateProgress = pct,
                        appUpdateStatusText = "İndiriliyor... %$pct"
                    )
                }
            }) {
                is AppDownloadResult.ReadyToInstall -> {
                    _uiState.update {
                        it.copy(
                            isDownloadingAppUpdate = false,
                            isInstallingAppUpdate = true,
                            appUpdateProgress = 100,
                            appUpdateStatusText = "Uygulama içinde kuruluyor..."
                        )
                    }
                    val committed = appUpdater.installViaSession(dl.apkFile)
                    if (!committed) {
                        _uiState.update {
                            it.copy(
                                isInstallingAppUpdate = false,
                                appUpdateStatusText = "Kurulum başlatılamadı",
                                snackbarMessage = "Kurulum başlatılamadı"
                            )
                        }
                    }
                }
                is AppDownloadResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isDownloadingAppUpdate = false,
                            isInstallingAppUpdate = false,
                            appUpdateStatusText = dl.message,
                            snackbarMessage = dl.message
                        )
                    }
                }
            }
        }
    }
}
