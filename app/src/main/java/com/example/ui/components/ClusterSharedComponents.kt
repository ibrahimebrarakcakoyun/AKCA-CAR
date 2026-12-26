package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DockSlotConfig
import com.example.system.ObdDeviceOption
import com.example.system.ObdTelemetry
import com.example.system.launchAppByPackage
import com.example.ui.screens.rememberInstalledAppIcon
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun SpeedLimitSignBadge(
    limitKmh: Int,
    roadLabel: String,
    isOverspeed: Boolean,
    sizeDp: Dp = 84.dp
) {
    val borderWidth = (sizeDp * 0.125f).coerceIn(4.5.dp, 12.dp)
    val fontSizeSp = (sizeDp.value * 0.40f).coerceIn(15f, 44f).sp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(if (isOverspeed) Color(0xFFFFE4E6) else Color(0xFFF8FAFC))
                .border(borderWidth, Color(0xFFDC2626), CircleShape)
        ) {
            Text(
                text = limitKmh.toString(),
                color = Color(0xFF0F172A),
                fontSize = fontSizeSp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
        if (roadLabel.isNotBlank()) {
            Spacer(modifier = Modifier.size(3.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.82f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f))
            ) {
                Text(
                    text = roadLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (sizeDp.value * 0.135f).coerceIn(9f, 12f).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun OverspeedWarningBanner(
    modifier: Modifier = Modifier,
    text: String = "AŞIRI HIZ UYARISI!",
    subtitle: String = "Hız limitinin üzerindesiniz"
) {
    // Show for 5 seconds, hide for 8 seconds, repeat continuously until speed drops below limit
    var isVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            isVisible = true
            kotlinx.coroutines.delay(5_000L)
            isVisible = false
            kotlinx.coroutines.delay(8_000L)
        }
    }

    val infinite = rememberInfiniteTransition(label = "overspeed_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "overspeed_alpha"
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220)),
        exit = fadeOut(tween(280)) + scaleOut(targetScale = 0.92f, animationSpec = tween(280)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFB91C1C).copy(alpha = 0.96f),
            border = BorderStroke(3.dp, Color(0xFFFCA5A5).copy(alpha = pulse)),
            shadowElevation = 12.dp,
            modifier = Modifier.alpha(pulse)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Aşırı hız uyarısı",
                    tint = Color(0xFFFFF1F2),
                    modifier = Modifier.size(34.dp)
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color(0xFFFFE4E6),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FixedShortcutSlotButton(
    slot: DockSlotConfig?,
    sizeDp: Dp = 48.dp,
    accent: Color,
    onAssign: () -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val pkg = slot?.appPackageName.orEmpty()
    val hasApp = pkg.isNotBlank()
    val iconBitmap = if (hasApp) rememberInstalledAppIcon(pkg) else null

    Surface(
        shape = CircleShape,
        color = if (hasApp) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasApp) accent.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.2f)
        ),
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .combinedClickable(
                onClick = {
                    if (hasApp) {
                        if (!launchAppByPackage(context, pkg)) {
                            onNotify("${slot?.effectiveLabel ?: "Uygulama"} açılamadı")
                        }
                    } else {
                        onAssign()
                    }
                },
                onLongClick = onAssign
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            when {
                hasApp && iconBitmap != null -> {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = slot?.effectiveLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(sizeDp * 0.66f)
                            .clip(CircleShape)
                    )
                }
                hasApp -> {
                    Text(
                        text = slot?.effectiveLabel?.take(2)?.uppercase().orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Kısayol Ekle",
                        tint = Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ObdDevicePickerDialog(
    obdTelemetry: ObdTelemetry,
    onListPaired: () -> List<ObdDeviceOption>,
    onConnect: (address: String, name: String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCockpitTokens.current
    var devices by remember { mutableStateOf<List<ObdDeviceOption>>(emptyList()) }
    var permissionDenied by remember { mutableStateOf(false) }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            devices = onListPaired()
        } else {
            permissionDenied = true
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            devices = onListPaired()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (obdTelemetry.isConnected) Icons.Filled.BluetoothConnected else Icons.Filled.Bluetooth,
                    contentDescription = null,
                    tint = tokens.primary
                )
                Text("OBD-II Bluetooth Bağlantısı")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = obdTelemetry.statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (obdTelemetry.isConnected) Color(0xFF4ADE80) else tokens.muted
                )
                if (obdTelemetry.isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bağlantıyı Kes")
                    }
                }
                when {
                    permissionDenied -> {
                        Text(
                            text = "Eşleştirilmiş ELM327 cihazlarını görmek için Bluetooth izni vermelisiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF59E0B)
                        )
                    }
                    devices.isEmpty() -> {
                        Text(
                            text = "Eşleştirilmiş Bluetooth cihazı bulunamadı. Önce telefon/multimedya Bluetooth ayarlarından OBD-II (ELM327) adaptörünüzü eşleştirin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                            textAlign = TextAlign.Start
                        )
                    }
                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(devices, key = { it.address }) { dev ->
                                Surface(
                                    onClick = {
                                        onConnect(dev.address, dev.name)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(0.75.dp, tokens.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Bluetooth, null, tint = tokens.primary, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(dev.name, style = MaterialTheme.typography.titleSmall, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(dev.address, style = MaterialTheme.typography.labelSmall, color = tokens.muted)
                                        }
                                        Text("Bağlan", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}
