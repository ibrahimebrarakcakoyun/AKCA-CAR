package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CockpitConfig
import com.example.model.DockAppId
import com.example.model.DockSlotConfig
import com.example.model.GaugeStyle
import com.example.model.GpsTelemetry
import com.example.model.SpeedUnit
import com.example.system.NowPlayingInfo
import com.example.ui.screens.rememberInstalledAppIcon
import com.example.ui.theme.LocalCockpitTokens
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val trLocale: Locale = Locale.forLanguageTag("tr-TR")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CockpitCard(
    modifier: Modifier = Modifier,
    contentPadding: Int = 14,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val shape = RoundedCornerShape(tokens.cornerRadius)
    val borderColor = if (tokens.isLight) {
        Color.Black.copy(alpha = 0.06f + tokens.borderGlow * 0.14f)
    } else {
        Color.White.copy(alpha = 0.07f).let { base ->
            if (tokens.borderGlow > 0.35f) tokens.primary.copy(alpha = 0.12f + tokens.borderGlow * 0.30f) else base
        }
    }
    val containerColor = tokens.surface.copy(alpha = tokens.cardOpacity)
    val clickMod = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
    } else Modifier

    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = containerColor,
        border = BorderStroke(
            width = if (tokens.borderGlow > 0.7f) 1.2.dp else 0.75.dp,
            color = borderColor
        ),
        tonalElevation = 1.dp
    ) {
        Box(
            modifier = Modifier.padding(contentPadding.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            content()
        }
    }
}

