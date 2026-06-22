package com.example.ALin.data.tts.engines

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.ALin.data.api.TtsVoiceItem
import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngine
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsParams
import com.example.ALin.data.tts.TtsProviderType
import com.example.ALin.data.tts.TtsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Android 系统 TTS 兜底引擎（v2.1）
 *
 * - 不消耗任何网络流量，永远可用
 * - 中文 / 英文 / 多数语种由设备上已安装的 TTS 引擎决定
 * - 合成出来的音频通过 [MediaPlayer] 播放并写一份 wav 到 cache（与 v4.6 调用约定一致）
 *
 * 限制：
 * - 音色不可枚举（系统 TTS 的 voice 数取决于设备）
 * - 不可录制"流式"音频（系统 API 限制）；只能"一次性合成 → 播放 → 落盘"
 */
class SystemTtsEngine(
    private val context: Context,
    /** 用户偏好语种（zh / en / auto）；null 时跟随系统 Locale */
    private val preferredLanguage: () -> String? = { null }
) : TtsEngine {

    private val initialized = AtomicBoolean(false)
    private val initLock = Any()
    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var lastInitError: String? = null
    @Volatile private var systemVoices: List<TtsVoiceItem> = emptyList()

    override val info: TtsEngineInfo = TtsEngineInfo(
        id = ENGINE_ID,
        displayName = "Android 系统 TTS",
        type = TtsProviderType.SYSTEM,
        availability = TtsAvailability.Ready  // 实时 availability 在 [refreshAvailability] 之后再判定
    )

    private fun ensureInitialized(): Boolean {
        if (initialized.get()) return tts != null
        synchronized(initLock) {
            if (initialized.get()) return tts != null
            val tmp = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val langTag = preferredLanguage() ?: Locale.getDefault().toLanguageTag()
                    val locale = when (langTag.lowercase().take(2)) {
                        "zh" -> Locale.SIMPLIFIED_CHINESE
                        "en" -> Locale.US
                        else -> Locale.getDefault()
                    }
                    val r = tts?.setLanguage(locale)
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.setLanguage(Locale.US)
                    }
                } else {
                    lastInitError = "TextToSpeech init status=$status"
                    Log.w(TAG, "TextToSpeech init failed: $lastInitError")
                }
            }
            tts = tmp
            initialized.set(true)
            // 同步枚举一次 voice（best-effort）
            try {
                systemVoices = tmp.voices?.map { v ->
                    TtsVoiceItem(
                        voice_id = v.name,
                        name = v.locale?.displayName ?: v.name,
                        category = "system",
                        description = "${v.locale?.toLanguageTag() ?: "?"} · ${if (v.isNetworkConnectionRequired) "network" else "local"}"
                    )
                } ?: emptyList()
            } catch (e: Exception) {
                Log.w(TAG, "Enumerate system voices failed: ${e.message}")
            }
            return tts != null && lastInitError == null
        }
    }

    /** 让 [info.availability] 反映真实状态（UI 展示用） */
    fun refreshAvailability() {
        val ok = ensureInitialized()
        val newInfo = info.copy(
            availability = if (ok) TtsAvailability.Ready
            else TtsAvailability.notReady(lastInitError ?: "系统 TTS 初始化失败")
        )
        // 注意：TtsEngineInfo 是 data class，copy 出新对象；调用方需要在 UI 自行轮询
    }

    override suspend fun listVoices(): List<TtsVoiceItem> {
        return if (ensureInitialized()) systemVoices else emptyList()
    }

    override suspend fun synthesize(
        text: String,
        voice: TtsVoiceItem?,
        params: TtsParams,
        characterId: Long?
    ): TtsResult = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext TtsResult.Failure(
                reason = lastInitError ?: "system_tts_not_ready",
                engineId = ENGINE_ID
            )
        }
        val engine = tts ?: return@withContext TtsResult.Failure("tts_null", ENGINE_ID)
        if (text.isBlank()) return@withContext TtsResult.Failure("empty_text", ENGINE_ID)

        // 选定 voice（系统 TTS 接受的 voice name 含 locale 前缀）
        voice?.voice_id?.let { name ->
            try {
                val match = engine.voices?.firstOrNull { it.name == name }
                if (match != null) engine.voice = match
            } catch (_: Exception) { /* 忽略，使用默认 voice */ }
        }
        engine.setSpeechRate(params.speed.toFloat().coerceIn(0.1f, 4.0f))
        // 系统 TTS 无 setVolume / setPitch 公开 API；volume 在 MediaPlayer 阶段再处理

        val outFile = withContext(Dispatchers.IO) {
            File.createTempFile("system_tts_", ".wav", context.cacheDir)
        }

        val synthesisResult: Int = suspendCancellableCoroutine { cont ->
            val listener = object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (cont.isActive) cont.resume(TextToSpeech.SUCCESS)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (cont.isActive) cont.resume(TextToSpeech.ERROR)
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (cont.isActive) cont.resume(errorCode)
                }
            }
            engine.setOnUtteranceProgressListener(listener)
            val r = engine.synthesizeToFile(text, null, outFile, UTTERANCE_ID)
            if (r != TextToSpeech.SUCCESS) {
                if (cont.isActive) cont.resume(r)
            }
            cont.invokeOnCancellation { /* nothing to cancel */ }
        }

        if (synthesisResult != TextToSpeech.SUCCESS || !outFile.exists() || outFile.length() == 0L) {
            outFile.delete()
            return@withContext TtsResult.Failure(
                reason = "synthesize_failed_code=$synthesisResult",
                engineId = ENGINE_ID
            )
        }

        TtsResult.Success(
            audio = outFile,
            durationMs = 0L, // 由调用方用 MediaMetadataRetriever 重新获取
            engineId = ENGINE_ID
        )
    }

    override fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "release() error: ${e.message}")
        }
        tts = null
        initialized.set(false)
    }

    companion object {
        const val ENGINE_ID = "system"
        private const val TAG = "SystemTtsEngine"
        private const val UTTERANCE_ID = "alin-system-tts"
    }
}
