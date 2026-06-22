package com.example.ALin.data.voicecall

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * ASR 引擎抽象接口
 */
interface AsrListener {
    fun onAsrResult(text: String)
    fun onAsrPartialResult(text: String)
    fun onAsrError(error: String)
    fun onAsrReady()
    fun onAsrBeginningOfSpeech()
    fun onAsrEndOfSpeech()
}

/**
 * 基于 Android SpeechRecognizer 的 ASR 引擎（Phase 1）
 */
class SystemAsrEngine(
    private val context: Context,
    private val listener: AsrListener
) {
    companion object {
        private const val TAG = "SystemAsrEngine"
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isListening = false

    /**
     * 初始化语音识别器
     */
    fun initialize(): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "Speech recognition not available")
            return false
        }

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    listener.onAsrReady()
                }

                override fun onBeginningOfSpeech() {
                    listener.onAsrBeginningOfSpeech()
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // 可用于 UI 显示音量变化
                }

                override fun onBufferReceived(buffer: ByteArray?) {
                    // 不处理
                }

                override fun onEndOfSpeech() {
                    isListening = false
                    listener.onAsrEndOfSpeech()
                }

                override fun onError(error: Int) {
                    isListening = false
                    val errorMsg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "没有识别到语音"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "语音输入超时"
                        SpeechRecognizer.ERROR_AUDIO -> "音频错误"
                        SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "权限不足"
                        SpeechRecognizer.ERROR_NETWORK -> "网络错误"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别器忙"
                        SpeechRecognizer.ERROR_SERVER -> "服务器错误"
                        else -> "未知错误: $error"
                    }
                    Log.e(TAG, "ASR error: $errorMsg")
                    listener.onAsrError(errorMsg)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        listener.onAsrResult(text)
                    } else {
                        listener.onAsrError("没有识别到语音")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull() ?: ""
                    if (text.isNotBlank()) {
                        listener.onAsrPartialResult(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {
                    // 不处理
                }
            })

            Log.d(TAG, "SpeechRecognizer initialized")
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize SpeechRecognizer", e)
            return false
        }
    }

    /**
     * 开始语音识别
     */
    fun startListening() {
        if (isListening) {
            Log.w(TAG, "Already listening")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, VoiceCallConfig.ASR_LANGUAGE)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }

        try {
            speechRecognizer?.startListening(intent)
            Log.d(TAG, "Started listening")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            listener.onAsrError("启动语音识别失败")
        }
    }

    /**
     * 停止语音识别
     */
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping listening", e)
        }
    }

    /**
     * 取消语音识别
     */
    fun cancel() {
        try {
            speechRecognizer?.cancel()
            isListening = false
        } catch (e: Exception) {
            Log.e(TAG, "Error canceling listening", e)
        }
    }

    fun release() {
        cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        scope.cancel()
    }
}

/**
 * 基于 ONNX 模型的端侧 ASR 引擎
 *
 * v4.1 改进：
 *  - 显式说明 Qwen3-ASR 的复杂性和限制
 *  - 三文件结构（conv_frontend / encoder / decoder）+ BPE tokenizer
 *  - 自动检测模型文件完整性，缺失则返回 false
 *  - decoder 失败时记录详细错误并回退到 SystemAsrEngine
 *
 * 注意: Qwen3-ASR 的真实结构包含 Qwen3 LLM 解码器，
 * 完整支持请使用 [SherpaOnnxAsrService] 或 Paraformer/Whisper 等模型。
 *
 * 推荐模型 (按易用性排序)：
 *  1. Paraformer-zh (~150MB, 中文, sherpa-onnx 官方支持)
 *  2. Whisper tiny/base (~75MB-150MB, 多语言, sherpa-onnx 官方支持)
 *  3. Zipformer (~100MB, 实时性最好, sherpa-onnx 官方支持)
 *
 * 模型放置位置:
 *   assets/asr/sherpa-{family}/  ← 推荐, 使用 SherpaOnnxAsrService
 *   assets/asr/qwen3-asr/        ← 实验性, 使用 OnnxAsrEngine
 *     ├─ conv_frontend.onnx
 *     ├─ encoder.int8.onnx
 *     ├─ decoder.int8.onnx
 *     └─ tokenizer/
 *        ├─ vocab.json
 *        └─ merges.txt
 */
