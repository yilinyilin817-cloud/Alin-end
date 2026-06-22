package com.example.ALin.data.tts.engines

import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsProviderType

/**
 * 硅基智能 TTS 引擎包装（v2.1）
 *
 * 对应 v4.6 `providerType = 0` 且 baseUrl 包含 "siliconflow" 的云端 TTS 路径。
 * 协议上仍是 OpenAI 兼容；区别在 voiceId 拼装为 `${modelId}:${voiceId}`。
 *
 * **Sprint 1.A 状态**：仅完成抽象层骨架。
 */
class SiliconTtsEngine(
    override val boundProviderId: Long?,
    private val providerDisplayName: String
) : BaseCloudTtsEngine(
    info = TtsEngineInfo(
        id = engineId(boundProviderId),
        displayName = "硅基智能 · $providerDisplayName",
        type = TtsProviderType.SILICON,
        availability = if (boundProviderId != null) TtsAvailability.Ready
        else TtsAvailability.notReady("未绑定服务商")
    )
) {
    companion object {
        fun engineId(providerId: Long?): String =
            if (providerId == null) "silicon:unbound" else "silicon:$providerId"
    }
}
