package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.ui.motion.LocalLiquidGlassQuality
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 4 visually distinct analog clock faces with smooth sub-second hand interpolation
 * and a subtle breathing ambient halo.
 */
@Composable
fun AnalogClockFace(
    style: String,
    now: ZonedDateTime,
    modifier: Modifier = Modifier,
    diameter: Dp = 248.dp
) {
    val tokens = LocalGlassTokens.current
    val quality = LocalLiquidGlassQuality.current
    val smoothSecond = now.second + now.nano / 1_000_000_000f
    val smoothMinute = now.minute + smoothSecond / 60f
    val smoothHour = (now.hour % 12) + smoothMinute / 60f

    val secAngleDeg = smoothSecond * 6f
    val minAngleDeg = smoothMinute * 6f
    val hourAngleDeg = smoothHour * 30f

    val primaryFg = if (tokens.isDark) Color(0xFFF5F7FA) else Color(0xFF0F172A)
    val subtleFg = if (tokens.isDark) Color(0x38FFFFFF) else Color(0x2E0F172A)
    val dialSurface = if (tokens.isDark) Color(0xFF0A0D14) else Color(0xFFFFFFFF)

    val pulseTransition = rememberInfiniteTransition(label = "dial_pulse")
    val auraAlpha by if (quality.isHighMotion) {
        pulseTransition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.26f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dial_aura"
        )
    } else {
        remember { mutableFloatStateOf(0.16f) }
    }

    Canvas(modifier = modifier.size(diameter)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.46f

        // Subtle breathing backlight under every analog face
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.accent.copy(alpha = auraAlpha), Color.Transparent),
                center = center,
                radius = radius * 1.16f
            ),
            radius = radius * 1.16f,
            center = center
        )

        when (style) {
            "swiss" -> drawClassicSwiss(center, radius, hourAngleDeg, minAngleDeg, secAngleDeg, primaryFg, subtleFg, dialSurface, tokens.accent)
            "electric" -> drawMinimalElectric(center, radius, hourAngleDeg, minAngleDeg, secAngleDeg, primaryFg, dialSurface, tokens.accent)
            "chrono" -> drawChronograph(center, radius, hourAngleDeg, minAngleDeg, secAngleDeg, smoothSecond, primaryFg, subtleFg, dialSurface, tokens.accent)
            else -> drawRadialNight(center, radius, hourAngleDeg, minAngleDeg, secAngleDeg, smoothSecond, primaryFg, dialSurface, tokens.accent)
        }
    }
}

private fun DrawScope.drawClassicSwiss(
    center: Offset,
    radius: Float,
    hourDeg: Float,
    minDeg: Float,
    secDeg: Float,
    fg: Color,
    subtle: Color,
    surface: Color,
    accent: Color
) {
    drawCircle(color = surface, radius = radius, center = center)
    drawCircle(color = subtle, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))

    for (i in 0 until 60) {
        val isMajor = i % 5 == 0
        val angle = ((i * 6f) - 90f) * PI / 180.0
        val outerR = radius * 0.92f
        val innerR = if (isMajor) radius * 0.78f else radius * 0.87f
        drawLine(
            color = if (isMajor) fg else subtle,
            start = pointOnCircle(center, innerR, angle),
            end = pointOnCircle(center, outerR, angle),
            strokeWidth = if (isMajor) 3.5.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    drawHand(center, hourDeg, radius * 0.50f, 6.dp.toPx(), fg)
    drawHand(center, minDeg, radius * 0.74f, 4.dp.toPx(), fg)
    // Classic sweeping red/electric blue baton second hand
    drawHand(center, secDeg, radius * 0.80f, 2.dp.toPx(), accent, tail = radius * 0.16f)
    drawCircle(color = accent, radius = 6.dp.toPx(), center = center)
    drawCircle(color = surface, radius = 2.2.dp.toPx(), center = center)
}

private fun DrawScope.drawMinimalElectric(
    center: Offset,
    radius: Float,
    hourDeg: Float,
    minDeg: Float,
    secDeg: Float,
    fg: Color,
    surface: Color,
    accent: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
            center = center,
            radius = radius * 1.08f
        ),
        radius = radius * 1.08f,
        center = center
    )
    drawCircle(color = surface.copy(alpha = 0.88f), radius = radius * 0.96f, center = center)
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(accent.copy(alpha = 0.15f), ElectricBlueBright, accent.copy(alpha = 0.15f))
        ),
        radius = radius * 0.96f,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )

    // Clean 4 cardinal markers
    for (i in 0 until 4) {
        val angle = ((i * 90f) - 90f) * PI / 180.0
        drawCircle(
            color = if (i == 0) ElectricBlueBright else fg.copy(alpha = 0.75f),
            radius = 3.5.dp.toPx(),
            center = pointOnCircle(center, radius * 0.82f, angle)
        )
    }

    drawHand(center, hourDeg, radius * 0.46f, 5.5.dp.toPx(), fg)
    drawHand(center, minDeg, radius * 0.70f, 3.2.dp.toPx(), ElectricBlueBright)
    // Floating luminous seconds dot orbiting the bezel
    val secRad = ((secDeg - 90f) * PI / 180.0)
    drawCircle(
        color = ElectricBlueBright,
        radius = 4.5.dp.toPx(),
        center = pointOnCircle(center, radius * 0.96f, secRad)
    )
    drawCircle(color = fg, radius = 4.dp.toPx(), center = center)
}

