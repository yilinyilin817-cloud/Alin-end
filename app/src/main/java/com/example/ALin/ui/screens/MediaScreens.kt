package com.example.ALin.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.MediaItemEntity
import com.example.ALin.data.db.MediaNoteEntity
import com.example.ALin.data.db.MediaSessionEntity
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassDialogSurface
import com.example.ALin.ui.components.ScreenGradientBackground
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A4 共读/共影 - 总入口 + 列表
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaHubScreen(
    character: CharacterEntity?,
    books: List<MediaItemEntity>,
    movies: List<MediaItemEntity>,
    totalMinutes: Int,
    sessionCount: Int = 0,
    onAdd: (kind: String) -> Unit,
    onOpenItem: (MediaItemEntity) -> Unit,
    onOpenSessions: () -> Unit,
    onOpenSharedMemories: () -> Unit,
    onBack: () -> Unit
) {
    var kind by remember { mutableStateOf("book") } // book / movie
    var showAdd by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val items = if (kind == "book") books else movies
    val filteredList = if (searchQuery.isBlank()) items
        else items.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.author.contains(searchQuery, ignoreCase = true) ||
            it.tags.contains(searchQuery, ignoreCase = true)
        }

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = "共读·共影",
                    subtitle = character?.let { "与 ${it.name} 一起看世界" },
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(
                                if (showSearch) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "搜索"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "添加")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // 搜索栏
                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("搜索书名、作者、标签...") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, "清除")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                // 顶部统计
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OverviewChip("📚", "在读书", books.count { it.status == "doing" }, Modifier.weight(1f))
                    OverviewChip("🎬", "在看片", movies.count { it.status == "doing" }, Modifier.weight(1f))
                    OverviewChip("⏱️", "累计", "${totalMinutes / 60}h${totalMinutes % 60}m", Modifier.weight(1f))
                    OverviewChip("📝", "记录", sessionCount, Modifier.weight(1f))
                }

                Spacer(Modifier.height(12.dp))

                // 共同回忆入口
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSharedMemories() },
                    shape = RoundedCornerShape(16.dp),
                    elevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💝", fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("共同回忆", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("收藏的笔记与感悟", fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Icon(Icons.Default.KeyboardArrowRight, null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Tab 切换
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TabChip("📖 共读", selected = kind == "book", modifier = Modifier.weight(1f)) { kind = "book"; searchQuery = "" }
                    TabChip("🎬 共影", selected = kind == "movie", modifier = Modifier.weight(1f)) { kind = "movie"; searchQuery = "" }
                }

                Spacer(Modifier.height(16.dp))

                // 状态过滤
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("全部", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    val doing = filteredList.count { it.status == "doing" }
                    val done = filteredList.count { it.status == "done" }
                    val want = filteredList.count { it.status == "want" }
                    Text(" · 进行 $doing · 已完 $done · 想看 $want", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }

                Spacer(Modifier.height(12.dp))

                if (filteredList.isEmpty()) {
                    EmptyMediaHint(
                        kind = kind,
                        isSearching = searchQuery.isNotBlank(),
                        onAdd = { showAdd = true }
                    )
                } else {
                    // 进行中
                    val doingList = filteredList.filter { it.status == "doing" }
                    if (doingList.isNotEmpty()) {
                        Text("进行中", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                        doingList.forEach { item ->
                            MediaListItem(item, onClick = { onOpenItem(item) })
                            Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    // 想看
                    val wantList = filteredList.filter { it.status == "want" }
                    if (wantList.isNotEmpty()) {
                        Text("想看", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                        wantList.forEach { item ->
                            MediaListItem(item, onClick = { onOpenItem(item) })
                            Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    // 已完成
                    val doneList = filteredList.filter { it.status == "done" }
                    if (doneList.isNotEmpty()) {
                        Text("已完成", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                        doneList.take(10).forEach { item ->
                            MediaListItem(item, onClick = { onOpenItem(item) })
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                TextButton(onClick = onOpenSessions, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.List, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("查看全部共读/共影记录")
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }

    if (showAdd) {
        AddMediaDialog(
            defaultKind = kind,
            onDismiss = { showAdd = false },
            onConfirm = { k, title, author, total, tags, summary ->
                onAdd(k)
                showAdd = false
            }
        )
    }
}

@Composable
private fun OverviewChip(emoji: String, label: String, value: Any, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(4.dp))
            Text(value.toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .clickable { onClick() }
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}

@Composable
private fun MediaListItem(item: MediaItemEntity, onClick: () -> Unit) {
    val progress = if (item.totalUnits > 0) (item.currentUnit.toFloat() / item.totalUnits).coerceIn(0f, 1f) else 0f
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // 封面占位
            Box(
                modifier = Modifier
                    .size(56.dp, 72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(if (item.kind == "book") "📖" else "🎬", fontSize = 24.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                if (item.author.isNotBlank()) {
                    Text(item.author, fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.totalUnits > 0) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${(progress * 100).toInt()}%",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        StatusBadge(item.status)
                    }
                }
                if (item.status == "done" && item.rating > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("★".repeat(item.rating) + "☆".repeat(5 - item.rating),
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (label, color) = when (status) {
        "doing" -> "进行中" to MaterialTheme.colorScheme.primary
        "want" -> "想看" to MaterialTheme.colorScheme.tertiary
        "done" -> "已完成" to MaterialTheme.colorScheme.secondary
        else -> status to MaterialTheme.colorScheme.outline
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(label, fontSize = 10.sp, color = color)
    }
}

@Composable
private fun EmptyMediaHint(kind: String, isSearching: Boolean = false, onAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (isSearching) "🔍" else if (kind == "book") "📖" else "🎬", fontSize = 48.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                when {
                    isSearching -> "没有找到匹配的结果"
                    kind == "book" -> "还没有书,添加一本想读的书吧"
                    else -> "还没有影片,添加想看的电影吧"
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            if (!isSearching) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = onAdd) { Text("立即添加") }
            }
        }
    }
}

@Composable
private fun AddMediaDialog(
    defaultKind: String,
    onDismiss: () -> Unit,
    onConfirm: (kind: String, title: String, author: String, total: Int, tags: String, summary: String) -> Unit
) {
    var kind by remember { mutableStateOf(defaultKind) }
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }
    val unitLabel = if (kind == "book") "页" else "分钟"

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("添加${if (kind == "book") "书" else "影"}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { kind = "book" }) {
                        RadioButton(selected = kind == "book", onClick = { kind = "book" })
                        Text("📖 书")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).clickable { kind = "movie" }) {
                        RadioButton(selected = kind == "movie", onClick = { kind = "movie" })
                        Text("🎬 影")
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("标题") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(if (kind == "book") "作者" else "导演") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = total,
                    onValueChange = { total = it.filter { c -> c.isDigit() } },
                    label = { Text("总$unitLabel(可选)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )

                // 展开更多选项
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Text(if (showAdvanced) "收起" else "更多选项(标签/简介)")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (showAdvanced) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        null, modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column {
                        OutlinedTextField(
                            value = tags,
                            onValueChange = { tags = it },
                            label = { Text("标签(逗号分隔)") },
                            placeholder = { Text("如: 科幻, 冒险, 经典") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                        OutlinedTextField(
                            value = summary,
                            onValueChange = { summary = it },
                            label = { Text("简介(可选)") },
                            placeholder = { Text("简单描述一下...") },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = {
                        if (title.isNotBlank()) {
                            onConfirm(kind, title.trim(), author.trim(), total.toIntOrNull() ?: 0, tags.trim(), summary.trim())
                        }
                    }) { Text("添加") }
                }
            }
        }
    }
}

/**
 * A4 共读/共影 - 详情页(阅读/观影)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaReaderScreen(
    character: CharacterEntity?,
    item: MediaItemEntity,
    sessions: List<MediaSessionEntity>,
    notes: List<MediaNoteEntity>,
    onUpdateProgress: (unit: Int) -> Unit,
    onFinishSession: (mood: String, note: String, duration: Int) -> Unit,
    onAddNote: (unit: Int, content: String) -> Unit,
    onRate: (Int) -> Unit,
    onDelete: () -> Unit,
    onToggleSharedMemory: (noteId: Long, isShared: Boolean) -> Unit = { _, _ -> },
    onUpdateDensity: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var currentUnit by remember(item) { mutableStateOf(item.currentUnit) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val unitLabel = if (item.kind == "book") "页" else "分钟"
    val progress = if (item.totalUnits > 0) (currentUnit.toFloat() / item.totalUnits).coerceIn(0f, 1f) else 0f

    // 实时计时器
    var timerRunning by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            kotlinx.coroutines.delay(1000)
            timerSeconds++
        }
    }
    val timerMinutes = timerSeconds / 60
    val timerSecs = timerSeconds % 60

    Box(Modifier.fillMaxSize()) {
        ScreenGradientBackground()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                AccentScreenTopBar(
                    title = item.title,
                    subtitle = if (item.author.isNotBlank()) item.author else null,
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, "更多")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("删除") },
                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                onClick = { showMenu = false; onDelete() }
                            )
                        }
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
                // 头部
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = 3.dp
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(80.dp, 110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (item.kind == "book") "📖" else "🎬", fontSize = 40.sp)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            if (item.author.isNotBlank()) {
                                Text(item.author, fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                            Spacer(Modifier.height(8.dp))
                            StatusBadge(item.status)
                            if (item.totalUnits > 0) {
                                Spacer(Modifier.height(8.dp))
                                Text("进度  $currentUnit / ${item.totalUnits} $unitLabel",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 进度调节
                Text("调节进度", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 1.dp
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    val newVal = (currentUnit - 1).coerceAtLeast(0)
                                    currentUnit = newVal
                                    onUpdateProgress(newVal)
                                },
                                modifier = Modifier.size(40.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("−", fontSize = 18.sp) }
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = currentUnit.toString(),
                                onValueChange = { txt ->
                                    val v = txt.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                                    val capped = if (item.totalUnits > 0) v.coerceAtMost(item.totalUnits) else v
                                    currentUnit = capped
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val newVal = if (item.totalUnits > 0) (currentUnit + 1).coerceAtMost(item.totalUnits) else currentUnit + 1
                                    currentUnit = newVal
                                    onUpdateProgress(newVal)
                                },
                                modifier = Modifier.size(40.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("+", fontSize = 18.sp) }
                            Spacer(Modifier.width(8.dp))
                            Text(unitLabel, fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onUpdateProgress(currentUnit) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("保存进度") }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 实时计时器
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⏱️", fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (timerRunning) "计时中" else if (timerSeconds > 0) "已暂停" else "开始计时",
                                fontWeight = FontWeight.Bold, fontSize = 14.sp
                            )
                            Text(
                                String.format("%02d:%02d", timerMinutes, timerSecs),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (timerRunning) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (timerSeconds > 0 && !timerRunning) {
                            // 计时结束，可以记录
                            Button(
                                onClick = {
                                    showFinishDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text("记录本次")
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(onClick = { timerSeconds = 0 }) {
                                Icon(Icons.Default.Refresh, "重置")
                            }
                        }
                        FilledTonalButton(
                            onClick = { timerRunning = !timerRunning }
                        ) {
                            Icon(
                                if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                null, modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (timerRunning) "暂停" else "开始")
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 操作
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showFinishDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Timer, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("记录本次")
                    }
                    OutlinedButton(
                        onClick = { showNoteDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("写笔记")
                    }
                }

                // 角色弹幕密度(仅共影)
                if (item.kind == "movie") {
                    Spacer(Modifier.height(16.dp))
                    Text("角色弹幕密度", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "quiet" to "🤫 安静",
                            "normal" to "💬 正常",
                            "chatty" to "🗣️ 话痨"
                        ).forEach { (key, label) ->
                            val isSelected = item.commentDensity == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateDensity(key) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // 评分
                if (item.status == "done") {
                    Text("我的评分", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    Row {
                        for (i in 1..5) {
                            IconButton(onClick = { onRate(i) }) {
                                Icon(
                                    if (i <= item.rating) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$i 星",
                                    tint = if (i <= item.rating) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // 笔记列表
                if (notes.isNotEmpty()) {
                    val sharedCount = notes.count { it.isSharedMemory }
                    Text(
                        "笔记 (${notes.size})" + if (sharedCount > 0) " · 💝 $sharedCount 条共同回忆" else "",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = 1.dp
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            notes.forEach { n ->
                                NoteRow(n, onToggleSharedMemory = onToggleSharedMemory)
                                if (n != notes.last()) Divider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 会话记录
                if (sessions.isNotEmpty()) {
                    Text("共读/共影记录 (${sessions.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = 1.dp
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            sessions.take(5).forEach { s ->
                                SessionRow(s, unitLabel)
                                if (s != sessions.take(5).last()) Divider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showNoteDialog) {
        NoteDialog(
            unit = currentUnit,
            unitLabel = unitLabel,
            onDismiss = { showNoteDialog = false },
            onConfirm = { content ->
                onAddNote(currentUnit, content)
                showNoteDialog = false
            }
        )
    }
    if (showFinishDialog) {
        FinishSessionDialog(
            unitLabel = unitLabel,
            startUnit = if (sessions.isNotEmpty()) sessions.first().endUnit else 0,
            endUnit = currentUnit,
            onDismiss = { showFinishDialog = false },
            onConfirm = { mood, note, duration ->
                onFinishSession(mood, note, duration)
                showFinishDialog = false
            }
        )
    }
}

@Composable
private fun NoteRow(
    note: MediaNoteEntity,
    onToggleSharedMemory: (noteId: Long, isShared: Boolean) -> Unit = { _, _ -> }
) {
    val time = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(note.createdAt))
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (note.author == "user") "我" else "TA", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                color = if (note.author == "user") MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(6.dp))
            Text("· 第 ${note.unit} 段 · $time", fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
            Spacer(Modifier.weight(1f))
            // 共同回忆收藏按钮
            IconButton(
                onClick = { onToggleSharedMemory(note.id, !note.isSharedMemory) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    if (note.isSharedMemory) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (note.isSharedMemory) "取消收藏" else "收藏为共同回忆",
                    tint = if (note.isSharedMemory) Color(0xFFFF4F8B)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(note.content, fontSize = 13.sp)
    }
}

@Composable
private fun SessionRow(s: MediaSessionEntity, unitLabel: String) {
    val time = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(s.createdAt))
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$time", fontWeight = FontWeight.Medium, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            if (s.mood.isNotBlank()) {
                val (emoji, _) = moodMeta(s.mood)
                Text(emoji, fontSize = 12.sp)
            }
        }
        Text("进度 ${s.startUnit} → ${s.endUnit} $unitLabel · ${s.durationMinutes} 分钟",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        if (s.note.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(s.note, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun NoteDialog(
    unit: Int,
    unitLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var content by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("写笔记 · 第 $unit $unitLabel", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("记下你的想法...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { if (content.isNotBlank()) onConfirm(content.trim()) }) { Text("保存") }
                }
            }
        }
    }
}

@Composable
private fun FinishSessionDialog(
    unitLabel: String,
    startUnit: Int,
    endUnit: Int,
    timerMinutes: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (mood: String, note: String, duration: Int) -> Unit
) {
    var selectedMood by remember { mutableStateOf("happy") }
    var note by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf(if (timerMinutes > 0) timerMinutes.toString() else "20") }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("记录本次共读/共影", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Text("心情", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(
                        "happy" to "😊 开心",
                        "touched" to "🥺 感动",
                        "peaceful" to "🍃 平静",
                        "excited" to "✨ 兴奋",
                        "thoughtful" to "💭 沉思"
                    ).forEach { (k, label) ->
                        val isSel = selectedMood == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedMood = k }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(label, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it.filter { c -> c.isDigit() } },
                    label = { Text("本次时长(分钟)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("本次感想(可选)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text("进度: $startUnit → $endUnit $unitLabel",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { onConfirm(selectedMood, note.trim(), duration.toIntOrNull() ?: 0) }) { Text("完成") }
                }
            }
        }
    }
}

private fun moodMeta(mood: String): Pair<String, String> = when (mood) {
    "happy" -> "😊" to "开心"
    "touched" -> "🥺" to "感动"
    "peaceful" -> "🍃" to "平静"
    "excited" -> "✨" to "兴奋"
    "thoughtful" -> "💭" to "沉思"
    else -> "❓" to mood
}
