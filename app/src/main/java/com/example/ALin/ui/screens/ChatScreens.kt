package com.example.ALin.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController // 引入键盘控制器
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ALin.R
import com.example.ALin.data.db.ChatMessageEntity
import com.example.ALin.ui.components.ChatCompactTopBar
import com.example.ALin.ui.components.DefaultGlassBlur
import com.example.ALin.ui.components.GlassmorphicSurface
import com.example.ALin.ui.components.glassCardColor
import com.example.ALin.ui.components.ParallaxChatBackground
import com.example.ALin.ui.components.rememberSmoothedParallax
import com.example.ALin.ui.components.GiftShopDialog
import com.example.ALin.ui.theme.LocalThemeColors
import com.example.ALin.ui.viewmodels.ChatViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.utils.ImageUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

private val stickerRegex = Regex("<sticker:(.*?)>")
private val envAwarenessRegex = Regex("【系统环境感知：.*?】\\n?")
private val codeBlockRegex = "```([\\s\\S]*?)```".toRegex()
private val tagRegex = "\\[(.*?)\\]".toRegex()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    mainViewModel: MainViewModel,
    userViewModel: com.example.ALin.ui.viewmodels.UserViewModel,
    characterId: Long,
    isHomeScreen: Boolean = false,
    onMenuClick: () -> Unit = {},
    onBack: () -> Unit,
    onNavigateToFavorites: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    LaunchedEffect(characterId) {
        viewModel.setCharacter(characterId)
    }

    val character by viewModel.currentCharacter.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
    val streamingText by viewModel.streamingText.collectAsState()
    val activeScenarioProgress by viewModel.activeScenarioProgress.collectAsState()
    val scenarioBarState by viewModel.scenarioBarState.collectAsState()
    val isVip = true

    val listState = rememberLazyListState()
    var showTools by remember { mutableStateOf(false) }
    var showChatInfo by remember { mutableStateOf(false) }
    var showGiftShop by remember { mutableStateOf(false) }
    var showMemoryGallery by remember { mutableStateOf(false) }
    var showVoiceCallOverlay by remember { mutableStateOf(false) }

    // 【新增】：悬浮窗拖动偏移量
    var scenarioOffset by remember { mutableStateOf(Offset.Zero) }
    var fabOffset by remember { mutableStateOf(Offset.Zero) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    val globalBgPath = mainViewModel.chatBackgroundPath.value
    val globalOpacity = mainViewModel.chatBackgroundOpacity.value
    val userAvatarPath = mainViewModel.userAvatarPath.value
    val bubbleStyle by mainViewModel.bubbleStyle
    val enableParticles by mainViewModel.enableParticles
    val particleDensity by mainViewModel.particleDensity

    // 导出聊天记录
    val exportedText by viewModel.exportedText.collectAsState()
    val appMode by mainViewModel.appMode
    val context = LocalContext.current
    LaunchedEffect(exportedText) {
        exportedText?.let { text ->
            if (text.isNotBlank()) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, text)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(intent, "导出聊天记录"))
                viewModel.clearExportedText()
            }
        }
    }

    // 图片选择器
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            val localPath = ImageUtils.saveImageToInternalStorage(context, it)
            if (localPath != null) viewModel.sendImage(localPath)
        }
    }

    // 【新增】：键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current

    val infiniteTransition = rememberInfiniteTransition(label = "streamer")
    val streamerOffsetState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "offset"
    )

    LaunchedEffect(messages.size, streamingText) {
        if ((messages.isNotEmpty() || streamingText.isNotBlank()) && !isSearching) {
            listState.animateScrollToItem(if (isStreaming) messages.size else messages.size - 1)
        }
    }

    val imeState = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeState) {
        if (imeState > 0 && messages.isNotEmpty() && !isSearching) {
            // 等待键盘动画完成后再滚动，避免键盘弹起过程中频繁触发滚动
            kotlinx.coroutines.delay(300)
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 【核心交互优化】：当用户主动滑动聊天列表时（非键盘弹出导致），才自动隐藏工具栏
    // 使用 debounce 避免键盘弹出时的布局变化被误判为滚动
    val isUserScrolling = listState.isScrollInProgress
    LaunchedEffect(isUserScrolling) {
        if (isUserScrolling) {
            // 延迟一小段时间确认是真正的用户滚动，而非键盘弹出导致的布局重排
            kotlinx.coroutines.delay(100)
            if (listState.isScrollInProgress) {
                showTools = false
                keyboardController?.hide()
            }
        }
    }

    val sensorX by mainViewModel.sensorX
    val sensorY by mainViewModel.sensorY
    val parallaxEnabled by mainViewModel.parallaxEnabled
    val parallax = rememberSmoothedParallax(sensorX, sensorY, enabled = parallaxEnabled)
    val glassBlur = DefaultGlassBlur

    character?.let { safeCharacter ->
        if (showChatInfo) {
            ChatInfoDialog(
                character = safeCharacter,
                onDismiss = { showChatInfo = false },
                onClearHistory = { viewModel.clearMessages(characterId); showChatInfo = false },
                onUpdateSettings = { limit, longContext, bgUrl, opacity, muted -> viewModel.updateCharacterSettings(limit, longContext, bgUrl, opacity, muted) },
                onUpdateCoreMemory = { memory -> viewModel.updateCharacterSettings(safeCharacter.contextLimit, safeCharacter.enableLongContext, safeCharacter.chatBackgroundUrl, safeCharacter.chatBackgroundOpacity, safeCharacter.isMuted, memory) },
                onSummarizeCoreMemory = { viewModel.summarizeCoreMemory() },
                isSummarizing = viewModel.isSummarizing.collectAsState().value,
                onSearchOpen = { showChatInfo = false; isSearching = true },
                onUpdateVoiceStyle = { style -> viewModel.updateCharacterVoiceStyle(characterId, style) },
                isVip = isVip,
                onToggleVoiceReply = { enabled -> viewModel.updateCharacterSettings(safeCharacter.contextLimit, safeCharacter.enableLongContext, safeCharacter.chatBackgroundUrl, safeCharacter.chatBackgroundOpacity, safeCharacter.isMuted, null, enabled) },
                onToggleVoiceOnlyMode = { enabled -> viewModel.updateCharacterSettings(safeCharacter.contextLimit, safeCharacter.enableLongContext, safeCharacter.chatBackgroundUrl, safeCharacter.chatBackgroundOpacity, safeCharacter.isMuted, null, null, enabled) },
                onExportChat = { viewModel.exportChat() },
                onToggleTimestamp = { enabled -> viewModel.updateCharacterSettings(safeCharacter.contextLimit, safeCharacter.enableLongContext, safeCharacter.chatBackgroundUrl, safeCharacter.chatBackgroundOpacity, safeCharacter.isMuted, null, null, enabled) },
                onToggleMultiBubble = { enabled -> viewModel.updateCharacterSettings(safeCharacter.contextLimit, safeCharacter.enableLongContext, safeCharacter.chatBackgroundUrl, safeCharacter.chatBackgroundOpacity, safeCharacter.isMuted, null, null, null, enabled) },
                onPinMilestone = {
                    viewModel.pinMilestone(
                        "与 ${safeCharacter.name} 的纪念日",
                        safeCharacter.coreMemory.take(100).ifBlank { "在聊天中留下的珍贵瞬间" }
                    )
                },
                onNavigateToFavorites = { showChatInfo = false; onNavigateToFavorites() }
            )
        }
    }

    val filteredMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) {
            messages
        } else {
            messages.filter { msg ->
                val processedContent = msg.content.replace("\\n", "\n").replace(envAwarenessRegex, "")
                val isSystem = msg.role == "system" || (processedContent.startsWith("【系统提示】") && processedContent.contains("拍了拍"))
                if (isSystem) return@filter true
                processedContent.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (isSearching) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFF2F3F7).copy(alpha = 0.9f),
                    tonalElevation = 4.dp
                ) {
                    Column {
                        Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                        SearchTopBar(query = searchQuery, onQueryChange = { searchQuery = it }, onClose = { isSearching = false; searchQuery = "" })
                    }
                }
            } else {
                val title = if (isHomeScreen) (character?.name ?: stringResource(R.string.title_home)) else (character?.name ?: "")
                ChatCompactTopBar(
                    title = title,
                    onMenuClick = {
                        showTools = false
                        keyboardController?.hide()
                        if (isHomeScreen) onMenuClick() else onBack()
                    },
                    onMoreClick = { showChatInfo = true },
                    showMenu = isHomeScreen,
                    character = character,
                    appMode = appMode,
                    isLoading = isLoading
                )
            }
        },
        bottomBar = {
            if (!isSearching) {
                val quotedMsg by viewModel.quotedMessage.collectAsState()
                // 应用全局毛玻璃效果
                GlassmorphicSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(), // 移出到此处，确保模糊覆盖整个底部
                    blurRadius = glassBlur,
                    backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    edgeColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    elevation = 0.dp // 底部栏通常不需要沉重阴影
                ) {
                    ChatInput(
                        onSendMessage = { viewModel.sendQuotedMessage(it) },
                        isLoading = isLoading,
                        showTools = showTools,
                        onToggleTools = { showTools = !showTools; if (showTools) { keyboardController?.hide() } },
                        onVoiceCall = { showVoiceCallOverlay = true },
                        quotedMessage = quotedMsg,
                        onCancelQuote = { viewModel.setQuoteMessage(null) },
                        onImagePick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onSendGift = { showGiftShop = true },
                        onOpenMemory = { showMemoryGallery = true },
                        onOpenCompanionHub = { onNavigate("companion_together") }
                    )
                }
            }
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {
                    showTools = false
                    keyboardController?.hide()
                }
        ) {
            val bgUrl = character?.chatBackgroundUrl ?: globalBgPath
            val bgOpacity = if (character?.chatBackgroundUrl != null) character?.chatBackgroundOpacity ?: 1f else globalOpacity
            val bgModel = remember(bgUrl) {
                bgUrl?.let { if (it.startsWith("/")) File(it) else it }
            }
            ParallaxChatBackground(
                backgroundModel = bgModel,
                opacity = bgOpacity,
                parallax = parallax
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.15f),
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
            if (enableParticles) {
                ParticleEffectCanvas(
                    modifier = Modifier.fillMaxSize(),
                    particleCount = mainViewModel.getParticleCount()
                )
            }

            // 引用回复栏
            val quotedMsg by viewModel.quotedMessage.collectAsState()

            // 计算悬浮窗占用高度：让 LazyColumn 底部留出空间避免被遮挡
            // 三态：展开/折叠/隐藏。隐藏态只占一个 FAB 按钮的高度
            val scenarioBarReservedHeight = activeScenarioProgress?.let { _ ->
                when (scenarioBarState) {
                    com.example.ALin.ui.viewmodels.ScenarioBarState.EXPANDED -> 150.dp
                    com.example.ALin.ui.viewmodels.ScenarioBarState.COLLAPSED -> 36.dp
                    com.example.ALin.ui.viewmodels.ScenarioBarState.HIDDEN -> 56.dp
                }
            } ?: 0.dp

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    bottom = 16.dp + scenarioBarReservedHeight,
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp
                )
            ) {
                itemsIndexed(
                    items = filteredMessages,
                    key = { _, msg -> msg.id }
                ) { index, message ->
                    val prevMessage = filteredMessages.getOrNull(index - 1)

                    fun isSystemMsg(msg: ChatMessageEntity?): Boolean {
                        if (msg == null) return false
                        val content = msg.content.replace("\\n", "\n").replace(envAwarenessRegex, "")
                        return msg.role == "system" || (content.startsWith("【系统提示】") && content.contains("拍了拍"))
                    }

                    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                    Column(modifier = Modifier.animateItem()) {
                        // 时间分组：间隔>5分钟插入时间分隔条
                        val showTimeDivider = prevMessage == null ||
                            (message.timestamp - prevMessage.timestamp > 5 * 60 * 1000)
                        if (showTimeDivider) {
                            val cal = java.util.Calendar.getInstance().apply { timeInMillis = message.timestamp }
                            val now = java.util.Calendar.getInstance()
                            val timeText = when {
                                cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
                                cal.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) -> {
                                    val h = String.format(java.util.Locale.getDefault(), "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                                    "今天 $h"
                                }
                                cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
                                cal.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR) - 1 -> {
                                    val h = String.format(java.util.Locale.getDefault(), "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                                    "昨天 $h"
                                }
                                else -> String.format(java.util.Locale.getDefault(), "%d/%d/%d %02d:%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH)+1, cal.get(java.util.Calendar.DAY_OF_MONTH), cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                            }
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    timeText, 
                                    fontSize = 11.sp, 
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val isFirstInGroup = prevMessage == null || prevMessage.role != message.role || isSystemMsg(prevMessage)

                        MessageBubble(
                            message = message,
                            avatarUrl = character?.avatarUrl,
                            userAvatarPath = userAvatarPath,
                            bubbleStyle = bubbleStyle,
                            streamerOffsetState = streamerOffsetState,
                            isFirstInGroup = isFirstInGroup,
                            showTimestamp = character?.showTimestamp == true,
                            onAvatarDoubleClick = { isUserAvatar ->
                                val prompt = if (isUserAvatar) "你拍了拍自己" else "你拍了拍${character?.name}"
                                viewModel.sendMessage("【系统提示】：$prompt", appMode = appMode)
                            },
                            onQuoteReply = { msg -> viewModel.setQuoteMessage(msg) },
                            onDeleteMessage = { msg -> viewModel.deleteMessage(msg) },
                            onToggleFavorite = { msg -> viewModel.toggleFavorite(msg) },
                            onPinMessage = { msg -> viewModel.pinMessage(msg) },
                            onUnpinMessage = { msg -> viewModel.unpinMessage(msg) },
                            autoPlay = false // 去除语音自动播放：始终设为 false
                        )
                    }
                }

                // 对方正在输入 / AI 打字机效果
                if (isLoading && streamingText.isBlank()) {
                    // 阶段一：准备中 → 显示"对方正在输入"
                    item(key = "typing_indicator") {
                        TypingIndicator(characterName = character?.name ?: "TA")
                    }
                } else if (isLoading && streamingText.isNotBlank()) {
                    // 阶段二：流式输出 → 打字机气泡
                    item(key = "streaming_bubble") {
                        StreamingTypewriterBubble(
                            text = streamingText,
                            avatarUrl = character?.avatarUrl,
                            bubbleStyle = bubbleStyle
                        )
                    }
                }
            }

            // 剧本悬浮窗：浮在 BottomBar 之上、LazyColumn 之下
            activeScenarioProgress?.let { progress ->
                val scenarioDef = com.example.ALin.data.CompanionScenarios.findById(progress.scenarioId)
                if (scenarioDef != null) {
                    val isHidden = scenarioBarState == com.example.ALin.ui.viewmodels.ScenarioBarState.HIDDEN
                    
                    if (isHidden) {
                        ScenarioHiddenFAB(
                            scenario = scenarioDef,
                            progress = progress,
                            onShow = { viewModel.showScenarioBar() },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset { IntOffset(fabOffset.x.roundToInt(), fabOffset.y.roundToInt()) }
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var totalDrag = Offset.Zero
                                            val slop = viewConfiguration.touchSlop
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (change.changedToUp()) break
                                                val delta = change.positionChange()
                                                totalDrag += delta
                                                if (totalDrag.getDistance() > slop) {
                                                    change.consume()
                                                    fabOffset += delta
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(
                                    end = 16.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                                )
                        )
                    } else {
                        ScenarioFloatingActionBar(
                            scenario = scenarioDef,
                            progress = progress,
                            collapsed = scenarioBarState == com.example.ALin.ui.viewmodels.ScenarioBarState.COLLAPSED,
                            onToggleCollapsed = { viewModel.toggleScenarioBarCollapsed() },
                            onHide = { viewModel.hideScenarioBar() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset { IntOffset(scenarioOffset.x.roundToInt(), scenarioOffset.y.roundToInt()) }
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var totalDrag = Offset.Zero
                                            val slop = viewConfiguration.touchSlop
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (change.changedToUp()) break
                                                val delta = change.positionChange()
                                                totalDrag += delta
                                                if (totalDrag.getDistance() > slop) {
                                                    change.consume()
                                                    scenarioOffset += delta
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 8.dp
                                ),
                            onAdvance = { viewModel.advanceScenario(progress.scenarioId) },
                            onSelectChoice = { choice -> viewModel.selectScenarioChoice(progress.scenarioId, choice) },
                            onCustomReply = { customText -> viewModel.sendCustomScenarioReply(progress.scenarioId, customText) },
                            onOpenScripts = { /* 跳转由调用方注入 */ },
                            isProcessing = isLoading || isStreaming
                        )
                    }
                }
            }

        // Floating voice call overlay
        if (showVoiceCallOverlay) {
            character?.let { safeCharacter ->
                VoiceCallFloatingOverlay(
                    character = safeCharacter,
                    onClose = { showVoiceCallOverlay = false },
                    repository = (LocalContext.current.applicationContext as com.example.ALin.AlinApplication).repository
                )
            }
        }
        if (showGiftShop) {
            val currentChar = character
            if (currentChar != null) {
                GiftShopDialog(
                    characterName = currentChar.name,
                    onDismiss = { showGiftShop = false },
                    onSendGift = { gift ->
                        if (!isLoading) {
                            userViewModel.sendGift(currentChar.id, gift.name, gift.price, gift.affinity)
                            showGiftShop = false
                        }
                    }
                )
            }
        }

        if (showMemoryGallery) {
            MemoryGalleryDialog(
                viewModel = viewModel,
                onDismiss = { showMemoryGallery = false }
            )
        }
    }
}
}

@Composable
fun VoiceCallFloatingOverlay(
    character: com.example.ALin.data.db.CharacterEntity,
    onClose: () -> Unit,
    repository: com.example.ALin.data.AlinRepository
) {
    val context = LocalContext.current
    var callState by remember { mutableIntStateOf(0) }
    var subtitle by remember { mutableStateOf("") }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
            mediaPlayer?.release()
            speechRecognizer = null
            mediaPlayer = null
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return
        val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            speechRecognizer = it
            it.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { callState = 1; subtitle = "聆听中..." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    if (callState == 1) scope.launch { kotlinx.coroutines.delay(500); startListening() }
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        callState = 2; subtitle = "思考中..."
                        scope.launch { repository.sendMessage(character.id, text) }
                    } else if (callState == 1) {
                        scope.launch { kotlinx.coroutines.delay(300); startListening() }
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    if (text.isNotBlank()) subtitle = text
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.CHINESE.toString())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.startListening(intent)
    }

    fun speakAndResume(text: String) {
        scope.launch {
            val file = repository.generateSpeechSmart(text)
            if (file != null && file.exists()) {
                try {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        prepare(); start()
                        setOnCompletionListener {
                            it.release(); file.delete()
                            callState = 1; subtitle = ""
                            startListening()
                        }
                    }
                } catch (_: Exception) { file.delete(); callState = 1; subtitle = ""; startListening() }
            } else {
                callState = 1; subtitle = ""
                startListening()
            }
        }
    }

    LaunchedEffect(callState) {
        if (callState == 2) {
            var attempts = 0
            while (attempts < 60) {
                kotlinx.coroutines.delay(500)
                val messages = repository.getMessages(character.id).first()
                val last = messages.lastOrNull { it.role == "assistant" }
                if (last != null && last.content.isNotBlank()) {
                    callState = 3; subtitle = last.content
                    speakAndResume(last.content)
                    break
                }
                attempts++
            }
            if (attempts >= 60) { callState = 1; subtitle = ""; startListening() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.8f))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(100.dp),
                shape = CircleShape,
                color = Color(0xFF2A2A4A),
                shadowElevation = 12.dp
            ) {
                if (character.avatarUrl != null) {
                    val avModel = remember(character.avatarUrl) {
                        val url = character.avatarUrl
                        if (url != null && url.startsWith("/")) java.io.File(url) else url
                    }
                    AsyncImage(model = avModel, contentDescription = null, modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Box(contentAlignment = Alignment.Center) { Text(character.name.take(1), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(character.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            val statusColor = when (callState) {
                1 -> MaterialTheme.colorScheme.primary; 2 -> Color(0xFFFFB300); 3 -> Color(0xFF4CAF50)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            }
            Text(subtitle.ifBlank { "准备就绪" }, color = statusColor, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(56.dp), shape = CircleShape, color = Color(0xFFE53935), shadowElevation = 8.dp) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.clickable {
                        speechRecognizer?.stopListening(); mediaPlayer?.release(); mediaPlayer = null
                        speechRecognizer?.destroy(); speechRecognizer = null; onClose()
                    }) { Icon(Icons.Default.CallEnd, "挂断", tint = Color.White, modifier = Modifier.size(28.dp)) }
                }
                Surface(modifier = Modifier.size(72.dp), shape = CircleShape, color = if (callState == 0) Color(0xFF4A90E2) else Color(0xFFFFB300), shadowElevation = 8.dp) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.clickable {
                        when (callState) {
                            0 -> { callState = 1; startListening() }
                            1 -> { speechRecognizer?.stopListening(); callState = 0; subtitle = "" }
                        }
                    }) {
                        Icon(if (callState == 0) Icons.Default.Phone else Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }
}

class Particle {
    var x = 0f; var y = 0f; var radius = (2..6).random().toFloat(); var alpha = Math.random().toFloat() * 0.6f + 0.1f; var speed = Math.random().toFloat() * 1.5f + 0.5f; var colorType = (0..2).random(); private var initialized = false
    fun update(width: Float, height: Float) {
        if (!initialized) { x = Math.random().toFloat() * width; y = Math.random().toFloat() * height; initialized = true }
        y -= speed
        // Add a slight horizontal drift
        x += (Math.random().toFloat() - 0.5f) * 0.5f
        if (y < -10f) { y = height + 10f; x = Math.random().toFloat() * width; alpha = Math.random().toFloat() * 0.6f + 0.1f }
    }
}

@Composable
fun ParticleEffectCanvas(modifier: Modifier = Modifier, particleCount: Int = 50) {
    val context = LocalContext.current
    val repository = remember { (context.applicationContext as com.example.ALin.AlinApplication).repository }
    val hasPledgeStar = repository.hasPledgeStar()

    val themeColors = LocalThemeColors.current
    val particles = remember(particleCount) { List(particleCount) { Particle() } }
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "tick"
    )

    // Breathing effect for alpha
    val breathingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathing"
    )

    Canvas(modifier = modifier) {
        tick.hashCode()
        particles.forEach { p ->
            p.update(size.width, size.height)
            val baseColor = when(p.colorType) {
                1 -> themeColors.particleColor
                2 -> themeColors.bubbleGradientEnd
                else -> themeColors.bubbleGradientStart
            }
            drawCircle(
                color = baseColor.copy(alpha = p.alpha * breathingAlpha),
                radius = p.radius,
                center = Offset(p.x, p.y)
            )
        }
        
        // Draw the pledge star if it exists
        if (hasPledgeStar) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF176), Color.Transparent),
                    center = Offset(size.width * 0.8f, 150f),
                    radius = 80f
                ),
                radius = 80f,
                center = Offset(size.width * 0.8f, 150f)
            )
            drawCircle(
                color = Color.White.copy(alpha = breathingAlpha),
                radius = 4f,
                center = Offset(size.width * 0.8f, 150f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val keyboardController = LocalSoftwareKeyboardController.current
    TopAppBar(
        modifier = Modifier.fillMaxWidth(),
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { TextField(value = query, onValueChange = onQueryChange, placeholder = { Text("搜索聊天记录...") }, modifier = Modifier.fillMaxWidth(), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent), singleLine = true) },
        navigationIcon = { IconButton(onClick = { keyboardController?.hide(); onClose() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "取消搜索") } },
        actions = { if (query.isNotBlank()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Clear, contentDescription = "清除") } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
    )
}

