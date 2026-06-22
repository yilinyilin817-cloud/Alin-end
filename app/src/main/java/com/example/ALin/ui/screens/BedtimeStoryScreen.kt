package com.example.ALin.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.ui.viewmodels.BedtimeStoryViewModel
import kotlinx.coroutines.launch

private val emotionColorMap = mapOf(
    "gentle" to Color(0xFF9C88FF),
    "cheerful" to Color(0xFFFFD93D),
    "mysterious" to Color(0xFF6C5CE7),
    "tender" to Color(0xFFFF6B9D),
    "hopeful" to Color(0xFF00D2D3)
)

private val emotionLabelMap = mapOf(
    "gentle" to "温柔",
    "cheerful" to "欢快",
    "mysterious" to "神秘",
    "tender" to "感动",
    "hopeful" to "希望"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeStoryScreen(
    viewModel: BedtimeStoryViewModel,
    onBack: () -> Unit
) {
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val streamingText by viewModel.streamingText.collectAsState()
    val storyText by viewModel.storyText.collectAsState()
    val segments by viewModel.segments.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentSegmentIndex by viewModel.currentSegmentIndex.collectAsState()
    val playSpeed by viewModel.playSpeed.collectAsState()
    val timerMinutes by viewModel.timerMinutes.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                AccentScreenTopBar(
                    title = "睡前故事",
                    subtitle = "与故事一起入眠",
                    onBack = {
                        viewModel.stopPlayback()
                        onBack()
                    }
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
                // 主题选择
                ThemeSelector(
                    themes = viewModel.themes,
                    selected = selectedTheme,
                    onSelect = { viewModel.selectTheme(it) }
                )

                Spacer(Modifier.height(16.dp))

                // 生成按钮
                GenerateButton(
                    isGenerating = isGenerating,
                    hasStory = storyText.isNotBlank(),
                    onClick = { viewModel.generateStory() }
                )

                Spacer(Modifier.height(16.dp))

                // 流式生成预览
                if (isGenerating && streamingText.isNotBlank()) {
                    StreamingPreviewCard(streamingText)
                    Spacer(Modifier.height(16.dp))
                }

                // 故事内容 + 播放控制
                if (segments.isNotEmpty()) {
                    StoryContentCard(
                        segments = segments,
                        currentSegmentIndex = currentSegmentIndex,
                        isPlaying = isPlaying,
                        playSpeed = playSpeed,
                        timerMinutes = timerMinutes,
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onStop = { viewModel.stopPlayback() },
                        onCycleSpeed = { viewModel.cyclePlaySpeed() },
                        onSetTimer = { viewModel.setTimer(it) }
                    )
                }

                // 空状态提示
                if (!isGenerating && storyText.isBlank()) {
                    EmptyStateHint()
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ThemeSelector(
    themes: List<BedtimeStoryViewModel.StoryTheme>,
    selected: BedtimeStoryViewModel.StoryTheme,
    onSelect: (BedtimeStoryViewModel.StoryTheme) -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 2.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "选择故事主题",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                themes.forEach { theme ->
                    val isSelected = theme.key == selected.key
                    val bgColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    }
                    val borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .clickable { onSelect(theme) }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                    ) {
                        Text(theme.emoji, fontSize = 28.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            theme.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerateButton(
    isGenerating: Boolean,
    hasStory: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isGenerating,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        if (isGenerating) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
            Text("故事生成中...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        } else {
            Icon(
                Icons.Default.AutoStories,
                null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (hasStory) "换一个故事" else "开始讲故事",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun StreamingPreviewCard(text: String) {
    GlassCard(
        shape = RoundedCornerShape(16.dp),
        elevation = 2.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val infiniteTransition = rememberInfiniteTransition(label = "dot")
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 0.3f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        tween(800, easing = FastOutSlowInEasing),
                        RepeatMode.Reverse
                    ), label = "dotAlpha"
                )
                Text(
                    "正在创作",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text.takeLast(300),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@Composable
private fun StoryContentCard(
    segments: List<BedtimeStoryViewModel.StorySegment>,
    currentSegmentIndex: Int,
    isPlaying: Boolean,
    playSpeed: Float,
    timerMinutes: Int?,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSetTimer: (Int?) -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 3.dp
    ) {
        Column(Modifier.padding(20.dp)) {
            // 故事文本
            segments.forEachIndexed { index, segment ->
                val isCurrent = index == currentSegmentIndex
                val textColor = if (currentSegmentIndex >= 0) {
                    if (isCurrent) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                // 情绪标签
                val emotionColor = emotionColorMap[segment.emotion] ?: Color(0xFF9C88FF)
                val emotionLabel = emotionLabelMap[segment.emotion] ?: "温柔"
                if (index == 0 || segment.emotion != segments.getOrNull(index - 1)?.emotion) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(emotionColor, CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            emotionLabel,
                            fontSize = 11.sp,
                            color = emotionColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 段落文本
                Text(
                    segment.text,
                    fontSize = 15.sp,
                    lineHeight = 26.sp,
                    color = textColor,
                    modifier = if (isCurrent) {
                        Modifier.background(
                            emotionColor.copy(alpha = 0.08f),
                            RoundedCornerShape(8.dp)
                        ).padding(horizontal = 8.dp, vertical = 4.dp)
                    } else Modifier
                )

                // 段间间隔
                if (index < segments.size - 1) {
                    Spacer(Modifier.height(if (segment.pauseAfterMs >= 3000) 16.dp else 10.dp))
                }
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(Modifier.height(16.dp))

            // 播放控制栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // 停止按钮
                IconButton(onClick = onStop) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "停止",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(16.dp))

                // 播放/暂停按钮
                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.width(16.dp))

                // 语速按钮
                TextButton(onClick = onCycleSpeed) {
                    Text(
                        "${playSpeed}x",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 定时关闭
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val timerOptions = listOf<Int?>(null, 15, 30, 60)
                timerOptions.forEach { minutes ->
                    val label = when (minutes) {
                        null -> "不设"
                        else -> "${minutes}分"
                    }
                    val isSelected = timerMinutes == minutes
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetTimer(minutes) }
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (timerMinutes != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "将在 ${timerMinutes} 分钟后自动停止播放",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EmptyStateHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("\uD83C\uDF19", fontSize = 48.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "选择一个主题，开始今晚的故事",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "AI 将为你创作独一无二的睡前故事\n并用温柔的声音为你朗读",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}
