package com.example.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val notes: String,
    val mandatory: Boolean,
    val hasExplicitVersionCode: Boolean = true
)

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateCheckResult
    data class UpToDate(val currentVersionName: String) : AppUpdateCheckResult
    data object NotConfigured : AppUpdateCheckResult
    data class Failed(val message: String) : AppUpdateCheckResult
}

sealed interface AppDownloadResult {
    data class ReadyToInstall(val apkFile: File) : AppDownloadResult
    data class Failed(val message: String) : AppDownloadResult
}

/**
 * Private in-app APK updater for direct sideload distribution.
 * Endpoints and optional bearer tokens are injected strictly via BuildConfig secrets at build time.
 * No repository URLs, owner names, or hosting provider details are ever stored or shown in the UI.
 */
class AppSelfUpdater(private val context: Context) {

    private fun authToken(): String {
        val raw = BuildConfig.APP_UPDATE_AUTH.trim()
        return if (raw.isEmpty() || raw == "UNCONFIGURED") "" else raw
    }

    suspend fun checkForUpdate(): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.APP_UPDATE_URL.trim()
        if (endpoint.isEmpty() || !endpoint.startsWith("https://")) {
            return@withContext AppUpdateCheckResult.NotConfigured
        }

        var conn: HttpURLConnection? = null
        try {
            conn = openHttpsWithRedirects(
                initialUrl = endpoint,
                acceptHeader = "application/json",
                connectTimeoutMs = 8000,
                readTimeoutMs = 8000
            ) ?: return@withContext AppUpdateCheckResult.Failed("Güvenli yönlendirme doğrulanamadı")

            if (conn.responseCode !in 200..299) {
                return@withContext AppUpdateCheckResult.Failed("Sunucu bağlantısına şu an ulaşılamıyor")
            }

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                .use { it.readText() }
            val json = JSONObject(body)
            val info = parseManifestOrRelease(json)
                ?: return@withContext AppUpdateCheckResult.Failed("Sürüm bilgisi okunamadı")

            val currentCode = BuildConfig.VERSION_CODE
            val isNewer = if (info.hasExplicitVersionCode) {
                info.versionCode > currentCode
            } else {
                isVersionNewer(info.versionName, BuildConfig.VERSION_NAME)
            }

            if (isNewer && info.apkUrl.startsWith("https://")) {
                AppUpdateCheckResult.UpdateAvailable(info)
            } else {
                AppUpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (_: Exception) {
            AppUpdateCheckResult.Failed("Sunucu bağlantısı kurulamadı")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): AppDownloadResult = withContext(Dispatchers.IO) {
        if (!info.apkUrl.startsWith("https://")) {
            return@withContext AppDownloadResult.Failed("Güvenli indirme adresi bulunamadı")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "akca-car-update.apk")
        val tempFile = File(updatesDir, "akca-car-update.tmp")
        if (tempFile.exists()) tempFile.delete()

        var conn: HttpURLConnection? = null
        try {
            conn = openHttpsWithRedirects(
                initialUrl = info.apkUrl,
                acceptHeader = "application/octet-stream",
                connectTimeoutMs = 10000,
                readTimeoutMs = 30000
            ) ?: return@withContext AppDownloadResult.Failed("Güvenli indirme yönlendirmesi doğrulanamadı")

            if (conn.responseCode !in 200..299) {
                return@withContext AppDownloadResult.Failed("İndirme bağlantısına ulaşılamadı")
            }

            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                conn.contentLengthLong
            } else {
                conn.contentLength.toLong()
            }
            var downloaded = 0L
            var lastReported = -1
            val digest = MessageDigest.getInstance("SHA-256")

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (info.sha256.isNotBlank()) {
                val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHex.equals(info.sha256.trim(), ignoreCase = true)) {
                    tempFile.delete()
                    return@withContext AppDownloadResult.Failed("İndirilen paket doğrulanamadı")
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(100)
            AppDownloadResult.ReadyToInstall(targetFile)
        } catch (_: Exception) {
            tempFile.delete()
            AppDownloadResult.Failed("Güncelleme indirilirken hata oluştu")
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallPermissionSettings(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } else {
            true
        }
    }.getOrDefault(false)

    /**
     * Streams the verified APK directly into an Android PackageInstaller session so no browser,
     * file manager, or external download page is ever opened.
     * On API 31+ self-updates, USER_ACTION_NOT_REQUIRED enables silent updates where permitted.
     */
    suspend fun installViaSession(apkFile: File): Boolean = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || apkFile.length() <= 0L) return@withContext false
        val packageInstaller = context.packageManager.packageInstaller
        var session: PackageInstaller.Session? = null
        var sessionId = -1
        try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            apkFile.inputStream().use { input ->
                session.openWrite("akca_car_update", 0L, apkFile.length()).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    session.fsync(output)
                }
            }

            val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                action = UpdateInstallReceiver.ACTION_INSTALL_RESULT
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
            session.commit(pendingIntent.intentSender)
            session.close()
            true
        } catch (_: Exception) {
            runCatching { session?.abandon() }
            if (sessionId >= 0) {
                runCatching { packageInstaller.abandonSession(sessionId) }
            }
            false
        }
    }

    fun clearCachedUpdate() {
        runCatching {
            File(context.cacheDir, "updates").deleteRecursively()
        }
    }

    private fun parseManifestOrRelease(json: JSONObject): AppUpdateInfo? {
        // Format A: Direct update.json manifest
        if (json.has("versionName") && json.has("apkUrl")) {
            val apkUrl = json.optString("apkUrl", "").trim()
            if (apkUrl.isEmpty()) return null
            return AppUpdateInfo(
                versionCode = json.optInt("versionCode", BuildConfig.VERSION_CODE),
                versionName = json.optString("versionName", BuildConfig.VERSION_NAME).removePrefix("v").trim(),
                apkUrl = apkUrl,
                sha256 = json.optString("sha256", "").trim(),
                notes = json.optString("notes", "Performans iyileştirmeleri ve hata düzeltmeleri.").take(500),
                mandatory = json.optBoolean("mandatory", false),
                hasExplicitVersionCode = json.has("versionCode")
            )
        }

        // Format B: Release metadata object proxied from a private server
        val tag = json.optString("tag_name", "").removePrefix("v").trim()
        val assets = json.optJSONArray("assets") ?: return null
        var chosenUrl = ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val assetApiUrl = asset.optString("url", "").trim()
                val directUrl = asset.optString("browser_download_url", "").trim()
                chosenUrl = if (authToken().isNotEmpty() && assetApiUrl.startsWith("https://")) {
                    assetApiUrl
                } else {
                    directUrl.ifBlank { assetApiUrl }
                }
                if (chosenUrl.isNotEmpty()) break
            }
        }
        if (tag.isEmpty() || chosenUrl.isEmpty()) return null
        return AppUpdateInfo(
            versionCode = BuildConfig.VERSION_CODE,
            versionName = tag,
            apkUrl = chosenUrl,
            sha256 = "",
            notes = json.optString("body", "Yeni sürüm hazır.").take(500),
            mandatory = false,
            hasExplicitVersionCode = false
        )
    }

    private fun openHttpsWithRedirects(
        initialUrl: String,
        acceptHeader: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        maxRedirects: Int = 5
    ): HttpURLConnection? {
        var currentUrl = URL(initialUrl)
        if (!currentUrl.protocol.equals("https", ignoreCase = true)) return null
        val initialHost = currentUrl.host
        val token = authToken()

        repeat(maxRedirects + 1) {
            val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "AKCA-CAR/${BuildConfig.VERSION_NAME}")
                // Only forward bearer auth to the original host; release CDNs reject foreign auth headers
                if (token.isNotEmpty() && currentUrl.host.equals(initialHost, ignoreCase = true)) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")?.trim()
                conn.disconnect()
                if (location.isNullOrEmpty()) return null
                val nextUrl = URL(currentUrl, location)
                if (!nextUrl.protocol.equals("https", ignoreCase = true)) return null
                currentUrl = nextUrl
            } else {
                return conn
            }
        }
        return null
    }

    private fun isVersionNewer(remote: String, local: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val lParts = local.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}
