package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CockpitConfig
import com.example.model.ScreensaverStyle
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private val timeoutOptions = listOf(
    30 to "30 sn",
    60 to "1 dk",
    120 to "2 dk",
    300 to "5 dk",
    600 to "10 dk"
)

private fun persistScreensaverImage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "screensaver").apply { mkdirs() }
    // Keep only the latest chosen screensaver image to avoid piling up files
    dir.listFiles()?.forEach { runCatching { it.delete() } }
    val dest = File(dir, "screensaver_${System.currentTimeMillis()}.png")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output ->
            input.copyTo(output)
        }
    } ?: return null
    Uri.fromFile(dest).toString()
}.getOrNull()

private fun clearScreensaverImages(context: Context) {
    runCatching {
        File(context.filesDir, "screensaver").listFiles()?.forEach { it.delete() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreensaverSettingsCard(
    config: CockpitConfig,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onPreviewScreensaver: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val currentTimeoutLabel = timeoutOptions.firstOrNull { it.first == config.screensaverTimeoutSec }?.second
        ?: if (config.screensaverTimeoutSec >= 60) "${config.screensaverTimeoutSec / 60} dk" else "${config.screensaverTimeoutSec} sn"

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = persistScreensaverImage(context, uri)
            if (saved != null) {
                onMutate { it.copy(screensaverCustomImageUri = saved) }
            }
        }
    }

    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Ekran Koruyucu (Bekleme Modu)",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Belirli süre dokunulmadığında saat, hız, çalan müzik ve seçtiğiniz resmi gece ekranında gösterir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                }
                Switch(
                    checked = config.screensaverEnabled,
                    onCheckedChange = { enabled -> onMutate { it.copy(screensaverEnabled = enabled) } }
                )
            }

            if (config.screensaverEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bekleme Süresi", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                        Text(currentTimeoutLabel, style = MaterialTheme.typography.labelLarge, color = tokens.onSurface)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timeoutOptions.forEach { (sec, label) ->
                            val active = config.screensaverTimeoutSec == sec
                            Surface(
                                onClick = { onMutate { it.copy(screensaverTimeoutSec = sec) } },
                                shape = RoundedCornerShape(50),
                                color = if (active) tokens.primary else tokens.surface
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Görünüm Düzeni", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScreensaverStyle.entries.forEach { style ->
                            val active = config.screensaverStyle == style
                            Surface(
                                onClick = { onMutate { it.copy(screensaverStyle = style) } },
                                shape = RoundedCornerShape(50),
                                color = if (active) tokens.primary else tokens.surface
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Custom background image picker (zero-permission Android Photo Picker)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!config.screensaverCustomImageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = config.screensaverCustomImageUri,
                                    contentDescription = "Ekran Koruyucu Resmi Önizlemesi",
                                    contentScale = if (config.screensaverImageFit) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 76.dp, height = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Özel Arka Plan Resmi",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (!config.screensaverCustomImageUri.isNullOrBlank()) "Seçili resim kullanılıyor" else "Galeriden herhangi bir fotoğraf ekleyin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_screensaver_image_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (!config.screensaverCustomImageUri.isNullOrBlank()) "Resmi Değiştir" else "Resim Seç")
                            }
                            if (!config.screensaverCustomImageUri.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        clearScreensaverImages(context)
                                        onMutate { it.copy(screensaverCustomImageUri = null) }
                                    },
                                    modifier = Modifier.testTag("remove_screensaver_image_button")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Kaldır")
                                }
                            }
                        }

                        if (!config.screensaverCustomImageUri.isNullOrBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Resim Görünürlüğü", style = MaterialTheme.typography.bodySmall, color = tokens.onSurface)
                                    Text(
                                        "%${(config.screensaverImageOpacity * 100f).roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.primary
                                    )
                                }
                                Slider(
                                    value = config.screensaverImageOpacity,
                                    onValueChange = { v -> onMutate { it.copy(screensaverImageOpacity = v.coerceIn(0.15f, 1f)) } },
                                    valueRange = 0.15f..1f
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val modes = listOf(false to "Ekranı Doldur", true to "Tam Sığdır")
                                modes.forEach { (isFit, label) ->
                                    val active = config.screensaverImageFit == isFit
                                    Surface(
                                        onClick = { onMutate { it.copy(screensaverImageFit = isFit) } },
                                        shape = RoundedCornerShape(50),
                                        color = if (active) tokens.primary else tokens.surface
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gece Karartma", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        Text("%${(config.screensaverDimLevel * 100f).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                    }
                    Slider(
                        value = config.screensaverDimLevel,
                        onValueChange = { v -> onMutate { it.copy(screensaverDimLevel = v.coerceIn(0f, 0.75f)) } },
                        valueRange = 0f..0.75f
                    )
                }

                ScreensaverToggleRow("Çalan Müzik Bilgisini Göster", config.screensaverShowMusicInfo) { checked ->
                    onMutate { it.copy(screensaverShowMusicInfo = checked) }
                }
                ScreensaverToggleRow("Araç Logosunu Göster", config.screensaverShowLogo) { checked ->
                    onMutate { it.copy(screensaverShowLogo = checked) }
                }
                ScreensaverToggleRow("Tarihi Göster", config.screensaverShowDate) { checked ->
                    onMutate { it.copy(screensaverShowDate = checked) }
                }
                ScreensaverToggleRow("Saniyeyi Göster", config.screensaverShowSeconds) { checked ->
                    onMutate { it.copy(screensaverShowSeconds = checked) }
                }
                ScreensaverToggleRow("Piksel Kaydırma (Ekran Yanığı Koruması)", config.screensaverBurnInShift) { checked ->
                    onMutate { it.copy(screensaverBurnInShift = checked) }
                }

                Button(
                    onClick = onPreviewScreensaver,
                    modifier = Modifier.fillMaxWidth().testTag("preview_screensaver_button")
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ekran Koruyucuyu Şimdi Önizle")
                }
            }
        }
    }
}

@Composable
private fun ScreensaverToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.onSurface,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
