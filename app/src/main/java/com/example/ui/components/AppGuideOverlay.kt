package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalCockpitTokens

enum class GuideTarget {
    NONE,
    THEMES,
    MEDIA,
    SETTINGS_SPEED,
    SETTINGS_VEHICLE,
    SETTINGS_MEDIA,
    SETTINGS_LAYOUT
}

data class GuideStep(
    val id: String,
    val title: String,
    val description: String,
    val locationHint: String,
    val icon: ImageVector,
    val isNew: Boolean = false,
    val actionLabel: String? = null,
    val target: GuideTarget = GuideTarget.NONE
)

/**
 * Versioned usage & "What's New" guide catalog.
 * Bump [CURRENT_GUIDE_VERSION] whenever a new feature is shipped so the guide
 * automatically appears again even if a user dismissed an older version.
 */
object AppGuideCatalog {
    const val CURRENT_GUIDE_VERSION: Int = 3
    const val CURRENT_GUIDE_VERSION_LABEL: String = "Güncelleme Rehberi v3"

    val steps: List<GuideStep> = listOf(
        GuideStep(
            id = "live_embedded_map",
            title = "Canlı Harita & Varsayılan Harita",
            description = "Ana ekranda ve 12 yeni haritalı temada aktif canlı harita görünür. Wi‑Fi, Bluetooth, USB veya hücresel internetin tamamını destekler; haritaya dokununca seçtiğiniz varsayılan harita uygulaması (Google Maps, Yandex, Waze vb.) açılır.",
            locationHint = "Ayarlar → Sürüş & Güvenlik → Hız & Tabela → Varsayılan Harita",
            icon = Icons.Filled.GpsFixed,
            isNew = true,
            actionLabel = "Harita Ayarına Git",
            target = GuideTarget.SETTINGS_SPEED
        ),
        GuideStep(
            id = "new_22_themes",
            title = "22 Yeni Kokpit Teması Eklendi",
            description = "Glass2, S5, Circle, Butterfly, N2–N7, 3D Zümrüt, Bento, Card, Line, S1, S4, V1, Orbit, Big Icon, Classic, Flexure ve 3D Krom temaları tüm kurallarla (saat & müzik, tahmini vites, sabit dock, büyük hız tabelası) eklendi.",
            locationHint = "Tema Galerisi → Canlı Haritalı / Metalik & 3D Kokpitler",
            icon = Icons.Filled.Palette,
            isNew = true,
            actionLabel = "Yeni Temaları Aç",
            target = GuideTarget.THEMES
        ),
        GuideStep(
            id = "gear_speedo",
            title = "Tahmini Vites (OBD Yokken)",
            description = "OBD cihazı bağlı olmasa bile hız göstergesinin hemen yanında aracınızın vites sayısına göre tahmini vites (ör. 5 ileri: 0–20 1., 20–40 2., 40–60 3., 60–80 4., 80+ 5.) gösterilir.",
            locationHint = "Ayarlar → Sürüş & Güvenlik → Araç & OBD → Vites Göstergesi",
            icon = Icons.Filled.Speed,
            isNew = false,
            actionLabel = "Vites Ayarlarına Git",
            target = GuideTarget.SETTINGS_VEHICLE
        ),
        GuideStep(
            id = "collapsible_settings",
            title = "Açılır-Kapanır Ayarlar",
            description = "Yatay ekranlarda karmaşayı önlemek için Ayarlar menüsündeki ana kategori başlıklarına ve alt bölüm kartlarına dokunarak açıp kapatabilirsiniz.",
            locationHint = "Ayarlar ekranı sol menü ve sağ kart başlıkları",
            icon = Icons.Filled.Tune,
            isNew = false,
            actionLabel = "Ayarlara Git",
            target = GuideTarget.SETTINGS_LAYOUT
        ),
        GuideStep(
            id = "clock_music_header",
            title = "Her Temada Saat & Çalan Müzik",
            description = "Odaklanma temaları hariç tüm temaların üst çubuğunda saat ve o an çalan şarkı bilgisi birlikte görünür. Dokunarak tam ekran medya oynatıcıyı açabilirsiniz.",
            locationHint = "Ana ekran üst çubuk (Saat • Müzik)",
            icon = Icons.Filled.MusicNote,
            isNew = true,
            actionLabel = "Medya Ekranını Aç",
            target = GuideTarget.MEDIA
        ),
        GuideStep(
            id = "default_music_only",
            title = "Varsayılan Müzik Uygulaması",
            description = "Şarkı çalmıyorken Oynat, Sonraki veya Önceki tuşuna bastığınızda yalnızca seçili varsayılan müzik uygulamanız başlatılır; arka planda gerekiyorsa uygulama otomatik açılır.",
            locationHint = "Ayarlar → Medya & Kısayollar → Medya",
            icon = Icons.Filled.LibraryMusic,
            isNew = true,
            actionLabel = "Medya Ayarlarına Git",
            target = GuideTarget.SETTINGS_MEDIA
        ),
        GuideStep(
            id = "speed_limit_seconds",
            title = "Saniye Bazlı Hız Limiti & Wi‑Fi/BT",
            description = "Yol hız limiti metre yerine seçtiğiniz saniye aralığıyla yenilenir. SIM kartsız multimedyalarda Wi‑Fi, Bluetooth veya USB internet üzerinden de otomatik sorgulama yapılır.",
            locationHint = "Ayarlar → Sürüş & Güvenlik → Hız & Güvenlik",
            icon = Icons.Filled.GpsFixed,
            isNew = true,
            actionLabel = "Hız Ayarlarına Git",
            target = GuideTarget.SETTINGS_SPEED
        ),
        GuideStep(
            id = "car_silhouette_fx",
            title = "Araç Silüeti & Işık Efektleri",
            description = "Dijital Kadran ve araç silüetli temalarda park/gece modunda ön farlar ve kırmızı arka stoplar yanar, hareket halinde yol çizgileri hıza göre akar. Kapı/bagaj/dörtlü önizlemeleri manueldir.",
            locationHint = "Ayarlar → Araç & OBD → Araç Silüeti & Işıklar",
            icon = Icons.Filled.DirectionsCar,
            isNew = true,
            actionLabel = "Işıkları Test Et",
            target = GuideTarget.SETTINGS_VEHICLE
        ),
        GuideStep(
            id = "shared_dock",
            title = "Tüm Temalarda Sabit Dock",
            description = "Alt çubuğa eklediğiniz uygulamalar odaklanma temaları hariç tüm temalarda sabit kalır. Simge boyutunu, aralığını ve çubuk yüksekliğini istediğiniz gibi ayarlayabilirsiniz.",
            locationHint = "Ayarlar → Tasarım & Görünüm → Yerleşim → Dock Boyutları",
            icon = Icons.Filled.Dock,
            isNew = true,
            actionLabel = "Dock Ayarlarına Git",
            target = GuideTarget.SETTINGS_LAYOUT
        ),
        GuideStep(
            id = "themes_quick",
            title = "Tema Değiştirme & Galeri",
            description = "Palet simgesine dokunarak tüm temaları ve varyasyonları görebilir, üst çubuktaki tema adına basarak temalar arasında hızlıca geçiş yapabilirsiniz.",
            locationHint = "Ana ekran üst çubuk → Palet simgesi",
            icon = Icons.Filled.Palette,
            isNew = false,
            actionLabel = "Temaları Aç",
            target = GuideTarget.THEMES
        )
    )
}

