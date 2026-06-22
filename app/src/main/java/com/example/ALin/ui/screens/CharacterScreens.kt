package com.example.ALin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.CharacterSkillEntity
import com.example.ALin.data.db.CharacterTemplateEntity
import com.example.ALin.data.db.PersonalityTagEntity
import com.example.ALin.data.db.PromptTemplateEntity
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.GlassDialogSurface
import com.example.ALin.ui.viewmodels.CharacterViewModel
import com.example.ALin.utils.ImageUtils
import com.example.ALin.ui.theme.DesignTokens

@Composable
fun CharacterRow(
    character: CharacterEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelect: () -> Unit,
    onDetail: () -> Unit = {}
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除角色", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
            text = { Text("确定要删除 \"${character.name}\" 吗？删除后无法恢复。", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CharacterAvatar(character.avatarUrl, size = 52.dp, showHalo = character.isActive)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                character.name, 
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                character.personality, 
                style = MaterialTheme.typography.bodyMedium, 
                color = MaterialTheme.colorScheme.onSurfaceVariant, 
                maxLines = 1
            )
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDetail) {
                Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
            if (character.id != 1L) {
                IconButton(onClick = onEdit) { 
                    Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), modifier = Modifier.size(22.dp)) 
                }
                IconButton(onClick = { showDeleteDialog = true }) { 
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(22.dp)) 
                }
            }
            
            Spacer(modifier = Modifier.width(4.dp))
            
            if (character.isActive) {
                Icon(
                    Icons.Default.CheckCircle, 
                    null, 
                    tint = MaterialTheme.colorScheme.primary, 
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    Icons.Default.RadioButtonUnchecked, 
                    null, 
                    tint = MaterialTheme.colorScheme.outlineVariant, 
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun CharacterAvatar(avatarUrl: String?, size: androidx.compose.ui.unit.Dp, showHalo: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_halo")
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    Box(
        modifier = Modifier
            .size(if (showHalo) size + 8.dp else size)
            .then(
                if (showHalo) {
                    Modifier
                        .scale(haloScale)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = haloAlpha * 0.4f),
                            CircleShape
                        )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                val model = remember(avatarUrl) {
                    if (avatarUrl.startsWith("/")) {
                        java.io.File(avatarUrl)
                    } else {
                        avatarUrl
                    }
                }
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("😊", fontSize = (size.value * 0.6f).sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCharacterDialog(
    character: CharacterEntity?,
    onDismiss: () -> Unit,
    onSave: (CharacterEntity) -> Unit
) {
    var name by remember { mutableStateOf(character?.name ?: "") }
    var personality by remember { mutableStateOf(character?.personality ?: "") }
    var avatarUri by remember { mutableStateOf<Uri?>(character?.avatarUrl?.let { Uri.parse(it) }) }
    var useLocalLlm by remember { mutableStateOf(character?.useLocalLlm ?: false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(32.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(vertical = 28.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (character == null) "新增 AI 角色" else "修改 AI 角色",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.align(Alignment.Start)
                )
                
                Spacer(modifier = Modifier.height(28.dp))

                // Avatar Section
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = DesignTokens.shadowAmbientLight,
                            spotColor = DesignTokens.shadowSpotLight
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .clickable { 
                            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CharacterAvatar(avatarUri?.toString(), size = 90.dp)
                    
                    // Overlaid edit icon
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                
                Text(
                    text = if (character == null) "上传头像" else "更换头像",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clickable { 
                            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                )

                Spacer(modifier = Modifier.height(32.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    focusedLabelColor = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("角色名称", fontSize = 14.sp) },
                    placeholder = { Text("给角色起个好听的名字", fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = personality,
                    onValueChange = { personality = it },
                    label = { Text("性格设定", fontSize = 14.sp) },
                    placeholder = { Text("描述角色的性格、说话方式等...", fontSize = 14.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .clickable { useLocalLlm = !useLocalLlm }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SdStorage, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("使用本地模型 (Gemma)", fontSize = 14.sp)
                    }
                    Switch(
                        checked = useLocalLlm,
                        onCheckedChange = { useLocalLlm = it },
                        modifier = Modifier.scale(0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    
                    Button(
                        onClick = {
                            val currentUri = avatarUri
                            val finalAvatarUrl = if (currentUri != null && currentUri.scheme == "content") {
                                ImageUtils.saveImageToInternalStorage(context, currentUri) ?: character?.avatarUrl
                            } else {
                                currentUri?.toString() ?: character?.avatarUrl
                            }
                            
                            onSave(
                                (character ?: CharacterEntity(name = "", personality = "", systemPrompt = "")).copy(
                                    name = name,
                                    personality = personality,
                                    systemPrompt = personality,
                                    avatarUrl = finalAvatarUrl,
                                    useLocalLlm = useLocalLlm
                                )
                            )
                        },
                        enabled = name.isNotBlank() && personality.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(if (character == null) "立即创建" else "保存修改", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterListScreen(
    viewModel: CharacterViewModel,
    onAddCharacter: () -> Unit,
    onEditCharacter: (CharacterEntity) -> Unit,
    onChat: (CharacterEntity) -> Unit,
    onDetail: (CharacterEntity) -> Unit,
    onTemplates: () -> Unit,
    onBack: () -> Unit
) {
    val characters by viewModel.allCharacters.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("AI 角色管理") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onTemplates) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = "角色模板")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCharacter) {
                Icon(Icons.Default.Add, contentDescription = "新增角色")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(characters) { character ->
                CharacterRow(
                    character = character,
                    onEdit = { onEditCharacter(character) },
                    onDelete = { viewModel.deleteCharacter(character) },
                    onSelect = { viewModel.selectCharacter(character) },
                    onDetail = { onDetail(character) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCharacterScreen(
    viewModel: CharacterViewModel,
    character: CharacterEntity?,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(character?.name ?: "") }
    var personality by remember { mutableStateOf(character?.personality ?: "") }
    var avatarUri by remember { mutableStateOf<Uri?>(character?.avatarUrl?.let { Uri.parse(it) }) }
    var useLocalLlm by remember { mutableStateOf(character?.useLocalLlm ?: false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            avatarUri = uri
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        if (character == null) "新增 AI 角色" else "编辑 AI 角色",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard(
                modifier = Modifier
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                ambientColor = DesignTokens.shadowAmbientLight,
                                spotColor = DesignTokens.shadowSpotLight
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable {
                                launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CharacterAvatar(avatarUri?.toString(), size = 80.dp)
                        Box(
                            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PhotoCamera, null, tint = Color.White.copy(alpha = 0.7f))
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(20.dp))
                    
                    Column {
                        Text(
                            if (character == null) "设置角色头像" else "更换当前头像",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "点击左侧圆形区域选择图片",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("角色名称") },
                placeholder = { Text("给TA起一个名字") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = personality,
                onValueChange = { personality = it },
                label = { Text("行为设定 / 性格") },
                placeholder = { Text("详细描述角色的身份、性格、和用户的关系等，这会直接影响AI的回复风格。") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .clickable { useLocalLlm = !useLocalLlm }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SdStorage, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("优先使用本地模型 (Gemma)", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = useLocalLlm,
                    onCheckedChange = { useLocalLlm = it }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    val currentUri = avatarUri
                    val finalAvatarUrl = if (currentUri != null && currentUri.scheme == "content") {
                        ImageUtils.saveImageToInternalStorage(context, currentUri) ?: character?.avatarUrl
                    } else {
                        currentUri?.toString() ?: character?.avatarUrl
                    }

                    viewModel.saveCharacter(
                        (character ?: CharacterEntity(name = "", personality = "", systemPrompt = "")).copy(
                            name = name,
                            personality = personality,
                            systemPrompt = personality,
                            avatarUrl = finalAvatarUrl,
                            useLocalLlm = useLocalLlm
                        )
                    )
                    onSave()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = DesignTokens.shadowAmbientLight,
                        spotColor = DesignTokens.shadowSpotLight
                    ),
                enabled = name.isNotBlank() && personality.isNotBlank(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("完成并保存", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ======== 角色详情页（增强版） ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDetailScreen(
    viewModel: CharacterViewModel,
    character: CharacterEntity,
    onBack: () -> Unit,
    onEditCharacter: (CharacterEntity) -> Unit,
    onOpenPromptEditor: (CharacterEntity) -> Unit
) {
    val skills by viewModel.characterSkills.collectAsState()
    val tags by viewModel.personalityTags.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("技能", "性格标签", "信息")

    LaunchedEffect(character.id) {
        viewModel.setSelectedCharacter(character.id)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(character.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditCharacter(character) }) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑")
                    }
                    IconButton(onClick = { onOpenPromptEditor(character) }) {
                        Icon(Icons.Default.Code, contentDescription = "提示词编辑")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 角色头部卡片
            CharacterHeaderCard(character)

            // Tab栏
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            // Tab内容
            when (selectedTab) {
                0 -> SkillManagementTab(viewModel = viewModel, characterId = character.id)
                1 -> PersonalityTagTab(viewModel = viewModel, characterId = character.id)
                2 -> CharacterInfoTab(character = character)
            }
        }
    }
}

@Composable
private fun CharacterHeaderCard(character: CharacterEntity) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CharacterAvatar(character.avatarUrl, size = 72.dp, showHalo = character.isActive)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    character.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    character.personality,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatChip("好感度", "${character.affinity}")
                    StatChip("心情", "${character.moodScore}")
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CharacterInfoTab(character: CharacterEntity) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            InfoSection("基础信息") {
                InfoRow("名称", character.name)
                InfoRow("性格", character.personality)
                InfoRow("好感度等级", when {
                    character.affinity >= 90 -> "命定之人"
                    character.affinity >= 60 -> "亲密伴侣"
                    character.affinity >= 30 -> "暧昧好友"
                    else -> "普通熟人"
                })
                InfoRow("心情状态", "${character.lastMoodEmotion} (${character.moodScore}/100)")
            }
        }
        item {
            InfoSection("语音设置") {
                InfoRow("语音回复", if (character.enableVoiceReply) "开启" else "关闭")
                InfoRow("仅语音模式", if (character.enableVoiceOnlyMode) "开启" else "关闭")
                if (character.voiceStyle.isNotBlank()) InfoRow("语音风格", character.voiceStyle)
            }
        }
        item {
            InfoSection("伴侣设置") {
                InfoRow("多气泡模式", if (character.enableMultiBubble) "开启" else "关闭")
                InfoRow("随机签到", if (character.enableRandomCheckIn) "开启" else "关闭")
                InfoRow("上下文限制", "${character.contextLimit} 条")
                InfoRow("长上下文", if (character.enableLongContext) "开启" else "关闭")
                InfoRow("安静模式", "${character.quietModeStart} - ${character.quietModeEnd}")
            }
        }
        item {
            InfoSection("作息同步") {
                InfoRow("同步作息", if (character.scheduleEnabled) "开启" else "关闭")
                if (character.scheduleEnabled) {
                    val wakeH = character.scheduleWakeMinutes / 60
                    val wakeM = character.scheduleWakeMinutes % 60
                    val sleepH = character.scheduleSleepMinutes / 60
                    val sleepM = character.scheduleSleepMinutes % 60
                    InfoRow("角色起床", String.format("%02d:%02d", wakeH, wakeM))
                    InfoRow("角色就寝", String.format("%02d:%02d", sleepH, sleepM))
                    InfoRow("反向提醒", if (character.scheduleRemindEnabled) "开启" else "关闭")
                    InfoRow("共眠联动", if (character.sleepLinkEnabled) "开启" else "关闭")
                }
            }
        }
    }
}

@Composable
private fun InfoSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

// ======== 技能管理 Tab ========

private val skillCategories = listOf(
    "LIFE" to Pair("🏠", "生活"),
    "SOCIAL" to Pair("💬", "社交"),
    "ACADEMIC" to Pair("📚", "学术"),
    "ART" to Pair("🎨", "艺术"),
    "SPORT" to Pair("⚽", "运动"),
    "TECH" to Pair("💻", "科技"),
    "EMOTION" to Pair("💖", "情感"),
    "OTHER" to Pair("⭐", "其他")
)

private val effectTypes = listOf(
    "STYLE" to "回复风格",
    "KNOWLEDGE" to "知识注入",
    "BEHAVIOR" to "行为触发",
    "MOOD" to "情绪影响"
)

@Composable
private fun SkillManagementTab(viewModel: CharacterViewModel, characterId: Long) {
    val skills by viewModel.characterSkills.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<CharacterSkillEntity?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filteredSkills = if (selectedCategory != null) {
        skills.filter { it.category == selectedCategory }
    } else {
        skills
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 分类筛选
        ScrollableTabRow(
            selectedTabIndex = skillCategories.indexOfFirst { it.first == selectedCategory }.let { if (it < 0) 0 else it + 1 },
            modifier = Modifier.fillMaxWidth(),
            edgePadding = 8.dp
        ) {
            Tab(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                text = { Text("全部", fontSize = 13.sp) }
            )
            skillCategories.forEach { (key, value) ->
                Tab(
                    selected = selectedCategory == key,
                    onClick = { selectedCategory = if (selectedCategory == key) null else key },
                    text = { Text("${value.first} ${value.second}", fontSize = 13.sp) }
                )
            }
        }

        if (filteredSkills.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("暂无技能", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("点击右下角 + 添加第一个技能", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredSkills) { skill ->
                    SkillCard(
                        skill = skill,
                        onEdit = { editingSkill = skill },
                        onDelete = { viewModel.deleteSkill(skill) },
                        onTrigger = { viewModel.triggerSkill(skill.id, characterId, "MANUAL") }
                    )
                }
            }
        }

        // 添加按钮
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.End)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "添加技能")
        }
    }

    if (showAddDialog) {
        AddEditSkillDialog(
            skill = null,
            characterId = characterId,
            onDismiss = { showAddDialog = false },
            onSave = { viewModel.addSkill(it); showAddDialog = false }
        )
    }

    editingSkill?.let { skill ->
        AddEditSkillDialog(
            skill = skill,
            characterId = characterId,
            onDismiss = { editingSkill = null },
            onSave = { viewModel.updateSkill(it); editingSkill = null }
        )
    }
}

@Composable
private fun SkillCard(
    skill: CharacterSkillEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTrigger: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val categoryInfo = skillCategories.find { it.first == skill.category }?.second ?: Pair("⭐", "其他")
    val xpProgress = if (skill.xpToNextLevel > 0) skill.currentXp.toFloat() / skill.xpToNextLevel else 0f

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除技能") },
            text = { Text("确定要删除技能 \"${skill.name}\" 吗？") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("删除")
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("取消") } }
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (skill.isUnlocked)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 技能图标
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(skill.icon, fontSize = 24.sp)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(skill.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                "Lv.${skill.level}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                "${categoryInfo.first} ${categoryInfo.second}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (skill.description.isNotBlank()) {
                        Text(
                            skill.description,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
                // 操作按钮
                Column {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                    }
                }
            }

            // 经验条
            if (skill.level < 10) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "${skill.currentXp}/${skill.xpToNextLevel} XP",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text("✨ 已满级", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            // 触发关键词
            if (skill.triggerKeywords.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "触发词: ${skill.triggerKeywords}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 效果类型
            if (skill.effectDescription.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ElectricBolt, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "[${effectTypes.find { it.first == skill.effectType }?.second ?: skill.effectType}] ${skill.effectDescription}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 手动触发按钮
            if (skill.isUnlocked && skill.level < 10) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onTrigger,
                    modifier = Modifier.align(Alignment.End),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("手动触发 +XP", fontSize = 12.sp)
                }
            }

            // 未解锁提示
            if (!skill.isUnlocked) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "需要好感度 ${skill.unlockAffinity} 解锁",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// ======== 添加/编辑技能对话框 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditSkillDialog(
    skill: CharacterSkillEntity?,
    characterId: Long,
    onDismiss: () -> Unit,
    onSave: (CharacterSkillEntity) -> Unit
) {
    var name by remember { mutableStateOf(skill?.name ?: "") }
    var category by remember { mutableStateOf(skill?.category ?: "LIFE") }
    var description by remember { mutableStateOf(skill?.description ?: "") }
    var icon by remember { mutableStateOf(skill?.icon ?: "⭐") }
    var triggerKeywords by remember { mutableStateOf(skill?.triggerKeywords ?: "") }
    var effectType by remember { mutableStateOf(skill?.effectType ?: "STYLE") }
    var effectDescription by remember { mutableStateOf(skill?.effectDescription ?: "") }
    var effectPrompt by remember { mutableStateOf(skill?.effectPrompt ?: "") }
    var unlockAffinity by remember { mutableStateOf(skill?.unlockAffinity?.toString() ?: "0") }
    var showIconPicker by remember { mutableStateOf(false) }

    val icons = listOf("⭐", "🍳", "📖", "🎵", "🎨", "⚽", "💻", "💬", "🧠", "💖", "🎭", "📸", "✈️", "🎮", "🔬", "📝", "🎤", "🎬", "🏋️", "🧘", "🌱", "☕", "🍰", "🎸", "🎹", "🖌️", "📷", "🎯", "🧩", "🔮")

    if (showIconPicker) {
        AlertDialog(
            onDismissRequest = { showIconPicker = false },
            title = { Text("选择图标") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(icons.size) { index ->
                        Surface(
                            modifier = Modifier
                                .clickable { icon = icons[index]; showIconPicker = false }
                                .padding(4.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (icon == icons[index]) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                icons[index],
                                modifier = Modifier.padding(8.dp),
                                fontSize = 24.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showIconPicker = false }) { Text("取消") } }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    if (skill == null) "添加技能" else "编辑技能",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(20.dp))

                // 图标选择
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { showIconPicker = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(icon, fontSize = 28.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("点击更换图标", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(16.dp))

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("技能名称") },
                    placeholder = { Text("如：烹饪、唱歌、编程...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 分类选择
                Text("分类", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(100.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(skillCategories.size) { index ->
                        val (key, value) = skillCategories[index]
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text("${value.first}${value.second}", fontSize = 12.sp) },
                            modifier = Modifier.height(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("技能描述") },
                    placeholder = { Text("描述这个技能的效果...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = triggerKeywords,
                    onValueChange = { triggerKeywords = it },
                    label = { Text("触发关键词") },
                    placeholder = { Text("逗号分隔，如：做饭,烹饪,下厨") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 效果类型
                Text("效果类型", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    effectTypes.forEach { (key, label) ->
                        FilterChip(
                            selected = effectType == key,
                            onClick = { effectType = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = effectDescription,
                    onValueChange = { effectDescription = it },
                    label = { Text("效果描述") },
                    placeholder = { Text("技能触发时的效果说明") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = effectPrompt,
                    onValueChange = { effectPrompt = it },
                    label = { Text("效果提示词") },
                    placeholder = { Text("注入到系统提示词中的内容") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = unlockAffinity,
                    onValueChange = { unlockAffinity = it.filter { c -> c.isDigit() } },
                    label = { Text("解锁好感度门槛") },
                    placeholder = { Text("0 = 默认解锁") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val base = skill ?: CharacterSkillEntity(
                                characterId = characterId,
                                name = "",
                                category = "LIFE"
                            )
                            onSave(
                                base.copy(
                                    name = name,
                                    category = category,
                                    description = description,
                                    icon = icon,
                                    triggerKeywords = triggerKeywords,
                                    effectType = effectType,
                                    effectDescription = effectDescription,
                                    effectPrompt = effectPrompt,
                                    unlockAffinity = unlockAffinity.toIntOrNull() ?: 0,
                                    isUnlocked = (unlockAffinity.toIntOrNull() ?: 0) == 0
                                )
                            )
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (skill == null) "添加" else "保存")
                    }
                }
            }
        }
    }
}

// ======== 性格标签 Tab ========

private val tagCategories = listOf(
    "TEMPERAMENT" to Pair("🎭", "气质"),
    "SPEAKING_STYLE" to Pair("💬", "说话风格"),
    "EMOTIONAL" to Pair("💖", "情感"),
    "INTEREST" to Pair("🎯", "兴趣")
)

private val presetTags = mapOf(
    "TEMPERAMENT" to listOf("温柔", "活泼", "高冷", "傲娇", "天然呆", "腹黑", "元气", "治愈", "优雅", "帅气"),
    "SPEAKING_STYLE" to listOf("甜蜜", "俏皮", "直率", "文艺", "幽默", "简洁", "啰嗦", "毒舌", "温柔", "正式"),
    "EMOTIONAL" to listOf("体贴", "善解人意", "敏感", "坚强", "乐观", "悲观", "热情", "冷淡", "细腻", "大方"),
    "INTEREST" to listOf("音乐", "电影", "阅读", "运动", "美食", "旅行", "游戏", "动漫", "科技", "艺术")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalityTagTab(viewModel: CharacterViewModel, characterId: Long) {
    val tags by viewModel.personalityTags.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (tags.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Style,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("暂无性格标签", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("添加性格标签来定义角色的个性特点", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tagCategories.forEach { (catKey, catValue) ->
                    val catTags = tags.filter { it.tagCategory == catKey }
                    if (catTags.isNotEmpty()) {
                        item {
                            Text(
                                "${catValue.first} ${catValue.second}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                catTags.forEach { tag ->
                                    TagChip(
                                        tag = tag,
                                        onDelete = { viewModel.deletePersonalityTag(tag) },
                                        onIntensityChange = { newIntensity ->
                                            viewModel.updatePersonalityTag(tag.copy(intensity = newIntensity))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 添加按钮
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.End)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "添加标签")
        }
    }

    if (showAddDialog) {
        AddPersonalityTagDialog(
            characterId = characterId,
            onDismiss = { showAddDialog = false },
            onSave = { viewModel.addPersonalityTag(it); showAddDialog = false }
        )
    }
}

@Composable
private fun TagChip(
    tag: PersonalityTagEntity,
    onDelete: () -> Unit,
    onIntensityChange: (Int) -> Unit
) {
    var showIntensityDialog by remember { mutableStateOf(false) }

    if (showIntensityDialog) {
        AlertDialog(
            onDismissRequest = { showIntensityDialog = false },
            title = { Text("调整强度: ${tag.tagName}") },
            text = {
                Column {
                    Text("当前强度: ${tag.intensity}/5")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..5).forEach { level ->
                            FilterChip(
                                selected = tag.intensity == level,
                                onClick = { onIntensityChange(level); showIntensityDialog = false },
                                label = { Text("★".repeat(level)) }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showIntensityDialog = false }) { Text("取消") } }
        )
    }

    Surface(
        modifier = Modifier.clickable { showIntensityDialog = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tag.tagName, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.width(4.dp))
            Text("★".repeat(tag.intensity), fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                Icons.Default.Close,
                null,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onDelete() },
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddPersonalityTagDialog(
    characterId: Long,
    onDismiss: () -> Unit,
    onSave: (PersonalityTagEntity) -> Unit
) {
    var tagName by remember { mutableStateOf("") }
    var tagCategory by remember { mutableStateOf("TEMPERAMENT") }
    var intensity by remember { mutableIntStateOf(3) }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("添加性格标签", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(20.dp))

                // 分类选择
                Text("分类", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagCategories.forEach { (key, value) ->
                        FilterChip(
                            selected = tagCategory == key,
                            onClick = { tagCategory = key; tagName = "" },
                            label = { Text("${value.first} ${value.second}", fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 预设标签
                val presets = presetTags[tagCategory] ?: emptyList()
                Text("快速选择", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = tagName == preset,
                            onClick = { tagName = preset },
                            label = { Text(preset, fontSize = 13.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 自定义输入
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )

                OutlinedTextField(
                    value = tagName,
                    onValueChange = { tagName = it },
                    label = { Text("自定义标签名") },
                    placeholder = { Text("或输入自定义标签...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 强度选择
                Text("强度: ${"★".repeat(intensity)}${"☆".repeat(5 - intensity)}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Slider(
                    value = intensity.toFloat(),
                    onValueChange = { intensity = it.toInt() },
                    valueRange = 1f..5f,
                    steps = 3
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val promptModifier = "${tagCategories.find { it.first == tagCategory }?.second?.second ?: ""}:${tagName}(强度${intensity})"
                            onSave(
                                PersonalityTagEntity(
                                    characterId = characterId,
                                    tagName = tagName,
                                    tagCategory = tagCategory,
                                    intensity = intensity,
                                    promptModifier = promptModifier
                                )
                            )
                        },
                        enabled = tagName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("添加")
                    }
                }
            }
        }
    }
}

// ======== 系统提示词编辑器 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptEditorScreen(
    viewModel: CharacterViewModel,
    character: CharacterEntity,
    onBack: () -> Unit
) {
    val promptTemplates by viewModel.allPromptTemplates.collectAsState()
    var systemPrompt by remember { mutableStateOf(character.systemPrompt) }
    var showTemplateSheet by remember { mutableStateOf(false) }
    var showVariablesHelp by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        unfocusedBorderColor = Color.Transparent,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("提示词编辑器") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showVariablesHelp = true }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "变量帮助")
                    }
                    IconButton(onClick = { showTemplateSheet = true }) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = "模板库")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // 角色信息
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CharacterAvatar(character.avatarUrl, size = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(character.name, fontWeight = FontWeight.Bold)
                        Text("编辑系统提示词", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 快捷插入按钮
            Text("快捷插入", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "{userName}" to "用户名",
                    "{characterName}" to "角色名",
                    "{time}" to "当前时间",
                    "{affinity}" to "好感度"
                ).forEach { (variable, label) ->
                    AssistChip(
                        onClick = { systemPrompt += variable },
                        label = { Text(label, fontSize = 12.sp) },
                        modifier = Modifier.height(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 提示词编辑区
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text("系统提示词") },
                placeholder = { Text("定义AI角色的行为、性格、回复风格...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 保存按钮
            Button(
                onClick = {
                    viewModel.updateCharacter(character.copy(systemPrompt = systemPrompt))
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("保存提示词", fontWeight = FontWeight.Bold)
            }
        }
    }

    // 变量帮助对话框
    if (showVariablesHelp) {
        AlertDialog(
            onDismissRequest = { showVariablesHelp = false },
            title = { Text("可用变量") },
            text = {
                Column {
                    Text("在提示词中使用以下变量，系统会自动替换为实际值：")
                    Spacer(modifier = Modifier.height(12.dp))
                    VariableRow("{userName}", "用户的昵称")
                    VariableRow("{characterName}", "当前角色名称")
                    VariableRow("{time}", "当前时间 (HH:mm)")
                    VariableRow("{date}", "当前日期 (yyyy-MM-dd)")
                    VariableRow("{affinity}", "当前好感度数值")
                    VariableRow("{affinityLevel}", "好感度等级描述")
                    VariableRow("{mood}", "角色当前心情")
                }
            },
            confirmButton = { TextButton(onClick = { showVariablesHelp = false }) { Text("知道了") } }
        )
    }

    // 模板库底部弹窗
    if (showTemplateSheet) {
        ModalBottomSheet(onDismissRequest = { showTemplateSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("提示词模板库", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(16.dp))

                val categories = promptTemplates.groupBy { it.category }
                categories.forEach { (category, templates) ->
                    Text(
                        when (category) {
                            "PERSONALITY" -> "🎭 性格模板"
                            "SCENARIO" -> "🌅 场景模板"
                            "BEHAVIOR" -> "💫 行为模板"
                            "KNOWLEDGE" -> "📚 知识模板"
                            else -> category
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    templates.forEach { template ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    systemPrompt += "\n\n${template.content}"
                                    showTemplateSheet = false
                                },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(template.name, fontWeight = FontWeight.Bold)
                                Text(
                                    template.content,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun VariableRow(variable: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(variable, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(120.dp))
        Text(description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ======== 角色模板选择页面 ========

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterTemplateScreen(
    viewModel: CharacterViewModel,
    onSelectTemplate: (CharacterTemplateEntity) -> Unit,
    onBack: () -> Unit
) {
    val templates by viewModel.allTemplates.collectAsState()
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val templateCategories = listOf(
        "GIRLFRIEND" to Pair("💕", "女友"),
        "FRIEND" to Pair("🤝", "朋友"),
        "TUTOR" to Pair("📚", "导师"),
        "COMPANION" to Pair("👑", "伴侣"),
        "CUSTOM" to Pair("✨", "自定义")
    )

    val filteredTemplates = if (selectedCategory != null) {
        templates.filter { it.category == selectedCategory }
    } else {
        templates
    }

    LaunchedEffect(Unit) {
        viewModel.initBuiltInTemplates()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("选择角色模板") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // 分类筛选
            ScrollableTabRow(
                selectedTabIndex = templateCategories.indexOfFirst { it.first == selectedCategory }.let { if (it < 0) 0 else it + 1 },
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 8.dp
            ) {
                Tab(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    text = { Text("全部") }
                )
                templateCategories.forEach { (key, value) ->
                    Tab(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = if (selectedCategory == key) null else key },
                        text = { Text("${value.first} ${value.second}") }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredTemplates) { template ->
                    TemplateCard(
                        template = template,
                        onClick = { onSelectTemplate(template) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: CharacterTemplateEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(template.icon, fontSize = 28.sp)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(template.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    template.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

// ======== 导入导出对话框 ========

@Composable
fun ImportExportDialog(
    character: CharacterEntity?,
    exportedJson: String?,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onExport: () -> Unit
) {
    var importText by remember { mutableStateOf("") }
    var isImportMode by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    if (isImportMode) "导入角色" else "导出角色",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 切换Tab
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isImportMode,
                        onClick = { isImportMode = true },
                        label = { Text("导入") }
                    )
                    FilterChip(
                        selected = !isImportMode,
                        onClick = { isImportMode = false },
                        label = { Text("导出") }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isImportMode) {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )

                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        label = { Text("粘贴角色配置JSON") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors
                    )
                } else {
                    if (exportedJson != null) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                exportedJson,
                                modifier = Modifier.padding(12.dp),
                                fontSize = 12.sp,
                                maxLines = 10
                            )
                        }
                    } else {
                        Text("请先选择要导出的角色", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (isImportMode) {
                                onImport(importText)
                            } else {
                                onExport()
                            }
                            onDismiss()
                        },
                        enabled = if (isImportMode) importText.isNotBlank() else exportedJson != null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isImportMode) "导入" else "复制到剪贴板")
                    }
                }
            }
        }
    }
}
