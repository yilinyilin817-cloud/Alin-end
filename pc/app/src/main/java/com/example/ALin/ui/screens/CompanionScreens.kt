package com.example.ALin.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ALin.data.CompanionScenario
import com.example.ALin.data.db.RelationshipEventEntity
import com.example.ALin.data.db.ScenarioProgressEntity
import com.example.ALin.data.db.SharedDiaryEntryEntity
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.ui.viewmodels.CompanionViewModel
import com.example.ALin.utils.AffinityUtils
import com.example.ALin.utils.MoodUtils
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CompanionHubScreen(
    viewModel: CompanionViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenInteraction: () -> Unit
) {
    val character by viewModel.activeCharacter.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("心动回忆", "共同日记", "情景剧本", "每日互动", "纪念日", "默契问答", "爱情信物", "角色日记")
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberLazyListState()
    
    // 计算滚动透明度，用于顶栏背景
    val firstItemOffset = remember { derivedStateOf { 
        if (scrollState.firstVisibleItemIndex == 0) scrollState.firstVisibleItemScrollOffset else 500 
    } }
    val topBarAlpha by animateFloatAsState(
        targetValue = (firstItemOffset.value / 300f).coerceIn(0f, 1f),
        label = "topBarAlpha"
    )

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Box {
                    // 背景模糊层，随滚动显现
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp + 48.dp) // 包含状态栏高度的估算
                            .graphicsLayer { alpha = topBarAlpha },
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        shadowElevation = 4.dp
                    ) {}
                    
                    AccentScreenTopBar(
                        title = "心动空间",
                        subtitle = character?.let { "与 ${it.name} 的故事" },
                        onBack = onBack,
                        actions = {
                            FilledTonalButton(
                                onClick = onOpenChat,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.padding(end = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.ChatBubbleOutline, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("去聊天", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }
            }
        ) { padding ->
            if (character == null) {
                EmptyCompanionState(
                    title = "暂无伴侣角色",
                    subtitle = "请先在设置中创建并选中一个角色",
                    modifier = Modifier.padding(padding)
                )
            } else {
                character?.let { activeCharacter ->
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = padding.calculateTopPadding()),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        item {
                            val headerScale by remember {
                                derivedStateOf {
                                    if (scrollState.firstVisibleItemIndex == 0) {
                                        1f + (abs(scrollState.firstVisibleItemScrollOffset).toFloat() / 2500f).coerceIn(0f, 0.12f)
                                    } else 1f
                                }
                            }

                            Box(Modifier.graphicsLayer {
                                scaleX = headerScale
                                scaleY = headerScale
                            }) {
                                CompanionHeaderCard(activeCharacter, onOpenInteraction)
                            }
                        }

                        stickyHeader {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = topBarAlpha.coerceAtLeast(0.92f)),
                                tonalElevation = 2.dp
                            ) {
                                ScrollableTabRow(
                                    selectedTabIndex = selectedTab,
                                    containerColor = Color.Transparent,
                                    edgePadding = 16.dp,
                                    divider = {},
                                    indicator = { tabPositions ->
                                        if (selectedTab < tabPositions.size) {
                                            Box(
                                                Modifier
                                                    .tabIndicatorOffset(tabPositions[selectedTab])
                                                    .height(4.dp)
                                                    .padding(horizontal = 20.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                                        ),
                                                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                                    )
                                            )
                                        }
                                    }
                                ) {
                                    tabs.forEachIndexed { index, title ->
                                        Tab(
                                            selected = selectedTab == index,
                                            onClick = { selectedTab = index },
                                            text = {
                                                Text(
                                                    title,
                                                    fontSize = 15.sp,
                                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 600.dp)
                            ) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                                    },
                                    label = "tabContent"
                                ) { targetIndex ->
                                    when (targetIndex) {
                                        0 -> TimelineTab(viewModel)
                                        1 -> DiaryTab(viewModel)
                                        2 -> ScenarioTab(viewModel, onOpenChat)
                                        3 -> DailyTasksTab(viewModel)
                                        4 -> AnniversaryTab(viewModel)
                                        5 -> CompatibilityQuizTab(viewModel)
                                        6 -> LoveTokenTab(viewModel)
                                        7 -> CharacterDiaryTab(viewModel)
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



@Composable
private fun HolidayReminderSection(viewModel: CompanionViewModel, characterName: String) {
    val holidays by viewModel.upcomingHolidays.collectAsState()
    if (holidays.isEmpty()) return

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        holidays.forEach { (holiday, daysLeft) ->
            GlassCard(
                modifier = Modifier
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📅", fontSize = 16.sp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (daysLeft == 0) "今天就是 ${holiday.name}！" else "距离 ${holiday.name} 还有 $daysLeft 天",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "你可以和 $characterName 一起：",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        holiday.suggestedActivities.take(3).forEach { activity ->
                            SuggestionChip(activity)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocationOn, 
                            null, 
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "推荐：${holiday.suggestedLocations.joinToString("、")}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionChip(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CompanionHeaderCard(character: com.example.ALin.data.db.CharacterEntity, onOpenInteraction: () -> Unit) {
    val mood = MoodUtils.moodFrom(character.moodScore, character.lastMoodEmotion)
    val affinityLevel = AffinityUtils.getLevel(character.affinity)
    val affinityTitle = remember(character.affinity) {
        affinityLevel.name
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(180.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f)
                        )
                    )
                )
        ) {
            // 背景装饰圆圈
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = 120.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(canvasWidth * 0.9f, canvasHeight * 0.2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = 80.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset(canvasWidth * 0.1f, canvasHeight * 0.8f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val avatarModel = remember(character.avatarUrl) {
                        if (character.avatarUrl?.startsWith("/") == true) File(character.avatarUrl) else character.avatarUrl
                    }
                    Surface(
                        modifier = Modifier.size(68.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        border = BorderStroke(2.5.dp, Color.White.copy(alpha = 0.6f))
                    ) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .clickable { onOpenInteraction() },
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                character.name,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    affinityTitle,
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
                            color = Color.Black.copy(alpha = 0.15f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${mood.emoji} 心情: ${mood.label}",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            "好感度",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "${character.affinity}",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val animatedAffinity by animateFloatAsState(
                        targetValue = (character.affinity % 100 / 100f).coerceIn(0.01f, 1f),
                        animationSpec = tween(1000, easing = FastOutSlowInEasing),
                        label = "affinity"
                    )
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        // 进度条背景
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                        )
                        // 进度条前景
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedAffinity)
                                .height(10.dp)
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.White, Color.White.copy(alpha = 0.7f))
                                    )
                                )
                                .shadow(4.dp, CircleShape)
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun TimelineTab(viewModel: CompanionViewModel) {
    val events by viewModel.relationshipEvents.collectAsState()
    if (events.isEmpty()) {
        EmptyCompanionState("还没有回忆", "去聊聊天、送礼物或开启剧本吧")
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        events.forEach { event ->
            TimelineEventCard(event)
        }
    }
}

@Composable
private fun TimelineEventCard(event: RelationshipEventEntity) {
    val (icon, tint) = when (event.type) {
        "AFFINITY_UP" -> "💕" to Color(0xFFE91E63)
        "GIFT" -> "🎁" to Color(0xFFFF9800)
        "MILESTONE" -> "📌" to Color(0xFF9C27B0)
        "SCENARIO" -> "🎬" to Color(0xFF3F51B5)
        "DIARY" -> "📔" to Color(0xFF009688)
        "FIRST_MEET" -> "✨" to Color(0xFFFFB300)
        else -> "💫" to MaterialTheme.colorScheme.primary
    }
    val dateStr = remember(event.timestamp) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(event.timestamp))
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, fontSize = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        GlassCard(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            elevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(event.title, fontWeight = FontWeight.Bold)
                if (event.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(event.description, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                Text(
                    dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DiaryTab(viewModel: CompanionViewModel) {
    val entries by viewModel.diaryEntries.collectAsState()
    val isLoading by viewModel.isDiaryLoading.collectAsState()
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(
            shape = RoundedCornerShape(20.dp),
            elevation = 3.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📔", fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("写下今日心声", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp),
                    placeholder = { Text("今天发生了什么？想对 TA 说什么？") },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            viewModel.addDiaryEntry(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = draft.isNotBlank() && !isLoading,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isLoading) "TA 正在回应…" else "保存并请求回应")
                }
            }
        }
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("日记本是空的，写下第一篇吧", color = Color.Gray, textAlign = TextAlign.Center)
            }
        } else {
            entries.forEach { entry ->
                DiaryEntryCard(entry)
            }
        }
    }
}

@Composable
private fun DiaryEntryCard(entry: SharedDiaryEntryEntity) {
    val dateStr = remember(entry.timestamp) {
        SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    GlassCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("我", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    Text(entry.userContent, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("TA", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary, fontSize = 12.sp)
                    if (entry.isAiPending) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("正在写回应…", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    } else {
                        Text(entry.aiContent, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenarioTab(viewModel: CompanionViewModel, onOpenChat: () -> Unit) {
    val progressList by viewModel.scenarioProgress.collectAsState()
    val scenarios by viewModel.allScenarios.collectAsState()
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categories = listOf("全部") + com.example.ALin.data.ScenarioCategory.values().map { it.displayName }
    val filtered = if (selectedCategory == null || selectedCategory == "全部") {
        scenarios
    } else {
        scenarios.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Category filter chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = (selectedCategory ?: "全部") == cat,
                    onClick = { selectedCategory = if (cat == "全部") null else cat },
                    label = { Text(cat) }
                )
            }
        }

        filtered.forEach { scenarioEntity ->
            val scenario = com.example.ALin.data.CompanionScenarios.findById(scenarioEntity.id)
            val progress = progressList.find { it.scenarioId == scenarioEntity.id }
            if (scenario != null) {
                ScenarioCard(scenario, progress, viewModel, onOpenChat)
            }
        }
    }
}

@Composable
private fun ScenarioCard(
    scenario: CompanionScenario,
    progress: ScenarioProgressEntity?,
    viewModel: CompanionViewModel,
    onOpenChat: () -> Unit
) {
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        elevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        scenario.icon,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        fontSize = 24.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(scenario.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(scenario.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
            Spacer(Modifier.height(12.dp))
            val statusText = when {
                progress?.isCompleted == true -> "已完成 · 共 ${scenario.acts.size} 幕"
                progress != null -> "进行中 · 第 ${progress.currentAct + 1}/${scenario.acts.size} 幕"
                else -> "共 ${scenario.acts.size} 幕 · 未开始"
            }
            AssistChip(
                onClick = {},
                label = { Text(statusText, fontSize = 12.sp) },
                enabled = false,
                colors = AssistChipDefaults.assistChipColors(
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    progress == null -> {
                        Button(
                            onClick = { viewModel.startScenario(scenario.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("开始剧本") }
                    }
                    progress.isCompleted -> {
                        OutlinedButton(
                            onClick = { viewModel.startScenario(scenario.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("重温") }
                    }
                    else -> {
                        Button(
                            onClick = { viewModel.advanceScenario(scenario.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("下一幕") }
                        OutlinedButton(
                            onClick = onOpenChat,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("去聊天") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTasksTab(viewModel: CompanionViewModel) {
    val tasks by viewModel.todayTasks.collectAsState()
    if (tasks.isEmpty()) {
        EmptyCompanionState("暂无任务", "今天已经很棒了，休息一下吧")
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "今日互动达成",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        tasks.forEach { task ->
            DailyTaskCard(task)
        }
    }
}

@Composable
private fun DailyTaskCard(task: com.example.ALin.data.db.DailyTaskEntity) {
    GlassCard(
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (task.isCompleted) MaterialTheme.colorScheme.primary 
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        when (task.type) {
                            "CHAT" -> "💬"
                            "DIARY" -> "📔"
                            "LIKE_MOMENT" -> "💖"
                            "SCENARIO" -> "🎬"
                            else -> "✨"
                        },
                        fontSize = 18.sp
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
                Text(task.description, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                if (!task.isCompleted) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { task.currentCount / task.targetCount.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    )
                }
            }
            if (task.isCompleted) {
                Text(
                    "+${task.rewardAffinity} 💞",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyCompanionState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(100.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("💝", fontSize = 52.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            title, 
            fontWeight = FontWeight.ExtraBold, 
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// ======== 纪念日标签页 ========

@Composable
private fun AnniversaryTab(viewModel: CompanionViewModel) {
    val character by viewModel.activeCharacter.collectAsState()
    val characterId = character?.id ?: return
    val context = LocalContext.current
    val repo = (context.applicationContext as com.example.ALin.AlinApplication).repository
    val anniversaries by repo.getAnniversaries(characterId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("📅 我们的纪念日", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = { showAddDialog = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加", fontSize = 12.sp)
            }
        }
        if (anniversaries.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("💕", fontSize = 48.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("还没有纪念日", color = Color.Gray)
                    Text("添加你们的专属纪念日吧", fontSize = 12.sp, color = Color.Gray.copy(alpha = 0.6f))
                }
            }
        }
        anniversaries.forEach { anniversary ->
            val daysUntil = try {
                val target = dateFormat.parse(anniversary.date) ?: throw IllegalArgumentException("Invalid date")
                val today = Calendar.getInstance()
                val targetCal = Calendar.getInstance().apply { time = target; set(Calendar.YEAR, today.get(Calendar.YEAR)) }
                if (targetCal.before(today)) targetCal.add(Calendar.YEAR, 1)
                ((targetCal.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
            } catch (e: Exception) { -1 }

            GlassCard() {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text(anniversary.icon, fontSize = 24.sp) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(anniversary.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        if (anniversary.description.isNotBlank()) {
                            Text(anniversary.description, fontSize = 12.sp, color = Color.Gray, maxLines = 1)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (daysUntil >= 0) {
                            Text(
                                if (daysUntil == 0) "🎉 今天！" else "$daysUntil 天",
                                fontWeight = FontWeight.Bold,
                                fontSize = if (daysUntil == 0) 16.sp else 18.sp,
                                color = if (daysUntil == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Text(anniversary.date, fontSize = 11.sp, color = Color.Gray.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        val icons = listOf("💕", "🎉", "🎂", "🌟", "💍", "🏠", "✈️", "🎓")
        var selectedIcon by remember { mutableStateOf("💕") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加纪念日") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("日期 (yyyy-MM-dd)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("描述（可选）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(icons) { icon ->
                            Surface(modifier = Modifier.size(36.dp).clickable { selectedIcon = icon }, shape = CircleShape, color = if (selectedIcon == icon) MaterialTheme.colorScheme.primaryContainer else Color.Transparent) {
                                Box(contentAlignment = Alignment.Center) { Text(icon, fontSize = 18.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && date.isNotBlank()) {
                        scope.launch {
                            repo.insertAnniversary(com.example.ALin.data.db.AnniversaryEntity(
                                characterId = characterId, title = title, date = date, type = "CUSTOM", description = desc, icon = selectedIcon
                            ))
                        }
                        showAddDialog = false
                    }
                }) { Text("添加") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("取消") } }
        )
    }
}

// ======== 默契问答标签页 ========

@Composable
private fun CompatibilityQuizTab(viewModel: CompanionViewModel) {
    val character by viewModel.activeCharacter.collectAsState()
    val characterId = character?.id ?: return
    val context = LocalContext.current
    val repo = (context.applicationContext as com.example.ALin.AlinApplication).repository

    var quiz by remember { mutableStateOf<com.example.ALin.data.db.CompatibilityQuizEntity?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(characterId) {
        try {
            isLoading = true
            quiz = repo.getOrCreateQuiz(characterId)
            correctCount = repo.getQuizCorrectCount(characterId)
            totalCount = repo.getQuizTotalCount(characterId)
        } catch (_: Exception) {} finally {
            isLoading = false
        }
    }

    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().padding(16.dp)) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (quiz != null) {
            val q = quiz ?: return@Box
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlassCard(
                    elevation = 3.dp
                ) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🧠", fontSize = 28.sp)
                            Spacer(Modifier.width(8.dp))
                            Text("每日默契问答", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)) {
                            Text("答对 +10 好感度", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(q.question, fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))

                        val options = listOf("A" to q.optionA, "B" to q.optionB, "C" to q.optionC, "D" to q.optionD)
                        options.forEach { (key, value) ->
                            val isAnswered = q.userAnswer != null
                            val isSelected = q.userAnswer == key
                            val isCorrectAnswer = q.correctAnswer == key
                            val bgColor = when {
                                !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                isCorrectAnswer -> Color(0xFF4CAF50).copy(alpha = 0.2f)
                                isSelected -> Color(0xFFF44336).copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(enabled = !isAnswered) {
                                    scope.launch {
                                        repo.submitQuizAnswer(q, key)
                                        quiz = q.copy(userAnswer = key, isCorrect = q.correctAnswer == key)
                                        correctCount = repo.getQuizCorrectCount(characterId)
                                        totalCount = repo.getQuizTotalCount(characterId)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), modifier = Modifier.size(28.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Text(key, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(value, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    if (isAnswered && isCorrectAnswer) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        if (q.userAnswer != null) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                if (q.isCorrect) "🎉 答对了！好感度 +10" else "😢 答错了，正确答案是 ${q.correctAnswer}",
                                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                color = if (q.isCorrect) Color(0xFF4CAF50) else Color(0xFFF44336)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                GlassCard(
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$totalCount", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                            Text("总答题", fontSize = 12.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$correctCount", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF4CAF50))
                            Text("答对", fontSize = 12.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val rate = if (totalCount > 0) (correctCount * 100 / totalCount) else 0
                            Text("$rate%", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.tertiary)
                            Text("正确率", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun LoveTokenTab(viewModel: CompanionViewModel) {
    val character by viewModel.activeCharacter.collectAsState()
    val characterId = character?.id ?: return
    val context = LocalContext.current
    val repo = (context.applicationContext as com.example.ALin.AlinApplication).repository
    val tokens by repo.getLoveTokens(characterId).collectAsState(initial = emptyList())

    LaunchedEffect(characterId) { try { repo.checkAndAwardLoveTokens(characterId) } catch (_: Exception) {} }

    if (tokens.isEmpty()) {
        EmptyCompanionState("还没有信物", "提升好感度可以解锁专属信物")
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("已收集 ${tokens.size} 件信物", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 4.dp))
        
        tokens.forEach { token ->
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
            GlassCard(
                shape = RoundedCornerShape(18.dp),
                elevation = 3.dp
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(14.dp), color = rarityColor.copy(alpha = 0.15f), modifier = Modifier.size(50.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text(token.icon, fontSize = 26.sp) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(token.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = rarityColor.copy(alpha = 0.15f)) {
                                Text(rarityName, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = rarityColor, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(token.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterDiaryTab(viewModel: CompanionViewModel) {
    val character by viewModel.activeCharacter.collectAsState()
    val characterId = character?.id ?: return
    val context = LocalContext.current
    val repo = (context.applicationContext as com.example.ALin.AlinApplication).repository
    val diaries by repo.getCharacterDiaries(characterId).collectAsState(initial = emptyList())
    var isGenerating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (diaries.isEmpty() && !isGenerating) {
        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("�", fontSize = 48.sp)
                Spacer(Modifier.height(16.dp))
                Text("还没有日记", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("让 TA 写一篇日记吧", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        isGenerating = true
                        scope.launch {
                            repo.generateCharacterDiary(characterId)
                            isGenerating = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) { Text("生成日记") }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${character?.name ?: "TA"} 的日记", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            FilledTonalButton(
                onClick = {
                    isGenerating = true
                    scope.launch {
                        repo.generateCharacterDiary(characterId)
                        isGenerating = false
                    }
                },
                enabled = !isGenerating,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                if (isGenerating) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("生成", fontSize = 12.sp)
            }
        }
        
        diaries.forEach { diary ->
            val dateStr = remember(diary.timestamp) {
                java.text.SimpleDateFormat("MM月dd日 HH:mm", java.util.Locale.getDefault()).format(java.util.Date(diary.timestamp))
            }
            GlassCard(shape = RoundedCornerShape(18.dp), elevation = 2.dp) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(diary.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text("${diary.mood}", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(dateStr, fontSize = 11.sp, color = Color.Gray.copy(alpha = 0.5f))
                    Spacer(Modifier.height(8.dp))
                    Text(diary.content, fontSize = 14.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                }
            }
        }
    }
}
