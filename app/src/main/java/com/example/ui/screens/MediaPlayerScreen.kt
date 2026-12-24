package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CockpitConfig
import com.example.system.LocalTrack
import com.example.system.MediaNotificationListener
import com.example.system.launchAppByPackage
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import com.example.viewmodel.CockpitUiState
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MediaPlayerScreen(
    uiState: CockpitUiState,
    onBack: () -> Unit,
    onAddLocalTracks: (List<LocalTrack>) -> Unit,
    onSelectTrackIndex: (Int) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolumeSlider: (Float) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit = {},
    onNotify: (String) -> Unit = {}
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    var showMusicPicker by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val tracks = uris.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val displayName = resolveTrackName(context, uri)
                LocalTrack(uriString = uri.toString(), title = displayName)
            }
            onAddLocalTracks(tracks)
        }
    }

    val currentTrack = uiState.playlist.getOrNull(uiState.currentTrackIndex)
    val infinite = rememberInfiniteTransition(label = "media_eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "eq_phase"
    )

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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("media_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = tokens.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dahili Medya Kontrolcüsü",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (currentTrack != null) "Tema içi oynatıcı aktif" else "Arka plan ses kontrolü aktif • Uygulama dışına çıkmaz",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
            OutlinedButton(
                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                modifier = Modifier.testTag("media_pick_files_button")
            ) {
                Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Müzik Seç")
            }
        }

        // Default music app target selector strip
        val targetLabel = uiState.config.defaultMusicAppLabel.ifBlank { "Otomatik (Aktif Medya)" }
        val openPkg = uiState.nowPlaying.packageName.ifBlank { uiState.config.defaultMusicAppPackage }
        val openLabel = if (uiState.nowPlaying.packageName.isNotBlank()) "Uygulamayı Aç" else targetLabel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.material3.Surface(
                onClick = { showMusicPicker = true },
                shape = RoundedCornerShape(50),
                color = tokens.primary.copy(alpha = 0.14f),
                border = androidx.compose.foundation.BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f)),
                modifier = Modifier.weight(1f).testTag("media_pick_default_app_chip")
            ) {
                Text(
                    text = "Kontrol Hedefi: $targetLabel • Değiştir",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
            if (openPkg.isNotBlank()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        if (!launchAppByPackage(context, openPkg)) {
                            onNotify("$openLabel açılamadı")
                        }
                    },
                    modifier = Modifier.testTag("media_open_default_app_btn")
                ) {
                    Text("Aç")
                }
            }
        }

        if (!uiState.hasMediaListenerAccess && currentTrack == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        MediaNotificationListener.openNotificationAccessSettings(context)
                        onNotify("Listeden AKCA CAR için bildirim erişimini açın")
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surface.copy(alpha = 0.85f),
                    border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("media_enable_info_access_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Çalan şarkı adı ve albüm kapağı kapalı",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Spotify, YouTube Music vb. şarkı bilgisi için dokunup izin açın.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted
                            )
                        }
                        Text(
                            text = "İzni Aç",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showMusicPicker) {
            MusicAppPickerDialog(
                selectedPackage = uiState.config.defaultMusicAppPackage,
                onDismiss = { showMusicPicker = false },
                onSelect = { pkg, label ->
                    onMutate {
                        it.copy(
                            defaultMusicAppPackage = pkg,
                            defaultMusicAppLabel = label
                        )
                    }
                    onNotify(if (pkg.isBlank()) "Medya kontrolü: Otomatik" else "Varsayılan müzik uygulaması: $label")
                    showMusicPicker = false
                }
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            val playerDeck: @Composable (Modifier) -> Unit = { mod ->
                CockpitCard(modifier = mod, contentPadding = 18) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Track art / Visualizer centerpiece
                        val nowPlaying = uiState.nowPlaying
                        val artBitmap = remember(nowPlaying.albumArt) {
                            nowPlaying.albumArt?.asImageBitmap()
                        }
                        val displayTitle = when {
                            nowPlaying.hasTrackInfo -> nowPlaying.title
                            currentTrack != null -> currentTrack.title
                            else -> "Sistem Medya Kontrolü"
                        }
                        val displaySubtitle = when {
                            nowPlaying.hasTrackInfo && nowPlaying.subtitleText.isNotBlank() -> buildString {
                                append(nowPlaying.subtitleText)
                                if (nowPlaying.album.isNotBlank() && nowPlaying.album != nowPlaying.title) {
                                    append(" • ")
                                    append(nowPlaying.album)
                                }
                            }
                            nowPlaying.hasTrackInfo && nowPlaying.isPlaying -> "Çalıyor"
                            nowPlaying.hasTrackInfo -> "Duraklatıldı"
                            currentTrack != null && uiState.isMediaPlaying -> "Çalıyor • ${uiState.currentTrackIndex + 1}/${uiState.playlist.size}"
                            currentTrack != null -> "Duraklatıldı • ${uiState.currentTrackIndex + 1}/${uiState.playlist.size}"
                            uiState.isMediaPlaying -> "Arka plan oynatma komutu aktif"
                            else -> "Cihazdaki veya USB'deki müziği buradan yönetin"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (artBitmap != null) {
                                Image(
                                    bitmap = artBitmap,
                                    contentDescription = "Albüm Kapağı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.ic_akca_logo),
                                    contentDescription = "AKCA CAR Medya",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Live Equalizer Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            repeat(18) { i ->
                                val barFrac = if (uiState.isMediaPlaying) {
                                    0.22f + 0.78f * ((sin(phase + i * 0.65f) + 1f) / 2f)
                                } else {
                                    0.14f
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(barFrac)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.isMediaPlaying) tokens.primary.copy(alpha = 0.85f)
                                            else tokens.muted.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }

                        // Seek bar (local track or active external session with duration)
                        val seekDurationMs = if (currentTrack != null) uiState.mediaDurationMs else uiState.nowPlaying.durationMs.toInt()
                        val seekPositionMs = if (currentTrack != null) uiState.mediaPositionMs else uiState.nowPlaying.positionMs.toInt()
                        if (seekDurationMs > 0) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Slider(
                                    value = seekPositionMs.toFloat().coerceIn(0f, seekDurationMs.toFloat()),
                                    valueRange = 0f..seekDurationMs.toFloat(),
                                    onValueChange = { onSeek(it.toInt()) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(formatDuration(seekPositionMs), style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                    Text(formatDuration(seekDurationMs), style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                }
                            }
                        }

                        // Main transport controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrev,
                                modifier = Modifier.testTag("full_media_prev")
                            ) {
                                Icon(Icons.Filled.SkipPrevious, "Önceki Parça", tint = tokens.onSurface, modifier = Modifier.size(34.dp))
                            }
                            Surface(
                                onClick = onPlayPause,
                                shape = CircleShape,
                                color = tokens.primary,
                                modifier = Modifier.testTag("full_media_play")
                            ) {
                                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (uiState.isMediaPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Oynat veya Duraklat",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.testTag("full_media_next")
                            ) {
                                Icon(Icons.Filled.SkipNext, "Sonraki Parça", tint = tokens.onSurface, modifier = Modifier.size(34.dp))
                            }
                        }

                        // Volume Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(20.dp))
                            Slider(
                                value = uiState.volumeFraction,
                                onValueChange = onVolumeSlider,
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(uiState.volumeFraction * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.onSurface
                            )
                        }
                    }
                }
            }

            val queuePanel: @Composable (Modifier) -> Unit = { mod ->
                CockpitCard(modifier = mod, contentPadding = 14) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (uiState.playlist.isEmpty()) "Çalma Listesi (Yerel / USB)" else "Çalma Listesi (${uiState.playlist.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.onSurface
                        )
                        if (uiState.playlist.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = tokens.muted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Şu an sistem oynatıcısını doğrudan buradan kontrol ediyorsunuz.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                                    Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cihazdan / USB'den Müzik Ekle")
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(uiState.playlist) { idx, track ->
                                    val active = idx == uiState.currentTrackIndex
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) tokens.primary.copy(alpha = 0.2f) else tokens.muted.copy(alpha = 0.08f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) tokens.primary else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTrackIndex(idx) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (active && uiState.isMediaPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = if (active) tokens.primary else tokens.muted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (active) tokens.primary else tokens.onSurface,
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

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                ) {
                    playerDeck(Modifier.weight(1.2f).fillMaxHeight())
                    queuePanel(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(tokens.widgetSpacing)
                ) {
                    playerDeck(Modifier.weight(1.25f).fillMaxWidth())
                    queuePanel(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

private fun resolveTrackName(context: android.content.Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val raw = cursor.getString(idx)
                    if (!raw.isNullOrBlank()) {
                        return raw.substringBeforeLast('.')
                    }
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Ses Dosyası"
}

private fun formatDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
