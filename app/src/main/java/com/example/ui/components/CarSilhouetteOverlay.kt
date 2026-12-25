package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.CockpitConfig
import com.example.model.VehicleLightsMode
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.sin

fun resolveLightsOn(
    config: CockpitConfig,
    isSystemDark: Boolean,
    currentTimeMillis: Long
): Boolean = when (config.vehicleLightsMode) {
    VehicleLightsMode.ON -> true
    VehicleLightsMode.OFF -> false
    VehicleLightsMode.AUTO_NIGHT -> {
        val hour = rememberHourOfDay(currentTimeMillis)
        isSystemDark || config.nightDimmer > 0.15f || hour >= 19 || hour < 6
    }
}

private fun rememberHourOfDay(timeMillis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timeMillis
    return cal.get(Calendar.HOUR_OF_DAY)
}

/**
 * Interactive lighting, driving motion, and door/trunk/hazard overlay designed for themes
 * featuring the rear-view coupe silhouette (`img_wp_digital_cluster.jpg`).
 *
 * - Parking / night lights (`lightsOn`): xenon front road beams + LED taillight bars + asphalt reflection.
 * - Motion (`speedKmh > 1`): smooth speed-proportional perspective highway dashes & road streaks; paused at 0 km/h.
 * - Doors / trunk / hazards: animated manual/preview visual feedback (standard ELM327 OBD-II does not broadcast them).
 */
