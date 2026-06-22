package com.example.ALin.data.voicecall

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import kotlin.math.sqrt

/**
 * 情感识别结果
 */
data class EmotionResult(
    val label: String,
    val confidence: Float,
    val allScores: Map<String, Float> = emptyMap()
) {
    companion object {
        val NEUTRAL = EmotionResult("neutral", 1.0f)
    }
}

/**
 * 情感识别引擎（Emotion2Vec+）
 * 从语音中提取情感标签（9 类）
 */
class EmotionEngine(private val context: Context) {
    companion object {
        private const val TAG = "EmotionEngine"

        // Emotion2Vec+ 9 类情感标签（英文 → 中文）
        private val EMOTION_LABELS_EN = listOf(
            "angry", "disgusted", "fearful", "happy", "neutral", "other", "sad", "surprised", "unknown"
        )
        private val EMOTION_LABELS_ZH = listOf(
            "愤怒", "厌恶", "恐惧", "开心", "中性", "其他", "悲伤", "惊讶", "未知"
        )

        // 中文标签到英文的映射（用于 LLM prompt）
        val LABEL_TO_ENGLISH = mapOf(
            "愤怒" to "angry",
            "厌恶" to "disgusted",
            "恐惧" to "fearful",
            "开心" to "happy",
            "中性" to "neutral",
            "其他" to "other",
            "悲伤" to "sad",
            "惊讶" to "surprised",
            "未知" to "unknown"
        )
    }

    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var isInitialized = false
    private var loadedLabels: List<String>? = null

    /**
     * 初始化情感识别模型
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            val modelPath = VoiceCallConfig.getEmotionModelPath(context)
            if (!java.io.File(modelPath).exists()) {
                Log.w(TAG, "Emotion model not found: $modelPath, using fallback")
                return@withContext false
            }

            // 尝试从 labels.txt 加载标签
            loadedLabels = loadLabelsFromFile()

            ortEnv = OrtEnvironment.getEnvironment()
            val sessionOptions = OrtSession.SessionOptions()
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)

            ortSession = ortEnv!!.createSession(modelPath, sessionOptions)
            isInitialized = true
            Log.d(TAG, "Emotion2Vec+ initialized successfully, labels=${loadedLabels?.size ?: "default"}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Emotion2Vec", e)
            false
        }
    }

    /**
     * 从 labels.txt 文件加载情感标签
     */
    private fun loadLabelsFromFile(): List<String>? {
        return try {
            val labelsPath = VoiceCallConfig.getEmotionLabelsPath(context)
            val file = java.io.File(labelsPath)
            if (file.exists()) {
                val labels = file.readLines().map { it.trim() }.filter { it.isNotEmpty() }
                Log.d(TAG, "Loaded ${labels.size} labels from file: $labels")
                labels
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to load labels file", e)
            null
        }
    }

    /**
     * 从音频数据中识别情感
     * @param audioData PCM 16bit 音频数据
     * @return 情感识别结果
     */
    suspend fun recognizeEmotion(audioData: List<ShortArray>): EmotionResult = withContext(Dispatchers.IO) {
        if (!isInitialized || ortSession == null) {
            // 使用基于能量的简单情感估计作为兜底
            return@withContext estimateEmotionFromEnergy(audioData)
        }

        try {
            // 合并音频数据
            val totalSamples = audioData.sumOf { it.size }
            val combinedAudio = FloatArray(totalSamples)
            var offset = 0
            for (frame in audioData) {
                for (sample in frame) {
                    combinedAudio[offset++] = sample.toFloat() / 32768.0f
                }
            }

            // 提取 Mel 频谱特征（简化版本）
            val features = extractMelFeatures(combinedAudio)

            // 运行推理
            val result = runInference(features)
            result
        } catch (e: Exception) {
            Log.e(TAG, "Emotion recognition failed", e)
            estimateEmotionFromEnergy(audioData)
        }
    }

    /**
     * 提取 Mel 频谱特征（简化版本）
     */
    private fun extractMelFeatures(audio: FloatArray): FloatArray {
        // 简化版本：计算短时能量和过零率作为特征
        val frameSize = 256
        val hopSize = 128
        val numFrames = (audio.size - frameSize) / hopSize + 1

        val energies = FloatArray(numFrames)
        val zeroCrossings = FloatArray(numFrames)

        for (i in 0 until numFrames) {
            val start = i * hopSize
            val end = minOf(start + frameSize, audio.size)

            // 计算能量
            var energy = 0.0f
            var crossings = 0
            for (j in start until end) {
                energy += audio[j] * audio[j]
                if (j > start && audio[j] * audio[j - 1] < 0) {
                    crossings++
                }
            }
            energies[i] = energy / (end - start)
            zeroCrossings[i] = crossings.toFloat() / (end - start)
        }

        // 返回特征向量
        return energies + zeroCrossings
    }

    /**
     * 运行 ONNX 推理
     */
    private fun runInference(features: FloatArray): EmotionResult {
        val env = ortEnv ?: return EmotionResult.NEUTRAL
        val session = ortSession ?: return EmotionResult.NEUTRAL

        // 准备输入张量
        val inputTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(features),
            longArrayOf(1, features.size.toLong())
        )

        // 运行推理
        val results = session.run(mapOf("input" to inputTensor))

        // 获取情感分数
        val output = results[0].value as Array<FloatArray>
        val scores = output[0]

        // 使用加载的标签或默认标签
        val labels = loadedLabels ?: EMOTION_LABELS_EN
        val zhLabels = if (loadedLabels != null) {
            // 如果从文件加载了标签，使用英文标签作为显示
            loadedLabels!!
        } else {
            EMOTION_LABELS_ZH
        }

        // 找到最高分的情感
        val maxIndex = scores.indices.maxByOrNull { scores[it] } ?: 0
        val maxScore = scores[maxIndex]

        // 构建所有情感分数
        val allScores = mutableMapOf<String, Float>()
        for (i in zhLabels.indices) {
            if (i < scores.size) {
                allScores[zhLabels[i]] = scores[i]
            }
        }

        // 释放资源
        inputTensor.close()
        results.close()

        return EmotionResult(
            label = zhLabels.getOrElse(maxIndex) { "neutral" },
            confidence = maxScore,
            allScores = allScores
        )
    }

    /**
     * 基于能量的简单情感估计（兜底方案）
     */
    private fun estimateEmotionFromEnergy(audioData: List<ShortArray>): EmotionResult {
        var totalEnergy = 0.0f
        var maxEnergy = 0.0f
        var totalSamples = 0

        for (frame in audioData) {
            for (sample in frame) {
                val energy = sample.toFloat() * sample.toFloat()
                totalEnergy += energy
                if (energy > maxEnergy) maxEnergy = energy
                totalSamples++
            }
        }

        val avgEnergy = if (totalSamples > 0) sqrt(totalEnergy / totalSamples) else 0f

        return when {
            avgEnergy > 8000 -> EmotionResult("happy", 0.6f)
            avgEnergy > 5000 -> EmotionResult("neutral", 0.7f)
            avgEnergy > 2000 -> EmotionResult("neutral", 0.8f)
            else -> EmotionResult("neutral", 0.9f)
        }
    }

    /**
     * 获取情感的英文标签（用于 LLM prompt）
     */
    fun getEnglishLabel(label: String): String {
        // 标签已经是英文，直接返回；如果是旧版中文标签则映射
        return LABEL_TO_ENGLISH[label] ?: label
    }

    fun release() {
        ortSession?.close()
        ortEnv?.close()
        isInitialized = false
    }
}
