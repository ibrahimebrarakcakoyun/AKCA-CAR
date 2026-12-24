package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.BootSplashMode
import com.example.model.CockpitConfig
import com.example.model.GpsTelemetry
import com.example.model.ScreensaverStyle
import com.example.model.SpeedUnit
import com.example.system.NowPlayingInfo
import com.example.ui.components.CarBrandLogoGraphic
import com.example.ui.theme.LocalCockpitTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ScreensaverOverlay(
    config: CockpitConfig,
    gpsTelemetry: GpsTelemetry,
    currentTimeMillis: Long,
    nowPlaying: NowPlayingInfo = NowPlayingInfo(),
    onWake: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

    // Subtle periodic offset shift to reduce OLED burn-in on long drives
    var shiftStep by remember { mutableIntStateOf(0) }
    val hintAlpha = remember { Animatable(0.75f) }

    LaunchedEffect(config.screensaverBurnInShift) {
        if (!config.screensaverBurnInShift) {
            shiftStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(30_000L)
            shiftStep = (shiftStep + 1) % 8
        }
    }

    LaunchedEffect(Unit) {
        delay(4_500L)
        hintAlpha.animateTo(0.24f, animationSpec = tween(1_200, easing = FastOutSlowInEasing))
    }

    val targetX = if (config.screensaverBurnInShift) {
        when (shiftStep) {
            1, 7 -> 10.dp
            3, 5 -> (-10).dp
            else -> 0.dp
        }
    } else 0.dp
    val targetY = if (config.screensaverBurnInShift) {
        when (shiftStep) {
            2, 3 -> 7.dp
            6, 7 -> (-7).dp
            else -> 0.dp
        }
    } else 0.dp

    val offsetX by animateDpAsState(targetValue = targetX, animationSpec = tween(1400), label = "burnin_x")
    val offsetY by animateDpAsState(targetValue = targetY, animationSpec = tween(1400), label = "burnin_y")

    val timePattern = remember(config.clock24h, config.screensaverShowSeconds) {
        when {
            config.clock24h && config.screensaverShowSeconds -> "HH:mm:ss"
            config.clock24h -> "HH:mm"
            config.screensaverShowSeconds -> "hh:mm:ss"
            else -> "hh:mm"
        }
    }
    val timeText = remember(currentTimeMillis / 1000L, timePattern) {
        SimpleDateFormat(timePattern, trLocale).format(Date(currentTimeMillis))
    }
    val dateText = remember(currentTimeMillis / 60_000L) {
        SimpleDateFormat("d MMMM EEEE", trLocale)
            .format(Date(currentTimeMillis))
            .replaceFirstChar { it.titlecase(trLocale) }
    }
    val speedValue = remember(
        gpsTelemetry.speedMps,
        gpsTelemetry.hasFix,
        config.previewSpeedMode,
        config.previewSpeedKmh,
        config.speedUnit,
        config.speedOffsetPercent
    ) {
        val rawKmh = when {
            config.previewSpeedMode -> config.previewSpeedKmh.toFloat()
            gpsTelemetry.hasFix -> gpsTelemetry.speedMps * 3.6f
            else -> 0f
        }
        val kmh = config.applySpeedOffset(rawKmh)
        if (config.speedUnit == SpeedUnit.MPH) (kmh * 0.621371f).roundToInt() else kmh.roundToInt()
    }
    val unitLabel = if (config.speedUnit == SpeedUnit.MPH) "mph" else "km/s"

    val showLogoBlock = config.screensaverShowLogo && config.screensaverStyle != ScreensaverStyle.BIG_CLOCK
    val showClockBlock = config.screensaverStyle != ScreensaverStyle.LOGO_ONLY
    val showSpeedBlock = config.screensaverStyle == ScreensaverStyle.SPEED_CLOCK
    val hasCustomImage = !config.screensaverCustomImageUri.isNullOrBlank()
    val showMusicBadge = config.screensaverShowMusicInfo && nowPlaying.hasTrackInfo
    val independentText = config.screensaverCustomText.trim()
    val customTextSize = config.screensaverTextSizeSp.coerceIn(14, 52).sp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020408))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onWake
            )
            .testTag("screensaver_overlay")
    ) {
        // Optional user-selected background image with smooth readability scrim
        if (hasCustomImage) {
            AsyncImage(
                model = config.screensaverCustomImageUri,
                contentDescription = "Ekran Koruyucu Arka Planı",
                contentScale = if (config.screensaverImageFit) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(config.screensaverImageOpacity.coerceIn(0.15f, 1f))
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF020408).copy(alpha = 0.55f),
                                Color(0xFF020408).copy(alpha = 0.30f),
                                Color(0xFF020408).copy(alpha = 0.68f)
                            )
                        )
                    )
            )
        } else {
            // Subtle ambient aura tinted with the active cockpit color
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tokens.primary.copy(alpha = 0.14f),
                                tokens.secondary.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 22.dp)
        ) {
            val isWide = maxWidth > maxHeight
            val clockSize = when {
                config.screensaverStyle == ScreensaverStyle.BIG_CLOCK && isWide -> 118.sp
                config.screensaverStyle == ScreensaverStyle.BIG_CLOCK -> 84.sp
                config.screensaverShowSeconds && isWide -> 76.sp
                config.screensaverShowSeconds -> 56.sp
                isWide -> 92.sp
                else -> 72.sp
            }

            if (config.screensaverFreePosition) {
                // Free positioning mode: place clock & independent custom text anywhere on screen
                val areaW = maxWidth
                val areaH = maxHeight
                if (showLogoBlock && !showSpeedBlock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = offsetX, y = offsetY)
                            .alpha(if (hasCustomImage) 0.45f else 0.72f)
                    ) {
                        ScreensaverBrandLogo(
                            config = config,
                            tint = Color(0xFFE2E8F0),
                            accent = tokens.primary,
                            widthDp = if (config.screensaverStyle == ScreensaverStyle.LOGO_ONLY) 220 else 150,
                            heightDp = if (config.screensaverStyle == ScreensaverStyle.LOGO_ONLY) 150 else 104
                        )
                    }
                }
                if (showClockBlock) {
                    val cx = ((config.screensaverClockPosX.coerceIn(0.12f, 0.88f) - 0.5f) * areaW.value).dp + offsetX
                    val cy = ((config.screensaverClockPosY.coerceIn(0.10f, 0.88f) - 0.5f) * areaH.value).dp + offsetY
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = cx, y = cy),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = timeText,
                            fontFamily = tokens.displayFont,
                            fontSize = (clockSize.value * 0.82f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9),
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center
                        )
                        if (config.screensaverShowDate) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )
                        }
                        if (showSpeedBlock) {
                            Text(
                                text = "$speedValue $unitLabel",
                                fontFamily = tokens.displayFont,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primary
                            )
                        }
                    }
                }
                if (independentText.isNotEmpty()) {
                    val tx = ((config.screensaverTextPosX.coerceIn(0.10f, 0.90f) - 0.5f) * areaW.value).dp + offsetX
                    val ty = ((config.screensaverTextPosY.coerceIn(0.08f, 0.90f) - 0.5f) * areaH.value).dp + offsetY
                    Text(
                        text = independentText,
                        fontFamily = tokens.displayFont,
                        fontSize = customTextSize,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = tx, y = ty)
                            .widthIn(max = areaW * 0.86f)
                    )
                }
                if (showMusicBadge) {
                    ScreensaverNowPlayingPill(
                        nowPlaying = nowPlaying,
                        accent = tokens.primary,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 26.dp)
                            .widthIn(max = if (isWide) 460.dp else 340.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = offsetX, y = offsetY),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 16.dp)
                ) {
                    if (isWide && showClockBlock && (showLogoBlock || showSpeedBlock)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(44.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showLogoBlock && !showSpeedBlock) {
                                ScreensaverBrandLogo(config = config, tint = Color(0xFFE2E8F0), accent = tokens.primary, widthDp = 190, heightDp = 132)
                            }
                            if (showSpeedBlock) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$speedValue",
                                        fontFamily = tokens.displayFont,
                                        fontSize = 82.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.primary
                                    )
                                    Text(
                                        text = unitLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFF94A3B8)
                                    )
                                    if (config.screensaverShowLogo) {
                                        Spacer(Modifier.height(10.dp))
                                        ScreensaverBrandLogo(config = config, tint = Color(0xFFE2E8F0), accent = tokens.primary, widthDp = 96, heightDp = 56)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(108.dp)
                                        .background(Color.White.copy(alpha = 0.14f))
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeText,
                                    fontFamily = tokens.displayFont,
                                    fontSize = clockSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F5F9),
                                    letterSpacing = 2.sp
                                )
                                if (config.screensaverShowDate) {
                                    Text(
                                        text = dateText,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                                if (independentText.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = independentText,
                                        fontFamily = tokens.displayFont,
                                        fontSize = customTextSize,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (!showMusicBadge && config.bootSplashSubtitle.isNotBlank() && config.screensaverStyle == ScreensaverStyle.CLOCK_LOGO) {
                                    Spacer(Modifier.height(12.dp))
                                    ScreensaverTagPill(text = config.bootSplashSubtitle, accent = tokens.primary)
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (showLogoBlock) {
                                val lw = if (config.screensaverStyle == ScreensaverStyle.LOGO_ONLY) 240 else 170
                                val lh = if (config.screensaverStyle == ScreensaverStyle.LOGO_ONLY) 168 else 112
                                ScreensaverBrandLogo(config = config, tint = Color(0xFFE2E8F0), accent = tokens.primary, widthDp = lw, heightDp = lh)
                            }
                            if (showClockBlock) {
                                Text(
                                    text = timeText,
                                    fontFamily = tokens.displayFont,
                                    fontSize = clockSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F5F9),
                                    letterSpacing = 2.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (showSpeedBlock) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$speedValue",
                                        fontFamily = tokens.displayFont,
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.primary
                                    )
                                    Text(
                                        text = unitLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color(0xFFCBD5E1),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            }
                            if (config.screensaverShowDate && showClockBlock) {
                                Text(
                                    text = dateText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFCBD5E1),
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (independentText.isNotEmpty()) {
                                Text(
                                    text = independentText,
                                    fontFamily = tokens.displayFont,
                                    fontSize = customTextSize,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.primary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (config.screensaverStyle == ScreensaverStyle.LOGO_ONLY) {
                                val title = config.bootSplashTitle.trim().ifBlank { config.carModel }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (independentText.isEmpty()) {
                                val subtitle = config.bootSplashSubtitle.trim()
                                if (!showMusicBadge && subtitle.isNotEmpty() && config.screensaverStyle != ScreensaverStyle.BIG_CLOCK) {
                                    ScreensaverTagPill(text = subtitle, accent = tokens.primary)
                                }
                            }
                        }
                    }

                    // Live now-playing music pill
                    if (showMusicBadge) {
                        ScreensaverNowPlayingPill(
                            nowPlaying = nowPlaying,
                            accent = tokens.primary,
                            modifier = Modifier.widthIn(max = if (isWide) 480.dp else 360.dp)
                        )
                    }
                }
            }

            // Quiet wake hint at the bottom
            Text(
                text = "Uyanmak için ekrana dokunun",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF94A3B8),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .alpha(hintAlpha.value)
            )
        }

        // Extra OLED night dimming layer
        if (config.screensaverDimLevel > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = config.screensaverDimLevel.coerceIn(0f, 0.75f)))
            )
        }
    }
}

