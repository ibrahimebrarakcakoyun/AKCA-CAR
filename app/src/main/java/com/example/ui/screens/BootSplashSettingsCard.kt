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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.BootSplashMode
import com.example.model.BootSplashStyle
import com.example.model.CockpitConfig
import com.example.ui.components.CarBrandCatalog
import com.example.ui.components.CarBrandLogoGraphic
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import java.io.File
import java.io.FileOutputStream

private fun persistBootSplashImage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "boot_splash").apply { mkdirs() }
    val dest = File(dir, "welcome_${System.currentTimeMillis()}.png")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output ->
            input.copyTo(output)
        }
    } ?: return null
    Uri.fromFile(dest).toString()
}.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BootSplashSettingsCard(
    config: CockpitConfig,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onPreviewBootSplash: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = persistBootSplashImage(context, uri)
            if (saved != null) {
                onMutate {
                    it.copy(
                        bootSplashMode = BootSplashMode.CUSTOM_IMAGE,
                        bootSplashCustomImageUri = saved
                    )
                }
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
                    Text("Açılış Selamlaması", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Multimedya ve tema açılırken seçtiğiniz araç logosu, görsel veya söz ile karşılar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                }
                Switch(
                    checked = config.bootSplashEnabled,
                    onCheckedChange = { enabled -> onMutate { it.copy(bootSplashEnabled = enabled) } }
                )
            }

            if (config.bootSplashEnabled) {
                // Duration chips + slider
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gösterim Süresi", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                        Text("${config.bootSplashDurationSec} saniye", style = MaterialTheme.typography.labelLarge, color = tokens.onSurface)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 5, 8, 10, 12).forEach { sec ->
                            val active = config.bootSplashDurationSec == sec
                            Surface(
                                onClick = { onMutate { it.copy(bootSplashDurationSec = sec) } },
                                shape = RoundedCornerShape(50),
                                color = if (active) tokens.primary else tokens.surface
                            ) {
                                Text(
                                    text = "$sec sn",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = config.bootSplashDurationSec.toFloat(),
                        onValueChange = { v -> onMutate { it.copy(bootSplashDurationSec = v.toInt()) } },
                        valueRange = 2f..15f
                    )
                }

                // Mode selector
                Text("Selamlama Türü", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BootSplashMode.entries.forEach { mode ->
                        val active = config.bootSplashMode == mode
                        Surface(
                            onClick = { onMutate { it.copy(bootSplashMode = mode) } },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.primary else tokens.surface
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Car brand logo selector
                if (config.bootSplashMode == BootSplashMode.BRAND_LOGO) {
                    Text("Araç Markası Logosu", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CarBrandCatalog.brands.forEach { brand ->
                            val selected = config.bootSplashBrandId == brand.id
                            Surface(
                                onClick = {
                                    onMutate {
                                        it.copy(
                                            bootSplashBrandId = brand.id,
                                            bootSplashSubtitle = if (it.bootSplashSubtitle.isBlank()) brand.defaultSubtitle else it.bootSplashSubtitle
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) tokens.primary.copy(alpha = 0.2f) else tokens.surface.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 0.75.dp,
                                    color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.width(86.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    CarBrandLogoGraphic(
                                        brandId = brand.id,
                                        tint = if (tokens.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                        accent = tokens.primary,
                                        modifier = Modifier.size(width = 62.dp, height = 44.dp),
                                        cornerRadius = 10.dp
                                    )
                                    Text(
                                        text = brand.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) tokens.primary else tokens.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom image picker
                if (config.bootSplashMode == BootSplashMode.CUSTOM_IMAGE) {
                    Text(
                        text = "Aracınızın orijinal şeffaf PNG veya JPG logosunu galeriden/USB'den seçerek birebir kullanabilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!config.bootSplashCustomImageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = config.bootSplashCustomImageUri,
                                contentDescription = "Seçili Açılış Görseli",
                                contentScale = if (config.bootSplashCustomScaleFit) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("boot_splash_pick_image_btn")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galeriden Logo / Resim Seç")
                        }
                        if (!config.bootSplashCustomImageUri.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    onMutate {
                                        it.copy(
                                            bootSplashCustomImageUri = null,
                                            bootSplashMode = BootSplashMode.AKCA_LOGO
                                        )
                                    }
                                }
                            ) {
                                Text("Kaldır", color = Color(0xFFEF4444))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Çerçevesiz Sığdır (Şeffaf PNG Logo)", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                        Switch(
                            checked = config.bootSplashCustomScaleFit,
                            onCheckedChange = { fit -> onMutate { it.copy(bootSplashCustomScaleFit = fit) } }
                        )
                    }
                }

                // Greeting title & motto inputs
                OutlinedTextField(
                    value = config.bootSplashTitle,
                    onValueChange = { v -> onMutate { it.copy(bootSplashTitle = v.take(40)) } },
                    label = { Text("Selamlama Başlığı") },
                    placeholder = { Text("Hoş Geldiniz") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.bootSplashSubtitle,
                    onValueChange = { v -> onMutate { it.copy(bootSplashSubtitle = v.take(90)) } },
                    label = { Text("Açılış Sözü / Mesajı") },
                    placeholder = { Text("İyi yolculuklar, güvenli sürüşler.") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Style chips + clock switch
                Text("Görünüm Stili", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BootSplashStyle.entries.forEach { st ->
                        val active = config.bootSplashStyle == st
                        Surface(
                            onClick = { onMutate { it.copy(bootSplashStyle = st) } },
                            shape = RoundedCornerShape(50),
                            color = if (active) tokens.primary else tokens.surface
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Açılışta Saat & Tarih Göster", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface)
                    Switch(
                        checked = config.bootSplashShowClock,
                        onCheckedChange = { checked -> onMutate { it.copy(bootSplashShowClock = checked) } }
                    )
                }

                Button(
                    onClick = onPreviewBootSplash,
                    modifier = Modifier.fillMaxWidth().testTag("preview_boot_splash_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Selamlamayı Şimdi Önizle (${config.bootSplashDurationSec} sn)")
                }
            }
        }
    }
}
