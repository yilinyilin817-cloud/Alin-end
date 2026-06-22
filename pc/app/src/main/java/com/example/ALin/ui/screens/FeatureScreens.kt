package com.example.ALin.ui.screens

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ALin.ui.components.*
import com.example.ALin.ui.theme.DesignTokens
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.*
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassmorphicSurface
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.ui.components.SettingItem
import com.example.ALin.ui.components.glassCardColor
import com.example.ALin.ui.viewmodels.EntertainmentViewModel
import com.example.ALin.ui.viewmodels.EmotionViewModel
import com.example.ALin.ui.viewmodels.LifeAssistantViewModel
import com.example.ALin.ui.viewmodels.ChatEnhanceViewModel
import com.example.ALin.utils.AffinityUtils
import com.example.ALin.utils.MoodUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

// ======== 增强互动屏幕 (2D/3D 优化) ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedInteractionScreen(
    character: CharacterEntity,
    entertainmentViewModel: EntertainmentViewModel,
    onBack: () -> Unit,
    onNavigateToVip: () -> Unit = {}
) {
    val isVip = true
    val outfits by entertainmentViewModel.outfits.collectAsState()
    val rpsResult by entertainmentViewModel.rpsResult.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(character.id) {
        entertainmentViewModel.setCharacter(character.id)
        entertainmentViewModel.initOutfits()
    }
    LaunchedEffect(Unit) {
        entertainmentViewModel.message.collect { snackbarHostState.showSnackbar(it) }
    }

    var isInteractionActive by remember { mutableStateOf(false) }
    var currentExpression by remember { mutableStateOf("default") }
    var interactionType by remember { mutableStateOf("none") }
    var showOutfitSheet by remember { mutableStateOf(false) }
    var showGameSheet by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val scope = rememberCoroutineScope()

    fun triggerInteraction(type: String) {
        interactionType = type
        isInteractionActive = true
        currentExpression = when (type) {
            "head" -> "happy"
            "body" -> "shy"
            "hand" -> "surprised"
            "gift" -> "happy"
            "poke" -> "shy"
            "hug" -> "happy"
            else -> "default"
        }
        scope.launch {
            delay(3000)
            if (interactionType == type) {
                isInteractionActive = false
                currentExpression = "default"
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        val infiniteTransition = rememberInfiniteTransition(label = "bg")
        val bgOffset by infiniteTransition.animateFloat(
            initialValue = 0f, targetValue = 1000f,
            animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing))
        )

        val moodState = MoodUtils.moodFrom(character.moodScore, character.lastMoodEmotion)
        val bgBrush = Brush.verticalGradient(
            colors = when {
                character.moodScore >= 85 -> listOf(Color(0xFF1A0A2E), Color(0xFF2D1B69), Color(0xFF4A1942))
                character.moodScore >= 70 -> listOf(Color(0xFF0D0D2B), Color(0xFF1B1B4B), Color(0xFF2E1A47))
                character.moodScore >= 50 -> listOf(Color(0xFF0A1628), Color(0xFF152238), Color(0xFF1A2A3A))
                else -> listOf(Color(0xFF0A0A15), Color(0xFF121225), Color(0xFF1A1A30))
            },
            startY = bgOffset, endY = bgOffset + 2000f
        )
        Box(modifier = Modifier.fillMaxSize().background(bgBrush))

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(24.dp).statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.15f), CircleShape)
                ) { Icon(Icons.Default.Close, null, tint = Color.White) }

                Column(horizontalAlignment = Alignment.End) {
                    Text(character.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.1f)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(moodState.emoji, fontSize = 14.sp)
                                Spacer(Modifier.width(4.dp))
                                Text(moodState.label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.1f)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Favorite, null, tint = Color(0xFFFF4081), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lv.${AffinityUtils.getLevel(character.affinity).level}", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val yRatio = offset.y / size.height
                            val xRatio = offset.x / size.width
                            when {
                                yRatio < 0.25f -> triggerInteraction("head")
                                yRatio < 0.5f && xRatio in 0.3f..0.7f -> triggerInteraction("body")
                                yRatio < 0.5f -> triggerInteraction("poke")
                                else -> triggerInteraction("hand")
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            dragOffset = Offset(dragOffset.x + dragAmount.x, dragOffset.y + dragAmount.y)
                            if (kotlin.math.abs(dragOffset.x) > 100 || kotlin.math.abs(dragOffset.y) > 100) {
                                triggerInteraction("hug")
                                dragOffset = Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                EnhancedCharacterModelView(character, currentExpression, isInteractionActive)
            }

            AnimatedVisibility(
                visible = isInteractionActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                EnhancedInteractionDialogue(character.name, currentExpression, interactionType)
            }

            if (!isInteractionActive) {
                EnhancedInteractionActions(
                    onGiftClick = { triggerInteraction("gift") },
                    onOutfitClick = { showOutfitSheet = true },
                    onGameClick = { showGameSheet = true },
                    onHugClick = { triggerInteraction("hug") }
                )
            }

            Spacer(Modifier.height(40.dp))
        }

        if (showOutfitSheet) {
            OutfitSelectionSheet(
                outfits = outfits,
                onDismiss = { showOutfitSheet = false },
                onEquip = { entertainmentViewModel.equipOutfit(it.id) }
            )
        }

        if (showGameSheet) {
            GameSheet(
                rpsResult = rpsResult,
                onDismiss = { showGameSheet = false; entertainmentViewModel.clearResult() },
                onPlay = { entertainmentViewModel.playRPS(it) }
            )
        }
    }
}

