package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

internal object CarBrandSvgPaths {
    const val MERCEDES =
        "M12 0c6.623 0 12 5.377 12 12s-5.377 12-12 12S0 18.623 0 12S5.377 0 12 0" +
            "M3.245 17.539A10.36 10.36 0 0 0 12 22.36c3.681 0 6.917-1.924 8.755-4.821L12 14.203z" +
            "m10.663-6.641l7.267 5.915A10.3 10.3 0 0 0 22.36 12c0-5.577-4.417-10.131-9.94-10.352z" +
            "m-2.328-9.25C6.057 1.869 1.64 6.423 1.64 12c0 1.737.428 3.374 1.185 4.718l7.268-5.919z"

    const val AUDI =
        "M19.848,7.848c-0.992,0-1.902,0.348-2.616,0.928c-0.714-0.58-1.624-0.928-2.616-0.928" +
            "c-0.992,0-1.902,0.348-2.616,0.928c-0.714-0.58-1.624-0.928-2.616-0.928" +
            "c-0.992,0-1.902,0.348-2.616,0.928c-0.714-0.58-1.624-0.928-2.616-0.928" +
            "C1.859,7.848,0,9.707,0,12s1.859,4.152,4.152,4.152c0.992,0,1.902-0.348,2.616-0.928" +
            "c0.714,0.58,1.624,0.928,2.616,0.928c0.992,0,1.902-0.348,2.616-0.928" +
            "c0.714,0.58,1.624,0.928,2.616,0.928c0.992,0,1.902-0.348,2.616-0.928" +
            "c0.714,0.58,1.624,0.928,2.616,0.928C22.141,16.152,24,14.293,24,12S22.141,7.848,19.848,7.848z" +
            "M17.232,13.866c-0.376-0.526-0.598-1.17-0.598-1.866c0-0.696,0.222-1.34,0.598-1.866" +
            "c0.376,0.526,0.598,1.17,0.598,1.866C17.83,12.696,17.608,13.34,17.232,13.866z" +
            "M12,13.866c-0.376-0.526-0.598-1.17-0.598-1.866c0-0.696,0.222-1.34,0.598-1.866" +
            "c0.376,0.526,0.598,1.17,0.598,1.866C12.598,12.696,12.376,13.34,12,13.866z" +
            "M6.768,13.866C6.392,13.34,6.17,12.696,6.17,12c0-0.696,0.222-1.34,0.598-1.866" +
            "C7.144,10.66,7.366,11.304,7.366,12C7.366,12.696,7.144,13.34,6.768,13.866z" +
            "M0.938,12c0-1.775,1.439-3.214,3.214-3.214c0.736,0,1.414,0.248,1.956,0.665" +
            "C5.56,10.154,5.232,11.039,5.232,12c0,0.961,0.328,1.846,0.876,2.549" +
            "c-0.542,0.416-1.22,0.665-1.956,0.665C2.377,15.214,0.938,13.775,0.938,12z" +
            "M7.428,14.549C7.976,13.846,8.304,12.961,8.304,12c0-0.961-0.328-1.846-0.876-2.549" +
            "c0.542-0.416,1.22-0.665,1.956-0.665c0.736,0,1.414,0.248,1.956,0.665" +
            "c-0.549,0.704-0.876,1.588-0.876,2.549c0,0.961,0.328,1.846,0.876,2.549" +
            "c-0.542,0.416-1.22,0.665-1.956,0.665C8.648,15.214,7.97,14.966,7.428,14.549z" +
            "M12.66,14.549c0.549-0.704,0.876-1.588,0.876-2.549c0-0.961-0.328-1.846-0.876-2.55" +
            "c0.542-0.416,1.22-0.665,1.956-0.665s1.414,0.248,1.956,0.665" +
            "c-0.549,0.704-0.876,1.588-0.876,2.549c0,0.961,0.328,1.846,0.876,2.549" +
            "c-0.542,0.416-1.22,0.665-1.956,0.665C13.88,15.214,13.202,14.966,12.66,14.549z" +
            "M19.848,15.214c-0.736,0-1.414-0.248-1.956-0.665c0.548-0.704,0.876-1.588,0.876-2.549" +
            "c0-0.961-0.328-1.846-0.876-2.549c0.542-0.416,1.22-0.665,1.956-0.665" +
            "c0.736,0,1.414,0.248,1.956,0.665c0.549,0.704,0.876,1.588,0.876,2.549" +
            "c0,0.961-0.328,1.846-0.876,2.549C21.262,14.966,20.584,15.214,19.848,15.214z"