@Composable
fun ClockDateWidget(
    config: CockpitConfig,
    currentTimeMillis: Long,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    val timeStr = remember(currentTimeMillis / 1000, config.clock24h, config.showSeconds) {
        formatClockTime(currentTimeMillis, config.clock24h, config.showSeconds)
    }
    val dateStr = remember(currentTimeMillis / 60000) {
        formatTurkishDate(currentTimeMillis, "EEEE, d MMMM")
    }

    CockpitCard(modifier = modifier.fillMaxWidth(), onLongClick = onLongClick) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isShort = maxHeight < 110.dp
            val fontSize = (if (isShort) 34f else 44f) * tokens.uiScale
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center
            ) {
                if (config.showGreeting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(tokens.primary)
                        )
                        Text(
                            text = "${config.carModel} • ${config.driverName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(if (isShort) 2.dp else 4.dp))
                }
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = fontSize.coerceIn(28f, 56f).sp,
                        lineHeight = (fontSize * 1.08f).coerceIn(30f, 60f).sp
                    ),
                    color = tokens.onSurface,
                    maxLines = 1
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SpeedGaugeWidget(
    config: CockpitConfig,
    gps: GpsTelemetry,
    onRequestGps: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    effectiveLimitKmh: Int? = null,
    isOverspeed: Boolean = false,
    overrideSpeedKmh: Float? = null,
    gearText: String = "",
    isGearEstimated: Boolean = false
) {
    val tokens = LocalCockpitTokens.current
    val isPreview = config.previewSpeedMode
    val rawSpeedKmh = when {
        isPreview -> config.previewSpeedKmh.toFloat()
        overrideSpeedKmh != null -> overrideSpeedKmh
        gps.hasFix -> gps.speedMps * 3.6f
        else -> 0f
    }
    val hasSpeedSource = isPreview || overrideSpeedKmh != null || gps.hasFix
    val calibratedKmh = config.applySpeedOffset(rawSpeedKmh)
    val displaySpeed = if (config.speedUnit == SpeedUnit.KMH) {
        calibratedKmh
    } else {
        calibratedKmh * 0.621371f
    }
    val animatedSpeed by animateFloatAsState(
        targetValue = displaySpeed,
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.8f),
        label = "speed_anim"
    )
    val maxGauge = if (config.speedUnit == SpeedUnit.KMH) 220f else 140f
    val fraction = (animatedSpeed / maxGauge).coerceIn(0f, 1f)
    val speedLabel = if (!hasSpeedSource) "--" else animatedSpeed.roundToInt().toString()

    CockpitCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("speed_gauge_card"),
        onClick = { if (!gps.isTracking && !isPreview) onRequestGps() },
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (gps.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                        contentDescription = null,
                        tint = when {
                            isPreview -> StatusAmber
                            gps.hasFix -> StatusGreen
                            else -> tokens.muted
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isPreview) "ÖNİZLEME" else gps.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isPreview -> StatusAmber
                            gps.hasFix -> StatusGreen
                            else -> tokens.muted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = config.speedUnit.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.primary
                    )
                    if (config.speedLimitEnabled && effectiveLimitKmh != null) {
                        SpeedLimitSignBadge(
                            limitKmh = effectiveLimitKmh,
                            roadLabel = "",
                            isOverspeed = isOverspeed,
                            sizeDp = 36.dp
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val gaugeDim = minOf(maxWidth, maxHeight).coerceIn(84.dp, 220.dp)
                val fontScaled = (gaugeDim.value * 0.28f * tokens.uiScale).coerceIn(28f, 68f).sp

                when (config.gaugeStyle) {
                    GaugeStyle.DIGITAL_MINIMAL -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = (fontScaled.value * 1.25f).coerceIn(32f, 76f).sp
                                    ),
                                    color = tokens.onSurface,
                                    maxLines = 1
                                )
                                if (gearText.isNotBlank()) {
                                    GearBadgePill(
                                        gearText = gearText,
                                        isEstimated = isGearEstimated,
                                        accent = tokens.primary,
                                        compact = false
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(tokens.muted.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(tokens.primary, tokens.secondary)
                                            )
                                        )
                                )
                            }
                        }
                    }

                    GaugeStyle.SPORT_ARC, GaugeStyle.DUAL_CHRONO -> {
                        val isDual = config.gaugeStyle == GaugeStyle.DUAL_CHRONO
                        Box(
                            modifier = Modifier.size(gaugeDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = (gaugeDim.toPx() * if (isDual) 0.06f else 0.08f).coerceAtLeast(6f)
                                val inset = strokeW / 2f + 4.dp.toPx()
                                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                val topLeft = Offset(inset, inset)
                                val startAngle = 140f
                                val sweepMax = 260f

                                drawArc(
                                    color = tokens.muted.copy(alpha = 0.18f),
                                    startAngle = startAngle,
                                    sweepAngle = sweepMax,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(tokens.primary, tokens.secondary, tokens.primary)
                                    ),
                                    startAngle = startAngle,
                                    sweepAngle = sweepMax * fraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )

                                if (isDual && gaugeDim >= 100.dp) {
                                    val innerInset = inset + strokeW * 1.4f
                                    val innerSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
                                    val rpmFrac = (0.2f + fraction * 0.72f).coerceIn(0f, 1f)
                                    drawArc(
                                        color = tokens.secondary.copy(alpha = 0.25f),
                                        startAngle = 160f,
                                        sweepAngle = 220f,
                                        useCenter = false,
                                        topLeft = Offset(innerInset, innerInset),
                                        size = innerSize,
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = tokens.secondary,
                                        startAngle = 160f,
                                        sweepAngle = 220f * rpmFrac,
                                        useCenter = false,
                                        topLeft = Offset(innerInset, innerInset),
                                        size = innerSize,
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val rOuter = size.width / 2f - 1.dp.toPx()
                                    val rInner = rOuter - 5.dp.toPx()
                                    for (i in 0..10) {
                                        val ang = (startAngle + (sweepMax / 10f) * i) * (PI / 180.0)
                                        drawLine(
                                            color = if (i / 10f <= fraction) tokens.primary else tokens.muted.copy(alpha = 0.35f),
                                            start = Offset(cx + (rInner * cos(ang)).toFloat(), cy + (rInner * sin(ang)).toFloat()),
                                            end = Offset(cx + (rOuter * cos(ang)).toFloat(), cy + (rOuter * sin(ang)).toFloat()),
                                            strokeWidth = 2.dp.toPx()
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = fontScaled),
                                    color = tokens.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isDual) "KRONO • ${config.speedUnit.label}" else config.speedUnit.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted,
                                    maxLines = 1
                                )
                                if (gearText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    GearBadgePill(
                                        gearText = gearText,
                                        isEstimated = isGearEstimated,
                                        accent = tokens.primary,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }

                    GaugeStyle.HORIZON_BAR -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = speedLabel,
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = fontScaled),
                                        color = tokens.onSurface,
                                        maxLines = 1
                                    )
                                    if (gearText.isNotBlank()) {
                                        GearBadgePill(
                                            gearText = gearText,
                                            isEstimated = isGearEstimated,
                                            accent = tokens.primary,
                                            compact = true
                                        )
                                    }
                                }
                                Text(
                                    text = "MAKS ${maxGauge.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val segments = 16
                                for (i in 0 until segments) {
                                    val lit = (i + 1).toFloat() / segments <= fraction
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                when {
                                                    lit && i >= 12 -> tokens.secondary
                                                    lit -> tokens.primary
                                                    else -> tokens.muted.copy(alpha = 0.16f)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!hasSpeedSource) {
                Text(
                    text = if (gps.hasPermission) "Açık alanda bekleniyor" else "Canlı GPS için dokunun",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MediaControlWidget(
    isPlaying: Boolean,
    volumeFraction: Float,
    trackTitle: String? = null,
    defaultMusicAppLabel: String = "",
    nowPlaying: NowPlayingInfo = NowPlayingInfo(),
    hasMediaListenerAccess: Boolean = true,
    onOpenFullPlayer: (() -> Unit)? = null,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    val infinite = rememberInfiniteTransition(label = "eq_pulse")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )
    val artBitmap = remember(nowPlaying.albumArt) {
        nowPlaying.albumArt?.asImageBitmap()
    }
    val displayTitle = when {
        nowPlaying.hasTrackInfo -> nowPlaying.title
        !trackTitle.isNullOrBlank() -> trackTitle
        defaultMusicAppLabel.isNotBlank() -> defaultMusicAppLabel
        else -> "Medya Kontrolü"
    }
    val displaySubtitle = when {
        nowPlaying.hasTrackInfo && nowPlaying.subtitleText.isNotBlank() -> nowPlaying.subtitleText
        nowPlaying.hasTrackInfo && nowPlaying.isPlaying -> "Çalıyor"
        nowPlaying.hasTrackInfo -> "Duraklatıldı"
        !trackTitle.isNullOrBlank() && isPlaying -> "Tema içi oynatıcı • Çalıyor"
        !trackTitle.isNullOrBlank() -> "Tema içi oynatıcı • Duraklatıldı"
        !hasMediaListenerAccess -> "Şarkı bilgisi için dokun ve izin aç"
        defaultMusicAppLabel.isNotBlank() && isPlaying -> "$defaultMusicAppLabel • Çalıyor"
        defaultMusicAppLabel.isNotBlank() -> "$defaultMusicAppLabel • Kontrol hazır"
        isPlaying -> "Çalma aktif • Açmak için dokun"
        else -> "Tema içi kontrol • Dokun ve aç"
    }

    CockpitCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 14,
        onClick = onOpenFullPlayer,
        onLongClick = onLongClick
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isSpacious = maxHeight >= 115.dp && maxWidth >= 280.dp
            val artSize = if (isSpacious) 58.dp else 40.dp
            val playSize = if (isSpacious) 58.dp else 48.dp
            val playIconSize = if (isSpacious) 32.dp else 26.dp
            val skipIconSize = if (isSpacious) 30.dp else 24.dp
            val volIconSize = if (isSpacious) 24.dp else 20.dp
            val eqHeight = if (isSpacious) 28.dp else 18.dp
            val titleSize = if (isSpacious) 18.sp else 14.sp
            val subSize = if (isSpacious) 14.sp else 11.sp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isSpacious) 12.dp else 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (artBitmap != null) {
                            Image(
                                bitmap = artBitmap,
                                contentDescription = "Albüm Kapağı",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(artSize)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.ic_akca_icon),
                                contentDescription = "AKCA CAR Medya",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(artSize)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = titleSize),
                                color = tokens.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displaySubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = subSize),
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(eqHeight)
                    ) {
                        repeat(5) { idx ->
                            val h = if (isPlaying) (0.3f + 0.7f * ((sin(phase + idx * 1.1f) + 1f) / 2f)) else 0.25f
                            Box(
                                modifier = Modifier
                                    .width(if (isSpacious) 4.dp else 3.dp)
                                    .height((eqHeight.value * h).dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isSpacious) 4.dp else 0.dp)
                    ) {
                        IconButton(onClick = onPrev, modifier = Modifier.testTag("media_prev_button")) {
                            Icon(Icons.Filled.SkipPrevious, "Önceki Parça", tint = tokens.onSurface, modifier = Modifier.size(skipIconSize))
                        }
                        Surface(
                            onClick = onPlayPause,
                            shape = CircleShape,
                            color = tokens.primary,
                            modifier = Modifier.testTag("media_play_button")
                        ) {
                            Box(modifier = Modifier.size(playSize), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Oynat veya Duraklat",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(playIconSize)
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.testTag("media_next_button")) {
                            Icon(Icons.Filled.SkipNext, "Sonraki Parça", tint = tokens.onSurface, modifier = Modifier.size(skipIconSize))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onVolumeDown, modifier = Modifier.testTag("volume_down_button")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeDown, "Sesi Azalt", tint = tokens.muted, modifier = Modifier.size(volIconSize))
                        }
                        Text(
                            text = "${(volumeFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = if (isSpacious) 16.sp else 12.sp),
                            color = tokens.onSurface
                        )
                        IconButton(onClick = onVolumeUp, modifier = Modifier.testTag("volume_up_button")) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, "Sesi Artır", tint = tokens.primary, modifier = Modifier.size(volIconSize))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClimateWidget(
    config: CockpitConfig,
    onTempChange: (leftDelta: Float, rightDelta: Float) -> Unit,
    onFanChange: (Int) -> Unit,
    onToggleAc: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    CockpitCard(modifier = modifier.fillMaxWidth(), contentPadding = 12, onLongClick = onLongClick) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.Thermostat, null, tint = tokens.primary, modifier = Modifier.size(16.dp))
                    Text("Klima", style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Air, "Fan", tint = tokens.muted, modifier = Modifier.size(14.dp))
                        Text("F${config.climateFanLevel}", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                    }
                    Surface(
                        onClick = onToggleAc,
                        shape = RoundedCornerShape(50),
                        color = if (config.climateAcOn) tokens.primary else tokens.muted.copy(alpha = 0.2f),
                        modifier = Modifier.testTag("climate_ac_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.AcUnit,
                                null,
                                tint = if (config.climateAcOn) MaterialTheme.colorScheme.onPrimary else tokens.muted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (config.climateAcOn) "A/C" else "KAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (config.climateAcOn) MaterialTheme.colorScheme.onPrimary else tokens.muted
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TempControlCluster("SOL", config.climateTempLeft, { onTempChange(-0.5f, 0f) }, { onTempChange(0.5f, 0f) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onFanChange((config.climateFanLevel - 1).coerceAtLeast(0)) }) {
                        Icon(Icons.Filled.Remove, "Fanı Azalt", tint = tokens.muted, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onFanChange((config.climateFanLevel + 1).coerceAtMost(5)) }) {
                        Icon(Icons.Filled.Add, "Fanı Artır", tint = tokens.primary, modifier = Modifier.size(16.dp))
                    }
                }
                TempControlCluster("SAĞ", config.climateTempRight, { onTempChange(0f, -0.5f) }, { onTempChange(0f, 0.5f) })
            }
        }
    }
}

