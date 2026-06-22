package com.example.ALin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsProviderType

/**
 * TTS 引擎指示胶囊（v2.1 Sprint 1.E）
 *
 * 显示在 Chat 顶部 / 语音通话页 / 任何需要 TTS 的地方
 * 三种颜色：
 * - 🟢 绿：本地 ONNX 引擎
 * - 🟡 黄：云端引擎
 * - ⚪ 灰：系统 TTS 或未激活（默认）
 */
@Composable
fun TtsEngineIndicator(
    engineInfo: TtsEngineInfo?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val (label, dotColor) = when {
        engineInfo == null -> "未指定" to Color(0xFFBDBDBD)
        engineInfo.type == TtsProviderType.LOCAL_ONNX -> "本地" to Color(0xFF66BB6A)
        engineInfo.type == TtsProviderType.SYSTEM -> "系统" to Color(0xFF90A4AE)
        else -> engineInfo.displayName.take(8) to Color(0xFFFFB74D)
    }
    AssistChip(
        onClick = { onClick?.invoke() },
        label = { Text("🔊 $label", style = MaterialTheme.typography.bodySmall) },
        leadingIcon = {
            Spacer(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            labelColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    )
}