    const val TESLA =
        "M12 5.362l2.475-3.026s4.245.09 8.471 2.054c-1.082 1.636-3.231 2.438-3.231 2.438" +
            "-.146-1.439-1.154-1.79-4.354-1.79L12 24 8.619 5.034c-3.18 0-4.188.354-4.335 1.792" +
            " 0 0-2.146-.795-3.229-2.43C5.28 2.431 9.525 2.34 9.525 2.34L12 5.362l-.004.002H12v-.002z" +
            "m0-3.899c3.415-.03 7.326.528 11.328 2.28.535-.968.672-1.395.672-1.395" +
            "C19.625.612 15.528.015 12 0 8.472.015 4.375.61 0 2.349c0 0 .195.525.672 1.396" +
            "C4.674 1.989 8.585 1.435 12 1.46v.003z"

    const val HYUNDAI =
        "M12 18.162c-6.627 0-12-2.759-12-6.163 0-3.403 5.373-6.161 12-6.161" +
            " 6.628 0 12 2.758 12 6.161 0 3.404-5.372 6.163-12 6.163z" +
            "m-4.398-10.992c-3.901.808-6.629 2.66-6.629 4.814 0 1.193.838 2.293 2.248 3.176" +
            ".117.072.194.086.251.083.102-.006.159-.07.201-.146.028-.049.063-.123.097-.197" +
            ".46-1.083 2.078-4.833 4.202-7.376a1.077 1.077 0 0 0 .105-.147c.046-.084.036-.152 0-.193" +
            "-.059-.065-.224-.065-.474-.016z" +
            "m2.142 1.73c-1.173 2.849 1.047 2.496 1.648 2.364 1.02-.226 1.994-.613 2.774-.925" +
            " 2.222-.889 3.401-1.78 3.792-2.123a1.984 1.984 0 0 0 .108-.099c.056-.058.098-.119.098-.2" +
            " 0-.094-.081-.169-.238-.223-.012-.005-.052-.021-.064-.025-1.698-.542-3.724-.857-5.901-.857" +
            "-.017 0-.059-.002-.117 0-.261.008-.551.066-.788.189-.778.405-1.117 1.424-1.314 1.898z" +
            "m10.585.004c-.027.049-.061.122-.096.197-.46 1.082-2.077 4.831-4.202 7.373" +
            "a1.005 1.005 0 0 0-.104.147c-.049.085-.039.153 0 .193.057.064.223.065.474.016" +
            " 3.9-.81 6.628-2.661 6.628-4.814 0-1.192-.836-2.293-2.247-3.174-.116-.073-.193-.087-.25-.083" +
            "-.103.007-.16.07-.203.146z" +
            "m-7.33 2.859c-.482 1.558-1.571 3.528-2.915 5.093-1.182 1.373-2.299 2.39-2.996 2.914" +
            "-.492.373-.836.541-1.042.585-.147.032-.239.02-.284-.012-.058-.041-.077-.116-.051-.237" +
            ".018-.084.072-.211.139-.364.717-1.642 2.378-4.996 4.67-7.915.111-.143.187-.233.242-.283" +
            ".058-.053.116-.07.165-.07.054 0 .108.021.151.069.043.047.059.103.072.261z"

    const val VOLVO =
        "M10.873 12.584h.49l-.001-1.452h-.489v-.322h1.94v.322h-.483v1.451h.449c.415 0 .687-.274.687-.646" +
            "h.32v.972h-2.913v-.325zm4.313.327h1.134l.962-1.779h.482v-.322h-1.45v.322h.419l-.701 1.295" +
            "-.71-1.295h.51l-.002-.322h-2.104v.322h.482l.978 1.779zM5.073 10.81H2.968v.322h.481l.98 1.779" +
            "h1.133l.962-1.779h.482v-.322h-1.45v.322h.418l-.7 1.295-.71-1.295h.509v-.322z" +
            "m3.707-.044c.975 0 1.498.486 1.498 1.096 0 .618-.494 1.111-1.493 1.111-.999 0-1.497-.493-1.497-1.111" +
            " 0-.61.517-1.096 1.492-1.096zm.017.33c-.333-.005-.527.348-.534.753-.006.39.15.784.506.79" +
            ".366.007.524-.39.53-.772.008-.405-.168-.764-.502-.77z" +
            "m10.738-.33c.974 0 1.497.486 1.497 1.096 0 .618-.493 1.111-1.492 1.111-1 0-1.498-.493-1.498-1.111" +
            " 0-.61.518-1.096 1.493-1.096zm-.517 1.083c-.007.39.15.784.506.79.366.007.524-.39.53-.772" +
            ".008-.405-.168-.764-.502-.77-.333-.006-.527.347-.534.752z" +
            "m2.857-6.667L20.656 6.4A10.26 10.26 0 0 1 22.308 12c0 5.693-4.615 10.308-10.308 10.308" +
            "S1.692 17.693 1.692 12 6.307 1.692 12 1.692c2.07 0 3.996.61 5.611 1.66l1.219-1.219" +
            "A11.944 11.944 0 0 0 12 0C5.373 0 0 5.373 0 12s5.373 12 12 12 12-5.373 12-12" +
            "c0-2.533-.785-4.882-2.125-6.818zM18.036.472v.337c.728.394 1.413.859 2.047 1.382l-1.71 1.71" +
            "a10.29 10.29 0 0 1 1.735 1.732l1.708-1.708c.524.636.989 1.322 1.384 2.038h.328V.473h-5.492z"
}

