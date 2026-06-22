package com.example.ALin.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.theme.DesignTokens

/**
 * 柔和的卡片阴影 - 避免在彩色渐变背景上出现脏灰阴影
 * 用法:`elevation = softCardElevation(2.dp)` 替换 `elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)`
 */
@Composable
fun softCardElevation(
    defaultElevation: Dp = 2.dp,
    pressedElevation: Dp = defaultElevation,
    focusedElevation: Dp = defaultElevation,
    hoveredElevation: Dp = defaultElevation,
    draggedElevation: Dp = defaultElevation,
    disabledElevation: Dp = 0.dp
) = CardDefaults.cardElevation(
    defaultElevation = defaultElevation,
    pressedElevation = pressedElevation,
    focusedElevation = focusedElevation,
    hoveredElevation = hoveredElevation,
    draggedElevation = draggedElevation,
    disabledElevation = disabledElevation
    // ambientColor / spotColor: removed in Compose Material3 1.4+
)

@Composable
fun GlassmorphicSurface(
    modifier: Modifier = Modifier,
    blurRadius: Dp = DefaultGlassBlur,
    backgroundColor: Color = glassBackgroundColor(),
    edgeColor: Color = glassEdgeColor(),
    shape: Shape = RoundedCornerShape(0.dp),
    enableHardwareBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val stableBlur = remember(blurRadius) { quantizeBlurRadius(blurRadius) }

    val frostedBrush = remember(backgroundColor) {
        Brush.verticalGradient(
            colors = listOf(
                backgroundColor.copy(alpha = (backgroundColor.alpha + 0.06f).coerceAtMost(1f)),
                backgroundColor.copy(alpha = (backgroundColor.alpha + 0.02f).coerceAtMost(1f)),
                backgroundColor,
                backgroundColor.copy(alpha = (backgroundColor.alpha - 0.04f).coerceAtLeast(0.3f))
            )
        )
    }

    val highlightBrush = remember(edgeColor) {
        Brush.verticalGradient(
            colors = listOf(
                edgeColor.copy(alpha = 0.55f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    // 使用柔和的彩色阴影,适配渐变背景,避免脏灰阴影
                    Modifier.shadow(
                        elevation = elevation.coerceAtMost(6.dp),
                        shape = shape,
                        clip = false,
                        ambientColor = DesignTokens.shadowAmbientLight,
                        spotColor = DesignTokens.shadowSpotLight
                    )
                } else Modifier
            )
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (enableHardwareBlur) {
                        try {
                            val px = stableBlur.toPx().coerceIn(0f, 25f)
                            if (px > 0.1f) {
                                renderEffect = android.graphics.RenderEffect.createBlurEffect(
                                    px, px, android.graphics.Shader.TileMode.CLAMP
                                ).asComposeRenderEffect()
                            } else {
                                renderEffect = null
                            }
                        } catch (_: Exception) {
                            renderEffect = null
                        }
                    }
                }
                .background(frostedBrush)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(highlightBrush)
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 0.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            edgeColor,
                            edgeColor.copy(alpha = 0.08f),
                            edgeColor.copy(alpha = 0.25f)
                        )
                    ),
                    shape = shape
                )
        )

        Box(content = content)
    }
}

@Composable
fun glassBackgroundColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color(0xFF16162A).copy(alpha = 0.78f)
    else Color.White.copy(alpha = 0.75f)
}

@Composable
fun glassEdgeColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.10f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
}

@Composable
fun glassCardColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color(0xFF1A1A30).copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
}

@Composable
fun glassCardEdgeColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.06f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    elevation: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        backgroundColor = glassCardColor(),
        edgeColor = glassCardEdgeColor(),
        elevation = elevation,
        content = content
    )
}

@Composable
fun GlassTopBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = if (isSystemInDarkTheme()) Color(0xFF121225).copy(alpha = 0.88f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        edgeColor = if (isSystemInDarkTheme()) Color.White.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        elevation = 4.dp,
        content = content
    )
}

@Composable
fun GlassBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = if (isSystemInDarkTheme()) Color(0xFF121225).copy(alpha = 0.92f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        edgeColor = if (isSystemInDarkTheme()) Color.White.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
        elevation = 8.dp,
        content = content
    )
}

@Composable
fun GlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    content: @Composable BoxScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier,
        shape = shape,
        backgroundColor = if (isSystemInDarkTheme()) Color(0xFF1E1E36).copy(alpha = 0.95f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        edgeColor = if (isSystemInDarkTheme()) Color.White.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        elevation = 6.dp,
        blurRadius = DefaultGlassBlur,
        content = content
    )
}

@Composable
fun GlassAccentCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    elevation: Dp = 2.dp,
    content: @Composable BoxScope.() -> Unit
) {
    GlassmorphicSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        backgroundColor = glassCardColor(),
        edgeColor = accentColor.copy(alpha = 0.2f),
        elevation = elevation,
        content = content
    )
}
