package com.example.ALin.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
                backgroundColor.copy(alpha = (backgroundColor.alpha + 0.05f).coerceAtMost(1f)),
                backgroundColor,
                backgroundColor.copy(alpha = (backgroundColor.alpha - 0.05f).coerceAtLeast(0.3f))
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
            .then(if (elevation > 0.dp) Modifier.shadow(elevation.coerceAtMost(8.dp), shape, clip = false) else Modifier)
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
    return if (isDark) Color(0xFF1A1A2E).copy(alpha = 0.75f)
    else Color.White.copy(alpha = 0.72f)
}

@Composable
fun glassEdgeColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.12f)
    else Color.White.copy(alpha = 0.45f)
}

@Composable
fun glassCardColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color(0xFF1E1E30).copy(alpha = 0.82f)
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
}

@Composable
fun glassCardEdgeColor(): Color {
    val isDark = isSystemInDarkTheme()
    return if (isDark) Color.White.copy(alpha = 0.08f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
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