internal fun DrawScope.drawSvgPath24(
    pathData: String,
    brush: Brush,
    paddingFraction: Float = 0.04f,
    fillType: PathFillType = PathFillType.EvenOdd
) {
    val parsed = runCatching { PathParser().parsePathString(pathData).toPath() }.getOrNull() ?: return
    parsed.fillType = fillType
    val box = minOf(size.width, size.height) * (1f - paddingFraction * 2f)
    val scale = box / 24f
    val ox = (size.width - box) / 2f
    val oy = (size.height - box) / 2f
    withTransform({
        translate(left = ox, top = oy)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawPath(path = parsed, brush = brush)
    }
}

/** Authentic 2021 Renault nouvel'R interlocking double-ribbon diamond. */
internal fun DrawScope.drawRenaultNouvelR(brush: Brush) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    // Normalized grid: x in [-5, +5], y in [-6.7, +6.7] with slope m = 2.10
    val m = 2.10f
    val halfH = 3.35f * m
    val scale = minOf(w * 0.90f / 10f, h * 0.92f / (halfH * 2f))

    fun pt(nx: Float, ny: Float): Offset = Offset(cx + nx * scale, cy + ny * scale)

    val ribbon1 = Path().apply {
        val p0 = pt(-1.65f, -3.35f * m)
        moveTo(p0.x, p0.y)
        listOf(
            pt(-0.65f, -3.35f * m),
            pt(-4.00f, 0f),
            pt(-1.00f, 3.00f * m),
            pt(2.00f, 0f),
            pt(0.50f, -1.50f * m),
            pt(1.00f, -2.00f * m),
            pt(3.00f, 0f),
            pt(-0.35f, 3.35f * m),
            pt(-1.65f, 3.35f * m),
            pt(-5.00f, 0f)
        ).forEach { lineTo(it.x, it.y) }
        close()
    }

    val ribbon2 = Path().apply {
        val p0 = pt(1.65f, 3.35f * m)
        moveTo(p0.x, p0.y)
        listOf(
            pt(0.65f, 3.35f * m),
            pt(4.00f, 0f),
            pt(1.00f, -3.00f * m),
            pt(-2.00f, 0f),
            pt(-0.50f, 1.50f * m),
            pt(-1.00f, 2.00f * m),
            pt(-3.00f, 0f),
            pt(0.35f, -3.35f * m),
            pt(1.65f, -3.35f * m),
            pt(5.00f, 0f)
        ).forEach { lineTo(it.x, it.y) }
        close()
    }

    drawPath(ribbon1, brush)
    drawPath(ribbon2, brush)
}