@Composable
fun CarSilhouetteFxOverlay(
    speedKmh: Float,
    lightsOn: Boolean,
    leftDoorOpen: Boolean,
    rightDoorOpen: Boolean,
    trunkOpen: Boolean,
    hazardsOn: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isMoving = speedKmh > 1f
    val clampedSpeed = speedKmh.coerceIn(0f, 220f)
    val speedFrac = (clampedSpeed / 160f).coerceIn(0f, 1f)

    // Smoothly accumulated road scroll phase so speed changes never jump visually
    var roadPhase by remember { mutableFloatStateOf(0f) }
    var subtleBob by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isMoving, clampedSpeed) {
        if (!isMoving) {
            subtleBob = 0f
            return@LaunchedEffect
        }
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dtSec = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastNs = nowNs
            // Speed-proportional cadence (calm crawl at 20 km/h, brisk rush at 120 km/h)
            val cyclesPerSec = 0.25f + (clampedSpeed / 65f)
            roadPhase = (roadPhase + dtSec * cyclesPerSec) % 1f
            subtleBob = sin(nowNs / 140_000_000.0).toFloat() * (0.3f + speedFrac * 1.4f)
        }
    }

    var hazardBlinkOn by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(hazardsOn) {
        if (!hazardsOn) {
            hazardBlinkOn = 0f
            return@LaunchedEffect
        }
        while (true) {
            hazardBlinkOn = 1f
            delay(460L)
            hazardBlinkOn = 0f
            delay(460L)
        }
    }

    val lightsAlpha by animateFloatAsState(
        targetValue = if (lightsOn) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "silhouette_lights"
    )
    val leftDoorAnim by animateFloatAsState(
        targetValue = if (leftDoorOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "left_door"
    )
    val rightDoorAnim by animateFloatAsState(
        targetValue = if (rightDoorOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "right_door"
    )
    val trunkAnim by animateFloatAsState(
        targetValue = if (trunkOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "trunk_open"
    )
    val brakeBoost = if (speedKmh < 3f && lightsOn) 1.25f else 1f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val horizonY = h * 0.52f
        val carCenterY = h * 0.67f + subtleBob
        val carHalfW = (w * 0.135f).coerceIn(48f, 155f)
        val carHalfH = (h * 0.11f).coerceIn(28f, 84f)

        // 1) Headlight beams projected forward onto the asphalt when parking/night lights are ON
        if (lightsAlpha > 0.01f) {
            val leftBeam = Path().apply {
                moveTo(cx - carHalfW * 0.85f, carCenterY + carHalfH * 0.25f)
                lineTo(cx - carHalfW * 2.15f, horizonY - h * 0.02f)
                lineTo(cx - carHalfW * 0.25f, horizonY - h * 0.02f)
                lineTo(cx - carHalfW * 0.45f, carCenterY + carHalfH * 0.25f)
                close()
            }
            val rightBeam = Path().apply {
                moveTo(cx + carHalfW * 0.85f, carCenterY + carHalfH * 0.25f)
                lineTo(cx + carHalfW * 2.15f, horizonY - h * 0.02f)
                lineTo(cx + carHalfW * 0.25f, horizonY - h * 0.02f)
                lineTo(cx + carHalfW * 0.45f, carCenterY + carHalfH * 0.25f)
                close()
            }
            val beamBrush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.55f to Color(0xFFFFF8E1).copy(alpha = 0.09f * lightsAlpha),
                1f to Color(0xFFE0F2FE).copy(alpha = 0.22f * lightsAlpha),
                startY = horizonY - h * 0.02f,
                endY = carCenterY + carHalfH * 0.35f
            )
            drawPath(leftBeam, brush = beamBrush)
            drawPath(rightBeam, brush = beamBrush)
        }

        // 2) Speed-reactive perspective highway lane dashes & side motion streaks
        if (isMoving) {
            val dashCount = 6
            for (i in 0 until dashCount) {
                val tRaw = (i + roadPhase) / dashCount.toFloat()
                val t = tRaw * tRaw // perspective acceleration toward viewer
                val yStart = horizonY + (h - horizonY) * t
                val segLen = (8f + 36f * t) * (0.75f + speedFrac * 0.65f)
                val yEnd = (yStart + segLen).coerceAtMost(h)
                val alpha = ((0.18f + 0.56f * t) * (0.45f + speedFrac * 0.55f)).coerceIn(0f, 0.85f)
                val strokeW = (1.2f + 3.2f * t).dp.toPx() * 0.45f

                // Left lane perspective dash
                val laneSpreadStart = carHalfW * (0.62f + t * 2.15f)
                val laneSpreadEnd = carHalfW * (0.62f + (t + 0.09f).coerceAtMost(1.2f) * 2.15f)
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(cx - laneSpreadStart, yStart),
                    end = Offset(cx - laneSpreadEnd, yEnd),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                // Right lane perspective dash
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(cx + laneSpreadStart, yStart),
                    end = Offset(cx + laneSpreadEnd, yEnd),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Faint accent outer speed streaks at higher speeds (> 30 km/h)
                if (speedKmh > 30f && i % 2 == 0) {
                    val outerAlpha = alpha * ((speedKmh - 30f) / 100f).coerceIn(0f, 0.55f)
                    val outerStart = carHalfW * (1.25f + t * 2.8f)
                    val outerEnd = carHalfW * (1.25f + (t + 0.14f).coerceAtMost(1.3f) * 2.8f)
                    drawLine(
                        color = accent.copy(alpha = outerAlpha),
                        start = Offset(cx - outerStart, yStart),
                        end = Offset(cx - outerEnd, yEnd),
                        strokeWidth = strokeW * 0.7f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accent.copy(alpha = outerAlpha),
                        start = Offset(cx + outerStart, yStart),
                        end = Offset(cx + outerEnd, yEnd),
                        strokeWidth = strokeW * 0.7f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Subtle under-chassis dynamic motion aura
            drawOval(
                brush = Brush.radialGradient(
                    0f to accent.copy(alpha = (0.10f + speedFrac * 0.14f)),
                    1f to Color.Transparent,
                    center = Offset(cx, carCenterY + carHalfH * 1.15f),
                    radius = carHalfW * 1.45f
                ),
                topLeft = Offset(cx - carHalfW * 1.45f, carCenterY + carHalfH * 0.55f),
                size = Size(carHalfW * 2.9f, carHalfH * 1.1f)
            )
        }

        // 3) Taillight LED strips + asphalt red reflection when lights are ON
        if (lightsAlpha > 0.01f) {
            val tailY = carCenterY + carHalfH * 0.08f
            val tailW = carHalfW * 0.42f
            val tailH = (carHalfH * 0.16f).coerceIn(5f, 12f)
            val tailLeftX = cx - carHalfW * 0.86f
            val tailRightX = cx + carHalfW * 0.44f
            val glowAlpha = (0.48f * lightsAlpha * brakeBoost).coerceAtMost(0.88f)
            val coreAlpha = (0.85f * lightsAlpha * brakeBoost).coerceAtMost(1f)

            // Wide soft red bloom around left & right LED taillights
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFF1744).copy(alpha = glowAlpha),
                    0.5f to Color(0xFFD50000).copy(alpha = glowAlpha * 0.35f),
                    1f to Color.Transparent,
                    center = Offset(tailLeftX + tailW / 2f, tailY + tailH / 2f),
                    radius = carHalfW * 0.55f
                ),
                radius = carHalfW * 0.55f,
                center = Offset(tailLeftX + tailW / 2f, tailY + tailH / 2f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFF1744).copy(alpha = glowAlpha),
                    0.5f to Color(0xFFD50000).copy(alpha = glowAlpha * 0.35f),
                    1f to Color.Transparent,
                    center = Offset(tailRightX + tailW / 2f, tailY + tailH / 2f),
                    radius = carHalfW * 0.55f
                ),
                radius = carHalfW * 0.55f,
                center = Offset(tailRightX + tailW / 2f, tailY + tailH / 2f)
            )

            // Sharp red LED bars
            drawRoundRect(
                color = Color(0xFFFF2D55).copy(alpha = coreAlpha),
                topLeft = Offset(tailLeftX, tailY),
                size = Size(tailW, tailH),
                cornerRadius = CornerRadius(tailH, tailH)
            )
            drawRoundRect(
                color = Color(0xFFFF2D55).copy(alpha = coreAlpha),
                topLeft = Offset(tailRightX, tailY),
                size = Size(tailW, tailH),
                cornerRadius = CornerRadius(tailH, tailH)
            )

            // Full-width subtle center light-bar connecting taillights
            drawLine(
                color = Color(0xFFFF1744).copy(alpha = 0.55f * lightsAlpha * brakeBoost.coerceAtMost(1.1f)),
                start = Offset(tailLeftX + tailW * 0.85f, tailY + tailH / 2f),
                end = Offset(tailRightX + tailW * 0.15f, tailY + tailH / 2f),
                strokeWidth = tailH * 0.38f,
                cap = StrokeCap.Round
            )

            // Asphalt red reflection beneath rear bumper
            drawOval(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFF1744).copy(alpha = 0.24f * lightsAlpha * brakeBoost.coerceAtMost(1.2f)),
                    1f to Color.Transparent,
                    center = Offset(cx, carCenterY + carHalfH * 1.18f),
                    radius = carHalfW * 1.35f
                ),
                topLeft = Offset(cx - carHalfW * 1.35f, carCenterY + carHalfH * 0.65f),
                size = Size(carHalfW * 2.7f, carHalfH * 1.0f)
            )
        }

        // 4) Animated Left / Right Door Open visual feedback
        if (leftDoorAnim > 0.01f) {
            val hinge = Offset(cx - carHalfW * 0.90f, carCenterY - carHalfH * 0.10f)
            val doorLen = carHalfW * 0.68f
            val angleDeg = -18f - (38f * leftDoorAnim)
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFF59E0B).copy(alpha = 0.42f * leftDoorAnim),
                    1f to Color.Transparent,
                    center = hinge,
                    radius = carHalfW * 0.72f
                ),
                radius = carHalfW * 0.72f,
                center = hinge
            )
            rotate(degrees = angleDeg, pivot = hinge) {
                drawRoundRect(
                    color = Color(0xFFFB7185).copy(alpha = 0.90f * leftDoorAnim),
                    topLeft = Offset(hinge.x - doorLen, hinge.y - 6f),
                    size = Size(doorLen, 12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            drawCircle(
                color = Color(0xFFF59E0B).copy(alpha = leftDoorAnim),
                radius = 5.dp.toPx(),
                center = hinge
            )
        }

        if (rightDoorAnim > 0.01f) {
            val hinge = Offset(cx + carHalfW * 0.90f, carCenterY - carHalfH * 0.10f)
            val doorLen = carHalfW * 0.68f
            val angleDeg = 18f + (38f * rightDoorAnim)
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFF59E0B).copy(alpha = 0.42f * rightDoorAnim),
                    1f to Color.Transparent,
                    center = hinge,
                    radius = carHalfW * 0.72f
                ),
                radius = carHalfW * 0.72f,
                center = hinge
            )
            rotate(degrees = angleDeg, pivot = hinge) {
                drawRoundRect(
                    color = Color(0xFFFB7185).copy(alpha = 0.90f * rightDoorAnim),
                    topLeft = Offset(hinge.x, hinge.y - 6f),
                    size = Size(doorLen, 12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            drawCircle(
                color = Color(0xFFF59E0B).copy(alpha = rightDoorAnim),
                radius = 5.dp.toPx(),
                center = hinge
            )
        }

        // 5) Animated Trunk Open highlight arc + warm interior glow
        if (trunkAnim > 0.01f) {
            val lidY = carCenterY - carHalfH * (0.48f + 0.34f * trunkAnim)
            val lidW = carHalfW * 1.05f
            drawOval(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFBBF24).copy(alpha = 0.36f * trunkAnim),
                    1f to Color.Transparent,
                    center = Offset(cx, carCenterY - carHalfH * 0.40f),
                    radius = carHalfW * 0.78f
                ),
                topLeft = Offset(cx - carHalfW * 0.78f, carCenterY - carHalfH * 0.85f),
                size = Size(carHalfW * 1.56f, carHalfH * 0.9f)
            )
            drawArc(
                color = Color(0xFFFB7185).copy(alpha = 0.92f * trunkAnim),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - lidW / 2f, lidY),
                size = Size(lidW, carHalfH * 0.5f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 6) Synchronized Amber Hazard Blinkers
        if (hazardBlinkOn > 0.05f) {
            val blinkY = carCenterY + carHalfH * 0.14f
            val blinkOffset = carHalfW * 0.96f
            val blinkR = carHalfW * 0.46f
            listOf(cx - blinkOffset, cx + blinkOffset).forEach { bx ->
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color(0xFFFFB300).copy(alpha = 0.78f * hazardBlinkOn),
                        0.45f to Color(0xFFFF8F00).copy(alpha = 0.35f * hazardBlinkOn),
                        1f to Color.Transparent,
                        center = Offset(bx, blinkY),
                        radius = blinkR
                    ),
                    radius = blinkR,
                    center = Offset(bx, blinkY)
                )
                drawCircle(
                    color = Color(0xFFFFD54F).copy(alpha = abs(hazardBlinkOn)),
                    radius = 5.5.dp.toPx(),
                    center = Offset(bx, blinkY)
                )
            }
        }
    }
}