@Composable
private fun TempControlCluster(
    label: String,
    temp: Float,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Filled.Remove, "Sıcaklığı Azalt", tint = tokens.primary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = String.format(trLocale, "%.1f°", temp),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.onSurface,
                maxLines = 1
            )
            IconButton(onClick = onPlus) {
                Icon(Icons.Filled.Add, "Sıcaklığı Artır", tint = tokens.secondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun CompassAltitudeWidget(
    gps: GpsTelemetry,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    val heading = gps.bearingDegrees.roundToInt()
    val cardinal = when {
        !gps.hasFix -> "--"
        heading in 338..360 || heading in 0..22 -> "K"
        heading in 23..67 -> "KD"
        heading in 68..112 -> "D"
        heading in 113..157 -> "GD"
        heading in 158..202 -> "G"
        heading in 203..247 -> "GB"
        heading in 248..292 -> "B"
        else -> "KB"
    }

    CockpitCard(modifier = modifier.fillMaxWidth(), contentPadding = 16, onLongClick = onLongClick) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isSpacious = maxHeight >= 100.dp && maxWidth >= 280.dp
            val circleSize = if (isSpacious) 60.dp else 44.dp
            val iconSize = if (isSpacious) 32.dp else 24.dp
            val titleSize = if (isSpacious) 19.sp else 14.sp
            val subSize = if (isSpacious) 14.sp else 11.sp
            val statLabelSize = if (isSpacious) 13.sp else 11.sp
            val statValSize = if (isSpacious) 30.sp else 22.sp

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isSpacious) 14.dp else 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(circleSize)
                            .clip(CircleShape)
                            .background(tokens.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Explore, "Pusula", tint = tokens.primary, modifier = Modifier.size(iconSize))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Pusula & Rakım",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = titleSize),
                            color = tokens.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (gps.hasFix) "$heading° • ±${gps.accuracyMeters.roundToInt()} m" else "GPS verisi bekleniyor",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = subSize),
                            color = tokens.muted,
                            maxLines = 1
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(if (isSpacious) 22.dp else 14.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("YÖN", style = MaterialTheme.typography.labelSmall.copy(fontSize = statLabelSize), color = tokens.muted)
                        Text(cardinal, style = MaterialTheme.typography.headlineSmall.copy(fontSize = statValSize), color = tokens.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("RAKIM", style = MaterialTheme.typography.labelSmall.copy(fontSize = statLabelSize), color = tokens.muted)
                        Text(
                            text = if (gps.hasFix) "${gps.altitudeMeters.roundToInt()}m" else "--",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = statValSize),
                            color = tokens.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleStatusWidget(
    config: CockpitConfig,
    activePresetName: String,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    CockpitCard(modifier = modifier.fillMaxWidth(), onLongClick = onLongClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_akca_icon),
                    contentDescription = "AKCA CAR Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(config.carModel, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1)
                    Text(
                        text = "Aktif tema: $activePresetName • ${config.layoutMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted,
                        maxLines = 1
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = tokens.primary.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "AÇIK",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun NotesPreviewWidget(
    notes: List<String>,
    onOpenMessages: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    CockpitCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 12,
        onClick = onOpenMessages,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.EditNote, null, tint = tokens.primary, modifier = Modifier.size(18.dp))
                    Text("Hızlı Notlar", style = MaterialTheme.typography.titleSmall, color = tokens.onSurface)
                }
                Text(
                    text = "${notes.size} not",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.muted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                notes.take(2).forEach { note ->
                    Text(
                        text = "• $note",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (notes.isEmpty()) {
                    Text(
                        text = "Not eklemek için dokunun",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                }
            }
        }
    }
}

@Composable
fun QuickShortcutsWidget(
    shortcutItems: List<DockSlotConfig>,
    onSlotClick: (DockSlotConfig) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalCockpitTokens.current
    val items = shortcutItems.ifEmpty {
        listOf(
            DockSlotConfig.forBuiltIn(DockAppId.MAPS),
            DockSlotConfig.forBuiltIn(DockAppId.PHONE),
            DockSlotConfig.forBuiltIn(DockAppId.MESSAGES),
            DockSlotConfig.forBuiltIn(DockAppId.BROWSER)
        )
    }

    CockpitCard(modifier = modifier.fillMaxWidth(), contentPadding = 14, onLongClick = onLongClick) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isSpacious = maxHeight >= 110.dp && maxWidth >= 280.dp
            val iconSize = if (isSpacious) 38.dp else 24.dp
            val labelSize = if (isSpacious) 15.sp else 11.sp
            val headerSize = if (isSpacious) 17.sp else 14.sp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (isSpacious) 10.dp else 6.dp)
            ) {
                Text(
                    text = "Hızlı Kısayollar",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = headerSize),
                    color = tokens.onSurface,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (isSpacious) 10.dp else 8.dp)
                ) {
                    items.forEach { slot ->
                        val label = slot.effectiveLabel
                        val hasCustomImage = !slot.customIconUri.isNullOrBlank()
                        val externalIcon = if (!hasCustomImage && slot.isExternalApp) {
                            rememberInstalledAppIcon(slot.appPackageName)
                        } else {
                            null
                        }
                        val fallbackIcon = if (slot.isExternalApp) {
                            Icons.Filled.Apps
                        } else {
                            DockIconCatalog.resolveIcon(slot.iconKey, slot.builtInApp)
                        }
                        Surface(
                            onClick = { onSlotClick(slot) },
                            shape = RoundedCornerShape((tokens.cornerRadius * 0.65f).coerceAtLeast(10.dp)),
                            color = tokens.primary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("shortcut_${slot.id.lowercase().replace(':', '_')}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                when {
                                    hasCustomImage -> {
                                        AsyncImage(
                                            model = slot.customIconUri,
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(iconSize)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    slot.isExternalApp && externalIcon != null -> {
                                        Image(
                                            bitmap = externalIcon,
                                            contentDescription = label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(iconSize)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = fallbackIcon,
                                            contentDescription = label,
                                            tint = tokens.primary,
                                            modifier = Modifier.size(if (isSpacious) 34.dp else 22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(if (isSpacious) 6.dp else 3.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = labelSize),
                                    color = tokens.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun iconForDockApp(app: DockAppId): ImageVector =
    com.example.ui.components.DockIconCatalog.resolveIcon("", app)
