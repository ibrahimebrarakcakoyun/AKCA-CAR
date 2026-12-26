package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BuiltInCatalog
import com.example.model.ThemePreset
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import kotlin.math.cos
import kotlin.math.sin

internal fun readableOnColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF0B0F17) else Color.White

@Composable
internal fun ThemeMiniSchematic(
    preset: ThemePreset,
    category: BuiltInCatalog.ThemeCategory,
    modifier: Modifier = Modifier
) {
    val primary = Color(preset.primaryHex)
    val secondary = Color(preset.secondaryHex)
    val bg = Color(preset.backgroundHex)
    val surf = Color(preset.surfaceHex)
    val onBg = if (preset.isLight) Color(0xFF0F172A) else Color.White
    val wp = BuiltInCatalog.wallpaperDrawable(preset.wallpaperId)

    Box(modifier = modifier.background(bg)) {
        if (wp != null) {
            Image(
                painter = painterResource(wp),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bg.copy(alpha = 0.55f),
                                bg.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (category) {
                BuiltInCatalog.ThemeCategory.FOCUS -> {
                    val cx = w * 0.5f
                    val cy = h * 0.54f
                    val r = minOf(w, h) * 0.34f
                    drawArc(
                        color = onBg.copy(alpha = 0.16f),
                        startAngle = 145f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primary,
                        startAngle = 145f,
                        sweepAngle = 155f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                    )
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.85f),
                        topLeft = Offset(cx - r * 0.42f, cy - 6f),
                        size = Size(r * 0.84f, 12f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    val eqCount = 7
                    val eqW = r * 1.4f
                    val startX = cx - eqW / 2f
                    val barStep = eqW / eqCount
                    val heights = floatArrayOf(0.35f, 0.75f, 1f, 0.55f, 0.9f, 0.6f, 0.35f)
                    for (i in 0 until eqCount) {
                        val bh = h * 0.14f * heights[i]
                        drawRoundRect(
                            color = if (i % 2 == 0) primary.copy(alpha = 0.85f) else secondary.copy(alpha = 0.85f),
                            topLeft = Offset(startX + i * barStep + 2f, h * 0.84f - bh),
                            size = Size(barStep - 4f, bh),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }

                BuiltInCatalog.ThemeCategory.MAP -> {
                    // Left live map tile
                    val mapW = w * 0.36f
                    val mapH = h * 0.68f
                    val mapTop = h * 0.16f
                    val mapLeft = w * 0.05f
                    drawRoundRect(
                        color = if (preset.isLight) Color(0xFFDDE5EE) else Color(0xFF0E1B28),
                        topLeft = Offset(mapLeft, mapTop),
                        size = Size(mapW, mapH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Mini road grid inside map
                    val roadColor = if (preset.isLight) Color(0xFFFFFFFF) else Color(0xFF28425B)
                    drawLine(roadColor, Offset(mapLeft + 4f, mapTop + mapH * 0.3f), Offset(mapLeft + mapW - 4f, mapTop + mapH * 0.52f), strokeWidth = 3f)
                    drawLine(roadColor, Offset(mapLeft + mapW * 0.35f, mapTop + 4f), Offset(mapLeft + mapW * 0.62f, mapTop + mapH - 4f), strokeWidth = 3f)
                    drawLine(primary.copy(alpha = 0.9f), Offset(mapLeft + mapW * 0.22f, mapTop + mapH * 0.82f), Offset(mapLeft + mapW * 0.54f, mapTop + mapH * 0.32f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawCircle(color = primary.copy(alpha = 0.28f), radius = 11f, center = Offset(mapLeft + mapW * 0.5f, mapTop + mapH * 0.44f))
                    drawCircle(color = primary, radius = 5f, center = Offset(mapLeft + mapW * 0.5f, mapTop + mapH * 0.44f))
                    drawRoundRect(
                        color = primary.copy(alpha = 0.45f),
                        topLeft = Offset(mapLeft, mapTop),
                        size = Size(mapW, mapH),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = Stroke(width = 2f)
                    )

                    // Center speed block + mini road lines
                    val cx = w * 0.52f
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.92f),
                        topLeft = Offset(cx - w * 0.065f, h * 0.24f),
                        size = Size(w * 0.13f, h * 0.18f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(cx - w * 0.08f, h * 0.50f),
                        size = Size(w * 0.16f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawLine(primary.copy(alpha = 0.35f), Offset(cx - w * 0.03f, h * 0.62f), Offset(cx - w * 0.09f, h * 0.90f), strokeWidth = 2f)
                    drawLine(primary.copy(alpha = 0.35f), Offset(cx + w * 0.03f, h * 0.62f), Offset(cx + w * 0.09f, h * 0.90f), strokeWidth = 2f)
                    drawCircle(color = onBg.copy(alpha = 0.72f), radius = 7f, center = Offset(cx, h * 0.76f))

                    // Right media card
                    val rLeft = w * 0.66f
                    val rW = w * 0.29f
                    drawRoundRect(
                        color = surf.copy(alpha = 0.9f),
                        topLeft = Offset(rLeft, mapTop),
                        size = Size(rW, mapH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.72f),
                        topLeft = Offset(rLeft + 8f, mapTop + 10f),
                        size = Size(rW - 16f, mapH * 0.38f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.7f),
                        topLeft = Offset(rLeft + 8f, mapTop + mapH * 0.6f),
                        size = Size(rW * 0.65f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(rLeft + 8f, mapTop + mapH * 0.76f),
                        size = Size(rW * 0.48f, 4f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }

                BuiltInCatalog.ThemeCategory.DIGITAL -> {
                    // Left wing card
                    drawRoundRect(
                        color = surf.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.06f, h * 0.22f),
                        size = Size(w * 0.24f, h * 0.56f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = primary.copy(alpha = 0.8f),
                        topLeft = Offset(w * 0.09f, h * 0.34f),
                        size = Size(w * 0.16f, 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.09f, h * 0.50f),
                        size = Size(w * 0.12f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )

                    // Right wing card
                    drawRoundRect(
                        color = surf.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.70f, h * 0.22f),
                        size = Size(w * 0.24f, h * 0.56f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.85f),
                        topLeft = Offset(w * 0.73f, h * 0.34f),
                        size = Size(w * 0.16f, 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.73f, h * 0.50f),
                        size = Size(w * 0.12f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )

                    // Center OLED speed HUD + horizon bar
                    val cx = w * 0.5f
                    drawLine(primary.copy(alpha = 0.45f), Offset(w * 0.34f, h * 0.24f), Offset(w * 0.66f, h * 0.24f), strokeWidth = 3f, cap = StrokeCap.Round)
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.92f),
                        topLeft = Offset(cx - w * 0.09f, h * 0.34f),
                        size = Size(w * 0.18f, h * 0.22f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = primary.copy(alpha = 0.24f),
                        topLeft = Offset(w * 0.34f, h * 0.70f),
                        size = Size(w * 0.32f, 8f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(w * 0.34f, h * 0.70f),
                        size = Size(w * 0.20f, 8f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                BuiltInCatalog.ThemeCategory.ANALOG -> {
                    val r = minOf(w * 0.18f, h * 0.34f)
                    val cy = h * 0.52f
                    val centers = listOf(w * 0.28f to -2.2f, w * 0.72f to -0.8f)
                    centers.forEachIndexed { idx, (cx, needleAngle) ->
                        drawCircle(color = surf.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy))
                        drawCircle(
                            color = if (idx == 0) primary else secondary,
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.5f)
                        )
                        for (t in 0..8) {
                            val ang = Math.toRadians((135 + t * 33.75))
                            val ix = cx + cos(ang).toFloat() * (r * 0.72f)
                            val iy = cy + sin(ang).toFloat() * (r * 0.72f)
                            val ox = cx + cos(ang).toFloat() * (r * 0.88f)
                            val oy = cy + sin(ang).toFloat() * (r * 0.88f)
                            drawLine(onBg.copy(alpha = 0.55f), Offset(ix, iy), Offset(ox, oy), strokeWidth = 2f)
                        }
                        val nx = cx + cos(needleAngle) * (r * 0.65f)
                        val ny = cy + sin(needleAngle) * (r * 0.65f)
                        drawLine(
                            color = if (idx == 0) primary else Color(0xFFEF4444),
                            start = Offset(cx, cy),
                            end = Offset(nx, ny),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = onBg, radius = 3.5f, center = Offset(cx, cy))
                    }
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.45f, cy - 6f),
                        size = Size(w * 0.10f, 12f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                BuiltInCatalog.ThemeCategory.SPORT_RETRO -> {
                    // WRC LED shift strip at top
                    val ledCount = 8
                    val ledSpan = w * 0.72f
                    val ledStart = w * 0.14f
                    val step = ledSpan / ledCount
                    val ledColors = listOf(
                        Color(0xFF22C55E), Color(0xFF22C55E), Color(0xFF84CC16),
                        Color(0xFFFACC15), Color(0xFFF59E0B), Color(0xFFF97316),
                        Color(0xFFEF4444), Color(0xFFEF4444)
                    )
                    for (i in 0 until ledCount) {
                        drawRoundRect(
                            color = ledColors[i].copy(alpha = if (i < 6) 0.95f else 0.35f),
                            topLeft = Offset(ledStart + i * step + 2f, h * 0.16f),
                            size = Size(step - 5f, 8f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                    // Horizon perspective grid
                    val horizonY = h * 0.60f
                    drawLine(primary.copy(alpha = 0.7f), Offset(0f, horizonY), Offset(w, horizonY), strokeWidth = 2f)
                    for (g in -3..3) {
                        drawLine(
                            color = primary.copy(alpha = 0.32f),
                            start = Offset(w * 0.5f + g * w * 0.06f, horizonY),
                            end = Offset(w * 0.5f + g * w * 0.24f, h),
                            strokeWidth = 1.6f
                        )
                    }
                    drawLine(secondary.copy(alpha = 0.35f), Offset(0f, h * 0.75f), Offset(w, h * 0.75f), strokeWidth = 1.5f)
                    drawLine(secondary.copy(alpha = 0.45f), Offset(0f, h * 0.90f), Offset(w, h * 0.90f), strokeWidth = 1.5f)
                    // Bold digital readout
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.94f),
                        topLeft = Offset(w * 0.36f, h * 0.34f),
                        size = Size(w * 0.28f, h * 0.18f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                BuiltInCatalog.ThemeCategory.LAUNCHER_3D -> {
                    val podY = h * 0.46f
                    val pods = listOf(w * 0.22f to minOf(w, h) * 0.20f, w * 0.50f to minOf(w, h) * 0.26f, w * 0.78f to minOf(w, h) * 0.20f)
                    pods.forEachIndexed { idx, (px, pr) ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(surf.copy(alpha = 0.95f), bg.copy(alpha = 0.85f)),
                                center = Offset(px, podY),
                                radius = pr
                            ),
                            radius = pr,
                            center = Offset(px, podY)
                        )
                        drawCircle(
                            color = if (idx == 1) primary else onBg.copy(alpha = 0.42f),
                            radius = pr,
                            center = Offset(px, podY),
                            style = Stroke(width = if (idx == 1) 4f else 2.5f)
                        )
                        drawCircle(
                            color = if (idx == 0) secondary else primary,
                            radius = pr * 0.36f,
                            center = Offset(px, podY)
                        )
                    }
                    // Neon wave accent across bottom
                    val path = Path().apply {
                        moveTo(0f, h * 0.84f)
                        cubicTo(w * 0.25f, h * 0.72f, w * 0.55f, h * 0.94f, w, h * 0.78f)
                    }
                    drawPath(path, color = primary.copy(alpha = 0.88f), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                }

                BuiltInCatalog.ThemeCategory.MODULAR -> {
                    // Left hero bento card
                    drawRoundRect(
                        color = surf.copy(alpha = 0.88f),
                        topLeft = Offset(w * 0.06f, h * 0.16f),
                        size = Size(w * 0.46f, h * 0.54f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(w * 0.11f, h * 0.28f),
                        size = Size(w * 0.24f, 7f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.11f, h * 0.44f),
                        size = Size(w * 0.32f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    // Right stacked mini cards
                    drawRoundRect(
                        color = surf.copy(alpha = 0.86f),
                        topLeft = Offset(w * 0.56f, h * 0.16f),
                        size = Size(w * 0.38f, h * 0.24f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = secondary,
                        topLeft = Offset(w * 0.61f, h * 0.25f),
                        size = Size(w * 0.18f, 5f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = surf.copy(alpha = 0.86f),
                        topLeft = Offset(w * 0.56f, h * 0.46f),
                        size = Size(w * 0.38f, h * 0.24f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawCircle(color = primary, radius = 6f, center = Offset(w * 0.66f, h * 0.58f))
                    // Slim bottom dock strip
                    drawRoundRect(
                        color = onBg.copy(alpha = 0.18f),
                        topLeft = Offset(w * 0.20f, h * 0.78f),
                        size = Size(w * 0.60f, h * 0.12f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemesGalleryScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onSelectPreset: (ThemePreset) -> Unit,
    onOpenCustomize: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportCode: () -> String,
    onImportCode: (String) -> Boolean,
    onNotify: (String) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var exportedCode by remember { mutableStateOf<String?>(null) }

    var selectedFamily by remember { mutableStateOf<BuiltInCatalog.ThemeFamily?>(null) }
    var selectedCategory by remember { mutableStateOf<BuiltInCatalog.ThemeCategory?>(null) }

    val families = remember(uiState.allPresets) { BuiltInCatalog.groupIntoFamilies(uiState.allPresets) }
    val categoryCounts = remember(uiState.allPresets) {
        uiState.allPresets.groupingBy { BuiltInCatalog.categoryForPresetId(it.id) }.eachCount()
    }
    val filteredPresets = remember(uiState.allPresets, selectedCategory) {
        val cat = selectedCategory ?: return@remember emptyList()
        uiState.allPresets.filter { BuiltInCatalog.categoryForPresetId(it.id) == cat }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("themes_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = tokens.onSurface
                )
            }
            Image(
                painter = painterResource(R.drawable.ic_akca_icon),
                contentDescription = "AKCA CAR Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tema Koleksiyonu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${families.size} kategori • ${uiState.allPresets.size} tema",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
            Surface(
                onClick = onOpenCustomize,
                shape = RoundedCornerShape(50),
                color = tokens.primary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag("themes_open_settings_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Tema Ayarları",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.primary,
                        maxLines = 1
                    )
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryFilterChip(
                label = "Tümü (${uiState.allPresets.size})",
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                testTag = "category_chip_all"
            )
            BuiltInCatalog.ThemeCategory.entries.forEach { category ->
                val count = categoryCounts[category] ?: 0
                if (count > 0) {
                    CategoryFilterChip(
                        label = "${category.label} ($count)",
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = if (selectedCategory == category) null else category },
                        testTag = "category_chip_${category.name.lowercase()}"
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 210.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (selectedCategory == null) {
                items(families, key = { it.id }) { family ->
                    val isFamilyActive = family.presets.any { it.id == uiState.config.activePresetId }
                    val activeChild = family.presets.firstOrNull { it.id == uiState.config.activePresetId }
                    ThemeFamilyCard(
                        family = family,
                        activePreset = activeChild,
                        isSelected = isFamilyActive,
                        onClick = {
                            if (family.presets.size == 1) {
                                onSelectPreset(family.presets.first())
                            } else {
                                selectedFamily = family
                            }
                        }
                    )
                }
            } else {
                val activeCat = selectedCategory!!
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.primary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tokens.primary
                            ) {
                                Text(
                                    text = activeCat.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = readableOnColor(tokens.primary),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = activeCat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                items(filteredPresets, key = { it.id }) { preset ->
                    ThemePreviewCard(
                        preset = preset,
                        category = activeCat,
                        isSelected = preset.id == uiState.config.activePresetId,
                        onClick = { onSelectPreset(preset) }
                    )
                }
            }

            // Neutral content catalog sync card
            item(span = { GridItemSpan(maxLineSpan) }) {
                CockpitCard(modifier = Modifier.fillMaxWidth()) {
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
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = tokens.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        tint = tokens.primary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Tema Paketi Güncelleme",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.onSurface
                                )
                                Text(
                                    text = uiState.updateStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !uiState.isCheckingUpdates,
                            modifier = Modifier.testTag("check_catalog_updates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kontrol Et")
                        }
                    }
                }
            }

            // Preset Share / Import Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                CockpitCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Kişisel Tema Kodu Paylaşımı",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface
                        )
                        Text(
                            text = "Mevcut tüm renk, yerleşim ve gösterge ayarlarını tek bir kodla yedekleyin veya başka cihaza aktarın.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportedCode = onExportCode() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_preset_button")
                            ) {
                                Icon(Icons.Filled.Upload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dışa Aktar")
                            }
                            Button(
                                onClick = { showImportDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_preset_button")
                            ) {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kod Yükle")
                            }
                        }
                    }
                }
            }
        }
    }

    if (exportedCode != null) {
        val code = exportedCode!!
        AlertDialog(
            onDismissRequest = { exportedCode = null },
            title = { Text("Tema Kodu Hazır") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Bu kodu kopyalayıp saklayabilir veya başka bir cihazdaki AKCA CAR'a yükleyebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AKCA CAR Tema", code))
                    onNotify("Tema kodu panoya kopyalandı")
                    exportedCode = null
                }) {
                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kopyala")
                }
            },
            dismissButton = {
                TextButton(onClick = { exportedCode = null }) { Text("Kapat") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Tema Kodu Yükle") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("AD1:...") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (onImportCode(importText)) {
                        importText = ""
                        showImportDialog = false
                    }
                }) {
                    Text("Uygula")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("İptal") }
            }
        )
    }

    selectedFamily?.let { family ->
        ThemeFamilyPickerDialog(
            family = family,
            activePresetId = uiState.config.activePresetId,
            onSelect = { preset ->
                onSelectPreset(preset)
                selectedFamily = null
            },
            onDismiss = { selectedFamily = null }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.primary else tokens.surface.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.30f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) readableOnColor(tokens.primary) else tokens.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ThemeFamilyPickerDialog(
    family: BuiltInCatalog.ThemeFamily,
    activePresetId: String,
    onSelect: (ThemePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 920.dp)
                .heightIn(max = 520.dp)
                .padding(horizontal = 8.dp, vertical = 12.dp)
                .testTag("theme_family_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = tokens.surface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.32f)),
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = family.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = tokens.primary
                            ) {
                                Text(
                                    text = family.badge ?: family.category.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = readableOnColor(tokens.primary),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "${family.presets.size} varyasyon • ${family.category.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("theme_family_dialog_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Kapat",
                            tint = tokens.onSurface
                        )
                    }
                }

                HorizontalDivider(color = tokens.muted.copy(alpha = 0.2f))

                // Responsive Scrollable Grid — never clips on landscape or portrait
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    items(family.presets, key = { it.id }) { preset ->
                        ThemePreviewCard(
                            preset = preset,
                            category = BuiltInCatalog.categoryForPresetId(preset.id),
                            isSelected = preset.id == activePresetId,
                            onClick = { onSelect(preset) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeFamilyCard(
    family: BuiltInCatalog.ThemeFamily,
    activePreset: ThemePreset?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val cover = activePreset ?: family.presets.first()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_family_${family.id}"),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                ThemeMiniSchematic(
                    preset = cover,
                    category = family.category,
                    modifier = Modifier.fillMaxSize()
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.primary
                    ) {
                        Text(
                            text = family.badge ?: family.category.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = readableOnColor(tokens.primary),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.68f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "${family.presets.size} tema",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = readableOnColor(tokens.primary),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                "AKTİF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = readableOnColor(tokens.primary)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = family.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (activePreset != null) "Aktif: ${activePreset.name}" else family.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activePreset != null) tokens.primary else tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    family.presets.take(7).forEach { variant ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(variant.primaryHex))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    preset: ThemePreset,
    category: BuiltInCatalog.ThemeCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val primary = Color(preset.primaryHex)
    val secondary = Color(preset.secondaryHex)
    val bg = Color(preset.backgroundHex)
    val surf = Color(preset.surfaceHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        color = tokens.surface.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(102.dp)
            ) {
                ThemeMiniSchematic(
                    preset = preset,
                    category = category,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = category.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = readableOnColor(tokens.primary),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                "AKTİF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = readableOnColor(tokens.primary)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(primary, secondary, bg, surf).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                    }
                }
            }
        }
    }
}
