package com.riseup.smartalarm.ui.motion

import android.app.ActivityManager
import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.ElectricBlueBright
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

/**
 * Single cohesive iOS 26-inspired Liquid Glass motion language for RISEUP.
 * All springs, glass physics, haptics, and low-end device fallbacks live here.
 */
object RiseUpMotion {
    val PressFloat = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 560f
    )
    val ReleaseFloat = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = 340f
    )
    val MorphFloat = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 330f
    )
    val MorphDp = spring<Dp>(
        dampingRatio = 0.76f,
        stiffness = 340f
    )
    val MorphOffset = spring<IntOffset>(
        dampingRatio = 0.80f,
        stiffness = 360f
    )
    val PageOffset = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 360f
    )
    val SoftColor = tween<Color>(
        durationMillis = 240,
        easing = FastOutSlowInEasing
    )
    val FastFade = tween<Float>(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )
    val ProgressRing = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = 220f
    )
    val GentleBounce = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = 420f
    )
    val DigitDurationMs = 200
}

@Immutable
data class LiquidGlassQuality(
    val supportsRenderEffectBlur: Boolean,
    val isHighMotion: Boolean,
    val blurRadiusPx: Float
)

val LocalHapticsEnabled = staticCompositionLocalOf { true }

val LocalLiquidGlassQuality = staticCompositionLocalOf {
    LiquidGlassQuality(
        supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        isHighMotion = true,
        blurRadiusPx = 42f
    )
}

@Composable
fun ProvideRiseUpMotionContext(
    hapticsEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val quality = remember(context) { detectLiquidQuality(context) }
    CompositionLocalProvider(
        LocalHapticsEnabled provides hapticsEnabled,
        LocalLiquidGlassQuality provides quality,
        content = content
    )
}

private fun detectLiquidQuality(context: Context): LiquidGlassQuality {
    val am = runCatching {
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    }.getOrNull()
    val pm = runCatching {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }.getOrNull()
    val isLowRam = am?.isLowRamDevice ?: false
    val isPowerSave = pm?.isPowerSaveMode ?: false
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isLowRam && !isPowerSave
    return LiquidGlassQuality(
        supportsRenderEffectBlur = supportsBlur,
        isHighMotion = !isPowerSave,
        blurRadiusPx = if (supportsBlur) 48f else 0f
    )
}

/**
 * Hardware-accelerated ambient luminous backdrop behind the translucent Liquid Glass UI.
 * Uses a single RenderEffect blur layer on Android 12+ (with zero-cost gradient fallback on
 * older/low-RAM/battery-saver devices) so individual cards remain sharp at 60/120 FPS.
 */
@Composable
fun LiquidAmbientBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val tokens = LocalGlassTokens.current
    val quality = LocalLiquidGlassQuality.current

    val infinite = rememberInfiniteTransition(label = "liquid_ambient_orb")
    val drift by if (quality.isHighMotion) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambient_drift"
        )
    } else {
        remember { mutableFloatStateOf(0.8f) }
    }

    val blurModifier = if (quality.supportsRenderEffectBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = AndroidRenderEffect.createBlurEffect(
                quality.blurRadiusPx,
                quality.blurRadiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    val primaryAlpha = (if (tokens.isDark) 0.22f else 0.14f) * intensity
    val secondaryAlpha = (if (tokens.isDark) 0.14f else 0.09f) * intensity

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val orb1 = Offset(
                        x = w * (0.20f + 0.08f * cos(drift)),
                        y = h * (0.14f + 0.05f * sin(drift))
                    )
                    val orb2 = Offset(
                        x = w * (0.86f + 0.07f * sin(drift * 0.8f)),
                        y = h * (0.72f + 0.06f * cos(drift * 0.9f))
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricBlue.copy(alpha = primaryAlpha), Color.Transparent),
                            center = orb1,
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = orb1
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricBlueBright.copy(alpha = secondaryAlpha), Color.Transparent),
                            center = orb2,
                            radius = w * 0.64f
                        ),
                        radius = w * 0.64f,
                        center = orb2
                    )
                }
        )
    }
}

