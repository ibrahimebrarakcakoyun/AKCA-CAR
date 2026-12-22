package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DockAppId
import com.example.ui.components.shapeForIconStyle
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState

private data class DrawerTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isAccent: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun AppsDrawerScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onLaunchApp: (DockAppId) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenCustomize: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val tiles = listOf(
        DrawerTile("Navigasyon", "Canlı pusula ve GPS", Icons.Filled.Navigation, testTag = "drawer_maps") { onLaunchApp(DockAppId.MAPS) },
        DrawerTile("Müzik", "Tema içi oynatıcı", Icons.Filled.MusicNote, testTag = "drawer_music") { onLaunchApp(DockAppId.MUSIC) },
        DrawerTile("Telefon", "Tema içi tuş takımı", Icons.Filled.Call, testTag = "drawer_phone") { onLaunchApp(DockAppId.PHONE) },
        DrawerTile("Mesaj & Notlar", "Hızlı sürüş notları", Icons.AutoMirrored.Filled.Message, testTag = "drawer_messages") { onLaunchApp(DockAppId.MESSAGES) },
        DrawerTile("Tarayıcı", "Tema içi web görünümü", Icons.Filled.Language, testTag = "drawer_browser") { onLaunchApp(DockAppId.BROWSER) },
        DrawerTile("Temalar", "${uiState.allPresets.size} kokpit stili", Icons.Filled.Palette, isAccent = true, testTag = "drawer_themes") { onOpenThemes() },
        DrawerTile("Özelleştir", "Widget, renk, düzen", Icons.Filled.Tune, isAccent = true, testTag = "drawer_customize") { onOpenCustomize() }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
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
            Column {
                Text(
                    text = "Uygulamalar & Araçlar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tamamı AKCA CAR içinde çalışır • Harici uygulama açılmaz",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(tiles, key = { it.testTag }) { tile ->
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
                        .height(124.dp)
                        .testTag(tile.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(shapeForIconStyle(uiState.config.iconShape))
                                .background(tokens.primary.copy(alpha = if (tile.isAccent) 0.22f else 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = tokens.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = tile.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