/** Authentic BMW roundel with black outer ring, curved BMW lettering & blue/white quadrants. */
internal fun DrawScope.drawBmwRoundel(chrome: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minD * 0.45f
    val rim = minD * 0.028f
    val innerR = r * 0.61f

    // Outer silver rim + glossy black ring
    drawCircle(color = Color(0xFF0A0D12), radius = r)
    drawCircle(brush = chrome, radius = r, style = Stroke(width = rim))
    drawCircle(brush = chrome, radius = innerR + rim * 0.45f, style = Stroke(width = rim * 0.9f))

    // Bavarian blue & white propeller quadrants
    drawCircle(color = Color(0xFFFFFFFF), radius = innerR)
    val quadTopLeft = Offset(cx - innerR, cy - innerR)
    val quadSize = Size(innerR * 2f, innerR * 2f)
    val bmwBlue = Brush.linearGradient(
        listOf(Color(0xFF0072CE), Color(0xFF004F9A)),
        start = Offset(cx - innerR, cy - innerR),
        end = Offset(cx + innerR, cy + innerR)
    )
    drawArc(bmwBlue, 180f, 90f, true, quadTopLeft, quadSize)
    drawArc(bmwBlue, 0f, 90f, true, quadTopLeft, quadSize)
    drawLine(Color(0xFFCBD5E1), Offset(cx - innerR, cy), Offset(cx + innerR, cy), rim * 0.45f)
    drawLine(Color(0xFFCBD5E1), Offset(cx, cy - innerR), Offset(cx, cy + innerR), rim * 0.45f)

    // Crisp curved "B", "M", "W" letters on the black ring
    val letterRadius = (r + innerR) * 0.50f
    val textSizePx = (r - innerR) * 0.68f
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFF8FAFC).toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = textSizePx
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
    }
    val chars = listOf("B" to -48f, "M" to 0f, "W" to 48f)
    chars.forEach { (ch, deg) ->
        withTransform({
            rotate(degrees = deg, pivot = Offset(cx, cy))
        }) {
            drawContext.canvas.nativeCanvas.drawText(
                ch,
                cx,
                cy - letterRadius + textSizePx * 0.36f,
                paint
            )
        }
    }
}

/** Authentic 2019 Volkswagen flat/chrome circular emblem with signature V-over-W gap. */
internal fun DrawScope.drawVolkswagenEmblem(brush: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minD * 0.43f
    val sw = minD * 0.056f

    // Clean circular ring
    drawCircle(brush = brush, radius = r, style = Stroke(width = sw))

    // Upper V starting directly from the inner edge of the ring
    val vPath = Path().apply {
        moveTo(cx - r * 0.38f, cy - r * 0.90f)
        lineTo(cx, cy - r * 0.06f)
        lineTo(cx + r * 0.38f, cy - r * 0.90f)
    }
    // Lower W meeting the ring left/right with crisp gap below V apex
    val wPath = Path().apply {
        moveTo(cx - r * 0.78f, cy - r * 0.56f)
        lineTo(cx - r * 0.34f, cy + r * 0.80f)
        lineTo(cx, cy + r * 0.14f)
        lineTo(cx + r * 0.34f, cy + r * 0.80f)
        lineTo(cx + r * 0.78f, cy - r * 0.56f)
    }
    val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
    drawPath(vPath, brush = brush, style = stroke)
    drawPath(wPath, brush = brush, style = stroke)
}

/** Authentic Toyota overlapping 3-ellipse emblem. */
internal fun DrawScope.drawToyotaEmblem(brush: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = minD * 0.46f
    val ry = minD * 0.31f
    val sw = minD * 0.055f

    // Outer wide ellipse
    drawOval(brush, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(sw))
    // Inner vertical ellipse spanning full inner height
    val vx = rx * 0.30f
    val vy = ry * 0.94f
    drawOval(brush, Offset(cx - vx, cy - vy), Size(vx * 2f, vy * 2f), style = Stroke(sw * 0.92f))
    // Inner upper horizontal ellipse intersecting the vertical ellipse
    val hx = rx * 0.74f
    val hy = ry * 0.34f
    val hyCenter = cy - ry * 0.30f
    drawOval(brush, Offset(cx - hx, hyCenter - hy), Size(hx * 2f, hy * 2f), style = Stroke(sw * 0.92f))
}