/* =====================================================================
 * AI 正在输入 / 打字机气泡
 * ===================================================================== */

/**
 * "对方正在输入" 提示气泡
 *  - 显示在 AI 头像位置旁
 *  - 三个跳动点带 staggered 动画
 *  - 旁边带 "对方正在输入..." 文字提示
 */
@Composable
fun TypingIndicator(characterName: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 占位头像（用首字母圆）
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = characterName.firstOrNull()?.toString() ?: "·",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        // 浅色气泡 + 三个跳动点 + 文字
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BouncingDots()
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "对方正在输入",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 三个错相位跳动的圆点 */
@Composable
private fun BouncingDots() {
    val infinite = rememberInfiniteTransition(label = "dots")
    val dotSize = 6.dp
    val gap = 4.dp
    Row(verticalAlignment = Alignment.CenterVertically) {
        listOf(0, 120, 240).forEachIndexed { i, delayMs ->
            val ty by infinite.animateFloat(
                initialValue = 0f,
                targetValue = -4f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = 720
                        0f at 0
                        -4f at 180
                        0f at 360
                        0f at 720
                    },
                    repeatMode = RepeatMode.Restart
                ),
                label = "dot_$i"
            )
            // 通过 delayMs 实现错相位：把 initial 延迟
            val alpha by infinite.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = 900
                        0.35f at 0
                        1f at 180 + delayMs
                        0.35f at 420 + delayMs
                        0.35f at 900
                    },
                    repeatMode = RepeatMode.Restart
                ),
                label = "dot_alpha_$i"
            )
            Box(
                modifier = Modifier
                    .padding(end = if (i < 2) gap else 0.dp)
                    .size(dotSize)
                    .graphicsLayer { translationY = ty }
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

/**
 * 流式 AI 输出的打字机气泡
 *  - 逐字追加显示 streamingText
 *  - 末尾带闪烁光标
 *  - 头像 + 玻璃质感气泡
 */
@Composable
fun StreamingTypewriterBubble(
    text: String,
    avatarUrl: String?,
    bubbleStyle: Int
) {
    var displayedLength by remember(text) { mutableIntStateOf(0) }
    LaunchedEffect(text) {
        // 每次 text 变化（不仅是变长）都重新追赶
        while (displayedLength < text.length) {
            // 一次最多追 2 个字符，但保持 ~22ms 节奏，避免一长串字看起来太突兀
            val remaining = text.length - displayedLength
            val step = when {
                remaining > 30 -> 3
                remaining > 10 -> 2
                else -> 1
            }
            kotlinx.coroutines.delay(22L)
            displayedLength = (displayedLength + step).coerceAtMost(text.length)
        }
    }
    // 流结束：清零以便下次从头打字
    val isActive = text.isNotEmpty() && displayedLength < text.length
    if (!isActive && displayedLength == text.length) {
        // 文本稳定显示完整 → 重置以备下次（实际依赖外层 key 重建）
    }
    val displayedText = text.take(displayedLength)
    val caretVisible by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes { durationMillis = 900; 1f at 0; 1f at 500; 0f at 500; 0f at 900 },
            repeatMode = RepeatMode.Restart
        ),
        label = "caret_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 头像
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            val model = remember(avatarUrl) {
                if (avatarUrl?.startsWith("/") == true) java.io.File(avatarUrl) else avatarUrl
            }
            coil.compose.AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        // 气泡
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = glassCardColor(),
            tonalElevation = 0.dp,
            modifier = Modifier
                .weight(1f, fill = false)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                MarkdownMessage(
                    content = displayedText,
                    bubbleStyle = bubbleStyle,
                    isUser = false
                )
                // 闪烁光标
                if (displayedLength < text.length || text.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(width = 8.dp, height = 14.dp)
                            .alpha(caretVisible)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun MarkdownMessage(
    content: String,
    bubbleStyle: Int,
    isUser: Boolean,
    modifier: Modifier = Modifier
) {
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val parts = remember(content) {
        val matches = codeBlockRegex.findAll(content).toList()
        if (matches.isEmpty()) return@remember listOf(content to false)
        
        val result = mutableListOf<Pair<String, Boolean>>()
        var lastIndex = 0
        matches.forEach { match ->
            if (match.range.first > lastIndex) {
                result.add(content.substring(lastIndex, match.range.first) to false)
            }
            result.add(match.groupValues[1] to true)
            lastIndex = match.range.last + 1
        }
        if (lastIndex < content.length) {
            result.add(content.substring(lastIndex) to false)
        }
        result
    }

    Column(modifier = modifier) {
        parts.forEach { (text, isCode) ->
            if (isCode) {
                Surface(
                    color = Color(0xFF1E1E1E),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Code", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { 
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(text.trim()))
                            }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.ContentCopy, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = text.trim(),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        )
                    }
                }
            } else {
                if (text.isNotBlank()) {
                    val textColor = if (isUser && bubbleStyle > 0) {
                        when (bubbleStyle) {
                            3 -> Color(0xFFFFD700)
                            2, 4 -> Color.White
                            else -> Color.DarkGray
                        }
                    } else if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    RichTextBlock(text.trim(), textColor)
                }
            }
        }
    }
}

