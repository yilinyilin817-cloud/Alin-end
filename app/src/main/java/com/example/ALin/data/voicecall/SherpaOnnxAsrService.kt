package com.example.ALin.data.voicecall

import android.util.Log
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * sherpa-onnx 离线 ASR 推理服务
 *
 * 使用 sherpa-onnx v1.13.2 官方 API。
 * 所有配置类均为 Kotlin data class，支持命名参数构造。
 *
 * 支持模型类型（按检测优先级）：
 *  1. ZipformerCtc — encoder.onnx + decoder.onnx + joiner.onnx
 *  2. Paraformer   — model.onnx
 *  3. Whisper      — encoder.onnx + decoder.onnx（无 joiner）
 *  4. Moonshine    — preprocess.onnx + encode.onnx + decode.onnx
 *
 * 推荐模型下载：
 *   https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models
 */
class SherpaOnnxAsrService(private val modelDir: File) {
    private val tag = "SherpaOnnxAsrService"

    @Volatile private var recognizer: OfflineRecognizer? = null
    @Volatile var state: State = State.Released
        private set

    enum class State { Released, Loading, Ready, Failed }

    @Volatile var activeModelFamily: String = "unknown"
        private set

    @Volatile var lastDiagnostic: AsrDiagnosticInfo? = null
        private set

    suspend fun load(): Boolean = withContext(Dispatchers.IO) {
        if (state == State.Ready) return@withContext true
        if (state == State.Loading) return@withContext false

        state = State.Loading
        val startTime = System.currentTimeMillis()

        try {
            if (!modelDir.isDirectory) {
                Log.e(tag, "Model dir not found: ${modelDir.absolutePath}")
                state = State.Failed
                return@withContext false
            }

            val config = buildConfig() ?: run {
                Log.e(tag, "No supported model files found in ${modelDir.absolutePath}")
                state = State.Failed
                return@withContext false
            }

            Log.i(tag, "Loading sherpa-onnx ASR (family=$activeModelFamily, dir=${modelDir.absolutePath})")
            recognizer = OfflineRecognizer(config = config)
            val elapsed = System.currentTimeMillis() - startTime
            lastDiagnostic = AsrDiagnosticInfo(
                family = activeModelFamily,
                loadTimeMs = elapsed,
                modelDir = modelDir.absolutePath,
            )

            state = State.Ready
            Log.i(tag, "sherpa-onnx ASR ready (family=$activeModelFamily, ${elapsed}ms)")
            true
        } catch (e: UnsatisfiedLinkError) {
            Log.e(tag, "sherpa-onnx native lib not found: ${e.message}", e)
            state = State.Failed
            false
        } catch (e: NoClassDefFoundError) {
            Log.e(tag, "sherpa-onnx class not found: ${e.message}", e)
            state = State.Failed
            false
        } catch (e: Exception) {
            Log.e(tag, "Failed to load sherpa-onnx ASR", e)
            recognizer = null
            state = State.Failed
            false
        }
    }

    suspend fun transcribe(samples: FloatArray, sampleRate: Int = 16000): String =
        withContext(Dispatchers.IO) {
            val rec = recognizer ?: return@withContext ""
            if (state != State.Ready) return@withContext ""

            try {
                val startTime = System.currentTimeMillis()
                val stream = rec.createStream()
                stream.acceptWaveform(samples, sampleRate)
                rec.decode(stream)
                val result = rec.getResult(stream).text
                val elapsed = System.currentTimeMillis() - startTime

                lastDiagnostic = lastDiagnostic?.copy(
                    lastInferMs = elapsed,
                    lastAudioLengthS = samples.size.toFloat() / sampleRate,
                )

                Log.d(tag, "ASR done in ${elapsed}ms: $result")
                result
            } catch (e: Exception) {
                Log.e(tag, "transcribe failed", e)
                ""
            }
        }

    suspend fun transcribeBytes(pcmBytes: ByteArray, sampleRate: Int = 16000): String {
        val samples = FloatArray(pcmBytes.size / 2)
        var i = 0
        while (i < pcmBytes.size - 1) {
            val low = pcmBytes[i].toInt() and 0xff
            val high = pcmBytes[i + 1].toInt()
            val sample = (high shl 8) or low
            samples[i / 2] = sample.toFloat() / 32768.0f
            i += 2
        }
        return transcribe(samples, sampleRate)
    }

