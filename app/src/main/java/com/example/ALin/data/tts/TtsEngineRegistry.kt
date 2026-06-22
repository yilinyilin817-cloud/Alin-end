package com.example.ALin.data.tts

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList

/**
 * TTS 引擎注册中心（v2.1）
 *
 * - 单实例，全局可访问
 * - 引擎在 [com.example.ALin.AlinApplication.onCreate] 中注册
 * - 用户在 [TtsEnginePickerSheet] 中选择的引擎 id 必须在此注册过
 * - 注册顺序会影响 PickerSheet 中的展示顺序（先注册在前）
 *
 * 注意：默认包含一个特殊的 "__legacy_active_provider__" 哨兵，
 * 表示"沿用 v4.6 行为，使用 TtsProviderEntity.isActive=true 的那条"。
 * 该哨兵不会被实际调用 synthesize（router 会识别它并走老路径），
 * 仅在 PickerSheet 中作为"默认"项显示。
 */
object TtsEngineRegistry {

    private const val TAG = "TtsEngineRegistry"

    /** 哨兵：表示"沿用 v4.6 行为"。不要在任何 engine 实现中使用此 id。 */
    const val LEGACY_ENGINE_ID = "__legacy_active_provider__"

    private val engines = CopyOnWriteArrayList<TtsEngine>()

    /** 内部版本号，每次注册/注销时递增，供 UI 订阅刷新 */
    private val _changeSignal = MutableStateFlow(0)
    val changeSignal: StateFlow<Int> = _changeSignal.asStateFlow()

    /** 注册一个引擎；已存在同 id 的会被替换 */
    fun register(engine: TtsEngine) {
        engines.removeAll { it.info.id == engine.info.id }
        engines.add(engine)
        _changeSignal.value++
        Log.d(TAG, "Registered TTS engine: ${engine.info.id} (${engine.info.displayName})")
    }

    /** 注销一个引擎（用于热卸载/替换） */
    fun unregister(engineId: String) {
        val it = engines.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.info.id == engineId) {
                e.release()
                it.remove()
                _changeSignal.value++
                Log.d(TAG, "Unregistered TTS engine: $engineId")
                return
            }
        }
    }

    /** 列出全部已注册引擎（不包含哨兵） */
    fun all(): List<TtsEngine> = engines.toList()

    /** 按 id 查找；找不到返回 null */
    fun get(engineId: String): TtsEngine? = engines.firstOrNull { it.info.id == engineId }

    /** 测试 / 调试用：清空所有引擎 */
    internal fun clearForTest() {
        engines.forEach { it.release() }
        engines.clear()
        _changeSignal.value++
    }
}