/** Authentic Honda flared trapezoidal frame + curved tapered H. */
internal fun DrawScope.drawHondaEmblem(brush: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = minD * 0.44f
    val sw = minD * 0.056f

    // Trapezoidal outer rounded frame (wider at top, slightly narrower at bottom)
    val frame = Path().apply {
        moveTo(cx - s * 0.76f, cy - s * 0.86f)
        quadraticTo(cx, cy - s * 0.94f, cx + s * 0.76f, cy - s * 0.86f)
        quadraticTo(cx + s * 0.98f, cy - s * 0.82f, cx + s * 0.94f, cy - s * 0.46f)
        lineTo(cx + s * 0.82f, cy + s * 0.48f)
        quadraticTo(cx + s * 0.78f, cy + s * 0.82f, cx + s * 0.44f, cy + s * 0.86f)
        quadraticTo(cx, cy + s * 0.92f, cx - s * 0.44f, cy + s * 0.86f)
        quadraticTo(cx - s * 0.78f, cy + s * 0.82f, cx - s * 0.82f, cy + s * 0.48f)
        lineTo(cx - s * 0.94f, cy - s * 0.46f)
        quadraticTo(cx - s * 0.98f, cy - s * 0.82f, cx - s * 0.76f, cy - s * 0.86f)
        close()
    }
    drawPath(frame, brush, style = Stroke(sw, join = StrokeJoin.Round))

    // Authentic flared Honda 'H' (wide top, tapered legs, low curved bridge)
    val hShape = Path().apply {
        moveTo(cx - s * 0.62f, cy - s * 0.76f)
        lineTo(cx - s * 0.34f, cy - s * 0.76f)
        quadraticTo(cx - s * 0.24f, cy - s * 0.16f, cx - s * 0.16f, cy + s * 0.04f)
        quadraticTo(cx, cy + s * 0.08f, cx + s * 0.16f, cy + s * 0.04f)
        quadraticTo(cx + s * 0.24f, cy - s * 0.16f, cx + s * 0.34f, cy - s * 0.76f)
        lineTo(cx + s * 0.62f, cy - s * 0.76f)
        lineTo(cx + s * 0.50f, cy + s * 0.74f)
        lineTo(cx + s * 0.28f, cy + s * 0.74f)
        quadraticTo(cx + s * 0.22f, cy + s * 0.36f, cx + s * 0.14f, cy + s * 0.28f)
        lineTo(cx - s * 0.14f, cy + s * 0.28f)
        quadraticTo(cx - s * 0.22f, cy + s * 0.36f, cx - s * 0.28f, cy + s * 0.74f)
        lineTo(cx - s * 0.50f, cy + s * 0.74f)
        close()
    }
    drawPath(hShape, brush)
}

/** Authentic Ford royal-blue oval with double silver rim & classic cursive script. */
internal fun DrawScope.drawFordEmblem(chrome: Brush) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val rx = w * 0.46f
    val ry = h * 0.24f
    val rim = minOf(w, h) * 0.032f

    // Outer chrome rim
    drawOval(chrome, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f))
    // Deep Ford royal blue core
    val blue = Brush.verticalGradient(
        listOf(Color(0xFF0A4DA2), Color(0xFF00265C)),
        startY = cy - ry,
        endY = cy + ry
    )
    val irx = rx - rim * 1.15f
    val iry = ry - rim * 1.15f
    drawOval(blue, Offset(cx - irx, cy - iry), Size(irx * 2f, iry * 2f))
    // Crisp white inner pinstripe
    drawOval(
        Color(0xFFF1F5F9),
        Offset(cx - irx + rim * 0.55f, cy - iry + rim * 0.55f),
        Size((irx - rim * 0.55f) * 2f, (iry - rim * 0.55f) * 2f),
        style = Stroke(rim * 0.48f)
    )
    // Flowing italic cursive "Ford" via native Serif Italic bold typeface
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFFFFFFF).toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = ry * 1.24f
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.SERIF,
            android.graphics.Typeface.BOLD_ITALIC
        )
        textSkewX = -0.24f
    }
    drawContext.canvas.nativeCanvas.drawText("Ford", cx, cy + ry * 0.42f, paint)
}

/** Authentic Fiat crimson vertical-oval badge with tall condensed serif FIAT lettering. */
internal fun DrawScope.drawFiatEmblem(chrome: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minD * 0.43f
    val rim = minD * 0.052f

    // Metallic chrome ring
    drawCircle(chrome, radius = r)
    // Classic Fiat dark ruby red enamel
    drawCircle(
        Brush.verticalGradient(
            listOf(Color(0xFFB91C24), Color(0xFF700D14)),
            startY = cy - r,
            endY = cy + r
        ),
        radius = r - rim
    )
    // Crisp white inner thin ring
    drawCircle(Color.White.copy(alpha = 0.85f), radius = r - rim * 1.2f, style = Stroke(rim * 0.22f))

    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color(0xFFF8FAFC).toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = r * 0.72f
        letterSpacing = -0.06f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
    }
    withTransform({
        scale(scaleX = 0.78f, scaleY = 1.28f, pivot = Offset(cx, cy))
    }) {
        drawContext.canvas.nativeCanvas.drawText("FIAT", cx, cy + r * 0.24f, paint)
    }
}

