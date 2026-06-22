package com.example.ALin.data.tts.engines

import android.content.Context
import android.util.Log
import com.example.ALin.data.api.TtsVoiceItem
import com.example.ALin.data.db.VoiceProfileDao
import com.example.ALin.data.db.VoiceProfileEntity
import com.example.ALin.data.tts.LocalChatterboxService
import com.example.ALin.data.tts.SherpaOnnxTtsService
import com.example.ALin.data.tts.TtsDiagnosticInfo
import com.example.ALin.data.tts.LocalTtsEngineFactory
import com.example.ALin.data.tts.TtsAvailability
import com.example.ALin.data.tts.TtsEngine
import com.example.ALin.data.tts.TtsEngineInfo
import com.example.ALin.data.tts.TtsModelSpec
import com.example.ALin.data.tts.TtsParams
import com.example.ALin.data.tts.TtsProviderType
import com.example.ALin.data.tts.TtsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 本地 ONNX TTS 引擎（Sprint 1.D 实装版）
 *
 * **Sprint 1.D 接入**：
 * - 启动时调 [LocalChatterboxService.load] 真正加载 ONNX session
 * - [synthesize] 真正调 ONNX 推理，返回 24kHz mono PCM
 * - 支持声纹克隆：通过 [voiceProfile] 注入用户录制的 embedding
 * - 输出 24kHz mono wav 文件
 *
 * 仍在 Sprint 1.D 范围内（v3.0）：
 * - Kokoro / Qwen3-TTS 也走同样的 [load] 机制，仅需提供对应的 [TtsModelSpec]
 * - 当前实现统一使用 [LocalChatterboxService] 处理声学模型 + 声码器 + 声纹编码
 *   （Chatterbox 的 pipeline 简单独立；Kokoro/Qwen 接入在 Sprint 1.C/Sprint 2）
 */
