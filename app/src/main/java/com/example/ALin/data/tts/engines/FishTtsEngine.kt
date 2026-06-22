package com.example.ALin.data.tts.engines

import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsProviderType

/**
 * Fish Audio TTS 引擎包装（v2.1）
 *
 * 对应 v4.6 `providerType = 1` 且走 /v1/tts 流式的云端 TTS 路径。
 *
 * **Sprint 1.A 状态**：仅完成抽象层骨架。
 */
class FishTtsEngine(
    override val boundProviderId: Long?,
    private val providerDisplayName: String
) : BaseCloudTtsEngine(
    info = TtsEngineInfo(
        id = engineId(boundProviderId),
        displayName = "Fish Audio · $providerDisplayName",
        type = TtsProviderType.FISH,
        availability = if (boundProviderId != null) TtsAvailability.Ready
        else TtsAvailability.notReady("未绑定服务商")
    )
) {
    companion object {
        fun engineId(providerId: Long?): String =
            if (providerId == null) "fish:unbound" else "fish:$providerId"
    }
}