    fun release() {
        try {
            recognizer?.release()
        } catch (e: Exception) {
            Log.w(tag, "release error: ${e.message}")
        }
        recognizer = null
        state = State.Released
    }

    /**
     * 自动检测模型类型并构建 OfflineRecognizerConfig。
     *
     * sherpa-onnx v1.13.2 所有配置类均为 Kotlin data class，
     * 支持命名参数构造（未指定的参数使用默认值）。
     *
     * OfflineModelConfig 参数名参考：
     *   transducer, paraformer, whisper, moonshine, senseVoice,
     *   dolphin, zipformerCtc, wenetCtc, qwen3Asr, ...
     *
     * OfflineRecognizerConfig 参数名参考：
     *   featConfig, modelConfig, hr, decodingMethod, maxActivePaths,
     *   hotwordsFile, hotwordsScore, ruleFsts, ruleFars, blankPenalty
     */
    private fun buildConfig(): OfflineRecognizerConfig? {
        val tokensFile = File(modelDir, "tokens.txt")
        if (!tokensFile.exists()) {
            Log.e(tag, "tokens.txt not found in ${modelDir.absolutePath}")
            return null
        }
        val tokensPath = tokensFile.absolutePath

        val enc = File(modelDir, "encoder.onnx")
        val dec = File(modelDir, "decoder.onnx")
        val joiner = File(modelDir, "joiner.onnx")
        val modelOnnx = File(modelDir, "model.onnx")

        // ---- 1) ZipformerCtc: encoder + decoder + joiner ----
        if (enc.exists() && dec.exists() && joiner.exists()) {
            activeModelFamily = "zipformerCtc"
            Log.d(tag, "Detected ZipformerCtc model")
            return OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OfflineModelConfig(
                    zipformerCtc = OfflineZipformerCtcModelConfig(model = enc.absolutePath),
                    tokens = tokensPath,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                decodingMethod = "greedy_search"
            )
        }

        // ---- 2) Paraformer: model.onnx ----
        if (modelOnnx.exists()) {
            activeModelFamily = "paraformer"
            Log.d(tag, "Detected Paraformer model")
            return OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OfflineModelConfig(
                    paraformer = OfflineParaformerModelConfig(model = modelOnnx.absolutePath),
                    tokens = tokensPath,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                decodingMethod = "greedy_search"
            )
        }

        // ---- 3) Whisper: encoder + decoder (no joiner) ----
        if (enc.exists() && dec.exists()) {
            activeModelFamily = "whisper"
            Log.d(tag, "Detected Whisper model")
            return OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OfflineModelConfig(
                    whisper = OfflineWhisperModelConfig(
                        encoder = enc.absolutePath,
                        decoder = dec.absolutePath
                    ),
                    tokens = tokensPath,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                decodingMethod = "greedy_search"
            )
        }

        // ---- 4) Moonshine: preprocess + encode + decode ----
        val preproc = File(modelDir, "preprocess.onnx")
        val moonEnc = File(modelDir, "encode.onnx")
        val moonDec = File(modelDir, "decode.onnx")
        val cachedDec = File(modelDir, "cached_decode.onnx")
        val mergedDec = File(modelDir, "merged_decode.onnx")
        if (preproc.exists() && moonEnc.exists() && moonDec.exists()) {
            activeModelFamily = "moonshine"
            Log.d(tag, "Detected Moonshine model")
            return OfflineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                modelConfig = OfflineModelConfig(
                    moonshine = OfflineMoonshineModelConfig(
                        preprocessor = preproc.absolutePath,
                        encoder = moonEnc.absolutePath,
                        uncachedDecoder = moonDec.absolutePath,
                        cachedDecoder = cachedDec.absolutePath,
                        mergedDecoder = mergedDec.absolutePath
                    ),
                    tokens = tokensPath,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                decodingMethod = "greedy_search"
            )
        }

        Log.w(tag, "No recognized model structure in ${modelDir.absolutePath}")
        return null
    }
}

data class AsrDiagnosticInfo(
    val family: String = "unknown",
    val loadTimeMs: Long = 0,
    val lastInferMs: Long = 0,
    val lastAudioLengthS: Float = 0f,
    val modelDir: String = "",
) {
    val rtf: Float
        get() = if (lastAudioLengthS > 0) lastInferMs / 1000f / lastAudioLengthS else 0f
}
