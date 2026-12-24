package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.BuiltInCatalog
import com.example.model.ClusterCenterMode
import com.example.model.CockpitConfig
import com.example.ui.components.CarBrandCatalog
import com.example.ui.components.CarBrandLogoGraphic
import com.example.ui.components.CockpitCard
import com.example.ui.theme.LocalCockpitTokens
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private val clusterTextSwatches: List<Pair<String, Long>> = listOf(
    "Saf Beyaz" to 0xFFFFFFFF,
    "Buz Gümüş" to 0xFFE2E8F0,
    "Neon Camgöbeği" to 0xFF00F0FF,
    "Buz Mavisi" to 0xFF38BDF8,
    "Siber Pembe" to 0xFFFF2E97,
    "Kehribar" to 0xFFF59E0B,
    "Yarış Kırmızısı" to 0xFFEF4444,
    "Zümrüt" to 0xFF10B981,
    "Şampanya Altın" to 0xFFD9A760
)

fun persistClusterLogoImage(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "cluster_logo").apply { mkdirs() }
    val dest = File(dir, "logo_${System.currentTimeMillis()}.png")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output ->
            input.copyTo(output)
        }
    } ?: return null
    Uri.fromFile(dest).toString()
}.getOrNull()

@Composable
fun DigitalClusterCustomizeDialog(
    config: CockpitConfig,
    onAccent: (Long) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    onOpenThemes: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E1218),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFCBD5E1),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = tokens.primary)
                Text("Dijital Kokpit Özelleştir", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DigitalClusterCustomizeContent(
                    config = config,
                    onAccent = onAccent,
                    onMutate = onMutate,
                    forceDarkText = true
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenThemes()
            }) {
                Text("Tüm Temalar")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Tamam")
            }
        }
    )
}

