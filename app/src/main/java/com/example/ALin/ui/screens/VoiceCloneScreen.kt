package com.example.ALin.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.data.db.VoiceProfileEntity
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassmorphicSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 声音克隆设置页（v2.1 Sprint 1.D → v3.1 UI 重构）
 *
 * 视觉层级：
 *  1. AppBar（返回 + 标题）
 *  2. 录音主卡：超大麦克风按钮 + 实时计时 + 录制提示
 *  3. 声纹档案列表
 *  4. 试音 / 删除操作
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCloneScreen(
    voiceProfileManager: com.example.ALin.data.tts.VoiceProfileManager,
    localEngine: com.example.ALin.data.tts.engines.LocalOnnxTtsEngine?,
    characterId: Long? = null,
    onClose: () -> Unit = {}
) {
    val profilesFlow = remember(voiceProfileManager) {
        if (characterId != null) voiceProfileManager.profilesForCharacter(characterId)
        else voiceProfileManager.allProfiles
    }
    val profiles by profilesFlow.collectAsState(initial = emptyList())

    var displayName by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingDurationMs by remember { mutableLongStateOf(0L) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var playbackTestResult by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()

    // 录音中本地计时器：每 100ms 递增 recordingDurationMs
    LaunchedEffect(isRecording) {
        if (isRecording) {
            val start = System.currentTimeMillis() - recordingDurationMs
            while (isActive) {
                recordingDurationMs = System.currentTimeMillis() - start
                delay(100L)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "声音克隆",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                RecorderHeroCard(
                    isRecording = isRecording,
                    durationMs = recordingDurationMs,
                    displayName = displayName,
                    onDisplayNameChange = { displayName = it },
                    onToggleRecord = {
                        if (!isRecording) {
                            coroutineScope.launch {
                                when (val r = voiceProfileManager.startRecording()) {
                                    is com.example.ALin.data.tts.VoiceProfileManager.RecordingResult.Started -> {
                                        isRecording = true
                                        recordingDurationMs = 0L
                                        lastError = null
                                    }
                                    is com.example.ALin.data.tts.VoiceProfileManager.RecordingResult.Failed -> {
                                        lastError = r.reason
                                    }
                                }
                            }
                        } else {
                            coroutineScope.launch {
                                val saveResult = voiceProfileManager.stopAndSaveProfile(
                                    displayName = displayName.ifBlank { "我的声音" },
                                    characterId = characterId
                                )
                                isRecording = false
                                when (saveResult) {
                                    is com.example.ALin.data.tts.VoiceProfileManager.ProfileSaveResult.Saved -> {
                                        recordingDurationMs = saveResult.durationMs
                                        lastError = null
                                    }
                                    is com.example.ALin.data.tts.VoiceProfileManager.ProfileSaveResult.TooShort -> {
                                        lastError = "录音过短（${saveResult.durationMs / 1000}s），至少 3 秒"
                                    }
                                    is com.example.ALin.data.tts.VoiceProfileManager.ProfileSaveResult.Failed -> {
                                        lastError = saveResult.reason
                                    }
                                }
                            }
                        }
                    }
                )
            }
            lastError?.let { err ->
                item { ErrorCard(message = err) }
            }
            playbackTestResult?.let { msg ->
                item { StatusBanner(text = msg) }
            }
            item {
                SectionTitle(
                    title = "已保存的声纹档案",
                    subtitle = "${profiles.size} 条"
                )
            }
            if (profiles.isEmpty()) {
                item { EmptyProfilesCard() }
            } else {
                items(profiles, key = { it.id }) { profile ->
                    VoiceProfileRow(
                        profile = profile,
                        canTest = localEngine != null,
                        onTest = {
                            if (localEngine != null) {
                                coroutineScope.launch {
                                    localEngine.activeVoiceProfile = profile
                                    val testText = "你好，我的声音克隆测试。"
                                    val result = localEngine.synthesize(
                                        text = testText,
                                        voice = null,
                                        params = com.example.ALin.data.tts.TtsParams(),
                                        characterId = characterId
                                    )
                                    playbackTestResult = when (result) {
                                        is com.example.ALin.data.tts.TtsResult.Success -> "✅ 试音生成成功：${result.audio.name}"
                                        is com.example.ALin.data.tts.TtsResult.Failure -> "❌ 试音失败：${result.reason}"
                                    }
                                }
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                voiceProfileManager.deleteProfile(profile.id)
                            }
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

/* =====================================================================
 * 录音主卡
 * ===================================================================== */

@Composable
private fun RecorderHeroCard(
    isRecording: Boolean,
    durationMs: Long,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    onToggleRecord: () -> Unit
) {
    val accent = Color(0xFF8E24AA)
    // 录音时本地计时
    LaunchedEffect(isRecording) {
        if (isRecording) {
            val start = System.currentTimeMillis() - durationMs
            while (isActive) {
                durationMs.let { _ -> }
                delay(100L)
            }
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.18f),
                            accent.copy(alpha = 0.02f)
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.RecordVoiceOver,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            "录制参考音频",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "5-15 秒 · 安静环境朗读",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 大圆形录音按钮 + 计时
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    RecordButton(
                        isRecording = isRecording,
                        accent = accent,
                        onClick = onToggleRecord
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                DurationDisplay(isRecording = isRecording, durationMs = durationMs, accent = accent)

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text("声纹名称（可选）") },
                    placeholder = { Text("如「我的声音」「妈妈」") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RecordButton(isRecording: Boolean, accent: Color, onClick: () -> Unit) {
    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )
    Box(contentAlignment = Alignment.Center) {
        if (isRecording) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = pulseAlpha))
            )
        }
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(96.dp)
            ) {
                AnimatedContent(
                    targetState = isRecording,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                    label = "rec_btn"
                ) { recording ->
                    if (recording) {
                        Icon(
                            Icons.Filled.Stop,
                            contentDescription = "停止",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = "开始",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationDisplay(isRecording: Boolean, durationMs: Long, accent: Color) {
    val color = if (isRecording) accent else MaterialTheme.colorScheme.onSurfaceVariant
    val seconds = durationMs / 1000
    val hint = when {
        isRecording && seconds < 3 -> "继续录音…"
        isRecording && seconds < 5 -> "差不多了，可停止"
        isRecording -> "建议 5-15 秒内停止"
        seconds >= 5 -> "✅ 可用"
        seconds > 0 -> "录制过短"
        else -> "点击麦克风开始"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = String.format("%02d:%02d", seconds / 60, seconds % 60),
            style = MaterialTheme.typography.headlineSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* =====================================================================
 * 声纹档案
 * ===================================================================== */

@Composable
private fun VoiceProfileRow(
    profile: VoiceProfileEntity,
    canTest: Boolean,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(0xFF8E24AA)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MicNone,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    profile.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "时长 ${profile.audioDurationMs / 1000}s · 情感 ${profile.exaggeration.toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onTest, enabled = canTest) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "试音",
                    tint = if (canTest) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyProfilesCard() {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = 1.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MicNone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "还没有声纹档案",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "录制第一条后，可以为所有本地 TTS 引擎提供零样本声音克隆",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* =====================================================================
 * 通用小部件
 * ===================================================================== */

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatusBanner(text: String) {
    val isSuccess = text.startsWith("✅")
    val isError = text.startsWith("❌")
    val color = when {
        isSuccess -> Color(0xFF66BB6A)
        isError -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    GlassmorphicSurface(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = color.copy(alpha = 0.12f),
        edgeColor = color.copy(alpha = 0.2f),
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}

@Composable
private fun ErrorCard(message: String) {
    GlassmorphicSurface(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
        edgeColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
        elevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.PauseCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