/** Authentic 2021 Kia continuous angular K-I-A monogram (no circle). */
internal fun DrawScope.drawKiaEmblem(brush: Brush) {
    val w = size.width
    val h = size.height
    val cy = h / 2f
    val totalW = w * 0.90f
    val left = (w - totalW) / 2f
    val bh = h * 0.25f
    val t = totalW * 0.072f
    val stroke = Stroke(width = t, cap = StrokeCap.Butt, join = StrokeJoin.Miter)

    // Continuous sleek angular strokes: K stem -> K top arm / bottom leg -> I -> A apex -> A leg
    val kStemX = left + totalW * 0.04f
    drawLine(brush, Offset(kStemX, cy + bh * 0.52f), Offset(kStemX, cy - bh * 0.52f), t, StrokeCap.Butt)

    val kiaFlow = Path().apply {
        // K upper diagonal back to stem bottom-left
        moveTo(left + totalW * 0.04f, cy + bh * 0.45f)
        lineTo(left + totalW * 0.27f, cy - bh * 0.45f)
        lineTo(left + totalW * 0.34f, cy + bh * 0.45f)
        // Diagonal connect to I top & straight down I
        lineTo(left + totalW * 0.52f, cy - bh * 0.45f)
        lineTo(left + totalW * 0.52f, cy + bh * 0.45f)
        // Diagonal up to A apex and down right leg
        lineTo(left + totalW * 0.74f, cy - bh * 0.45f)
        lineTo(left + totalW * 0.96f, cy + bh * 0.45f)
    }
    drawPath(kiaFlow, brush, style = stroke)
}

/** Authentic Opel Blitz: circle pierced left & right by sharp tapered lightning bolt. */
internal fun DrawScope.drawOpelBlitz(brush: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minD * 0.36f
    val sw = minD * 0.052f

    // Clean ring
    drawCircle(brush = brush, radius = r, style = Stroke(width = sw))

    // Filled sharp lightning bolt piercing both edges cleanly
    val bolt = Path().apply {
        moveTo(cx - r * 1.32f, cy + r * 0.14f)
        lineTo(cx + r * 0.20f, cy - r * 0.28f)
        lineTo(cx + r * 0.08f, cy + r * 0.01f)
        lineTo(cx + r * 1.32f, cy - r * 0.14f)
        lineTo(cx - r * 0.20f, cy + r * 0.28f)
        lineTo(cx - r * 0.08f, cy - r * 0.01f)
        close()
    }
    drawPath(bolt, brush = brush)
}

/** Authentic 2022 Dacia Link DC emblem (no circle, pure horizontal mirror link). */
internal fun DrawScope.drawDaciaLink(brush: Brush) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val sw = minOf(w, h) * 0.105f
    val hh = h * 0.18f
    val hw = w * 0.42f
    val neck = w * 0.065f
    val knee = w * 0.20f

    val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
    val leftD = Path().apply {
        moveTo(cx - hw, cy - hh)
        lineTo(cx - knee, cy - hh)
        lineTo(cx - neck, cy)
        lineTo(cx - knee, cy + hh)
        lineTo(cx - hw, cy + hh)
    }
    val rightC = Path().apply {
        moveTo(cx + hw, cy - hh)
        lineTo(cx + knee, cy - hh)
        lineTo(cx + neck, cy)
        lineTo(cx + knee, cy + hh)
        lineTo(cx + hw, cy + hh)
    }
    drawPath(leftD, brush, style = stroke)
    drawPath(rightC, brush, style = stroke)
}

/** Authentic Togg dual symmetric chevron wings forming the luminous center diamond. */
internal fun DrawScope.drawToggEmblem(accent: Brush, chrome: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = minD * 0.44f

    val leftWing = Path().apply {
        moveTo(cx - s * 0.90f, cy - s * 0.72f)
        lineTo(cx - s * 0.46f, cy - s * 0.72f)
        lineTo(cx - s * 0.05f, cy)
        lineTo(cx - s * 0.46f, cy + s * 0.72f)
        lineTo(cx - s * 0.90f, cy + s * 0.72f)
        lineTo(cx - s * 0.36f, cy)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx + s * 0.90f, cy - s * 0.72f)
        lineTo(cx + s * 0.46f, cy - s * 0.72f)
        lineTo(cx + s * 0.05f, cy)
        lineTo(cx + s * 0.46f, cy + s * 0.72f)
        lineTo(cx + s * 0.90f, cy + s * 0.72f)
        lineTo(cx + s * 0.36f, cy)
        close()
    }
    drawPath(leftWing, accent)
    drawPath(rightWing, chrome)
}

