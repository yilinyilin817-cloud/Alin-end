package com.example.ALin.data.tts

import android.util.Log
import com.k2fsa.sherpa.onnx.*
import java.io.File

/**
 * sherpa-onnx TTS 推理服务（v4.1）
 *
 * 封装 sherpa-onnx 的 [OfflineTts] API，提供：
 * - Kokoro 模型推理（含 espeak-ng phonemizer，支持中英文）
 * - 推理耗时统计 + RTF 计算
 * - 采样率动态获取（不再硬编码 24000）
 * - 详细诊断日志
 * - 流式 callback 支持（generateWithConfigAndCallback）
 *
 * sherpa-onnx 内置了完整的 phonemization 流水线：
 * text → espeak-ng/misaki G2P → IPA phonemes → token ids → ONNX inference → waveform
 * 因此无需手动处理 tokenization，直接输入原始文本即可。
 */
class SherpaOnnxTtsService(
    private val modelDir: File,
    private val family: String
) {
    private val tag = "SherpaOnnxTtsService"

    @Volatile private var tts: OfflineTts? = null
    @Volatile var state: State = State.Released
        private set

    /** 推理诊断信息 */
    @Volatile var lastDiagnostic: TtsDiagnosticInfo? = null
        private set

    enum class State { Released, Loading, Ready, Failed }

    /**
     * 加载 TTS 模型
     */
    suspend fun load(): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (state == State.Ready) return@withContext true
        if (state == State.Loading) return@withContext false

        state = State.Loading
        val startTime = System.currentTimeMillis()

        try {
            val config = buildConfig()
            if (config == null) {
                Log.e(tag, "Failed to build config for family=$family")
                state = State.Failed
                return@withContext false
            }

            // 验证配置有效性
            Log.i(tag, "Loading sherpa-onnx TTS (family=$family, modelDir=${modelDir.absolutePath})")
            Log.i(tag, "Config: model=${config.model.kokoro.model}, voices=${config.model.kokoro.voices}")
            Log.i(tag, "Config: tokens=${config.model.kokoro.tokens}, dataDir=${config.model.kokoro.dataDir}")

            // 检查文件是否存在且可读
            val modelFile = java.io.File(config.model.kokoro.model)
            val voicesFile = java.io.File(config.model.kokoro.voices)
            val tokensFile = java.io.File(config.model.kokoro.tokens)
            val dataDir = java.io.File(config.model.kokoro.dataDir)

            if (!modelFile.exists() || !modelFile.canRead()) {
                Log.e(tag, "Model file not accessible: ${config.model.kokoro.model}")
                state = State.Failed
                return@withContext false
            }
            if (!voicesFile.exists() || !voicesFile.canRead()) {
                Log.e(tag, "Voices file not accessible: ${config.model.kokoro.voices}")
                state = State.Failed
                return@withContext false
            }
            if (!tokensFile.exists() || !tokensFile.canRead()) {
                Log.e(tag, "Tokens file not accessible: ${config.model.kokoro.tokens}")
                state = State.Failed
                return@withContext false
            }
            if (!dataDir.exists() || !dataDir.isDirectory) {
                Log.e(tag, "Data dir not accessible: ${config.model.kokoro.dataDir}")
                state = State.Failed
                return@withContext false
            }

            tts = OfflineTts(config = config)
            val loadTime = System.currentTimeMillis() - startTime

            // 动态获取采样率和说话人数
            val sr = tts?.sampleRate() ?: 0
            val ns = tts?.numSpeakers() ?: 0
            Log.i(tag, "sherpa-onnx TTS loaded (family=$family, loadTime=${loadTime}ms, sampleRate=$sr, numSpeakers=$ns)")

            state = State.Ready
            lastDiagnostic = TtsDiagnosticInfo(
                engineType = "sherpa-onnx",
                modelFamily = family,
                modelDir = modelDir.absolutePath,
                loadTimeMs = loadTime,
                sampleRate = sr,
                numSpeakers = ns,
                inputNames = emptyList(),
                outputNames = emptyList()
            )
            true
        } catch (e: UnsatisfiedLinkError) {
            // Native library loading failure
            Log.e(tag, "Failed to load sherpa-onnx native library: ${e.message}", e)
            lastDiagnostic = TtsDiagnosticInfo(
                engineType = "sherpa-onnx",
                modelFamily = family,
                modelDir = modelDir.absolutePath,
                loadTimeMs = System.currentTimeMillis() - startTime,
                errorMessage = "Native library error: ${e.message}"
            )
            release()
            state = State.Failed
            false
        } catch (e: Exception) {
            Log.e(tag, "Failed to load sherpa-onnx TTS: ${e.message}", e)
            lastDiagnostic = TtsDiagnosticInfo(
                engineType = "sherpa-onnx",
                modelFamily = family,
                modelDir = modelDir.absolutePath,
                loadTimeMs = System.currentTimeMillis() - startTime,
                errorMessage = e.message
            )
            release()
            state = State.Failed
            false
        }
    }

    /**
     * 合成语音
     *
     * @param text 输入文本（原始文本，sherpa-onnx 内部处理 phonemization）
     * @param sid 说话人 ID（Kokoro 多音色）
     * @param speed 语速（1.0 = 正常）
     * @param silenceScale 静音缩放因子（0.2 = 默认）
     * @param callback 流式回调（每生成一段音频就回调，返回 0 继续，非 0 中止）
     * @return 合成结果
     */
    suspend fun synthesize(
        text: String,
        sid: Int = 0,
        speed: Float = 1.0f,
        silenceScale: Float = 0.2f,
        callback: ((FloatArray) -> Int)? = null
    ): Result<FloatArray> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val engine = tts
        if (engine == null || state != State.Ready) {
            return@withContext Result.Failure("TTS not ready (state=$state)", NotReadyReason.MODEL_NOT_LOADED)
        }
        if (text.isBlank()) {
            return@withContext Result.Failure("Empty text", NotReadyReason.INVALID_AUDIO)
        }

        val startTime = System.currentTimeMillis()
        try {
            val genConfig = GenerationConfig(
                sid = sid,
                speed = speed,
                silenceScale = silenceScale
            )

            val audio = if (callback != null) {
                engine.generateWithConfigAndCallback(text, genConfig, callback)
            } else {
                engine.generateWithConfig(text, genConfig)
            }

            val inferenceTime = System.currentTimeMillis() - startTime
            val samples = audio.samples
            val sampleRate = audio.sampleRate

            if (samples.isEmpty()) {
                lastDiagnostic = lastDiagnostic?.copy(
                    lastInferenceTimeMs = inferenceTime,
                    lastError = "Empty audio output"
                )
                return@withContext Result.Failure("Empty audio output", NotReadyReason.INFERENCE_ERROR)
            }

            // 动态重采样：sherpa-onnx 返回的采样率可能因模型不同而异
            // Kokoro 通常返回 24000Hz，但其他模型可能不同
            val targetSampleRate = 24000
            val pcm = if (sampleRate != targetSampleRate) {
                Log.d(tag, "Resampling from ${sampleRate}Hz to ${targetSampleRate}Hz")
                resampleLinear(samples, sampleRate, targetSampleRate)
            } else {
                samples
            }

            val audioDurationMs = (pcm.size * 1000L / targetSampleRate)
            val rtf = if (audioDurationMs > 0) inferenceTime.toFloat() / audioDurationMs else 0f

            lastDiagnostic = lastDiagnostic?.copy(
                lastInferenceTimeMs = inferenceTime,
                lastAudioDurationMs = audioDurationMs,
                lastRtf = rtf,
                lastSampleCount = pcm.size,
                lastTextLength = text.length,
                lastSid = sid,
                lastSpeed = speed,
                lastSampleRate = sampleRate
            )

            Log.i(tag, "Synthesized ${pcm.size} samples (${audioDurationMs}ms) in ${inferenceTime}ms, RTF=${"%.2f".format(rtf)}, sampleRate=$sampleRate")
            Result.Success(pcm)
        } catch (e: Exception) {
            val inferenceTime = System.currentTimeMillis() - startTime
            lastDiagnostic = lastDiagnostic?.copy(
                lastInferenceTimeMs = inferenceTime,
                lastError = e.message
            )
            Log.e(tag, "Synthesis failed: ${e.message}", e)
            Result.Failure(e.message ?: "Unknown error", NotReadyReason.INFERENCE_ERROR)
        }
    }

    /**
     * 列出可用的说话人数量
     */
    fun numSpeakers(): Int {
        return tts?.numSpeakers() ?: 0
    }

    /**
     * 获取模型输出采样率
     */
    fun sampleRate(): Int {
        return tts?.sampleRate() ?: 0
    }

    fun release() {
        try {
            tts?.release()
        } catch (_: Exception) {}
        tts = null
        state = State.Released
    }

    /**
     * 构建 sherpa-onnx 配置
     */
    private fun buildConfig(): OfflineTtsConfig? {
        return when (family) {
            "kokoro" -> buildKokoroConfig()
            else -> {
                Log.w(tag, "Unsupported family for sherpa-onnx: $family")
                null
            }
        }
    }

    /**
     * 构建 Kokoro 模型配置
     *
     * sherpa-onnx 的 Kokoro 配置需要：
     * - model.onnx: 主模型文件
     * - voices.bin: 音色嵌入
     * - tokens.txt: 词表
     * - espeak-ng-data/: phonemizer 数据
     * - lexicon-us-en.txt / lexicon-zh.txt: 词典（提升中英文质量）
     * - number-zh.fst / phone-zh.fst / date-zh.fst: 中文数字/电话/日期规则（可选）
     *
     * v1.13.2 新增参数：
     * - lengthScale: 长度缩放因子（影响语速）
     * - maxNumSentences: 最大句子数（长文本分段合成）
     */
    private fun buildKokoroConfig(): OfflineTtsConfig? {
        // 尝试查找模型文件
        val modelFile = findFile(
            "model.onnx", "kokoro-v1.0.onnx", "model.int8.onnx",
            "kokoro-model-int8.onnx"
        )
        if (modelFile == null) {
            Log.e(tag, "Kokoro model file not found in ${modelDir.absolutePath}")
            return null
        }

        val voicesFile = findFile("voices.bin", "voices-v1.0.bin")
        val tokensFile = findFile("tokens.txt")
        val dataDir = findDir("espeak-ng-data")
        val lexiconEnFile = findFile("lexicon-us-en.txt", "lexicon-gb-en.txt")
        val lexiconZhFile = findFile("lexicon-zh.txt")

        if (voicesFile == null) {
            Log.e(tag, "Kokoro voices.bin not found in ${modelDir.absolutePath}")
            return null
        }
        if (tokensFile == null) {
            Log.e(tag, "Kokoro tokens.txt not found in ${modelDir.absolutePath}")
            return null
        }
        if (dataDir == null) {
            Log.e(tag, "Kokoro espeak-ng-data directory not found in ${modelDir.absolutePath}")
            return null
        }

        // 验证 espeak-ng-data 目录包含必要的文件
        val requiredFiles = listOf("phontab", "phonindex", "phondata")
        for (reqFile in requiredFiles) {
            val f = File(dataDir, reqFile)
            if (!f.exists() || f.length() == 0L) {
                Log.e(tag, "Kokoro espeak-ng-data missing required file: $reqFile")
                return null
            }
        }

        // 构建 lexicon 字符串（逗号分隔）
        val lexiconStr = buildString {
            if (lexiconEnFile != null) append(lexiconEnFile.absolutePath)
            if (lexiconZhFile != null) {
                if (isNotEmpty()) append(",")
                append(lexiconZhFile.absolutePath)
            }
        }

        // 构建 ruleFsts 字符串（逗号分隔，用于中文数字/日期/电话规范化）
        val ruleFsts = buildString {
            val phoneFst = findFile("phone-zh.fst")
            val dateFst = findFile("date-zh.fst")
            val numberFst = findFile("number-zh.fst")
            if (phoneFst != null) append(phoneFst.absolutePath)
            if (dateFst != null) {
                if (isNotEmpty()) append(",")
                append(dateFst.absolutePath)
            }
            if (numberFst != null) {
                if (isNotEmpty()) append(",")
                append(numberFst.absolutePath)
            }
        }

        // 验证模型文件大小合理（至少 1MB）
        if (modelFile.length() < 1024 * 1024) {
            Log.e(tag, "Kokoro model file too small: ${modelFile.length()} bytes, may be corrupted")
            return null
        }
        if (voicesFile.length() < 1024) {
            Log.e(tag, "Kokoro voices.bin too small: ${voicesFile.length()} bytes, may be corrupted")
            return null
        }

        val kokoroConfig = OfflineTtsKokoroModelConfig(
            model = modelFile.absolutePath,
            voices = voicesFile.absolutePath,
            tokens = tokensFile.absolutePath,
            dataDir = dataDir.absolutePath,
            lexicon = lexiconStr,
            lengthScale = 1.0f
        )

        val modelConfig = OfflineTtsModelConfig(
            kokoro = kokoroConfig,
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4),
            debug = false,
            provider = "cpu"
        )

        return OfflineTtsConfig(
            model = modelConfig,
            ruleFsts = ruleFsts,
            maxNumSentences = 2,
            silenceScale = 0.2f
        )
    }

    private fun findFile(vararg names: String): File? {
        for (name in names) {
            val f = File(modelDir, name)
            if (f.exists() && f.length() > 0) return f
        }
        return null
    }

    private fun findDir(name: String): File? {
        val d = File(modelDir, name)
        return if (d.exists() && d.isDirectory) d else null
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
}

