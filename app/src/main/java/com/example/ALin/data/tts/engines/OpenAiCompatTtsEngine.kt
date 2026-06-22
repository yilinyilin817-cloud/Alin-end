package com.example.ALin.data.tts.engines

import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsProviderType

/**
 * OpenAI 兼容 /audio/speech 协议的引擎包装（v2.1）
 *
 * 对应 v4.6 `providerType = 0` 的云端 TTS 路径。
 *
 * **Sprint 1.A 状态**：仅完成抽象层骨架；synthesize 走 legacyCaller（尚未在
 * AlinRepository 注入，会返回 not_wired_in_sprint_1a）。
 */
class OpenAiCompatTtsEngine(
    override val boundProviderId: Long?,
    private val providerDisplayName: String
) : BaseCloudTtsEngine(
    info = TtsEngineInfo(
        id = engineId(boundProviderId),
        displayName = "OpenAI 兼容 · $providerDisplayName",
        type = TtsProviderType.OPENAI_COMPAT,
        availability = if (boundProviderId != null) TtsAvailability.Ready
        else TtsAvailability.notReady("未绑定服务商")
    )
) {
    companion object {
        fun engineId(providerId: Long?): String =
            if (providerId == null) "openai-compat:unbound" else "openai-compat:$providerId"
    }
}
