package com.example.ALin.ui.screens

import android.Manifest
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.components.GlassmorphicSurface
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.VoiceCallViewModel
import com.example.ALin.data.voicecall.EmotionResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCallScreen(
    characterId: Long,
    repository: AlinRepository,
    mainViewModel: MainViewModel,
    viewModel: VoiceCallViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val callState by viewModel.callState.collectAsState()
    val subtitle by viewModel.currentSubtitle.collectAsState()
    val callHistory by viewModel.callHistory.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val vadProbability by viewModel.vadProbability.collectAsState()
    val currentEmotion by viewModel.currentEmotion.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var character by remember { mutableStateOf<CharacterEntity?>(null) }
    var hasPermission by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasPermission = granted
            // v4.4 修复：移除重复的 initializePipeline() 调用，
            // 统一由 LaunchedEffect 处理初始化，避免双重初始化
        }
    )

    // Load character and initialize pipeline
    LaunchedEffect(characterId) {
        viewModel.setCharacter(characterId)
        character = repository.getCharacterById(characterId)
        val success = viewModel.initializePipeline()
        if (!success) {
            // v4.4 修复：初始化失败时显示错误提示，避免用户点击按钮无反应
            viewModel.clearError() // 先清除旧错误
        }
        hasPermission = true
    }

    // Cleanup on exit
    DisposableEffect(Unit) {
        onDispose {
            viewModel.endCall()
        }
    }

    // Request permission on first load
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val bgPath = character?.chatBackgroundUrl ?: mainViewModel.chatBackgroundPath.value

    // Pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    // Wave animation for speaking
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )

    val statusColor = when (callState) {
        VoiceCallViewModel.CallState.IDLE -> Color.Gray
        VoiceCallViewModel.CallState.LISTENING -> Color(0xFF4A90E2)
        VoiceCallViewModel.CallState.PROCESSING -> Color(0xFF9C27B0)
        VoiceCallViewModel.CallState.THINKING -> Color(0xFFFFB300)
        VoiceCallViewModel.CallState.SPEAKING -> Color(0xFF4CAF50)
    }

    val statusText = when (callState) {
        VoiceCallViewModel.CallState.IDLE -> "准备就绪"
        VoiceCallViewModel.CallState.LISTENING -> "聆听中..."
        VoiceCallViewModel.CallState.PROCESSING -> "识别中..."
        VoiceCallViewModel.CallState.THINKING -> "思考中..."
        VoiceCallViewModel.CallState.SPEAKING -> "说话中..."
    }

    Scaffold(
        containerColor = Color(0xFF1A1A2E)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1A2E),
                            Color(0xFF16213E),
                            Color(0xFF0F3460)
                        )
                    )
                )
        ) {
            // Background image
            if (bgPath != null) {
                val bgModel = remember(bgPath) {
                    if (bgPath.startsWith("/")) File(bgPath) else bgPath
                }
                AsyncImage(
                    model = bgModel,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.15f
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        viewModel.endCall()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = character?.name ?: "语音通话",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.size(48.dp)) // Balance
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Character avatar with pulse ring
                Box(contentAlignment = Alignment.Center) {
                    // Pulse ring
                    if (callState != VoiceCallViewModel.CallState.IDLE) {
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = pulseAlpha))
                        )
                    }

                    // Wave animation for speaking
                    if (callState == VoiceCallViewModel.CallState.SPEAKING) {
                        Canvas(modifier = Modifier.size(160.dp)) {
                            for (i in 0..3) {
                                val radius = 70.dp.toPx() + i * 15.dp.toPx()
                                val alpha = (0.3f - i * 0.08f).coerceAtLeast(0.05f)
                                drawCircle(
                                    color = statusColor.copy(alpha = alpha),
                                    radius = radius + (waveOffset / 360f * 10.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Avatar
                    Surface(
                        modifier = Modifier.size(120.dp),
                        shape = CircleShape,
                        color = Color(0xFF2A2A4A),
                        shadowElevation = if (callState != VoiceCallViewModel.CallState.IDLE) 12.dp else 4.dp
                    ) {
                        val avatarUrl = character?.avatarUrl
                        if (avatarUrl != null) {
                            val avModel = remember(avatarUrl) {
                                if (avatarUrl.startsWith("/")) File(avatarUrl) else avatarUrl
                            }
                            AsyncImage(
                                model = avModel,
                                contentDescription = character?.name,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    character?.name?.take(1) ?: "?",
                                    color = Color.White,
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Status indicator with emotion
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    // Emotion indicator
                    if (currentEmotion != null && currentEmotion?.label != "中性") {
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "😊 ${currentEmotion?.label ?: ""}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // VAD probability bar
                if (callState == VoiceCallViewModel.CallState.LISTENING) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { vadProbability },
                        modifier = Modifier
                            .width(200.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFF4A90E2),
                        trackColor = Color.White.copy(alpha = 0.1f)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Subtitle area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (subtitle.isNotBlank()) {
                        GlassmorphicSurface(
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = Color.White.copy(alpha = 0.1f),
                            edgeColor = Color.White.copy(alpha = 0.15f),
                            elevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = subtitle,
                                color = Color.White,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                            )
                        }
                    } else if (callHistory.isNotEmpty()) {
                        val lastMessage = callHistory.lastOrNull()
                        if (lastMessage != null) {
                            GlassmorphicSurface(
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = Color.White.copy(alpha = 0.05f),
                                edgeColor = Color.White.copy(alpha = 0.1f),
                                elevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (lastMessage.role == "user") "你: ${lastMessage.content}" else lastMessage.content,
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    // Show emotion if available
                                    if (lastMessage.emotion != null && lastMessage.emotion != "中性") {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "情感: ${lastMessage.emotion}",
                                            color = Color.White.copy(alpha = 0.4f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Error message
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFE53935),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // Bottom controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 40.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassmorphicSurface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            backgroundColor = if (isMuted) Color(0xFFE53935).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.15f),
                            edgeColor = Color.White.copy(alpha = 0.1f),
                            elevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.clickable { viewModel.toggleMute() }) {
                                Icon(
                                    if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = "静音",
                                    tint = if (isMuted) Color(0xFFE53935) else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("静音", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }

                    // Main mic button (call action)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val buttonColor = when (callState) {
                            VoiceCallViewModel.CallState.IDLE -> Color(0xFF4A90E2)
                            VoiceCallViewModel.CallState.LISTENING -> Color(0xFFE53935)
                            VoiceCallViewModel.CallState.PROCESSING -> Color(0xFF9C27B0)
                            VoiceCallViewModel.CallState.THINKING -> Color(0xFFFFB300)
                            VoiceCallViewModel.CallState.SPEAKING -> Color(0xFF4CAF50)
                        }

                        val buttonScale by animateFloatAsState(
                            targetValue = if (callState == VoiceCallViewModel.CallState.LISTENING) pulseScale * 0.95f else 1f,
                            animationSpec = spring(dampingRatio = 0.6f),
                            label = "buttonScale"
                        )

                        Box(contentAlignment = Alignment.Center) {
                            if (callState != VoiceCallViewModel.CallState.IDLE) {
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(buttonColor.copy(alpha = pulseAlpha * 0.5f))
                                )
                            }

                            GlassmorphicSurface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .scale(buttonScale),
                                shape = CircleShape,
                                backgroundColor = buttonColor,
                                edgeColor = Color.White.copy(alpha = 0.2f),
                                elevation = 4.dp
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.clickable {
                                        when (callState) {
                                            VoiceCallViewModel.CallState.IDLE -> {
                                                viewModel.startCall()
                                            }
                                            else -> {
                                                viewModel.endCall()
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        when (callState) {
                                            VoiceCallViewModel.CallState.IDLE -> Icons.Default.Phone
                                            else -> Icons.Default.CallEnd
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            when (callState) {
                                VoiceCallViewModel.CallState.IDLE -> "开始通话"
                                else -> "结束通话"
                            },
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }

                    // Speaker button
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassmorphicSurface(
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape,
                            backgroundColor = Color.White.copy(alpha = 0.15f),
                            edgeColor = Color.White.copy(alpha = 0.1f),
                            elevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Speaker,
                                    contentDescription = "扬声器",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("扬声器", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