@Composable
fun DigitalClusterCustomizeCard(
    config: CockpitConfig,
    onAccent: (Long) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    CockpitCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dijital Kokpit Renk & Orta Logo",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Çerçeve/kanat rengi, hız rakam rengi ve ortadaki araç silüetini değiştirin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                }
            }
            DigitalClusterCustomizeContent(
                config = config,
                onAccent = onAccent,
                onMutate = onMutate,
                forceDarkText = false
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalClusterCustomizeContent(
    config: CockpitConfig,
    onAccent: (Long) -> Unit,
    onMutate: ((CockpitConfig) -> CockpitConfig) -> Unit,
    forceDarkText: Boolean
) {
    val tokens = LocalCockpitTokens.current
    val context = LocalContext.current
    val labelColor = if (forceDarkText) Color.White else tokens.onSurface
    val mutedColor = if (forceDarkText) Color(0xFF94A3B8) else tokens.muted
    val activeAccent = config.effectivePrimary()
    val currentTextColor = Color(config.clusterTextHex)

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = persistClusterLogoImage(context, uri)
            if (saved != null) {
                onMutate {
                    it.copy(
                        clusterCenterMode = ClusterCenterMode.CUSTOM_LOGO,
                        clusterCustomLogoUri = saved
                    )
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Çerçeve & Kanat Vurgu Rengi",
            style = MaterialTheme.typography.labelLarge,
            color = labelColor
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BuiltInCatalog.accentSwatches.forEach { (name, hex) ->
                val c = Color(hex)
                val selected = activeAccent == c
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onAccent(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = name,
                            tint = if (c.luminance() > 0.55f) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Hız & Gösterge Rakam Rengi",
            style = MaterialTheme.typography.labelLarge,
            color = labelColor
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            clusterTextSwatches.forEach { (name, hex) ->
                val c = Color(hex)
                val selected = currentTextColor == c
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) activeAccent else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onMutate { it.copy(clusterTextHex = hex) } },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = name,
                            tint = if (c.luminance() > 0.55f) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Orta Alan (Araç / Logo)",
            style = MaterialTheme.typography.labelLarge,
            color = labelColor
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClusterCenterMode.entries.forEach { mode ->
                val selected = config.clusterCenterMode == mode
                Surface(
                    onClick = { onMutate { it.copy(clusterCenterMode = mode) } },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) activeAccent else Color.White.copy(alpha = if (forceDarkText) 0.08f else 0.06f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) activeAccent else mutedColor.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("cluster_center_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            if (activeAccent.luminance() > 0.55f) Color.Black else Color.White
                        } else labelColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (config.clusterCenterMode == ClusterCenterMode.BRAND_LOGO) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Marka Logosu Seçin",
                style = MaterialTheme.typography.labelMedium,
                color = mutedColor
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CarBrandCatalog.brands.forEach { brand ->
                    val selected = config.clusterBrandId == brand.id
                    Surface(
                        onClick = {
                            onMutate {
                                it.copy(
                                    clusterCenterMode = ClusterCenterMode.BRAND_LOGO,
                                    clusterBrandId = brand.id
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) activeAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) activeAccent else mutedColor.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.size(width = 76.dp, height = 74.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CarBrandLogoGraphic(
                                brandId = brand.id,
                                tint = Color.White,
                                accent = activeAccent,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = brand.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) activeAccent else labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (config.clusterCenterMode == ClusterCenterMode.CUSTOM_LOGO) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!config.clusterCustomLogoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = config.clusterCustomLogoUri,
                        contentDescription = "Seçilen Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                            .border(1.dp, activeAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    )
                }
                OutlinedButton(
                    onClick = {
                        logoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_cluster_logo_button")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (config.clusterCustomLogoUri.isNullOrBlank()) "Galeriden Logo Seç" else "Logoyu Değiştir")
                }
                if (!config.clusterCustomLogoUri.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            onMutate {
                                it.copy(
                                    clusterCustomLogoUri = null,
                                    clusterCenterMode = ClusterCenterMode.CAR_ROAD
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Logoyu Kaldır", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (config.clusterCenterMode == ClusterCenterMode.CUSTOM_TEXT) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "2 Satırlı Orta Yazı (Geniş Font)",
                style = MaterialTheme.typography.labelLarge,
                color = labelColor
            )
            OutlinedTextField(
                value = config.clusterTextLine1,
                onValueChange = { v -> onMutate { it.copy(clusterTextLine1 = v.take(16)) } },
                label = { Text("Üst Satır") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = config.clusterTextLine2,
                onValueChange = { v -> onMutate { it.copy(clusterTextLine2 = v.take(16)) } },
                label = { Text("Alt Satır") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Yazı Boyutu", style = MaterialTheme.typography.bodyMedium, color = labelColor)
                Text("${(config.clusterTextScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = activeAccent)
            }
            Slider(
                value = config.clusterTextScale,
                onValueChange = { v -> onMutate { it.copy(clusterTextScale = v) } },
                valueRange = 0.6f..1.5f
            )
        }
    }

    if (config.clusterCenterMode == ClusterCenterMode.BRAND_LOGO ||
        config.clusterCenterMode == ClusterCenterMode.CUSTOM_LOGO ||
        config.clusterCenterMode == ClusterCenterMode.CUSTOM_TEXT
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Logo Boyutu", style = MaterialTheme.typography.bodyMedium, color = labelColor)
                Text("${(config.clusterLogoScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = activeAccent)
            }
            Slider(
                value = config.clusterLogoScale,
                onValueChange = { v -> onMutate { it.copy(clusterLogoScale = v) } },
                valueRange = 0.45f..1.25f
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Arka Plan Yol Çizgileri", style = MaterialTheme.typography.bodyMedium, color = labelColor)
                Text("Kapalıysa logo saf OLED siyah üzerinde görünür.", style = MaterialTheme.typography.bodySmall, color = mutedColor)
            }
            Switch(
                checked = config.clusterShowRoad,
                onCheckedChange = { checked -> onMutate { it.copy(clusterShowRoad = checked) } }
            )
        }
    }
}