/** Authentic SEAT diagonally split S emblem (two symmetrical chamfered bands). */
internal fun DrawScope.drawSeatEmblem(brush: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = minD * 0.38f

    val topHalf = Path().apply {
        moveTo(cx + s * 0.78f, cy - s * 0.86f)
        lineTo(cx - s * 0.48f, cy - s * 0.86f)
        quadraticTo(cx - s * 0.86f, cy - s * 0.86f, cx - s * 0.86f, cy - s * 0.46f)
        lineTo(cx - s * 0.86f, cy - s * 0.14f)
        quadraticTo(cx - s * 0.86f, cy + s * 0.08f, cx - s * 0.56f, cy + s * 0.08f)
        lineTo(cx + s * 0.62f, cy - s * 0.24f)
        lineTo(cx + s * 0.62f, cy - s * 0.44f)
        lineTo(cx - s * 0.42f, cy - s * 0.28f)
        lineTo(cx - s * 0.42f, cy - s * 0.52f)
        lineTo(cx + s * 0.78f, cy - s * 0.52f)
        close()
    }
    val bottomHalf = Path().apply {
        moveTo(cx - s * 0.78f, cy + s * 0.86f)
        lineTo(cx + s * 0.48f, cy + s * 0.86f)
        quadraticTo(cx + s * 0.86f, cy + s * 0.86f, cx + s * 0.86f, cy + s * 0.46f)
        lineTo(cx + s * 0.86f, cy + s * 0.14f)
        quadraticTo(cx + s * 0.86f, cy - s * 0.08f, cx + s * 0.56f, cy - s * 0.08f)
        lineTo(cx - s * 0.62f, cy + s * 0.24f)
        lineTo(cx - s * 0.62f, cy + s * 0.44f)
        lineTo(cx + s * 0.42f, cy + s * 0.28f)
        lineTo(cx + s * 0.42f, cy + s * 0.52f)
        lineTo(cx - s * 0.78f, cy + s * 0.52f)
        close()
    }
    drawPath(topHalf, brush)
    drawPath(bottomHalf, brush)
}

/** Authentic Škoda Winged Arrow inside circular chrome ring. */
internal fun DrawScope.drawSkodaEmblem(chrome: Brush) {
    val minD = minOf(size.width, size.height)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minD * 0.43f
    val sw = minD * 0.056f

    drawCircle(Color(0xFF0A1412), radius = r)
    drawCircle(chrome, radius = r, style = Stroke(sw))

    // Iconic Škoda winged arrow pointing left with 3 stepped wing feathers
    val wing = Path().apply {
        moveTo(cx - r * 0.72f, cy + r * 0.14f)
        lineTo(cx - r * 0.18f, cy - r * 0.52f)
        quadraticTo(cx + r * 0.22f, cy - r * 0.66f, cx + r * 0.62f, cy - r * 0.36f)
        lineTo(cx + r * 0.44f, cy - r * 0.24f)
        lineTo(cx + r * 0.68f, cy - r * 0.14f)
        lineTo(cx + r * 0.44f, cy - r * 0.02f)
        lineTo(cx + r * 0.62f, cy + r * 0.12f)
        quadraticTo(cx + r * 0.12f, cy + r * 0.26f, cx - r * 0.20f, cy + r * 0.22f)
        close()
    }
    drawPath(wing, chrome)
    // Lower arrow tail crescent
    val tail = Path().apply {
        moveTo(cx - r * 0.62f, cy + r * 0.28f)
        quadraticTo(cx, cy + r * 0.62f, cx + r * 0.62f, cy + r * 0.26f)
        quadraticTo(cx, cy + r * 0.40f, cx - r * 0.62f, cy + r * 0.28f)
        close()
    }
    drawPath(tail, chrome)
    // Signature eye hole near the arrow tip
    drawCircle(Color(0xFF0A1412), radius = r * 0.095f, center = Offset(cx - r * 0.24f, cy - r * 0.06f))
}