/**
 * Adds iOS 26 Liquid Glass physical touch behavior WITHOUT consuming clicks/scrolls:
 * - Spring scale-down on press, smooth bouncy restoration on release
 * - Subtle 3D glass tilt/deformation reacting to exact touch coordinates
 * - Moving specular light bloom tracking the finger + soft sheen sweep across the surface
 * - Respects user haptics preference
 */
fun Modifier.liquidTouchPhysics(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    enableTilt: Boolean = true,
    enableSpecular: Boolean = true,
    enableHaptic: Boolean = false,
    highlightRadiusFactor: Float = 1.35f,
    shape: Shape = RoundedCornerShape(24.dp)
): Modifier = composed {
    if (!enabled) return@composed this

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val tokens = LocalGlassTokens.current

    var isPressed by remember { mutableStateOf(false) }
    var componentSize by remember { mutableStateOf(IntSize.Zero) }
    var touchPos by remember { mutableStateOf(Offset.Unspecified) }

    val scaleAnim = remember { Animatable(1f) }
    val tiltXAnim = remember { Animatable(0f) }
    val tiltYAnim = remember { Animatable(0f) }
    val glowAlphaAnim = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(1.4f) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            launch { scaleAnim.animateTo(pressedScale, RiseUpMotion.PressFloat) }
            launch { glowAlphaAnim.animateTo(if (tokens.isDark) 0.24f else 0.18f, tween(90)) }
        } else {
            launch { scaleAnim.animateTo(1f, RiseUpMotion.ReleaseFloat) }
            launch { tiltXAnim.animateTo(0f, RiseUpMotion.ReleaseFloat) }
            launch { tiltYAnim.animateTo(0f, RiseUpMotion.ReleaseFloat) }
            launch { glowAlphaAnim.animateTo(0f, tween(280, easing = FastOutSlowInEasing)) }
        }
    }

    this
        .onSizeChanged { componentSize = it }
        .pointerInput(enabled, enableHaptic, hapticsEnabled) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isPressed = true
                touchPos = down.position

                if (enableSpecular) {
                    scope.launch {
                        sheenProgress.snapTo(-0.35f)
                        sheenProgress.animateTo(
                            targetValue = 1.45f,
                            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                        )
                    }
                }

                if (enableTilt && componentSize.width > 0 && componentSize.height > 0) {
                    val nx = ((down.position.x / componentSize.width) - 0.5f) * 2f
                    val ny = ((down.position.y / componentSize.height) - 0.5f) * 2f
                    scope.launch { tiltYAnim.animateTo(nx.coerceIn(-1f, 1f) * 2.6f, RiseUpMotion.PressFloat) }
                    scope.launch { tiltXAnim.animateTo(-ny.coerceIn(-1f, 1f) * 2.6f, RiseUpMotion.PressFloat) }
                }

                if (enableHaptic && hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                // Track drag updates softly while held down
                var pointerUp = false
                while (!pointerUp) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        pointerUp = true
                    } else {
                        touchPos = change.position
                        if (enableTilt && componentSize.width > 0 && componentSize.height > 0) {
                            val nx = ((change.position.x / componentSize.width) - 0.5f) * 2f
                            val ny = ((change.position.y / componentSize.height) - 0.5f) * 2f
                            scope.launch { tiltYAnim.snapTo(nx.coerceIn(-1f, 1f) * 2.4f) }
                            scope.launch { tiltXAnim.snapTo(-ny.coerceIn(-1f, 1f) * 2.4f) }
                        }
                    }
                }
                isPressed = false
            }
        }
        .graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
            if (enableTilt) {
                rotationX = tiltXAnim.value
                rotationY = tiltYAnim.value
                cameraDistance = 12f * density
            }
            transformOrigin = TransformOrigin.Center
        }
        .clip(shape)
        .drawWithContent {
            drawContent()
            if (enableSpecular) {
                val glowAlpha = glowAlphaAnim.value
                if (glowAlpha > 0.005f && touchPos != Offset.Unspecified) {
                    val radius = (size.maxDimension * 0.55f * highlightRadiusFactor).coerceAtLeast(60f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glowAlpha),
                                ElectricBlueBright.copy(alpha = glowAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = touchPos,
                            radius = radius
                        ),
                        radius = radius,
                        center = touchPos
                    )
                }
                val sweep = sheenProgress.value
                if (sweep in -0.34f..1.44f) {
                    val bandWidth = size.width * 0.42f
                    val startX = lerpFloat(-bandWidth, size.width + bandWidth, sweep.coerceIn(0f, 1f))
                    val sheenAlpha = (if (tokens.isDark) 0.14f else 0.24f) * (1f - kotlin.math.abs(sweep - 0.5f).coerceIn(0f, 1f) * 1.15f)
                    if (sheenAlpha > 0.004f) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = sheenAlpha),
                                    Color.Transparent
                                ),
                                start = Offset(startX - bandWidth, 0f),
                                end = Offset(startX + bandWidth * 0.3f, size.height)
                            )
                        )
                    }
                }
            }
        }
}