@Composable
fun EnhancedCharacterModelView(character: CharacterEntity, expression: String, isActive: Boolean) {
    val context = LocalContext.current
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow), label = "scale"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val breathingY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearOutSlowInEasing), RepeatMode.Reverse), label = "breathingY"
    )
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.008f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearOutSlowInEasing), RepeatMode.Reverse), label = "breathingScale"
    )
    val expressionScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.4f), label = "exprScale"
    )

    val avatarModel = remember(character.avatarUrl, character.modelUrl) {
        val path = character.modelUrl ?: character.avatarUrl
        if (path?.startsWith("/") == true) File(path) else path
    }

    Box(
        modifier = Modifier.fillMaxHeight().fillMaxWidth(0.85f).graphicsLayer {
            scaleX = scale * breathingScale * expressionScale
            scaleY = scale * breathingScale * expressionScale
            translationY = breathingY
        },
        contentAlignment = Alignment.BottomCenter
    ) {
        when (character.modelType) {
            "2D_ANIMATED", "2D_STATIC" -> {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(avatarModel).apply {
                        if (character.modelType == "2D_ANIMATED") {
                            decoderFactory(if (android.os.Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory() else GifDecoder.Factory())
                        }
                    }.crossfade(true).build(),
                    contentDescription = character.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            "3D_GLTF", "3D_VRM" -> {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = WebViewClient()
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = true
                            settings.domStorageEnabled = true
                            val modelPath = character.modelUrl ?: ""
                            val html = """
                                <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1.0">
                                <style>body{margin:0;overflow:hidden;background:transparent;}model-viewer{width:100vw;height:100vh;}</style>
                                <script type="module" src="https://ajax.googleapis.com/ajax/libs/model-viewer/3.3.0/model-viewer.min.js"></script>
                                </head><body>
                                <model-viewer src="$modelPath" alt="${character.name}" auto-rotate camera-controls
                                    background-color="transparent" shadow-intensity="0.5" style="width:100%;height:100%;">
                                </model-viewer></body></html>
                            """.trimIndent()
                            loadDataWithBaseURL("https://alin.app/", html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(avatarModel).crossfade(true).build(),
                    contentDescription = character.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }

        EnhancedInteractionEffects(expression)

        if (isActive) {
            ParticleEffect(expression)
        }
    }
}

@Composable
private fun ParticleEffect(expression: String) {
    val particles = remember { List(12) { kotlin.random.Random.nextFloat() to kotlin.random.Random.nextFloat() } }
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "progress"
    )

    val emoji = when (expression) {
        "happy" -> "✨"
        "shy" -> "💕"
        "surprised" -> "⚡"
        "hug" -> "💗"
        else -> "✨"
    }

    Box(Modifier.fillMaxSize()) {
        particles.forEach { (x, y) ->
            val offsetY = (y - progress) * 1.5f
            val alpha = (1f - progress).coerceIn(0f, 1f)
            Text(
                emoji,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = x * 300f
                        translationY = offsetY * 500f
                        this.alpha = alpha
                        scaleX = 0.5f + progress * 0.5f
                        scaleY = 0.5f + progress * 0.5f
                    },
                fontSize = 20.sp
            )
        }
    }
}

@Composable
private fun EnhancedInteractionDialogue(name: String, expression: String, type: String) {
    Surface(
        modifier = Modifier.padding(horizontal = 30.dp, vertical = 10.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.92f),
        shadowElevation = 10.dp
    ) {
        val text = when (expression) {
            "happy" -> when (type) {
                "head" -> "唔...被摸头的感觉暖暖的，就像被你保护着一样。☺️"
                "gift" -> "这是送给我的吗？我会好好珍惜的！💝"
                "hug" -> "紧紧抱住你...这一刻好温暖。🫂"
                else -> "看到你这么开心，我也觉得好幸福呀。😊"
            }
            "shy" -> when (type) {
                "poke" -> "哎呀...不要戳啦，会痒的嘛。😳"
                else -> "突然这样...心跳一下子变快了呢。💗"
            }
            "surprised" -> "呀！吓了我一跳，你是故意的对不对？😮"
            else -> "$name 正在温柔地注视着你。👀"
        }
        Text(
            text = text,
            modifier = Modifier.padding(20.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun EnhancedInteractionEffects(expression: String) {
    AnimatedVisibility(
        visible = expression == "happy",
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        Box(Modifier.fillMaxSize()) {
            Text("✨", modifier = Modifier.align(Alignment.TopEnd).padding(30.dp), fontSize = 40.sp)
            Text("💖", modifier = Modifier.align(Alignment.CenterStart).padding(30.dp), fontSize = 30.sp)
        }
    }
    AnimatedVisibility(
        visible = expression == "hug",
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("💗", fontSize = 60.sp)
        }
    }
}

@Composable
private fun EnhancedInteractionActions(
    onGiftClick: () -> Unit, onOutfitClick: () -> Unit,
    onGameClick: () -> Unit, onHugClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        InteractionItem("送礼", Icons.Default.Redeem, Color(0xFFFF7043), onGiftClick)
        InteractionItem("换装", Icons.Default.Checkroom, Color(0xFF42A5F5), onOutfitClick)
        InteractionItem("小游戏", Icons.Default.SportsEsports, Color(0xFF66BB6A), onGameClick)
        InteractionItem("拥抱", Icons.Default.Favorite, Color(0xFFE91E63), onHugClick)
    }
}

@Composable
private fun InteractionItem(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.size(56.dp), shape = CircleShape,
            color = color.copy(alpha = 0.2f), border = BorderStroke(2.dp, color.copy(alpha = 0.5f))
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = color, modifier = Modifier.size(24.dp)) }
        }
        Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp), fontWeight = FontWeight.Bold)
    }
}

