package com.example.ALin.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsEngineRegistry
import com.example.ALin.data.tts.TtsModelCatalog
import com.example.ALin.data.tts.TtsModelSpec
import com.example.ALin.data.tts.TtsModelTier
import com.example.ALin.data.tts.TtsProviderType
import com.example.ALin.ui.components.GlassCard

/**
 * TTS 引擎中枢（设置主页 v2.1 Sprint 1.E）
 *
 * 入口：设置页 → "本地语音引擎"
 *
 * 视觉层级（v3.1 重构）：
 *  1. 顶部 AppBar：标题清晰，不被状态栏遮挡
 *  2. 当前引擎大卡：状态 + 类型 chip + 切换按钮
 *  3. 声音克隆入口（独立卡）
 *  4. 本地引擎列表（每个 model 一行：图标 / 名称 / tier / 大小 / 状态）
 *  5. 云端 TTS 服务商入口（跳转回原 ProviderList）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsEngineHubScreen(
    activeEngineId: String?,
    onSwitchEngine: () -> Unit,
    onOpenLocalModel: (specId: String) -> Unit,
    onOpenCloudProviders: () -> Unit,
    onOpenVoiceClone: () -> Unit,
    onBack: () -> Unit
) {
    val activeEngine: TtsEngineInfo? = remember(activeEngineId) {
        TtsEngineRegistry.all().firstOrNull { it.info.id == activeEngineId }?.info
    }
    val localSpecs = TtsModelCatalog.all

    val registryVersion by TtsEngineRegistry.changeSignal.collectAsState()
    val downloadedSpecIds = remember(registryVersion) {
        TtsEngineRegistry.all()
            .mapNotNull { engine ->
                val id = engine.info.id
                if (id.startsWith("local-onnx:")) id.removePrefix("local-onnx:") else null
            }
            .toSet()
    }

    ScaffoldContainer(onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { CurrentEngineCard(activeEngine = activeEngine, onSwitchEngine = onSwitchEngine) }
            item { VoiceCloneEntryCard(onClick = onOpenVoiceClone) }
            item {
                SectionHeader(
                    title = "本地 ONNX 引擎",
                    subtitle = "下载后离线推理，可选支持零样本声音克隆"
                )
            }
            items(localSpecs, key = { it.id }) { spec ->
                LocalEngineRow(
                    spec = spec,
                    isDownloaded = spec.id in downloadedSpecIds,
                    onClick = { onOpenLocalModel(spec.id) }
                )
            }
            item { Spacer(modifier = Modifier.height(4.dp)) }
            item { CloudProviderEntryCard(onClick = onOpenCloudProviders) }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

/* =====================================================================
 * 容器 & 通用部件
 * ===================================================================== */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScaffoldContainer(
    onBack: () -> Unit,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit
) {
    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "语音引擎",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        content(padding)
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp, start = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* =====================================================================
 * 当前引擎状态卡
 * ===================================================================== */

@Composable
private fun CurrentEngineCard(
    activeEngine: TtsEngineInfo?,
    onSwitchEngine: () -> Unit
) {
    val type = activeEngine?.type
    val (accent, typeLabel, typeIcon) = when (type) {
        TtsProviderType.LOCAL_ONNX -> Triple(Color(0xFF66BB6A), "本地 ONNX · 离线", Icons.Filled.Memory)
        TtsProviderType.SYSTEM -> Triple(Color(0xFF90A4AE), "系统 TTS", Icons.Filled.PhoneAndroid)
        null -> Triple(Color(0xFFBDBDBD), "未启用（保持 v4.6 行为）", Icons.Filled.SwapHoriz)
        else -> Triple(Color(0xFFFFB74D), "云端 TTS", Icons.Filled.Cloud)
    }
    val engineName = activeEngine?.displayName ?: "默认（使用角色原有 TTS）"

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.18f),
                            accent.copy(alpha = 0.04f)
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(typeIcon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "当前引擎",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = engineName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TypeChip(label = typeLabel, color = accent)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onSwitchEngine,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.92f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("切换引擎", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TypeChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.18f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/* =====================================================================
 * 声音克隆入口卡
 * ===================================================================== */

@Composable
private fun VoiceCloneEntryCard(onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFCE93D8).copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Mic,
                    contentDescription = null,
                    tint = Color(0xFF8E24AA),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "声音克隆",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "录制 5-15 秒参考音频，零样本克隆你的声音",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

/* =====================================================================
 * 本地引擎列表行
 * ===================================================================== */

@Composable
private fun LocalEngineRow(
    spec: TtsModelSpec,
    isDownloaded: Boolean,
    onClick: () -> Unit
) {
    val (tierColor, tierLabel) = tierStyle(spec.tier)
    val familyIcon = familyIcon(spec.family)
    val familyAccent = familyAccent(spec.family)
    val enabled = spec.isAvailable

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(enabled = enabled, onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧彩色图标方块
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(familyAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = familyIcon,
                    contentDescription = null,
                    tint = familyAccent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 中间：名称 + tier chip + 描述
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = spec.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TierPill(label = tierLabel, color = tierColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(spec.parameterSize)
                        append(" · ")
                        append(spec.displaySize)
                        if (spec.supportsVoiceClone) append(" · 支持克隆")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 右侧状态
            Spacer(modifier = Modifier.width(8.dp))
            if (!enabled) {
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = {
                        Text(
                            "即将推出",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    ),
                    border = null
                )
            } else if (isDownloaded) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = "已下载",
                    tint = Color(0xFF66BB6A),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                AssistChip(
                    onClick = onClick,
                    label = {
                        Text(
                            "下载",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        labelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = null
                )
            }
        }
    }
}

@Composable
private fun TierPill(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/* =====================================================================
 * 云端服务商入口卡
 * ===================================================================== */

@Composable
private fun CloudProviderEntryCard(onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFB74D).copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Cloud,
                    contentDescription = null,
                    tint = Color(0xFFE65100),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "云端 TTS 服务商",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "OpenAI 兼容 · 硅基 · Fish · 悟声（保持 v4.6 行为）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

/* =====================================================================
 * 样式辅助
 * ===================================================================== */

private fun tierStyle(tier: TtsModelTier): Pair<Color, String> = when (tier) {
    TtsModelTier.ULTRA_LIGHT -> Color(0xFF42A5F5) to "极速"
    TtsModelTier.LIGHT -> Color(0xFF66BB6A) to "轻量"
    TtsModelTier.BALANCED -> Color(0xFFFFA726) to "均衡"
    TtsModelTier.QUALITY -> Color(0xFFEF5350) to "高质量"
}

private fun familyIcon(family: String): ImageVector = when (family.lowercase()) {
    "kokoro" -> Icons.Filled.GraphicEq
    "chatterbox" -> Icons.Filled.Mic
    "qwen3-tts" -> Icons.Filled.Memory
    else -> Icons.Filled.Memory
}

private fun familyAccent(family: String): Color = when (family.lowercase()) {
    "kokoro" -> Color(0xFF42A5F5)
    "chatterbox" -> Color(0xFF66BB6A)
    "qwen3-tts" -> Color(0xFFFFA726)
    else -> Color(0xFF90A4AE)
}
