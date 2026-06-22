package com.example.ALin.data.tts

import android.content.Context
import android.util.Log
import com.example.ALin.data.api.TtsVoiceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * TTS 引擎路由器（v2.1）
 *
 * 核心职责：
 * 1. 维护"当前激活的引擎 id"
 * 2. 决定一次 [synthesize] 调用是走新 router 路径还是 v4.6 老路径
 * 3. 当 router 启用且首选引擎失败时，按"降级链"尝试其他引擎
 *
 * **双轨默认行为（零破坏保证）**：
 * - 首次安装时 [isEnabled] = false，所有 [synthesize] 调用直接走老 `AlinRepository.generateSpeech()`
 * - 用户在 [com.example.ALin.ui.screens.TtsEnginePickerSheet] 显式选择"非默认"引擎后，[isEnabled] = true
 * - 再次选择"沿用 v4.6"（哨兵 id）后，[isEnabled] = false
 *
 * 该 router 不持有任何云端 API 凭据；具体凭据由各 [TtsEngine] 实现内部从 `TtsProviderEntity` 读取。
 */
class TtsEngineRouter(
    private val context: Context,
    private val registry: TtsEngineRegistry = TtsEngineRegistry
) {
    private val prefs = context.getSharedPreferences("alin_tts_router", Context.MODE_PRIVATE)

    private val _activeEngineId = MutableStateFlow(loadActiveEngineId())
    /** 当前激活的引擎 id；哨兵 = [TtsEngineRegistry.LEGACY_ENGINE_ID] 表示走老路径 */
    val activeEngineId: StateFlow<String> = _activeEngineId.asStateFlow()

    private val _autoFallback = MutableStateFlow(prefs.getBoolean(KEY_AUTO_FALLBACK, true))
    /** 是否在首选引擎失败时自动降级到其他引擎 */
    val autoFallback: StateFlow<Boolean> = _autoFallback.asStateFlow()

    /** router 是否启用（false = 走 v4.6 老路径） */
    val isEnabled: Boolean
        get() = _activeEngineId.value != TtsEngineRegistry.LEGACY_ENGINE_ID

    /** 当前激活的引擎（当 isEnabled=false 时返回 null） */
    val activeEngine: TtsEngine?
        get() = registry.get(_activeEngineId.value)

    /**
     * 切换激活的引擎。
     * - 传入 [TtsEngineRegistry.LEGACY_ENGINE_ID] 等同于 selectLegacy()
     * - 传入已注册的引擎 id 切换到对应引擎
     * - 传入未注册的 id 会被忽略并打 log
     */
    fun selectEngine(engineId: String) {
        if (engineId == TtsEngineRegistry.LEGACY_ENGINE_ID) {
            selectLegacy()
            return
        }
        val engine = registry.get(engineId)
        if (engine == null) {
            Log.w(TAG, "selectEngine: engine '$engineId' not registered, ignored")
            return
        }
        prefs.edit().putString(KEY_ACTIVE_ENGINE_ID, engineId).apply()
        _activeEngineId.value = engineId
        Log.d(TAG, "Active TTS engine switched to: $engineId (${engine.info.displayName})")
    }

    /** 切回 v4.6 老路径（任何业务调用方都不感知） */
    fun selectLegacy() {
        prefs.edit().putString(KEY_ACTIVE_ENGINE_ID, TtsEngineRegistry.LEGACY_ENGINE_ID).apply()
        _activeEngineId.value = TtsEngineRegistry.LEGACY_ENGINE_ID
        Log.d(TAG, "Active TTS engine switched to: LEGACY (v4.6 behavior)")
    }

    fun setAutoFallback(enabled: Boolean) {
        _autoFallback.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_FALLBACK, enabled).apply()
    }

    /**
     * 列出引擎清单：第一个永远是"沿用 v4.6"哨兵项；之后是所有已注册引擎。
     * 供 [com.example.ALin.ui.screens.TtsEnginePickerSheet] 使用。
     */
    fun listEngineInfos(): List<TtsEngineInfo> {
        val legacy = TtsEngineInfo(
            id = TtsEngineRegistry.LEGACY_ENGINE_ID,
            displayName = "沿用现有服务商（v4.6 行为）",
            type = TtsProviderType.OPENAI_COMPAT, // 占位，不会被使用
            availability = TtsAvailability.Ready
        )
        val registered = registry.all().map { it.info }
        return listOf(legacy) + registered
    }

    /**
     * 合成（router 主入口）。调用方应在 router 启用时调用本方法。
     *
     * - 启用时：先调 [activeEngine]；失败且 [autoFallback] = true 时按注册顺序遍历其他引擎
     * - 禁用时：直接返回 Failure（让调用方走 v4.6 老路径）
     */
    suspend fun synthesize(
        text: String,
        voice: TtsVoiceItem? = null,
        params: TtsParams = TtsParams(),
        characterId: Long? = null
    ): TtsResult {
        if (!isEnabled) {
            return TtsResult.Failure(
                reason = "router_disabled",
                engineId = TtsEngineRegistry.LEGACY_ENGINE_ID
            )
        }
        val primary = activeEngine ?: return TtsResult.Failure(
            reason = "active_engine_not_found",
            engineId = _activeEngineId.value
        )

        val primaryResult = try {
            primary.synthesize(text, voice, params, characterId)
        } catch (e: Exception) {
            // 引擎实现违反"不抛异常"契约时兜底
            Log.e(TAG, "Engine ${primary.info.id} threw exception: ${e.message}", e)
            TtsResult.Failure(reason = "exception: ${e.javaClass.simpleName}: ${e.message}", engineId = primary.info.id)
        }

        if (primaryResult is TtsResult.Success) return primaryResult

        if (!_autoFallback.value) return primaryResult

        // 降级链：按注册顺序（跳过首选）尝试
        val candidates = registry.all().filter { it.info.id != primary.info.id && it.info.availability.available }
        for (engine in candidates) {
            Log.w(TAG, "Falling back to engine: ${engine.info.id} (primary ${primary.info.id} failed: ${(primaryResult as? TtsResult.Failure)?.reason})")
            val result = try {
                engine.synthesize(text, voice, params, characterId)
            } catch (e: Exception) {
                Log.e(TAG, "Fallback engine ${engine.info.id} threw: ${e.message}", e)
                TtsResult.Failure(reason = "exception: ${e.message}", engineId = engine.info.id)
            }
            if (result is TtsResult.Success) return result
        }
        return primaryResult
    }

    private fun loadActiveEngineId(): String =
        prefs.getString(KEY_ACTIVE_ENGINE_ID, TtsEngineRegistry.LEGACY_ENGINE_ID)
            ?: TtsEngineRegistry.LEGACY_ENGINE_ID

    companion object {
        private const val TAG = "TtsEngineRouter"
        private const val KEY_ACTIVE_ENGINE_ID = "active_engine_id"
        private const val KEY_AUTO_FALLBACK = "auto_fallback"
    }
}
