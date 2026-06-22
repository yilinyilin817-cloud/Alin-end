package com.example.ALin.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.data.SleepSessionService
import com.example.ALin.data.SleepTheme
import com.example.ALin.data.SleepThemes
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassmorphicSurface
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.ui.viewmodels.CompanionViewModel
import kotlinx.coroutines.delay

/**
 * A2 共眠模式 - 主题选择 + 启动
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepThemeChooserScreen(
    viewModel: CompanionViewModel,
    onBack: () -> Unit,
    onEnter: () -> Unit
) {
    val character by viewModel.activeCharacter.collectAsState()
    val context = LocalContext.current
    val sessionState by SleepSessionService.state.collectAsState()
    var selectedKey by remember { mutableStateOf(SleepThemes.recommendForNow().key) }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "共眠模式",
                    subtitle = character?.let { "与 ${it.name} 一起进入梦乡" },
                    onBack = onBack
                )
            }
        ) { padding ->
            val c = character
            if (c == null) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("请先选择伴侣角色")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // 推荐横幅
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 3.dp
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🌙", fontSize = 28.sp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "今晚推荐: ${SleepThemes.recommendForNow().displayName}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        "系统根据当前时间推荐的主题",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text("选择主题", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))

                    // 主题卡片
                    SleepThemes.all.forEach { theme ->
                        ThemePreviewCard(
                            theme = theme,
                            isSelected = selectedKey == theme.key,
                            onSelect = { selectedKey = theme.key }
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Spacer(Modifier.height(20.dp))

                    // 启动按钮
                    val activeSession = sessionState != null
                    Button(
                        onClick = {
                            if (activeSession) {
                                SleepSessionService.stop(context)
                            } else {
                                SleepSessionService.start(context, c, selectedKey)
                            }
                            onEnter()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(27.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeSession) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            if (activeSession) Icons.Default.Close else Icons.Default.Bedtime,
                            null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (activeSession) "结束共眠" else "开始共眠",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "⏰ 共眠开启后,屏幕将进入低功耗模式。早晨 7:00 自动结束并送上早安。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: SleepTheme,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val bgColor = Color(theme.backgroundColor)
    val accentColor = Color(theme.accentColor)

    GlassmorphicSurface(
        shape = RoundedCornerShape(20.dp),
        backgroundColor = bgColor.copy(alpha = 0.85f),
        edgeColor = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth().clickable { onSelect() }
    ) {
        Box(Modifier.fillMaxWidth()) {
            // 顶部装饰条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(listOf(accentColor, accentColor.copy(alpha = 0.3f)))
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.25f),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(theme.iconEmoji, fontSize = 28.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            theme.displayName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accentColor
                            ) {
                                Text(
                                    "已选",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        theme.description,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "白噪音: ${theme.ambientLabel}",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * A2 共眠模式 - 播放界面(全屏)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepPlaybackScreen(
    viewModel: CompanionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sessionState by SleepSessionService.state.collectAsState()
    val character by viewModel.activeCharacter.collectAsState()
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000)
        }
    }

    val s = sessionState
    val theme = SleepThemes.byKey(s?.themeKey ?: SleepThemes.recommendForNow().key)
    val bgColor = Color(theme.backgroundColor)
    val accentColor = Color(theme.accentColor)
    val characterName = s?.characterName ?: character?.name ?: "TA"
    val elapsed = s?.elapsedMinutes(nowMs) ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(bgColor, bgColor.copy(alpha = 0.7f), Color.Black)
                )
            )
    ) {
        // 装饰星点 / 微光
        val infinite = rememberInfiniteTransition(label = "ambient")
        val glowAlpha by infinite.animateFloat(
            initialValue = 0.3f, targetValue = 0.6f,
            animationSpec = infiniteRepeatable(
                tween(4000, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ), label = "glow"
        )

        Canvas(Modifier.fillMaxSize()) {
            // 随机分布的"光点"
            val pts = listOf(
                Offset(size.width * 0.2f, size.height * 0.3f),
                Offset(size.width * 0.8f, size.height * 0.2f),
                Offset(size.width * 0.5f, size.height * 0.4f),
                Offset(size.width * 0.3f, size.height * 0.6f),
                Offset(size.width * 0.7f, size.height * 0.7f)
            )
            pts.forEach { p ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.15f * glowAlpha),
                    radius = 80f, center = p
                )
            }
            // 主题大圆
            drawCircle(
                color = accentColor.copy(alpha = 0.12f * glowAlpha),
                radius = 220f,
                center = Offset(size.width / 2f, size.height * 0.45f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.systemBars.asPaddingValues())
                .padding(20.dp)
        ) {
            // 顶栏
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, null,
                        tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.weight(1f))
                GlassmorphicSurface(
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = Color.White.copy(alpha = 0.12f),
                    edgeColor = Color.White.copy(alpha = 0.15f),
                    elevation = 0.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (s != null) "已陪伴 $elapsed 分钟" else "未开始",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // 中心：角色圆环 + 主题图标
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                // 外环
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.25f * glowAlpha),
                        radius = size.minDimension / 2f
                    )
                    drawCircle(
                        color = accentColor,
                        radius = size.minDimension / 2f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(theme.iconEmoji, fontSize = 64.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        theme.displayName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        "白噪音: ${theme.ambientLabel}",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // 时间显示
            val time = remember(nowMs) {
                val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                sdf.format(java.util.Date(nowMs))
            }
            Text(
                time,
                color = Color.White,
                fontWeight = FontWeight.Light,
                fontSize = 56.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // 早安语 / 陪伴语
            Spacer(Modifier.height(20.dp))
            val quote = s?.morningQuote() ?: "陪你一起进入梦乡~"
            Text(
                "$characterName · $quote",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.weight(1f))

            // 底部控制条
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassmorphicSurface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    backgroundColor = Color.White.copy(alpha = 0.1f),
                    edgeColor = Color.White.copy(alpha = 0.15f),
                    elevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { /* TODO: 切换白噪音类型 */ }
                        ) {
                            Icon(Icons.Default.VolumeUp, null, tint = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }

                // 结束按钮
                Button(
                    onClick = {
                        SleepSessionService.stop(context)
                        onBack()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor
                    ),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }

                GlassmorphicSurface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    backgroundColor = Color.White.copy(alpha = 0.1f),
                    edgeColor = Color.White.copy(alpha = 0.15f),
                    elevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { /* TODO: 切换主题 */ }
                        ) {
                            Icon(Icons.Default.Refresh, null, tint = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "⏰ 早晨 7:00 自动结束,届时会送上早安",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
