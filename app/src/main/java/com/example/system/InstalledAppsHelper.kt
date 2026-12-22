package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val iconBitmap: ImageBitmap?
) {
    val uniqueKey: String get() = "$packageName/$activityName"
}

suspend fun loadInstalledApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val selfPackage = context.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    val resolveInfos = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
    }.getOrDefault(emptyList())

    val seen = HashSet<String>()
    val turkishCollator = Collator.getInstance(Locale.forLanguageTag("tr-TR")).apply {
        strength = Collator.PRIMARY
    }

    resolveInfos
        .mapNotNull { info ->
            val act = info.activityInfo ?: return@mapNotNull null
            val pkg = act.packageName ?: return@mapNotNull null
            val actName = act.name ?: return@mapNotNull null
            if (pkg == selfPackage) return@mapNotNull null
            val key = "$pkg/$actName"
            if (!seen.add(key)) return@mapNotNull null

            val label = runCatching { info.loadLabel(pm).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg
            val icon = runCatching {
                info.loadIcon(pm)?.toBitmap(width = 128, height = 128)?.asImageBitmap()
            }.getOrNull()

            InstalledAppInfo(
                label = label,
                packageName = pkg,
                activityName = actName,
                iconBitmap = icon
            )
        }
        .sortedWith { a, b -> turkishCollator.compare(a.label, b.label) }
}

fun launchInstalledApp(context: Context, app: InstalledAppInfo): Boolean {
    val explicit = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setClassName(app.packageName, app.activityName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
    if (runCatching { context.startActivity(explicit) }.isSuccess) return true

    val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } ?: return false
    return runCatching { context.startActivity(fallback) }.isSuccess
}
