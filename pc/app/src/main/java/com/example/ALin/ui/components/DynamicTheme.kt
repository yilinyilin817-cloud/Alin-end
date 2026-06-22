package com.example.ALin.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.theme.ThemePreset
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DynamicThemeBackground(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedGradientBackground(
            preset = preset,
            modifier = Modifier.fillMaxSize(),
            intensity = intensity
        )
        
        ParticleEffect(
            preset = preset,
            modifier = Modifier.fillMaxSize(),
            intensity = intensity
        )
        
        when (preset.id) {
            7 -> StarryNightEffect(preset, Modifier.fillMaxSize(), intensity)
            8 -> AuroraEffect(preset, Modifier.fillMaxSize(), intensity)
            11 -> FireflyEffect(preset, Modifier.fillMaxSize(), intensity)
            12 -> CyberpunkEffect(preset, Modifier.fillMaxSize(), intensity)
        }
        
        GlowOverlay(preset, Modifier.fillMaxSize(), intensity)
    }
}

@Composable
private fun AnimatedGradientBackground(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gradient")
    
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset"
    )

    Canvas(modifier = modifier) {
        val brush = Brush.linearGradient(
            colors = listOf(
                preset.primaryLight.copy(alpha = 0.4f * intensity),
                preset.secondaryLight.copy(alpha = 0.3f * intensity),
                preset.tertiaryLight.copy(alpha = 0.4f * intensity)
            ),
            start = Offset(offset, offset),
            end = Offset(offset + size.width, offset + size.height)
        )
        drawRect(brush = brush)
    }
}

@Composable
fun ParticleEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val particles = remember {
        List(20) {
            DynamicParticle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                size = Random.nextFloat() * 10f + 5f,
                speed = Random.nextFloat() * 0.002f + 0.001f,
                alpha = Random.nextFloat() * 0.5f + 0.1f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier) {
        particles.forEach { particle ->
            val currentY = (particle.y - phase * particle.speed * 100) % 1f
            val finalY = if (currentY < 0) currentY + 1f else currentY
            
            drawCircle(
                color = preset.primaryLight.copy(alpha = particle.alpha * intensity),
                radius = particle.size,
                center = Offset(particle.x * size.width, finalY * size.height)
            )
        }
    }
}

@Composable
private fun StarryNightEffect(preset: ThemePreset, modifier: Modifier, intensity: Float) {
    val stars = remember { List(50) { Offset(Random.nextFloat(), Random.nextFloat()) } }
    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    val twinkle by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "twinkle"
    )

    Canvas(modifier = modifier) {
        stars.forEach { pos ->
            drawCircle(
                color = Color.White.copy(alpha = twinkle * intensity * 0.6f),
                radius = 2f,
                center = Offset(pos.x * size.width, pos.y * size.height)
            )
        }
    }
}

@Composable
private fun AuroraEffect(preset: ThemePreset, modifier: Modifier, intensity: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing)),
        label = "shift"
    )

    Canvas(modifier = modifier) {
        val brush = Brush.verticalGradient(
            colors = listOf(
                preset.primaryLight.copy(alpha = 0f),
                preset.secondaryLight.copy(alpha = 0.4f * intensity),
                preset.tertiaryLight.copy(alpha = 0.2f * intensity),
                preset.primaryLight.copy(alpha = 0f)
            ),
            startY = size.height * (0.2f + 0.1f * sin(shift * 2 * Math.PI.toFloat())),
            endY = size.height * (0.8f + 0.1f * cos(shift * 2 * Math.PI.toFloat()))
        )
        drawRect(brush = brush)
    }
}

@Composable
private fun FireflyEffect(preset: ThemePreset, modifier: Modifier, intensity: Float) {
    val fireflies = remember { List(15) { Offset(Random.nextFloat(), Random.nextFloat()) } }
    val infiniteTransition = rememberInfiniteTransition(label = "firefly")
    val glow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "glow"
    )

    Canvas(modifier = modifier) {
        fireflies.forEach { pos ->
            drawCircle(
                color = Color(0xFFD4FF00).copy(alpha = glow * intensity * 0.8f),
                radius = 4f,
                center = Offset(pos.x * size.width, pos.y * size.height)
            )
            drawCircle(
                color = Color(0xFFD4FF00).copy(alpha = glow * intensity * 0.3f),
                radius = 12f,
                center = Offset(pos.x * size.width, pos.y * size.height)
            )
        }
    }
}

@Composable
private fun CyberpunkEffect(preset: ThemePreset, modifier: Modifier, intensity: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyberpunk")
    val scan by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "scan"
    )

    Canvas(modifier = modifier) {
        drawLine(
            color = preset.secondaryLight.copy(alpha = 0.5f * intensity),
            start = Offset(0f, scan * size.height),
            end = Offset(size.width, scan * size.height),
            strokeWidth = 2f
        )
        
        for (i in 0..10) {
            val h = (scan + i * 0.1f) % 1f
            drawRect(
                color = preset.primaryLight.copy(alpha = 0.05f * intensity),
                topLeft = Offset(0f, h * size.height),
                size = androidx.compose.ui.geometry.Size(size.width, 20f)
            )
        }
    }
}

@Composable
fun GlowOverlay(preset: ThemePreset, modifier: Modifier, intensity: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = alpha * intensity),
                        Color.Transparent
                    ),
                    center = Offset(0f, 0f),
                    radius = 800f
                )
            )
    )
}

private data class DynamicParticle(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val alpha: Float
)

@Composable
fun DynamicCard(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.15f * intensity),
                        preset.secondaryLight.copy(alpha = 0.05f * intensity)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.4f * intensity),
                        preset.secondaryLight.copy(alpha = 0.2f * intensity)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        ParticleEffect(preset, Modifier.matchParentSize(), intensity * 0.5f)
        content()
    }
}

@Composable
fun Badge(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing)),
        label = "rotation"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        preset.primaryLight,
                        preset.secondaryLight,
                        preset.tertiaryLight,
                        preset.primaryLight
                    )
                ),
                style = Stroke(width = 4f),
                alpha = 0.8f
            )
        }
        content()
    }
}
