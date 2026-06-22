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
import androidx.compose.ui.unit.dp
import com.example.ALin.ui.theme.ThemePreset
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
fun AnimatedGradientBackground(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gradient")
    
    val offset1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset1"
    )
    
    val offset2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset2"
    )
    
    val offset3 by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offset3"
    )

    val colors = listOf(
        preset.primaryLight,
        preset.secondaryLight,
        preset.tertiaryLight,
        preset.primaryDark,
        preset.secondaryDark
    )

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = colors.map { it.copy(alpha = 0.15f * intensity) },
                    start = Offset(offset1 * 1000f, offset1 * 1000f),
                    end = Offset(offset2 * 1000f, (1 - offset2) * 1000f)
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.1f * intensity),
                        preset.secondaryLight.copy(alpha = 0.05f * intensity),
                        Color.Transparent
                    ),
                    center = Offset(offset3 * 500f, offset3 * 500f),
                    radius = 800f
                )
            )
    )
}

@Composable
fun ParticleEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    particleCount: Int = 30,
    intensity: Float = 1f
) {
    val particles = remember {
        List(particleCount) { 
            ParticleData(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                size = Random.nextFloat() * 4f + 2f,
                speed = Random.nextFloat() * 0.5f + 0.1f,
                angle = Random.nextFloat() * 360f
            )
        }
    }
    
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particleTime"
    )
    
    Canvas(modifier = modifier) {
        particles.forEachIndexed { index, particle ->
            val animatedX = (particle.x + sin((time + index * 10) * particle.speed) * 0.1f) % 1f
            val animatedY = (particle.y + cos((time + index * 10) * particle.speed) * 0.1f) % 1f
            
            val x = animatedX * size.width
            val y = animatedY * size.height
            
            drawParticle(
                center = Offset(x, y),
                size = particle.size * intensity,
                color = preset.particleColor.copy(alpha = 0.6f * intensity)
            )
        }
    }
}

private fun DrawScope.drawParticle(
    center: Offset,
    size: Float,
    color: Color
) {
    drawCircle(
        color = color,
        radius = size,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.3f),
        radius = size * 2f,
        center = center
    )
}

@Composable
fun StarryNightEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val stars = remember {
        List(50) {
            StarData(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                size = Random.nextFloat() * 3f + 1f,
                twinkleSpeed = Random.nextInt(2000, 4000)
            )
        }
    }
    
    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    
    stars.forEach { star ->
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(star.twinkleSpeed, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "star_${star.x}_${star.y}"
        )
        
        Canvas(modifier = modifier) {
            val x = star.x * size.width
            val y = star.y * size.height
            
            drawCircle(
                color = Color.White.copy(alpha = alpha * intensity),
                radius = star.size * intensity,
                center = Offset(x, y)
            )
            
            drawCircle(
                color = preset.particleColor.copy(alpha = 0.2f * alpha * intensity),
                radius = star.size * 3f * intensity,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun AuroraEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_phase1"
    )
    
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_phase2"
    )
    
    val phase3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_phase3"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        
        for (i in 0..2) {
            val yOffset = height * (0.2f + i * 0.15f)
            val phase = when(i) {
                0 -> phase1
                1 -> phase2
                else -> phase3
            }
            val color = when(i) {
                0 -> preset.primaryLight
                1 -> preset.secondaryLight
                else -> preset.tertiaryLight
            }
            
            val wavePoints = mutableListOf<Offset>()
            var x = 0f
            while (x <= width) {
                val y = yOffset + sin(x * 0.005f + phase * 2 * Math.PI.toFloat()) * 50f * intensity
                wavePoints.add(Offset(x, y))
                x += 10f
            }
            
            drawLine(
                color = color.copy(alpha = 0.15f * intensity),
                start = wavePoints.first(),
                end = wavePoints.last(),
                strokeWidth = 60f * intensity
            )
        }
    }
}

