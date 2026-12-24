package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DockAppId
import com.example.system.InstalledAppInfo
import com.example.system.launchInstalledApp
import com.example.system.loadInstalledApps
import com.example.ui.components.shapeForIconStyle
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import java.util.Locale

private enum class DrawerFilter(val label: String) {
    ALL("Tümü"),
    INSTALLED("Yüklü Uygulamalar"),
    BUILT_IN("AKCA Araçları")
}

private data class DrawerTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isAccent: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun AppsDrawerScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onLaunchApp: (DockAppId) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenCustomize: () -> Unit,
    onAddToDock: (InstalledAppInfo) -> Unit = {},
    onAddToShortcuts: (InstalledAppInfo) -> Unit = {},
    onNotify: (String) -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(DrawerFilter.ALL) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var selectedForPin by remember { mutableStateOf<InstalledAppInfo?>(null) }

    LaunchedEffect(refreshKey) {
        isLoadingApps = true
        installedApps = loadInstalledApps(context, forceRefresh = refreshKey > 0)
        isLoadingApps = false
    }

    val builtInTiles = remember(uiState.allPresets.size) {
        listOf(
            DrawerTile("Navigasyon", "Canlı pusula ve GPS", Icons.Filled.Navigation, testTag = "drawer_maps") { onLaunchApp(DockAppId.MAPS) },
            DrawerTile("Müzik", "Tema içi oynatıcı", Icons.Filled.MusicNote, testTag = "drawer_music") { onLaunchApp(DockAppId.MUSIC) },
            DrawerTile("Telefon", "Tema içi tuş takımı", Icons.Filled.Call, testTag = "drawer_phone") { onLaunchApp(DockAppId.PHONE) },
            DrawerTile("Mesaj & Notlar", "Hızlı sürüş notları", Icons.AutoMirrored.Filled.Message, testTag = "drawer_messages") { onLaunchApp(DockAppId.MESSAGES) },
            DrawerTile("Tarayıcı", "Tema içi web görünümü", Icons.Filled.Language, testTag = "drawer_browser") { onLaunchApp(DockAppId.BROWSER) },
            DrawerTile("Temalar", "${uiState.allPresets.size} kokpit stili", Icons.Filled.Palette, isAccent = true, testTag = "drawer_themes") { onOpenThemes() },
            DrawerTile("Özelleştir", "Widget, renk, düzen", Icons.Filled.Tune, isAccent = true, testTag = "drawer_customize") { onOpenCustomize() }
        )
    }

    val normalizedQuery = remember(searchQuery, trLocale) { searchQuery.trim().lowercase(trLocale) }

    val filteredBuiltIn by remember(builtInTiles, normalizedQuery) {
        derivedStateOf {
            if (normalizedQuery.isEmpty()) builtInTiles
            else builtInTiles.filter {
                it.title.lowercase(trLocale).contains(normalizedQuery) ||
                    it.subtitle.lowercase(trLocale).contains(normalizedQuery)
            }
        }
    }

    val filteredInstalled by remember(installedApps, normalizedQuery) {
        derivedStateOf {
            if (normalizedQuery.isEmpty()) installedApps
            else installedApps.filter {
                it.label.lowercase(trLocale).contains(normalizedQuery) ||
                    it.packageName.lowercase(trLocale).contains(normalizedQuery)
            }
        }
    }

    val showBuiltIn = selectedFilter != DrawerFilter.INSTALLED
    val showInstalled = selectedFilter != DrawerFilter.BUILT_IN

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("apps_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = tokens.onSurface)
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
                    text = "Uygulama Çekmecesi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLoadingApps) {
                        "Cihazdaki uygulamalar taranıyor..."
                    } else {
                        "${installedApps.size} yüklü uygulama • ${builtInTiles.size} tema içi araç"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { refreshKey += 1 },
                modifier = Modifier.testTag("apps_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Uygulamaları Yenile", tint = tokens.primary)
            }
        }

        // Search & Filter controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Uygulama ara (YouTube, Spotify, Haritalar...)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_search_field")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DrawerFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    val countSuffix = when (filter) {
                        DrawerFilter.INSTALLED -> if (isLoadingApps) "" else " (${installedApps.size})"
                        DrawerFilter.BUILT_IN -> " (${builtInTiles.size})"
                        DrawerFilter.ALL -> ""
                    }
                    Surface(
                        onClick = { selectedFilter = filter },
                        shape = RoundedCornerShape(50),
                        color = if (selected) tokens.primary else tokens.surface.copy(alpha = tokens.cardOpacity),
                        border = BorderStroke(
                            1.dp,
                            if (selected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.testTag("apps_filter_${filter.name.lowercase(Locale.ROOT)}")
                    ) {
                        Text(
                            text = "${filter.label}$countSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Scrollable app grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (showBuiltIn && filteredBuiltIn.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "header_builtin") {
                    SectionLabel(title = "AKCA CAR Araçları", count = filteredBuiltIn.size)
                }
                items(filteredBuiltIn, key = { it.testTag }) { tile ->
                    Surface(
                        onClick = tile.onClick,
                        shape = RoundedCornerShape(tokens.cornerRadius),
                        color = tokens.surface.copy(alpha = tokens.cardOpacity),
                        border = BorderStroke(
                            1.dp,
                            if (tile.isAccent) tokens.primary.copy(alpha = 0.45f) else tokens.primary.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(114.dp)
                            .testTag(tile.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(shapeForIconStyle(uiState.config.iconShape))
                                    .background(tokens.primary.copy(alpha = if (tile.isAccent) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tokens.primary,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (showInstalled) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "header_installed") {
                    SectionLabel(
                        title = "Cihazda Kurulu (Uzun bas: Alt çubuk / Kısayol)",
                        count = if (isLoadingApps) null else filteredInstalled.size
                    )
                }

                if (isLoadingApps) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "loading_installed") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = tokens.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Text(
                                text = "Uygulamalar yükleniyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted
                            )
                        }
                    }
                } else if (filteredInstalled.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty_installed") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (normalizedQuery.isNotEmpty()) {
                                    "\"$searchQuery\" ile eşleşen uygulama bulunamadı"
                                } else {
                                    "Cihazda gösterilecek başka uygulama bulunamadı"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(filteredInstalled, key = { "app_${it.uniqueKey}" }) { app ->
                        Surface(
                            shape = RoundedCornerShape(tokens.cornerRadius),
                            color = tokens.surface.copy(alpha = tokens.cardOpacity),
                            border = BorderStroke(0.8.dp, tokens.muted.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(108.dp)
                                .clip(RoundedCornerShape(tokens.cornerRadius))
                                .combinedClickable(
                                    onClick = {
                                        val ok = launchInstalledApp(context, app)
                                        if (!ok) {
                                            onNotify("${app.label} açılamadı")
                                        }
                                    },
                                    onLongClick = {
                                        selectedForPin = app
                                    }
                                )
                                .testTag("installed_app_${app.packageName}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(shapeForIconStyle(uiState.config.iconShape))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(shapeForIconStyle(uiState.config.iconShape))
                                            .background(tokens.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Apps,
                                            contentDescription = app.label,
                                            tint = tokens.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedForPin?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedForPin = null },
            title = { Text(app.label, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bu uygulamayı nereye eklemek istersiniz?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.onSurface
                    )
                    Button(
                        onClick = {
                            onAddToDock(app)
                            selectedForPin = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Alt Çubuğa (Dock) Ekle")
                    }
                    OutlinedButton(
                        onClick = {
                            onAddToShortcuts(app)
                            selectedForPin = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Hızlı Kısayollara Ekle")
                    }
                    TextButton(
                        onClick = {
                            val ok = launchInstalledApp(context, app)
                            if (!ok) onNotify("${app.label} açılamadı")
                            selectedForPin = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Uygulamayı Aç")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedForPin = null }) {
                    Text("Kapat")
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(title: String, count: Int?) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = tokens.primary,
            fontWeight = FontWeight.Bold
        )
        if (count != null) {
            Text(
                text = "$count öğe",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.muted
            )
        }
    }
}
