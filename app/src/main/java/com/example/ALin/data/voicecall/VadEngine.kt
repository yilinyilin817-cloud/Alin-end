package com.example.ALin.data.voicecall

import android.content.Context
import android.util.Log
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import java.util.LinkedList

/**
 * VAD 引擎抽象接口
 */
interface VadListener {
    fun onSpeechStart()
    fun onSpeechEnd(audioData: List<ShortArray>)
    fun onVadProbability(probability: Float)
}

/**
 * 基于能量阈值的简单 VAD（Phase 1，无需模型文件）
 */
class EnergyVadEngine(private val listener: VadListener) {
    companion object {
        private const val TAG = "EnergyVadEngine"
        private const val ENERGY_THRESHOLD = 500.0f
        private const val SILENCE_FRAMES = 20
    }

    private var isSpeaking = false
    private var silenceFrameCount = 0
    private val audioBuffer = LinkedList<ShortArray>()

    fun processFrame(frame: ShortArray) {
        val energy = calculateEnergy(frame)

        if (energy > ENERGY_THRESHOLD) {
            if (!isSpeaking) {
                isSpeaking = true
                audioBuffer.clear()
                listener.onSpeechStart()
            }
            silenceFrameCount = 0
            audioBuffer.add(frame)
        } else if (isSpeaking) {
            audioBuffer.add(frame)
            silenceFrameCount++

            if (silenceFrameCount >= SILENCE_FRAMES) {
                isSpeaking = false
                listener.onSpeechEnd(audioBuffer.toList())
                audioBuffer.clear()
                silenceFrameCount = 0
            }
        }

        listener.onVadProbability(if (isSpeaking) 1.0f else 0.0f)
    }

    private fun calculateEnergy(frame: ShortArray): Float {
        var sum = 0.0f
        for (sample in frame) {
            sum += sample.toFloat() * sample.toFloat()
        }
        return kotlin.math.sqrt(sum / frame.size)
    }

    fun reset() {
        isSpeaking = false
        silenceFrameCount = 0
        audioBuffer.clear()
    }
}

/**
 * 基于 Silero VAD v5 的 VAD 引擎（需要 ONNX 模型文件）
 *
 * 模型输入：
 * - input: [1, frameSize] float32 音频数据
 * - sr: [1] int64 采样率
 * - h: [2, 1, 64] float32 RNN 隐藏状态
 * - c: [2, 1, 64] float32 RNN 细胞状态
 *
 * 模型输出：
 * - output: [1, 1] float32 语音概率
 * - hn: [2, 1, 64] float32 更新后的隐藏状态
 * - cn: [2, 1, 64] float32 更新后的细胞状态
 */
