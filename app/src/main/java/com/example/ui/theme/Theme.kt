package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CockpitConfig
import com.example.model.CockpitFont

@Immutable
data class CockpitVisualTokens(
    val primary: Color = NightDrivePrimary,
    val secondary: Color = NightDriveSecondary,
    val background: Color = NightDriveBg,
    val surface: Color = NightDriveSurface,
    val onSurface: Color = NightDriveOnDark,
    val muted: Color = NightDriveMuted,
    val isLight: Boolean = false,
    val cardOpacity: Float = 0.78f,
    val cornerRadius: Dp = 20.dp,
    val borderGlow: Float = 0.45f,
    val ambientGlowEnabled: Boolean = true,
    val uiScale: Float = 1.0f,
    val widgetSpacing: Dp = 12.dp,
    val displayFont: FontFamily = ChakraPetchFamily
)

val LocalCockpitTokens = staticCompositionLocalOf { CockpitVisualTokens() }

fun fontFamilyFor(font: CockpitFont): FontFamily = when (font) {
    CockpitFont.CHAKRA_PETCH -> ChakraPetchFamily
    CockpitFont.INTER -> InterFamily
    CockpitFont.ORBITRON -> OrbitronFamily
    CockpitFont.JETBRAINS_MONO -> JetBrainsMonoFamily
}

@Composable
fun AkcaCarTheme(
    config: CockpitConfig = CockpitConfig(),
    content: @Composable () -> Unit
) {
    val primary = config.effectivePrimary()
    val secondary = config.effectiveSecondary()
    val bg = config.effectiveBg()
    val surface = config.effectiveSurface()
    val isLight = bg.luminance() > 0.5f

    val onSurface = if (isLight) DaylightOnLight else NightDriveOnDark
    val muted = if (isLight) DaylightMuted else NightDriveMuted
    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF0A0E17) else Color(0xFFFFFFFF)
    val surfaceVariant = if (isLight) Color(0xFFE6EAF2) else surface.copy(alpha = 0.92f)
    val outline = if (isLight) Color(0xFFCBD5E1) else primary.copy(alpha = 0.25f)

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = Color.White,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = muted,
            outline = outline,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary
        )
    } else {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = Color.Black,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = muted,
            outline = outline,
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = primary
        )
    }

    val displayFont = fontFamilyFor(config.fontFamily)
    val radius = config.cornerRadiusDp.dp
    val shapes = Shapes(
        small = RoundedCornerShape((radius * 0.5f).coerceAtLeast(4.dp)),
        medium = RoundedCornerShape((radius * 0.8f).coerceAtLeast(6.dp)),
        large = RoundedCornerShape(radius),
        extraLarge = RoundedCornerShape((radius * 1.2f).coerceAtLeast(10.dp))
    )

    val tokens = CockpitVisualTokens(
        primary = primary,
        secondary = secondary,
        background = bg,
        surface = surface,
        onSurface = onSurface,
        muted = muted,
        isLight = isLight,
        cardOpacity = config.cardOpacity,
        cornerRadius = radius,
        borderGlow = config.borderGlow,
        ambientGlowEnabled = config.ambientGlowEnabled,
        uiScale = config.uiScale,
        widgetSpacing = config.widgetSpacingDp.dp,
        displayFont = displayFont
    )

    CompositionLocalProvider(LocalCockpitTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildCockpitTypography(displayFont, InterFamily),
            shapes = shapes,
            content = content
        )
    }
}
