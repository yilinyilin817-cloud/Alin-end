package com.example.ALin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 固定毛玻璃半径：不随传感器变化，避免每帧重建 RenderEffect */
val DefaultGlassBlur = 18.dp

@Immutable
data class SmoothedParallaxState(
    val offset: Offset,
    val tiltX: Float,
    val tiltY: Float
)

/**
 * 将传感器读数弹簧动画到目标，仅在使用此 state 的子树内重组。
 */
@Composable
fun rememberSmoothedParallax(
    sensorX: Float,
    sensorY: Float,
    offsetScale: Float = 14f,
    enabled: Boolean = true
): SmoothedParallaxState {
    if (!enabled) {
        return remember { SmoothedParallaxState(Offset.Zero, 0f, 0f) }
    }

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    val springSpec = remember {
        spring<Float>(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    LaunchedEffect(sensorX) {
        animX.animateTo(sensorX.coerceIn(-0.45f, 0.45f), springSpec)
    }
    LaunchedEffect(sensorY) {
        animY.animateTo(sensorY.coerceIn(-0.35f, 0.35f), springSpec)
    }

    val tx = animX.value
    val ty = animY.value
    return remember(tx, ty, offsetScale) {
        SmoothedParallaxState(
            offset = Offset(tx * offsetScale, ty * offsetScale * 0.85f),
            tiltX = tx,
            tiltY = ty
        )
    }
}

/** 量化模糊半径，减少硬件模糊路径的无效更新 */
@Stable
fun quantizeBlurRadius(blurRadius: Dp, stepDp: Float = 4f): Dp {
    val steps = (blurRadius.value / stepDp).roundToInt().coerceAtLeast(1)
    return (steps * stepDp).dp
}