// ======== 换装选择 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutfitSelectionSheet(
    outfits: List<CharacterOutfitEntity>,
    onDismiss: () -> Unit,
    onEquip: (CharacterOutfitEntity) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = glassCardColor().copy(alpha = 0.95f)) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("选择服装", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(300.dp)) {
                items(outfits) { outfit ->
                    val rarityColor = when (outfit.rarity) {
                        "LEGENDARY" -> Color(0xFFFFD700)
                        "EPIC" -> Color(0xFF9C27B0)
                        "RARE" -> Color(0xFF2196F3)
                        else -> Color(0xFF9E9E9E)
                    }
                    GlassmorphicSurface(
                        modifier = Modifier.fillMaxWidth().clickable { onEquip(outfit) },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = rarityColor.copy(alpha = 0.1f),
                        edgeColor = if (outfit.isEquipped) MaterialTheme.colorScheme.primary else rarityColor.copy(alpha = 0.3f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(outfit.icon, fontSize = 32.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(outfit.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(outfit.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                            if (outfit.isEquipped) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.padding(top = 4.dp)) {
                                    Text("已装备", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ======== 小游戏 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameSheet(
    rpsResult: Triple<String, String, String>?,
    onDismiss: () -> Unit,
    onPlay: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = glassCardColor().copy(alpha = 0.95f)) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("猜拳小游戏", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(24.dp))

            if (rpsResult != null) {
                val (player, ai, result) = rpsResult
                val resultColor = when (result) {
                    "WIN" -> Color(0xFF4CAF50)
                    "LOSE" -> Color(0xFFF44336)
                    else -> Color(0xFFFF9800)
                }
                GlassmorphicSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = resultColor.copy(alpha = 0.1f),
                    edgeColor = resultColor.copy(alpha = 0.25f)
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("你", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                Text(when (player) { "石头" -> "🪨"; "剪刀" -> "✂️"; else -> "🖐️" }, fontSize = 48.sp)
                            }
                            Text("VS", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 30.dp), color = MaterialTheme.colorScheme.primary)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("TA", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                Text(when (ai) { "石头" -> "🪨"; "剪刀" -> "✂️"; else -> "🖐️" }, fontSize = 48.sp)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            when (result) { "WIN" -> "你赢了！🎉"; "LOSE" -> "你输了～ 😜"; else -> "平局！🤝" },
                            fontWeight = FontWeight.Bold, fontSize = 20.sp,
                            color = when (result) { "WIN" -> Color(0xFF4CAF50); "LOSE" -> Color(0xFFF44336); else -> Color(0xFFFF9800) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            Text("出拳", fontWeight = FontWeight.Medium, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                listOf("石头" to "🪨", "剪刀" to "✂️", "布" to "🖐️").forEach { (choice, emoji) ->
                    Surface(
                        modifier = Modifier.size(80.dp).clickable { onPlay(choice) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 40.sp) }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ======== 纪念日管理屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnniversaryScreen(
    viewModel: EmotionViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val anniversaries by viewModel.anniversaries.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("纪念日", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    actions = { IconButton(onClick = { showAddDialog = true }) { Icon(Icons.Default.Add, null) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (anniversaries.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    AlinEmptyState(
                        icon = Icons.Default.CalendarToday,
                        title = "还没有纪念日",
                        description = "点击右上角添加你们的专属纪念日"
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(anniversaries) { anniversary ->
                        AnniversaryCard(anniversary, characterName, onDelete = { viewModel.deleteAnniversary(anniversary) })
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAnniversaryDialog(onDismiss = { showAddDialog = false }, onAdd = { title, date, type, desc, icon ->
            viewModel.addAnniversary(title, date, type, desc, icon)
            showAddDialog = false
        })
    }
}

@Composable
private fun AnniversaryCard(anniversary: AnniversaryEntity, characterName: String, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val daysUntil = try {
        val target = dateFormat.parse(anniversary.date) ?: throw IllegalArgumentException("Invalid date")
        val today = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply { time = target; set(Calendar.YEAR, today.get(Calendar.YEAR)) }
        if (targetCal.before(today)) targetCal.add(Calendar.YEAR, 1)
        ((targetCal.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
    } catch (e: Exception) { -1 }

    GlassCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(anniversary.icon, fontSize = 28.sp) }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(anniversary.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(anniversary.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                if (daysUntil >= 0) {
                    Text(
                        if (daysUntil == 0) "🎉 就是今天！" else "还有 $daysUntil 天",
                        fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = if (daysUntil == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun AddAnniversaryDialog(onDismiss: () -> Unit, onAdd: (String, String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("CUSTOM") }
    var selectedIcon by remember { mutableStateOf("💕") }

    val icons = listOf("💕", "🎉", "🎂", "🌟", "💍", "🏠", "✈️", "🎓", "💐", "🎵")
    val types = listOf("FIRST_MEET" to "初次相遇", "RELATIONSHIP" to "关系里程碑", "CUSTOM" to "自定义")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加纪念日") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("日期 (yyyy-MM-dd)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("描述（可选）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("图标", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(icons) { icon ->
                        Surface(
                            modifier = Modifier.size(40.dp).clickable { selectedIcon = icon },
                            shape = CircleShape,
                            color = if (selectedIcon == icon) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ) { Box(contentAlignment = Alignment.Center) { Text(icon, fontSize = 20.sp) } }
                    }
                }
                Text("类型", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(types) { (type, label) ->
                        FilterChip(selected = selectedType == type, onClick = { selectedType = type }, label = { Text(label, fontSize = 12.sp) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank() && date.isNotBlank()) onAdd(title, date, selectedType, description, selectedIcon) }) { Text("添加") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ======== 角色日记屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDiaryScreen(
    viewModel: EmotionViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val diaries by viewModel.characterDiaries.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("$characterName 的日记", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    actions = {
                        IconButton(onClick = { viewModel.generateDiary() }, enabled = !isLoading) {
                            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.AutoAwesome, null)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (diaries.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    AlinEmptyState(
                        icon = Icons.Default.MenuBook,
                        title = "还没有日记",
                        description = "点击右上角让 TA 写一篇日记"
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(diaries) { diary ->
                        DiaryCard(diary, onDelete = { viewModel.deleteDiary(diary) })
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    repository: AlinRepository,
    onBack: () -> Unit
) {
    val todos by repository.getAllTodos().collectAsState(initial = emptyList())
    var completedToday by remember { mutableStateOf(0) }
    var pendingCount by remember { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var todoToDelete by remember { mutableStateOf<TodoEntity?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(todos) {
        completedToday = repository.countCompletedToday()
        pendingCount = repository.countPending()
    }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("待办清单", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    actions = { IconButton(onClick = { showAddDialog = true }) { Icon(Icons.Default.Add, null) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding)) {
                GlassCard(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("✅", fontSize = 20.sp)
                            Text("今日完成", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$completedToday 项", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Box(modifier = Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📋", fontSize = 20.sp)
                            Text("待办", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$pendingCount 项", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFFFF9800))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (todos.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AlinEmptyState(
                            icon = Icons.Default.Checklist,
                            title = "还没有待办事项",
                            description = "点击右上角添加你的第一个待办"
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(todos, key = { it.id }) { todo ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        scope.launch { repository.deleteTodo(todo) }
                                        true
                                    } else false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(Color(0xFFF44336).copy(alpha = 0.15f), RoundedCornerShape(20.dp)).padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = Color(0xFFF44336), modifier = Modifier.size(24.dp))
                                    }
                                },
                                enableDismissFromStartToEnd = false,
                                modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            ) {
                                TodoItemCard(
                                    todo = todo,
                                    onToggle = { scope.launch { repository.toggleTodoComplete(todo) } },
                                    onDelete = { todoToDelete = todo }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTodoDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, category, priority ->
                scope.launch {
                    repository.insertTodo(TodoEntity(title = title, category = category, priority = priority))
                }
                showAddDialog = false
            }
        )
    }

    if (todoToDelete != null) {
        val currentTodo = todoToDelete
        AlertDialog(
            onDismissRequest = { todoToDelete = null },
            title = { Text("删除待办") },
            text = { Text("确定要删除「${currentTodo?.title}」吗？") },
            confirmButton = {
                TextButton(onClick = {
                    currentTodo?.let { scope.launch { repository.deleteTodo(it) } }
                    todoToDelete = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { todoToDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun TodoItemCard(
    todo: TodoEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (todo.priority) {
        "HIGH" -> Color(0xFFF44336)
        "MEDIUM" -> Color(0xFFFF9800)
        "LOW" -> Color(0xFF4CAF50)
        else -> Color(0xFFFF9800)
    }
    val categoryLabel = when (todo.category) {
        "WORK" -> "工作"
        "STUDY" -> "学习"
        "LIFE" -> "生活"
        else -> "其他"
    }
    val categoryColor = when (todo.category) {
        "WORK" -> Color(0xFF2196F3)
        "STUDY" -> Color(0xFF9C27B0)
        "LIFE" -> Color(0xFF4CAF50)
        else -> Color(0xFF9E9E9E)
    }

    GlassCard(shape = RoundedCornerShape(20.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.width(4.dp).height(60.dp).background(priorityColor, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
            )
            Checkbox(
                checked = todo.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )
            Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(
                    text = todo.title,
                    fontSize = 15.sp,
                    fontWeight = if (todo.isCompleted) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                    color = if (todo.isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = categoryColor.copy(alpha = 0.12f)) {
                        Text(categoryLabel, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = categoryColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = priorityColor.copy(alpha = 0.1f)) {
                        Text(
                            when (todo.priority) { "HIGH" -> "高"; "MEDIUM" -> "中"; else -> "低" },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = priorityColor, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun AddTodoDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("OTHER") }
    var selectedPriority by remember { mutableStateOf("MEDIUM") }
    var categoryExpanded by remember { mutableStateOf(false) }

    val categories = listOf("WORK" to "工作", "STUDY" to "学习", "LIFE" to "生活", "OTHER" to "其他")
    val priorities = listOf("HIGH" to "高", "MEDIUM" to "中", "LOW" to "低")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建待办") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("待办内容") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Text("分类", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Box {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { categoryExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Text(
                            categories.find { it.first == selectedCategory }?.second ?: "其他",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 14.sp
                        )
                    }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        categories.forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { selectedCategory = value; categoryExpanded = false }
                            )
                        }
                    }
                }
                Text("优先级", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    priorities.forEach { (value, label) ->
                        val color = when (value) { "HIGH" -> Color(0xFFF44336); "MEDIUM" -> Color(0xFFFF9800); else -> Color(0xFF4CAF50) }
                        FilterChip(
                            selected = selectedPriority == value,
                            onClick = { selectedPriority = value },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.15f),
                                selectedLabelColor = color
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank()) onAdd(title, selectedCategory, selectedPriority) }) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteMessagesScreen(
    characterId: Long,
    repository: AlinRepository,
    onBack: () -> Unit,
    onNavigateToMessage: (Long) -> Unit = {}
) {
    val favoriteMessages by repository.getFavoriteMessages(characterId).collectAsState(initial = emptyList())

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("收藏消息", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (favoriteMessages.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⭐", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("还没有收藏消息", style = MaterialTheme.typography.titleMedium)
                        Text("长按聊天消息可以收藏", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(favoriteMessages) { message ->
                        GlassCard(
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).clickable { onNavigateToMessage(message.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        message.content,
                                        fontSize = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DiaryCard(diary: CharacterDiaryEntity, onDelete: () -> Unit) {
    val dateStr = remember(diary.timestamp) {
        SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(diary.timestamp))
    }
    GlassCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(diary.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(dateStr, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.width(8.dp))
                        Text("${diary.mood} · ${diary.weather}", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(diary.content, fontSize = 15.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
        }
    }
}

// ======== 默契问答屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompatibilityQuizScreen(
    viewModel: EmotionViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val quiz by viewModel.currentQuiz.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadQuiz() }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text("默契问答", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                if (isLoading) {
                    CircularProgressIndicator()
                } else if (quiz != null) {
                    val q = quiz ?: return@Box
                    GlassCard(
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🧠", fontSize = 48.sp)
                            Spacer(Modifier.height(16.dp))
                            Text(q.question, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(24.dp))

                            val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
                            options.forEach { (key, value) ->
                                val isAnswered = q.userAnswer != null
                                val isSelected = q.userAnswer == key
                                val isCorrect = q.correctAnswer == key
                                val bgColor = when {
                                    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    isCorrect -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                                    isSelected -> Color(0xFFF44336).copy(alpha = 0.2f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                }
                                val borderColor = when {
                                    !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    isCorrect -> Color(0xFF4CAF50)
                                    isSelected -> Color(0xFFF44336)
                                    else -> Color.Transparent
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(enabled = !isAnswered) { viewModel.submitAnswer(key) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = bgColor, border = BorderStroke(1.dp, borderColor)
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.size(32.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Text(key, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary) }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(value, fontSize = 15.sp)
                                        if (isAnswered && isCorrect) {
                                            Spacer(Modifier.weight(1f))
                                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50))
                                        }
                                    }
                                }
                            }

                            if (q.userAnswer != null) {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    if (q.isCorrect) "答对了！好感度 +10 🎉" else "答错了，正确答案是 ${q.correctAnswer}",
                                    fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                    color = if (q.isCorrect) Color(0xFF4CAF50) else Color(0xFFF44336)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======== 爱情信物屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveTokenScreen(
    viewModel: EmotionViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val tokens by viewModel.loveTokens.collectAsState()
    LaunchedEffect(Unit) { viewModel.checkLoveTokens() }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text("爱情信物", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            if (tokens.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    AlinEmptyState(
                        icon = Icons.Default.Diamond,
                        title = "还没有信物",
                        description = "提升好感度可以解锁专属信物"
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("已收集 ${tokens.size} 件信物", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(tokens) { token ->
                        LoveTokenCard(token)
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun LoveTokenCard(token: LoveTokenEntity) {
    val rarityColor = when (token.rarity) {
        "LEGENDARY" -> Color(0xFFFFD700)
        "EPIC" -> Color(0xFF9C27B0)
        "RARE" -> Color(0xFF2196F3)
        else -> Color(0xFF9E9E9E)
    }
    val rarityName = when (token.rarity) {
        "LEGENDARY" -> "传说"
        "EPIC" -> "史诗"
        "RARE" -> "稀有"
        else -> "普通"
    }

    GlassmorphicSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backgroundColor = glassCardColor(),
        edgeColor = rarityColor.copy(alpha = 0.25f)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(16.dp), color = rarityColor.copy(alpha = 0.15f), modifier = Modifier.size(56.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(token.icon, fontSize = 28.sp) }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(token.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = rarityColor.copy(alpha = 0.15f)) {
                        Text(rarityName, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = rarityColor, fontWeight = FontWeight.Bold)
                    }
                }
                Text(token.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
        }
    }
}

// ======== 习惯追踪屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerScreen(
    viewModel: LifeAssistantViewModel,
    onBack: () -> Unit
) {
    val habits by viewModel.habits.collectAsState()
    val streaks by viewModel.habitStreaks.collectAsState()
    val todayRecords by viewModel.todayRecords.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text("习惯追踪", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = { IconButton(onClick = { showAddDialog = true }) { Icon(Icons.Default.Add, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            if (habits.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    AlinEmptyState(
                        icon = Icons.Default.TaskAlt,
                        title = "还没有习惯",
                        description = "点击右上角添加你想养成的习惯"
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(habits) { habit ->
                        val streak = streaks[habit.id] ?: 0
                        val isChecked = todayRecords[habit.id] ?: false
                        HabitCard(habit, streak, isChecked, onCheckIn = { viewModel.checkInHabit(habit.id) }, onDelete = { viewModel.deleteHabit(habit) })
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        AddHabitDialog(onDismiss = { showAddDialog = false }, onAdd = { name, icon, color ->
            viewModel.addHabit(name, icon, color)
            showAddDialog = false
        })
    }
}

@Composable
private fun HabitCard(habit: HabitEntity, streak: Int, isChecked: Boolean, onCheckIn: () -> Unit, onDelete: () -> Unit) {
    GlassmorphicSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        backgroundColor = glassCardColor(),
        edgeColor = Color(habit.color).copy(alpha = 0.2f)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(48.dp).clickable(enabled = !isChecked) { onCheckIn() },
                shape = CircleShape,
                color = if (isChecked) Color(habit.color).copy(alpha = 0.3f) else Color(habit.color).copy(alpha = 0.1f),
                border = BorderStroke(2.dp, if (isChecked) Color(habit.color) else Color(habit.color).copy(alpha = 0.3f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isChecked) Icon(Icons.Default.Check, null, tint = Color(habit.color), modifier = Modifier.size(24.dp))
                    else Text(habit.icon, fontSize = 22.sp)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("连续 $streak 天", fontSize = 12.sp, color = Color(habit.color))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onAdd: (String, String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("✅") }
    val icons = listOf("✅", "🏃", "📚", "💧", "🧘", "🎵", "✍️", "🍎", "😴", "💪")
    val colors = listOf(0xFF4CAF50, 0xFF2196F3, 0xFFFF9800, 0xFFE91E63, 0xFF9C27B0, 0xFF00BCD4)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加习惯") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("习惯名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("图标", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(icons) { icon ->
                        Surface(modifier = Modifier.size(40.dp).clickable { selectedIcon = icon }, shape = CircleShape, color = if (selectedIcon == icon) MaterialTheme.colorScheme.primaryContainer else Color.Transparent) {
                            Box(contentAlignment = Alignment.Center) { Text(icon, fontSize = 20.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onAdd(name, selectedIcon, colors.random()) }) { Text("添加") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ======== 情绪天气屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmotionWeatherScreen(
    viewModel: LifeAssistantViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val history by viewModel.emotionWeatherHistory.collectAsState()

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text("情绪天气", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    if (history.isNotEmpty()) {
                        EmotionWeatherChart(history)
                        Spacer(Modifier.height(16.dp))
                    }
                }
                if (history.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(60.dp), contentAlignment = Alignment.Center) {
                            AlinEmptyState(
                                icon = Icons.Default.WbSunny,
                                title = "暂无情绪记录",
                                description = "和 AI 互动后这里会显示情绪天气"
                            )
                        }
                    }
                }
                items(history) { record ->
                    EmotionWeatherCard(record, characterName)
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun EmotionWeatherChart(history: List<EmotionWeatherEntity>) {
    GlassCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("心情趋势", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(16.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                val points = history.reversed().mapIndexed { index, entity ->
                    val x = index * (size.width / (history.size - 1).coerceAtLeast(1))
                    val y = size.height * (1f - entity.moodScore / 100f)
                    Offset(x, y)
                }
                for (i in 0 until points.size - 1) {
                    drawLine(
                        color = Color(0xFF4CAF50),
                        start = points[i], end = points[i + 1],
                        strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round
                    )
                }
                points.forEach { point ->
                    drawCircle(color = Color(0xFF4CAF50), radius = 4.dp.toPx(), center = point)
                }
            }
        }
    }
}

@Composable
private fun EmotionWeatherCard(record: EmotionWeatherEntity, characterName: String) {
    val weatherEmoji = when (record.weather) {
        "SUNNY" -> "☀️"
        "CLOUDY" -> "⛅"
        "RAINY" -> "🌧️"
        "STORMY" -> "⛈️"
        "SNOWY" -> "❄️"
        else -> "🌤️"
    }
    val moodState = MoodUtils.moodFrom(record.moodScore, record.emotion)

    GlassCard(
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(weatherEmoji, fontSize = 32.sp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(record.date, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Text("$characterName 今天${moodState.label}", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(moodState.emoji, fontSize = 16.sp)
                    Spacer(Modifier.width(4.dp))
                    Text(record.emotion, fontSize = 13.sp, color = moodState.color)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = moodState.color.copy(alpha = 0.15f)) {
                Text("${record.moodScore}", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = moodState.color)
            }
        }
    }
}

// ======== 置顶消息屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedMessagesScreen(
    viewModel: ChatEnhanceViewModel,
    characterName: String,
    onBack: () -> Unit
) {
    val pinnedMessages by viewModel.pinnedMessages.collectAsState()

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(containerColor = Color.Transparent, topBar = {
            TopAppBar(
                title = { Text("置顶消息", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }) { padding ->
            if (pinnedMessages.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📌", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("还没有置顶消息", style = MaterialTheme.typography.titleMedium)
                        Text("长按聊天消息可以置顶", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pinnedMessages) { pinned ->
                        GlassCard(
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PushPin, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pinned.content, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(pinned.pinnedAt)), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                }
                                IconButton(onClick = { viewModel.unpinMessage(pinned.messageId) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

// ======== 消息通知屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: com.example.ALin.ui.viewmodels.NotificationViewModel,
    onBack: () -> Unit,
    onNotificationClick: ((NotificationEntity) -> Unit)? = null
) {
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.cleanExpired()
        viewModel.message.collect { snackbarHostState.showSnackbar(it) }
    }

    var showFilterMenu by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showActionDialog by remember { mutableStateOf<NotificationEntity?>(null) }

    val notificationTypes = listOf(
        null to "全部",
        "MESSAGE" to "消息",
        "SYSTEM" to "系统",
        "REMINDER" to "提醒",
        "ACHIEVEMENT" to "成就",
        "SOCIAL" to "社交",
        "MARKETING" to "营销"
    )

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("消息通知", fontWeight = FontWeight.Bold)
                            if (unreadCount > 0) {
                                Spacer(Modifier.width(8.dp))
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                }
                            }
                        }
                    },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    actions = {
                        Box {
                            IconButton(onClick = { showFilterMenu = true }) {
                                Icon(Icons.Default.FilterList, "筛选")
                            }
                            DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                                notificationTypes.forEach { (type, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            viewModel.setFilterType(type)
                                            showFilterMenu = false
                                        },
                                        leadingIcon = {
                                            if (filterType == type) {
                                                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        if (notifications.isNotEmpty()) {
                            IconButton(onClick = { showClearConfirmDialog = true }) {
                                Icon(Icons.Default.DeleteSweep, "清空")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔔", fontSize = 48.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("暂无通知", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "这里会显示您的所有消息通知",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { notification ->
                        NotificationItem(
                            notification = notification,
                            onClick = {
                                viewModel.selectNotification(notification)
                                if (!notification.isRead) {
                                    viewModel.markAsRead(notification.id)
                                }
                                onNotificationClick?.invoke(notification)
                            },
                            onAction = { showActionDialog = notification }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        if (showClearConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showClearConfirmDialog = false },
                title = { Text("清空通知") },
                text = { Text("确定要清空所有通知吗？此操作不可撤销。") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.clearAll()
                            showClearConfirmDialog = false
                        }
                    ) {
                        Text("清空", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmDialog = false }) {
                        Text("取消")
                    }
                }
            )
        }

        showActionDialog?.let { notification ->
            AlertDialog(
                onDismissRequest = { showActionDialog = null },
                title = { Text("通知操作") },
                text = {
                    Column {
                        if (!notification.isRead) {
                            TextButton(
                                onClick = {
                                    viewModel.markAsRead(notification.id)
                                    showActionDialog = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("标记为已读")
                            }
                        }
                        TextButton(
                            onClick = {
                                viewModel.archiveNotification(notification.id)
                                showActionDialog = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("归档")
                        }
                        TextButton(
                            onClick = {
                                viewModel.deleteNotification(notification)
                                showActionDialog = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showActionDialog = null }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}

@Composable
fun NotificationItem(
    notification: NotificationEntity,
    onClick: () -> Unit,
    onAction: () -> Unit
) {
    val backgroundColor = if (notification.isRead) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    }

    val priorityColor = when (notification.priority) {
        "URGENT" -> MaterialTheme.colorScheme.error
        "HIGH" -> MaterialTheme.colorScheme.primary
        "LOW" -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }

    val typeIcon = when (notification.type) {
        "MESSAGE" -> Icons.Default.Chat
        "SYSTEM" -> Icons.Default.Settings
        "REMINDER" -> Icons.Default.Alarm
        "ACHIEVEMENT" -> Icons.Default.EmojiEvents
        "SOCIAL" -> Icons.Default.People
        "MARKING" -> Icons.Default.Campaign
        else -> Icons.Default.Notifications
    }

    val typeColor = when (notification.type) {
        "MESSAGE" -> Color(0xFF4CAF50)
        "SYSTEM" -> Color(0xFF2196F3)
        "REMINDER" -> Color(0xFFFF9800)
        "ACHIEVEMENT" -> Color(0xFFFFD700)
        "SOCIAL" -> Color(0xFFE91E63)
        "MARKETING" -> Color(0xFF9C27B0)
        else -> MaterialTheme.colorScheme.primary
    }

    val timeFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    GlassCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (!notification.isRead) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(priorityColor.takeIf { it != Color.Transparent }
                            ?: MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(typeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = null,
                    tint = typeColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onAction,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = notification.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = timeFormat.format(Date(notification.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ======== 通知设置屏幕 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    viewModel: com.example.ALin.ui.viewmodels.NotificationViewModel,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    var enableMessageNotifications by remember { mutableStateOf(true) }
    var enableSystemNotifications by remember { mutableStateOf(true) }
    var enableReminderNotifications by remember { mutableStateOf(true) }
    var enableAchievementNotifications by remember { mutableStateOf(true) }
    var enableSocialNotifications by remember { mutableStateOf(true) }
    var enableMarketingNotifications by remember { mutableStateOf(false) }
    var quietHoursEnabled by remember { mutableStateOf(false) }
    var quietHoursStart by remember { mutableStateOf("23:00") }
    var quietHoursEnd by remember { mutableStateOf("07:00") }

    LaunchedEffect(Unit) {
        viewModel.message.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("通知设置", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "通知类型",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.Chat,
                        title = "消息通知",
                        subtitle = "接收 AI 角色的消息提醒",
                        checked = enableMessageNotifications,
                        onCheckedChange = { enableMessageNotifications = it }
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.Settings,
                        title = "系统通知",
                        subtitle = "应用更新、功能变动等",
                        checked = enableSystemNotifications,
                        onCheckedChange = { enableSystemNotifications = it }
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.Alarm,
                        title = "提醒通知",
                        subtitle = "每日任务、纪念日等提醒",
                        checked = enableReminderNotifications,
                        onCheckedChange = { enableReminderNotifications = it }
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.EmojiEvents,
                        title = "成就通知",
                        subtitle = "解锁成就、徽章等",
                        checked = enableAchievementNotifications,
                        onCheckedChange = { enableAchievementNotifications = it }
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.People,
                        title = "社交通知",
                        subtitle = "朋友圈互动等",
                        checked = enableSocialNotifications,
                        onCheckedChange = { enableSocialNotifications = it }
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.Campaign,
                        title = "营销通知",
                        subtitle = "活动推广、优惠信息",
                        checked = enableMarketingNotifications,
                        onCheckedChange = { enableMarketingNotifications = it }
                    )
                }

                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "免打扰设置",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                item {
                    SettingSwitchItem(
                        icon = Icons.Default.DoNotDisturb,
                        title = "定时免打扰",
                        subtitle = "在指定时间段内静音",
                        checked = quietHoursEnabled,
                        onCheckedChange = { quietHoursEnabled = it }
                    )
                }

                if (quietHoursEnabled) {
                    item {
                        GlassCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("免打扰时段", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(quietHoursStart, style = MaterialTheme.typography.titleMedium)
                                    Text("至", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(quietHoursEnd, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "其他",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                item {
                    SettingItem(
                        icon = Icons.Default.NotificationsActive,
                        title = "测试通知",
                        subtitle = "发送一条测试通知",
                        onClick = {
                            viewModel.createNotification(
                                type = "SYSTEM",
                                title = "测试通知",
                                content = "这是一条测试通知，用于检查通知功能是否正常。",
                                priority = "NORMAL"
                            )
                        }
                    )
                }

                item {
                    SettingItem(
                        icon = Icons.Default.Delete,
                        title = "清空所有通知",
                        subtitle = "删除所有本地通知记录",
                        onClick = { viewModel.clearAll() }
                    )
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun SettingSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassCard(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