/**
 * Translucent iOS 26 glass surface background with top-left specular rim highlight
 * and subtle depth gradient for both AMOLED Dark and crisp Light modes.
 */
fun Modifier.liquidGlassLayer(
    shape: Shape = RoundedCornerShape(24.dp),
    accentHighlight: Boolean = false,
    elevated: Boolean = false
): Modifier = composed {
    val tokens = LocalGlassTokens.current
    val fillColors = if (tokens.isDark) {
        when {
            accentHighlight -> listOf(
                Color(0xD815233E),
                Color(0xC80D1320)
            )
            elevated -> listOf(
                Color(0xEB1A1F2B),
                Color(0xDE10131B)
            )
            else -> listOf(
                Color(0xD6151923),
                Color(0xC40D1017)
            )
        }
    } else {
        when {
            accentHighlight -> listOf(
                Color(0xF5F4F9FF),
                Color(0xE8E4EFFD)
            )
            elevated -> listOf(
                Color(0xF8FFFFFF),
                Color(0xEFF4F7FC)
            )
            else -> listOf(
                Color(0xEFFFFFFF),
                Color(0xE2F3F6FB)
            )
        }
    }

    val borderBrush = if (tokens.isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (accentHighlight) ElectricBlueBright.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.08f),
                if (accentHighlight) ElectricBlue.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                if (accentHighlight) ElectricBlue.copy(alpha = 0.30f) else Color(0x1E0F172A),
                Color(0x120F172A)
            )
        )
    }

    this
        .clip(shape)
        .background(Brush.verticalGradient(fillColors))
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