@Composable
private fun RichTextBlock(text: String, textColor: Color) {
    val lines = text.split("\n")
    Column {
        lines.forEachIndexed { index, line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("### ")),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = if (index > 0) 8.dp else 0.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("## ")),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = if (index > 0) 8.dp else 0.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("# ")),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = if (index > 0) 8.dp else 0.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("> ") -> {
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .background(textColor.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = parseInlineMarkdown(trimmed.removePrefix("> ")),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp, lineHeight = 22.sp,
                                fontStyle = FontStyle.Italic
                            ),
                            color = textColor.copy(alpha = 0.8f)
                        )
                    }
                }
                trimmed.matches(Regex("^[+*-]\\s+.*")) -> {
                    val itemText = trimmed.replaceFirst(Regex("^[+*-]\\s+"), "")
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        Text("•  ", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp), color = textColor)
                        Text(
                            text = parseInlineMarkdown(itemText),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 22.sp),
                            color = textColor
                        )
                    }
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val numMatch = Regex("^(\\d+)\\.\\s+(.*)").find(trimmed)
                    if (numMatch != null) {
                        Row(modifier = Modifier.padding(vertical = 1.dp)) {
                            Text(
                                "${numMatch.groupValues[1]}.  ",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                                color = textColor
                            )
                            Text(
                                text = parseInlineMarkdown(numMatch.groupValues[2]),
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 22.sp),
                                color = textColor
                            )
                        }
                    }
                }
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        thickness = 0.5.dp,
                        color = textColor.copy(alpha = 0.2f)
                    )
                }
                trimmed.isNotBlank() -> {
                    Text(
                        text = parseInlineMarkdown(trimmed),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 22.sp),
                        color = textColor
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(text: String): AnnotatedString {
    val builder = AnnotatedString.Builder()
    var i = 0
    while (i < text.length) {
        when {
            i + 1 < text.length && text[i] == '*' && text[i + 1] == '*' -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    builder.append(text[i]); i++
                }
            }
            i + 1 < text.length && text[i] == '~' && text[i + 1] == '~' -> {
                val end = text.indexOf("~~", i + 2)
                if (end != -1) {
                    builder.withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    builder.append(text[i]); i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    builder.withStyle(SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        background = Color(0x20808080)
                    )) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            text[i] == '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end != -1 && end > i + 1) {
                    builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            text[i] == '_' && (i == 0 || text[i - 1] == ' ' || text[i - 1] == '\n') -> {
                val end = text.indexOf('_', i + 1)
                if (end != -1 && end > i + 1) {
                    builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    builder.append(text[i]); i++
                }
            }
            else -> {
                builder.append(text[i]); i++
            }
        }
    }
    return builder.toAnnotatedString()
}

