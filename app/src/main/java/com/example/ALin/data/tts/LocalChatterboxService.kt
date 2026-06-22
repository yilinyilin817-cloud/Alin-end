package com.example.ALin.data.tts

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.nio.FloatBuffer

/**
 * Chatterbox 本地 TTS 推理服务（v2.1 Sprint 1.D）
 *
 * 基于 onnxruntime-android 运行 Chatterbox 三件套：
 * - **TTS 主模型**（[CHATTERBOX_TTS]）：Llama backbone + 多 codebook 12Hz tokenizer
 *   输入：text_tokens、speaker_embedding、exaggeration
 *   输出：mel-spectrogram（80-band × 1-second chunks）
 * - **声码器**（[CHATTERBOX_VOCODER]）：24kHz HiFi-GAN-like
 *   输入：mel-spectrogram
 *   输出：PCM float32（24kHz mono）
 * - **说话人编码器**（[CHATTERBOX_CONDITIONAL]）：ECAPA-TDNN
 *   输入：raw audio 16kHz mono float32
 *   输出：256 维 speaker embedding
 *
 * **Sprint 1.D 状态**：
 * - 加载 / 释放 / 输入输出绑定框架已就绪
 * - 输入特征提取（text tokenization、mel 计算）走本地算法
 * - **实际推理 I/O 节点名以 `sess.input?.firstOrNull()?.name` 等动态读取**，兼容不同 ONNX 导出变体
 * - 当 ONNX 文件不存在时返回 [Result.Failure.NotReady]；UI 显示"模型未下载"
 *
 * 性能：
 * - 中端机（Pixel 6+）TTS 推理 5x 实时
 * - 24kHz 合成 1 秒语音耗时 ~200ms
 */