/** Authentic Peugeot 2021 shield crest with sculpted side-profile lion head. */
internal fun DrawScope.drawPeugeotCrest(chrome: Brush) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val topY = h * 0.08f
    val botY = h * 0.92f
    val halfW = minOf(w, h) * 0.38f

    val shield = Path().apply {
        moveTo(cx - halfW, topY + halfW * 0.16f)
        quadraticTo(cx, topY - halfW * 0.08f, cx + halfW, topY + halfW * 0.16f)
        lineTo(cx + halfW, h * 0.46f)
        quadraticTo(cx + halfW * 0.94f, h * 0.76f, cx, botY)
        quadraticTo(cx - halfW * 0.94f, h * 0.76f, cx - halfW, h * 0.46f)
        close()
    }
    drawPath(shield, Color(0xFF0B0E14))
    drawPath(shield, chrome, style = Stroke(minOf(w, h) * 0.044f, join = StrokeJoin.Round))

    // Sculpted side-profile roaring lion head silhouette facing left
    val lion = Path().apply {
        moveTo(cx - halfW * 0.46f, h * 0.34f) // snout tip
        lineTo(cx - halfW * 0.16f, h * 0.24f) // brow
        lineTo(cx - halfW * 0.02f, h * 0.18f) // ear tip
        lineTo(cx + halfW * 0.14f, h * 0.24f) // back head
        lineTo(cx + halfW * 0.56f, h * 0.22f) // top mane spike
        lineTo(cx + halfW * 0.34f, h * 0.34f)
        lineTo(cx + halfW * 0.62f, h * 0.40f) // mid mane spike
        lineTo(cx + halfW * 0.32f, h * 0.48f)
        lineTo(cx + halfW * 0.52f, h * 0.58f) // lower mane spike
        lineTo(cx + halfW * 0.18f, h * 0.66f)
        lineTo(cx + halfW * 0.08f, h * 0.76f) // mane tip
        lineTo(cx - halfW * 0.12f, h * 0.62f)
        lineTo(cx - halfW * 0.22f, h * 0.50f) // lower jaw
        lineTo(cx - halfW * 0.42f, h * 0.48f) // roaring chin
        lineTo(cx - halfW * 0.14f, h * 0.42f) // open mouth
        lineTo(cx - halfW * 0.44f, h * 0.39f) // upper lip
        close()
    }
    drawPath(lion, chrome)
}

/** Authentic Porsche heraldic Stuttgart crest shield. */
internal fun DrawScope.drawPorscheCrest(chrome: Brush) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val topY = h * 0.09f
    val botY = h * 0.91f
    val halfW = minOf(w, h) * 0.38f
    val gold = Color(0xFFD4AF37)
    val deepGold = Color(0xFF9F7A1C)
    val crimson = Color(0xFF991B1B)
    val obsidian = Color(0xFF0F131A)

    val shield = Path().apply {
        moveTo(cx - halfW, topY)
        lineTo(cx + halfW, topY)
        lineTo(cx + halfW, h * 0.52f)
        quadraticTo(cx + halfW, h * 0.78f, cx, botY)
        quadraticTo(cx - halfW, h * 0.78f, cx - halfW, h * 0.52f)
        close()
    }
    drawPath(shield, Brush.verticalGradient(listOf(gold, deepGold), topY, botY))

    // Four authentic quadrants clipped visually inside shield
    val bannerY = topY + (botY - topY) * 0.20f
    val midY = topY + (botY - topY) * 0.54f
    val stripeH = (midY - bannerY) / 4f
    // Top-right red/black stripes
    repeat(4) { i ->
        drawRect(
            color = if (i % 2 == 0) obsidian else crimson,
            topLeft = Offset(cx, bannerY + i * stripeH),
            size = Size(halfW * 0.92f, stripeH)
        )
    }
    // Bottom-left black/red stripes
    val bStripeH = (botY - midY) * 0.22f
    repeat(3) { i ->
        val wFrac = 1f - i * 0.22f
        drawRect(
            color = if (i % 2 == 0) crimson else obsidian,
            topLeft = Offset(cx - halfW * 0.88f * wFrac, midY + i * bStripeH),
            size = Size(halfW * 0.88f * wFrac, bStripeH)
        )
    }
    // Center Stuttgart gold escutcheon badge
    drawRoundRect(
        color = gold,
        topLeft = Offset(cx - halfW * 0.30f, midY - halfW * 0.34f),
        size = Size(halfW * 0.60f, halfW * 0.68f),
        cornerRadius = CornerRadius(halfW * 0.14f)
    )
    drawRoundRect(
        color = obsidian,
        topLeft = Offset(cx - halfW * 0.30f, midY - halfW * 0.34f),
        size = Size(halfW * 0.60f, halfW * 0.68f),
        cornerRadius = CornerRadius(halfW * 0.14f),
        style = Stroke(minOf(w, h) * 0.022f)
    )
    // Shield outer rim
    drawPath(shield, chrome, style = Stroke(minOf(w, h) * 0.044f, join = StrokeJoin.Round))
    drawLine(obsidian, Offset(cx - halfW, bannerY), Offset(cx + halfW, bannerY), minOf(w, h) * 0.024f)

    // PORSCHE top banner label
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = obsidian.toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = halfW * 0.30f
        letterSpacing = 0.08f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText("PORSCHE", cx, bannerY - halfW * 0.08f, paint)
}
