package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppScreen
import com.example.model.DockPosition
import com.example.model.DockSlotConfig
import com.example.model.IconShapeStyle
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.screens.rememberInstalledAppIcon
import com.example.ui.theme.LocalCockpitTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun shapeForIconStyle(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(14.dp)
    IconShapeStyle.SHARP -> RoundedCornerShape(4.dp)
    IconShapeStyle.HEXAGON -> GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy)
        for (i in 0 until 6) {
            val angle = (PI / 3.0 * i - PI / 6.0)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CockpitDock(
    items: List<DockSlotConfig>,
    position: DockPosition,
    iconShape: IconShapeStyle,
    iconSizeDp: Int,
    showLabels: Boolean,
    currentScreen: AppScreen,
    isEditMode: Boolean,
    onSlotClick: (DockSlotConfig) -> Unit,
    onCustomizeDock: () -> Unit,
    onEditSlot: (DockSlotConfig) -> Unit,
    modifier: Modifier = Modifier,
    verticalPaddingDp: Int = 7,
    itemSpacingDp: Int = 6,
    showContainerSurface: Boolean = true
) {
    val tokens = LocalCockpitTokens.current
    val haptics = LocalHapticFeedback.current
    val isVertical = position == DockPosition.LEFT || position == DockPosition.RIGHT
    val isFloating = position == DockPosition.FLOATING
    val containerShape = when {
        isFloating -> RoundedCornerShape(30.dp)
        isVertical -> RoundedCornerShape(tokens.cornerRadius)
        else -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    }

    val containerModifier = if (isVertical) {
        modifier
            .fillMaxHeight()
            .padding(vertical = 8.dp)
    } else {
        modifier
            .fillMaxWidth()
            .then(if (isFloating) Modifier.padding(horizontal = 16.dp, vertical = 8.dp) else Modifier)
    }

    val safeVertPad = verticalPaddingDp.coerceIn(2, 16).dp
    val safeItemSpace = itemSpacingDp.coerceIn(0, 20).dp
    val borderCol = if (tokens.isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)

    Surface(
        modifier = containerModifier
            .then(if (showContainerSurface) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .clip(containerShape)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCustomizeDock()
                }
            )
            .testTag("cockpit_dock_bar"),
        shape = containerShape,
        color = if (showContainerSurface) tokens.surface.copy(alpha = (tokens.cardOpacity + 0.14f).coerceAtMost(0.94f)) else Color.Transparent,
        border = if (showContainerSurface) BorderStroke(0.75.dp, borderCol) else null,
        tonalElevation = if (showContainerSurface) 3.dp else 0.dp
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = safeVertPad, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(safeItemSpace)
            ) {
                items.forEach { slot ->
                    DockSlotTile(
                        slot = slot,
                        isSelected = isSlotSelected(slot, currentScreen),
                        shapeStyle = iconShape,
                        iconSizeDp = iconSizeDp,
                        showLabel = showLabels,
                        onClick = {
                            if (isEditMode) onEditSlot(slot) else onSlotClick(slot)
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCustomizeDock()
                        }
                    )
                }
                if (isEditMode || items.isEmpty()) {
                    DockAddButton(
                        shapeStyle = iconShape,
                        iconSizeDp = iconSizeDp,
                        showLabel = showLabels,
                        onClick = onCustomizeDock
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = safeVertPad),
                horizontalArrangement = Arrangement.spacedBy(safeItemSpace, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { slot ->
                    DockSlotTile(
                        slot = slot,
                        isSelected = isSlotSelected(slot, currentScreen),
                        shapeStyle = iconShape,
                        iconSizeDp = iconSizeDp,
                        showLabel = showLabels,
                        onClick = {
                            if (isEditMode) onEditSlot(slot) else onSlotClick(slot)
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCustomizeDock()
                        }
                    )
                }
                if (isEditMode || items.isEmpty()) {
                    DockAddButton(
                        shapeStyle = iconShape,
                        iconSizeDp = iconSizeDp,
                        showLabel = showLabels,
                        onClick = onCustomizeDock
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlotTile(
    slot: DockSlotConfig,
    isSelected: Boolean,
    shapeStyle: IconShapeStyle,
    iconSizeDp: Int,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val shape = shapeForIconStyle(shapeStyle)
    val clampedVisual = iconSizeDp.coerceIn(36, 72).dp
    val label = slot.effectiveLabel

    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("dock_slot_${slot.id.lowercase().replace(':', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        DockSlotIconVisual(
            slot = slot,
            isSelected = isSelected,
            shape = shape,
            sizeDp = clampedVisual
        )
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) tokens.primary else tokens.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DockSlotIconVisual(
    slot: DockSlotConfig,
    isSelected: Boolean,
    shape: Shape,
    sizeDp: androidx.compose.ui.unit.Dp
) {
    val tokens = LocalCockpitTokens.current
    val hasCustomImage = !slot.customIconUri.isNullOrBlank()
    val isExternal = !hasCustomImage && slot.isExternalApp
    val useBrandLogo = !hasCustomImage && !isExternal && DockIconCatalog.isBrandLogo(slot.iconKey, slot.builtInApp)
    val externalIcon = if (isExternal) rememberInstalledAppIcon(slot.appPackageName) else null
    val bg = if (isSelected) tokens.primary else Color.Transparent
    val tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else tokens.onSurface.copy(alpha = 0.85f)
    val innerGlyphSize = (sizeDp.value * 0.52f).coerceIn(20f, 36f).dp

    when {
        hasCustomImage -> {
            Surface(
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.35f)
                ),
                modifier = Modifier.size(sizeDp)
            ) {
                AsyncImage(
                    model = slot.customIconUri,
                    contentDescription = slot.effectiveLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(shape)
                )
            }
        }
        isExternal -> {
            if (externalIcon != null) {
                Image(
                    bitmap = externalIcon,
                    contentDescription = slot.effectiveLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(sizeDp)
                        .clip(shape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(sizeDp)
                        .clip(shape)
                        .background(tokens.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = slot.effectiveLabel,
                        tint = tokens.primary,
                        modifier = Modifier.size(innerGlyphSize)
                    )
                }
            }
        }
        useBrandLogo -> {
            Surface(
                shape = shape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.3f)
                ),
                modifier = Modifier.size(sizeDp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_akca_icon),
                    contentDescription = slot.effectiveLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(shape)
                )
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(sizeDp)
                    .clip(shape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DockIconCatalog.resolveIcon(slot.iconKey, slot.builtInApp),
                    contentDescription = slot.effectiveLabel,
                    tint = tint,
                    modifier = Modifier.size(innerGlyphSize)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockAddButton(
    shapeStyle: IconShapeStyle,
    iconSizeDp: Int,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val shape = shapeForIconStyle(shapeStyle)
    val visualSize = iconSizeDp.coerceIn(36, 72).dp

    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("dock_add_custom_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Surface(
            shape = shape,
            color = tokens.primary.copy(alpha = 0.16f),
            border = BorderStroke(1.2.dp, tokens.primary.copy(alpha = 0.6f)),
            modifier = Modifier.size(visualSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Simge Ekle",
                    tint = tokens.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (showLabel) {
            Text(
                text = "Ekle",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.primary,
                maxLines = 1
            )
        }
    }
}

private fun isSlotSelected(slot: DockSlotConfig, screen: AppScreen): Boolean =
    !slot.isExternalApp && slot.effectiveTargetScreen == screen

/**
 * Unified customizable dock bar used across ALL non-focus themes (Digital Cluster, Analog Twin,
 * Digital HUD, Retro Synthwave, Rally Chrono) so added apps and dock sizing stay consistent everywhere.
 */
@Composable
fun SignatureThemeDockBar(
    items: List<DockSlotConfig>,
    iconShape: IconShapeStyle,
    iconSizeDp: Int,
    verticalPaddingDp: Int,
    itemSpacingDp: Int,
    showLabels: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onSlotClick: (DockSlotConfig) -> Unit,
    onCustomizeDock: () -> Unit,
    onOpenMedia: () -> Unit,
    onPrevTrack: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCockpitTokens.current
    val borderCol = Color.White.copy(alpha = 0.12f)
    val safeVertPad = verticalPaddingDp.coerceIn(2, 16).dp
    val safeItemSpace = itemSpacingDp.coerceIn(0, 20).dp
    val playBtnSize = iconSizeDp.coerceIn(48, 54).dp

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = tokens.surface.copy(alpha = (tokens.cardOpacity + 0.16f).coerceAtMost(0.92f)),
        border = BorderStroke(0.75.dp, borderCol),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact pinned media transport controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onOpenMedia) {
                    Icon(Icons.Filled.MusicNote, "Müzik", tint = accent.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onPrevTrack) {
                    Icon(Icons.Filled.SkipPrevious, "Önceki", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
                }
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    modifier = Modifier
                        .size(playBtnSize)
                        .border(1.5.dp, accent.copy(alpha = 0.9f), CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Duraklat" else "Oynat",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(onClick = onNextTrack) {
                    Icon(Icons.Filled.SkipNext, "Sonraki", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
                }
            }

            Box(
                modifier = Modifier
                    .size(width = 1.dp, height = (iconSizeDp * 0.65f).coerceIn(24f, 40f).dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            // Full customizable shared dock items (same added apps across all non-focus themes)
            CockpitDock(
                items = items,
                position = DockPosition.BOTTOM,
                iconShape = iconShape,
                iconSizeDp = iconSizeDp,
                showLabels = showLabels,
                currentScreen = AppScreen.DASHBOARD,
                isEditMode = false,
                onSlotClick = onSlotClick,
                onCustomizeDock = onCustomizeDock,
                onEditSlot = { onCustomizeDock() },
                verticalPaddingDp = safeVertPad.value.toInt(),
                itemSpacingDp = safeItemSpace.value.toInt(),
                showContainerSurface = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun GearBadgePill(
    gearText: String,
    isEstimated: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showSourceLabel: Boolean = true
) {
    if (gearText.isBlank()) return
    val tokens = LocalCockpitTokens.current
    val borderColor = accent.copy(alpha = if (isEstimated) 0.65f else 0.92f)
    val gearColor = if (isEstimated) accent else if (tokens.isLight) tokens.onSurface else Color.White
    val sourceColor = if (isEstimated) accent.copy(alpha = 0.9f) else Color(0xFF34D399)
    val sourceText = if (isEstimated) "TAHMİNİ" else "OBD VİTES"
    Surface(
        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
        color = tokens.surface.copy(alpha = if (tokens.isLight) 0.92f else 0.88f),
        border = BorderStroke(if (compact) 1.dp else 1.4.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 14.dp,
                vertical = if (compact) 3.dp else 6.dp
            )
        ) {
            Text(
                text = if (compact) "V:$gearText" else gearText,
                fontSize = if (compact) 14.sp else 26.sp,
                lineHeight = if (compact) 16.sp else 28.sp,
                fontWeight = FontWeight.Black,
                color = gearColor,
                maxLines = 1
            )
            if (showSourceLabel) {
                Text(
                    text = if (compact && !isEstimated) "OBD" else sourceText,
                    fontSize = if (compact) 7.sp else 9.sp,
                    lineHeight = if (compact) 8.sp else 10.sp,
                    letterSpacing = 0.6.sp,
                    fontWeight = FontWeight.Bold,
                    color = sourceColor,
                    maxLines = 1
                )
            }
        }
    }
}

