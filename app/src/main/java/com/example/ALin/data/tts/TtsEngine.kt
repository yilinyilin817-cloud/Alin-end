package com.example.ALin.data.tts

import com.example.ALin.data.api.TtsVoiceItem
import java.io.File

/**
 * TTS 引擎统一抽象接口（v2.1）
 *
 * 设计目标：让本地 ONNX / 云端 OpenAI 兼容 / 硅基 / Fish / 悟声 / Android 系统 TTS
 * 在业务侧表现为同一个接口，由 [TtsEngineRouter] 统一调度。
 *
 * 业务调用方应只调 [com.example.ALin.data.AlinRepository.generateSpeech]，
 * 不要再直接接触本接口 —— router 默认关闭时，原 v4.6 行为会被完整保留。
 */

/** 引擎类型：用于 UI 分组展示和默认行为识别 */
enum class TtsProviderType {
    /** 本地 ONNX 推理（MeloTTS / YourTTS） */
    LOCAL_ONNX,
    /** 现有 OpenAI 兼容 /audio/speech 协议（硅基也走这条） */
    OPENAI_COMPAT,
    /** 硅基智能的另一种 voiceId 拼装（同样是 OPENAI_COMPAT 协议） */
    SILICON,
    /** Fish Audio /v1/tts */
    FISH,
    /** 悟声 TTS /api/tts/simple-generate */
    WUSHENG,
    /** Android TextToSpeech 兜底（不消耗流量、永远可用） */
    SYSTEM
}

/** 单次合成的可调参数（与 v4.6 TtsProviderEntity 字段对齐） */
data class TtsParams(
    val speed: Double = 1.0,
    val volume: Double = 1.0,
    val pitch: Double = 1.0,
    val format: String = "mp3",
    /** 语言代码 (en, zh, ja...)；null = 自动/引擎默认 */
    val language: String? = null,
    /** 情感标签（[笑][叹气]...）由调用方注入；具体引擎是否识别由实现决定 */
    val emotionTags: String = ""
)

/** 引擎不可用时的原因（用于 UI 提示和 router 降级判断） */
data class TtsAvailability(
    val available: Boolean,
    val hint: String = ""
) {
    companion object {
        val Ready = TtsAvailability(true, "就绪")
        fun notReady(hint: String) = TtsAvailability(false, hint)
    }
}

/** 合成结果：成功给 File，失败给原因；router 据此决定是否降级到下一个引擎 */
sealed class TtsResult {
    data class Success(
        val audio: File,
        val durationMs: Long = 0L,
        val engineId: String = ""
    ) : TtsResult()

    data class Failure(
        val reason: String,
        val engineId: String = ""
    ) : TtsResult()
}

/** 引擎自身信息（用于 PickerSheet 列表） */
data class TtsEngineInfo(
    val id: String,
    val displayName: String,
    val type: TtsProviderType,
    val availability: TtsAvailability
)

/**
 * TTS 引擎接口。
 *
 * 实现约束：
 * 1. [synthesize] 必须是**幂等**的：相同输入产生相同输出，不修改任何外部状态
 * 2. [synthesize] 失败时**必须**返回 [TtsResult.Failure]，**禁止**抛异常
 * 3. [listVoices] 返回的 [TtsVoiceItem] 必须稳定（id 不可重复、displayName 可空）
 * 4. [release] 后引擎**不应**被再次使用；如需复用请重新注册
 */
interface TtsEngine {
    val info: TtsEngineInfo

    /** 同步或异步列出该引擎支持的音色（不抛异常） */
    suspend fun listVoices(): List<TtsVoiceItem>

    /**
     * 合成一段文本到音频文件。
     *
     * @param text  已经过情感标签清洗 / 注入的最终文本
     * @param voice  选中的音色；传 null 时由引擎使用内置默认
     * @param params 速度 / 音量 / 音调等参数
     * @param characterId  业务角色 ID（部分引擎可借此选择角色默认音色）
     */
    suspend fun synthesize(
        text: String,
        voice: TtsVoiceItem?,
        params: TtsParams = TtsParams(),
        characterId: Long? = null
    ): TtsResult

    /** 释放底层资源（model session / engine / connection） */
    fun release()
}