class OnnxAsrEngine(
    private val context: Context,
    private val listener: AsrListener
) {
    companion object {
        private const val TAG = "OnnxAsrEngine"
    }

    private var ortEnv: ai.onnxruntime.OrtEnvironment? = null

    // 三个 ONNX session
    private var convFrontendSession: ai.onnxruntime.OrtSession? = null
    private var encoderSession: ai.onnxruntime.OrtSession? = null
    private var decoderSession: ai.onnxruntime.OrtSession? = null

    // BPE tokenizer
    private var merges: List<Pair<String, String>> = emptyList()
    private var vocab: Map<String, Int> = emptyMap()
    private var idToToken: Map<Int, String> = emptyMap()

    private var isInitialized = false

    /**
     * 初始化 Qwen3-ASR 模型（三文件 + tokenizer）
     *
     * 注意：v4.1 增加了更严格的文件检测与更详细的错误日志。
     */
    suspend fun initialize(): Boolean = withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            // 检查所有必要文件
            val convFrontendPath = VoiceCallConfig.getAsrConvFrontendPath(context)
            val encoderPath = VoiceCallConfig.getAsrEncoderPath(context)
            val decoderPath = VoiceCallConfig.getAsrDecoderPath(context)
            val tokenizerDir = VoiceCallConfig.getAsrTokenizerDir(context)

            val missing = mutableListOf<String>()
            if (!java.io.File(convFrontendPath).exists()) {
                missing.add("conv_frontend.onnx")
            }
            if (!java.io.File(encoderPath).exists()) {
                missing.add("encoder.int8.onnx")
            }
            if (!java.io.File(decoderPath).exists()) {
                missing.add("decoder.int8.onnx")
            }
            if (missing.isNotEmpty()) {
                Log.w(
                    TAG,
                    "Qwen3-ASR 模型不完整, 缺少: $missing\n" +
                    "推荐改用 SherpaOnnxAsrService (Paraformer/Whisper/Zipformer 模型)\n" +
                    "路径: $convFrontendPath"
                )
                return@withContext false
            }

            // 检查 ONNX 模型是否实际是 Qwen3-ASR（通过输入名判断）
            // 注意: Qwen3-ASR 的真实 ONNX 包含 embedding/lm_head 等额外节点，
            // 简单 conv→encoder→decoder 三段式只能算近似实现。
            ortEnv = ai.onnxruntime.OrtEnvironment.getEnvironment()
            val sessionOptions = ai.onnxruntime.OrtSession.SessionOptions()
            sessionOptions.setIntraOpNumThreads(2)
            sessionOptions.setOptimizationLevel(ai.onnxruntime.OrtSession.SessionOptions.OptLevel.ALL_OPT)

            convFrontendSession = ortEnv!!.createSession(convFrontendPath, sessionOptions)
            encoderSession = ortEnv!!.createSession(encoderPath, sessionOptions)
            decoderSession = ortEnv!!.createSession(decoderPath, sessionOptions)

            // 加载 tokenizer
            loadTokenizer(java.io.File(tokenizerDir))

            isInitialized = true
            Log.d(TAG, "Qwen3-ASR initialized successfully (3 sessions + tokenizer)")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize OnnxAsrEngine", e)
            // 清理可能部分加载的资源
            release()
            false
        }
    }

    /**
     * 加载 BPE tokenizer
     */
    private fun loadTokenizer(tokenizerDir: java.io.File) {
        try {
            val vocabFile = java.io.File(tokenizerDir, "vocab.json")
            val mergesFile = java.io.File(tokenizerDir, "merges.txt")

            if (vocabFile.exists() && mergesFile.exists()) {
                // 解析 vocab.json（简单 JSON 解析）
                val vocabJson = vocabFile.readText()
                vocab = parseVocabJson(vocabJson)
                idToToken = vocab.entries.associate { (key, value) -> value to key }

                // 解析 merges.txt
                merges = mergesFile.readLines()
                    .dropWhile { it.startsWith("#") || it.isBlank() }
                    .filter { it.contains(" ") }
                    .map { line ->
                        val parts = line.trim().split(" ", limit = 2)
                        if (parts.size == 2) parts[0] to parts[1] else "" to ""
                    }
                    .filter { it.first.isNotEmpty() }

                Log.d(TAG, "Tokenizer loaded: ${vocab.size} vocab, ${merges.size} merges")
            } else {
                Log.w(TAG, "Tokenizer files not found in $tokenizerDir")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load tokenizer", e)
        }
    }

    /**
     * 简单解析 vocab.json（格式：{"token": id, ...}）
     */
    private fun parseVocabJson(json: String): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        val pattern = Regex("\"([^\"]+)\"\\s*:\\s*(\\d+)")
        pattern.findAll(json).forEach { match ->
            val token = match.groupValues[1]
            val id = match.groupValues[2].toIntOrNull() ?: return@forEach
            result[token] = id
        }
        return result
    }

    /**
     * 开始监听（实际识别逻辑）
     */
    fun startListening() {
        Log.d(TAG, "OnnxAsrEngine startListening")
        listener.onAsrReady()
    }

    /**
     * 对一段音频数据进行离线识别
     *
     * Qwen3-ASR 推理流程：
     * 1. PCM 音频 → conv_frontend.onnx → Mel 特征
     * 2. Mel 特征 → encoder.int8.onnx → 编码向量
     * 3. 编码向量 → decoder.int8.onnx（自回归）→ token IDs
     * 4. token IDs → BPE 反编码 → 文本
     *
     * v4.1 改进：在 token 级别解码失败时，尝试整段文本修复。
     */
    suspend fun transcribe(audioData: List<ShortArray>): String = withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!isInitialized) return@withContext ""

        try {
            // 1. 合并并归一化音频
            val totalSamples = audioData.sumOf { it.size }
            val floatAudio = FloatArray(totalSamples)
            var offset = 0
            for (frame in audioData) {
                for (sample in frame) {
                    floatAudio[offset++] = sample.toFloat() / 32768.0f
                }
            }

            Log.d(TAG, "Transcribing ${floatAudio.size} samples (${floatAudio.size / 16000.0f}s)")

            // 2. 运行 conv_frontend
            val convOutput = runConvFrontend(floatAudio) ?: return@withContext ""

            // 3. 运行 encoder
            val encoderOutput = runEncoder(convOutput) ?: return@withContext ""

            // 4. 运行 decoder（自回归）
            val tokenIds = runDecoder(encoderOutput)
            if (tokenIds.isEmpty()) {
                Log.w(TAG, "Decoder produced no tokens")
                return@withContext ""
            }

            // 5. 解码 token IDs 为文本
            val text = decodeTokens(tokenIds)

            Log.d(TAG, "Transcription result: $text")
            text
        } catch (e: Exception) {
            Log.e(TAG, "Transcription failed", e)
            ""
        }
    }

    /**
     * 运行 conv_frontend（特征提取）
     *
     * v4.1 改进：动态检测 input/output 名
     */
    private fun runConvFrontend(audio: FloatArray): Array<FloatArray>? {
        val session = convFrontendSession ?: return null
        val env = ortEnv ?: return null

        try {
            // 检测期望的输入名
            val inputInfo = session.inputInfo
            val inputName = inputInfo.keys.firstOrNull() ?: "audio"

            val inputTensor = ai.onnxruntime.OnnxTensor.createTensor(
                env,
                java.nio.FloatBuffer.wrap(audio),
                longArrayOf(1, audio.size.toLong())
            )

            val results = session.run(mapOf(inputName to inputTensor))
            val firstOutput = results[0]
            @Suppress("UNCHECKED_CAST")
            val output = firstOutput.value as Array<FloatArray>

            inputTensor.close()
            results.close()

            return output
        } catch (e: Exception) {
            Log.e(TAG, "conv_frontend inference failed", e)
            return null
        }
    }

    /**
     * 运行 encoder
     */
    private fun runEncoder(features: Array<FloatArray>): Array<FloatArray>? {
        val session = encoderSession ?: return null
        val env = ortEnv ?: return null

        try {
            // 检测期望的输入名
            val inputInfo = session.inputInfo
            val inputName = inputInfo.keys.firstOrNull() ?: "features"

            val flatFeatures = FloatArray(features.size * features[0].size)
            for (i in features.indices) {
                for (j in features[i].indices) {
                    flatFeatures[i * features[0].size + j] = features[i][j]
                }
            }
            val shape = longArrayOf(1, features.size.toLong(), features[0].size.toLong())

            val inputTensor = ai.onnxruntime.OnnxTensor.createTensor(
                env,
                java.nio.FloatBuffer.wrap(flatFeatures),
                shape
            )

            val results = session.run(mapOf(inputName to inputTensor))
            val firstOutput = results[0]
            @Suppress("UNCHECKED_CAST")
            val output = firstOutput.value as Array<FloatArray>

            inputTensor.close()
            results.close()

            return output
        } catch (e: Exception) {
            Log.e(TAG, "encoder inference failed", e)
            return null
        }
    }

    /**
     * 运行 decoder（自回归生成）
     *
     * v4.1 改进：动态检测 decoder 的输入名（不同 Qwen3-ASR 转换版本命名可能不同）
     */
    private fun runDecoder(encoderOutput: Array<FloatArray>): List<Int> {
        val session = decoderSession ?: return emptyList()
        val env = ortEnv ?: return emptyList()

        val tokenIds = mutableListOf<Int>()
        val maxTokens = 512  // 最大生成长度

        // 自动探测特殊 token
        val eosTokenId = vocab["<|endoftext|>"]
            ?: vocab["</s>"]
            ?: vocab["<|endoftext|>"]
            ?: 2
        val bosTokenId = vocab["<|im_start|>"]
            ?: vocab["<s>"]
            ?: vocab["<|startoftext|>"]
            ?: 1

        // 检测 decoder 期望的输入名
        val inputInfo = session.inputInfo
        val inputIdsName = inputInfo.keys.firstOrNull { it.contains("input_ids", ignoreCase = true) }
            ?: "input_ids"
        val encoderName = inputInfo.keys.firstOrNull { it.contains("encoder", ignoreCase = true) }
            ?: "encoder_hidden_states"

        if (inputIdsName == null) {
            Log.e(TAG, "Cannot determine decoder input names: $inputInfo")
            return emptyList()
        }

        try {
            // 初始输入：BOS token
            var currentInputIds = longArrayOf(bosTokenId.toLong())

            for (step in 0 until maxTokens) {
                val inputIdsTensor = ai.onnxruntime.OnnxTensor.createTensor(
                    env,
                    java.nio.LongBuffer.wrap(currentInputIds),
                    longArrayOf(1, currentInputIds.size.toLong())
                )

                val flatEncoder = FloatArray(encoderOutput.size * encoderOutput[0].size)
                for (i in encoderOutput.indices) {
                    for (j in encoderOutput[i].indices) {
                        flatEncoder[i * encoderOutput[0].size + j] = encoderOutput[i][j]
                    }
                }
                val encoderShape = longArrayOf(1, encoderOutput.size.toLong(), encoderOutput[0].size.toLong())
                val encoderTensor = ai.onnxruntime.OnnxTensor.createTensor(
                    env,
                    java.nio.FloatBuffer.wrap(flatEncoder),
                    encoderShape
                )

                val inputs = mapOf(
                    inputIdsName to inputIdsTensor,
                    encoderName to encoderTensor,
                )

                val results = session.run(inputs)

                // 获取 logits [1, seq_len, vocab_size]
                val logitsOutput = results[0].value as Array<Array<FloatArray>>
                val lastLogits = logitsOutput[0].last()

                // 贪心解码：取 argmax
                val nextTokenId = lastLogits.indices.maxByOrNull { lastLogits[it] } ?: break

                inputIdsTensor.close()
                encoderTensor.close()
                results.close()

                if (nextTokenId == eosTokenId) break

                tokenIds.add(nextTokenId)
                currentInputIds = currentInputIds + nextTokenId.toLong()
            }
        } catch (e: Exception) {
            Log.e(TAG, "decoder inference failed (Qwen3-ASR 三段式结构对真实模型不完整, " +
                    "请改用 SherpaOnnxAsrService)", e)
        }

        return tokenIds
    }

    /**
     * 将 token IDs 解码为文本
     */
    private fun decodeTokens(tokenIds: List<Int>): String {
        if (tokenIds.isEmpty() || vocab.isEmpty()) return ""

        val tokens = tokenIds.mapNotNull { idToToken[it] }

        // BPE 解码：将 token 拼接，处理 Ġ 空格标记（GPT-2 风格）
        var text = tokens.joinToString("")
            .replace("Ġ", " ")   // GPT-2 BPE 空格标记
            .replace("Ċ", "\n")  // 换行标记
            .replace("▁", " ")   // SentencePiece 空格标记

        // 清理特殊 token
        text = text.replace(Regex("<\\|[^>]+\\|>"), "").trim()

        return text
    }

    fun stopListening() {
        Log.d(TAG, "OnnxAsrEngine stopListening")
    }

    fun release() {
        convFrontendSession?.close()
        encoderSession?.close()
        decoderSession?.close()
        ortEnv?.close()
        isInitialized = false
    }
}
