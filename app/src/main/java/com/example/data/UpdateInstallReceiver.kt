package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface UpdateInstallEvent {
    data object Succeeded : UpdateInstallEvent
    data class Failed(val message: String) : UpdateInstallEvent
    data object PendingUserConfirmation : UpdateInstallEvent
}

/**
 * Receives Android PackageInstaller session results strictly in-process.
 * Never opens external browsers, file managers, or store pages.
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                _events.tryEmit(UpdateInstallEvent.PendingUserConfirmation)
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmIntent) }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                _events.tryEmit(UpdateInstallEvent.Succeeded)
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Güncelleme iptal edildi"))
            }
            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Cihazda yeterli depolama alanı yok"))
            }
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    .orEmpty()
                    .uppercase()
                val message = when {
                    detail.contains("DOWNGRADE") ->
                        "Cihazda daha yüksek bir sürüm numarası kurulu (eski sürüm üzerine yazılamaz)."
                    detail.contains("UPDATE_INCOMPATIBLE") || detail.contains("SIGNATURE") ->
                        "İmza uyuşmuyor: Mevcut uygulamayı bir kez silip bu APK'yı kurun."
                    else ->
                        "İmza veya sürüm çakışması: Mevcut uygulamayı bir kez silip yeniden kurun."
                }
                _events.tryEmit(UpdateInstallEvent.Failed(message))
            }
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Güncelleme paketi bu cihazla uyumlu değil"))
            }
            PackageInstaller.STATUS_FAILURE_INVALID -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Güncelleme paketi doğrulanamadı"))
            }
            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Kurulum cihaz güvenlik ayarı tarafından engellendi"))
            }
            else -> {
                _events.tryEmit(UpdateInstallEvent.Failed("Güncelleme tamamlanamadı"))
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_RESULT = "com.akcacar.launcher.ACTION_INSTALL_RESULT"

        private val _events = MutableSharedFlow<UpdateInstallEvent>(extraBufferCapacity = 4)
        val events: SharedFlow<UpdateInstallEvent> = _events.asSharedFlow()
    }
}
