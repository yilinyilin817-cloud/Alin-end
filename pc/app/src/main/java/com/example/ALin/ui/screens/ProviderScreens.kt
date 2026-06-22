package com.example.ALin.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ALin.R
import com.example.ALin.data.db.AIModelEntity
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.ProviderEntity
import com.example.ALin.data.db.TtsProviderEntity
import com.example.ALin.ui.components.ExpandableSettingCard
import com.example.ALin.ui.components.SettingItem
import com.example.ALin.ui.components.glassCardColor
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.ProviderViewModel
import com.example.ALin.ui.viewmodels.TtsProviderViewModel
import com.example.ALin.utils.ImageUtils
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderListScreen(
    mainViewModel: MainViewModel,
    viewModel: ProviderViewModel,
    characterViewModel: CharacterViewModel,
    ttsProviderViewModel: TtsProviderViewModel,
    onAddProvider: () -> Unit,
    onEditProvider: (ProviderEntity) -> Unit,
    onManageCharacters: () -> Unit,
    onMenuClick: () -> Unit
) {
    val providers by viewModel.allProviders.collectAsState()
    val characters by characterViewModel.allCharacters.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val localModelReady by viewModel.localModelReady.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val isDownloading by viewModel.isDownloading.collectAsState()
    val downloadStatus by viewModel.downloadStatus.collectAsState()
    val useLocalLLM by viewModel.useLocalLLM.collectAsState()
    val currentSource by viewModel.currentDownloadSource.collectAsState()

    var expandedSection by remember { mutableStateOf<String?>(null) }
    var showCharacterDialog by remember { mutableStateOf<CharacterEntity?>(null) }
    var isAddingCharacter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is ProviderViewModel.UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.nav_settings), // 设置
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.desc_menu))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // LLM Models Section
                item {
                    val isExpanded = expandedSection == "llm"
                    val provider = providers.firstOrNull()
                    ExpandableSettingCard(
                        icon = Icons.Default.ChatBubbleOutline,
                        title = stringResource(R.string.label_llm_model),
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "llm" }
                    ) {
                        LlmProviderDetail(
                            provider = provider,
                            models = if (provider != null) {
                                viewModel.getModelsByProvider(provider.id).collectAsState(initial = emptyList<AIModelEntity>()).value
                            } else emptyList(),
                            onUpdate = { viewModel.saveProvider(it) },
                            onSync = { viewModel.syncModels(it) },
                            onTest = { viewModel.testProvider(it) },
                            onAdd = onAddProvider
                        )
                    }
                }

                // Local LLM Section
                item {
                    val isExpanded = expandedSection == "local_llm"
                    ExpandableSettingCard(
                        icon = Icons.Default.SdStorage,
                        title = "本地大脑 (Gemma 4 E2B)",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "local_llm" }
                    ) {
                        LocalLlmSettings(
                            isReady = localModelReady,
                            isDownloading = isDownloading,
                            progress = downloadProgress,
                            status = downloadStatus,
                            isEnabled = useLocalLLM,
                            currentSource = currentSource,
                            onDownload = { viewModel.downloadLocalModel(it) },
                            onStop = { viewModel.stopLocalModelDownload() },
                            onDelete = { viewModel.deleteLocalModel() },
                            onToggle = { enabled -> viewModel.setUseLocalLLM(enabled) },
                            onSourceChange = { viewModel.setDownloadSource(it) }
                        )
                    }
                }

                // AI Character Management Section
                item {
                    val isExpanded = expandedSection == "characters"
                    ExpandableSettingCard(
                        icon = Icons.Default.AccountCircle,
                        title = "AI 角色管理",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "characters" }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("预置角色：", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            // Default assistant
                            val assistant = characters.find { it.id == 1L }
                            if (assistant != null) {
                                CharacterRow(
                                    assistant,
                                    onEdit = { showCharacterDialog = assistant },
                                    onDelete = {},
                                    onSelect = { characterViewModel.selectCharacter(assistant) }
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("我的自定义角色：", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                            Spacer(modifier = Modifier.height(8.dp))
                            characters.filter { it.id != 1L }.forEach { char ->
                                CharacterRow(
                                    char,
                                    onEdit = { showCharacterDialog = char },
                                    onDelete = { characterViewModel.deleteCharacter(char) },
                                    onSelect = { characterViewModel.selectCharacter(char) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            OutlinedButton(
                                onClick = { isAddingCharacter = true },
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Icon(Icons.Default.Add, null)
                                Text(" 新增 AI 角色")
                            }
                        }
                    }
                }

                // Companion Behavior Section
                item {
                    val isExpanded = expandedSection == "behavior"
                    val assistant = characters.find { it.id == 1L }

                    ExpandableSettingCard(
                        icon = Icons.Default.Favorite,
                        title = "伴侣行为设置",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "behavior" }
                    ) {
                        if (assistant != null) {
                            CompanionBehaviorSettings(
                                character = assistant,
                                onUpdate = { characterViewModel.saveCharacter(it) },
                                parallaxEnabled = mainViewModel.parallaxEnabled.value,
                                onParallaxChange = { mainViewModel.setParallaxEnabled(it) }
                            )
                        } else {
                            Box(Modifier.padding(16.dp)) { Text("未找到默认助手", color = Color.Gray) }
                        }
                    }
                }

                // TTS 语音服务配置
                item {
                    val isExpanded = expandedSection == "tts"
                    ExpandableSettingCard(
                        icon = Icons.Default.RecordVoiceOver,
                        title = "语音服务配置",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "tts" }
                    ) {
                        TtsProviderSettings(
                            viewModel = ttsProviderViewModel
                        )
                    }
                }

                // 界面显示个性化 Section
                item {
                    val isExpanded = expandedSection == "personalization"
                    ExpandableSettingCard(
                        icon = Icons.Default.Palette,
                        title = "界面显示个性化",
                        isExpanded = isExpanded,
                        onClick = { expandedSection = if (isExpanded) null else "personalization" }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            // 增加透明度设置 Slider
                            var transparency by remember { mutableFloatStateOf(mainViewModel.chatBackgroundOpacity.value) }
                            Column {
                                Text("全局聊天背景透明度: ${(transparency * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                                Slider(
                                    value = transparency,
                                    onValueChange = { transparency = it },
                                    onValueChangeFinished = {
                                        mainViewModel.setChatBackgroundOpacity(transparency)
                                    },
                                    valueRange = 0.1f..1f,
                                    steps = 19
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            // 使用重用的 ImageSettingRow 组件处理图片选择，存入持久化 Path
                            ImageSettingRow(
                                title = "自定义用户头像",
                                subtitle = "修改你在应用中显示的头像",
                                icon = Icons.Default.Face,
                                currentImagePath = mainViewModel.userAvatarPath.value,
                                onImagePicked = { path -> mainViewModel.setUserAvatar(path) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ImageSettingRow(
                                title = "全局聊天背景",
                                subtitle = "为聊天界面设置专属背景图(角色无特定背景时生效)",
                                icon = Icons.Default.Wallpaper,
                                currentImagePath = mainViewModel.chatBackgroundPath.value,
                                onImagePicked = { path -> mainViewModel.setChatBackground(path) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ImageSettingRow(
                                title = "朋友圈背景",
                                subtitle = "设置你的专属朋友圈封面",
                                icon = Icons.Default.Image,
                                currentImagePath = mainViewModel.momentsBackgroundPath.value,
                                onImagePicked = { path -> mainViewModel.setMomentsBackground(path) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isAddingCharacter) {
        AddEditCharacterDialog(
            character = null,
            onDismiss = { isAddingCharacter = false },
            onSave = { characterViewModel.saveCharacter(it); isAddingCharacter = false }
        )
    }

    if (showCharacterDialog != null) {
        AddEditCharacterDialog(
            character = showCharacterDialog,
            onDismiss = { showCharacterDialog = null },
            onSave = { characterViewModel.saveCharacter(it); showCharacterDialog = null }
        )
    }
}

// 通用的图片设置组件，支持拷贝至沙盒以解决权限丢失问题
@Composable
fun ImageSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    currentImagePath: String?, // 接收本地沙盒绝对路径
    context: Context = LocalContext.current,
    onImagePicked: (String?) -> Unit
) {
    // 准备图片选择器
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                // 保存到应用内部存储并获取路径，防止重启后 Uri 失效
                val localPath = ImageUtils.saveImageToInternalStorage(context, uri)
                onImagePicked(localPath)
            }
        }
    )

    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            if (currentImagePath != null) {
                // 显示图片预览 (Coil 支持直接加载 String 路径)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(currentImagePath)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(icon, contentDescription = null)
            }
        },
        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable {
            // 触发系统图片选择器，仅限图片
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProviderScreen(
    viewModel: ProviderViewModel,
    provider: ProviderEntity?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(provider?.name ?: "") }
    var baseUrl by remember { mutableStateOf(provider?.baseUrl ?: "") }
    var apiKey by remember { mutableStateOf(provider?.apiKey ?: "") }
    var isActive by remember { mutableStateOf(provider?.isActive ?: true) }
    var autoSync by remember { mutableStateOf(provider?.autoSync ?: true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (provider == null) "添加服务商" else "编辑服务商") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("名称 (例如: DeepSeek, OpenAI)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("https://api.example.com/v1") }
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { isActive = !isActive }
            ) {
                Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                Text("启用此服务商")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { autoSync = !autoSync }
            ) {
                Checkbox(checked = autoSync, onCheckedChange = { autoSync = it })
                Text("自动同步模型列表")
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val newProvider = provider?.copy(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        isActive = isActive,
                        autoSync = autoSync
                    ) ?: ProviderEntity(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        isActive = isActive,
                        autoSync = autoSync
                    )
                    viewModel.saveProvider(newProvider)
                    onSave()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && baseUrl.isNotBlank() && apiKey.isNotBlank()
            ) {
                Text("保存")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalLlmSettings(
    isReady: Boolean,
    isDownloading: Boolean,
    progress: Float,
    status: String,
    isEnabled: Boolean,
    currentSource: com.example.ALin.data.DownloadSource,
    onDownload: (String?) -> Unit,
    onStop: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onSourceChange: (com.example.ALin.data.DownloadSource) -> Unit
) {
    var showCustomUrlDialog by remember { mutableStateOf(false) }
    var customUrl by remember { mutableStateOf("") }
    var sourceExpanded by remember { mutableStateOf(false) }

    val isError = status.startsWith("错误") || status.startsWith("失败")
    val isPaused = status.contains("暂停")
    val showStatusCard = status.isNotBlank() && (isDownloading || isError || isPaused)

    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "让 AI 彻底运行在你的设备上。无需网络，极速响应，绝对隐私。",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        if (isReady) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Gemma 已就绪", fontWeight = FontWeight.Bold)
                            Text("已部署至本地存储", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(checked = isEnabled, onCheckedChange = onToggle)
                    }

                    if (isEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("✨ 当前优先使用本地模型推理", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("删除模型并释放空间")
                    }
                }
            }
        } else if (isDownloading) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("正在部署本地大脑...", fontWeight = FontWeight.Bold)
                        Text("${(progress * 100).toInt()}%")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = onStop,
                        modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("暂停下载")
                    }
                }
            }
        } else if (showStatusCard) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("部署反馈", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(status, fontSize = 12.sp, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { onDownload(null) },
                        modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("恢复并继续下载")
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("模型未部署", fontWeight = FontWeight.Bold)
                    Text("需要下载模型数据", fontSize = 12.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("选择下载源:", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    ExposedDropdownMenuBox(
                        expanded = sourceExpanded,
                        onExpandedChange = { sourceExpanded = !sourceExpanded },
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = currentSource.label,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        ExposedDropdownMenu(
                            expanded = sourceExpanded,
                            onDismissRequest = { sourceExpanded = false }
                        ) {
                            com.example.ALin.data.DownloadSource.values().forEach { source ->
                                DropdownMenuItem(
                                    text = { Text(source.label, fontSize = 13.sp) },
                                    onClick = {
                                        onSourceChange(source)
                                        sourceExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (currentSource == com.example.ALin.data.DownloadSource.CUSTOM) {
                                showCustomUrlDialog = true
                            } else {
                                onDownload(null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("立即下载")
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = glassCardColor(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("硬件建议", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("• 建议剩余内存 > 4GB\n• 建议存储空间 > 3GB\n• 移动端 NPU/GPU 硬件加速已启用", fontSize = 11.sp, color = Color.Gray)
            }
        }
    }

    if (showCustomUrlDialog) {
        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            title = { Text("输入下载链接", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("请输入直连的 .bin 模型文件 URL", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("https://example.com/model.bin") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customUrl.isNotBlank()) {
                            onDownload(customUrl)
                            showCustomUrlDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("开始下载") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomUrlDialog = false }) { Text("取消") }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun TtsProviderSettings(
    viewModel: TtsProviderViewModel
) {
    val providers by viewModel.allTtsProviders.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<TtsProviderEntity?>(null) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        providers.forEach { provider ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (provider.isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                provider.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                "模型: ${provider.modelId} | 声音: ${provider.voiceId}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "URL: ${provider.baseUrl}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Row {
                            IconButton(onClick = { editingProvider = provider }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Edit, "编辑", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteTtsProvider(provider) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Delete, "删除", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Test button
        if (providers.any { it.isActive }) {
            Button(
                onClick = {
                    viewModel.testTts { success, msg ->
                        testResult = Pair(success, msg)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("试听语音")
            }
        }

        testResult?.let { (success, msg) ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (success) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color(0xFFE53935).copy(alpha = 0.1f)
            ) {
                Text(
                    msg,
                    modifier = Modifier.padding(12.dp),
                    color = if (success) Color(0xFF4CAF50) else Color(0xFFE53935),
                    fontSize = 13.sp
                )
            }
        }

        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("添加 TTS 服务商")
        }
    }

    if (showAddDialog || editingProvider != null) {
        TtsProviderEditDialog(
            provider = editingProvider,
            viewModel = viewModel,
            onDismiss = { showAddDialog = false; editingProvider = null },
            onSave = { provider ->
                viewModel.saveTtsProvider(provider)
                showAddDialog = false
                editingProvider = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsProviderEditDialog(
    provider: TtsProviderEntity?,
    viewModel: TtsProviderViewModel,
    onDismiss: () -> Unit,
    onSave: (TtsProviderEntity) -> Unit
) {
    var name by remember { mutableStateOf(provider?.name ?: "OpenAI TTS") }
    var baseUrl by remember { mutableStateOf(provider?.baseUrl ?: "https://api.openai.com/v1/") }
    var apiKey by remember { mutableStateOf(provider?.apiKey ?: "") }
    var modelId by remember { mutableStateOf(provider?.modelId ?: "tts-1") }
    var voiceId by remember { mutableStateOf(provider?.voiceId ?: "alloy") }
    var speed by remember { mutableFloatStateOf(provider?.speed?.toFloat() ?: 1.0f) }
    var volume by remember { mutableFloatStateOf(provider?.volume?.toFloat() ?: 1.0f) }
    var providerType by remember { mutableIntStateOf(provider?.providerType ?: 0) }
    var isActive by remember { mutableStateOf(provider?.isActive ?: true) }
    var preset by remember { mutableStateOf(provider?.preset ?: "balance") }
    var language by remember { mutableStateOf(provider?.language ?: "auto") }
    var vivid by remember { mutableStateOf(provider?.vivid ?: false) }
    var promptId by remember { mutableStateOf(provider?.promptId ?: "") }
    var voiceExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    val syncStatus by viewModel.syncStatus.collectAsState()

    var availableVoices by remember {
        mutableStateOf(
            if (provider != null) viewModel.getAvailableVoices(provider) else emptyList<Pair<String, String>>()
        )
    }
    var availableModels by remember {
        mutableStateOf(
            if (provider != null) viewModel.getAvailableModels(provider) else emptyList<String>()
        )
    }

    LaunchedEffect(availableModels, availableVoices) {
        if (modelId.isBlank() && availableModels.isNotEmpty()) {
            modelId = availableModels.first()
        }
        if (voiceId.isBlank() && availableVoices.isNotEmpty()) {
            voiceId = availableVoices.first().first
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (provider == null) "添加 TTS 服务商" else "编辑 TTS 服务商", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    placeholder = { Text("OpenAI TTS / Azure TTS") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("API URL") },
                    placeholder = { Text("https://api.openai.com/v1/") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Provider Type Selector
                Column {
                    Text("服务类型", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = providerType == 0,
                            onClick = { 
                                providerType = 0
                                if (name == "Fish Audio TTS" || name == "悟声 TTS") name = "OpenAI TTS"
                                if (baseUrl == "https://api.fish.audio/" || baseUrl == "https://v1.wusound.cn/") baseUrl = "https://api.openai.com/v1/"
                                if (modelId == "v3.0") modelId = "tts-1"
                            },
                            label = { Text("OpenAI") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = providerType == 1,
                            onClick = { 
                                providerType = 1
                                if (name == "OpenAI TTS" || name == "悟声 TTS") name = "Fish Audio TTS"
                                if (baseUrl == "https://api.openai.com/v1/" || baseUrl == "https://v1.wusound.cn/") baseUrl = "https://api.fish.audio/"
                                if (modelId == "tts-1" || modelId == "v3.0") modelId = "fish-speech-1.5"
                            },
                            label = { Text("Fish Audio") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = providerType == 2,
                            onClick = { 
                                providerType = 2
                                if (name == "OpenAI TTS" || name == "Fish Audio TTS") name = "悟声 TTS"
                                if (baseUrl == "https://api.openai.com/v1/" || baseUrl == "https://api.fish.audio/" || baseUrl == "https://v1.wusound.cn/") baseUrl = "https://dev.wusound.cn/"
                                if (modelId == "tts-1") modelId = "v3.0"
                            },
                            label = { Text("悟声") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Model selector
                if (availableModels.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = modelExpanded,
                        onExpandedChange = { modelExpanded = !modelExpanded }
                    ) {
                        OutlinedTextField(
                            value = modelId,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("模型 ID") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = modelExpanded,
                            onDismissRequest = { modelExpanded = false }
                        ) {
                            availableModels.forEach { id ->
                                DropdownMenuItem(
                                    text = { Text(id) },
                                    onClick = { modelId = id; modelExpanded = false }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        label = { Text("模型 ID") },
                        placeholder = { Text("tts-1 / tts-1-hd") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Voice ID input
                OutlinedTextField(
                    value = voiceId,
                    onValueChange = { voiceId = it },
                    label = { 
                        Text(if (providerType == 2) "声音 ID (必填)" else "声音 ID") 
                    },
                    placeholder = { 
                        Text(
                            when(providerType) {
                                2 -> "例如：12be752a-3c9a-4c59-9012-ceeaa0f460ba"
                                1 -> "fish-audio-voice-id"
                                else -> "alloy / echo / fable / onyx / nova / shimmer"
                            }
                        ) 
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    isError = providerType == 2 && voiceId.isBlank()
                )
                if (providerType == 2 && voiceId.isBlank()) {
                    Text("悟声服务必须填写声音 ID", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                }

                // Quick select chips from synced voices
                if (availableVoices.isNotEmpty()) {
                    Text("已同步的声音（点击快速填入）：", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableVoices.chunked(3).forEach { rowVoices ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowVoices.forEach { (id, voiceName) ->
                                    AssistChip(
                                        onClick = { voiceId = id },
                                        label = { Text(voiceName, fontSize = 12.sp) },
                                        leadingIcon = if (voiceId == id) {
                                            { Icon(Icons.Default.Check, null, Modifier.size(14.dp)) }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowVoices.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Sync voices button
                if (apiKey.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val current = (provider ?: TtsProviderEntity(
                                    name = name, baseUrl = baseUrl, apiKey = apiKey
                                )).copy(
                                    name = name, baseUrl = baseUrl, apiKey = apiKey,
                                    modelId = modelId, voiceId = voiceId, speed = speed.toDouble(),
                                    volume = volume.toDouble(),
                                    isActive = isActive,
                                    preset = preset, language = language,
                                    vivid = vivid, promptId = promptId
                                )
                                viewModel.syncVoices(current) { savedId, voicePairs, models ->
                                    availableVoices = voicePairs
                                    availableModels = models
                                    if (modelId.isBlank() && models.isNotEmpty()) {
                                        modelId = models.first()
                                    }
                                    if (voiceId.isBlank() && voicePairs.isNotEmpty()) {
                                        voiceId = voicePairs.first().first
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("同步模型与语音")
                        }
                    }
                    if (syncStatus.isNotBlank()) {
                        Text(syncStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Column {
                    Text("语速: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        valueRange = 0.25f..4.0f,
                        steps = 14
                    )
                }

                // 新增：音量调节滑块
                Column {
                    Text("音量: ${"%.0f".format(volume * 100)}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        valueRange = 0.0f..1.0f,
                        steps = 10
                    )
                }

                // Wusheng-specific settings
                if (providerType == 2) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("悟声高级设置", fontWeight = FontWeight.Bold, fontSize = 13.sp)

                            Text("预设模式", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("balance" to "均衡", "creative" to "创意", "stable" to "稳定").forEach { (value, label) ->
                                    FilterChip(
                                        selected = preset == value,
                                        onClick = { preset = value },
                                        label = { Text(label, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Text("语言", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("auto" to "自动", "zh" to "中文", "en" to "英语", "ja" to "日语").forEach { (value, label) ->
                                    FilterChip(
                                        selected = language == value,
                                        onClick = { language = value },
                                        label = { Text(label, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ko" to "韩语", "yue" to "粤语", "fr" to "法语", "de" to "德语").forEach { (value, label) ->
                                    FilterChip(
                                        selected = language == value,
                                        onClick = { language = value },
                                        label = { Text(label, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { vivid = !vivid }
                            ) {
                                Checkbox(checked = vivid, onCheckedChange = { vivid = it })
                                Text("生动表达模式", fontSize = 13.sp)
                            }

                            OutlinedTextField(
                                value = promptId,
                                onValueChange = { promptId = it },
                                label = { Text("Prompt ID（可选）") },
                                placeholder = { Text("声音风格提示词ID") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isActive = !isActive }
                ) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("设为当前使用的 TTS 服务")
                }

                // Audio style tag help
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glassCardColor(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("音频标签说明", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "在角色设置中配置语音风格后，系统会自动在文本开头添加风格标签，如：(温柔)你好呀~",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "支持风格: 开心/悲伤/温柔/高冷/磁性/沙哑/甜美/东北话/四川话/粤语/唱歌 等",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "可在文本中插入 [笑] [叹气] [深呼吸] [语速加快] [低声] 等音频标签",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = provider?.copy(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        modelId = modelId,
                        voiceId = voiceId,
                        speed = speed.toDouble(),
                        volume = volume.toDouble(),
                        providerType = providerType,
                        isActive = isActive,
                        preset = preset,
                        language = language,
                        vivid = vivid,
                        promptId = promptId
                    ) ?: TtsProviderEntity(
                        name = name,
                        baseUrl = baseUrl,
                        apiKey = apiKey,
                        modelId = modelId,
                        voiceId = voiceId,
                        speed = speed.toDouble(),
                        volume = volume.toDouble(),
                        providerType = providerType,
                        isActive = isActive,
                        preset = preset,
                        language = language,
                        vivid = vivid,
                        promptId = promptId
                    )
                    onSave(entity)
                },
                enabled = name.isNotBlank() && baseUrl.isNotBlank() && apiKey.isNotBlank() && (providerType != 2 || voiceId.isNotBlank()),
                shape = RoundedCornerShape(12.dp)
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LlmProviderDetail(
    provider: ProviderEntity?,
    models: List<AIModelEntity>,
    onUpdate: (ProviderEntity) -> Unit,
    onSync: (ProviderEntity) -> Unit,
    onTest: (Long) -> Unit,
    onAdd: () -> Unit
) {
    var name by remember(provider) { mutableStateOf(provider?.name ?: "") }
    var baseUrl by remember(provider) { mutableStateOf(provider?.baseUrl ?: "") }
    var apiKey by remember(provider) { mutableStateOf(provider?.apiKey ?: "") }
    var autoSync by remember(provider) { mutableStateOf(provider?.autoSync ?: true) }
    var selectedModelId by remember(provider) { mutableStateOf(provider?.selectedModelId ?: "") }

    var expanded by remember { mutableStateOf(false) }

    val currentProvider = (provider ?: ProviderEntity(name = name.ifBlank { "Default" }, baseUrl = baseUrl, apiKey = apiKey)).copy(
        name = name,
        baseUrl = baseUrl,
        apiKey = apiKey,
        autoSync = autoSync,
        selectedModelId = selectedModelId
    )

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            leadingIcon = { Icon(Icons.Default.Domain, null, tint = Color.Gray) },
            placeholder = { Text("服务商名称") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("API URL") },
            leadingIcon = { Icon(Icons.Default.Link, null, tint = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        var showApiKey by remember { mutableStateOf(false) }

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            placeholder = { Text("API Key") },
            leadingIcon = { Icon(Icons.Default.Key, null, tint = Color.Gray) },
            trailingIcon = {
                IconButton(onClick = { showApiKey = !showApiKey }) {
                    Icon(
                        if (showApiKey) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = Color.Gray
                    )
                }
            },
            visualTransformation = if (showApiKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Sync, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.label_auto_sync), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.hint_auto_sync), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(checked = autoSync, onCheckedChange = { autoSync = it })
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedModelId.ifBlank { "请先同步模型" },
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.label_model_id_title)) },
                leadingIcon = { Icon(Icons.Default.SmartToy, null, tint = Color.Gray) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = glassCardColor(),
                    focusedContainerColor = glassCardColor()
                )
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                if (models.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("暂无模型，请手动同步") },
                        onClick = { expanded = false }
                    )
                } else {
                    models.forEach { model ->
                        DropdownMenuItem(
                            text = { Text(model.modelId) },
                            onClick = {
                                selectedModelId = model.modelId
                                onUpdate(currentProvider.copy(selectedModelId = model.modelId))
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onSync(currentProvider) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text(stringResource(R.string.btn_manual_sync))
            }

            Button(
                onClick = { onUpdate(currentProvider) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            ) {
                Text("保存配置")
            }
        }
    }
}

@Composable
fun CompanionBehaviorSettings(
    character: CharacterEntity,
    onUpdate: (CharacterEntity) -> Unit,
    parallaxEnabled: Boolean = true,
    onParallaxChange: (Boolean) -> Unit = {}
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ScreenRotation, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("视差与毛玻璃动效", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Text("关闭可提升流畅度、省电", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(checked = parallaxEnabled, onCheckedChange = onParallaxChange)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.MailOutline, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("多段式气泡回复", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Text("长回复自动拆分，像真人聊天", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = character.enableMultiBubble,
                onCheckedChange = { onUpdate(character.copy(enableMultiBubble = it)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.NotificationsNone, null, modifier = Modifier.size(20.dp), tint = Color.Gray)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("后台随机查岗", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Text("伴侣会主动发起聊天 or 通话", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = character.enableRandomCheckIn,
                onCheckedChange = { onUpdate(character.copy(enableRandomCheckIn = it)) }
            )
        }

        Text(
            "免打扰时间段（防半夜查岗）",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(top = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardColor(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TimeAdjustmentRow("开始时间", character.quietModeStart) {
                onUpdate(character.copy(quietModeStart = it))
            }
            TimeAdjustmentRow("结束时间", character.quietModeEnd) {
                onUpdate(character.copy(quietModeEnd = it))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeAdjustmentRow(label: String, time: String, onTimeChange: (String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().clickable { showDialog = true },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Surface(
            color = glassCardColor(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = time,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF3F51B5)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clickable { showDialog = true },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFFE0E0E0), CircleShape)
        )
        val hour = time.split(":").firstOrNull()?.toFloatOrNull() ?: 0f
        val progress = hour / 24f
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0.1f, 1f))
                .height(8.dp)
                .background(Color(0xFF3F51B5), CircleShape)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(12) {
                Box(modifier = Modifier.size(4.dp).background(Color.White, CircleShape))
            }
        }
    }

    if (showDialog) {
        val currentHour = time.split(":").firstOrNull()?.toIntOrNull() ?: 0
        val currentMinute = time.split(":").getOrNull(1)?.toIntOrNull() ?: 0

        val timePickerState = rememberTimePickerState(
            initialHour = currentHour,
            initialMinute = currentMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val newTime = String.format(Locale.getDefault(), "%02d:%02d", timePickerState.hour, timePickerState.minute)
                    onTimeChange(newTime)
                    showDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("取消") }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}