/**
 * TTS 推理诊断信息（v4.1 增强）
 */
data class TtsDiagnosticInfo(
    val engineType: String,
    val modelFamily: String,
    val modelDir: String,
    val loadTimeMs: Long = 0,
    /** 模型输出采样率（Hz），从 sherpa-onnx 动态获取 */
    val sampleRate: Int = 0,
    /** 可用说话人数量 */
    val numSpeakers: Int = 0,
    val inputNames: List<String> = emptyList(),
    val outputNames: List<String> = emptyList(),
    val lastInferenceTimeMs: Long = 0,
    val lastAudioDurationMs: Long = 0,
    val lastRtf: Float = 0f,
    val lastSampleCount: Int = 0,
    val lastTextLength: Int = 0,
    val lastSid: Int = 0,
    val lastSpeed: Float = 1.0f,
    /** 最近一次推理的实际采样率 */
    val lastSampleRate: Int = 0,
    val lastError: String? = null,
    val errorMessage: String? = null
) {
    /** 格式化的诊断摘要 */
    fun summary(): String = buildString {
        appendLine("引擎: $engineType ($modelFamily)")
        appendLine("模型目录: $modelDir")
        appendLine("加载耗时: ${loadTimeMs}ms")
        if (sampleRate > 0) appendLine("采样率: ${sampleRate}Hz")
        if (numSpeakers > 0) appendLine("说话人数: $numSpeakers")
        if (lastInferenceTimeMs > 0) {
            appendLine("推理耗时: ${lastInferenceTimeMs}ms")
            appendLine("音频时长: ${lastAudioDurationMs}ms")
            appendLine("RTF: ${"%.2f".format(lastRtf)}")
            appendLine("采样数: $lastSampleCount")
            appendLine("文本长度: $lastTextLength")
            appendLine("说话人ID: $lastSid")
            appendLine("语速: $lastSpeed")
            if (lastSampleRate > 0) appendLine("推理采样率: ${lastSampleRate}Hz")
        }
        if (lastError != null) appendLine("最近错误: $lastError")
        if (errorMessage != null) appendLine("加载错误: $errorMessage")
    }
}
