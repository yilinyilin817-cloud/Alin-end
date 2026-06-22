package com.example.ALin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsEngineRegistry
import com.example.ALin.data.tts.TtsProviderType
import com.example.ALin.ui.components.GlassmorphicSurface

/**
 * TTS 引擎切换弹层（v2.1 Sprint 1.E）
 *
 * 用户点 Chat 顶部"🔊 当前引擎" 胶囊时弹出
 * 列出所有已注册引擎（本地 + 云端 + 系统）+ 一个"保持默认"项
 * 选中后写 SharedPreferences，路由器下次请求时启用
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsEnginePickerSheet(
    currentEngineId: String?,
    onPick: (engineId: String) -> Unit,
    onUseLegacyDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val engines = TtsEngineRegistry.all()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("🔊 切换 TTS 引擎", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "选择后立即生效；选「默认」会使用各角色自带的云端 TTS。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            // 默认项（保持 v4.6 行为）
            EngineOption(
                title = "默认（使用角色原有 TTS）",
                subtitle = "v4.6 行为 · 不接管",
                accent = Color(0xFFBDBDBD),
                isSelected = currentEngineId == null,
                onClick = {
                    onUseLegacyDefault()
                    onDismiss()
                }
            )
            Spacer(Modifier.height(12.dp))

            Text("可用引擎", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.height(360.dp)) {
                items(engines) { engine ->
                    val accent = when (engine.info.type) {
                        TtsProviderType.LOCAL_ONNX -> Color(0xFF66BB6A)
                        TtsProviderType.SYSTEM -> Color(0xFF90A4AE)
                        else -> Color(0xFFFFB74D)
                    }
                    EngineOption(
                        title = engine.info.displayName,
                        subtitle = if (engine.info.availability.available) "✅ 就绪"
                        else "⏳ ${engine.info.availability.hint}",
                        accent = accent,
                        isSelected = engine.info.id == currentEngineId,
                        onClick = {
                            onPick(engine.info.id)
                            onDismiss()
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun EngineOption(
    title: String,
    subtitle: String,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    GlassmorphicSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        edgeColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.size(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isSelected) {
            Icon(Icons.Filled.Check, contentDescription = "已选", tint = MaterialTheme.colorScheme.primary)
        }
        }
    }
}
