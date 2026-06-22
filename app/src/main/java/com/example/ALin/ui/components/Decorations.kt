package com.example.ALin.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.theme.ThemePreset
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedBorder(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 3.dp,
    cornerRadius: Dp = 16.dp,
    animationSpeed: Int = 2000,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vip_border")
    
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(animationSpeed, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_phase"
    )

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(borderWidth / 2)
        ) {
            val width = size.width
            val height = size.height
            val radius = cornerRadius.toPx()
            
            val animatedColors = listOf(
                preset.primaryLight.copy(alpha = 0.8f),
                preset.secondaryLight.copy(alpha = 0.6f),
                preset.tertiaryLight.copy(alpha = 0.4f),
                preset.primaryLight.copy(alpha = 0.2f)
            )
            
            for (i in 0..3) {
                val startAngle = (phase * 360 + i * 90) % 360
                val sweepAngle = 90f
                
                drawArc(
                    color = animatedColors[i],
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(width, height),
                    style = Stroke(width = borderWidth.toPx())
                )
            }
        }
        
        content()
    }
}

@Composable
fun CornerDecorations(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "corners")
    
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corner_glow"
    )
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corner_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        listOf(
            Alignment.TopStart to 0,
            Alignment.TopEnd to 1,
            Alignment.BottomEnd to 2,
            Alignment.BottomStart to 3
        ).forEach { (alignment, index) ->
            Box(
                modifier = Modifier
                    .align(alignment)
                    .scale(pulseScale)
            ) {
                CornerDecoration(
                    preset = preset,
                    corner = index,
                    alpha = glowAlpha * intensity
                )
            }
        }
    }
}

@Composable
private fun CornerDecoration(
    preset: ThemePreset,
    corner: Int,
    alpha: Float
) {
    val rotation = corner * 90f
    
    Canvas(modifier = Modifier.size(60.dp)) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        
        for (i in 0..2) {
            val angle = Math.toRadians((rotation + i * 30).toDouble())
            val lineLength = 30f - i * 8f
            val startX = centerX + (10f * cos(angle)).toFloat()
            val startY = centerY + (10f * sin(angle)).toFloat()
            val endX = centerX + (lineLength * cos(angle)).toFloat()
            val endY = centerY + (lineLength * sin(angle)).toFloat()
            
            val color = when(i) {
                0 -> preset.primaryLight
                1 -> preset.secondaryLight
                else -> preset.tertiaryLight
            }
            
            drawLine(
                color = color.copy(alpha = alpha * (1f - i * 0.2f)),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 3f - i * 0.5f
            )
        }
        
        drawCircle(
            color = preset.primaryLight.copy(alpha = alpha * 0.5f),
            radius = 8f,
            center = Offset(centerX, centerY)
        )
    }
}

@Composable
fun FloatingParticles(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    particleCount: Int = 10,
    intensity: Float = 1f
) {
    val particles = remember {
        List(particleCount) {
            FloatingParticle(
                startX = kotlin.random.Random.nextFloat(),
                startY = kotlin.random.Random.nextFloat(),
                size = kotlin.random.Random.nextFloat() * 6f + 3f,
                speed = kotlin.random.Random.nextFloat() * 0.5f + 0.2f,
                phase = kotlin.random.Random.nextFloat() * 360f,
                color = when(kotlin.random.Random.nextInt(3)) {
                    0 -> preset.primaryLight
                    1 -> preset.secondaryLight
                    else -> preset.tertiaryLight
                }
            )
        }
    }
    
    val infiniteTransition = rememberInfiniteTransition(label = "floating")
    
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "floating_time"
    )

    Canvas(modifier = modifier) {
        particles.forEach { particle ->
            val x = (particle.startX + sin((time + particle.phase) * particle.speed) * 0.15f) % 1f
            val y = (particle.startY + cos((time + particle.phase) * particle.speed) * 0.15f) % 1f
            
            val position = Offset(x * size.width, y * size.height)
            
            drawCircle(
                color = particle.color.copy(alpha = 0.6f * intensity),
                radius = particle.size,
                center = position
            )
            
            if (intensity > 0.5f) {
                drawCircle(
                    color = particle.color.copy(alpha = 0.2f * intensity),
                    radius = particle.size * 2f,
                    center = position
                )
            }
        }
    }
}

@Composable
fun PulseRing(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    ringCount: Int = 3,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_rings")
    
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_phase"
    )

    Canvas(modifier = modifier) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val maxRadius = minOf(size.width, size.height) / 2
        
        for (i in 0 until ringCount) {
            val ringPhase = (phase + i * (1f / ringCount)) % 1f
            val radius = maxRadius * ringPhase
            val alpha = (1f - ringPhase) * 0.5f * intensity
            
            val color = when(i % 3) {
                0 -> preset.primaryLight
                1 -> preset.secondaryLight
                else -> preset.tertiaryLight
            }
            
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = radius,
                center = Offset(centerX, centerY),
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
fun WavingBanner(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    text: String,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "banner")
    
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    
    val gradientOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient_offset"
    )

    Box(
        modifier = modifier
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.2f * intensity),
                        preset.secondaryLight.copy(alpha = 0.3f * intensity),
                        preset.tertiaryLight.copy(alpha = 0.2f * intensity),
                        preset.primaryLight.copy(alpha = 0.1f * intensity)
                    ),
                    startX = gradientOffset * 200f,
                    endX = gradientOffset * 200f + 1000f
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.5f * intensity),
                        preset.secondaryLight.copy(alpha = 0.3f * intensity)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Text(
            text = text,
            color = preset.primaryLight.copy(alpha = intensity),
            fontSize = 14.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )
    }
}

