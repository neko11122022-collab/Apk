package com.riseup.smartalarm.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.ui.theme.AmoledBlack
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            scale.animateTo(1f, animationSpec = tween(560, easing = FastOutSlowInEasing))
        }
        launch {
            sweep.animateTo(280f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        }
        delay(980L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alpha.value)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
        ) {
            Canvas(modifier = Modifier.size(132.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.36f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.34f), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.56f
                    ),
                    radius = size.minDimension * 0.56f,
                    center = center
                )

                drawCircle(
                    color = ElectricBlue.copy(alpha = 0.24f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 7.dp.toPx())
                )

                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ElectricBlue, ElectricBlueBright, ElectricBlue)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep.value,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )

                // Minimalist 10:10 clock hands
                val hourAngleRad = Math.toRadians(-150.0)
                val minuteAngleRad = Math.toRadians(-30.0)
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.44f * cos(hourAngleRad)).toFloat(),
                        center.y + (radius * 0.44f * sin(hourAngleRad)).toFloat()
                    ),
                    strokeWidth = 5.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ElectricBlueBright,
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.64f * cos(minuteAngleRad)).toFloat(),
                        center.y + (radius * 0.64f * sin(minuteAngleRad)).toFloat()
                    ),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = center
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium.copy(
                    letterSpacing = 1.6.sp
                ),
                color = ElectricBlueBright.copy(alpha = 0.85f)
            )
        }
    }
}