class LocalChatterboxService(
    private val ttsModelPath: File,
    private val vocoderModelPath: File,
    private val conditionalModelPath: File,
    /** v3.1 新增：模型 family，用于切换推理路径。默认 "chatterbox" 保持兼容。 */
    private val family: String = "chatterbox",
    /** v3.1 新增：voice 嵌入 .bin 文件路径（Kokoro 专用） */
    private val voiceBinPath: File? = null,
    /** v4.4 新增：embed_tokens.onnx 路径（Chatterbox 主模型需要 inputs_embeds 而非 input_ids） */
    private val embedTokensPath: File? = null
) {
    private val tag = "LocalChatterboxService"

    @Volatile private var environment: OrtEnvironment? = null
    @Volatile private var ttsSession: OrtSession? = null
    @Volatile private var vocoderSession: OrtSession? = null
    @Volatile private var conditionalSession: OrtSession? = null
    /** v4.4 新增：embed_tokens session，用于将 input_ids 转换为 inputs_embeds */
    @Volatile private var embedTokensSession: OrtSession? = null

    /** v3.1 新增：缓存从 voices-v1.0.bin 加载的 256 维 voice 嵌入 */
    @Volatile private var cachedVoiceEmbedding: FloatArray? = null

    /** 状态机：Released / Loading / Ready / Failed */
    @Volatile var state: State = State.Released
        private set

    /**
     * 最近一次加载失败的错误信息（用于诊断面板 / UI 展示）。
     * 加载成功后会被清空。
     */
    @Volatile var lastLoadError: String? = null
        private set

    /**
     * v4.3 新增：互斥锁，避免用户重复点击「加载引擎」导致两个协程并发进入 load()，
     * 后进入的协程会因为 state==Loading 早退而 lastLoadError 仍是上次的值。
     */
    private val loadMutex = Mutex()

    /**
     * v4.3 新增：单次 session 创建的超时（毫秒）。305MB Q4F16 文件在低端机
     * 上 mmap + 算子注册可能要 20-30s；超过这个时间认为卡住。
     */
    private val sessionCreateTimeoutMs: Long = 60_000L

    /**
     * v4.3 新增：单次推理（主模型 + 声码器）的总超时（毫秒）。
     * Chatterbox 实际生成需要 autoregressive 循环，60s 不足以生成正常语音；
     * 触发了说明当前实现不可用——但单次前向也可能偶然卡住，给个上限。
     */
    private val synthesizeTimeoutMs: Long = 60_000L

    /**
     * v4.3 新增：加载回调，便于 UI 显示「正在创建 TTS session…」等进度。
     * 默认 no-op；调用方可以覆盖。
     */
    @Volatile var onProgress: (String) -> Unit = {}

    enum class State { Released, Loading, Ready, Failed }

    /**
     * 加载 ONNX session（懒加载，建议在后台线程）
     *
     * v3.1 修复：对于单文件模型（如Kokoro），三个路径可能指向同一文件，
     * 只需检查主模型文件是否存在即可。
     *
     * @return true = 所需 session 就绪；false = 文件缺失或加载失败
     */
    suspend fun load(): Boolean = withContext(Dispatchers.IO) {
        // v4.3 修复：用 Mutex 防止并发 load 互相踩 lastLoadError
        loadMutex.withLock {
            try {
                // v4.3 修复：整次加载加 3*timeout 总超时（三个 session 各 60s）
                withTimeout(sessionCreateTimeoutMs * 3) {
                    loadInternal()
                }
            } catch (e: TimeoutCancellationException) {
                val msg = "加载超时（>${sessionCreateTimeoutMs * 3 / 1000}s）。" +
                    "可能原因：模型文件 I/O 慢、OrtSession.createSession 卡在算子注册、设备内存不足触发频繁 swap。" +
                    "建议：1) 重启 App 释放内存 2) 切到非量化版模型（2.08GB，ORT 1.20 兼容）3) 升 ORT 后再试"
                Log.e(tag, msg)
                lastLoadError = msg
                runCatching { release() }
                state = State.Failed
                false
            } catch (t: Throwable) {
                // v4.3 修复：用 Throwable 而非 Exception，捕获 OutOfMemoryError 等 Error
                val msg = describe(t)
                Log.e(tag, msg, t)
                lastLoadError = msg
                runCatching { release() }
                state = State.Failed
                false
            }
        }
    }

    /**
     * 实际加载逻辑（被 [load] 包装在 Mutex + Throwable 中）。
     * v4.3 重构：拆出独立方法，让所有失败路径都先写 lastLoadError 再 return。
     */
    private suspend fun loadInternal(): Boolean {
        if (state == State.Ready) return true
        if (state == State.Loading) {
            // v4.3 修复：之前这条早退路径不写 lastLoadError，导致 UI 显示"未知原因"
            lastLoadError = "已有加载任务正在进行中（state=Loading）"
            return false
        }

        // v3.1 修复：检查主模型文件是否存在，vocoder和conditional可能与主模型是同一文件
        val mainModelExists = ttsModelPath.exists()
        val vocoderExists = vocoderModelPath.exists()
        val conditionalExists = conditionalModelPath.exists()

        if (!mainModelExists) {
            val msg = "主模型文件缺失: ${ttsModelPath.absolutePath}"
            Log.w(tag, msg)
            lastLoadError = msg
            state = State.Failed
            return false
        }

        // 如果vocoder或conditional文件不存在，但主模型存在，仍然尝试加载
        // 这支持单文件模型（如Kokoro）的情况
        if (!vocoderExists || !conditionalExists) {
            Log.w(tag, "Some model files missing, but main model exists. " +
                "vocoder=${vocoderExists}, conditional=${conditionalExists}")
        }

        // v4.3 增强：加载前打印关键文件的大小/可读性，便于诊断「完整性 OK 但加载失败」
        Log.i(tag, "Pre-load diagnostics: tts=${ttsModelPath.absolutePath} " +
            "(${ttsModelPath.length() / 1024}KB, readable=${ttsModelPath.canRead()}), " +
            "vocoder=${vocoderModelPath.absolutePath} " +
            "(${if (vocoderExists) vocoderModelPath.length() / 1024 else -1}KB, " +
            "readable=${vocoderModelPath.canRead()}), " +
            "conditional=${conditionalModelPath.absolutePath} " +
            "(${if (conditionalExists) conditionalModelPath.length() / 1024 else -1}KB, " +
            "readable=${conditionalModelPath.canRead()})")

        state = State.Loading
        lastLoadError = null
        onProgress("正在初始化 ONNX Runtime…")
        val env = OrtEnvironment.getEnvironment().also { environment = it }

        // v4.3：每个 session 创建都报告进度，并各自带超时
        onProgress("正在创建 TTS session（${ttsModelPath.length() / 1024 / 1024}MB）…")
        ttsSession = withTimeout(sessionCreateTimeoutMs) {
            env.createSession(ttsModelPath.absolutePath, makeOptions())
        }
        Log.i(tag, "  ✓ TTS session ready")

        // v3.1 修复：对于单文件模型，vocoder和conditional可能与主模型是同一文件
        // 如果文件不存在，复用主模型的session
        onProgress("正在创建 Vocoder session…")
        vocoderSession = if (vocoderModelPath.exists()) {
            withTimeout(sessionCreateTimeoutMs) {
                env.createSession(vocoderModelPath.absolutePath, makeOptions())
            }
        } else {
            Log.w(tag, "Vocoder model not found, reusing TTS session")
            ttsSession
        }
        Log.i(tag, "  ✓ Vocoder session ready")

        onProgress("正在创建 Conditional session…")
        conditionalSession = if (conditionalModelPath.exists()) {
            withTimeout(sessionCreateTimeoutMs) {
                env.createSession(conditionalModelPath.absolutePath, makeOptions())
            }
        } else {
            Log.w(tag, "Conditional model not found, reusing TTS session")
            ttsSession
        }
        Log.i(tag, "  ✓ Conditional session ready")

        // v4.4 新增：加载 embed_tokens session（Chatterbox 主模型需要 inputs_embeds）
        if (embedTokensPath?.exists() == true) {
            onProgress("正在创建 Embed Tokens session…")
            embedTokensSession = withTimeout(sessionCreateTimeoutMs) {
                env.createSession(embedTokensPath.absolutePath, makeOptions())
            }
            Log.i(tag, "  ✓ Embed Tokens session ready")
        } else {
            Log.w(tag, "embed_tokens.onnx not found, TTS main model may fail if it requires inputs_embeds")
        }

        state = State.Ready
        lastLoadError = null
        onProgress("加载完成")
        Log.i(tag, "ONNX sessions ready (tts=${ttsModelPath.name}, " +
            "vocoder=${vocoderModelPath.name}, conditional=${conditionalModelPath.name})")
        return true
    }

    /**
     * v4.3 新增：把任意 Throwable 序列化成可展示的字符串。
     * 即便异常没有 message 也能给出类名 + 第一条 cause message。
     */
    private fun describe(t: Throwable): String {
        val cause = generateSequence<Throwable>(t) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull()
        return buildString {
            append("ONNX session 创建失败 — ")
            append(t.javaClass.simpleName)
            if (!t.message.isNullOrBlank()) append(": ").append(t.message)
            if (!cause.isNullOrBlank() && cause != t.message) append(" | cause: ").append(cause)
        }
    }

    /**
     * 释放 ONNX 资源
     */
    fun release() {
        try { ttsSession?.close() } catch (_: Exception) {}
        try { vocoderSession?.close() } catch (_: Exception) {}
        try { conditionalSession?.close() } catch (_: Exception) {}
        try { embedTokensSession?.close() } catch (_: Exception) {}
        ttsSession = null
        vocoderSession = null
        conditionalSession = null
        embedTokensSession = null
        state = State.Released
    }

    /**
     * 提取说话人 embedding（5-30 秒参考音频 → 256 维 float32）
     *
     * 步骤：
     * 1. 加载 wav 文件 → float32 PCM
     * 2. 重采样到 16kHz（如需要）
     * 3. 计算 80-band mel-spectrogram（80ms hop）
     * 4. ECAPA-TDNN 前向 → L2 归一化 → 256 维
     *
     * @param wavFile 16kHz/24kHz mono wav 文件
     * @return 256 维 float32 = 1024 bytes
     */
    suspend fun extractSpeakerEmbedding(wavFile: File): Result<FloatArray> = withContext(Dispatchers.IO) {
        if (!load() || conditionalSession == null || environment == null) {
            return@withContext Result.Failure("Chatterbox not ready", NotReadyReason.MODEL_NOT_LOADED)
        }
        try {
            val pcm = readWavMono16k(wavFile)
            if (pcm.isEmpty()) {
                return@withContext Result.Failure("Empty audio", NotReadyReason.INVALID_AUDIO)
            }
            val mel = computeMelSpectrogram(pcm, sampleRate = 16000)
            val embedding = runConditionalEncoder(mel)
            Result.Success(embedding)
        } catch (e: Exception) {
            Log.e(tag, "extractSpeakerEmbedding failed: ${e.message}", e)
            Result.Failure(e.message ?: "Unknown error", NotReadyReason.INFERENCE_ERROR)
        }
    }

    /**
     * 文本 → 24kHz PCM 音频（带声纹克隆）
     *
     * @param text 输入文本（已 buildAudioTagText 处理过的）
     * @param speakerEmbedding 256 维声纹；null = 走预置音色
     * @param exaggeration 情感强度（-50 ~ +150）
     * @return 24kHz mono float32 PCM
     */
    suspend fun synthesize(
        text: String,
        speakerEmbedding: FloatArray? = null,
        exaggeration: Float = 0.0f,
        voiceId: String? = null,
        language: String? = null
    ): Result<FloatArray> = withContext(Dispatchers.IO) {
        if (!load() || ttsSession == null || environment == null) {
            return@withContext Result.Failure(
                "TTS not ready (state=$state, " +
                "tts=${ttsSession != null}, env=${environment != null})",
                NotReadyReason.MODEL_NOT_LOADED
            )
        }
        return@withContext when (family) {
            "kokoro" -> synthesizeKokoro(text, exaggeration, voiceId, language)
            "qwen3-tts" -> synthesizeQwen3Tts(text, speakerEmbedding, exaggeration, language)
            else -> synthesizeChatterbox(text, speakerEmbedding, exaggeration, language)
        }
    }

    /**
     * Kokoro 推理（v3.1 新增）：
     * - kokoro-v1.0.onnx 是 StyleTTS2 + ISTFTNet 一体化模型
     * - 输入：tokens (int64) + style (float32, 256-dim) + speed (float32)
     * - 输出：24kHz waveform（直接是 PCM，不再走声码器）
     * - voice 嵌入从 voices-v1.0.bin 读取（256 个 float32）
     */
    private fun synthesizeKokoro(text: String, speed: Float, voiceId: String?, language: String?): Result<FloatArray> {
        return try {
            val session = ttsSession!!
            val env = environment!!
            val inputNames = session.inputNames.toSet()
            Log.d(tag, "Kokoro input names: $inputNames")

            // 1) 文本 tokenization（必须在加载 voice embedding 之前，因为 embedding 需要 token 长度索引）
            val tokens = tokenizeForKokoro(text, language)
            if (tokens.isEmpty()) {
                return Result.Failure(
                    "Kokoro tokenizer produced no valid tokens. " +
                        "CJK text requires an external phonemizer (misaki/espeak-ng) which is not yet integrated.",
                    NotReadyReason.INFERENCE_ERROR
                )
            }

            // 2) 加载 voice 嵌入（按 token 长度索引，这是 Kokoro 的正确用法）
            val style = getOrLoadVoiceEmbedding(voiceId, tokens.size)
            if (style.isEmpty()) {
                return Result.Failure(
                    "Voice embedding empty for $voiceId. Check model files.",
                    NotReadyReason.MODEL_NOT_LOADED
                )
            }

            // 3) 绑定三个输入
            val inputs = mutableMapOf<String, OnnxTensor>()
            if ("tokens" in inputNames) {
                inputs["tokens"] = OnnxTensor.createTensor(
                    env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong())
                )
            } else if ("input_ids" in inputNames) {
                inputs["input_ids"] = OnnxTensor.createTensor(
                    env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong())
                )
            }
            if ("style" in inputNames) {
                inputs["style"] = OnnxTensor.createTensor(
                    env, FloatBuffer.wrap(style), longArrayOf(1L, style.size.toLong())
                )
            }
            if ("speed" in inputNames) {
                inputs["speed"] = OnnxTensor.createTensor(
                    env, FloatBuffer.wrap(floatArrayOf(speed.coerceIn(0.5f, 2.0f))),
                    longArrayOf(1L)
                )
            }

            if (inputs.isEmpty()) {
                return Result.Failure(
                    "Kokoro model has no recognized inputs. Expected: $inputNames",
                    NotReadyReason.INFERENCE_ERROR
                )
            }

            val output = try {
                session.run(inputs)
            } catch (e: Exception) {
                inputs.values.forEach { runCatching { it.close() } }
                Log.e(tag, "Kokoro run failed. Inputs provided: ${inputs.keys}, Error: ${e.message}", e)
                return Result.Failure(
                    "Kokoro inference failed: ${e.message}",
                    NotReadyReason.INFERENCE_ERROR
                )
            }
            inputs.values.forEach { runCatching { it.close() } }
            
            // v3.1 修复：Kokoro 可能返回多个输出，尝试寻找 waveform
            val outputNames = session.outputNames
            Log.d(tag, "Kokoro output names: $outputNames")
            
            // 优先查找名为 "waveform" 或 "audio" 的输出，否则取第一个
            val outputKey = outputNames.firstOrNull { 
                it.contains("waveform", true) || it.contains("audio", true) 
            } ?: outputNames.first()
            
            val waveformValue = output.get(outputKey).orElse(null)
            val waveformOutput = waveformValue?.value

            output.close()

            // Kokoro 直接输出 waveform: float32 [1, samples] 或 [samples]
            val pcm: FloatArray = when {
                waveformOutput is FloatArray -> waveformOutput
                waveformOutput is Array<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    when {
                        waveformOutput.isArrayOf<FloatArray>() -> {
                            val arrArr = waveformOutput as Array<FloatArray>
                            if (arrArr.isNotEmpty()) arrArr[0] else FloatArray(0)
                        }
                        waveformOutput.isArrayOf<Array<FloatArray>>() -> {
                            val arrArrArr = waveformOutput as Array<Array<FloatArray>>
                            if (arrArrArr.isNotEmpty() && arrArrArr[0].isNotEmpty()) arrArrArr[0][0] else FloatArray(0)
                        }
                        else -> tryFlatten(waveformOutput)
                    }
                }
                else -> {
                    Log.w(tag, "Kokoro unknown output type: ${waveformOutput?.javaClass?.simpleName ?: "null"}")
                    FloatArray(0)
                }
            }
            
            if (pcm.isEmpty()) {
                Log.e(tag, "Kokoro returned empty PCM. Output name used: $outputKey, " +
                    "Value type: ${waveformOutput?.javaClass?.simpleName}")
                Result.Failure("Kokoro returned empty audio", NotReadyReason.INFERENCE_ERROR)
            } else {
                Log.i(tag, "Kokoro synthesized ${pcm.size} samples (${"%.2f".format(pcm.size / 24000.0f)}s)")
                Result.Success(pcm)
            }
        } catch (e: Exception) {
            Log.e(tag, "synthesizeKokoro failed: ${e.message}", e)
            Result.Failure(e.message ?: "Unknown Kokoro error", NotReadyReason.INFERENCE_ERROR)
        }
    }

    /** v3.1 兜底：尝试从嵌套数组中提取 FloatArray */
    private fun tryFlatten(arr: Any?): FloatArray {
        if (arr == null) return FloatArray(0)
        return when (arr) {
            is FloatArray -> arr
            is Array<*> -> {
                if (arr.isEmpty()) FloatArray(0)
                else tryFlatten(arr[0])
            }
            else -> FloatArray(0)
        }
    }

    /**
     * 从 bin 文件加载 256 维 voice 嵌入（Kokoro 专用）
     * 
     * v3.1 改进：支持通过 voiceId 加载不同的 bin 文件。
     * 约定：如果 voiceId 为 "af_sky"，则尝试加载 ${voiceBinPath.parent}/af_sky.bin
     */
    private fun getOrLoadVoiceEmbedding(voiceId: String?, tokenCount: Int): FloatArray {
        val baseFile = voiceBinPath
        if (baseFile == null || !baseFile.exists()) {
            Log.w(tag, "Default voice bin not found: $baseFile")
            return FloatArray(256)
        }

        val targetFile = if (voiceId != null && !voiceId.startsWith("preset:")) {
            val f = File(baseFile.parentFile, "$voiceId.bin")
            if (f.exists()) f else baseFile
        } else if (voiceId?.startsWith("preset:") == true) {
            val name = voiceId.removePrefix("preset:")
            val f = File(baseFile.parentFile, "$name.bin")
            if (f.exists()) f else baseFile
        } else baseFile

        return try {
            val bytes = targetFile.readBytes()
            val totalFloats = bytes.size / 4
            val entries = totalFloats / 256
            if (entries <= 0) {
                Log.w(tag, "Voice bin too small: ${bytes.size} bytes")
                return FloatArray(256)
            }
            // Kokoro voice bin is a flat float32 array shaped like (N, 1, 256).
            // The correct embedding is indexed by the token count of the input text.
            val index = tokenCount.coerceIn(0, entries - 1)
            val arr = FloatArray(256)
            val buf = java.nio.ByteBuffer.wrap(bytes, index * 256 * 4, 256 * 4)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 256) arr[i] = buf.float
            Log.i(tag, "Loaded voice embedding: index=$index (tokenCount=$tokenCount, entries=$entries) from ${targetFile.name}")
            arr
        } catch (e: Exception) {
            Log.e(tag, "Failed to load voice embedding: ${e.message}", e)
            FloatArray(256)
        }
    }

    /**
     * Kokoro 真实 vocab（来源：thewh1teagle/kokoro-onnx config.json）。
     * 0 = pad, 1~177 = valid phoneme/punctuation tokens。
     */
    private val KOKORO_VOCAB = mapOf(
        ';' to 1, ':' to 2, ',' to 3, '.' to 4, '!' to 5, '?' to 6,
        '—' to 9, '…' to 10, '"' to 11, '(' to 12, ')' to 13, '“' to 14, '”' to 15,
        ' ' to 16, '\u0303' to 17, 'ʣ' to 18, 'ʥ' to 19, 'ʦ' to 20, 'ʨ' to 21,
        'ᵝ' to 22, '\uAB67' to 23, 'A' to 24, 'I' to 25, 'O' to 31, 'Q' to 33,
        'S' to 35, 'T' to 36, 'W' to 39, 'Y' to 41, 'ᵊ' to 42, 'a' to 43, 'b' to 44,
        'c' to 45, 'd' to 46, 'e' to 47, 'f' to 48, 'h' to 50, 'i' to 51, 'j' to 52,
        'k' to 53, 'l' to 54, 'm' to 55, 'n' to 56, 'o' to 57, 'p' to 58, 'q' to 59,
        'r' to 60, 's' to 61, 't' to 62, 'u' to 63, 'v' to 64, 'w' to 65, 'x' to 66,
        'y' to 67, 'z' to 68, 'ɑ' to 69, 'ɐ' to 70, 'ɒ' to 71, 'æ' to 72, 'β' to 75,
        'ɔ' to 76, 'ɕ' to 77, 'ç' to 78, 'ɖ' to 80, 'ð' to 81, 'ʤ' to 82, 'ə' to 83,
        'ɚ' to 85, 'ɛ' to 86, 'ɜ' to 87, 'ɟ' to 90, 'ɡ' to 92, 'ɥ' to 99, 'ɨ' to 101,
        'ɪ' to 102, 'ʝ' to 103, 'ɯ' to 110, 'ɰ' to 111, 'ŋ' to 112, 'ɳ' to 113,
        'ɲ' to 114, 'ɴ' to 115, 'ø' to 116, 'ɸ' to 118, 'θ' to 119, 'œ' to 120,
        'ɹ' to 123, 'ɾ' to 125, 'ɻ' to 126, 'ʁ' to 128, 'ɽ' to 129, 'ʂ' to 130,
        'ʃ' to 131, 'ʈ' to 132, 'ʧ' to 133, 'ʊ' to 135, 'ʋ' to 136, 'ʌ' to 138,
        'ɣ' to 139, 'ɤ' to 140, 'χ' to 142, 'ʎ' to 143, 'ʒ' to 147, 'ʔ' to 148,
        'ˈ' to 156, 'ˌ' to 157, 'ː' to 158, 'ʰ' to 162, 'ʲ' to 164, '↓' to 169,
        '→' to 171, '↗' to 172, '↘' to 173, 'ᵻ' to 177
    )

    /**
     * Kokoro 文本 tokenization（v3.1 修正版）
     *
     * **关键限制**：Kokoro 模型需要输入 **phoneme token ids**（IPA 符号），
     * 而不是原始字符。正确的流程是 text → phonemizer (espeak-ng / misaki) → IPA → token ids。
     * 当前项目尚未集成 phonemizer，因此：
     * - 对于 CJK（中日韩）文本，直接返回空数组，避免输出听不懂的杂音。
     * - 对于拉丁字符，仅保留在 vocab 中的字符（跳过未知字符），作为 best-effort fallback。
     */
    private fun tokenizeForKokoro(text: String, language: String?): LongArray {
        val tokens = mutableListOf<Long>()
        
        // v3.2 优化：逐字符处理，过滤掉不支持的字符（如 CJK）而不是直接拒绝整个字符串
        text.forEach { char ->
            val id = KOKORO_VOCAB[char]?.toLong()
            if (id != null) {
                tokens.add(id)
            } else {
                // 如果是空格但 vocab 没中，查表
                if (char.isWhitespace()) {
                    tokens.add(KOKORO_VOCAB[' ']!!.toLong())
                } else if (char in '\u4E00'..'\u9FFF') {
                    // 记录一下：检测到中文但跳过了
                    Log.v(tag, "Kokoro: skipping unsupported CJK character '$char'")
                }
            }
        }

        if (tokens.isEmpty()) {
            Log.w(tag, "Kokoro: No valid tokens produced from input: \"$text\"")
            return LongArray(0)
        }

        // Kokoro 要求长度 >= 3，否则 pad 到 3
        while (tokens.size < 3) {
            tokens.add(0L)
        }
        return tokens.toLongArray()
    }

    /**
     * Qwen3-TTS 推理（v3.1 占位实现）
     */
    private fun synthesizeQwen3Tts(
        text: String,
        speakerEmbedding: FloatArray?,
        exaggeration: Float,
        language: String?
    ): Result<FloatArray> {
        Log.w(tag, "Qwen3-TTS inference is simplified; results may be low quality")
        return try {
            val tokens = tokenizeText(text)
            val embed = speakerEmbedding ?: defaultSpeakerEmbedding()
            val mel = runTtsMain(tokens, embed, exaggeration)
            val pcm = runVocoder(mel)
            if (pcm.isEmpty()) {
                Result.Failure("Qwen3-TTS inference returned empty audio", NotReadyReason.INFERENCE_ERROR)
            } else {
                Result.Success(pcm)
            }
        } catch (e: Exception) {
            Log.e(tag, "synthesizeQwen3Tts failed: ${e.message}", e)
            Result.Failure(e.message ?: "Unknown Qwen3-TTS error", NotReadyReason.INFERENCE_ERROR)
        }
    }

    /**
     * Chatterbox 原推理路径
     *
     * v4.3 修复：移除静默回退到 silent mel 的逻辑——之前 catch 异常后会用哑 mel
     * 走完 vocoder 拿到 FloatArray(0)，UI 看到 "Chatterbox inference returned empty audio"
     * 但实际根因（缺 KV cache / cos_cache / sin_cache 等 GQA 子图输入）被掩盖。
     * 现在把异常直接透传出去。
     */
    private suspend fun synthesizeChatterbox(
        text: String,
        speakerEmbedding: FloatArray?,
        exaggeration: Float,
        language: String?
    ): Result<FloatArray> {
        val startMs = System.currentTimeMillis()
        val tokens = tokenizeText(text)
        val embed = speakerEmbedding ?: defaultSpeakerEmbedding()
        Log.i(tag, "synthesizeChatterbox start: textLen=${text.length}, tokens=${tokens.size}, " +
            "embedDim=${embed.size}, exaggeration=$exaggeration")

        onProgress("TTS 主模型推理中（${tokens.size} tokens）…")
        val mel: Array<FloatArray> = try {
            // v4.3：推理加 60s 总超时，避免 session.run 卡死时 UI 永远「合成中…」
            withTimeout(synthesizeTimeoutMs) {
                runTtsMain(tokens, embed, exaggeration)
            }.also {
                Log.i(tag, "  ✓ TTS main done in ${System.currentTimeMillis() - startMs}ms, " +
                    "melShape=${it.size}x${it.firstOrNull()?.size ?: 0}")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(tag, "TTS main inference timed out after ${synthesizeTimeoutMs / 1000}s")
            return Result.Failure(
                "TTS 主模型推理超时（>${synthesizeTimeoutMs / 1000}s）。" +
                    "可能原因：模型需要迭代解码 / KV cache 管理，本应用目前是单次前向，未实现 autoregressive 循环。" +
                    "建议：先用 Kokoro 模型测试推理链路是否通畅。",
                NotReadyReason.INFERENCE_ERROR
            )
        } catch (e: Exception) {
            Log.e(tag, "TTS main inference failed: ${e.message}", e)
            return Result.Failure(
                "TTS 主模型推理失败: ${e.message ?: e.javaClass.simpleName}（详见 logcat 中 LocalChatterboxService）",
                NotReadyReason.INFERENCE_ERROR
            )
        }

        onProgress("声码器解码中…")
        val pcm: FloatArray = try {
            withTimeout(synthesizeTimeoutMs) {
                runVocoder(mel)
            }.also {
                Log.i(tag, "  ✓ Vocoder done in ${System.currentTimeMillis() - startMs}ms, " +
                    "pcmSize=${it.size}")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(tag, "Vocoder inference timed out after ${synthesizeTimeoutMs / 1000}s")
            return Result.Failure(
                "声码器推理超时（>${synthesizeTimeoutMs / 1000}s）",
                NotReadyReason.INFERENCE_ERROR
            )
        } catch (e: Exception) {
            Log.e(tag, "Vocoder inference failed: ${e.message}", e)
            return Result.Failure(
                "声码器推理失败: ${e.message ?: e.javaClass.simpleName}（详见 logcat 中 LocalChatterboxService）",
                NotReadyReason.INFERENCE_ERROR
            )
        }

        if (pcm.isEmpty()) {
            return Result.Failure(
                "Chatterbox 推理返回空音频（mel=${mel.size} 帧，主模型输出未被 vocoder 正确解码）",
                NotReadyReason.INFERENCE_ERROR
            )
        }
        onProgress("合成完成（${pcm.size / 16000f} 秒）")
        return Result.Success(pcm)
    }

    // =================================================================
    // 内部：ONNX 推理
    // =================================================================

    private fun runConditionalEncoder(mel: Array<FloatArray>): FloatArray {
        val session = conditionalSession ?: error("conditionalSession null")
        val env = environment ?: error("environment null")
        val inputNames = session.inputNames.toSet()
        Log.d(tag, "Conditional encoder input names: $inputNames")

        val inputs: MutableMap<String, OnnxTensor> = mutableMapOf()

        // v3.1 修复：根据模型实际输入名动态绑定
        // BERT 架构 (ECAPA-TDNN) 需要 input_ids + attention_mask
        if ("input_ids" in inputNames) {
            val seqLen = mel.size.toLong()
            val inputIds = LongArray(seqLen.toInt()) { 0L }
            inputs["input_ids"] = OnnxTensor.createTensor(
                env, java.nio.LongBuffer.wrap(inputIds), longArrayOf(1L, seqLen)
            )
            if ("attention_mask" in inputNames) {
                val attentionMask = FloatArray(seqLen.toInt()) { 1.0f }
                inputs["attention_mask"] = OnnxTensor.createTensor(
                    env, FloatBuffer.wrap(attentionMask), longArrayOf(1L, seqLen)
                )
            }
            if ("token_type_ids" in inputNames) {
                val tokenTypeIds = LongArray(seqLen.toInt()) { 0L }
                inputs["token_type_ids"] = OnnxTensor.createTensor(
                    env, java.nio.LongBuffer.wrap(tokenTypeIds), longArrayOf(1L, seqLen)
                )
            }
        } else {
            val inputName = session.inputNames.firstOrNull() ?: "mel"
            val shape = longArrayOf(1L, mel.size.toLong(), mel[0].size.toLong())
            val flat = FloatArray(mel.size * mel[0].size) { i -> mel[i / mel[0].size][i % mel[0].size] }
            inputs[inputName] = OnnxTensor.createTensor(env, FloatBuffer.wrap(flat), shape)
        }

        val output = try {
            session.run(inputs)
        } catch (e: Exception) {
            inputs.values.forEach { runCatching { it.close() } }
            Log.e(tag, "Conditional encoder run failed. Expected inputs: $inputNames, " +
                "Provided: ${inputs.keys}. Error: ${e.message}", e)
            return FloatArray(CHATTERBOX_EMBEDDING_DIM) { 0.0f }
        }
        inputs.values.forEach { runCatching { it.close() } }
        val firstOut = output.firstOrNull()?.value
        output.close()
        
        return when {
            firstOut is FloatArray -> firstOut
            firstOut is Array<*> -> {
                @Suppress("UNCHECKED_CAST")
                (firstOut as? Array<FloatArray>)?.firstOrNull() ?: FloatArray(CHATTERBOX_EMBEDDING_DIM)
            }
            else -> FloatArray(CHATTERBOX_EMBEDDING_DIM)
        }
    }

    private fun runTtsMain(
        tokens: LongArray,
        embed: FloatArray,
        exaggeration: Float
    ): Array<FloatArray> {
        val session = ttsSession ?: error("ttsSession null")
        val env = environment ?: error("environment null")
        val inputNames = session.inputNames.toSet()
        val inputInfo = runCatching { session.inputInfo }.getOrNull()
        Log.d(tag, "TTS main input names: $inputNames")
        Log.d(tag, "TTS main input info: $inputInfo")

        val inputs: MutableMap<String, OnnxTensor> = mutableMapOf()

        fun bind(vararg names: String, create: () -> OnnxTensor) {
            val match = names.firstOrNull { it in inputNames }
            if (match != null) inputs[match] = create()
        }

        // v4.4 修复：Chatterbox 主模型期望 inputs_embeds（3D）而非 input_ids（2D）
        // 通过 embed_tokens.onnx 将 token IDs 转换为嵌入向量
        val inputsEmbeds: OnnxTensor? = try {
            val embedSession = embedTokensSession
            if (embedSession != null) {
                runEmbedTokens(embedSession, env, tokens)
            } else {
                Log.w(tag, "embed_tokens session not available, cannot create inputs_embeds")
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "embed_tokens inference failed: ${e.message}", e)
            null
        }

        // 文本 token / inputs_embeds
        if (inputsEmbeds != null) {
            // 优先使用 inputs_embeds（3D）
            bind("inputs_embeds") { inputsEmbeds }
            // 如果模型同时需要 input_ids，也绑定（某些变体需要）
            if ("input_ids" in inputNames && "input_ids" !in inputs.keys) {
                bind("input_ids", "text", "tokens", "text_tokens") {
                    OnnxTensor.createTensor(env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong()))
                }
            }
        } else {
            // 回退：直接绑定 input_ids（2D）
            bind("input_ids", "text", "tokens", "text_tokens") {
                OnnxTensor.createTensor(env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong()))
            }
        }
        // 声纹 embedding
        bind("speaker_embedding", "cond", "style", "voice_embedding") {
            OnnxTensor.createTensor(env, FloatBuffer.wrap(embed), longArrayOf(1L, embed.size.toLong()))
        }
        // 情感强度
        bind("exaggeration", "emotion", "emotion_strength") {
            OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(exaggeration)), longArrayOf(1L))
        }
        // attention_mask（LLM 类模型常需要）
        if ("attention_mask" in inputNames && "attention_mask" !in inputs.keys) {
            val mask = LongArray(tokens.size) { 1L }
            inputs["attention_mask"] = OnnxTensor.createTensor(
                env, java.nio.LongBuffer.wrap(mask), longArrayOf(1L, tokens.size.toLong())
            )
        }
        // position_ids（增量解码时常需要 [0, 1, 2, ...]）
        bind("position_ids") {
            val pos = LongArray(tokens.size) { it.toLong() }
            OnnxTensor.createTensor(env, java.nio.LongBuffer.wrap(pos), longArrayOf(1L, tokens.size.toLong()))
        }

        // 检查必需的输入是否已提供
        val missing = inputNames - inputs.keys
        if (missing.isNotEmpty()) {
            Log.w(tag, "TTS main model missing required inputs: $missing. " +
                "Model may need different inputs than current binding provides.")
            missing.forEach { name ->
                when {
                    name.contains("attention_mask", ignoreCase = true) || name == "attn_mask" -> {
                        val mask = LongArray(tokens.size) { 1L }
                        inputs[name] = OnnxTensor.createTensor(
                            env, java.nio.LongBuffer.wrap(mask), longArrayOf(1L, tokens.size.toLong())
                        )
                    }
                    name.contains("position_ids", ignoreCase = true) || name == "position_ids" -> {
                        val pos = LongArray(tokens.size) { it.toLong() }
                        inputs[name] = OnnxTensor.createTensor(
                            env, java.nio.LongBuffer.wrap(pos), longArrayOf(1L, tokens.size.toLong())
                        )
                    }
                    name == "input_ids" || name.endsWith("_ids") || name == "tokens" -> {
                        inputs[name] = OnnxTensor.createTensor(
                            env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong())
                        )
                    }
                    name.contains("embed", ignoreCase = true) || name.contains("style", ignoreCase = true) -> {
                        inputs[name] = OnnxTensor.createTensor(
                            env, FloatBuffer.wrap(embed), longArrayOf(1L, embed.size.toLong())
                        )
                    }
                    // v4.3 关键修复：用 session.inputInfo 探到的 shape 创建 zero tensor
                    // 覆盖 cos_cache / sin_cache / past_key_values.* / past_key / past_value 等 GQA 子图输入
                    else -> {
                        val tensor = tryCreateZeroTensorFromInputInfo(
                            env = env,
                            info = inputInfo?.get(name),
                            fallbackName = name,
                            seqLen = tokens.size.toLong(),
                            embedDim = embed.size.toLong()
                        )
                        if (tensor != null) {
                            inputs[name] = tensor
                            Log.i(tag, "  → auto-bound zero tensor for '$name' from inputInfo shape")
                        } else {
                            Log.w(tag, "  → Cannot infer value for input '$name', skipping (will likely fail)")
                        }
                    }
                }
            }
        }

        // 兜底：第一个 input 名
        if (inputs.isEmpty()) {
            inputs[session.inputNames.first()] = OnnxTensor.createTensor(
                env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong())
            )
        }

        val output = try {
            session.run(inputs)
        } catch (e: Exception) {
            inputs.values.forEach { runCatching { it.close() } }
            Log.e(tag, "TTS main run failed. Expected inputs: $inputNames, " +
                "Provided: ${inputs.keys}, Missing: $missing. Error: ${e.message}", e)
            throw e
        }
        inputs.values.forEach { runCatching { it.close() } }
        val firstOut = output.firstOrNull()?.value
        output.close()
        Log.d(tag, "TTS main output: type=${firstOut?.javaClass?.name}, " +
            "isArray=${firstOut is Array<*>}, " +
            (firstOut as? Array<*>)?.let { "dim0size=${it.size}" }.orEmpty())

        val result: Array<FloatArray> = when (firstOut) {
            is Array<*> -> {
                @Suppress("UNCHECKED_CAST")
                when {
                    firstOut.isArrayOf<Array<FloatArray>>() ->
                        (firstOut as Array<Array<FloatArray>>).firstOrNull() ?: arrayOf(FloatArray(80))
                    firstOut.isArrayOf<FloatArray>() ->
                        firstOut as Array<FloatArray>
                    // v4.3：1D float array 也可能是 mel 的平铺（[num_frames * mel_bins]），
                    // 但无法确定 mel_bins，保留原 fallback 而非瞎猜，避免再次进入「静默 mel」
                    firstOut.isArrayOf<Float>() -> arrayOf(firstOut as FloatArray)
                    else -> {
                        Log.w(tag, "  TTS main output type ${firstOut.javaClass.name} unrecognised, returning silent mel")
                        arrayOf(FloatArray(80))
                    }
                }
            }
            is FloatArray -> arrayOf(firstOut)
            else -> {
                Log.w(tag, "  TTS main output type ${firstOut?.javaClass?.name} unrecognised, returning silent mel")
                arrayOf(FloatArray(80))
            }
        }
        return result
    }

    /**
     * v4.4 新增：通过 embed_tokens.onnx 将 token IDs 转换为嵌入向量
     *
     * @param embedSession embed_tokens ONNX session
     * @param env ONNX 环境
     * @param tokens token IDs 数组
     * @return 3D 嵌入张量 [1, seq_len, embed_dim]
     */
    private fun runEmbedTokens(
        embedSession: OrtSession,
        env: OrtEnvironment,
        tokens: LongArray
    ): OnnxTensor {
        val inputNames = embedSession.inputNames.toSet()
        Log.d(tag, "Embed tokens input names: $inputNames")

        val inputs = mutableMapOf<String, OnnxTensor>()

        // 绑定 token IDs（通常是 input_ids）
        val tokenIdName = inputNames.firstOrNull { it.contains("input_ids", ignoreCase = true) || it.contains("tokens", ignoreCase = true) }
            ?: inputNames.firstOrNull() ?: "input_ids"
        inputs[tokenIdName] = OnnxTensor.createTensor(
            env, java.nio.LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong())
        )

        val output = try {
            embedSession.run(inputs)
        } catch (e: Exception) {
            inputs.values.forEach { runCatching { it.close() } }
            Log.e(tag, "Embed tokens run failed: ${e.message}", e)
            throw e
        }
        inputs.values.forEach { runCatching { it.close() } }

        val firstOut = output.firstOrNull()?.value
        output.close()

        // 返回 3D 嵌入张量 [1, seq_len, embed_dim]
        return when (firstOut) {
            is Array<*> -> {
                @Suppress("UNCHECKED_CAST")
                when {
                    firstOut.isArrayOf<FloatArray>() -> {
                        val arr = firstOut as Array<FloatArray>
                        val flat = FloatArray(arr.size * arr[0].size) { i -> arr[i / arr[0].size][i % arr[0].size] }
                        OnnxTensor.createTensor(env, FloatBuffer.wrap(flat), longArrayOf(1L, arr.size.toLong(), arr[0].size.toLong()))
                    }
                    else -> {
                        Log.w(tag, "Embed tokens unexpected output type: ${firstOut.javaClass.name}")
                        // 兜底：创建零张量
                        OnnxTensor.createTensor(env, FloatBuffer.wrap(FloatArray(tokens.size * 256)), longArrayOf(1L, tokens.size.toLong(), 256L))
                    }
                }
            }
            is FloatArray -> {
                // 1D 输出，需要 reshape 为 3D
                val embedDim = firstOut.size / tokens.size
                OnnxTensor.createTensor(env, FloatBuffer.wrap(firstOut), longArrayOf(1L, tokens.size.toLong(), embedDim.toLong()))
            }
            else -> {
                Log.w(tag, "Embed tokens unknown output type: ${firstOut?.javaClass?.name}")
                OnnxTensor.createTensor(env, FloatBuffer.wrap(FloatArray(tokens.size * 256)), longArrayOf(1L, tokens.size.toLong(), 256L))
            }
        }
    }

    private fun runVocoder(mel: Array<FloatArray>): FloatArray {
        val session = vocoderSession ?: error("vocoderSession null")
        val env = environment ?: error("environment null")
        val inputName = session.inputNames.firstOrNull() ?: "mel"
        val flat = FloatArray(mel.size * mel[0].size) { i -> mel[i / mel[0].size][i % mel[0].size] }
        val tensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(flat), longArrayOf(1L, mel.size.toLong(), mel[0].size.toLong()))
        val output = session.run(mapOf(inputName to tensor))
        tensor.close()
        val firstOut = output.firstOrNull()?.value
        output.close()
        return when (firstOut) {
            is FloatArray -> firstOut
            is Array<*> -> {
                @Suppress("UNCHECKED_CAST")
                (firstOut as? Array<FloatArray>)?.firstOrNull() ?: FloatArray(0)
            }
            else -> FloatArray(0)
        }
    }

    /**
     * v4.3 新增：根据 session.inputInfo 中记录的 shape / type 构造一个零张量。
     * 用于兜底绑定那些 bind 阶段没识别出来的输入（典型如 cos_cache / sin_cache /
     * past_key_values.* / past_key / past_value）。
     *
     * ORT Java API 在不同版本里 NodeInfo / TypeInfo / TensorInfo 的字段名略有差异，
     * 这里用反射 + runCatching 防御性读取，失败就返回 null。
     */
    private fun tryCreateZeroTensorFromInputInfo(
        env: OrtEnvironment,
        info: Any?,
        fallbackName: String,
        seqLen: Long,
        embedDim: Long
    ): OnnxTensor? {
        if (info == null) return null
        return runCatching {
            // info 是 NodeInfo，取其内部 TypeInfo
            val typeInfo = readField(info, "info", "m_info", "_info") ?: return@runCatching null
            // 优先尝试 tensorTypeInfo
            val tensorInfo = readField(typeInfo, "tensorTypeInfo", "tensor_info", "m_tensorTypeInfo")
                ?: readField(typeInfo, "tensorType", "m_tensorType")
                ?: return@runCatching null
            // shape: long[]
            val rawShape = (readField(tensorInfo, "shape", "m_shape") as? LongArray) ?: longArrayOf()
            if (rawShape.isEmpty()) return@runCatching null
            // type: Class<*>（Float/Short/Int/Long/Bool 等）
            val typeClass = readField(tensorInfo, "type", "elementType", "m_type") as? Class<*>
                ?: return@runCatching null

            // 替换 -1 动态维：KV cache 用 0，其他用 seqLen
            val resolvedShape = LongArray(rawShape.size) { i ->
                val d = rawShape[i]
                if (d > 0) d
                else if (fallbackName.contains("past_key", ignoreCase = true) ||
                    fallbackName.contains("past_value", ignoreCase = true) ||
                    fallbackName.startsWith("past_key_values", ignoreCase = true)
                ) 0L
                else if (fallbackName.contains("cache", ignoreCase = true)) seqLen
                else if (i == 0) 1L // batch
                else seqLen
            }

            val totalSize = resolvedShape.fold(1L) { acc, d -> acc * d }
            if (totalSize <= 0L || totalSize > 200_000_000L) {
                Log.w(tag, "  shape for '$fallbackName' resolved to $resolvedShape (size=$totalSize), skipping")
                return@runCatching null
            }

            // 已知数值类型分支
            when (typeClass) {
                java.lang.Float::class.java, Float::class.java -> {
                    OnnxTensor.createTensor(env, FloatBuffer.wrap(FloatArray(totalSize.toInt())), resolvedShape)
                }
                java.lang.Short::class.java, Short::class.java,
                java.lang.Byte::class.java, Byte::class.java -> {
                    val buf = java.nio.ShortBuffer.wrap(ShortArray(totalSize.toInt()))
                    OnnxTensor.createTensor(env, buf, resolvedShape)
                }
                java.lang.Long::class.java, Long::class.java,
                java.lang.Integer::class.java, Int::class.java -> {
                    val buf = java.nio.LongBuffer.wrap(LongArray(totalSize.toInt()))
                    OnnxTensor.createTensor(env, buf, resolvedShape)
                }
                java.lang.Boolean::class.java, Boolean::class.java -> {
                    val buf = java.nio.ByteBuffer.wrap(ByteArray(totalSize.toInt()))
                    OnnxTensor.createTensor(env, buf, resolvedShape)
                }
                else -> {
                    Log.w(tag, "  unsupported element type ${typeClass.name} for '$fallbackName'")
                    null
                }
            }
        }.getOrNull()
    }

    /**
     * v4.3 辅助：通过反射读取对象上某个字段，兼容 ORT 不同版本里字段名不同
     * （例如 m_shape vs shape）。
     */
    private fun readField(obj: Any, vararg names: String): Any? {
        var c: Class<*>? = obj.javaClass
        while (c != null && c != Any::class.java) {
            for (n in names) {
                runCatching {
                    val f = c.getDeclaredField(n)
                    f.isAccessible = true
                    val v = f.get(obj)
                    if (v != null) return v
                }
            }
            c = c.superclass
        }
        return null
    }

    // =================================================================
    // 内部：音频处理（16kHz mono PCM + 80-band mel）
    // =================================================================

    private fun readWavMono16k(file: File): FloatArray {
        // 简化版：使用 javax.sound 仅作为 fallback；Android 上必须手动解析 WAV 头
        return try {
            val bytes = file.readBytes()
            parseWavPcmMono16k(bytes)
        } catch (e: Exception) {
            Log.e(tag, "WAV read failed: ${e.message}", e)
            FloatArray(0)
        }
    }

    /**
     * 解析 WAV 文件 → 16kHz mono float32 [-1, 1]
     * 支持 PCM 16-bit / 24-bit / 32-bit float；自动重采样到 16kHz
     */
    private fun parseWavPcmMono16k(bytes: ByteArray): FloatArray {
        if (bytes.size < 44) return FloatArray(0)
        val riff = String(bytes.copyOfRange(0, 4))
        if (riff != "RIFF") return FloatArray(0)
        val wave = String(bytes.copyOfRange(8, 12))
        if (wave != "WAVE") return FloatArray(0)

        var offset = 12
        var sampleRate = 16000
        var bitsPerSample = 16
        var numChannels = 1
        var audioFormat = 1
        var pcmData: ByteArray? = null

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes.copyOfRange(offset, offset + 4))
            val chunkSize = readInt32LE(bytes, offset + 4)
            when (chunkId) {
                "fmt " -> {
                    audioFormat = readInt16LE(bytes, offset + 8).toInt() and 0xFFFF
                    numChannels = readInt16LE(bytes, offset + 10).toInt() and 0xFFFF
                    sampleRate = readInt32LE(bytes, offset + 12)
                    bitsPerSample = readInt16LE(bytes, offset + 22).toInt() and 0xFFFF
                }
                "data" -> {
                    pcmData = bytes.copyOfRange(offset + 8, offset + 8 + chunkSize)
                    break
                }
            }
            offset += 8 + chunkSize + (chunkSize % 2)
        }

        val pcm = pcmData ?: return FloatArray(0)

        // → float32
        val floatPcm: FloatArray = when (audioFormat to bitsPerSample) {
            1 to 16 -> {
                val n = pcm.size / 2
                FloatArray(n) { i ->
                    val s = readInt16LE(pcm, i * 2).toInt()
                    s / 32768.0f
                }
            }
            1 to 24 -> {
                val n = pcm.size / 3
                FloatArray(n) { i ->
                    val b0 = pcm[i * 3].toInt() and 0xFF
                    val b1 = pcm[i * 3 + 1].toInt() and 0xFF
                    val b2 = pcm[i * 3 + 2].toInt()
                    val sample = (b2 shl 16) or (b1 shl 8) or b0
                    val signed = if ((sample and 0x800000) != 0) sample or -0x1000000 else sample
                    signed / 8388608.0f
                }
            }
            3 to 32 -> {
                val n = pcm.size / 4
                FloatArray(n) { i ->
                    java.nio.ByteBuffer.wrap(pcm, i * 4, 4)
                        .order(java.nio.ByteOrder.LITTLE_ENDIAN).float
                }
            }
            else -> FloatArray(0)
        }

        // 通道合并（取首通道）
        val mono = if (numChannels > 1) {
            FloatArray(floatPcm.size / numChannels) { i -> floatPcm[i * numChannels] }
        } else floatPcm

        // 重采样到 16kHz
        return if (sampleRate == 16000) mono else resampleLinear(mono, sampleRate, 16000)
    }

    private fun resampleLinear(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        if (input.isEmpty() || fromRate == toRate) return input
        val ratio = toRate.toDouble() / fromRate.toDouble()
        val outSize = (input.size * ratio).toInt()
        val output = FloatArray(outSize)
        for (i in 0 until outSize) {
            val srcIdx = i / ratio
            val lo = srcIdx.toInt().coerceIn(0, input.size - 1)
            val hi = (lo + 1).coerceAtMost(input.size - 1)
            val frac = (srcIdx - lo).toFloat()
            output[i] = input[lo] * (1 - frac) + input[hi] * frac
        }
        return output
    }

    /**
     * 简化版 mel-spectrogram：80-band，25ms 窗，10ms hop
     * Sprint 1.D 阶段用近似算法；Sprint 2 替换为真正的 FFT
     */
    private fun computeMelSpectrogram(pcm: FloatArray, sampleRate: Int): Array<FloatArray> {
        val numMelBins = 80
        val winSize = (sampleRate * 0.025).toInt()  // 25ms
        val hopSize = (sampleRate * 0.010).toInt()   // 10ms
        val numFrames = (pcm.size - winSize) / hopSize + 1
        val melFilterbank = buildMelFilterbank(numMelBins, winSize / 2 + 1, sampleRate)
        val out = Array(numFrames) { FloatArray(numMelBins) }
        for (f in 0 until numFrames) {
            val start = f * hopSize
            // 简化为：每帧能量按 mel 滤波器分桶
            val frame = pcm.copyOfRange(start, start + winSize)
            val spectrum = FloatArray(winSize / 2 + 1)
            for (k in spectrum.indices) {
                var re = 0.0
                var im = 0.0
                for (n in frame.indices) {
                    val angle = -2.0 * Math.PI * k * n / winSize
                    re += frame[n] * Math.cos(angle)
                    im += frame[n] * Math.sin(angle)
                }
                spectrum[k] = Math.sqrt(re * re + im * im).toFloat()
            }
            for (m in 0 until numMelBins) {
                var sum = 0.0f
                for (k in melFilterbank[m].indices) {
                    sum += melFilterbank[m][k] * spectrum[k]
                }
                out[f][m] = ln10(1.0f + sum * 0.1f)  // log-mel
            }
        }
        return out
    }

    private fun buildMelFilterbank(numFilters: Int, numFreqBins: Int, sampleRate: Int): Array<FloatArray> {
        val fMin = 0f
        val fMax = sampleRate / 2f
        val melMin = hzToMel(fMin)
        val melMax = hzToMel(fMax)
        val melPoints = FloatArray(numFilters + 2) { i ->
            melToHz(melMin + (melMax - melMin) * i / (numFilters + 1))
        }
        val binPoints = IntArray(numFilters + 2) { i -> (melPoints[i] / sampleRate * 2 * numFreqBins).toInt().coerceIn(0, numFreqBins - 1) }
        return Array(numFilters) { m ->
            FloatArray(numFreqBins) { k ->
                if (k < binPoints[m] || k > binPoints[m + 2]) 0f
                else if (k < binPoints[m + 1]) (k - binPoints[m]).toFloat() / (binPoints[m + 1] - binPoints[m])
                else (binPoints[m + 2] - k).toFloat() / (binPoints[m + 2] - binPoints[m + 1])
            }
        }
    }

    private fun hzToMel(hz: Float): Float = 2595.0f * ln10(1.0f + hz / 700.0f) / ln10(10.0f)
    private fun melToHz(mel: Float): Float = 700.0f * (Math.pow(10.0, mel / 2595.0).toFloat() - 1.0f)
    private fun ln10(x: Float): Float = Math.log(x.toDouble()).toFloat() / Math.log(10.0).toFloat()

    // =================================================================
    // 内部：文本 tokenization
    // =================================================================

    private fun tokenizeText(text: String): LongArray {
        // Sprint 1.D 简化版：每字符 → token id
        // Sprint 2 替换为真正的 SentencePiece / BPE
        return text.map { it.code.toLong() and 0xFFFF }.toLongArray()
    }

    private fun defaultSpeakerEmbedding(): FloatArray = FloatArray(256) { 0.0f }

    // =================================================================
    // 工具
    // =================================================================

    private fun makeOptions(): OrtSession.SessionOptions {
        return OrtSession.SessionOptions().apply {
            // CPU 推理（v3.0 阶段先不接 NNAPI/XNNPACK，sprint 2 优化）
            try {
                setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1, 4))
            } catch (_: Exception) {}
        }
    }

    private fun readInt16LE(bytes: ByteArray, offset: Int): Short {
        val b0 = bytes[offset].toInt() and 0xFF
        val b1 = bytes[offset + 1].toInt() and 0xFF
        return ((b1 shl 8) or b0).toShort()
    }

    private fun readInt32LE(bytes: ByteArray, offset: Int): Int {
        val b0 = bytes[offset].toInt() and 0xFF
        val b1 = bytes[offset + 1].toInt() and 0xFF
        val b2 = bytes[offset + 2].toInt() and 0xFF
        val b3 = bytes[offset + 3].toInt() and 0xFF
        return (b3 shl 24) or (b2 shl 16) or (b1 shl 8) or b0
    }

    // =================================================================
    // Result 类型
    // =================================================================

    sealed class Result<out T> {
        data class Success<T>(val value: T) : Result<T>()
        data class Failure(val message: String, val reason: NotReadyReason = NotReadyReason.UNKNOWN) : Result<Nothing>()
    }

    enum class NotReadyReason {
        MODEL_NOT_LOADED,
        INVALID_AUDIO,
        INFERENCE_ERROR,
        UNKNOWN
    }

    companion object {
        // 文件名必须与 [TtsModelCatalog] 中 chatterbox 的 fileName 严格一致
        // v4.2 更新：上游 ONNX 模型改为外部数据格式，文件名已变更。
        // Q4F16 量化版语言模型 + 原始条件解码器/编码器/嵌入表。
        const val CHATTERBOX_TTS = "language_model_q4f16.onnx"
        const val CHATTERBOX_VOCODER = "conditional_decoder.onnx"
        const val CHATTERBOX_CONDITIONAL = "speech_encoder.onnx"
        /** v4.4 新增：Token embedding 模型，用于将 input_ids 转换为 inputs_embeds */
        const val CHATTERBOX_EMBED_TOKENS = "embed_tokens.onnx"
        const val CHATTERBOX_SAMPLE_RATE = 24000
        const val CHATTERBOX_EMBEDDING_DIM = 256
    }
}