@Composable
private fun ScreensaverNowPlayingPill(
    nowPlaying: NowPlayingInfo,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ss_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "ss_eq_phase"
    )
    val artBitmap = remember(nowPlaying.albumArt) {
        nowPlaying.albumArt?.asImageBitmap()
    }
    val secondaryLine = nowPlaying.subtitleText.ifBlank {
        if (nowPlaying.isPlaying) "Çalıyor" else "Duraklatıldı"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A0F1A).copy(alpha = 0.72f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier.testTag("screensaver_now_playing_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (artBitmap != null) {
                Image(
                    bitmap = artBitmap,
                    contentDescription = "Albüm Kapağı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = nowPlaying.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = secondaryLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(16.dp)
            ) {
                repeat(4) { i ->
                    val frac = if (nowPlaying.isPlaying) {
                        0.28f + 0.72f * ((sin(phase + i * 1.2f) + 1f) / 2f)
                    } else 0.25f
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((16f * frac).dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreensaverBrandLogo(
    config: CockpitConfig,
    tint: Color,
    accent: Color,
    widthDp: Int,
    heightDp: Int
) {
    val brandId = if (config.bootSplashMode == BootSplashMode.AKCA_LOGO) "akca" else config.bootSplashBrandId
    if (config.bootSplashMode == BootSplashMode.CUSTOM_IMAGE && !config.bootSplashCustomImageUri.isNullOrBlank()) {
        AsyncImage(
            model = config.bootSplashCustomImageUri,
            contentDescription = "Ekran Koruyucu Logosu",
            contentScale = if (config.bootSplashCustomScaleFit) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier
                .size(width = widthDp.dp, height = heightDp.dp)
                .let { if (config.bootSplashCustomScaleFit) it else it.clip(RoundedCornerShape(24.dp)) }
        )
    } else {
        CarBrandLogoGraphic(
            brandId = brandId,
            tint = tint,
            accent = accent,
            modifier = Modifier.size(width = widthDp.dp, height = heightDp.dp),
            cornerRadius = 24.dp
        )
    }
}

@Composable
private fun ScreensaverTagPill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accent.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
        )
    }
}
