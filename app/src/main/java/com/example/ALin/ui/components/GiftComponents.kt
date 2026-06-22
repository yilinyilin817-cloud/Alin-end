package com.example.ALin.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import com.example.ALin.ui.theme.DesignTokens

data class Gift(val name: String, val icon: String, val price: Int, val affinity: Int, val color: Color) {
    val isPremium: Boolean get() = price >= 1000
    val isEpic: Boolean get() = price >= 10000
}

@Composable
fun GiftCard(
    gift: Gift,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "gift_card_scale"
    )
    
    val infiniteTransition = rememberInfiniteTransition(label = "gift_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gift_glow"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .then(
                if (gift.isPremium) {
                    Modifier.shadow(
                        8.dp,
                        RoundedCornerShape(12.dp),
                        spotColor = gift.color.copy(alpha = glowAlpha)
                    )
                } else {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = DesignTokens.shadowAmbientLight,
                        spotColor = DesignTokens.shadowSpotLight
                    )
                }
            )
            .clip(RoundedCornerShape(12.dp))
            .background(gift.color.copy(alpha = 0.1f))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() }
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                Text(gift.icon, fontSize = 28.sp)
                if (gift.isEpic) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .offset(x = 24.dp, y = (-4).dp)
                            .scale(glowAlpha * 1.5f)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFD700))
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                gift.name,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.MonetizationOn,
                    null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    "${gift.price}",
                    fontSize = 12.sp,
                    color = Color(0xFFFFB300)
                )
            }
            Text(
                "好感 +${gift.affinity}",
                fontSize = 10.sp,
                color = gift.color
            )
            if (gift.isPremium) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    if (gift.isEpic) "传说" else "稀有",
                    fontSize = 8.sp,
                    color = if (gift.isEpic) Color(0xFFFFD700) else Color(0xFF9C27B0),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SparkleEffect(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFFD700),
    particleCount: Int = 20
) {
    val particles = remember {
        List(particleCount) {
            Particle(
                angle = Random.nextFloat() * 360f,
                speed = Random.nextFloat() * 100f + 50f,
                size = Random.nextFloat() * 8f + 4f,
                delay = Random.nextInt(500)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sparkle")
    
    Box(modifier = modifier) {
        particles.forEach { particle ->
            val progress by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, delayMillis = particle.delay, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "sparkle_${particle.hashCode()}"
            )
            
            val alpha by animateFloatAsState(
                targetValue = if (progress < 0.2f || progress > 0.8f) 1f - (kotlin.math.abs(progress - if (progress < 0.5f) 0.1f else 0.9f) * 2.5f) else 0f,
                animationSpec = tween(100),
                label = "sparkle_alpha_${particle.hashCode()}"
            )

            val x = cos(Math.toRadians(particle.angle.toDouble())).toFloat() * particle.speed * progress
            val y = sin(Math.toRadians(particle.angle.toDouble())).toFloat() * particle.speed * progress - (progress * progress * 50f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = color.copy(alpha = alpha * 0.8f),
                    radius = particle.size,
                    center = Offset(
                        this.size.width / 2 + x,
                        this.size.height / 2 + y
                    )
                )
            }
        }
    }
}

data class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val delay: Int
)

@Composable
fun GiftSuccessAnimation(
    gift: Gift,
    onAnimationComplete: () -> Unit
) {
    var animationPhase by remember { mutableStateOf(AnimationPhase.FLYING) }
    
    val scale by animateFloatAsState(
        targetValue = when (animationPhase) {
            AnimationPhase.FLYING -> 1.5f
            AnimationPhase.EXPLODING -> 2f
            AnimationPhase.FADING -> 0f
        },
        animationSpec = when (animationPhase) {
            AnimationPhase.FLYING -> tween(800, easing = FastOutSlowInEasing)
            AnimationPhase.EXPLODING -> tween(500, easing = EaseOutBounce)
            AnimationPhase.FADING -> tween(300, easing = LinearEasing)
        },
        label = "gift_success_scale"
    )
    
    val alpha by animateFloatAsState(
        targetValue = when (animationPhase) {
            AnimationPhase.FLYING -> 1f
            AnimationPhase.EXPLODING -> 1f
            AnimationPhase.FADING -> 0f
        },
        animationSpec = tween(300),
        label = "gift_success_alpha"
    )

    LaunchedEffect(Unit) {
        delay(800)
        animationPhase = AnimationPhase.EXPLODING
        delay(500)
        animationPhase = AnimationPhase.FADING
        delay(300)
        onAnimationComplete()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (animationPhase != AnimationPhase.FADING) {
            SparkleEffect(
                modifier = Modifier.fillMaxSize(),
                color = gift.color,
                particleCount = if (gift.isEpic) 40 else if (gift.isPremium) 25 else 15
            )
        }
        
        Box(
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            Text(
                gift.icon,
                fontSize = 64.sp
            )
        }
    }
}

enum class AnimationPhase {
    FLYING,
    EXPLODING,
    FADING
}

