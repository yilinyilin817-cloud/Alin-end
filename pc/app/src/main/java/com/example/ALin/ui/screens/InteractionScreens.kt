package com.example.ALin.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.ui.viewmodels.CompanionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterInteractionScreen(
    viewModel: CompanionViewModel,
    onClose: () -> Unit,
    onNavigateToVip: () -> Unit = {}
) {
    val character by viewModel.activeCharacter.collectAsState()
    val isVip = true

    var isInteractionActive by remember { mutableStateOf(false) }
    var currentExpression by remember { mutableStateOf("default") }
    var interactionType by remember { mutableStateOf("none") }
    
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()
    var showGiftSheet by remember { mutableStateOf(false) }

    fun triggerInteraction(type: String) {
        interactionType = type
        isInteractionActive = true
        currentExpression = when (type) {
            "head" -> "happy"
            "body" -> "shy"
            "hand" -> "surprised"
            "gift" -> "happy"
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

        character?.let { char ->
            val bgBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0D0D2B), Color(0xFF1B1B4B), Color(0xFF2E1A47)),
                startY = bgOffset,
                endY = bgOffset + 2000f
            )

            Box(modifier = Modifier.fillMaxSize().background(bgBrush))

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InteractionTopBar(char, onClose)

                Spacer(Modifier.weight(0.2f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(3.5f)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val yRatio = offset.y / size.height
                                when {
                                    yRatio < 0.3f -> triggerInteraction("head")
                                    yRatio < 0.7f -> triggerInteraction("body")
                                    else -> triggerInteraction("hand")
                                }
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    CharacterModelView(char, currentExpression, isInteractionActive)
                }

                Spacer(Modifier.weight(0.3f))

                AnimatedVisibility(
                    visible = isInteractionActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    InteractionDialogue(char.name, currentExpression, interactionType)
                }

                if (!isInteractionActive) {
                    InteractionActions(
                        onGiftClick = { showGiftSheet = true },
                        onOutfitClick = { /* TODO */ }
                    )
                }
                
                Spacer(Modifier.height(40.dp))
            }
        }

        if (showGiftSheet) {
            ModalBottomSheet(
                onDismissRequest = { showGiftSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ) {
                GiftSelectionPanel(
                    onGiftSent = { _ ->
                        showGiftSheet = false
                        triggerInteraction("gift")
                    }
                )
            }
        }
    }
}

@Composable
private fun InteractionTopBar(character: CharacterEntity, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.background(Color.White.copy(alpha = 0.15f), CircleShape)
        ) {
            Icon(Icons.Default.Close, null, tint = Color.White)
        }
        
        Column(horizontalAlignment = Alignment.End) {
            Text(character.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Favorite, null, tint = Color(0xFFFF4081), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("羁绊 Lv.${character.affinity / 100 + 1}", color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun CharacterModelView(character: CharacterEntity, expression: String, isActive: Boolean) {
    val context = LocalContext.current
    
    // 基础缩放动画
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    // 模拟呼吸效果 (Live2D 动态感)
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val breathingY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingY"
    )
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.005f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingScale"
    )

    val avatarModel = remember(character.avatarUrl, character.modelUrl) {
        val path = character.modelUrl ?: character.avatarUrl
        if (path?.startsWith("/") == true) File(path) else path
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.85f)
            .graphicsLayer {
                scaleX = scale * breathingScale
                scaleY = scale * breathingScale
                translationY = breathingY
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        when (character.modelType) {
            "2D_ANIMATED", "2D_STATIC" -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarModel)
                        .apply {
                            if (character.modelType == "2D_ANIMATED") {
                                decoderFactory(if (android.os.Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory() else GifDecoder.Factory())
                            }
                        }
                        .crossfade(true)
                        .build(),
                    contentDescription = character.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            "3D_GLTF", "3D_VRM" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("3D 模型加载中...", color = Color.White.copy(alpha = 0.5f))
                        Text(character.modelType, color = Color.White.copy(alpha = 0.3f), fontSize = 12.sp)
                    }
                }
            }
            else -> {
                Text("暂不支持该模型格式", color = Color.White)
            }
        }
        
        InteractionEffects(expression)
    }
}

@Composable
private fun InteractionDialogue(name: String, expression: String, type: String) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 30.dp, vertical = 10.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.92f),
        shadowElevation = 10.dp
    ) {
        val text = when (expression) {
            "happy" -> if (type == "head") "唔...被摸头的感觉暖暖的，就像被你保护着一样。" else "看到你这么开心，我也觉得好幸福呀。"
            "shy" -> "哎呀...突然碰那里，心跳一下子变快了嘛。"
            "surprised" -> "呀！吓了我一跳，你是故意的对不对？"
            "gift" -> "这是送给我的吗？我会好好珍惜的，嘿嘿。"
            else -> "${name} 正在温柔地注视着你。"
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
private fun InteractionActions(onGiftClick: () -> Unit, onOutfitClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        InteractionItem("送礼", Icons.Default.Redeem, Color(0xFFFF7043), onGiftClick)
        InteractionItem("换装", Icons.Default.Tune, Color(0xFF42A5F5), onOutfitClick)
    }
}

@Composable
private fun InteractionItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = color.copy(alpha = 0.2f),
            border = androidx.compose.foundation.BorderStroke(2.dp, color.copy(alpha = 0.5f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(28.dp))
            }
        }
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InteractionEffects(expression: String) {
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
}

@Composable
private fun GiftSelectionPanel(onGiftSent: (String) -> Unit) {
    val gifts = listOf(
        Triple("巧克力", "🍫", 50),
        Triple("奶茶", "🧋", 30),
        Triple("玫瑰花", "🌹", 100),
        Triple("水晶球", "🔮", 500)
    )
    
    Column(modifier = Modifier.padding(24.dp)) {
        Text("选择一份心意", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(gifts) { (name, icon, price) ->
                Card(
                    modifier = Modifier
                        .width(100.dp)
                        .clickable { onGiftSent(name) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(icon, fontSize = 32.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${price} 积分", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}
