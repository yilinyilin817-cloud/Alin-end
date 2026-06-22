package com.example.ALin.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ALin.data.SleepSessionService
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.OverlapScheduleChart
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.utils.AffinityUtils
import com.example.ALin.utils.MoodUtils
import java.io.File
import java.util.Calendar

/**
 * 陪伴中心 - 独立屏
 * 把伴侣空间里"作息概览 + 4 个磁贴"的内容抽出来,做完整的一屏
 *
 * 内容:
 *  - 顶部:角色卡(简化:头像 + 名字 + 心情 + 好感度圆环)
 *  - 当前状态卡:TA 在陪你 / 共眠中 / 未开启
 *  - 4 个磁贴:作息设置 / 开启共眠 / 陪伴专注 / 共读·共影
 *  - 展开:24h 重叠图谱
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionTogetherScreen(
    character: CharacterEntity?,
    overlapMinutes: Int,
    isSleeping: Boolean,
    onBack: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenMedia: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "陪伴中心",
                    subtitle = character?.let { "与 ${it.name} 的共处时光" },
                    onBack = onBack
                )
            }
        ) { padding ->
            if (character == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("请先选择伴侣角色", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    TogetherHeaderCard(character)
                    Spacer(Modifier.height(16.dp))
                    TogetherStatusCard(character, overlapMinutes, isSleeping)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "共处空间",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                    )
                    // 2x2 磁贴
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FeatureTile(
                            emoji = "☀️",
                            title = "作息设置",
                            subtitle = "同步每日节奏",
                            gradient = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            ),
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = onOpenSchedule,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureTile(
                            emoji = "🌙",
                            title = if (isSleeping) "继续共眠" else "开启共眠",
                            subtitle = if (isSleeping) "TA 在等你" else "伴你入睡",
                            gradient = listOf(
                                Color(0xFF6B5BFF).copy(alpha = 0.18f),
                                Color(0xFF9C7BFF).copy(alpha = 0.08f)
                            ),
                            iconTint = Color(0xFF6B5BFF),
                            onClick = onOpenSleep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FeatureTile(
                            emoji = "🧠",
                            title = "陪伴专注",
                            subtitle = "番茄钟 · 静下来",
                            gradient = listOf(
                                Color(0xFFFF6B9D).copy(alpha = 0.20f),
                                Color(0xFFFFA5C0).copy(alpha = 0.06f)
                            ),
                            iconTint = Color(0xFFFF4F8B),
                            onClick = onOpenFocus,
                            modifier = Modifier.weight(1f)
                        )
                        FeatureTile(
                            emoji = "📖",
                            title = "共读·共影",
                            subtitle = "同步阅读 / 观影",
                            gradient = listOf(
                                Color(0xFF7C5CFF).copy(alpha = 0.18f),
                                Color(0xFFB59CFF).copy(alpha = 0.06f)
                            ),
                            iconTint = Color(0xFF6B4DDB),
                            onClick = onOpenMedia,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    // 24h 重叠图谱(始终展开,因为这是独立屏,空间够)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 2.dp
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "24h 共处图谱",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "重叠越多,共度时间越长",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Spacer(Modifier.height(12.dp))
                            OverlapScheduleChart(
                                userWakeMin = character.userWakeMinutes,
                                userSleepMin = character.userSleepMinutes,
                                charWakeMin = character.scheduleWakeMinutes,
                                charSleepMin = character.scheduleSleepMinutes,
                                overlapMinutes = overlapMinutes,
                                characterName = character.name
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/**
 * 独立屏头部的角色卡
 * 简化自 CompanionHeaderCard:横向头像+名字+心情+好感度圆环
 */
@Composable
private fun TogetherHeaderCard(character: CharacterEntity) {
    val mood = MoodUtils.moodFrom(character.moodScore, character.lastMoodEmotion)
    val affinityLevel = AffinityUtils.getLevel(character.affinity)

    val infinite = rememberInfiniteTransition(label = "togetherGlow")
    val glow by infinite.animateFloat(
        initialValue = 0.85f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glow"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFF8FB1),
                            MaterialTheme.colorScheme.primary,
                            Color(0xFFB388FF)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(180.dp).graphicsLayer { scaleX = glow; scaleY = glow }) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = 150.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(w * 0.92f, h * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = 110.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(w * 0.05f, h * 0.85f)
                )
                drawCircle(
                    color = Color(0xFFFFD1E0).copy(alpha = 0.10f),
                    radius = 80.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val avatarModel = remember(character.avatarUrl) {
                        if (character.avatarUrl?.startsWith("/") == true) File(character.avatarUrl) else character.avatarUrl
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0f)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.7f))
                        ) {
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                character.name,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.28f)
                            ) {
                                Text(
                                    affinityLevel.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.18f),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${mood.emoji} 心情: ${mood.label}",
                                    color = Color.White.copy(alpha = 0.95f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                // 好感度
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "好感度",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${character.affinity}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            " / 100",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 2.dp, bottom = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val animatedAffinity by animateFloatAsState(
                    targetValue = (character.affinity % 100 / 100f).coerceIn(0.01f, 1f),
                    animationSpec = tween(1000, easing = FastOutSlowInEasing),
                    label = "affinity"
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedAffinity)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White,
                                        Color(0xFFFFE0EB)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * 当前状态卡
 */
@Composable
private fun TogetherStatusCard(character: CharacterEntity, overlapMinutes: Int, isSleeping: Boolean) {
    val context = LocalContext.current
    val sessionState by SleepSessionService.state.collectAsState()
    val isSleepingNow = isSleeping || sessionState != null

    val isSleepingTime = remember(character.scheduleSleepMinutes) {
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val sleep = character.scheduleSleepMinutes
        val wake = character.scheduleWakeMinutes
        // 在睡眠区间(晚上到第二天早上)
        if (sleep > wake) {
            now >= sleep || now < wake
        } else {
            now in sleep until wake
        }
    }

    val mood = MoodUtils.moodFrom(character.moodScore, character.lastMoodEmotion)

    val (emoji, title, desc, badge) = when {
        isSleepingNow -> Quad(
            "🌙",
            "${character.name} 正在陪你入睡",
            "共眠中 · 安心入睡吧",
            "共眠中" to Color(0xFFFF6B9D)
        )
        isSleepingTime -> Quad(
            "🌙",
            "${character.name} 也准备睡了",
            "要不要开启今晚的共眠?",
            "该睡了" to Color(0xFF6B5BFF)
        )
        character.scheduleEnabled -> Quad(
            mood.emoji,
            "${character.name} 在陪你",
            "今日共处 ${overlapMinutes / 60} 小时 ${overlapMinutes % 60} 分钟",
            "已开启" to MaterialTheme.colorScheme.primary
        )
        else -> Quad(
            "✨",
            "还没开启作息同步",
            "让 TA 按你的节奏陪伴你",
            "未开启" to MaterialTheme.colorScheme.outline
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(badge.second.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 24.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    desc,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badge.second.copy(alpha = 0.15f)
            ) {
                Text(
                    badge.first,
                    color = badge.second,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureTile(
    emoji: String,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(gradient), RoundedCornerShape(18.dp))
                .border(BorderStroke(1.dp, iconTint.copy(alpha = 0.18f)), RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Column {
                Text(emoji, fontSize = 24.sp)
                Spacer(Modifier.height(6.dp))
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = iconTint)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    }
}

private data class Quad(
    val emoji: String,
    val title: String,
    val desc: String,
    val badge: Pair<String, Color>
)