@Composable
fun TypewriterText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color = Color.Unspecified,
    enabled: Boolean = true
) {
    if (!enabled) {
        Text(text = text, style = style, color = color)
        return
    }

    var displayedText by remember(text) { mutableStateOf("") }
    
    LaunchedEffect(text) {
        displayedText = ""
        text.forEach { char ->
            displayedText += char
            kotlinx.coroutines.delay(15) // Adjust speed as needed
        }
    }

    Text(text = displayedText, style = style, color = color)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageBubble(
    message: ChatMessageEntity,
    avatarUrl: String?,
    userAvatarPath: String?,
    bubbleStyle: Int,
    streamerOffsetState: State<Float>,
    isFirstInGroup: Boolean,
    showTimestamp: Boolean = false,
    onAvatarDoubleClick: (Boolean) -> Unit,
    onQuoteReply: (ChatMessageEntity) -> Unit = {},
    onDeleteMessage: (ChatMessageEntity) -> Unit = {},
    onToggleFavorite: (ChatMessageEntity) -> Unit = {},
    onPinMessage: (ChatMessageEntity) -> Unit = {},
    onUnpinMessage: (ChatMessageEntity) -> Unit = {},
    autoPlay: Boolean = false
) {
    var isVisible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "bubble_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (isVisible) 0f else 30f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "bubble_offset"
    )
    
    LaunchedEffect(Unit) { isVisible = true }
    
    Box(
        modifier = Modifier
            .alpha(alpha)
            .offset(y = offsetY.dp)
    ) {
    val processedContent = remember(message.content) { message.content.replace("\\n", "\n").replace(envAwarenessRegex, "") }
    var showActionSheet by remember { mutableStateOf(false) }
    var showQuoteTooltip by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val repository = remember { (context.applicationContext as com.example.ALin.AlinApplication).repository }
    val isUser = message.role == "user"
    val scope = rememberCoroutineScope()

    // 自动播放逻辑
    var isPlaying by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    
    DisposableEffect(Unit) {
        onDispose { player?.release(); player = null }
    }

    if (autoPlay && !isUser && message.audioUrl != null) {
        LaunchedEffect(message.id) {
            try {
                val ttsProvider = repository.getActiveTtsProvider()
                val volume = ttsProvider?.volume?.toFloat() ?: 1.0f

                player?.release()
                player = MediaPlayer().apply {
                    setDataSource(message.audioUrl)
                    setVolume(volume, volume)
                    prepare(); start()
                    setOnCompletionListener { it.release(); player = null; isPlaying = false }
                }
                isPlaying = true
            } catch (_: Exception) { isPlaying = false }
        }
    }

    // 长按操作面板
    if (showActionSheet) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        LaunchedEffect(Unit) { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) }
        val context = androidx.compose.ui.platform.LocalContext.current

        ModalBottomSheet(
            onDismissRequest = { showActionSheet = false },
            containerColor = glassCardColor(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp).padding(horizontal = 16.dp)) {
                Text(
                    "消息操作",
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                
                if (processedContent.isNotBlank()) {
                    MenuItem("复制文本", Icons.Default.ContentCopy) {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("message", processedContent))
                        showActionSheet = false
                    }
                }
                MenuItem("引用回复", Icons.Default.FormatQuote) { onQuoteReply(message); showActionSheet = false }
                MenuItem(if (message.isFavorite) "取消收藏" else "收藏", if (message.isFavorite) Icons.Default.Star else Icons.Default.StarOutline) {
                    onToggleFavorite(message); showActionSheet = false
                }
                MenuItem("置顶消息", Icons.Default.PushPin) {
                    onPinMessage(message); showActionSheet = false
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                MenuItem("删除消息", Icons.Default.DeleteOutline, isRed = true) { onDeleteMessage(message); showActionSheet = false }
            }
        }
    }

    if (message.role == "system" || (processedContent.startsWith("【系统提示】") && processedContent.contains("拍了拍"))) {
        val isScenarioMsg = processedContent.contains("【情景剧本】")
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            if (isScenarioMsg) {
                // 剧本消息：带氛围色彩的胶囊标签
                val scenarioColor = when {
                    processedContent.contains("温馨") || processedContent.contains("温暖") || processedContent.contains("甜蜜") -> Color(0xFFFF8A65)
                    processedContent.contains("紧张") || processedContent.contains("危急") || processedContent.contains("恐怖") -> Color(0xFFEF5350)
                    processedContent.contains("浪漫") || processedContent.contains("心动") -> Color(0xFFEC407A)
                    processedContent.contains("悬疑") || processedContent.contains("神秘") -> Color(0xFF7E57C2)
                    processedContent.contains("奇幻") || processedContent.contains("梦幻") -> Color(0xFF42A5F5)
                    processedContent.contains("落幕") || processedContent.contains("完成") -> Color(0xFF4CAF50)
                    else -> Color(0xFF7C4DFF)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scenarioColor.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, scenarioColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = processedContent.replace("【情景剧本】", ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = scenarioColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else {
                Text(
                    text = processedContent.replace("【系统提示】：", "").replace("【系统提示】", ""),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        return
    }

    val topPadding = if (isFirstInGroup) 16.dp else 4.dp

    if (autoPlay && !isUser && message.audioUrl != null) {
        LaunchedEffect(message.id) {
            try {
                player?.release()
                player = MediaPlayer().apply {
                    setDataSource(message.audioUrl)
                    prepare(); start()
                    setOnCompletionListener { it.release(); player = null; isPlaying = false }
                }
                isPlaying = true
            } catch (_: Exception) { isPlaying = false }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = topPadding)
            .pointerInput(Unit) { detectTapGestures(onLongPress = { showActionSheet = true }) },
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier.size(36.dp).pointerInput(Unit) { detectTapGestures(onDoubleTap = { onAvatarDoubleClick(false) }) }
            ) {
                if (avatarUrl != null) {
                    val avatarModel = remember(avatarUrl) { if (avatarUrl.startsWith("/") == true) File(avatarUrl) else avatarUrl }
                    AsyncImage(
                        model = avatarModel, contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.LightGray), contentAlignment = Alignment.Center) {
                        Text("AI", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        val shape = if (isUser) {
            RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = if (isFirstInGroup) 4.dp else 16.dp, bottomEnd = 16.dp)
        } else {
            RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = if (isFirstInGroup) 4.dp else 16.dp, bottomStart = 16.dp)
        }

        val userBubbleColors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f))
        val aiBubbleColor = glassCardColor()
        val backgroundModifier = Modifier.drawBehind {
            if (isUser && bubbleStyle > 0) {
                val offset = streamerOffsetState.value
                val colors = when(bubbleStyle) {
                    1 -> listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD), Color(0xFFFF9A9E))
                    2 -> listOf(Color(0xFF8A2BE2), Color(0xFF00FFFF), Color(0xFFFF1493), Color(0xFF8A2BE2))
                    3 -> listOf(Color(0xFF2C2C2C), Color(0xFFDAA520), Color(0xFF1A1A1A), Color(0xFF2C2C2C))
                    4 -> listOf(Color(0xFFD8B4FE), Color(0xFFF0ABFC), Color(0xFFFDA4AF), Color(0xFFD8B4FE)) // 薰衣草紫
                    5 -> listOf(Color(0xFF34D399), Color(0xFF6EE7B7), Color(0xFF5EEAD4), Color(0xFF34D399)) // 极光绿
                    else -> listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD), Color(0xFFFF9A9E))
                }
                
                // Draw main gradient
                drawRect(Brush.linearGradient(colors, start = Offset(offset, offset), end = Offset(offset + 600f, offset + 600f)))
                
                // Add a subtle border glow for message bubbles
                drawRoundRect(
                    brush = Brush.linearGradient(colors.reversed(), start = Offset(offset, 0f), end = Offset(offset + 300f, 300f)),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())
                )
            } else {
                if (isUser) {
                    drawRect(Brush.linearGradient(userBubbleColors))
                } else {
                    drawRect(aiBubbleColor)
                }
            }
        }

        val stickerMatch = remember(processedContent) { stickerRegex.find(processedContent) }
        val extractedSticker = stickerMatch?.groupValues?.get(1)
        val finalStickerUrl = message.stickerUrl ?: extractedSticker
        val cleanText = remember(processedContent) { processedContent.replace(tagRegex, "").replace(stickerRegex, "").trim() }
        val isOnlySticker = finalStickerUrl != null && cleanText.isBlank()
        // 彻底优化：只要消息标记为语音模式，且有语音 URL，就判定为仅语音显示，强制不渲染 cleanText
        val isOnlyVoice = !isUser && message.isVoiceOnlyMode && message.audioUrl != null && message.imageUrl == null && finalStickerUrl == null

        if (isOnlySticker) {
            Box(modifier = Modifier.sizeIn(maxWidth = 110.dp, maxHeight = 110.dp).clip(RoundedCornerShape(8.dp))) {
                val stickerModel = remember(finalStickerUrl) { if (finalStickerUrl?.startsWith("/") == true) File(finalStickerUrl) else finalStickerUrl }
                AsyncImage(model = stickerModel, contentDescription = "表情包", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        } else {

            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .then(
                        if (isOnlyVoice) Modifier 
                        else Modifier.shadow(0.5.dp, shape).clip(shape).then(backgroundModifier)
                    )
            ) {
                Column(modifier = Modifier.padding(if (isOnlyVoice) 0.dp else 14.dp, if (isOnlyVoice) 0.dp else 10.dp)) {
                    // 引用消息预览
                    if (message.replyToContent != null && !isOnlyVoice) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.width(3.dp).height(28.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                                Spacer(Modifier.width(8.dp))
                                Text(message.replyToContent?.take(50) ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                    // 图片消息
                    if (message.imageUrl != null) {
                        Box(modifier = Modifier.sizeIn(maxWidth = 200.dp, maxHeight = 200.dp).clip(RoundedCornerShape(8.dp)).padding(bottom = if (cleanText.isNotBlank() && !isOnlyVoice) 6.dp else 0.dp)) {
                            val imgModel = remember(message.imageUrl) { val url = message.imageUrl; if (url != null && url.startsWith("/")) File(url) else url }
                            AsyncImage(model = imgModel, contentDescription = "图片", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    if (cleanText.isNotBlank() && !isOnlyVoice) {
                        val isRecentAiMsg = !isUser && (System.currentTimeMillis() - message.timestamp < 3000)
                        
                        if (isRecentAiMsg && !cleanText.contains("```")) {
                            TypewriterText(
                                text = cleanText,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            MarkdownMessage(
                                content = cleanText,
                                bubbleStyle = bubbleStyle,
                                isUser = isUser
                            )
                        }
                    }
                    if (finalStickerUrl != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.sizeIn(maxWidth = 110.dp, maxHeight = 110.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.1f))) {
                            val stickerModel = remember(finalStickerUrl) { if (finalStickerUrl?.startsWith("/") == true) File(finalStickerUrl) else finalStickerUrl }
                            AsyncImage(model = stickerModel, contentDescription = "表情包", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        }
                    }
                        // 语音回复播放按钮 (微信风格优化)
                        if (!isUser && message.audioUrl != null) {
                            if (!isOnlyVoice) Spacer(modifier = Modifier.height(6.dp))
                            // 优化：减小基础宽度，使短语音更显精练 (微信基础宽度约为 60dp)
                            val bubbleWidth = 60.dp + (cleanText.length.coerceAtMost(100) * 1.8).dp
                            
                            Row(
                                modifier = Modifier
                                    .widthIn(min = 60.dp, max = 220.dp)
                                    .width(bubbleWidth)
                                    .clip(if (isOnlyVoice) shape else RoundedCornerShape(12.dp))
                                    .background(
                                        if (isOnlyVoice) {
                                            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        } else {
                                            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        }
                                    )
                                    .then(if (isOnlyVoice) Modifier.shadow(0.5.dp, shape) else Modifier)
                                    .clickable {
                                        if (isPlaying) {
                                            player?.stop(); player?.release(); player = null
                                            isPlaying = false
                                        } else {
                                            scope.launch {
                                                try {
                                                    val ttsProvider = repository.getActiveTtsProvider()
                                                    val volume = ttsProvider?.volume?.toFloat() ?: 1.0f

                                                    player?.release()
                                                    player = MediaPlayer().apply {
                                                        setDataSource(message.audioUrl)
                                                        setVolume(volume, volume)
                                                        prepare(); start()
                                                        setOnCompletionListener { it.release(); player = null; isPlaying = false }
                                                    }
                                                    isPlaying = true
                                                } catch (_: Exception) { isPlaying = false }
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isPlaying) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    // 微信经典声波图标模拟
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                // 显示语音长度 (优先使用存储的时长，否则基于正文长度进行拟人化估算)
                                val duration = remember(message.audioDuration, cleanText) {
                                    val seconds = message.audioDuration ?: (cleanText.length * 0.35).toInt().coerceIn(1, 60)
                                    "$seconds\""
                                }
                                Text(
                                    duration,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (!isUser && message.isVoiceOnlyMode && message.audioUrl == null && message.imageUrl == null && finalStickerUrl == null) {
                            // 仅语音模式且语音未生成完成时，显示加载占位
                            Row(
                                modifier = Modifier
                                    .width(80.dp)
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            }
                        }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(4.dp))
                    .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onAvatarDoubleClick(true) }) },
                contentAlignment = Alignment.Center
            ) {
                if (userAvatarPath != null) {
                    val avatarModel = remember(userAvatarPath) { if (userAvatarPath.startsWith("/") == true) File(userAvatarPath) else userAvatarPath }
                    AsyncImage(model = avatarModel, contentDescription = "User Avatar", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.LightGray), contentAlignment = Alignment.Center) {
                        Text("我", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    // 消息时间戳
    // 微信风格：移除气泡外侧固定时间，仅保留系统时间条。
    // 如果需要保留，可以作为一个设置项。
    /*
    if (showTimestamp) {
        val isUser = message.role == "user"
        val timeText = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(message.timestamp))
        Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
            val indent = if (isUser) 0.dp else 44.dp
            Text(
                timeText,
                fontSize = 10.sp,
                color = Color.Gray.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = indent, end = if (isUser) 44.dp else 0.dp)
            )
        }
    }
    */
    }
}

@Composable
fun ChatInput(
    onSendMessage: (String) -> Unit,
    isLoading: Boolean,
    showTools: Boolean,
    onToggleTools: () -> Unit,
    onVoiceCall: () -> Unit,
    quotedMessage: ChatMessageEntity? = null,
    onCancelQuote: () -> Unit = {},
    onImagePick: () -> Unit = {},
    onSendGift: () -> Unit = {},
    onOpenMemory: () -> Unit = {},
    onOpenCompanionHub: () -> Unit = {}
) {
    var text by remember { mutableStateOf("") }
    var isVoiceMode by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent) // 设为透明以显示外部毛玻璃
            .imePadding()
    ) {
        // 引用回复预览栏
        if (quotedMessage != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.FormatQuote, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    quotedMessage.content.replace(envAwarenessRegex, "").take(40).ifBlank { "[表情包]" },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCancelQuote, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(14.dp))
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Voice mode toggle / Long press recording
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isRecording) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        else Color.Transparent
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { isVoiceMode = !isVoiceMode },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (isVoiceMode) Icons.Default.Keyboard else Icons.Default.MicNone,
                        contentDescription = null,
                        tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isVoiceMode) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isRecording = true
                                    tryAwaitRelease()
                                    isRecording = false
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isRecording) MaterialTheme.colorScheme.error.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = if (isRecording) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)) else null
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            if (isRecording) "松开发送，上滑取消" else "按住说话",
                            color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = if (isRecording) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text("输入消息...") },
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent
                    )
                )
            }

            if (text.isNotBlank()) {
                val sendScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow),
                    label = "sendScale"
                )
                IconButton(
                    onClick = { onSendMessage(text); text = "" },
                    enabled = !isLoading,
                    modifier = Modifier.scale(sendScale),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                }
            } else {
                IconButton(onClick = onToggleTools) {
                    Icon(
                        if (showTools) Icons.Default.Close else Icons.Default.AddCircleOutline,
                        contentDescription = "更多工具",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showTools,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ToolsPanel(
                onEmojiSelected = { emoji -> text += emoji },
                onVoiceCall = onVoiceCall,
                onImagePick = onImagePick,
                onSendGift = onSendGift,
                onOpenMemory = onOpenMemory,
                onOpenCompanionHub = onOpenCompanionHub
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChatInfoDialog(
    character: com.example.ALin.data.db.CharacterEntity,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit,
    onUpdateSettings: (Int, Boolean, String?, Float, Boolean) -> Unit,
    onUpdateCoreMemory: (String) -> Unit,
    onSummarizeCoreMemory: () -> Unit,
    isSummarizing: Boolean,
    onSearchOpen: () -> Unit,
    onUpdateVoiceStyle: (String) -> Unit = {},
    isVip: Boolean = false,
    onToggleVoiceReply: (Boolean) -> Unit = {},
    onToggleVoiceOnlyMode: (Boolean) -> Unit = {}, // 新增
    onExportChat: () -> Unit = {},
    onToggleTimestamp: (Boolean) -> Unit = {},
    onToggleMultiBubble: (Boolean) -> Unit = {},
    onPinMilestone: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {}
) {
    val context = LocalContext.current
    var coreMemoryText by remember(character.coreMemory) { mutableStateOf(character.coreMemory) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { try { val localPath = com.example.ALin.utils.ImageUtils.saveImageToInternalStorage(context, uri); onUpdateSettings(character.contextLimit, character.enableLongContext, localPath, character.chatBackgroundOpacity, character.isMuted) } catch (e: Exception) {} }
    }

    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("聊天信息", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val avatarModel = remember(character.avatarUrl) { if (character.avatarUrl?.startsWith("/") == true) File(character.avatarUrl) else character.avatarUrl }
                            AsyncImage(model = avatarModel, contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(character.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("核心记忆 (关键人设与重要事件)", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                        OutlinedTextField(value = coreMemoryText, onValueChange = { coreMemoryText = it; onUpdateCoreMemory(it) }, modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 200.dp), placeholder = { Text("记录重要的约定、用户的喜好、关键剧情等...", fontSize = 14.sp) }, textStyle = MaterialTheme.typography.bodyMedium, colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Transparent, focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)), shape = RoundedCornerShape(8.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onSummarizeCoreMemory, modifier = Modifier.fillMaxWidth(), enabled = !isSummarizing, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
                            if (isSummarizing) { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(modifier = Modifier.width(8.dp)); Text("正在同步上下文记忆...") } else { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("从聊天记录中自动获取核心记忆") }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onPinMilestone, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("钉为纪念日（写入心动回忆）")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("AI 交互设定", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("上下文连贯", style = MaterialTheme.typography.bodyLarge); Switch(checked = character.enableLongContext, onCheckedChange = { onUpdateSettings(character.contextLimit, it, character.chatBackgroundUrl, character.chatBackgroundOpacity, character.isMuted) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("多气泡回复", style = MaterialTheme.typography.bodyLarge)
                                Text("长回复自动切分为多个气泡", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = character.enableMultiBubble, onCheckedChange = { onToggleMultiBubble(it) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("上下文记忆上限", style = MaterialTheme.typography.bodyLarge); Text(if (character.contextLimit >= 100) "不限" else "${character.contextLimit} 条", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(value = character.contextLimit.toFloat(), onValueChange = { val newLimit = if (it >= 99f) 100 else it.toInt(); onUpdateSettings(newLimit, character.enableLongContext, character.chatBackgroundUrl, character.chatBackgroundOpacity, character.isMuted) }, valueRange = 5f..100f, steps = 19)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("个性化展示", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("设置当前聊天背景", style = MaterialTheme.typography.bodyLarge); Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (character.chatBackgroundUrl != null) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("背景透明度", style = MaterialTheme.typography.bodyLarge); Text("${(character.chatBackgroundOpacity * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = character.chatBackgroundOpacity, onValueChange = { onUpdateSettings(character.contextLimit, character.enableLongContext, character.chatBackgroundUrl, it, character.isMuted) }, valueRange = 0.1f..1f)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("AI 语音回复", modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("仅语音模式", style = MaterialTheme.typography.bodyLarge)
                                }
                                Text("隐藏 AI 文字回复，仅显示表情包与语音", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = character.enableVoiceOnlyMode,
                                onCheckedChange = { onToggleVoiceOnlyMode(it) },
                                modifier = Modifier.scale(0.8f)
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                    Text("语音回复", style = MaterialTheme.typography.bodyLarge)
                                Text("AI 回复时自动生成语音消息", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = character.enableVoiceReply,
                                onCheckedChange = { enabled ->
                                    onToggleVoiceReply(enabled)
                                },
                                modifier = Modifier.scale(0.8f),
                                enabled = true
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("显示消息时间", style = MaterialTheme.typography.bodyLarge); Switch(checked = character.showTimestamp, onCheckedChange = { onToggleTimestamp(it) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("查找聊天记录", Icons.Default.Search) { onSearchOpen() }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("收藏消息", Icons.Default.Star) { onNavigateToFavorites() }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("消息免打扰", style = MaterialTheme.typography.bodyLarge); Switch(checked = character.isMuted, onCheckedChange = { onUpdateSettings(character.contextLimit, character.enableLongContext, character.chatBackgroundUrl, character.chatBackgroundOpacity, it) }, modifier = Modifier.scale(0.8f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("导出聊天记录", Icons.Default.IosShare) { onExportChat() }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        MenuItem("清空聊天记录", Icons.Default.DeleteOutline, isRed = true) { onClearHistory() }
                    }
                    Spacer(modifier = Modifier.height(80.dp))
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@Composable
fun MenuItem(label: String, icon: ImageVector, isRed: Boolean = false, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, null, 
                tint = if (isRed) MaterialTheme.colorScheme.error 
                       else MaterialTheme.colorScheme.onSurfaceVariant, 
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                label, 
                style = MaterialTheme.typography.bodyLarge, 
                color = if (isRed) MaterialTheme.colorScheme.error 
                        else MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    }
}

@Composable
fun ToolsPanel(
    onEmojiSelected: (String) -> Unit = {},
    onVoiceCall: () -> Unit = {},
    onImagePick: () -> Unit = {},
    onSendGift: () -> Unit = {},
    onOpenMemory: () -> Unit = {},
    onOpenCompanionHub: () -> Unit = {}
) {
    var showEmojiPanel by remember { mutableStateOf(false) }

    // 最近使用的表情
    val recentEmojis = remember { mutableStateListOf("😊", "❤️", "😂", "👍", "😭", "🥰") }

    val emojis = remember {
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "☺️", "😊", "😇", "🙂", "🙃", "😉",
            "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓",
            "😎", "🥸", "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫",
            "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰",
            "😥", "😓", "🤗", "🤔", "🤭", "🤫", "🤥", "😶", "😐", "😑", "😬", "🙄", "😯", "😦", "😧",
            "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘", "🤙", "👈", "👉",
            "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "💪",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔", "💕", "💞", "💓", "💗", "💖"
        )
    }
    val gestures = remember {
        listOf(
            "😀", "😊", "😂", "🤣", "😍", "🥰", "😘", "😋", "🤗", "🤔", "😏", "😎",
            "🥺", "😢", "😭", "😤", "😡", "🤯", "😱", "😴", "🤮", "🤧", "🤠", "🥳"
        )
    }
    val hearts = remember {
        listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔", "💕", "💞",
            "💓", "💗", "💖", "💘", "💝", "💟", "♥️", "❣️", "💌", "🫶", "💏", "💑"
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=最近, 1=表情, 2=手势, 3=爱心

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))) {
        // Emoji grid
        if (showEmojiPanel) {
            // Tab 行
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("最近", "表情", "手势", "爱心").forEachIndexed { index, tab ->
                    Text(
                        tab,
                        fontSize = 12.sp,
                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { selectedTab = index }.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            val displayEmojis = when (selectedTab) {
                0 -> if (recentEmojis.isNotEmpty()) recentEmojis.toList() else emojis.take(24)
                1 -> emojis
                2 -> gestures
                3 -> hearts
                else -> emojis
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier.height(180.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayEmojis) { emoji ->
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            onEmojiSelected(emoji)
                            // 添加到最近使用（去重并保持最多16个）
                            recentEmojis.remove(emoji)
                            recentEmojis.add(0, emoji)
                            if (recentEmojis.size > 16) recentEmojis.removeRange(16, recentEmojis.size)
                        },
                        contentAlignment = Alignment.Center
                    ) { Text(text = emoji, fontSize = 22.sp) }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
        }

        // Tool grid
        val tools = listOf(
            ToolItemData(Icons.Default.SentimentSatisfiedAlt, "表情包", onClick = { showEmojiPanel = !showEmojiPanel }),
            ToolItemData(Icons.Default.Call, stringResource(R.string.tool_voice_call), onClick = onVoiceCall),
            ToolItemData(Icons.Default.CardGiftcard, "送礼", onClick = onSendGift),
            ToolItemData(Icons.Default.Image, stringResource(R.string.tool_album), onClick = onImagePick),
            ToolItemData(Icons.Default.PhotoLibrary, "记忆相册", onClick = onOpenMemory),
            ToolItemData(Icons.Default.Favorite, "陪伴中心", onClick = onOpenCompanionHub),
            ToolItemData(Icons.Default.Star, stringResource(R.string.tool_favorites)),
            ToolItemData(Icons.Default.Public, stringResource(R.string.tool_web_search)),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.height(250.dp).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(tools) { tool -> ToolItem(tool) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryGalleryDialog(viewModel: ChatViewModel, onDismiss: () -> Unit) {
    val memories by viewModel.memories.collectAsState()
    
    LaunchedEffect(Unit) {
        viewModel.fetchMemories()
    }

    Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                TopAppBar(
                    title = { Text("记忆长廊", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                
                if (memories.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                            Spacer(Modifier.height(16.dp))
                            Text("还没有记录珍贵瞬间，快去培养好感吧", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(memories) { memory ->
                            Card(
                                modifier = Modifier.aspectRatio(0.7f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box {
                                    AsyncImage(
                                        model = memory.contentUrl,
                                        contentDescription = memory.description,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.5f))
                                            .padding(4.dp)
                                    ) {
                                        Text(memory.description, color = Color.White, fontSize = 10.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class ToolItemData(val icon: ImageVector, val label: String, val onClick: () -> Unit = {})

@Composable
fun ToolItem(tool: ToolItemData) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { tool.onClick() }) {
        Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(imageVector = tool.icon, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = tool.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * 剧本悬浮窗
 * 当聊天角色有进行中的剧本时，悬浮在输入框上方，显示当前幕信息和操作按钮
 *
 * @param collapsed 是否折叠为单行最小化模式
 * @param onToggleCollapsed 切换折叠/展开
 * @param onHide 完全隐藏悬浮窗（变为悬浮小按钮）
 */
@Composable
fun ScenarioFloatingActionBar(
    scenario: com.example.ALin.data.CompanionScenario,
    progress: com.example.ALin.data.db.ScenarioProgressEntity,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    onToggleCollapsed: () -> Unit = {},
    onHide: () -> Unit = {},
    onAdvance: () -> Unit,
    onSelectChoice: (com.example.ALin.data.ScenarioChoice) -> Unit,
    onCustomReply: (String) -> Unit = {},
    onOpenScripts: () -> Unit,
    isProcessing: Boolean
) {
    val currentAct = scenario.acts.getOrNull(progress.currentAct)
    val isLastAct = progress.currentAct >= scenario.acts.size - 1
    val atmosphereColor = remember(currentAct?.atmosphere) {
        currentAct?.atmosphere?.let { scenarioAtmosphereColor(it) } ?: Color(0xFF7C4DFF)
    }
    val progressRatio = (progress.currentAct + 1).toFloat() / scenario.acts.size

    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (collapsed) 22.dp else 18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, atmosphereColor.copy(alpha = 0.4f))
        ) {
            if (collapsed) {
                // 折叠状态：单行条状，仅显示当前幕和操作
                CollapsedScenarioBar(
                    scenario = scenario,
                    progress = progress,
                    atmosphereColor = atmosphereColor,
                    isLastAct = isLastAct,
                    isProcessing = isProcessing,
                    onExpand = onToggleCollapsed,
                    onAdvance = onAdvance,
                    onHide = onHide
                )
            } else {
                ExpandedScenarioBar(
                    scenario = scenario,
                    progress = progress,
                    atmosphereColor = atmosphereColor,
                    isLastAct = isLastAct,
                    isProcessing = isProcessing,
                    onCollapse = onToggleCollapsed,
                    onHide = onHide,
                    onAdvance = onAdvance,
                    onSelectChoice = onSelectChoice,
                    onCustomReply = onCustomReply,
                    onOpenScripts = onOpenScripts
                )
            }
        }
    }
}

/**
 * 剧本悬浮窗隐藏态：仅显示一个小的悬浮还原按钮
 * 点击后通过 onShow 恢复完整悬浮窗
 */
@Composable
fun ScenarioHiddenFAB(
    scenario: com.example.ALin.data.CompanionScenario,
    progress: com.example.ALin.data.db.ScenarioProgressEntity,
    onShow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentAct = scenario.acts.getOrNull(progress.currentAct)
    val atmosphereColor = remember(currentAct?.atmosphere) {
        currentAct?.atmosphere?.let { scenarioAtmosphereColor(it) } ?: Color(0xFF7C4DFF)
    }

    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = scaleIn(initialScale = 0.6f) + fadeIn(),
        exit = scaleOut(targetScale = 0.6f) + fadeOut()
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = atmosphereColor.copy(alpha = 0.92f),
            shadowElevation = 6.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize().clickable(onClick = onShow),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = scenario.icon,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedScenarioBar(
    scenario: com.example.ALin.data.CompanionScenario,
    progress: com.example.ALin.data.db.ScenarioProgressEntity,
    atmosphereColor: Color,
    isLastAct: Boolean,
    isProcessing: Boolean,
    onExpand: () -> Unit,
    onAdvance: () -> Unit,
    onHide: () -> Unit
) {
    val currentAct = scenario.acts.getOrNull(progress.currentAct)
    val progressRatio = (progress.currentAct + 1).toFloat() / scenario.acts.size
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clickable(onClick = onExpand)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧色点 + 标题
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(atmosphereColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            scenario.icon,
            fontSize = 14.sp
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "${scenario.title} · ${currentAct?.title ?: ""}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // 进度文字
        Text(
            "${progress.currentAct + 1}/${scenario.acts.size}",
            fontSize = 10.sp,
            color = atmosphereColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(6.dp))
        // 推进按钮
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isLastAct) Color(0xFF4CAF50) else atmosphereColor,
            modifier = Modifier.clickable(enabled = !isProcessing) { onAdvance() }
        ) {
            Text(
                if (isLastAct) "完成" else "下一幕",
                fontSize = 11.sp,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        // 关闭按钮：放大点击区域，语义色醒目，位置贴合最右侧不与"下一幕"按钮冲突
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onHide),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "隐藏悬浮窗",
                tint = Color(0xFFE57373),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandedScenarioBar(
    scenario: com.example.ALin.data.CompanionScenario,
    progress: com.example.ALin.data.db.ScenarioProgressEntity,
    atmosphereColor: Color,
    isLastAct: Boolean,
    isProcessing: Boolean,
    onCollapse: () -> Unit,
    onHide: () -> Unit,
    onAdvance: () -> Unit,
    onSelectChoice: (com.example.ALin.data.ScenarioChoice) -> Unit,
    onCustomReply: (String) -> Unit = {},
    onOpenScripts: () -> Unit
) {
    val currentAct = scenario.acts.getOrNull(progress.currentAct)
    val progressRatio = (progress.currentAct + 1).toFloat() / scenario.acts.size
    var showDetails by remember { mutableStateOf(false) }
    var customReplyText by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = atmosphereColor.copy(alpha = 0.15f)
            ) {
                Text(
                    scenario.icon,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 18.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "剧本进行中",
                        fontSize = 10.sp,
                        color = atmosphereColor,
                        fontWeight = FontWeight.Medium
                    )
                    if (currentAct?.atmosphere?.isNotBlank() == true) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = atmosphereColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                currentAct.atmosphere,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                fontSize = 9.sp,
                                color = atmosphereColor
                            )
                        }
                    }
                }
                Text(
                    "${scenario.title} · ${currentAct?.title ?: ""}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            // 操作按钮组：左折叠、右隐藏（隐藏用警示色突出，与"折叠"形成视觉区分）
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "折叠",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onHide),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "完全隐藏",
                        tint = Color(0xFFE57373),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progressRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = atmosphereColor,
            trackColor = atmosphereColor.copy(alpha = 0.15f)
        )
        Text(
            "第 ${progress.currentAct + 1}/${scenario.acts.size} 幕",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )

        // 【新增】：剧本分支选择
        if (currentAct?.choices?.isNotEmpty() == true) {
            Spacer(Modifier.height(10.dp))
            Text(
                "请选择你的回应：",
                fontSize = 11.sp,
                color = atmosphereColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            // 使用 FlowRow 自动换行展示选项按钮
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currentAct.choices.forEach { choice ->
                    Surface(
                        onClick = { if (!isProcessing) onSelectChoice(choice) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, atmosphereColor.copy(alpha = 0.3f)),
                        tonalElevation = 2.dp
                    ) {
                        Text(
                            text = choice.text,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                // 自定义回复按钮
                if (currentAct.allowCustomReply) {
                    Surface(
                        onClick = { showCustomInput = !showCustomInput },
                        shape = RoundedCornerShape(12.dp),
                        color = atmosphereColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, atmosphereColor.copy(alpha = 0.4f),),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = atmosphereColor
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (showCustomInput) "收起" else "自定义",
                                fontSize = 12.sp,
                                color = atmosphereColor
                            )
                        }
                    }
                }
            }
        } else if (currentAct?.allowCustomReply == true) {
            // 没有预设选项但允许自定义回复
            Spacer(Modifier.height(10.dp))
            Text(
                "输入你的回应：",
                fontSize = 11.sp,
                color = atmosphereColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            showCustomInput = true
        }

        // 自定义回复输入框
        if (showCustomInput && currentAct?.allowCustomReply == true) {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = customReplyText,
                onValueChange = { customReplyText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "输入你想说的话...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                },
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                shape = RoundedCornerShape(12.dp),
                maxLines = 3,
                enabled = !isProcessing,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = atmosphereColor,
                    unfocusedBorderColor = atmosphereColor.copy(alpha = 0.3f),
                    focusedContainerColor = atmosphereColor.copy(alpha = 0.04f),
                    unfocusedContainerColor = Color.Transparent
                ),
                trailingIcon = {
                    if (customReplyText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                if (!isProcessing && customReplyText.isNotBlank()) {
                                    onCustomReply(customReplyText.trim())
                                    customReplyText = ""
                                    showCustomInput = false
                                    focusManager.clearFocus()
                                }
                            },
                            enabled = !isProcessing,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "发送",
                                tint = atmosphereColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            )
        }

        if (showDetails) {
            Spacer(Modifier.height(8.dp))
            if (currentAct?.bgHint?.isNotBlank() == true) {
                Text(
                    currentAct.bgHint,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(atmosphereColor.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                scenario.acts.forEachIndexed { idx, _ ->
                    val isActive = idx == progress.currentAct
                    val isDone = idx < progress.currentAct
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> atmosphereColor
                                    isDone -> atmosphereColor.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                }
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isLastAct) {
                Button(
                    onClick = onAdvance,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("完成剧本", fontSize = 13.sp)
                }
            } else {
                Button(
                    onClick = onAdvance,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = atmosphereColor)
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (isProcessing) "推进中..." else "下一幕", fontSize = 13.sp)
                }
            }
            OutlinedButton(
                onClick = { showDetails = !showDetails },
                modifier = Modifier.weight(0.7f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (showDetails) "收起" else "详情", fontSize = 12.sp)
            }
        }
    }
}

private fun scenarioAtmosphereColor(atmosphere: String): Color = when {
    atmosphere.contains("温馨") || atmosphere.contains("温暖") || atmosphere.contains("甜蜜") -> Color(0xFFFF8A65)
    atmosphere.contains("紧张") || atmosphere.contains("危急") || atmosphere.contains("恐怖") -> Color(0xFFEF5350)
    atmosphere.contains("浪漫") || atmosphere.contains("心动") || atmosphere.contains("暧昧") -> Color(0xFFEC407A)
    atmosphere.contains("悬疑") || atmosphere.contains("神秘") || atmosphere.contains("诡异") -> Color(0xFF7E57C2)
    atmosphere.contains("奇幻") || atmosphere.contains("梦幻") || atmosphere.contains("魔法") -> Color(0xFF42A5F5)
    atmosphere.contains("欢乐") || atmosphere.contains("搞笑") || atmosphere.contains("热闹") -> Color(0xFFFFCA28)
    atmosphere.contains("感伤") || atmosphere.contains("怀念") || atmosphere.contains("思念") -> Color(0xFF78909C)
    atmosphere.contains("壮阔") || atmosphere.contains("震撼") || atmosphere.contains("壮观") -> Color(0xFF5C6BC0)
    atmosphere.contains("轻松") || atmosphere.contains("慵懒") || atmosphere.contains("惬意") -> Color(0xFF66BB6A)
    atmosphere.contains("勇敢") || atmosphere.contains("坚定") || atmosphere.contains("胜利") -> Color(0xFFFFA726)
    else -> Color(0xFF7C4DFF)
}