@Composable
fun HeartParticleEffect(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFE91E63),
    count: Int = 10
) {
    val particles = remember {
        List(count) {
            HeartParticle(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                angle = Random.nextFloat() * 60f - 30f,
                speed = Random.nextFloat() * 150f + 100f,
                size = Random.nextFloat() * 16f + 12f,
                delay = Random.nextInt(300)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hearts")
    
    Box(modifier = modifier.fillMaxSize()) {
        particles.forEach { particle ->
            val progress by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(3000, delayMillis = particle.delay, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "heart_${particle.hashCode()}"
            )
            
            val alpha by animateFloatAsState(
                targetValue = when {
                    progress < 0.1f -> progress * 10f
                    progress > 0.7f -> (1f - progress) / 0.3f
                    else -> 1f
                },
                animationSpec = tween(100),
                label = "heart_alpha_${particle.hashCode()}"
            )

            val x = particle.startX + (progress * particle.angle / 100f)
            val y = particle.startY - particle.speed * progress / 1000f

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (y > 0 && y < 1 && x > 0 && x < 1) {
                    drawCircle(
                        color = color.copy(alpha = alpha * 0.6f),
                        radius = particle.size,
                        center = Offset(
                            this.size.width * x,
                            this.size.height * y
                        )
                    )
                }
            }
        }
    }
}

data class HeartParticle(
    val startX: Float,
    val startY: Float,
    val angle: Float,
    val speed: Float,
    val size: Float,
    val delay: Int
)

@Composable
fun GiftSendingOverlay(
    gift: Gift,
    onComplete: () -> Unit
) {
    var showOverlay by remember { mutableStateOf(true) }
    var showSparkles by remember { mutableStateOf(false) }
    
    val overlayAlpha by animateFloatAsState(
        targetValue = if (showOverlay) 0.7f else 0f,
        animationSpec = tween(300),
        label = "overlay_alpha"
    )

    val contentScale by animateFloatAsState(
        targetValue = if (showSparkles) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "content_scale"
    )

    LaunchedEffect(Unit) {
        showSparkles = true
        delay(500)
        showSparkles = false
        delay(200)
        showOverlay = false
        delay(300)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(overlayAlpha)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .scale(contentScale)
        ) {
            GiftSuccessAnimation(
                gift = gift,
                onAnimationComplete = {}
            )
        }
    }
}

@Composable
fun GiftShopDialog(
    characterName: String,
    onDismiss: () -> Unit,
    onSendGift: (Gift) -> Unit,
    showAnimation: Boolean = false,
    animationGift: Gift? = null,
    onAnimationComplete: () -> Unit = {}
) {
    val gifts = listOf(
        Gift("棒棒糖", "🍭", 5, 2, Color(0xFFFF80AB)),
        Gift("小熊饼干", "🍪", 8, 5, Color(0xFFD7CCC8)),
        Gift("咖啡", "☕", 15, 8, Color(0xFF795548)),
        Gift("奶茶", "🧋", 20, 10, Color(0xFFBCAAA4)),
        Gift("情书", "💌", 25, 12, Color(0xFFEC407A)),
        Gift("草莓蛋糕", "🍰", 30, 15, Color(0xFFF48FB1)),
        Gift("巧克力", "🍫", 50, 30, Color(0xFFA1887F)),
        Gift("毛绒玩具", "🧸", 80, 50, Color(0xFFFFCC80)),
        Gift("手捧花", "💐", 120, 80, Color(0xFFF06292)),
        Gift("音乐盒", "🎵", 150, 100, Color(0xFF81D4FA)),
        Gift("永生花", "🌹", 200, 150, Color(0xFFE91E63)),
        Gift("香水", "🍾", 300, 220, Color(0xFFBA68C8)),
        Gift("口红", "💄", 350, 250, Color(0xFFE91E63)),
        Gift("手链", "✨", 500, 400, Color(0xFF4DD0E1)),
        Gift("项链", "📿", 1000, 800, Color(0xFF00BCD4)),
        Gift("包包", "👜", 800, 650, Color(0xFFFF8A65)),
        Gift("手表", "⌚", 900, 750, Color(0xFF90A4AE)),
        Gift("钻戒", "💍", 3000, 2500, Color(0xFF00BCD4)),
        Gift("跑车", "🏎️", 5000, 4500, Color(0xFFF44336)),
        Gift("钢琴", "🎹", 8000, 7000, Color(0xFF5C6BC0)),
        Gift("游艇", "⛵", 12000, 10000, Color(0xFF42A5F5)),
        Gift("别墅", "🏡", 20000, 19000, Color(0xFF4CAF50)),
        Gift("直升机", "🚁", 30000, 28000, Color(0xFF66BB6A)),
        Gift("私人星球", "🪐", 99999, 99999, Color(0xFF673AB7)),
        Gift("私人飞机", "🛩️", 150000, 145000, Color(0xFF3F51B5)),
        Gift("太空站", "🚀", 100000, 98000, Color(0xFF7E57C2)),
        Gift("月亮", "🌙", 300000, 290000, Color(0xFFAB47BC)),
        Gift("星际母舰", "🛸", 500000, 495000, Color(0xFF2196F3)),
        Gift("皇冠", "👑", 800000, 790000, Color(0xFFFFD700)),
        Gift("时光之心", "💎", 999999, 999999, Color(0xFF9C27B0)),
        Gift("永恒之心", "❤️", 1000000, 999999, Color(0xFFFF1744))
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "给 $characterName 送礼",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "挑选一份心意，快速提升好感度",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(gifts) { gift ->
                            GiftCard(
                                gift = gift,
                                onClick = { onSendGift(gift) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("取消")
                    }
                }
            }
        }

        if (showAnimation && animationGift != null) {
            GiftSendingOverlay(
                gift = animationGift,
                onComplete = onAnimationComplete
            )
        }
    }
}
