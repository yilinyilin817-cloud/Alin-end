package com.example.ALin.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.data.FocusState
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.FocusSessionEntity
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.ScreenGradientBackground
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A3 陪伴专注 - 主页(模式选择 + 启动)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusHubScreen(
    character: CharacterEntity?,
    todayMinutes: Int,
    todaySessions: List<FocusSessionEntity>,
    weekMinutes: Int,
    streakDays: Int,
    onStart: (plannedMinutes: Int, type: String) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit
) {
    var selected by remember { mutableStateOf(0) }
    val options = listOf(
        FocusOption("番茄钟", 25, 5, "pomodoro", "🍅", "25 分钟专注 · 5 分钟休息"),
        FocusOption("深度专注", 50, 10, "deep", "🧠", "50 分钟心流 · 10 分钟休息"),
        FocusOption("短专注", 15, 3, "short", "⚡", "15 分钟快速进入状态")
    )
    val opt = options[selected]

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "陪伴专注",
                    subtitle = character?.let { "与 ${it.name} 一起静下来" },
                    onBack = onBack
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // 顶部统计
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("今日", "${todayMinutes}分钟", "🍅", Modifier.weight(1f))
                    StatChip("本周", "${weekMinutes / 60}h${weekMinutes % 60}m", "📅", Modifier.weight(1f))
                    StatChip("连续", "${streakDays}天", "🔥", Modifier.weight(1f))
                }

                Spacer(Modifier.height(20.dp))

                // 模式选择
                Text("选择模式", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                options.forEachIndexed { index, o ->
                    FocusModeCard(
                        option = o,
                        isSelected = selected == index,
                        onClick = { selected = index }
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(20.dp))

                // 启动按钮
                Button(
                    onClick = { onStart(opt.minutes, opt.type) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        "开始 ${opt.minutes} 分钟专注",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(20.dp))

                // 今日已完成列表
                if (todaySessions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("今日记录", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.padding(start = 4.dp).weight(1f))
                        TextButton(onClick = onOpenHistory) { Text("查看更多") }
                    }
                    Spacer(Modifier.height(8.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = 2.dp
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            todaySessions.take(5).forEach { s ->
                                FocusHistoryRow(s)
                                if (s != todaySessions.last()) {
                                    Divider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class FocusOption(
    val title: String,
    val minutes: Int,
    val breakMinutes: Int,
    val type: String,
    val emoji: String,
    val desc: String
)

@Composable
private fun StatChip(label: String, value: String, emoji: String, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun FocusModeCard(option: FocusOption, isSelected: Boolean, onClick: () -> Unit) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = if (isSelected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .border(
                    width = if (isSelected) 1.5.dp else 0.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(option.emoji, fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(option.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(option.desc, fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FocusHistoryRow(s: FocusSessionEntity) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(s.startTime))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (s.completed) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (s.completed) Icons.Default.Check else Icons.Default.Close,
                null,
                tint = if (s.completed) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${time}  ${s.actualMinutes}/${s.plannedMinutes} 分钟",
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
            Text(
                typeLabel(s.type),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )
        }
    }
}

private fun typeLabel(type: String) = when (type) {
    "pomodoro" -> "番茄钟"
    "deep" -> "深度专注"
    "short" -> "短专注"
    else -> type
}

/**
 * A3 陪伴专注 - 计时页(运行中)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerScreen(
    character: CharacterEntity?,
    state: FocusState?,
    onCancel: () -> Unit,
    onFinish: (actualMinutes: Int, completed: Boolean) -> Unit,
    onBack: () -> Unit
) {
    // 本地 tick,1Hz
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        if (state != null && state.isRunning) {
            while (true) {
                delay(1000)
                nowMs = System.currentTimeMillis()
                val remain = state.plannedMinutes * 60_000L - (nowMs - state.startTimeMs)
                if (remain <= 0L && state.isRunning) {
                    onFinish(state.plannedMinutes, true)
                    break
                }
            }
        }
    }

    val remainingMs = state?.let {
        (it.plannedMinutes * 60_000L - (nowMs - it.startTimeMs)).coerceAtLeast(0L)
    } ?: 0L
    val totalMs = (state?.plannedMinutes ?: 25) * 60_000L
    val progress = if (totalMs > 0) 1f - (remainingMs.toFloat() / totalMs.toFloat()) else 0f
    val displayTime = remember(remainingMs) {
        val total = (remainingMs / 1000L).toInt()
        val m = total / 60
        val s = total % 60
        String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "专注中",
                    subtitle = character?.name,
                    onBack = {
                        onCancel()
                        onBack()
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.weight(1f))

                Text(
                    "${character?.name ?: "TA"} 在陪你",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(8.dp))
                Text(typeLabel(state?.type ?: "pomodoro"), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))

                Spacer(Modifier.height(40.dp))

                // 进度环
                Box(
                    modifier = Modifier.size(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "focus_pulse")
                    val pulse by infiniteTransition.animateFloat(
                        initialValue = 0.95f,
                        targetValue = 1.05f,
                        animationSpec = infiniteRepeatable(
                            tween(2000, easing = FastOutSlowInEasing),
                            RepeatMode.Reverse
                        ),
                        label = "pulse"
                    )
                    Canvas(modifier = Modifier.fillMaxSize().scale(pulse)) {
                        val stroke = 18.dp.toPx()
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(stroke / 2, stroke / 2)
                        // 背景环
                        drawArc(
                            color = Color(0xFFE0E0E0).copy(alpha = 0.3f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                        // 进度环
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFF6B9D),
                                    Color(0xFFA78BFA),
                                    Color(0xFF60A5FA),
                                    Color(0xFFFF6B9D)
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            displayTime,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "剩余",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(Modifier.height(48.dp))

                val encouragement = when {
                    progress < 0.25f -> "深呼吸,慢慢来"
                    progress < 0.5f -> "做得不错,继续加油"
                    progress < 0.75f -> "快到一半了,你很棒"
                    progress < 1f -> "马上就要完成啦"
                    else -> "完成了!"
                }
                Text(encouragement, fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium)

                Spacer(Modifier.weight(1f))

                // 结束按钮
                OutlinedButton(
                    onClick = {
                        val actual = ((state?.plannedMinutes ?: 0) - ((remainingMs / 60_000L).toInt())).coerceAtLeast(0)
                        onFinish(actual, false)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text("结束专注", fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "提前结束将不会记录到统计",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * A3 陪伴专注 - 历史统计页
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusHistoryScreen(
    sessions: List<FocusSessionEntity>,
    weekMinutes: Int,
    todayMinutes: Int,
    onBack: () -> Unit
) {
    val completedCount = sessions.count { it.completed }
    val totalCount = sessions.size
    val avgMinutes = if (sessions.isNotEmpty()) sessions.sumOf { it.actualMinutes } / sessions.size else 0

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "专注统计",
                    subtitle = "回顾你与TA的每一段时光",
                    onBack = onBack
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = 3.dp
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("总览", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            BigStat("今日", "${todayMinutes}m")
                            BigStat("本周", "${weekMinutes / 60}h${weekMinutes % 60}m")
                            BigStat("总会话", "${totalCount}")
                            BigStat("完成率", if (totalCount > 0) "${(completedCount * 100 / totalCount)}%" else "0%")
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text("最近记录", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))

                if (sessions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Text("还没有专注记录,开始第一次专注吧", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = 2.dp
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            sessions.forEachIndexed { i, s ->
                                FocusHistoryRow(s)
                                if (i < sessions.lastIndex) {
                                    Divider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text("平均专注时长", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 2.dp
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${avgMinutes} 分钟", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("每次专注的平均时长", fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BigStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}
