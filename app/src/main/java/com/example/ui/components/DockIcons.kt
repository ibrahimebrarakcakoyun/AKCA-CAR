package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.DockAppId

data class DockIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val isBrandLogo: Boolean = false
)

object DockIconCatalog {
    const val KEY_BRAND_LOGO = "akca_logo"

    val options: List<DockIconOption> = listOf(
        DockIconOption(KEY_BRAND_LOGO, "AKCA Logo", isBrandLogo = true),
        DockIconOption("dashboard", "Panel", Icons.Filled.Dashboard),
        DockIconOption("home", "Ana Ev", Icons.Filled.Home),
        DockIconOption("navigation", "Navigasyon", Icons.Filled.Navigation),
        DockIconOption("map", "Harita", Icons.Filled.Map),
        DockIconOption("location", "Konum", Icons.Filled.LocationOn),
        DockIconOption("music", "Müzik", Icons.Filled.MusicNote),
        DockIconOption("radio", "Radyo", Icons.Filled.Radio),
        DockIconOption("headphones", "Kulaklık", Icons.Filled.Headphones),
        DockIconOption("play", "Oynat", Icons.Filled.PlayCircle),
        DockIconOption("phone", "Telefon", Icons.Filled.Call),
        DockIconOption("message", "Mesaj", Icons.AutoMirrored.Filled.Message),
        DockIconOption("web", "Web", Icons.Filled.Language),
        DockIconOption("palette", "Temalar", Icons.Filled.Palette),
        DockIconOption("settings", "Ayarlar", Icons.Filled.Settings),
        DockIconOption("tune", "Stüdyo", Icons.Filled.Tune),
        DockIconOption("apps", "Tümü", Icons.Filled.Apps),
        DockIconOption("car", "Araç", Icons.Filled.DirectionsCar),
        DockIconOption("ev", "Elektrikli", Icons.Filled.ElectricCar),
        DockIconOption("speed", "Hız", Icons.Filled.Speed),
        DockIconOption("gas", "Yakıt", Icons.Filled.LocalGasStation),
        DockIconOption("camera", "Kamera", Icons.Filled.CameraAlt),
        DockIconOption("video", "Video", Icons.Filled.Videocam),
        DockIconOption("mic", "Mikrofon", Icons.Filled.Mic),
        DockIconOption("bluetooth", "Bluetooth", Icons.Filled.Bluetooth),
        DockIconOption("wifi", "Wi-Fi", Icons.Filled.Wifi),
        DockIconOption("sun", "Hava", Icons.Filled.WbSunny),
        DockIconOption("star", "Favori", Icons.Filled.Star),
        DockIconOption("heart", "Sevilen", Icons.Filled.Favorite),
        DockIconOption("bookmark", "Yer İmi", Icons.Filled.Bookmark),
        DockIconOption("search", "Ara", Icons.Filled.Search),
        DockIconOption("clock", "Saat", Icons.Filled.AccessTime),
        DockIconOption("folder", "Dosya", Icons.Filled.Folder),
        DockIconOption("build", "Servis", Icons.Filled.Build)
    )

    fun defaultKeyFor(app: DockAppId): String = when (app) {
        DockAppId.HOME -> KEY_BRAND_LOGO
        DockAppId.MAPS -> "navigation"
        DockAppId.MUSIC -> "music"
        DockAppId.PHONE -> "phone"
        DockAppId.MESSAGES -> "message"
        DockAppId.BROWSER -> "web"
        DockAppId.THEMES -> "palette"
        DockAppId.SETTINGS -> "settings"
        DockAppId.STUDIO -> "tune"
        DockAppId.APPS -> "apps"
    }

    fun isBrandLogo(iconKey: String, builtInApp: DockAppId?): Boolean =
        iconKey == KEY_BRAND_LOGO || (iconKey.isBlank() && builtInApp == DockAppId.HOME)

    fun resolveIcon(iconKey: String, builtInApp: DockAppId?): ImageVector {
        val effectiveKey = iconKey.ifBlank { builtInApp?.let(::defaultKeyFor) ?: "apps" }
        return options.firstOrNull { it.key == effectiveKey }?.icon ?: Icons.Filled.Apps
    }
}