@Composable
fun FireflyEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val fireflies = remember {
        List(20) {
            FireflyData(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                glowSpeed = Random.nextInt(1500, 3000),
                moveSpeed = Random.nextFloat() * 0.3f + 0.1f,
                size = Random.nextFloat() * 3f + 2f
            )
        }
    }
    
    val infiniteTransition = rememberInfiniteTransition(label = "fireflies")
    
    fireflies.forEach { firefly ->
        val glowAlpha by infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(firefly.glowSpeed, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_${firefly.startX}_${firefly.startY}"
        )
        
        val time by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(10000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "move_${firefly.startX}_${firefly.startY}"
        )
        
        val currentX = (firefly.startX + sin(time * firefly.moveSpeed) * 0.2f) % 1f
        val currentY = (firefly.startY + cos(time * firefly.moveSpeed) * 0.2f) % 1f
        
        Canvas(modifier = modifier) {
            val x = currentX * size.width
            val y = currentY * size.height
            
            drawCircle(
                color = preset.particleColor.copy(alpha = glowAlpha * 0.3f * intensity),
                radius = firefly.size * 4f * intensity,
                center = Offset(x, y)
            )
            drawCircle(
                color = preset.particleColor.copy(alpha = glowAlpha * 0.7f * intensity),
                radius = firefly.size * 2f * intensity,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White.copy(alpha = glowAlpha * intensity),
                radius = firefly.size * 0.5f * intensity,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun CyberpunkEffect(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyberpunk")
    
    val scanLineOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline"
    )
    
    val glitchOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glitch"
    )
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        
        val scanY = scanLineOffset * height
        drawLine(
            color = preset.primaryLight.copy(alpha = 0.5f * intensity),
            start = Offset(0f, scanY),
            end = Offset(width, scanY),
            strokeWidth = 2f
        )
        
        val glitchX = width * glitchOffset
        if (glitchOffset < 0.3f) {
            drawLine(
                color = preset.secondaryLight.copy(alpha = 0.3f * intensity),
                start = Offset(glitchX, 0f),
                end = Offset(glitchX + 100f, 0f),
                strokeWidth = 5f
            )
        }
        
        for (i in 0..10) {
            val lineY = (i * height / 10f)
            drawLine(
                color = preset.primaryLight.copy(alpha = 0.05f * intensity),
                start = Offset(0f, lineY),
                end = Offset(width, lineY),
                strokeWidth = 1f
            )
        }
    }
}

@Composable
fun GlowOverlay(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )
    
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .scale(glowScale)
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (-50).dp)
                .blur(80.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            preset.primaryLight.copy(alpha = glowAlpha * intensity * 0.5f),
                            preset.secondaryLight.copy(alpha = glowAlpha * intensity * 0.3f),
                            Color.Transparent
                        )
                    )
                )
        )
        
        Box(
            modifier = Modifier
                .size(200.dp)
                .scale(glowScale * 0.9f)
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = 100.dp)
                .blur(60.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            preset.tertiaryLight.copy(alpha = glowAlpha * intensity * 0.4f),
                            preset.primaryLight.copy(alpha = glowAlpha * intensity * 0.2f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
fun DynamicCard(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "card_glow")
    
    val borderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_alpha"
    )
    
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.1f * intensity),
                        preset.secondaryLight.copy(alpha = 0.05f * intensity)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = borderAlpha * intensity * 0.5f),
                        preset.secondaryLight.copy(alpha = borderAlpha * intensity * 0.3f),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        content()
    }
}

@Composable
fun Badge(
    modifier: Modifier = Modifier,
    preset: ThemePreset,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_pulse"
    )
    
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_glow"
    )

    Box(
        modifier = modifier
            .scale(pulseScale)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = glowAlpha * 0.5f),
                        preset.secondaryLight.copy(alpha = glowAlpha * 0.3f),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

data class ParticleData(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val angle: Float
)

data class StarData(
    val x: Float,
    val y: Float,
    val size: Float,
    val twinkleSpeed: Int
)

data class FireflyData(
    val startX: Float,
    val startY: Float,
    val glowSpeed: Int,
    val moveSpeed: Float,
    val size: Float
)