class SileroVadEngine(
    private val context: Context,
    private val listener: VadListener
) {
    companion object {
        private const val TAG = "SileroVadEngine"
        private const val WINDOW_SIZE = 512 // 32ms @ 16kHz
        private const val STATE_SIZE = 64
        private const val NUM_LAYERS = 2
    }

    private var ortEnv: OrtEnvironment? = null
    private var ortSession: OrtSession? = null
    private var isInitialized = false

    // 状态
    private var isSpeaking = false
    private var silenceFrameCount = 0
    private val audioBuffer = LinkedList<ShortArray>()

    // RNN 状态 (h: hidden state, c: cell state)
    // 形状: [2, 1, 64]
    private var hState = FloatArray(NUM_LAYERS * STATE_SIZE)
    private var cState = FloatArray(NUM_LAYERS * STATE_SIZE)

    /**
     * 初始化 VAD 模型
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            val modelPath = VoiceCallConfig.getVadModelPath(context)
            if (!java.io.File(modelPath).exists()) {
                Log.e(TAG, "VAD model not found: $modelPath")
                return@withContext false
            }

            ortEnv = OrtEnvironment.getEnvironment()
            val sessionOptions = OrtSession.SessionOptions()
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)

            ortSession = ortEnv!!.createSession(modelPath, sessionOptions)
            isInitialized = true
            Log.d(TAG, "Silero VAD initialized successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Silero VAD", e)
            false
        }
    }

    /**
     * 处理音频帧
     */
    fun processFrame(frame: ShortArray) {
        if (!isInitialized || ortSession == null) {
            Log.w(TAG, "VAD not initialized")
            return
        }

        try {
            val floatFrame = AudioCaptureManager.shortToFloat(frame)
            val probability = runVadInference(floatFrame)

            listener.onVadProbability(probability)

            if (probability > VoiceCallConfig.VAD_THRESHOLD) {
                if (!isSpeaking) {
                    isSpeaking = true
                    audioBuffer.clear()
                    listener.onSpeechStart()
                }
                silenceFrameCount = 0
                audioBuffer.add(frame)
            } else if (isSpeaking) {
                audioBuffer.add(frame)
                silenceFrameCount++

                if (silenceFrameCount >= VoiceCallConfig.VAD_SILENCE_FRAMES) {
                    isSpeaking = false
                    listener.onSpeechEnd(audioBuffer.toList())
                    audioBuffer.clear()
                    silenceFrameCount = 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing VAD frame", e)
        }
    }

    private fun runVadInference(frame: FloatArray): Float {
        val env = ortEnv ?: return 0f
        val session = ortSession ?: return 0f

        // 准备输入张量
        // input: [1, frameSize]
        val inputTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(frame),
            longArrayOf(1, frame.size.toLong())
        )

        // sr: [1] - 采样率
        val srData = longArrayOf(VoiceCallConfig.SAMPLE_RATE.toLong())
        val srTensor = OnnxTensor.createTensor(
            env,
            java.nio.LongBuffer.wrap(srData),
            longArrayOf(1)
        )

        // h: [2, 1, 64] - 隐藏状态
        val hTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(hState),
            longArrayOf(NUM_LAYERS.toLong(), 1, STATE_SIZE.toLong())
        )

        // c: [2, 1, 64] - 细胞状态
        val cTensor = OnnxTensor.createTensor(
            env,
            FloatBuffer.wrap(cState),
            longArrayOf(NUM_LAYERS.toLong(), 1, STATE_SIZE.toLong())
        )

        // 运行推理
        val inputs = mapOf(
            "input" to inputTensor,
            "sr" to srTensor,
            "h" to hTensor,
            "c" to cTensor
        )

        val results = session.run(inputs)

        // 获取概率 - output[0][0]
        val outputTensor = results[0].value as Array<FloatArray>
        val probability = outputTensor[0][0]

        // 更新隐藏状态 - hn: [2, 1, 64]
        try {
            val hnTensor = results[1].value as Array<Array<FloatArray>>
            for (i in 0 until NUM_LAYERS) {
                for (j in 0 until STATE_SIZE) {
                    hState[i * STATE_SIZE + j] = hnTensor[i][0][j]
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update h state", e)
        }

        // 更新细胞状态 - cn: [2, 1, 64]
        try {
            val cnTensor = results[2].value as Array<Array<FloatArray>>
            for (i in 0 until NUM_LAYERS) {
                for (j in 0 until STATE_SIZE) {
                    cState[i * STATE_SIZE + j] = cnTensor[i][0][j]
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update c state", e)
        }

        // 释放资源
        inputTensor.close()
        srTensor.close()
        hTensor.close()
        cTensor.close()
        results.close()

        return probability
    }

    fun reset() {
        isSpeaking = false
        silenceFrameCount = 0
        audioBuffer.clear()
        hState = FloatArray(NUM_LAYERS * STATE_SIZE)
        cState = FloatArray(NUM_LAYERS * STATE_SIZE)
    }

    fun release() {
        ortSession?.close()
        ortEnv?.close()
        isInitialized = false
    }
}
