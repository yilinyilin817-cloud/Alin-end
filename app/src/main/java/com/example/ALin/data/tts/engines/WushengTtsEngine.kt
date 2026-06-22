package com.example.ALin.data.tts.engines

import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsProviderType

/**
 * 悟声 TTS 引擎包装（v2.1）
 *
 * 对应 v4.6 `providerType = 2` 的云端 TTS 路径（/api/tts/simple-generate，含 JSON 二次下载）。
 *
 * **Sprint 1.A 状态**：仅完成抽象层骨架。
 */
class WushengTtsEngine(
    override val boundProviderId: Long?,
    private val providerDisplayName: String
) : BaseCloudTtsEngine(
    info = TtsEngineInfo(
        id = engineId(boundProviderId),
        displayName = "悟声 · $providerDisplayName",
        type = TtsProviderType.WUSHENG,
        availability = if (boundProviderId != null) TtsAvailability.Ready
        else TtsAvailability.notReady("未绑定服务商")
    )
) {
    companion object {
        fun engineId(providerId: Long?): String =
            if (providerId == null) "wusheng:unbound" else "wusheng:$providerId"
    }
}