@Composable
fun DiamondDecoration(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "diamond")
    
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "diamond_rotation"
    )
    
    val sparkleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "diamond_sparkle"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .scale(1f + (sparkleAlpha - 0.5f) * 0.2f)
    ) {
        val centerX = this.size.width / 2
        val centerY = this.size.height / 2
        val diamondSize = this.size.minDimension / 2
        
        val path = Path().apply {
            moveTo(centerX, centerY - diamondSize)
            lineTo(centerX + diamondSize * 0.7f, centerY)
            lineTo(centerX, centerY + diamondSize)
            lineTo(centerX - diamondSize * 0.7f, centerY)
            close()
        }
        
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    preset.primaryLight.copy(alpha = sparkleAlpha * intensity),
                    preset.secondaryLight.copy(alpha = sparkleAlpha * 0.7f * intensity)
                )
            )
        )
        
        drawPath(
            path = path,
            color = preset.primaryLight.copy(alpha = 0.3f * intensity),
            style = Stroke(width = 1.5f)
        )
    }
}

@Composable
fun GradientOverlay(
    preset: ThemePreset,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "overlay")
    
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "overlay_offset"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        preset.primaryLight.copy(alpha = 0.1f * intensity * offset),
                        preset.secondaryLight.copy(alpha = 0.05f * intensity),
                        preset.tertiaryLight.copy(alpha = 0.1f * intensity * (1 - offset))
                    )
                )
            )
    )
}

data class FloatingParticle(
    val startX: Float,
    val startY: Float,
    val size: Float,
    val speed: Float,
    val phase: Float,
    val color: Color
)

@Composable
fun ShimmerBorder(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    colors: List<Color> = listOf(
        Color(0x00FFFFFF),
        Color(0x66FFFFFF),
        Color(0xAAFFFFFF),
        Color(0x66FFFFFF),
        Color(0x00FFFFFF)
    ),
    borderWidth: Dp = 1.5.dp,
    durationMillis: Int = 2000,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer_border")
    val offset by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .border(
                    width = borderWidth,
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(offset * 300f, 0f),
                        end = Offset(offset * 300f + 300f, 300f)
                    ),
                    shape = shape
                )
        )
        content()
    }
}

@Composable
fun BreathingGlow(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFF80AB),
    glowRadius: Dp = 20.dp,
    minAlpha: Float = 0.15f,
    maxAlpha: Float = 0.45f,
    durationMillis: Int = 3000
) {
    val infiniteTransition = rememberInfiniteTransition(label = "breathing_glow")
    val alpha by infiniteTransition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis / 2, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis / 2, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .blur(glowRadius)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alpha),
                        color.copy(alpha = alpha * 0.4f),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            )
    )
}

@Composable
fun WaveDecoration(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF90CAF9),
    waveCount: Int = 3,
    amplitude: Float = 15f,
    frequency: Float = 0.02f,
    alpha: Float = 0.3f,
    durationMillis: Int = 4000
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier.height(40.dp)) {
        val width = size.width
        val centerY = size.height / 2

        for (w in 0 until waveCount) {
            val waveAlpha = alpha * (1f - w * 0.25f)
            val waveAmplitude = amplitude * (1f - w * 0.15f)
            val path = Path()
            var x = 0f
            val yOffset = w * 5f
            path.moveTo(0f, centerY + yOffset)
            while (x <= width) {
                val y = centerY + yOffset + kotlin.math.sin(x * frequency + phase + w * 0.8f) * waveAmplitude
                path.lineTo(x, y)
                x += 4f
            }
            drawPath(
                path = path,
                color = color.copy(alpha = waveAlpha),
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
fun GradientBorderCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    borderColors: List<Color> = listOf(
        Color(0xFFF48FB1),
        Color(0xFF90CAF9),
        Color(0xFFCE93D8)
    ),
    borderWidth: Dp = 1.5.dp,
    backgroundColor: Color = Color.White.copy(alpha = 0.85f),
    animationDuration: Int = 3000,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "gradient_border")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(animationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_angle"
    )

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .rotate(angle)
        ) {
            val brush = Brush.sweepGradient(colors = borderColors + borderColors.first())
            drawRoundRect(
                brush = brush,
                cornerRadius = CornerRadius(
                    shape.topStart.toPx(size, this)
                ),
                style = Stroke(width = borderWidth.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(borderWidth)
                .clip(shape)
                .background(backgroundColor)
        ) {
            content()
        }
    }
}
