package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.model.GpsTelemetry

class GpsSpeedTracker(private val context: Context) {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start(onUpdate: (GpsTelemetry) -> Unit) {
        stop()
        if (!hasLocationPermission()) {
            onUpdate(
                GpsTelemetry(
                    hasPermission = false,
                    isTracking = false,
                    statusText = "Konum İzni Gerekli"
                )
            )
            return
        }
        val lm = locationManager
        if (lm == null) {
            onUpdate(
                GpsTelemetry(
                    hasPermission = true,
                    isTracking = false,
                    statusText = "GPS Donanımı Yok"
                )
            )
            return
        }

        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        if (!gpsEnabled) {
            onUpdate(
                GpsTelemetry(
                    hasPermission = true,
                    isTracking = false,
                    statusText = "GPS Kapalı (Cihaz)"
                )
            )
            return
        }

        onUpdate(
            GpsTelemetry(
                hasPermission = true,
                isTracking = true,
                hasFix = false,
                statusText = "Uydu Aranıyor..."
            )
        )

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onUpdate(
                    GpsTelemetry(
                        hasPermission = true,
                        isTracking = true,
                        hasFix = true,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        speedMps = if (location.hasSpeed()) location.speed.coerceAtLeast(0f) else 0f,
                        altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
                        bearingDegrees = if (location.hasBearing()) location.bearing else 0f,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
                        statusText = "GPS Aktif"
                    )
                )
            }

            override fun onProviderEnabled(provider: String) {
                onUpdate(
                    GpsTelemetry(
                        hasPermission = true,
                        isTracking = true,
                        hasFix = false,
                        statusText = "Uydu Aranıyor..."
                    )
                )
            }

            override fun onProviderDisabled(provider: String) {
                onUpdate(
                    GpsTelemetry(
                        hasPermission = true,
                        isTracking = false,
                        hasFix = false,
                        statusText = "GPS Kapalı (Cihaz)"
                    )
                )
            }

            @Deprecated("Deprecated in API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        activeListener = listener
        runCatching {
            lm.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                800L,
                1f,
                listener,
                Looper.getMainLooper()
            )
        }
    }

    fun stop() {
        val listener = activeListener ?: return
        runCatching { locationManager?.removeUpdates(listener) }
        activeListener = null
    }
}

class MediaControllerHelper(private val context: Context) {
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun getVolumeFraction(): Float {
        val am = audioManager ?: return 0.5f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    fun adjustVolume(delta: Int): Float {
        val am = audioManager ?: return 0.5f
        val direction = if (delta > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        }
        return getVolumeFraction()
    }

    fun setVolumeFraction(fraction: Float): Float {
        val am = audioManager ?: return fraction
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).toInt()
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
        return getVolumeFraction()
    }

    fun isMusicActive(): Boolean = audioManager?.isMusicActive == true

    fun sendMediaKey(
        keyCode: Int,
        targetPackage: String = "",
        strictTargetOnly: Boolean = false
    ): Boolean {
        val pkg = targetPackage.trim()
        if (pkg.isNotEmpty()) {
            val sent = sendTargetedMediaButton(pkg, keyCode)
            if (sent || strictTargetOnly) return sent
        }
        if (strictTargetOnly) return false
        val am = audioManager ?: return false
        return runCatching {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            am.dispatchMediaKeyEvent(down)
            am.dispatchMediaKeyEvent(up)
            true
        }.getOrDefault(false)
    }

    private fun sendTargetedMediaButton(targetPackage: String, keyCode: Int): Boolean {
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(targetPackage)
        val receivers = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryBroadcastReceivers(probe, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryBroadcastReceivers(probe, 0)
            }
        }.getOrDefault(emptyList())

        val targetComponent = receivers.firstOrNull()?.activityInfo?.let {
            ComponentName(it.packageName, it.name)
        } ?: return false

        val eventTime = android.os.SystemClock.uptimeMillis()
        val sentDown = runCatching {
            val downIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                component = targetComponent
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
            }
            context.sendBroadcast(downIntent)
            true
        }.getOrDefault(false)

        val sentUp = runCatching {
            val upIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                component = targetComponent
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(eventTime, eventTime + 20L, KeyEvent.ACTION_UP, keyCode, 0))
            }
            context.sendBroadcast(upIntent)
            true
        }.getOrDefault(false)

        return sentDown && sentUp
    }
}

data class LocalTrack(
    val uriString: String,
    val title: String
)

/**
 * Built-in in-theme audio player using Android MediaPlayer.
 * Works directly with URIs returned by the zero-permission document picker (USB/device files).
 */
class LocalAudioPlayer(private val context: Context) {
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var onTrackCompleted: (() -> Unit)? = null

    fun setOnCompletionListener(listener: () -> Unit) {
        onTrackCompleted = listener
    }

    fun playUri(uriString: String, onPrepared: (durationMs: Int) -> Unit, onError: (String) -> Unit) {
        release()
        try {
            val player = android.media.MediaPlayer().apply {
                setDataSource(context, uriString.toUri())
                setOnPreparedListener { mp ->
                    mp.start()
                    onPrepared(mp.duration.coerceAtLeast(0))
                }
                setOnCompletionListener {
                    onTrackCompleted?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    onError("Bu ses dosyası çalınamadı")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            onError("Ses dosyasına erişilemedi")
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return runCatching {
            if (mp.isPlaying) {
                mp.pause()
                false
            } else {
                mp.start()
                true
            }
        }.getOrDefault(false)
    }

    fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    fun currentPositionMs(): Int = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)

    fun durationMs(): Int = runCatching { mediaPlayer?.duration ?: 0 }.getOrDefault(0)

    fun seekTo(positionMs: Int) {
        runCatching { mediaPlayer?.seekTo(positionMs.coerceAtLeast(0)) }
    }

    fun release() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}

object DefaultLauncherHelper {
    fun isDefaultLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun buildRequestDefaultLauncherIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openFallbackHomeSettings(context: Context) {
        val opened = runCatching {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                val chooser = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    }
}
