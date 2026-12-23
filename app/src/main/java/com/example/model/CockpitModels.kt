package com.example.model

import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

enum class BootSplashMode(val label: String) {
    AKCA_LOGO("AKCA Logo"),
    BRAND_LOGO("Araç Logosu"),
    CUSTOM_IMAGE("Özel Görsel"),
    TEXT_ONLY("Sadece Söz")
}

enum class BootSplashStyle(val label: String) {
    CINEMATIC("Sinematik"),
    GLOW("Işıltılı"),
    MINIMAL("Minimal")
}

enum class ScreensaverStyle(val label: String) {
    CLOCK_LOGO("Saat & Logo"),
    BIG_CLOCK("Büyük Saat"),
    SPEED_CLOCK("Hız & Saat"),
    LOGO_ONLY("Sadece Logo")
}

enum class ClusterCenterMode(val label: String) {
    CAR_ROAD("Araç & Yol"),
    BRAND_LOGO("Araç Logosu"),
    CUSTOM_LOGO("Özel Logo"),
    NONE("Sade")
}

enum class AppScreen {
    DASHBOARD,
    NAV,
    MEDIA,
    PHONE,
    MESSAGES,
    BROWSER,
    THEMES,
    CUSTOMIZE,
    APPS
}

enum class CustomizeTab(val label: String, val subtitle: String) {
    TEMALAR("Temalar", "Hazır stil ve tema kodu"),
    APPEARANCE("Renk & Zemin", "Renk, duvar kağıdı, efekt"),
    LAYOUT("Ekran & Yerleşim", "Oto uyum, ölçek, dock konumu"),
    GAUGES("Gösterge & Saat", "Kadran, birim, font, karşılama"),
    WIDGETS("Widget & Kısayol", "Kartlar, kısayollar, dock öğeleri"),
    SCREENS("Açılış & Bekleme", "Açılış ekranı ve ekran koruyucu"),
    MEDIA_NAV("Müzik & GPS", "Müzik uygulaması, ses ve hız"),
    SYSTEM("Sistem & Güncelleme", "Ana ekran, karartıcı, güncelleme")
}

enum class GaugeStyle(val label: String) {
    DIGITAL_MINIMAL("Dijital Minimal"),
    SPORT_ARC("Spor Yay"),
    DUAL_CHRONO("Çift Krono"),
    HORIZON_BAR("Ufuk Çubuğu")
}

enum class CockpitFont(val label: String) {
    CHAKRA_PETCH("Chakra Petch"),
    INTER("Inter Sade"),
    ORBITRON("Orbitron Fütürist"),
    JETBRAINS_MONO("JetBrains Mono")
}

enum class IconShapeStyle(val label: String) {
    CIRCLE("Daire"),
    SQUIRCLE("Kavisli Kare"),
    HEXAGON("Altıgen"),
    SHARP("Keskin")
}

enum class DockPosition(val label: String) {
    BOTTOM("Alt Çubuk"),
    FLOATING("Yüzen Kapsül"),
    LEFT("Sol Panel"),
    RIGHT("Sağ Panel")
}

enum class LayoutMode(val label: String, val description: String) {
    AUTO("Oto", "Ekrana göre otomatik ayarlar"),
    WIDE("Yatay", "Yatay 16:9 / 21:9 multimedya (sabit)"),
    SPLIT("Bölünmüş", "Kare / 7\" ekran dengesi"),
    COMPACT("Dikey", "Telefon veya dikey Tesla ekranı")
}

enum class SpeedUnit(val label: String, val factor: Float) {
    KMH("km/s", 3.6f),
    MPH("mph", 2.23694f)
}

enum class WidgetId(val label: String, val subtitle: String) {
    CLOCK("Saat ve Tarih", "Büyük dijital saat ve tarih"),
    SPEED("Hız Göstergesi", "Canlı GPS veya test hız kadranı"),
    MEDIA("Medya Kontrolü", "Tema içi oynatıcı ve ses kontrolü"),
    CLIMATE("Klima Paneli", "Opsiyonel — dijital kliması olan araçlar için"),
    SHORTCUTS("Hızlı Kısayollar", "Seçilebilir tema içi kısayol düğmeleri"),
    COMPASS("Pusula ve Rakım", "Canlı GPS yön ve yükseklik"),
    NOTES("Hızlı Notlar", "Tema içi sürüş notları ve mesajlar"),
    VEHICLE_INFO("Araç Özeti", "Araç adı, aktif tema ve yerleşim")
}

enum class DockAppId(val label: String) {
    HOME("Ana"),
    MAPS("Navigasyon"),
    MUSIC("Müzik"),
    PHONE("Telefon"),
    MESSAGES("Mesaj"),
    BROWSER("Tarayıcı"),
    THEMES("Temalar"),
    SETTINGS("Ayarlar"),
    STUDIO("Stüdyo"),
    APPS("Tümü")
}