/**
 * Tactile spring-animated iOS 26 Liquid Glass toggle switch.
 * The pill thumb stretches softly while gliding and emits a subtle electric blue glow when active.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    var isPressed by remember { mutableStateOf(false) }

    val trackColor by animateColorAsState(
        targetValue = if (checked) tokens.accent else {
            if (tokens.isDark) Color(0xFF282D3B) else Color(0xFFD6DCE7)
        },
        animationSpec = RiseUpMotion.SoftColor,
        label = "liquid_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = RiseUpMotion.MorphDp,
        label = "liquid_switch_offset"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed) 29.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
        label = "liquid_switch_stretch"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = RiseUpMotion.PressFloat,
        label = "liquid_switch_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val trackGlow = if (checked) tokens.accent.copy(alpha = if (tokens.isDark) 0.42f else 0.28f) else Color.Transparent

    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .drawBehind {
                if (trackGlow.alpha > 0.01f) {
                    drawRoundRect(
                        color = trackGlow,
                        topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                        size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) Color.White.copy(alpha = 0.28f) else tokens.cardBorder,
                shape = RoundedCornerShape(15.dp)
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    isPressed = true
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    isPressed = false
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val adjustedOffset = if (checked && isPressed) thumbOffset - 5.dp else thumbOffset
        Box(
            modifier = Modifier
                .offset(x = adjustedOffset)
                .width(thumbWidth)
                .height(24.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFEAF0FA))
                    )
                )
                .border(0.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    }
}

/**
 * Spring-pressable Liquid Glass pill button with specular sweep and haptic tick.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    shape: Shape = RoundedCornerShape(27.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val resolvedBg = containerColor ?: if (isPrimary) tokens.accent else {
        if (tokens.isDark) Color(0xD41B202C) else Color(0xF0FFFFFF)
    }
    val resolvedFg = contentColor ?: if (isPrimary) Color.White else MaterialTheme.colorScheme.onBackground
    val animatedBg by animateColorAsState(
        targetValue = if (enabled) resolvedBg else resolvedBg.copy(alpha = 0.4f),
        animationSpec = RiseUpMotion.SoftColor,
        label = "liquid_btn_bg"
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) resolvedFg else resolvedFg.copy(alpha = 0.55f),
        animationSpec = RiseUpMotion.SoftColor,
        label = "liquid_btn_fg"
    )
    val borderColor = if (isPrimary) {
        Color.White.copy(alpha = 0.24f)
    } else {
        tokens.cardBorder
    }

    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .liquidTouchPhysics(
                enabled = enabled,
                pressedScale = 0.945f,
                enableTilt = true,
                enableSpecular = true,
                enableHaptic = true,
                shape = shape
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        animatedBg,
                        animatedBg.copy(alpha = (animatedBg.alpha * 0.88f).coerceIn(0f, 1f))
                    )
                )
            )
            .border(1.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides animatedFg) {
            content()
        }
    }
}

/**
 * Spring-responsive circular Liquid Glass icon button.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .liquidTouchPhysics(
                enabled = enabled,
                pressedScale = 0.88f,
                enableTilt = false,
                enableSpecular = true,
                enableHaptic = true,
                shape = CircleShape
            )
            .then(
                if (filled) {
                    Modifier
                        .background(
                            if (tokens.isDark) Color(0xCC181C26) else Color(0xEBFFFFFF)
                        )
                        .border(1.dp, tokens.cardBorder, CircleShape)
                } else Modifier
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Morphing Play <-> Pause vector icon transition.
 */
@Composable
fun LiquidPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    playIcon: ImageVector = Icons.Rounded.PlayArrow,
    pauseIcon: ImageVector = Icons.Rounded.Pause
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(170)) + scaleIn(initialScale = 0.55f, animationSpec = RiseUpMotion.GentleBounce)) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.55f, animationSpec = tween(120)))
        },
        label = "play_pause_morph",
        modifier = modifier
    ) { playing ->
        Icon(
            imageVector = if (playing) pauseIcon else playIcon,
            contentDescription = null,
            tint = tint
        )
    }
}

/**
 * Smooth vertical rolling transition for digital numbers (clock seconds, timer, picker).
 */
@Composable
fun RollingDigitTransition(
    text: String,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            val enter = slideInVertically(
                animationSpec = tween(RiseUpMotion.DigitDurationMs, easing = FastOutSlowInEasing),
                initialOffsetY = { (it * 0.35f).roundToInt() }
            ) + fadeIn(tween(RiseUpMotion.DigitDurationMs))
            val exit = slideOutVertically(
                animationSpec = tween(RiseUpMotion.DigitDurationMs, easing = FastOutSlowInEasing),
                targetOffsetY = { -(it * 0.35f).roundToInt() }
            ) + fadeOut(tween(RiseUpMotion.DigitDurationMs - 40))
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        modifier = modifier,
        label = "rolling_digit"
    ) { value ->
        content(value)
    }
}