@Composable
fun AppGuideDialog(
    initialFilterNewOnly: Boolean = false,
    onClose: (dontShowAgain: Boolean) -> Unit,
    onNavigateTarget: (target: GuideTarget, dontShowAgain: Boolean) -> Unit
) {
    val tokens = LocalCockpitTokens.current
    var showNewOnly by remember { mutableStateOf(initialFilterNewOnly) }
    val visibleSteps = remember(showNewOnly) {
        val list = if (showNewOnly) AppGuideCatalog.steps.filter { it.isNew } else AppGuideCatalog.steps
        list.ifEmpty { AppGuideCatalog.steps }
    }
    var stepIndex by remember(showNewOnly) { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, (visibleSteps.size - 1).coerceAtLeast(0))
    val current = visibleSteps[safeIndex]
    var dontShowAgain by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { onClose(dontShowAgain) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tokens.surface,
            border = BorderStroke(1.2.dp, tokens.primary.copy(alpha = 0.4f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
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
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primary.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = tokens.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Kullanım Rehberi & Yenilikler",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${AppGuideCatalog.CURRENT_GUIDE_VERSION_LABEL} • Adım ${safeIndex + 1}/${visibleSteps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted
                                )
                            }
                        }
                        IconButton(
                            onClick = { onClose(dontShowAgain) },
                            modifier = Modifier.testTag("guide_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = tokens.muted)
                        }
                    }

                    // Filter chips: Tümü / Yenilikler
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GuideFilterChip(
                            label = "Yenilikler (${AppGuideCatalog.steps.count { it.isNew }})",
                            selected = showNewOnly,
                            onClick = { showNewOnly = true }
                        )
                        GuideFilterChip(
                            label = "Tümü (${AppGuideCatalog.steps.size})",
                            selected = !showNewOnly,
                            onClick = { showNewOnly = false }
                        )
                    }

                    // Body: List + Detail on wide/landscape, single step on compact
                    val stepDetailContent: @Composable (Modifier) -> Unit = { mod ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = tokens.background.copy(alpha = 0.65f),
                            border = BorderStroke(0.9.dp, tokens.primary.copy(alpha = 0.25f)),
                            modifier = mod
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(tokens.primary.copy(alpha = 0.18f))
                                    ) {
                                        Icon(
                                            imageVector = current.icon,
                                            contentDescription = null,
                                            tint = tokens.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = current.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (current.isNew) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = tokens.primary
                                                ) {
                                                    Text(
                                                        text = "YENİ",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = current.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.onSurface.copy(alpha = 0.92f)
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.primary.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Nerede: ${current.locationHint}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }

                                if (current.actionLabel != null && current.target != GuideTarget.NONE) {
                                    OutlinedButton(
                                        onClick = { onNavigateTarget(current.target, dontShowAgain) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("guide_go_to_feature_button")
                                    ) {
                                        Text(current.actionLabel)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(230.dp)
                                    .heightIn(max = 310.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                visibleSteps.forEachIndexed { idx, step ->
                                    val active = idx == safeIndex
                                    Surface(
                                        onClick = { stepIndex = idx },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) tokens.primary.copy(alpha = 0.18f) else tokens.background.copy(alpha = 0.35f),
                                        border = BorderStroke(
                                            width = if (active) 1.dp else 0.7.dp,
                                            color = if (active) tokens.primary else tokens.muted.copy(alpha = 0.18f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = step.icon,
                                                contentDescription = null,
                                                tint = if (active) tokens.primary else tokens.muted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = step.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (active) tokens.primary else tokens.onSurface,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (step.isNew) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(tokens.primary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            stepDetailContent(Modifier.weight(1f))
                        }
                    } else {
                        stepDetailContent(Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            visibleSteps.forEachIndexed { idx, _ ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (idx == safeIndex) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == safeIndex) tokens.primary
                                            else tokens.muted.copy(alpha = 0.3f)
                                        )
                                )
                            }
                        }
                    }

                    // Footer: Don't show again + Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { dontShowAgain = !dontShowAgain }
                                .padding(end = 8.dp)
                                .testTag("guide_dont_show_again_row")
                        ) {
                            Checkbox(
                                checked = dontShowAgain,
                                onCheckedChange = { dontShowAgain = it },
                                modifier = Modifier.testTag("guide_dont_show_again_checkbox")
                            )
                            Column {
                                Text(
                                    text = "Bir daha gösterme",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.onSurface
                                )
                                Text(
                                    text = "Yeni özellik gelince tekrar açılır",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (safeIndex > 0) {
                                TextButton(
                                    onClick = { stepIndex = (safeIndex - 1).coerceAtLeast(0) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Geri")
                                }
                            }
                            if (safeIndex < visibleSteps.lastIndex) {
                                Button(
                                    onClick = { stepIndex = safeIndex + 1 },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("guide_next_button")
                                ) {
                                    Text("İleri")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Button(
                                    onClick = { onClose(dontShowAgain) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("guide_done_button")
                                ) {
                                    Text("Tamam")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.primary else tokens.background.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tokens.primary else tokens.muted.copy(alpha = 0.25f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
