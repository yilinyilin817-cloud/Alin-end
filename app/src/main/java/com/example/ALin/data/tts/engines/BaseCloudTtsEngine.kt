package com.example.ALin.data.tts.engines

import android.util.Log
import com.example.ALin.data.api.TtsVoiceItem
import com.example.ALin.data.tts.TtsEngine
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsParams
import com.example.ALin.data.tts.TtsResult

/**
 * 云端 TTS 引擎包装基类（v2.1 抽象层 Add-Only 基础）
 *
 * **Sprint 1.A 状态**：骨架已就位、注册到 [com.example.ALin.data.tts.TtsEngineRegistry]，
 * 但 [synthesize] 返回 [TtsResult.Failure]（not_wired_in_sprint_1a）。
 *
 * **设计要点**：
 * - 子类必须**不**复制 [com.example.ALin.data.AlinRepository.generateSpeech] 的 4 个
 *   providerType 分支代码（v2.1 N4 约束）。
 * - 真正的"调用 v4.6 业务代码"由 [com.example.ALin.data.AlinRepository.generateSpeechForProvider]
 *   提供（计划 Sprint 1.B 引入；当前为占位）。
 * - 子类按 [boundProviderId] 绑定一条 [com.example.ALin.data.db.TtsProviderEntity]；
 *   切换或卸载时会自动失效。
 */
abstract class BaseCloudTtsEngine(
    override val info: TtsEngineInfo
) : TtsEngine {

    /**
     * 绑定的 TtsProviderEntity.id；为 null 表示"未绑定"（任何调用都会失败）
     */
    protected abstract val boundProviderId: Long?

    /**
     * 实际调用 v4.6 业务代码的统一入口（由 [com.example.ALin.data.AlinRepository] 在初始化时注入）
     */
    @Volatile
    protected var legacyCaller: LegacyTtsCaller? = null

    /** 注入业务调用器（由 AlinRepository 在 init 时调用） */
    fun bindLegacyCaller(caller: LegacyTtsCaller) {
        this.legacyCaller = caller
        Log.d(TAG, "${info.id} bound to legacy caller")
    }

    override suspend fun listVoices(): List<TtsVoiceItem> {
        // 真正的实现委托给 legacyCaller；这里返回空列表以保持抽象层独立
        // 完整实现在 Sprint 1.B 提供
        return emptyList()
    }

    override suspend fun synthesize(
        text: String,
        voice: TtsVoiceItem?,
        params: TtsParams,
        characterId: Long?
    ): TtsResult {
        val pid = boundProviderId
        if (pid == null) {
            return TtsResult.Failure(
                reason = "no_bound_provider",
                engineId = info.id
            )
        }
        val caller = legacyCaller
        if (caller == null) {
            // Sprint 1.A 阶段尚未接入：显式返回该原因，便于 router 降级到其他引擎
            return TtsResult.Failure(
                reason = "not_wired_in_sprint_1a",
                engineId = info.id
            )
        }
        return try {
            caller.synthesize(pid, text, voice, params, characterId)
        } catch (e: Exception) {
            Log.e(TAG, "${info.id} synthesize failed: ${e.message}", e)
            TtsResult.Failure(
                reason = "exception: ${e.javaClass.simpleName}: ${e.message}",
                engineId = info.id
            )
        }
    }

    override fun release() {
        legacyCaller = null
    }

    companion object {
        private const val TAG = "BaseCloudTtsEngine"
    }
}

/**
 * 由 [com.example.ALin.data.AlinRepository] 实现的业务调用器。
 *
 * 该接口**故意**只暴露最少字段：路由器和抽象层不应该知道云端 API 的细节。
 */
fun interface LegacyTtsCaller {
    suspend fun synthesize(
        providerId: Long,
        text: String,
        voice: TtsVoiceItem?,
        params: TtsParams,
        characterId: Long?
    ): TtsResult
}