data class DockSlotConfig(
    val id: String,
    val builtInApp: DockAppId? = null,
    val targetScreen: AppScreen = AppScreen.DASHBOARD,
    val customLabel: String = "",
    val iconKey: String = "",
    val customIconUri: String? = null,
    val webUrl: String = "",
    val appPackageName: String = ""
) {
    val isExternalApp: Boolean
        get() = appPackageName.isNotBlank()

    val effectiveLabel: String
        get() = customLabel.trim().ifBlank { builtInApp?.label ?: targetLabel(targetScreen) }

    val effectiveTargetScreen: AppScreen
        get() = when (builtInApp) {
            DockAppId.HOME -> AppScreen.DASHBOARD
            DockAppId.MAPS -> AppScreen.NAV
            DockAppId.MUSIC -> AppScreen.MEDIA
            DockAppId.PHONE -> AppScreen.PHONE
            DockAppId.MESSAGES -> AppScreen.MESSAGES
            DockAppId.BROWSER -> AppScreen.BROWSER
            DockAppId.THEMES -> AppScreen.THEMES
            DockAppId.SETTINGS -> AppScreen.CUSTOMIZE
            DockAppId.STUDIO -> AppScreen.CUSTOMIZE
            DockAppId.APPS -> AppScreen.APPS
            null -> targetScreen
        }

    fun toJson(includeLocalUri: Boolean = true): JSONObject = JSONObject().apply {
        put("id", id)
        put("builtInApp", builtInApp?.name ?: "")
        put("targetScreen", targetScreen.name)
        put("customLabel", customLabel)
        put("iconKey", iconKey)
        if (includeLocalUri && !customIconUri.isNullOrBlank()) {
            put("customIconUri", customIconUri)
        }
        put("webUrl", webUrl)
        if (appPackageName.isNotBlank()) {
            put("appPackageName", appPackageName)
        }
    }

    companion object {
        fun forBuiltIn(app: DockAppId): DockSlotConfig = DockSlotConfig(
            id = "builtin:${app.name}",
            builtInApp = app,
            targetScreen = when (app) {
                DockAppId.HOME -> AppScreen.DASHBOARD
                DockAppId.MAPS -> AppScreen.NAV
                DockAppId.MUSIC -> AppScreen.MEDIA
                DockAppId.PHONE -> AppScreen.PHONE
                DockAppId.MESSAGES -> AppScreen.MESSAGES
                DockAppId.BROWSER -> AppScreen.BROWSER
                DockAppId.THEMES -> AppScreen.THEMES
                DockAppId.SETTINGS -> AppScreen.CUSTOMIZE
                DockAppId.STUDIO -> AppScreen.CUSTOMIZE
                DockAppId.APPS -> AppScreen.APPS
            },
            iconKey = if (app == DockAppId.HOME) "akca_logo" else ""
        )

        fun forExternalApp(packageName: String, label: String): DockSlotConfig = DockSlotConfig(
            id = "app:$packageName",
            builtInApp = null,
            targetScreen = AppScreen.APPS,
            customLabel = label.trim().take(20),
            appPackageName = packageName.trim()
        )

        fun targetLabel(screen: AppScreen): String = when (screen) {
            AppScreen.DASHBOARD -> "Ana Sayfa"
            AppScreen.NAV -> "Navigasyon"
            AppScreen.MEDIA -> "Müzik"
            AppScreen.PHONE -> "Telefon"
            AppScreen.MESSAGES -> "Notlar"
            AppScreen.BROWSER -> "Tarayıcı"
            AppScreen.THEMES -> "Temalar"
            AppScreen.CUSTOMIZE -> "Ayarlar"
            AppScreen.APPS -> "Uygulamalar"
        }

        fun defaultList(): List<DockSlotConfig> = listOf(
            forBuiltIn(DockAppId.HOME),
            forBuiltIn(DockAppId.MAPS),
            forBuiltIn(DockAppId.MUSIC),
            forBuiltIn(DockAppId.PHONE),
            forBuiltIn(DockAppId.THEMES),
            forBuiltIn(DockAppId.SETTINGS),
            forBuiltIn(DockAppId.STUDIO),
            forBuiltIn(DockAppId.APPS)
        )

        fun fromJson(json: JSONObject): DockSlotConfig? {
            val id = json.optString("id").trim()
            if (id.isEmpty()) return null
            val rawBuiltIn = json.optString("builtInApp", "")
            val builtIn = DockAppId.entries.firstOrNull { it.name == rawBuiltIn }
            val rawScreen = json.optString("targetScreen", AppScreen.DASHBOARD.name)
            val screen = AppScreen.entries.firstOrNull { it.name == rawScreen } ?: AppScreen.DASHBOARD
            val uri = json.optString("customIconUri", "").ifBlank { null }
            return DockSlotConfig(
                id = id,
                builtInApp = builtIn,
                targetScreen = screen,
                customLabel = json.optString("customLabel", "").take(20),
                iconKey = json.optString("iconKey", ""),
                customIconUri = uri,
                webUrl = json.optString("webUrl", "").take(240),
                appPackageName = json.optString("appPackageName", "").trim()
            )
        }
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val isLight: Boolean,
    val primaryHex: Long,
    val secondaryHex: Long,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val wallpaperId: String,
    val defaultGauge: GaugeStyle,
    val defaultFont: CockpitFont,
    val defaultIconShape: IconShapeStyle,
    val defaultCornerRadius: Int,
    val defaultGlow: Float,
    val defaultCardOpacity: Float
)

data class WallpaperOption(
    val id: String,
    val name: String,
    @DrawableRes val drawableRes: Int?
)

object BuiltInCatalog {
    const val WALLPAPER_NONE = "none"
    const val WALLPAPER_CUSTOM = "custom"

    val wallpapers: List<WallpaperOption> = listOf(
        WallpaperOption(WALLPAPER_NONE, "Saf Renk", null),
        WallpaperOption("akca_brand", "AKCA CAR Logo", R.drawable.ic_akca_logo),
        WallpaperOption("night_drive", "Gece Otoyolu", R.drawable.img_wp_night_drive),
        WallpaperOption("cyber_cockpit", "Siber Dalga", R.drawable.img_wp_cyber_cockpit),
        WallpaperOption("carbon_sport", "Karbon Spor", R.drawable.img_wp_carbon_sport),
        WallpaperOption("classic_gt", "Klasik GT", R.drawable.img_wp_classic_gt),
        WallpaperOption("digital_cluster", "Dijital Kokpit", R.drawable.img_wp_digital_cluster)
    )

    val accentSwatches: List<Pair<String, Long>> = listOf(
        "Buz Mavisi" to 0xFF38BDF8,
        "Kobalt" to 0xFF2563EB,
        "Neon Camgöbeği" to 0xFF00F0FF,
        "Siber Pembe" to 0xFFFF2E97,
        "Yarış Kırmızısı" to 0xFFEF4444,
        "Kehribar" to 0xFFF59E0B,
        "Zümrüt" to 0xFF10B981,
        "Şampanya Altın" to 0xFFD9A760,
        "Mor Plazma" to 0xFFA855F7,
        "Saf Beyaz" to 0xFFE2E8F0
    )

    val bgSwatches: List<Pair<String, Long>> = listOf(
        "Obsidyen" to 0xFF0A0E17,
        "OLED Siyah" to 0xFF000000,
        "Karbon Antrasit" to 0xFF111214,
        "Gece Moru" to 0xFF090612,
        "Ceviz Espresso" to 0xFF17120E,
        "Derin Orman" to 0xFF061412,
        "Gündüz İnci" to 0xFFF2F4F8,
        "Sıcak Fildişi" to 0xFFF6F1E7
    )

    val presets: List<ThemePreset> = listOf(
        ThemePreset(
            id = "night_drive",
            name = "Gece Sürüşü",
            subtitle = "Obsidyen lacivert • Buz mavisi",
            isLight = false,
            primaryHex = 0xFF38BDF8,
            secondaryHex = 0xFF818CF8,
            backgroundHex = 0xFF0A0E17,
            surfaceHex = 0xFF121A2A,
            wallpaperId = "night_drive",
            defaultGauge = GaugeStyle.SPORT_ARC,
            defaultFont = CockpitFont.CHAKRA_PETCH,
            defaultIconShape = IconShapeStyle.SQUIRCLE,
            defaultCornerRadius = 24,
            defaultGlow = 0.20f,
            defaultCardOpacity = 0.72f
        ),
        ThemePreset(
            id = "clean_daylight",
            name = "Sade Gündüz",
            subtitle = "Yüksek kontrast • Güneş ışığına uygun",
            isLight = true,
            primaryHex = 0xFF1D4ED8,
            secondaryHex = 0xFF0284C7,
            backgroundHex = 0xFFF2F4F8,
            surfaceHex = 0xFFFFFFFF,
            wallpaperId = WALLPAPER_NONE,
            defaultGauge = GaugeStyle.DIGITAL_MINIMAL,
            defaultFont = CockpitFont.INTER,
            defaultIconShape = IconShapeStyle.CIRCLE,
            defaultCornerRadius = 24,
            defaultGlow = 0.12f,
            defaultCardOpacity = 0.94f
        ),
        ThemePreset(
            id = "cyber_cockpit",
            name = "Cyber Cockpit",
            subtitle = "Neon camgöbeği • Bilim kurgu HUD",
            isLight = false,
            primaryHex = 0xFF00F0FF,
            secondaryHex = 0xFFFF2E97,
            backgroundHex = 0xFF090612,
            surfaceHex = 0xFF140D26,
            wallpaperId = "cyber_cockpit",
            defaultGauge = GaugeStyle.HORIZON_BAR,
            defaultFont = CockpitFont.ORBITRON,
            defaultIconShape = IconShapeStyle.HEXAGON,
            defaultCornerRadius = 16,
            defaultGlow = 0.65f,
            defaultCardOpacity = 0.72f
        ),
        ThemePreset(
            id = "carbon_sport",
            name = "Karbon Spor",
            subtitle = "Dövme karbon • Yarış kırmızısı",
            isLight = false,
            primaryHex = 0xFFEF4444,
            secondaryHex = 0xFFF59E0B,
            backgroundHex = 0xFF111214,
            surfaceHex = 0xFF1A1C20,
            wallpaperId = "carbon_sport",
            defaultGauge = GaugeStyle.DUAL_CHRONO,
            defaultFont = CockpitFont.CHAKRA_PETCH,
            defaultIconShape = IconShapeStyle.SHARP,
            defaultCornerRadius = 12,
            defaultGlow = 0.45f,
            defaultCardOpacity = 0.78f
        ),
        ThemePreset(
            id = "aurora_oled",
            name = "Aurora OLED",
            subtitle = "Tam siyah OLED • Zümrüt EV modu",
            isLight = false,
            primaryHex = 0xFF10B981,
            secondaryHex = 0xFF14B8A6,
            backgroundHex = 0xFF000000,
            surfaceHex = 0xFF0A1411,
            wallpaperId = WALLPAPER_NONE,
            defaultGauge = GaugeStyle.SPORT_ARC,
            defaultFont = CockpitFont.JETBRAINS_MONO,
            defaultIconShape = IconShapeStyle.CIRCLE,
            defaultCornerRadius = 26,
            defaultGlow = 0.35f,
            defaultCardOpacity = 0.85f
        ),
        ThemePreset(
            id = "classic_gt",
            name = "Klasik GT",
            subtitle = "Espresso deri • Şampanya altın",
            isLight = false,
            primaryHex = 0xFFD9A760,
            secondaryHex = 0xFFF5ECE0,
            backgroundHex = 0xFF17120E,
            surfaceHex = 0xFF231B15,
            wallpaperId = "classic_gt",
            defaultGauge = GaugeStyle.DUAL_CHRONO,
            defaultFont = CockpitFont.INTER,
            defaultIconShape = IconShapeStyle.SQUIRCLE,
            defaultCornerRadius = 20,
            defaultGlow = 0.28f,
            defaultCardOpacity = 0.76f
        ),
        ThemePreset(
            id = "digital_cluster",
            name = "Dijital Kokpit",
            subtitle = "OLED siyah • Çift kanat kadran",
            isLight = false,
            primaryHex = 0xFFE2E8F0,
            secondaryHex = 0xFF94A3B8,
            backgroundHex = 0xFF000000,
            surfaceHex = 0xFF0C0E12,
            wallpaperId = "digital_cluster",
            defaultGauge = GaugeStyle.DIGITAL_MINIMAL,
            defaultFont = CockpitFont.ORBITRON,
            defaultIconShape = IconShapeStyle.CIRCLE,
            defaultCornerRadius = 22,
            defaultGlow = 0.22f,
            defaultCardOpacity = 0.85f
        )
    )

    fun presetById(id: String): ThemePreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    fun wallpaperDrawable(id: String): Int? =
        wallpapers.firstOrNull { it.id == id }?.drawableRes

    val defaultQuickNotes: List<String> = listOf(
        "Yoldayım, yaklaşık 10 dakika içinde oradayım.",
        "Araç kullanıyorum, müsait olunca dönüş yapacağım.",
        "Belirlenen konuma geldim, park ettim.",
        "Trafik yoğun, biraz gecikebilirim."
    )
}

data class CockpitConfig(
    val activePresetId: String = "night_drive",
    val useCustomColors: Boolean = false,
    val isLightTheme: Boolean = false,
    val customPrimaryHex: Long = 0xFF38BDF8,
    val customSecondaryHex: Long = 0xFF818CF8,
    val customBgHex: Long = 0xFF0A0E17,
    val customSurfaceHex: Long = 0xFF121A2A,
    val wallpaperId: String = "night_drive",
    val customWallpaperUri: String? = null,
    val wallpaperDim: Float = 0.42f,
    val cardOpacity: Float = 0.72f,
    val cornerRadiusDp: Int = 24,
    val borderGlow: Float = 0.20f,
    val ambientGlowEnabled: Boolean = true,
    val layoutMode: LayoutMode = LayoutMode.AUTO,
    val uiScale: Float = 1.0f,
    val widgetSpacingDp: Int = 12,
    val clock24h: Boolean = true,
    val showSeconds: Boolean = false,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val gaugeStyle: GaugeStyle = GaugeStyle.SPORT_ARC,
    val fontFamily: CockpitFont = CockpitFont.CHAKRA_PETCH,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val showDockLabels: Boolean = false,
    val unifiedHeroStage: Boolean = true,
    val heroShowDate: Boolean = true,
    val heroShowSpeedBar: Boolean = true,
    val widgetOrder: List<WidgetId> = listOf(
        WidgetId.CLOCK,
        WidgetId.SPEED,
        WidgetId.MEDIA,
        WidgetId.SHORTCUTS,
        WidgetId.COMPASS,
        WidgetId.NOTES,
        WidgetId.VEHICLE_INFO,
        WidgetId.CLIMATE
    ),
    val enabledWidgets: Set<WidgetId> = setOf(
        WidgetId.CLOCK,
        WidgetId.SPEED,
        WidgetId.MEDIA,
        WidgetId.SHORTCUTS,
        WidgetId.COMPASS
    ),
    val shortcutApps: List<DockAppId> = listOf(
        DockAppId.MAPS,
        DockAppId.PHONE,
        DockAppId.MESSAGES,
        DockAppId.BROWSER
    ),
    val shortcutItems: List<DockSlotConfig> = emptyList(),
    val dockApps: List<DockAppId> = listOf(
        DockAppId.HOME,
        DockAppId.MAPS,
        DockAppId.MUSIC,
        DockAppId.PHONE,
        DockAppId.THEMES,
        DockAppId.SETTINGS,
        DockAppId.STUDIO,
        DockAppId.APPS
    ),
    val dockItems: List<DockSlotConfig> = DockSlotConfig.defaultList(),
    val dockIconSizeDp: Int = 48,
    val driverName: String = "Sürücü",
    val carModel: String = "AKCA CAR Kokpit",
    val showGreeting: Boolean = true,
    val bootSplashEnabled: Boolean = true,
    val bootSplashDurationSec: Int = 5,
    val bootSplashMode: BootSplashMode = BootSplashMode.AKCA_LOGO,
    val bootSplashBrandId: String = "akca",
    val bootSplashCustomImageUri: String? = null,
    val bootSplashCustomScaleFit: Boolean = true,
    val bootSplashTitle: String = "Hoş Geldiniz",
    val bootSplashSubtitle: String = "İyi yolculuklar, güvenli sürüşler.",
    val bootSplashStyle: BootSplashStyle = BootSplashStyle.CINEMATIC,
    val bootSplashShowClock: Boolean = true,
    val screensaverEnabled: Boolean = true,
    val screensaverTimeoutSec: Int = 120,
    val screensaverStyle: ScreensaverStyle = ScreensaverStyle.CLOCK_LOGO,
    val screensaverDimLevel: Float = 0.25f,
    val screensaverShowLogo: Boolean = true,
    val screensaverShowDate: Boolean = true,
    val screensaverShowSeconds: Boolean = false,
    val screensaverBurnInShift: Boolean = true,
    val screensaverCustomImageUri: String? = null,
    val screensaverImageOpacity: Float = 0.55f,
    val screensaverImageFit: Boolean = false,
    val screensaverShowMusicInfo: Boolean = true,
    val defaultMusicAppPackage: String = "",
    val defaultMusicAppLabel: String = "",
    val nightDimmer: Float = 0f,
    val gpsSpeedEnabled: Boolean = false,
    val previewSpeedMode: Boolean = false,
    val previewSpeedKmh: Int = 92,
    val climateTempLeft: Float = 21.5f,
    val climateTempRight: Float = 22.0f,
    val climateFanLevel: Int = 2,
    val climateAcOn: Boolean = true,
    val clusterCenterMode: ClusterCenterMode = ClusterCenterMode.CAR_ROAD,
    val clusterBrandId: String = "akca",
    val clusterCustomLogoUri: String? = null,
    val clusterLogoScale: Float = 0.85f,
    val clusterShowRoad: Boolean = true,
    val clusterTextHex: Long = 0xFFFFFFFF
) {
    val effectiveShortcutItems: List<DockSlotConfig>
        get() = shortcutItems.ifEmpty { shortcutApps.map { DockSlotConfig.forBuiltIn(it) } }

    fun effectivePrimary(): Color {
        val preset = BuiltInCatalog.presetById(activePresetId)
        return Color(if (useCustomColors) customPrimaryHex else preset.primaryHex)
    }

    fun effectiveSecondary(): Color {
        val preset = BuiltInCatalog.presetById(activePresetId)
        return Color(if (useCustomColors) customSecondaryHex else preset.secondaryHex)
    }

    fun effectiveBg(): Color {
        val preset = BuiltInCatalog.presetById(activePresetId)
        return Color(if (useCustomColors) customBgHex else preset.backgroundHex)
    }

    fun effectiveSurface(): Color {
        val preset = BuiltInCatalog.presetById(activePresetId)
        return Color(if (useCustomColors) customSurfaceHex else preset.surfaceHex)
    }

    fun applyPreset(preset: ThemePreset): CockpitConfig = copy(
        activePresetId = preset.id,
        useCustomColors = preset.id.startsWith("ext_"),
        isLightTheme = preset.isLight,
        customPrimaryHex = preset.primaryHex,
        customSecondaryHex = preset.secondaryHex,
        customBgHex = preset.backgroundHex,
        customSurfaceHex = preset.surfaceHex,
        wallpaperId = preset.wallpaperId,
        gaugeStyle = preset.defaultGauge,
        fontFamily = preset.defaultFont,
        iconShape = preset.defaultIconShape,
        cornerRadiusDp = preset.defaultCornerRadius,
        borderGlow = preset.defaultGlow,
        cardOpacity = preset.defaultCardOpacity
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("activePresetId", activePresetId)
        put("useCustomColors", useCustomColors)
        put("isLightTheme", isLightTheme)
        put("customPrimaryHex", customPrimaryHex)
        put("customSecondaryHex", customSecondaryHex)
        put("customBgHex", customBgHex)
        put("customSurfaceHex", customSurfaceHex)
        put("wallpaperId", wallpaperId)
        put("customWallpaperUri", customWallpaperUri ?: "")
        put("wallpaperDim", wallpaperDim.toDouble())
        put("cardOpacity", cardOpacity.toDouble())
        put("cornerRadiusDp", cornerRadiusDp)
        put("borderGlow", borderGlow.toDouble())
        put("ambientGlowEnabled", ambientGlowEnabled)
        put("layoutMode", layoutMode.name)
        put("uiScale", uiScale.toDouble())
        put("widgetSpacingDp", widgetSpacingDp)
        put("clock24h", clock24h)
        put("showSeconds", showSeconds)
        put("speedUnit", speedUnit.name)
        put("gaugeStyle", gaugeStyle.name)
        put("fontFamily", fontFamily.name)
        put("iconShape", iconShape.name)
        put("dockPosition", dockPosition.name)
        put("showDockLabels", showDockLabels)
        put("unifiedHeroStage", unifiedHeroStage)
        put("heroShowDate", heroShowDate)
        put("heroShowSpeedBar", heroShowSpeedBar)
        put("widgetOrder", JSONArray(widgetOrder.map { it.name }))
        put("enabledWidgets", JSONArray(enabledWidgets.map { it.name }))
        put("shortcutApps", JSONArray(shortcutApps.map { it.name }))
        put("shortcutItems", JSONArray(shortcutItems.map { it.toJson(includeLocalUri = true) }))
        put("dockApps", JSONArray(dockApps.map { it.name }))
        put("dockItems", JSONArray(dockItems.map { it.toJson(includeLocalUri = true) }))
        put("dockIconSizeDp", dockIconSizeDp)
        put("driverName", driverName)
        put("carModel", carModel)
        put("showGreeting", showGreeting)
        put("bootSplashEnabled", bootSplashEnabled)
        put("bootSplashDurationSec", bootSplashDurationSec)
        put("bootSplashMode", bootSplashMode.name)
        put("bootSplashBrandId", bootSplashBrandId)
        put("bootSplashCustomImageUri", bootSplashCustomImageUri ?: "")
        put("bootSplashCustomScaleFit", bootSplashCustomScaleFit)
        put("bootSplashTitle", bootSplashTitle)
        put("bootSplashSubtitle", bootSplashSubtitle)
        put("bootSplashStyle", bootSplashStyle.name)
        put("bootSplashShowClock", bootSplashShowClock)
        put("screensaverEnabled", screensaverEnabled)
        put("screensaverTimeoutSec", screensaverTimeoutSec)
        put("screensaverStyle", screensaverStyle.name)
        put("screensaverDimLevel", screensaverDimLevel.toDouble())
        put("screensaverShowLogo", screensaverShowLogo)
        put("screensaverShowDate", screensaverShowDate)
        put("screensaverShowSeconds", screensaverShowSeconds)
        put("screensaverBurnInShift", screensaverBurnInShift)
        put("screensaverCustomImageUri", screensaverCustomImageUri ?: "")
        put("screensaverImageOpacity", screensaverImageOpacity.toDouble())
        put("screensaverImageFit", screensaverImageFit)
        put("screensaverShowMusicInfo", screensaverShowMusicInfo)
        put("defaultMusicAppPackage", defaultMusicAppPackage)
        put("defaultMusicAppLabel", defaultMusicAppLabel)
        put("nightDimmer", nightDimmer.toDouble())
        put("gpsSpeedEnabled", gpsSpeedEnabled)
        put("previewSpeedMode", previewSpeedMode)
        put("previewSpeedKmh", previewSpeedKmh)
        put("climateTempLeft", climateTempLeft.toDouble())
        put("climateTempRight", climateTempRight.toDouble())
        put("climateFanLevel", climateFanLevel)
        put("climateAcOn", climateAcOn)
        put("clusterCenterMode", clusterCenterMode.name)
        put("clusterBrandId", clusterBrandId)
        put("clusterCustomLogoUri", clusterCustomLogoUri ?: "")
        put("clusterLogoScale", clusterLogoScale.toDouble())
        put("clusterShowRoad", clusterShowRoad)
        put("clusterTextHex", clusterTextHex)
    }

    companion object {
        fun fromJson(json: JSONObject): CockpitConfig {
            val base = CockpitConfig()
            fun <T : Enum<T>> readEnum(key: String, values: Array<T>, fallback: T): T {
                val raw = json.optString(key, fallback.name)
                return values.firstOrNull { it.name == raw } ?: fallback
            }

            val parsedOrder = json.optJSONArray("widgetOrder")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        WidgetId.entries.firstOrNull { it.name == arr.optString(i) }?.let(::add)
                    }
                    WidgetId.entries.forEach { if (!contains(it)) add(it) }
                }
            } ?: base.widgetOrder

            val parsedEnabled = json.optJSONArray("enabledWidgets")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        WidgetId.entries.firstOrNull { it.name == arr.optString(i) }?.let(::add)
                    }
                }
            } ?: base.enabledWidgets

            val parsedShortcuts = json.optJSONArray("shortcutApps")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        DockAppId.entries.firstOrNull { it.name == arr.optString(i) }?.let(::add)
                    }
                }.ifEmpty { base.shortcutApps }
            } ?: base.shortcutApps

            val parsedShortcutItems = json.optJSONArray("shortcutItems")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { DockSlotConfig.fromJson(it) }?.let(::add)
                    }
                }
            } ?: emptyList()

            val parsedDock = json.optJSONArray("dockApps")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        DockAppId.entries.firstOrNull { it.name == arr.optString(i) }?.let(::add)
                    }
                }.ifEmpty { base.dockApps }
            } ?: base.dockApps

            val parsedDockItems = json.optJSONArray("dockItems")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { DockSlotConfig.fromJson(it) }?.let(::add)
                    }
                }.ifEmpty { null }
            } ?: parsedDock.map { DockSlotConfig.forBuiltIn(it) }.ifEmpty { DockSlotConfig.defaultList() }

            val rawCustomUri = json.optString("customWallpaperUri", "")

            return CockpitConfig(
                activePresetId = json.optString("activePresetId", base.activePresetId),
                useCustomColors = json.optBoolean("useCustomColors", base.useCustomColors),
                isLightTheme = json.optBoolean("isLightTheme", base.isLightTheme),
                customPrimaryHex = json.optLong("customPrimaryHex", base.customPrimaryHex),
                customSecondaryHex = json.optLong("customSecondaryHex", base.customSecondaryHex),
                customBgHex = json.optLong("customBgHex", base.customBgHex),
                customSurfaceHex = json.optLong("customSurfaceHex", base.customSurfaceHex),
                wallpaperId = json.optString("wallpaperId", base.wallpaperId),
                customWallpaperUri = rawCustomUri.ifBlank { null },
                wallpaperDim = json.optDouble("wallpaperDim", base.wallpaperDim.toDouble()).toFloat().coerceIn(0f, 0.85f),
                cardOpacity = json.optDouble("cardOpacity", base.cardOpacity.toDouble()).toFloat().coerceIn(0.35f, 1f),
                cornerRadiusDp = json.optInt("cornerRadiusDp", base.cornerRadiusDp).coerceIn(4, 32),
                borderGlow = json.optDouble("borderGlow", base.borderGlow.toDouble()).toFloat().coerceIn(0f, 1f),
                ambientGlowEnabled = json.optBoolean("ambientGlowEnabled", base.ambientGlowEnabled),
                layoutMode = readEnum("layoutMode", LayoutMode.entries.toTypedArray(), base.layoutMode),
                uiScale = json.optDouble("uiScale", base.uiScale.toDouble()).toFloat().coerceIn(0.85f, 1.2f),
                widgetSpacingDp = json.optInt("widgetSpacingDp", base.widgetSpacingDp).coerceIn(6, 20),
                clock24h = json.optBoolean("clock24h", base.clock24h),
                showSeconds = json.optBoolean("showSeconds", base.showSeconds),
                speedUnit = readEnum("speedUnit", SpeedUnit.entries.toTypedArray(), base.speedUnit),
                gaugeStyle = readEnum("gaugeStyle", GaugeStyle.entries.toTypedArray(), base.gaugeStyle),
                fontFamily = readEnum("fontFamily", CockpitFont.entries.toTypedArray(), base.fontFamily),
                iconShape = readEnum("iconShape", IconShapeStyle.entries.toTypedArray(), base.iconShape),
                dockPosition = readEnum("dockPosition", DockPosition.entries.toTypedArray(), base.dockPosition),
                showDockLabels = json.optBoolean("showDockLabels", base.showDockLabels),
                unifiedHeroStage = json.optBoolean("unifiedHeroStage", base.unifiedHeroStage),
                heroShowDate = json.optBoolean("heroShowDate", base.heroShowDate),
                heroShowSpeedBar = json.optBoolean("heroShowSpeedBar", base.heroShowSpeedBar),
                widgetOrder = parsedOrder,
                enabledWidgets = parsedEnabled,
                shortcutApps = parsedShortcuts,
                shortcutItems = parsedShortcutItems,
                dockApps = parsedDock,
                dockItems = parsedDockItems,
                dockIconSizeDp = json.optInt("dockIconSizeDp", base.dockIconSizeDp).coerceIn(40, 68),
                driverName = json.optString("driverName", base.driverName).take(24),
                carModel = json.optString("carModel", base.carModel).take(32),
                showGreeting = json.optBoolean("showGreeting", base.showGreeting),
                bootSplashEnabled = json.optBoolean("bootSplashEnabled", base.bootSplashEnabled),
                bootSplashDurationSec = json.optInt("bootSplashDurationSec", base.bootSplashDurationSec).coerceIn(2, 15),
                bootSplashMode = readEnum("bootSplashMode", BootSplashMode.entries.toTypedArray(), base.bootSplashMode),
                bootSplashBrandId = json.optString("bootSplashBrandId", base.bootSplashBrandId).ifBlank { "akca" },
                bootSplashCustomImageUri = json.optString("bootSplashCustomImageUri", "").ifBlank { null },
                bootSplashCustomScaleFit = json.optBoolean("bootSplashCustomScaleFit", base.bootSplashCustomScaleFit),
                bootSplashTitle = json.optString("bootSplashTitle", base.bootSplashTitle).take(40),
                bootSplashSubtitle = json.optString("bootSplashSubtitle", base.bootSplashSubtitle).take(90),
                bootSplashStyle = readEnum("bootSplashStyle", BootSplashStyle.entries.toTypedArray(), base.bootSplashStyle),
                bootSplashShowClock = json.optBoolean("bootSplashShowClock", base.bootSplashShowClock),
                screensaverEnabled = json.optBoolean("screensaverEnabled", base.screensaverEnabled),
                screensaverTimeoutSec = json.optInt("screensaverTimeoutSec", base.screensaverTimeoutSec).coerceIn(15, 900),
                screensaverStyle = readEnum("screensaverStyle", ScreensaverStyle.entries.toTypedArray(), base.screensaverStyle),
                screensaverDimLevel = json.optDouble("screensaverDimLevel", base.screensaverDimLevel.toDouble()).toFloat().coerceIn(0f, 0.75f),
                screensaverShowLogo = json.optBoolean("screensaverShowLogo", base.screensaverShowLogo),
                screensaverShowDate = json.optBoolean("screensaverShowDate", base.screensaverShowDate),
                screensaverShowSeconds = json.optBoolean("screensaverShowSeconds", base.screensaverShowSeconds),
                screensaverBurnInShift = json.optBoolean("screensaverBurnInShift", base.screensaverBurnInShift),
                screensaverCustomImageUri = json.optString("screensaverCustomImageUri", "").ifBlank { null },
                screensaverImageOpacity = json.optDouble("screensaverImageOpacity", base.screensaverImageOpacity.toDouble()).toFloat().coerceIn(0.15f, 1f),
                screensaverImageFit = json.optBoolean("screensaverImageFit", base.screensaverImageFit),
                screensaverShowMusicInfo = json.optBoolean("screensaverShowMusicInfo", base.screensaverShowMusicInfo),
                defaultMusicAppPackage = json.optString("defaultMusicAppPackage", base.defaultMusicAppPackage),
                defaultMusicAppLabel = json.optString("defaultMusicAppLabel", base.defaultMusicAppLabel).take(40),
                nightDimmer = json.optDouble("nightDimmer", base.nightDimmer.toDouble()).toFloat().coerceIn(0f, 0.7f),
                gpsSpeedEnabled = json.optBoolean("gpsSpeedEnabled", base.gpsSpeedEnabled),
                previewSpeedMode = json.optBoolean("previewSpeedMode", base.previewSpeedMode),
                previewSpeedKmh = json.optInt("previewSpeedKmh", base.previewSpeedKmh).coerceIn(0, 260),
                climateTempLeft = json.optDouble("climateTempLeft", base.climateTempLeft.toDouble()).toFloat().coerceIn(16f, 30f),
                climateTempRight = json.optDouble("climateTempRight", base.climateTempRight.toDouble()).toFloat().coerceIn(16f, 30f),
                climateFanLevel = json.optInt("climateFanLevel", base.climateFanLevel).coerceIn(0, 5),
                climateAcOn = json.optBoolean("climateAcOn", base.climateAcOn),
                clusterCenterMode = readEnum("clusterCenterMode", ClusterCenterMode.entries.toTypedArray(), base.clusterCenterMode),
                clusterBrandId = json.optString("clusterBrandId", base.clusterBrandId).ifBlank { "akca" },
                clusterCustomLogoUri = json.optString("clusterCustomLogoUri", "").ifBlank { null },
                clusterLogoScale = json.optDouble("clusterLogoScale", base.clusterLogoScale.toDouble()).toFloat().coerceIn(0.45f, 1.25f),
                clusterShowRoad = json.optBoolean("clusterShowRoad", base.clusterShowRoad),
                clusterTextHex = json.optLong("clusterTextHex", base.clusterTextHex)
            )
        }
    }
}

