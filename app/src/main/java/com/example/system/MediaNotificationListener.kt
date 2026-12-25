package com.example.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NowPlayingInfo(
    val hasAccess: Boolean = false,
    val isLocalSource: Boolean = false,
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val updatedAtElapsedMs: Long = 0L
) {
    val hasTrackInfo: Boolean
        get() = title.isNotBlank()

    val subtitleText: String
        get() = listOf(artist.trim(), appLabel.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" • ")
}

enum class MediaControlAction {
    PLAY_PAUSE,
    NEXT,
    PREVIOUS
}

/**
 * Reads active MediaSession metadata and playback state only (track title, artist, album, cover art).
 * Registers callbacks on ALL active sessions with a main-looper Handler and refreshes on media
 * notifications so apps like YouTube Music, Spotify, and Bluetooth AVRCP always stay live.
 * Does not read, inspect, or store message/chat notification text.
 */
class MediaNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeControllers: List<MediaController> = emptyList()
    private val controllerCallbacks = mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleSessionsUpdated(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        attachSessionManager()
        refreshSessions(applicationContext)
    }

    override fun onListenerDisconnected() {
        detachCallbacks()
        if (instance === this) {
            instance = null
        }
        _nowPlaying.value = NowPlayingInfo(hasAccess = isNotificationAccessEnabled(applicationContext))
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        detachCallbacks()
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Notification text is never read; only re-query active MediaSessions when a media notification posts/updates
        val hasMediaToken = sbn?.notification?.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        val pkg = sbn?.packageName.orEmpty()
        val isMediaPkg = pkg.isNotEmpty() && (
            pkg == preferredPackage ||
                activeControllers.any { it.packageName == pkg } ||
                pkg.contains("music", ignoreCase = true) ||
                pkg.contains("spotify", ignoreCase = true) ||
                pkg.contains("youtube", ignoreCase = true) ||
                pkg.contains("avrcp", ignoreCase = true) ||
                pkg.contains("media", ignoreCase = true) ||
                pkg.contains("radio", ignoreCase = true)
            )
        if (hasMediaToken || isMediaPkg || activeControllers.isEmpty()) {
            mainHandler.post { refreshSessions(applicationContext) }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName.orEmpty()
        if (activeControllers.any { it.packageName == pkg }) {
            mainHandler.post { refreshSessions(applicationContext) }
        }
    }

    private fun attachSessionManager() {
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = manager
        val component = ComponentName(this, MediaNotificationListener::class.java)
        runCatching {
            manager.removeOnActiveSessionsChangedListener(sessionsListener)
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, mainHandler)
        }
    }

    private fun detachCallbacks() {
        controllerCallbacks.values.forEach { (controller, cb) ->
            runCatching { controller.unregisterCallback(cb) }
        }
        controllerCallbacks.clear()
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        activeControllers = emptyList()
    }

    private fun refreshSessions(context: Context) {
        if (!isNotificationAccessEnabled(context)) {
            detachCallbacks()
            _nowPlaying.value = NowPlayingInfo(hasAccess = false)
            return
        }
        val manager = sessionManager ?: (context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
        sessionManager = manager
        if (manager == null) return
        val component = ComponentName(context, MediaNotificationListener::class.java)
        val controllers = runCatching { manager.getActiveSessions(component) }.getOrDefault(emptyList())
        handleSessionsUpdated(controllers)
    }

    private fun handleSessionsUpdated(controllers: List<MediaController>) {
        activeControllers = controllers
        val currentTokens = controllers.map { it.sessionToken }.toSet()

        // Remove stale callbacks
        val iterator = controllerCallbacks.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in currentTokens) {
                runCatching { entry.value.first.unregisterCallback(entry.value.second) }
                iterator.remove()
            }
        }

        // Attach callbacks to EVERY active controller on the main Handler so YouTube Music/Spotify switches never get missed
        for (ctrl in controllers) {
            if (ctrl.sessionToken !in controllerCallbacks) {
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        publishFromController(ctrl, overrideState = state)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        publishFromController(ctrl, overrideMetadata = metadata)
                    }

                    override fun onSessionDestroyed() {
                        mainHandler.post { refreshSessions(applicationContext) }
                    }
                }
                runCatching {
                    ctrl.registerCallback(cb, mainHandler)
                    controllerCallbacks[ctrl.sessionToken] = ctrl to cb
                }
            }
        }

        val chosen = pickBestController(controllers, preferredPackage)
        publishFromController(chosen)
    }

    private fun publishFromController(
        changedController: MediaController?,
        overrideMetadata: MediaMetadata? = null,
        overrideState: PlaybackState? = null
    ) {
        val hasAccess = isNotificationAccessEnabled(applicationContext)
        if (!hasAccess) {
            _nowPlaying.value = NowPlayingInfo(hasAccess = false)
            return
        }

        val chosen = if (overrideMetadata != null || overrideState != null) {
            val state = overrideState ?: changedController?.playbackState
            val isNowPlaying = state?.state == PlaybackState.STATE_PLAYING || state?.state == PlaybackState.STATE_BUFFERING
            if (changedController != null && (isNowPlaying || changedController.packageName == preferredPackage || _nowPlaying.value.packageName == changedController.packageName)) {
                changedController
            } else {
                pickBestController(activeControllers, preferredPackage) ?: changedController
            }
        } else {
            changedController
        }

        if (chosen == null) {
            _nowPlaying.value = NowPlayingInfo(hasAccess = true)
            return
        }

        val metadata = if (chosen.sessionToken == changedController?.sessionToken && overrideMetadata != null) {
            overrideMetadata
        } else {
            chosen.metadata
        }
        val playback = if (chosen.sessionToken == changedController?.sessionToken && overrideState != null) {
            overrideState
        } else {
            chosen.playbackState
        }

        _nowPlaying.value = buildNowPlayingInfo(applicationContext, chosen, metadata, playback)
    }

    companion object {
        private val _nowPlaying = MutableStateFlow(NowPlayingInfo())
        val nowPlaying: StateFlow<NowPlayingInfo> = _nowPlaying.asStateFlow()

        @Volatile
        private var instance: MediaNotificationListener? = null

        @Volatile
        private var preferredPackage: String = ""

        fun isNotificationAccessEnabled(context: Context): Boolean = runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        }.getOrDefault(false)

        fun openNotificationAccessSettings(context: Context): Boolean = runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        fun setPreferredPackage(context: Context, packageName: String) {
            preferredPackage = packageName.trim()
            refresh(context, preferredPackage)
        }

        fun refresh(context: Context, targetPackage: String = preferredPackage) {
            preferredPackage = targetPackage.trim()
            val hasAccess = isNotificationAccessEnabled(context)
            if (!hasAccess) {
                _nowPlaying.value = NowPlayingInfo(hasAccess = false)
                return
            }
            val active = instance
            if (active != null) {
                active.refreshSessions(context)
            } else {
                // Service granted but system not yet bound — attempt direct session query
                runCatching {
                    val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                        ?: return
                    val component = ComponentName(context, MediaNotificationListener::class.java)
                    val controllers = manager.getActiveSessions(component)
                    val chosen = pickBestController(controllers, preferredPackage)
                    if (chosen == null) {
                        _nowPlaying.value = NowPlayingInfo(hasAccess = true)
                    } else {
                        _nowPlaying.value = buildNowPlayingInfo(context, chosen, chosen.metadata, chosen.playbackState)
                    }
                }.onFailure {
                    _nowPlaying.value = NowPlayingInfo(hasAccess = true)
                }
            }
        }

        private fun buildNowPlayingInfo(
            context: Context,
            controller: MediaController,
            metadata: MediaMetadata?,
            playback: PlaybackState?
        ): NowPlayingInfo {
            val pkg = controller.packageName.orEmpty()
            val label = resolveAppLabel(context, pkg)

            val title = metadata?.firstNonBlank(
                MediaMetadata.METADATA_KEY_TITLE,
                MediaMetadata.METADATA_KEY_DISPLAY_TITLE
            ).orEmpty()

            val artist = metadata?.firstNonBlank(
                MediaMetadata.METADATA_KEY_ARTIST,
                MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
                MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,
                MediaMetadata.METADATA_KEY_AUTHOR,
                MediaMetadata.METADATA_KEY_WRITER
            ).orEmpty()

            val album = metadata?.firstNonBlank(
                MediaMetadata.METADATA_KEY_ALBUM,
                MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION
            ).orEmpty()

            val rawArt = metadata?.let {
                it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: it.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            }
            val art = rawArt?.let(::downscaleBitmapIfNeeded)

            val isPlaying = playback?.state == PlaybackState.STATE_PLAYING ||
                playback?.state == PlaybackState.STATE_BUFFERING

            val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
            val position = playback?.position?.coerceAtLeast(0L) ?: 0L

            return NowPlayingInfo(
                hasAccess = true,
                isLocalSource = false,
                packageName = pkg,
                appLabel = label,
                title = title,
                artist = artist,
                album = album,
                isPlaying = isPlaying,
                albumArt = art,
                durationMs = duration,
                positionMs = position,
                updatedAtElapsedMs = android.os.SystemClock.elapsedRealtime()
            )
        }

        fun dispatchControl(
            context: Context,
            action: MediaControlAction,
            targetPackage: String = preferredPackage,
            strictTargetOnly: Boolean = false
        ): Boolean {
            if (!isNotificationAccessEnabled(context)) return false
            val controllers = runCatching {
                val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                val component = ComponentName(context, MediaNotificationListener::class.java)
                manager?.getActiveSessions(component).orEmpty()
            }.getOrDefault(emptyList()).ifEmpty { instance?.activeControllers.orEmpty() }

            val chosen = pickBestController(controllers, targetPackage, strictTargetOnly) ?: return false
            val controls = chosen.transportControls
            return runCatching {
                when (action) {
                    MediaControlAction.PLAY_PAUSE -> {
                        val state = chosen.playbackState?.state
                        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                            controls.pause()
                        } else {
                            controls.play()
                        }
                    }
                    MediaControlAction.NEXT -> controls.skipToNext()
                    MediaControlAction.PREVIOUS -> controls.skipToPrevious()
                }
                true
            }.getOrDefault(false)
        }

        fun seekExternal(context: Context, positionMs: Long, targetPackage: String = preferredPackage): Boolean {
            if (!isNotificationAccessEnabled(context)) return false
            val controllers = instance?.activeControllers.orEmpty()
            val chosen = pickBestController(controllers, targetPackage, strictTargetOnly = false) ?: return false
            return runCatching {
                chosen.transportControls.seekTo(positionMs.coerceAtLeast(0L))
                true
            }.getOrDefault(false)
        }

        private fun pickBestController(
            controllers: List<MediaController>,
            preferredPkg: String,
            strictTargetOnly: Boolean = false
        ): MediaController? {
            if (controllers.isEmpty()) return null
            val preferred = preferredPkg.trim()
            if (strictTargetOnly && preferred.isNotEmpty()) {
                val matching = controllers.filter { it.packageName == preferred }
                matching.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                        it.playbackState?.state == PlaybackState.STATE_BUFFERING
                }?.let { return it }
                matching.firstOrNull { !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() }?.let { return it }
                return matching.firstOrNull()
            }
            if (preferred.isNotEmpty()) {
                val matching = controllers.filter { it.packageName == preferred }
                matching.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                        it.playbackState?.state == PlaybackState.STATE_BUFFERING
                }?.let { return it }
            }
            // Any currently playing session beats a paused preferred session
            controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                    it.playbackState?.state == PlaybackState.STATE_BUFFERING
            }?.let { return it }
            if (preferred.isNotEmpty()) {
                val matching = controllers.filter { it.packageName == preferred }
                matching.firstOrNull { !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() }?.let { return it }
                matching.firstOrNull()?.let { return it }
            }
            controllers.firstOrNull { !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() }?.let { return it }
            return controllers.firstOrNull()
        }

        private fun MediaMetadata.firstNonBlank(vararg keys: String): String {
            for (k in keys) {
                val value = getString(k)?.trim()
                if (!value.isNullOrEmpty()) return value
            }
            return ""
        }

        private fun resolveAppLabel(context: Context, pkg: String): String {
            if (pkg.isBlank()) return ""
            return runCatching {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault("")
        }

        private fun downscaleBitmapIfNeeded(src: Bitmap, maxDim: Int = 512): Bitmap {
            val w = src.width
            val h = src.height
            if (w <= maxDim && h <= maxDim) return src
            val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
            val nw = (w * ratio).toInt().coerceAtLeast(1)
            val nh = (h * ratio).toInt().coerceAtLeast(1)
            return runCatching { Bitmap.createScaledBitmap(src, nw, nh, true) }.getOrDefault(src)
        }
    }
}