private fun DrawScope.drawChronograph(
    center: Offset,
    radius: Float,
    hourDeg: Float,
    minDeg: Float,
    secDeg: Float,
    smoothSecond: Float,
    fg: Color,
    subtle: Color,
    surface: Color,
    accent: Color
) {
    drawCircle(color = surface, radius = radius, center = center)
    drawCircle(color = accent.copy(alpha = 0.45f), radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))
    drawCircle(color = subtle, radius = radius * 0.88f, center = center, style = Stroke(width = 1.dp.toPx()))

    // Sub-dial at bottom (6 o'clock) tracking live seconds
    val subCenter = Offset(center.x, center.y + radius * 0.42f)
    val subR = radius * 0.23f
    drawCircle(color = subtle.copy(alpha = 0.4f), radius = subR, center = subCenter, style = Stroke(width = 1.2.dp.toPx()))
    drawHand(subCenter, secDeg, subR * 0.78f, 1.8.dp.toPx(), accent)
    drawCircle(color = accent, radius = 2.5.dp.toPx(), center = subCenter)

    // Tachymeter-style 60 fine ticks
    for (i in 0 until 60) {
        val major = i % 5 == 0
        val quarter = i % 15 == 0
        val angle = ((i * 6f) - 90f) * PI / 180.0
        val outerR = radius * 0.96f
        val innerR = when {
            quarter -> radius * 0.82f
            major -> radius * 0.86f
            else -> radius * 0.91f
        }
        drawLine(
            color = if (quarter) accent else if (major) fg else subtle,
            start = pointOnCircle(center, innerR, angle),
            end = pointOnCircle(center, outerR, angle),
            strokeWidth = if (major) 2.2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Active sweep arc for current second
    drawArc(
        color = ElectricBlue.copy(alpha = 0.75f),
        startAngle = -90f,
        sweepAngle = (smoothSecond / 60f) * 360f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    drawHand(center, hourDeg, radius * 0.46f, 5.5.dp.toPx(), fg)
    drawHand(center, minDeg, radius * 0.70f, 3.5.dp.toPx(), fg)
    drawHand(center, secDeg, radius * 0.80f, 1.8.dp.toPx(), ElectricBlueBright, tail = radius * 0.14f)
    drawCircle(color = fg, radius = 5.dp.toPx(), center = center)
    drawCircle(color = accent, radius = 2.4.dp.toPx(), center = center)
}

private fun DrawScope.drawRadialNight(
    center: Offset,
    radius: Float,
    hourDeg: Float,
    minDeg: Float,
    secDeg: Float,
    smoothSecond: Float,
    fg: Color,
    surface: Color,
    accent: Color
) {
    drawCircle(color = surface, radius = radius, center = center)

    // Hour ring
    val hrR = radius * 0.90f
    drawCircle(color = accent.copy(alpha = 0.14f), radius = hrR, center = center, style = Stroke(width = 8.dp.toPx()))
    drawArc(
        color = accent,
        startAngle = -90f,
        sweepAngle = hourDeg,
        useCenter = false,
        topLeft = Offset(center.x - hrR, center.y - hrR),
        size = Size(hrR * 2f, hrR * 2f),
        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
    )

    // Minute ring
    val minR = radius * 0.72f
    drawCircle(color = ElectricBlueBright.copy(alpha = 0.14f), radius = minR, center = center, style = Stroke(width = 6.dp.toPx()))
    drawArc(
        color = ElectricBlueBright,
        startAngle = -90f,
        sweepAngle = minDeg,
        useCenter = false,
        topLeft = Offset(center.x - minR, center.y - minR),
        size = Size(minR * 2f, minR * 2f),
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Second ring
    val secR = radius * 0.56f
    drawCircle(color = fg.copy(alpha = 0.10f), radius = secR, center = center, style = Stroke(width = 3.5.dp.toPx()))
    drawArc(
        color = fg,
        startAngle = -90f,
        sweepAngle = (smoothSecond / 60f) * 360f,
        useCenter = false,
        topLeft = Offset(center.x - secR, center.y - secR),
        size = Size(secR * 2f, secR * 2f),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
    )

    drawHand(center, hourDeg, radius * 0.34f, 4.5.dp.toPx(), fg)
    drawHand(center, minDeg, radius * 0.44f, 2.8.dp.toPx(), ElectricBlueBright)
    drawHand(center, secDeg, radius * 0.48f, 1.5.dp.toPx(), accent)
    drawCircle(color = fg, radius = 4.dp.toPx(), center = center)
}

private fun DrawScope.drawHand(
    center: Offset,
    angleDegrees: Float,
    length: Float,
    strokeWidth: Float,
    color: Color,
    tail: Float = 0f
) {
    val rad = (angleDegrees - 90f) * PI / 180.0
    val end = pointOnCircle(center, length, rad)
    val start = if (tail > 0f) {
        pointOnCircle(center, tail, rad + PI)
    } else center
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}

private fun pointOnCircle(center: Offset, radius: Float, angleRad: Double): Offset {
    return Offset(
        x = center.x + (radius * cos(angleRad)).toFloat(),
        y = center.y + (radius * sin(angleRad)).toFloat()
    )
}