object PresetShareCodec {
    private const val PREFIX = "AD1:"

    fun encode(config: CockpitConfig): String {
        val safeJson = config.toJson().apply {
            remove("customWallpaperUri")
            remove("bootSplashCustomImageUri")
            remove("screensaverCustomImageUri")
            remove("clusterCustomLogoUri")
            remove("gpsSpeedEnabled")
            remove("previewSpeedMode")
            put("shortcutItems", JSONArray(config.shortcutItems.map { it.toJson(includeLocalUri = false) }))
            put("dockItems", JSONArray(config.dockItems.map { it.toJson(includeLocalUri = false) }))
        }.toString()
        val encoded = Base64.encodeToString(
            safeJson.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        return PREFIX + encoded
    }

    fun decode(code: String): CockpitConfig? = runCatching {
        val trimmed = code.trim()
        require(trimmed.startsWith(PREFIX))
        val raw = Base64.decode(trimmed.removePrefix(PREFIX), Base64.DEFAULT)
        val json = JSONObject(String(raw, Charsets.UTF_8))
        CockpitConfig.fromJson(json)
    }.getOrNull()
}

data class GpsTelemetry(
    val hasPermission: Boolean = false,
    val isTracking: Boolean = false,
    val hasFix: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val speedMps: Float = 0f,
    val altitudeMeters: Double = 0.0,
    val bearingDegrees: Float = 0f,
    val accuracyMeters: Float = 0f,
    val statusText: String = "GPS Kapalı"
)
