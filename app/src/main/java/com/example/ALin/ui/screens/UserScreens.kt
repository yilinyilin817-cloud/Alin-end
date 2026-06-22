package com.example.ALin.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.ui.theme.themePresets
import com.example.ALin.ui.viewmodels.MainViewModel
import com.example.ALin.ui.viewmodels.UserViewModel
import com.example.ALin.ui.components.GiftShopDialog
import com.example.ALin.ui.components.DynamicThemeSelector
import com.example.ALin.ui.components.ThemePreviewCard
import com.example.ALin.ui.components.ThemeMiniEffect
import com.example.ALin.ui.components.GlassCard
import java.io.File
import kotlin.math.pow
import com.example.ALin.ui.theme.DesignTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalCenterScreen(
    mainViewModel: MainViewModel,
    viewModel: UserViewModel,
    characterViewModel: com.example.ALin.ui.viewmodels.CharacterViewModel,
    onBack: () -> Unit,
    onMenuClick: () -> Unit = {},
    onOpenCompanionHub: () -> Unit = {}
) {
    val vipStatus by viewModel.vipStatus.collectAsState()
    val userLevel by viewModel.userLevel.collectAsState()
    val pointsInfo by viewModel.pointsInfo.collectAsState()
    val dailyTasks by viewModel.dailyTasks.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val checkinStatus by viewModel.checkinStatus.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val appMode by mainViewModel.appMode
    
    val characters by characterViewModel.allCharacters.collectAsState()
    val activeCharacter = characters.find { it.isActive }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showRedeemDialog by remember { mutableStateOf(false) }
    var showGiftShop by remember { mutableStateOf(false) }
    var showGiftAnimation by remember { mutableStateOf(false) }
    var currentGift by remember { mutableStateOf<com.example.ALin.ui.components.Gift?>(null) }
    var redeemCode by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val isVip = true

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(Unit) {
        viewModel.fetchDailyTasks()
        viewModel.fetchAchievements()
        viewModel.message.collect {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(
                            "个人中心",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "Lv",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                                )
                                Text(
                                    "$userLevel",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onMenuClick) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                ),
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
/* VipCard removed */

            item {
                val holidays = remember { com.example.ALin.utils.HolidayUtils.getUpcomingHolidays(14) }
                if (holidays.isNotEmpty()) {
                    holidays.forEach { (holiday, daysLeft) ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            elevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), modifier = Modifier.size(32.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Text("📅", fontSize = 16.sp) }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = if (daysLeft == 0) "今天就是 ${holiday.name}！" else "距离 ${holiday.name} 还有 $daysLeft 天",
                                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text("你可以和 TA 一起：", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    holiday.suggestedActivities.take(3).forEach { activity ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))) {
                                            Text(activity, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), fontSize = 10.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("推荐：${holiday.suggestedLocations.joinToString("、")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }

            if (activeCharacter != null && appMode == 0) {
                item {
                    val affinityTitle = viewModel.getAffinityTitle(activeCharacter.affinity)
                    val affinityLevel = viewModel.getAffinityLevel(activeCharacter.affinity)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("我的伴侣: ${activeCharacter.name}", fontWeight = FontWeight.Bold)
                                    Text(affinityTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text("Lv.$affinityLevel", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            LinearProgressIndicator(
                                progress = { (activeCharacter.affinity % 1000) / 1000f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showGiftShop = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.CardGiftcard, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("赠送礼物", fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = onOpenCompanionHub,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.FavoriteBorder, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("心动空间", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("账号等级成长", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("Lv.$userLevel", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                        }
                        
                        val userExp by viewModel.userExp.collectAsState()
                        val needed = (500 * 1.2.pow(userLevel - 1)).toInt()
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { userExp.toFloat() / needed },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                        )
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                            Text("$userExp / $needed XP", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        var showExchangeDialog by remember { mutableStateOf(false) }
                        var exchangePoints by remember { mutableIntStateOf(10) }
                        
                        OutlinedButton(
                            onClick = { showExchangeDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("使用积分兑换经验")
                        }
                        
                        if (showExchangeDialog) {
                            AlertDialog(
                                onDismissRequest = { showExchangeDialog = false },
                                title = { Text("积分兑换经验") },
                                text = {
                                    Column {
                                        Text("兑换比例: 1 积分 = 10 经验", style = MaterialTheme.typography.bodySmall)
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                                            IconButton(onClick = { if (exchangePoints > 10) exchangePoints -= 10 }) { Icon(Icons.Default.Remove, null) }
                                            Text("$exchangePoints 积分", modifier = Modifier.padding(horizontal = 16.dp), fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { exchangePoints += 10 }) { Icon(Icons.Default.Add, null) }
                                        }
                                        Text("= ${exchangePoints * 10} 经验值", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                confirmButton = {
                                    Button(onClick = { 
                                        viewModel.exchangePoints(exchangePoints)
                                        showExchangeDialog = false 
                                    }) { Text("确认兑换") }
                                },
                                dismissButton = { TextButton(onClick = { showExchangeDialog = false }) { Text("取消") } }
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        title = "当前积分",
                        value = pointsInfo?.totalPoints?.toString() ?: "0",
                        icon = Icons.Default.MonetizationOn,
                        color = Color(0xFFFFB300)
                    )
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        title = "连续签到",
                        value = "${checkinStatus?.streak ?: 0} 天",
                        icon = Icons.Default.EventAvailable,
                        color = Color(0xFF4CAF50),
                        onClick = { if (checkinStatus?.checkedToday == false) viewModel.checkin() }
                    )
                }
            }

            item {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Icon(
                            Icons.Default.TaskAlt,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "每日任务中心",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                        if (dailyTasks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "暂无任务，快去和伴侣聊天吧",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            dailyTasks.forEachIndexed { index, task ->
                                ListItem(
                                    headlineContent = {
                                        Text(task.title, fontWeight = FontWeight.SemiBold)
                                    },
                                    supportingContent = {
                                        Text(
                                            "奖励 +${task.points} 积分",
                                            color = Color(0xFFFFB300)
                                        )
                                    },
                                    leadingContent = {
                                        Icon(
                                            if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            null,
                                            tint = if (task.isCompleted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    trailingContent = {
                                        if (task.isClaimed) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF4CAF50).copy(alpha = 0.1f)
                                            ) {
                                                Text(
                                                    "已领取 ✓",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    color = Color(0xFF4CAF50),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        } else {
                                            FilledTonalButton(
                                                onClick = { viewModel.claimTaskPoints(task.taskId) },
                                                enabled = task.isCompleted,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    if (task.isCompleted) "领取" else "进行中",
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                                )
                                if (index < dailyTasks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }

            item { AchievementWall(unlockedAchievements = achievements) }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                    ListItem(
                        headlineContent = {
                            Text("每日签到", fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = {
                            Text(
                                if (checkinStatus?.checkedToday == true) "今日已签到 ✓" else "签到领积分",
                                color = if (checkinStatus?.checkedToday == true) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingContent = {
                            SettingIconBox(
                                icon = Icons.Default.CheckCircle,
                                gradientColors = listOf(Color(0xFF66BB6A), Color(0xFF43A047))
                            )
                        },
                        trailingContent = {
                            FilledTonalButton(
                                onClick = { viewModel.checkin() },
                                enabled = checkinStatus?.checkedToday == false && !isLoading,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    if (checkinStatus?.checkedToday == true) "已签到" else "签到",
                                    fontSize = 13.sp
                                )
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    ListItem(
                        headlineContent = {
                            Text("积分充值", fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = { Text("获取更多点数") },
                        leadingContent = {
                            SettingIconBox(
                                icon = Icons.Default.AddCard,
                                gradientColors = listOf(Color(0xFFFFB300), Color(0xFFFF8F00))
                            )
                        },
                        trailingContent = {
                            Icon(
                                Icons.Default.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        },
                        modifier = Modifier.clickable {
                            viewModel.getRechargeUrl { url ->
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    ListItem(
                        headlineContent = {
                            Text("兑换码", fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = { Text("输入兑换码激活积分") },
                        leadingContent = {
                            SettingIconBox(
                                icon = Icons.Default.Redeem,
                                gradientColors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                            )
                        },
                        trailingContent = {
                            Icon(
                                Icons.Default.ChevronRight,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        },
                        modifier = Modifier.clickable { showRedeemDialog = true }
                    )
                    }
                }
            }

            item {
                DynamicThemeSelector(
                    currentThemeId = mainViewModel.themeId.value,
                    userLevel = userLevel,
                    onThemeSelected = { mainViewModel.setThemeId(it) }
                )
            }

            item {
                ModelUploadSection(
                    activeCharacter = activeCharacter,
                    characterViewModel = characterViewModel
                )
            }
            item {
                ExclusiveSettings(
                    viewModel = viewModel,
                    mainViewModel = mainViewModel,
                    isLoading = isLoading,
                    onDeleteCloudChat = { showDeleteConfirmDialog = true }
                )
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        if (showRedeemDialog) {
            AlertDialog(
                onDismissRequest = { showRedeemDialog = false },
                title = { Text("使用兑换码") },
                text = {
                    TextField(
                        value = redeemCode,
                        onValueChange = { redeemCode = it },
                        placeholder = { Text("输入兑换码") },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.redeemCode(redeemCode)
                        showRedeemDialog = false
                        redeemCode = ""
                    }) { Text("确定") }
                },
                dismissButton = {
                    TextButton(onClick = { showRedeemDialog = false }) { Text("取消") }
                }
            )
        }

        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("确认删除云端记录？") },
                text = { Text("这将永久删除您在云端存储的所有聊天记录，本地记录不受影响。此操作不可逆！") },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.deleteCloudChat(); showDeleteConfirmDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                    ) { Text("确定删除") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("取消") }
                }
            )
        }

        if (showGiftShop && activeCharacter != null) {
            GiftShopDialog(
                characterName = activeCharacter.name,
                onDismiss = { showGiftShop = false },
                onSendGift = { gift ->
                    if (!isLoading) {
                        viewModel.sendGift(activeCharacter.id, gift.name, gift.price, gift.affinity)
                        showGiftShop = false
                    }
                }
            )
        }
    }
}

@Composable
fun ModelUploadSection(
    activeCharacter: com.example.ALin.data.db.CharacterEntity?,
    characterViewModel: com.example.ALin.ui.viewmodels.CharacterViewModel
) {
    if (activeCharacter == null) return
    val context = LocalContext.current
    var showTypeDialog by remember { mutableStateOf(false) }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    val contentResolver = context.contentResolver
                    val extension = context.contentResolver.getType(uri)?.split("/")?.lastOrNull() ?: "bin"
                    val fileName = "model_${activeCharacter.id}_${System.currentTimeMillis()}.$extension"
                    val file = File(context.filesDir, fileName)
                    
                    contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    characterViewModel.updateCharacter(activeCharacter.copy(modelUrl = file.absolutePath))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default._3dRotation, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text("2D/3D 形象定制", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        
        Text("当前角色: ${activeCharacter.name}", fontSize = 13.sp, color = Color.Gray)
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showTypeDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("格式: ${activeCharacter.modelType}", fontSize = 12.sp)
            }
            
            Button(
                onClick = { 
                    val mimeTypes = when(activeCharacter.modelType) {
                        "2D_ANIMATED" -> arrayOf("image/gif", "image/webp")
                        "3D_GLTF" -> arrayOf("application/octet-stream", "model/gltf-binary")
                        else -> arrayOf("image/*")
                    }
                    launcher.launch(mimeTypes) 
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("上传", fontSize = 12.sp)
            }
        }
        
        if (activeCharacter.modelUrl != null) {
            Text("当前文件: ${File(activeCharacter.modelUrl).name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = { characterViewModel.updateCharacter(activeCharacter.copy(modelUrl = null)) }) {
                Text("重置为默认头像", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        }

        if (showTypeDialog) {
            val types = listOf("2D_STATIC", "2D_ANIMATED", "3D_GLTF", "3D_VRM")
            AlertDialog(
                onDismissRequest = { showTypeDialog = false },
                title = { Text("选择模型格式") },
                text = {
                    Column {
                        types.forEach { type ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        characterViewModel.updateCharacter(activeCharacter.copy(modelType = type))
                                        showTypeDialog = false 
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = activeCharacter.modelType == type, onClick = null)
                                Spacer(Modifier.width(12.dp))
                                Text(type)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showTypeDialog = false }) { Text("取消") } }
            )
        }
    }
}
}


@Composable
fun ExclusiveSettings(viewModel: UserViewModel, mainViewModel: MainViewModel, isLoading: Boolean, onDeleteCloudChat: () -> Unit = {}) {
    val isRealtimeBackup by viewModel.isRealtimeBackup.collectAsState()
    val isAutoBackup by viewModel.isAutoBackup.collectAsState()
    val bubbleStyle by mainViewModel.bubbleStyle
    val enableParticles by mainViewModel.enableParticles
    val particleDensity by mainViewModel.particleDensity
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia(), onResult = { uri -> if (uri != null) { val localPath = com.example.ALin.utils.ImageUtils.saveImageToInternalStorage(context, uri); if (localPath != null) mainViewModel.setSplashBackground(localPath) } })

    var showBubbleStyleSheet by remember { mutableStateOf(false) }
    var showParticleSettingsSheet by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingIconBox(
                    icon = Icons.Default.Cloud,
                    gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "数据云端双向同步",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        ListItem(
            headlineContent = { Text("聊天记录自动备份", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("退出应用时静默备份最新消息") },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.CloudSync,
                    gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    size = 40.dp
                )
            },
            trailingContent = { Switch(checked = isAutoBackup, onCheckedChange = { viewModel.setAutoBackup(it) }) }
        )
        ListItem(
            headlineContent = { Text("消息实时备份", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("发送或接收消息时立即上云") },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.SecurityUpdateGood,
                    gradientColors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                    size = 40.dp
                )
            },
            trailingContent = { Switch(checked = isRealtimeBackup, onCheckedChange = { viewModel.setRealtimeBackup(it) }) }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { viewModel.uploadChat() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                enabled = !isLoading,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("增量备份", fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = { viewModel.downloadChat() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                enabled = !isLoading,
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("拉取记录", fontSize = 13.sp)
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingIconBox(
                    icon = Icons.Default.Palette,
                    gradientColors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "尊享个性化装扮",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        BubblePreviewCard(bubbleStyle = bubbleStyle, enableParticles = enableParticles)

        ListItem(
            headlineContent = { Text("自定义启动页背景", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(if (mainViewModel.splashBackgroundPath.value != null) "已设置图片" else "默认品牌背景") },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.AutoFixHigh,
                    gradientColors = listOf(Color(0xFFFF7043), Color(0xFFFF5722)),
                    size = 40.dp
                )
            },
            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) },
            modifier = Modifier.clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )

        val bubbleStyles = listOf("薄荷绿 (默认)", "粉蓝流光", "赛博霓虹", "黑金尊享", "薰衣草紫", "极光绿")
        ListItem(
            headlineContent = { Text("专属气泡样式", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("当前：${bubbleStyles.getOrElse(bubbleStyle) { "薄荷绿" }}") },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.BubbleChart,
                    gradientColors = listOf(Color(0xFF26C6DA), Color(0xFF00ACC1)),
                    size = 40.dp
                )
            },
            trailingContent = { Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)) },
            modifier = Modifier.clickable { showBubbleStyleSheet = true }
        )

        val densityLabels = listOf("稀疏", "适中", "密集")
        ListItem(
            headlineContent = { Text("满屏粒子动效", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text(if (enableParticles) "密度：${densityLabels.getOrElse(particleDensity) { "适中" }}" else "已关闭") },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.AutoAwesome,
                    gradientColors = listOf(Color(0xFFAB47BC), Color(0xFF8E24AA)),
                    size = 40.dp
                )
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = enableParticles, onCheckedChange = { mainViewModel.setParticles(it) })
                    if (enableParticles) {
                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.padding(start = 4.dp))
                    }
                }
            },
            modifier = Modifier.clickable { if (enableParticles) showParticleSettingsSheet = true }
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )

        ListItem(
            headlineContent = { Text("清空云端记录", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("删除所有云端聊天数据", color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)) },
            leadingContent = {
                SettingIconBox(
                    icon = Icons.Default.DeleteForever,
                    gradientColors = listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    size = 40.dp
                )
            },
            modifier = Modifier
                .clickable(enabled = !isLoading) { onDeleteCloudChat() }
                .padding(bottom = 4.dp)
        )
    }

    if (showBubbleStyleSheet) {
        BubbleStyleBottomSheet(
            currentStyle = bubbleStyle,
            onStyleSelected = { mainViewModel.setBubbleStyle(it) },
            onDismiss = { showBubbleStyleSheet = false }
        )
    }

    if (showParticleSettingsSheet) {
        ParticleSettingsBottomSheet(
            currentDensity = particleDensity,
            enableParticles = enableParticles,
            onDensitySelected = { mainViewModel.setParticleDensity(it) },
            onToggleParticles = { mainViewModel.setParticles(it) },
            onDismiss = { showParticleSettingsSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BubbleStyleBottomSheet(
    currentStyle: Int,
    onStyleSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val bubbleStyles = listOf(
        Triple("薄荷绿", "默认清新", listOf(Color(0xFF95EC69), Color(0xFF7ED957))),
        Triple("粉蓝流光", "浪漫渐变", listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD))),
        Triple("赛博霓虹", "炫酷荧光", listOf(Color(0xFF8A2BE2), Color(0xFF00FFFF), Color(0xFFFF1493))),
        Triple("黑金尊享", "低调奢华", listOf(Color(0xFF2C2C2C), Color(0xFFDAA520), Color(0xFF1A1A1A))),
        Triple("薰衣草紫", "温柔梦幻", listOf(Color(0xFFD8B4FE), Color(0xFFF0ABFC), Color(0xFFFDA4AF))),
        Triple("极光绿", "自然活力", listOf(Color(0xFF34D399), Color(0xFF6EE7B7), Color(0xFF5EEAD4)))
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "选择气泡样式",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
            )

            bubbleStyles.chunked(2).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowStyles.forEachIndexed { index, (name, desc, colors) ->
                        val styleIndex = bubbleStyles.indexOfFirst { it.first == name }
                        val isSelected = styleIndex == currentStyle
                        val textColor = when (styleIndex) {
                            3 -> Color(0xFFFFD700)
                            2, 4 -> Color.White
                            else -> Color.DarkGray
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onStyleSelected(styleIndex)
                                    onDismiss()
                                }
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(colors)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "预览",
                                    color = textColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                desc,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Icon(
                                    Icons.Default.CheckCircle,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(4.dp + 18.dp))
                            }
                        }
                    }
                    if (rowStyles.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleSettingsBottomSheet(
    currentDensity: Int,
    enableParticles: Boolean,
    onDensitySelected: (Int) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val densityOptions = listOf(
        Triple("稀疏", "少量微光点缀", 0),
        Triple("适中", "舒适视觉效果", 1),
        Triple("密集", "满屏星光闪烁", 2)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "粒子效果设置",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
            )

            // 总开关
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("启用粒子效果", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("聊天气泡上方漂浮微光", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = enableParticles,
                    onCheckedChange = {
                        onToggleParticles(it)
                        if (!it) onDismiss()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "粒子密度",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            densityOptions.forEach { (name, desc, value) ->
                val isSelected = currentDensity == value
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            onDensitySelected(value)
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun BubblePreviewCard(bubbleStyle: Int, enableParticles: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "bubble_preview")
    val offset by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 1000f, animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart), label = "offset")
    val shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp)
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Text("效果预览", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
        Box(modifier = Modifier.width(200.dp).height(100.dp), contentAlignment = Alignment.Center) {
            if (enableParticles) {
                val particles = remember { List(15) { PreviewParticle() } }
                val tick by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "tick")
                Canvas(modifier = Modifier.fillMaxSize()) { tick.hashCode(); particles.forEach { p -> p.update(size.width, size.height); drawCircle(color = Color(0xFFF48FB1).copy(alpha = p.alpha), radius = p.radius, center = Offset(p.x, p.y)) } }
            }
            Box(modifier = Modifier.shadow(elevation = 4.dp, shape = shape, ambientColor = DesignTokens.shadowAmbientLight, spotColor = DesignTokens.shadowSpotLight).clip(shape).background(if (bubbleStyle > 0) { val colors = when (bubbleStyle) { 1 -> listOf(Color(0xFFFF9A9E), Color(0xFFFECFEF), Color(0xFFA1C4FD), Color(0xFFFF9A9E)); 2 -> listOf(Color(0xFF8A2BE2), Color(0xFF00FFFF), Color(0xFFFF1493), Color(0xFF8A2BE2)); 3 -> listOf(Color(0xFF2C2C2C), Color(0xFFDAA520), Color(0xFF1A1A1A), Color(0xFF2C2C2C)); 4 -> listOf(Color(0xFFD8B4FE), Color(0xFFF0ABFC), Color(0xFFFDA4AF), Color(0xFFD8B4FE)); 5 -> listOf(Color(0xFF34D399), Color(0xFF6EE7B7), Color(0xFF5EEAD4), Color(0xFF34D399)); else -> listOf(Color(0xFFFF9A9E), Color(0xFFA1C4FD)) }; Brush.linearGradient(colors, start = Offset(offset, offset), end = Offset(offset + 500f, offset + 500f)) } else { Brush.linearGradient(listOf(Color(0xFF95EC69), Color(0xFF7ED957))) }).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("预览消息", color = if (bubbleStyle > 0) { when (bubbleStyle) { 3 -> Color(0xFFFFD700); 2, 4 -> Color.White; else -> Color.DarkGray } } else { MaterialTheme.colorScheme.onPrimaryContainer }, fontWeight = FontWeight.Bold)
            }
        }
        }
    }
}

private class PreviewParticle {
    var x = 0f; var y = 0f; var radius = (2..6).random().toFloat(); var alpha = Math.random().toFloat() * 0.6f + 0.1f; var speed = Math.random().toFloat() * 1.5f + 0.5f; private var initialized = false
    fun update(width: Float, height: Float) { if (!initialized) { x = Math.random().toFloat() * width; y = Math.random().toFloat() * height; initialized = true }; y -= speed; if (y < -10f) { y = height + 10f; x = Math.random().toFloat() * width; alpha = Math.random().toFloat() * 0.6f + 0.1f } }
}

@Composable
fun AchievementWall(unlockedAchievements: List<com.example.ALin.data.api.AchievementResponse>) {
    data class Achievement(val id: String, val icon: String, val condition: String)
    val allAchievements = listOf(
        // 好感度系列
        Achievement("初识心动", "💖", "好感度达到 Lv.2"),
        Achievement("情投意合", "💕", "好感度达到 Lv.5"),
        Achievement("心心相印", "💗", "好感度达到 Lv.7"),
        Achievement("永恒之约", "💍", "好感度达到 Lv.9"),
        // 签到系列
        Achievement("初次签到", "📝", "完成首次签到"),
        Achievement("七日坚持", "📅", "连续签到 7 天"),
        Achievement("陪伴常在", "🌟", "累计签到 30 天"),
        Achievement("百日之约", "🏆", "累计签到 100 天"),
        // 聊天系列
        Achievement("初见倾心", "💬", "发送第一条消息"),
        Achievement("话匣子", "🗨️", "累计发送 100 条消息"),
        Achievement("知心挚友", "🤝", "累计发送 500 条消息"),
        // 送礼系列
        Achievement("小小心意", "🎁", "送出第一份礼物"),
        Achievement("挥金如土", "💰", "累计送礼积分达 10,000"),
        Achievement("豪掷千金", "👑", "累计送礼积分达 50,000"),
        // 朋友圈系列
        Achievement("初露锋芒", "📸", "发布第一条朋友圈"),
        Achievement("社交达人", "🌈", "累计发布 10 条朋友圈"),
        // 语音通话系列
        Achievement("声动人心", "🎤", "完成首次语音通话"),
        Achievement("畅聊达人", "📞", "累计通话 10 次"),
        // VIP系列
        Achievement("尊贵会员", "⭐", "成为 VIP 会员"),
        // 特殊成就
        Achievement("全能达人", "🎯", "解锁 10 个成就"),
        Achievement("成就大师", "🏅", "解锁 15 个成就")
    )
    val unlockedIds = remember(unlockedAchievements) { unlockedAchievements.map { it.achievementId }.toSet() }
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                null,
                tint = Color(0xFFFFB300),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "荣誉勋章殿堂",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = 2.dp
        ) {
            LazyRow(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(allAchievements) { item ->
                    val isUnlocked = unlockedIds.contains(item.id)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(80.dp)
                            .alpha(if (isUnlocked) 1f else 0.35f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .shadow(
                                    elevation = if (isUnlocked) 4.dp else 0.dp,
                                    shape = CircleShape,
                                    ambientColor = DesignTokens.shadowAmbientLight,
                                    spotColor = DesignTokens.shadowSpotLight
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isUnlocked) Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        )
                                    ) else Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                item.icon,
                                fontSize = 28.sp,
                                modifier = Modifier.alpha(if (isUnlocked) 1f else 0.5f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            item.id,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            if (isUnlocked) "已达成" else item.condition,
                            fontSize = 9.sp,
                            color = if (isUnlocked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureToggleItem(title: String, desc: String, icon: ImageVector, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.SemiBold) },
        supportingContent = { Text(desc) },
        leadingContent = {
            SettingIconBox(
                icon = icon,
                gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                size = 40.dp
            )
        },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun SettingIconBox(
    icon: ImageVector,
    gradientColors: List<Color>,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun InfoCard(modifier: Modifier = Modifier, title: String, value: String, icon: ImageVector, color: Color, onClick: (() -> Unit)? = null) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "info_card_scale"
    )
    
    GlassCard(
        modifier = modifier
            .scale(scale)
            .then(
                if (onClick != null) Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        },
                        onTap = { onClick() }
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "icon_pulse")
            val iconScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.1f,
                animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "icon_scale"
            )
            
            Icon(icon, null, tint = color, modifier = Modifier.size(36.dp).scale(iconScale))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            
            val numericValue = value.filter { it.isDigit() }.toIntOrNull()
            if (numericValue != null) {
                var currentValue by remember { mutableIntStateOf(0) }
                val animatedValue by animateIntAsState(
                    targetValue = currentValue,
                    animationSpec = tween(1000, easing = FastOutSlowInEasing),
                    label = "counter"
                )
                LaunchedEffect(numericValue) { currentValue = numericValue }
                Text(
                    text = value.replace(numericValue.toString(), animatedValue.toString()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DynamicThemeSelector(
    currentThemeId: Int,
    userLevel: Int,
    onThemeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentPreset = themePresets.getOrNull(currentThemeId) ?: themePresets[0]
    
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Icon(
                Icons.Default.Palette,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "主题风格",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            
            IconButton(
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = DesignTokens.shadowAmbientLight,
                            spotColor = DesignTokens.shadowSpotLight
                        )
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    ThemeMiniEffect(currentPreset, Modifier.size(48.dp))
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            currentPreset.name,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Text(
                        currentPreset.nameEn,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Icon(
                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            
            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    
                    themePresets.chunked(4).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowThemes.forEach { preset ->
                                val isSelected = preset.id == currentThemeId
                                val isLocked = preset.id == 14 && userLevel < 50
                                
                                ThemePreviewCard(
                                    preset = preset,
                                    isSelected = isSelected,
                                    isLocked = isLocked,
                                    onClick = { onThemeSelected(preset.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            repeat(4 - rowThemes.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

