package com.example.ALin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WbSunny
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
import com.example.ALin.ui.components.AccentScreenTopBar
import com.example.ALin.ui.components.GlassCard
import com.example.ALin.ui.components.OverlapScheduleChart
import com.example.ALin.ui.components.ScreenGradientBackground
import com.example.ALin.ui.viewmodels.CompanionViewModel
import com.example.ALin.utils.ScheduleTemplate
import com.example.ALin.utils.ScheduleTemplates

/**
 * A1 同步作息 - 设置界面
 * 选择作息模板 / 自定义时间 / 开关
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleConfigScreen(
    viewModel: CompanionViewModel,
    onBack: () -> Unit
) {
    val character by viewModel.activeCharacter.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var customWake by remember { mutableStateOf(0) }
    var customSleep by remember { mutableStateOf(0) }
    var isCustomMode by remember { mutableStateOf(false) }

    LaunchedEffect(character) {
        character?.let {
            customWake = it.scheduleWakeMinutes
            customSleep = it.scheduleSleepMinutes
        }
    }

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
                AccentScreenTopBar(
                    title = "同步作息",
                    subtitle = character?.let { "与 ${it.name} 的 24 小时节奏" },
                    onBack = onBack
                )
            }
        ) { padding ->
            val c = character
            if (c == null) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("请先选择伴侣角色", color = MaterialTheme.colorScheme.onSurface)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // ===== 顶部开关卡 =====
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 4.dp
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("🌗", fontSize = 20.sp)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("作息同步", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "让 TA 按你的节奏陪伴",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                Switch(
                                    checked = c.scheduleEnabled,
                                    onCheckedChange = { viewModel.toggleSchedule(it) }
                                )
                            }

                            if (c.scheduleEnabled) {
                                Spacer(Modifier.height(14.dp))
                                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                Spacer(Modifier.height(12.dp))

                                // 作息图谱
                                val overlap = viewModel.overlapMinutes()
                                OverlapScheduleChart(
                                    userWakeMin = c.userWakeMinutes,
                                    userSleepMin = c.userSleepMinutes,
                                    charWakeMin = c.scheduleWakeMinutes,
                                    charSleepMin = c.scheduleSleepMinutes,
                                    overlapMinutes = overlap,
                                    characterName = c.name
                                )

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "💡 系统会根据你最近 7 天的活跃时间自动调整作息判断",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    // ===== 作息模板选择 =====
                    Text(
                        "选择 TA 的作息模板",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                    viewModel.scheduleTemplates.forEach { tpl ->
                        TemplateCard(
                            template = tpl,
                            isSelected = c.scheduleTemplate == tpl.key,
                            onSelect = {
                                isCustomMode = false
                                viewModel.applyScheduleTemplate(tpl.key)
                            }
                        )
                    }

                    // ===== 自定义作息 =====
                    Text(
                        "或者自定义时间",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                    )
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 2.dp
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WbSunny, null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(8.dp))
                                Text("起床时间", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    ScheduleTemplates.minutesToHHmm(customWake),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Slider(
                                value = customWake.toFloat(),
                                onValueChange = { customWake = it.toInt() },
                                onValueChangeFinished = {
                                    isCustomMode = true
                                    viewModel.setScheduleTimes(customWake, customSleep)
                                },
                                valueRange = 0f..1439f,
                                steps = 47
                            )

                            Spacer(Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bedtime, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("睡觉时间", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    ScheduleTemplates.minutesToHHmm(customSleep),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = customSleep.toFloat(),
                                onValueChange = { customSleep = it.toInt() },
                                onValueChangeFinished = {
                                    isCustomMode = true
                                    viewModel.setScheduleTimes(customWake, customSleep)
                                },
                                valueRange = 0f..1439f,
                                steps = 47
                            )
                        }
                    }

                    // ===== 辅助开关 =====
                    Text(
                        "智能联动",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 2.dp
                    ) {
                        Column {
                            ToggleRow(
                                icon = Icons.Default.NotificationsActive,
                                title = "反向提醒",
                                subtitle = "到点提醒你吃饭、休息",
                                checked = c.scheduleRemindEnabled,
                                onChange = { viewModel.toggleScheduleRemind(it) }
                            )
                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                modifier = Modifier.padding(horizontal = 16.dp))
                            ToggleRow(
                                icon = Icons.Default.Snooze,
                                title = "共眠联动",
                                subtitle = "你睡前 TA 自动切到\"晚安\"语气",
                                checked = c.sleepLinkEnabled,
                                onChange = { viewModel.toggleSleepLink(it) }
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: ScheduleTemplate,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().clickable { onSelect() },
        shape = RoundedCornerShape(20.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(template.icon, fontSize = 22.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        template.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                "已选",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    template.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${template.wakeTime} - ${template.sleepTime}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "已应用",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