class LocalOnnxTtsEngine(
    private val spec: TtsModelSpec,
    private val modelDir: File,
    private val appContext: Context,
    private val voiceProfileDao: VoiceProfileDao
) : TtsEngine {

    override val info: TtsEngineInfo = TtsEngineInfo(
        id = engineId(spec),
        displayName = "${spec.displayName} · 本地",
        type = TtsProviderType.LOCAL_ONNX,
        availability = computeAvailability()
    )

    @Volatile private var inferenceSessionReady: Boolean = false

    /** 公开查询引擎是否已加载（供 UI 判断是否需要重新加载） */
    val isLoaded: Boolean get() = inferenceSessionReady

    /**
     * 当前声纹档案（null = 走预置音色）
     * 通过 [bindVoiceProfile] 由 UI 注入
     */
    @Volatile var activeVoiceProfile: VoiceProfileEntity? = null

    /**
     * sherpa-onnx 推理服务（v4.0 新增，用于 Kokoro 等模型）
     * 内置 espeak-ng phonemizer，支持中英文文本直接输入。
     */
    @Volatile private var sherpaService: SherpaOnnxTtsService? = null

    /**
     * 真正的 ONNX 推理服务
     *
     * v3.1 修复：移除 family 限制，支持所有已注册的本地 TTS 模型。
     * 根据 spec.family 自动选择对应的推理服务。
     */
    private val inferenceService: LocalChatterboxService? = when (spec.family) {
        "chatterbox" -> LocalChatterboxService(
            ttsModelPath = File(modelDir, LocalChatterboxService.CHATTERBOX_TTS),
            vocoderModelPath = File(modelDir, LocalChatterboxService.CHATTERBOX_VOCODER),
            conditionalModelPath = File(modelDir, LocalChatterboxService.CHATTERBOX_CONDITIONAL),
            family = "chatterbox",
            embedTokensPath = File(modelDir, LocalChatterboxService.CHATTERBOX_EMBED_TOKENS)
        )
        "kokoro" -> {
            // v4.0: Kokoro 使用 sherpa-onnx 引擎推理（内置 espeak-ng phonemizer）
            sherpaService = SherpaOnnxTtsService(modelDir, "kokoro")
            // 返回 null 表示不使用 LocalChatterboxService
            null
        }
        "qwen3-tts" -> {
            // Qwen3-TTS 使用独立的声学模型和声码器
            val mainModel = File(modelDir, "qwen3-tts-0.6b-base.onnx")
            val vocosModel = File(modelDir, "qwen3-tts-vocos.onnx")
            if (mainModel.exists() && vocosModel.exists()) {
                LocalChatterboxService(
                    ttsModelPath = mainModel,
                    vocoderModelPath = vocosModel,
                    conditionalModelPath = mainModel,
                    family = "qwen3-tts"
                )
            } else null
        }
        else -> {
            Log.w(TAG, "Unknown TTS family: ${spec.family}, attempting generic ONNX loading")
            // 通用回退：尝试使用第一个文件作为主模型
            val firstFile = spec.files.firstOrNull()?.let { File(modelDir, it.fileName) }
            if (firstFile?.exists() == true) {
                LocalChatterboxService(
                    ttsModelPath = firstFile,
                    vocoderModelPath = firstFile,
                    conditionalModelPath = firstFile,
                    family = spec.family
                )
            } else null
        }
    }

    /**
     * 加载 ONNX session（v3.1 支持所有 family）
     */
    suspend fun load(): Boolean = withContext(Dispatchers.IO) {
        try {
            // v4.0: Kokoro 使用 sherpa-onnx 引擎
            val sherpa = sherpaService
            if (sherpa != null) {
                val ok = sherpa.load()
                inferenceSessionReady = ok
                Log.d(TAG, "${spec.id} sherpa-onnx load=${ok}")
                return@withContext ok
            }
            if (inferenceService == null) {
                val msg = "${spec.id} (family=${spec.family}) 推理服务未初始化"
                Log.w(TAG, msg)
                // v4.3 修复：把消息写到 inferenceService.lastLoadError 不可行（inferenceService 为 null），
                // 但 LocalChatterboxService 缺失本身就是状态机的边界情况，提示用户
                return@withContext false
            }
            val ok = inferenceService.load()
            inferenceSessionReady = ok
            Log.d(TAG, "${spec.id} load=${ok}, state=${inferenceService.state}, err=${inferenceService.lastLoadError}")
            ok
        } catch (e: UnsatisfiedLinkError) {
            // v4.3 修复：ORT 原生库加载失败（动态库的 ABI 与设备不匹配 / 库被剥离等），
            // 这一层是 LocalChatterboxService 拿不到的。直接 Log 出来让用户能在 logcat 看到。
            Log.e(TAG, "${spec.id} 原生库加载失败 (UnsatisfiedLinkError): ${e.message}", e)
            inferenceSessionReady = false
            false
        } catch (t: Throwable) {
            // v4.3 修复：用 Throwable 兜底 OOM 等 Error
            Log.e(TAG, "${spec.id} load failed: ${t.message}", t)
            inferenceSessionReady = false
            false
        }
    }

    /** 列出可用的"声音"：预置音色 + 用户声纹档案 */
    override suspend fun listVoices(): List<TtsVoiceItem> {
        if (!inferenceSessionReady) return emptyList()
        val voices = mutableListOf<TtsVoiceItem>()
        // 预置音色
        spec.referenceVoices.forEach { v ->
            voices.add(
                TtsVoiceItem(
                    voice_id = "preset:$v",
                    name = prettifyVoiceId(v),
                    category = "preset",
                    description = "${spec.displayName} 预置音色"
                )
            )
        }
        // 用户声纹档案
        try {
            val list = voiceProfileDao.getByModel(spec.id).first()
            list.forEach { p ->
                voices.add(
                    TtsVoiceItem(
                        voice_id = "profile:${p.id}",
                        name = "🗣️ ${p.displayName}",
                        category = "cloned",
                        description = "声纹档案 · ${p.audioDurationMs / 1000}s"
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to list voice profiles: ${e.message}")
        }
        return voices
    }

    /**
     * 合成语音（v3.1 支持所有 family）
     */
    override suspend fun synthesize(
        text: String,
        voice: TtsVoiceItem?,
        params: TtsParams,
        characterId: Long?
    ): TtsResult = withContext(Dispatchers.IO) {
        // v4.0: Kokoro 使用 sherpa-onnx 引擎推理
        val sherpa = sherpaService
        if (sherpa != null && inferenceSessionReady) {
            val sid = resolveSid(voice)
            val sherpaResult = sherpa.synthesize(
                text = text,
                sid = sid,
                speed = params.speed.toFloat()
            )
            if (sherpaResult is SherpaOnnxTtsService.Result.Failure) {
                return@withContext TtsResult.Failure(
                    reason = sherpaResult.message,
                    engineId = info.id
                )
            }
            val pcm = (sherpaResult as SherpaOnnxTtsService.Result.Success).value
            val wavFile = try {
                val f = File(appContext.cacheDir, "local_tts_${System.currentTimeMillis()}.wav")
                writeWav(f, pcm, sampleRate = 24000)
                f
            } catch (e: Exception) {
                return@withContext TtsResult.Failure(
                    reason = "wav_write_failed: ${e.message}",
                    engineId = info.id
                )
            }
            return@withContext TtsResult.Success(
                audio = wavFile,
                durationMs = (pcm.size * 1000L / 24000),
                engineId = info.id
            )
        }

        val service = inferenceService
        if (service == null || !inferenceSessionReady) {
            return@withContext TtsResult.Failure(
                reason = if (service == null) "engine_family_not_supported" else "session_not_loaded",
                engineId = info.id
            )
        }
        if (text.isBlank()) {
            return@withContext TtsResult.Failure(
                reason = "empty_text",
                engineId = info.id
            )
        }

        // 解析声纹（优先 voice 参数，其次 activeVoiceProfile）
        val embedding: FloatArray? = try {
            val sourceVoice = voice
            if (sourceVoice != null && sourceVoice.voice_id.startsWith("profile:")) {
                val pid = sourceVoice.voice_id.removePrefix("profile:").toLongOrNull()
                if (pid != null) {
                    val p = voiceProfileDao.getById(pid)
                    if (p != null) {
                        voiceProfileDao.touchLastUsed(p.id)
                        blobToFloatArray(p.embeddingBlob)
                    } else null
                } else null
            } else {
                activeVoiceProfile?.let { p ->
                    voiceProfileDao.touchLastUsed(p.id)
                    blobToFloatArray(p.embeddingBlob)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load voice profile embedding: ${e.message}")
            null
        }

        val exaggeration = activeVoiceProfile?.exaggeration ?: 0.0f

        // 调 ONNX
        val inferenceResult = service.synthesize(
            text = text,
            speakerEmbedding = embedding,
            exaggeration = exaggeration,
            voiceId = voice?.voice_id,
            language = params.language
        )
        if (inferenceResult is LocalChatterboxService.Result.Failure) {
            return@withContext TtsResult.Failure(
                reason = inferenceResult.message,
                engineId = info.id
            )
        }
        val pcm = (inferenceResult as LocalChatterboxService.Result.Success).value

        // 写 wav 文件
        val wavFile = try {
            val f = File(appContext.cacheDir, "local_tts_${System.currentTimeMillis()}.wav")
            writeWav(f, pcm, sampleRate = LocalChatterboxService.CHATTERBOX_SAMPLE_RATE)
            f
        } catch (e: Exception) {
            return@withContext TtsResult.Failure(
                reason = "wav_write_failed: ${e.message}",
                engineId = info.id
            )
        }

        TtsResult.Success(
            audio = wavFile,
            durationMs = (pcm.size * 1000L / LocalChatterboxService.CHATTERBOX_SAMPLE_RATE),
            engineId = info.id
        )
    }

    override fun release() {
        inferenceSessionReady = false
        sherpaService?.release()
        inferenceService?.release()
    }

    /** 列出本地模型文件（用于 UI "清理缓存"功能） */
    fun listModelFiles(): List<File> = spec.files.map { File(modelDir, it.fileName) }

    private fun computeAvailability(): TtsAvailability {
        // v3.1 修复：使用核心文件就绪判断，允许部分文件下载完成即可用
        val coreReady = LocalTtsEngineFactory.isSpecCoreReady(appContext, spec)
        return if (coreReady) TtsAvailability.Ready
        else TtsAvailability.notReady("核心模型文件未下载完成")
    }

    private fun prettifyVoiceId(id: String): String =
        id.replace('_', ' ').replaceFirstChar { it.uppercase() }

    /** 获取推理诊断信息 */
    fun getDiagnosticInfo(): TtsDiagnosticInfo? {
        return sherpaService?.lastDiagnostic
    }

    /**
     * v4.3 新增：把 progress 回调传到 LocalChatterboxService，
     * UI 借此显示「正在创建 TTS session…」等实时进度。
     */
    fun setProgressCallback(callback: (String) -> Unit) {
        inferenceService?.onProgress = callback
    }

    /**
     * 获取最近一次加载失败的错误信息。
     * sherpa-onnx 通过 TtsDiagnosticInfo.errorMessage 暴露；
     * chatterbox 通过 LocalChatterboxService.lastLoadError 暴露。
     *
     * v4.3 修复：兜底返回 state 信息，避免出现「未知原因」这种无信息量提示。
     */
    fun getLoadError(): String? {
        sherpaService?.lastDiagnostic?.errorMessage?.let { if (it.isNotBlank()) return it }
        inferenceService?.lastLoadError?.let { if (it.isNotBlank()) return it }
        // 兜底：如果上层的 lastLoadError 都是 null（极少见，例如 release 后调用），
        // 根据 state 合成一条信息
        val chatterbox = inferenceService
        if (chatterbox != null && chatterbox.state == LocalChatterboxService.State.Failed) {
            return "加载失败（具体原因未记录，请查看 logcat 中 LocalChatterboxService）"
        }
        return null
    }

    /** 获取模型输出采样率（Hz） */
    fun getSampleRate(): Int {
        return sherpaService?.sampleRate() ?: LocalChatterboxService.CHATTERBOX_SAMPLE_RATE
    }

    /** 获取可用说话人数量 */
    fun getNumSpeakers(): Int {
        return sherpaService?.numSpeakers() ?: 0
    }

    // =================================================================
    // 工具
    // =================================================================

    private fun blobToFloatArray(blob: ByteArray): FloatArray {
        val bb = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN)
        val arr = FloatArray(blob.size / 4)
        for (i in arr.indices) arr[i] = bb.float
        return arr
    }

    /**
     * float32 mono PCM → 16-bit PCM WAV
     */
    private fun writeWav(file: File, pcm: FloatArray, sampleRate: Int) {
        val numChannels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * numChannels * bitsPerSample / 8
        val blockAlign = numChannels * bitsPerSample / 8
        val dataSize = pcm.size * 2
        val totalSize = 36 + dataSize

        java.io.FileOutputStream(file).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(totalSize)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1)  // PCM
            header.putShort(numChannels.toShort())
            header.putInt(sampleRate)
            header.putInt(byteRate)
            header.putShort(blockAlign.toShort())
            header.putShort(bitsPerSample.toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataSize)
            fos.write(header.array())

            val buf = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in pcm) {
                val s16 = (sample.coerceIn(-1f, 1f) * 32767).toInt().toShort()
                buf.putShort(s16)
            }
            fos.write(buf.array())
        }
    }

    /**
     * 解析 voice_id → sherpa-onnx sid（说话人索引）
     * Kokoro multi-lang-v1_0 的 voice_id 格式为 "preset:af_sky"，
     * 需要映射到对应的 sid（0-52，非连续索引）
     *
     * 说话人 ID 映射（kokoro-multi-lang-v1_0，53 speakers）：
     * af_alloy=0, af_aoede=1, af_bella=2, af_heart=3, af_jessica=4,
     * af_kore=5, af_nicole=6, af_nova=7, af_river=8, af_sarah=9,
     * af_sky=10, am_adam=11, am_echo=12, am_eric=13, am_fenrir=14,
     * am_liam=15, am_michael=16, am_onyx=17, am_puck=18, am_santa=19,
     * bf_alice=20, bf_emma=21, bf_isabella=22, bf_lily=23, bm_daniel=24,
     * bm_fable=25, bm_george=26, bm_lewis=27, ef_dora=28, em_alex=29,
     * ff_siwis=30, hf_alpha=31, hf_beta=32, hm_omega=33, hm_psi=34,
     * if_sara=35, im_nicola=36, jf_alpha=37, jf_gongitsune=38,
     * jf_nezumi=39, jf_tebukuro=40, jm_kumo=41,
     * pf_dora=42, pm_alex=43, pm_santa=44,
     * zf_xiaobei=45, zf_xiaoni=46, zf_xiaoxiao=47, zf_xiaoyi=48,
     * zm_yunjian=49, zm_yunxi=50, zm_yunxia=51, zm_yunyang=52
     */
    private fun resolveSid(voice: TtsVoiceItem?): Int {
        if (voice == null) return 0
        val vid = voice.voice_id
        if (vid.startsWith("preset:")) {
            val name = vid.removePrefix("preset:")
            // 使用 Kokoro 官方说话人 ID 映射
            val sid = KOKORO_SPEAKER_IDS[name]
            if (sid != null) return sid
            // 回退：查找在 referenceVoices 中的索引
            val idx = spec.referenceVoices.indexOf(name)
            if (idx >= 0) return idx
        }
        // 尝试直接解析为数字
        return vid.toIntOrNull() ?: 0
    }

    companion object {
        private const val TAG = "LocalOnnxTtsEngine"
        fun engineId(spec: TtsModelSpec): String = "local-onnx:${spec.id}"

        /** Kokoro multi-lang 说话人名称 → ID 映射表 */
        private val KOKORO_SPEAKER_IDS = mapOf(
            // 英文女声
            "af_alloy" to 0, "af_aoede" to 1, "af_bella" to 2, "af_heart" to 3,
            "af_jessica" to 4, "af_kore" to 5, "af_nicole" to 6, "af_nova" to 7,
            "af_river" to 8, "af_sarah" to 9, "af_sky" to 10,
            // 英文男声
            "am_adam" to 11, "am_echo" to 12, "am_eric" to 13, "am_fenrir" to 14,
            "am_liam" to 15, "am_michael" to 16, "am_onyx" to 17, "am_puck" to 18,
            "am_santa" to 19,
            // 英式英语
            "bf_alice" to 20, "bf_emma" to 21, "bf_isabella" to 22, "bf_lily" to 23,
            "bm_daniel" to 24, "bm_fable" to 25, "bm_george" to 26, "bm_lewis" to 27,
            // 其他语种
            "ef_dora" to 28, "em_alex" to 29, "ff_siwis" to 30,
            "hf_alpha" to 31, "hf_beta" to 32, "hm_omega" to 33, "hm_psi" to 34,
            "if_sara" to 35, "im_nicola" to 36,
            "jf_alpha" to 37, "jf_gongitsune" to 38, "jf_nezumi" to 39,
            "jf_tebukuro" to 40, "jm_kumo" to 41,
            "pf_dora" to 42, "pm_alex" to 43, "pm_santa" to 44,
            // 中文女声
            "zf_xiaobei" to 45, "zf_xiaoni" to 46, "zf_xiaoxiao" to 47, "zf_xiaoyi" to 48,
            // 中文男声
            "zm_yunjian" to 49, "zm_yunxi" to 50, "zm_yunxia" to 51, "zm_yunyang" to 52
        )

        /** 工厂方法：直接从 spec + appContext + dao 构造 */
        fun create(
            spec: TtsModelSpec,
            appContext: Context,
            voiceProfileDao: VoiceProfileDao
        ): LocalOnnxTtsEngine {
            return LocalOnnxTtsEngine(
                spec = spec,
                modelDir = LocalTtsEngineFactory.modelDir(appContext, spec),
                appContext = appContext,
                voiceProfileDao = voiceProfileDao
            )
        }
    }
}
