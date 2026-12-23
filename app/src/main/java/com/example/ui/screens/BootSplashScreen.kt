package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BootSplashMode
import com.example.model.BootSplashStyle
import com.example.model.CockpitConfig
import com.example.ui.components.CarBrandCatalog
import com.example.ui.components.CarBrandLogoGraphic
import com.example.ui.theme.LocalCockpitTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BootSplashScreen(
    config: CockpitConfig,
    currentTimeMillis: Long,
    onFinished: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val totalSec = config.bootSplashDurationSec.coerceIn(2, 15)
    val totalMs = totalSec * 1000L

    val logoAlpha = remember { Animatable(0.35f) }
    val logoScale = remember { Animatable(0.90f) }
    val textAlpha = remember { Animatable(0.20f) }
    val progress = remember { Animatable(0f) }
    var remainingSec by remember(totalSec) { mutableIntStateOf(totalSec) }

    LaunchedEffect(totalSec) {
        logoAlpha.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(totalSec) {
        logoScale.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(totalSec) {
        delay(80L)
        textAlpha.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(totalSec) {
        progress.animateTo(1f, animationSpec = tween(totalMs.toInt(), easing = LinearEasing))
    }
    LaunchedEffect(totalSec) {
        for (sec in totalSec downTo 1) {
            remainingSec = sec
            delay(1000L)
        }
        onFinished()
    }

    val isDarkBg = config.bootSplashStyle != BootSplashStyle.MINIMAL || !tokens.isLight
    val baseBg = when (config.bootSplashStyle) {
        BootSplashStyle.CINEMATIC -> Color(0xFF060A11)
        BootSplashStyle.GLOW -> Color(0xFF040810)
        BootSplashStyle.MINIMAL -> tokens.background
    }
    val primaryText = if (isDarkBg) Color(0xFFF1F5F9) else tokens.onSurface
    val mutedText = if (isDarkBg) Color(0xFF94A3B8) else tokens.muted
    val timeStr = remember(currentTimeMillis / 1000, config.clock24h) {
        SimpleDateFormat(if (config.clock24h) "HH:mm" else "hh:mm", Locale.forLanguageTag("tr-TR"))
            .format(Date(currentTimeMillis))
    }
    val dateStr = remember(currentTimeMillis / 60000) {
        SimpleDateFormat("d MMMM EEEE", Locale.forLanguageTag("tr-TR"))
            .format(Date(currentTimeMillis))
            .replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr-TR")) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBg)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished
            )
            .testTag("boot_splash_overlay")
    ) {
        // Full-bleed background glow for Cinematic / Glow modes
        if (config.bootSplashStyle != BootSplashStyle.MINIMAL) {
            val glowAlpha = if (config.bootSplashStyle == BootSplashStyle.GLOW) 0.34f else 0.18f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tokens.primary.copy(alpha = glowAlpha),
                                tokens.secondary.copy(alpha = glowAlpha * 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Optional blurred backdrop when custom image is chosen in Cinematic mode
        if (config.bootSplashMode == BootSplashMode.CUSTOM_IMAGE && !config.bootSplashCustomImageUri.isNullOrBlank()) {
            AsyncImage(
                model = config.bootSplashCustomImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.18f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            val isWide = maxWidth > maxHeight
            val emblemSize = if (isWide) 156.dp else 142.dp

            // Top bar: clock + skip pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.bootSplashShowClock) {
                    Column {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.titleLarge,
                            color = primaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Surface(
                    onClick = onFinished,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = if (isDarkBg) 0.1f else 0.0f),
                    border = BorderStroke(0.75.dp, mutedText.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("boot_splash_skip_button")
                ) {
                    Text(
                        text = "Geç • $remainingSec sn",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Center hero welcome stage
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(if (isWide) 0.72f else 0.92f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (config.bootSplashMode != BootSplashMode.TEXT_ONLY) {
                    Box(
                        modifier = Modifier
                            .scale(logoScale.value)
                            .alpha(logoAlpha.value),
                        contentAlignment = Alignment.Center
                    ) {
                        if (config.bootSplashStyle == BootSplashStyle.GLOW) {
                            Box(
                                modifier = Modifier
                                    .size(emblemSize + 44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(tokens.primary.copy(alpha = 0.32f), Color.Transparent)
                                        )
                                    )
                            )
                        }

                        when (config.bootSplashMode) {
                            BootSplashMode.AKCA_LOGO -> {
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.2.dp, tokens.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(emblemSize)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_akca_logo),
                                        contentDescription = "AKCA CAR",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                                    )
                                }
                            }
                            BootSplashMode.BRAND_LOGO -> {
                                val brand = CarBrandCatalog.byId(config.bootSplashBrandId)
                                CarBrandLogoGraphic(
                                    brandId = brand.id,
                                    tint = primaryText,
                                    accent = tokens.primary,
                                    modifier = Modifier.size(
                                        width = if (isWide) 260.dp else 228.dp,
                                        height = if (isWide) 168.dp else 156.dp
                                    )
                                )
                            }
                            BootSplashMode.CUSTOM_IMAGE -> {
                                if (!config.bootSplashCustomImageUri.isNullOrBlank()) {
                                    if (config.bootSplashCustomScaleFit) {
                                        AsyncImage(
                                            model = config.bootSplashCustomImageUri,
                                            contentDescription = "Özel Açılış Logosu",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(emblemSize + 36.dp)
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(28.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.2.dp, tokens.primary.copy(alpha = 0.45f)),
                                            modifier = Modifier.size(emblemSize)
                                        ) {
                                            AsyncImage(
                                                model = config.bootSplashCustomImageUri,
                                                contentDescription = "Özel Açılış Görseli",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                                            )
                                        }
                                    }
                                } else {
                                    CarBrandLogoGraphic(
                                        brandId = "akca",
                                        tint = primaryText,
                                        accent = tokens.primary,
                                        modifier = Modifier.size(emblemSize)
                                    )
                                }
                            }
                            BootSplashMode.TEXT_ONLY -> Unit
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isWide) 18.dp else 24.dp))
                }

                Column(
                    modifier = Modifier.alpha(textAlpha.value),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val titleText = config.bootSplashTitle.trim().ifBlank { "Hoş Geldiniz" }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = if (isWide) 34.sp else 30.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = primaryText,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subtitle = config.bootSplashSubtitle.trim()
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = mutedText,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val brandTag = when (config.bootSplashMode) {
                        BootSplashMode.BRAND_LOGO -> CarBrandCatalog.byId(config.bootSplashBrandId).name
                        BootSplashMode.AKCA_LOGO -> config.carModel
                        else -> config.carModel
                    }
                    if (brandTag.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tokens.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "$brandTag  •  ${config.driverName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Bottom hairline countdown bar
            Column(
                modifier = Modifier
                    .fillMaxWidth(if (isWide) 0.5f else 0.72f)
                    .align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(mutedText.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(tokens.primary, tokens.secondary)))
                    )
                }
                Text(
                    text = "Başlamak için herhangi bir yere dokunun",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText.copy(alpha = 0.75f)
                )
            }
        }
    }
}
