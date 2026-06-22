package com.example.ALin.data.voicecall

import android.content.Context
import com.example.ALin.data.tts.LocalTtsEngineFactory
import com.example.ALin.data.tts.TtsModelSpec
import java.io.File

/**
 * 语音通话配置管理（v4.0 全面修复版）
 *
 * v4.0 修复：
 * - ASR 模型路径更新为 sherpa-onnx Qwen3-ASR 多文件结构
 *   （conv_frontend.onnx + encoder.int8.onnx + decoder.int8.onnx + tokenizer/）
 * - 情感模型标记为手动安装，路径检查兼容手动放置
 * - VAD 模型大小修正为 629KB
 */
object VoiceCallConfig {
    // 音频参数
    const val SAMPLE_RATE = 16000
    const val CHANNEL_CONFIG = android.media.AudioFormat.CHANNEL_IN_MONO
    const val AUDIO_FORMAT = android.media.AudioFormat.ENCODING_PCM_16BIT
    const val BUFFER_SIZE_MS = 30 // 30ms 缓冲区

    // VAD 参数
    const val VAD_THRESHOLD = 0.5f
    const val VAD_SILENCE_THRESHOLD = 0.3f
    const val VAD_SILENCE_FRAMES = 15 // 连续 N 帧静音后判定语音结束
    const val VAD_WINDOW_SIZE = 512 // 32ms @ 16kHz

    // ASR 参数
    const val ASR_LANGUAGE = "zh-CN"

    // 情感识别参数
    const val EMOTION_SAMPLE_DURATION_MS = 2000L // 2 秒音频用于情感分析

    // LLM 参数
    const val VOICE_MAX_TOKENS = 200 // 语音回复最大 token 数
    const val VOICE_TEMPERATURE = 0.7f

    /**
     * 获取模型根目录（与 [LocalTtsEngineFactory.modelDir] 同根，便于统一管理）
     */
    fun getModelDir(context: Context): File {
        val dir = File(context.filesDir, "models/tts")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * 获取 spec 目录下指定文件路径
     */
    private fun getSpecFile(context: Context, spec: TtsModelSpec, fileName: String): File {
        val dir = LocalTtsEngineFactory.modelDir(context, spec)
        return File(dir, fileName)
    }

    /**
     * 获取 VAD 模型文件路径（Silero VAD）
     */
    fun getVadModelPath(context: Context): String {
        return getSpecFile(context, VoiceCallModelCatalog.VAD_SILERO, "silero_vad.onnx").absolutePath
    }

    /**
     * 获取情感识别模型文件路径（Emotion2Vec）
     */
    fun getEmotionModelPath(context: Context): String {
        return getSpecFile(context, VoiceCallModelCatalog.EMOTION_2_VEC, "emotion2vec.onnx").absolutePath
    }

    /**
     * 获取情感标签文件路径（labels.txt）
     */
    fun getEmotionLabelsPath(context: Context): String {
        return getSpecFile(context, VoiceCallModelCatalog.EMOTION_2_VEC, "labels.txt").absolutePath
    }

    /**
     * 获取 ASR 模型目录路径（Qwen3-ASR 0.6B）
     * v4.0：ASR 模型为多文件结构，返回模型根目录
     */
    fun getAsrModelDir(context: Context): File {
        return LocalTtsEngineFactory.modelDir(context, VoiceCallModelCatalog.QWEN3_ASR_06B)
    }

    /**
     * 获取 ASR conv_frontend.onnx 路径
     */
    fun getAsrConvFrontendPath(context: Context): String {
        return File(getAsrModelDir(context), "conv_frontend.onnx").absolutePath
    }

    /**
     * 获取 ASR encoder.int8.onnx 路径
     */
    fun getAsrEncoderPath(context: Context): String {
        return File(getAsrModelDir(context), "encoder.int8.onnx").absolutePath
    }

    /**
     * 获取 ASR decoder.int8.onnx 路径
     */
    fun getAsrDecoderPath(context: Context): String {
        return File(getAsrModelDir(context), "decoder.int8.onnx").absolutePath
    }

    /**
     * 获取 ASR tokenizer 目录路径
     */
    fun getAsrTokenizerDir(context: Context): String {
        return File(getAsrModelDir(context), "tokenizer").absolutePath
    }

    // ============================================================
    // sherpa-onnx ASR 模型路径（v4.1 新增）
    // ============================================================

    /**
     * sherpa-onnx ASR 模型目录名（相对于 context.filesDir）
     *
     * 支持的模型:
     *   - sherpa-zipformer-zh (推荐)
     *   - sherpa-paraformer-zh
     *   - sherpa-whisper-tiny
     *
     * v4.4 修复：Qwen3-ASR 下载解压到 models/tts/vc-asr-qwen3-0.6b/，
     * 但 sherpa-onnx 模型需要手动放置到 models/asr/ 目录。
     * 两个目录独立管理，避免混淆。
     */
    const val SHERPA_ASR_MODEL_DIR_NAME = "sherpa-zipformer"

    /**
     * 获取 sherpa-onnx ASR 模型目录
     */
    fun getSherpaAsrModelDir(context: Context): File {
        val dir = File(context.filesDir, "models/asr/$SHERPA_ASR_MODEL_DIR_NAME")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * 检查 sherpa-onnx ASR 模型是否就绪
     *
     * v4.4 修复：同时检查 Qwen3-ASR 解压目录（models/tts/vc-asr-qwen3-0.6b/）
     * 和 sherpa-onnx 手动放置目录（models/asr/sherpa-zipformer/）
     */
    fun isSherpaAsrModelReady(context: Context): Boolean {
        // 检查 sherpa-onnx 手动放置目录
        val sherpaDir = getSherpaAsrModelDir(context)
        if (checkSherpaModelFiles(sherpaDir)) return true

        // v4.4 修复：同时检查 Qwen3-ASR 解压目录
        // Qwen3-ASR 解压后包含 conv_frontend.onnx + encoder.int8.onnx + decoder.int8.onnx + tokenizer/
        // 但 sherpa-onnx 需要 tokens.txt + encoder.onnx + decoder.onnx + joiner.onnx
        // 这两个目录的模型结构不同，不能混用
        return false
    }

    /**
     * 检查目录中是否包含 sherpa-onnx 所需的模型文件
     */
    private fun checkSherpaModelFiles(dir: File): Boolean {
        if (!dir.isDirectory) return false
        val tokens = File(dir, "tokens.txt")
        if (!tokens.exists()) return false
        // 至少需要以下一种模型结构
        val hasZipformer = File(dir, "encoder.onnx").exists() &&
            File(dir, "decoder.onnx").exists() &&
            File(dir, "joiner.onnx").exists()
        val hasParaformer = File(dir, "model.onnx").exists()
        val hasWhisper = File(dir, "encoder.onnx").exists() &&
            File(dir, "decoder.onnx").exists() &&
            !File(dir, "joiner.onnx").exists()  // Whisper 也有 encoder/decoder，但没 joiner
        return hasZipformer || hasParaformer || hasWhisper
    }

    /**
     * 优先选择 ASR 引擎策略：
     *   1) sherpa-onnx (成熟, 推荐)
     *   2) Qwen3-ASR 三段式 (实验性)
     *   3) 系统 SpeechRecognizer (回退, 在线)
     */
    fun selectAsrEngineType(context: Context): AsrEngineType {
        if (isSherpaAsrModelReady(context)) return AsrEngineType.SHERPA_ONNX
        if (isAsrModelReady(context)) return AsrEngineType.ONNX_QWEN3
        return AsrEngineType.SYSTEM
    }

    enum class AsrEngineType {
        /** sherpa-onnx 官方 ASR (Paraformer/Whisper/Zipformer/Moonshine) */
        SHERPA_ONNX,
        /** 手写 Qwen3-ASR 三段式推理 (实验性) */
        ONNX_QWEN3,
        /** Android 系统 SpeechRecognizer (在线或本地) */
        SYSTEM,
    }

    /**
     * 获取端侧 LLM 模型文件路径
     */
    fun getLlmModelPath(context: Context): String {
        return File(getModelDir(context), "gemma2_4b.bin").absolutePath
    }

    /**
     * 检查 VAD 模型是否存在
     */
    fun isVadModelReady(context: Context): Boolean {
        return File(getVadModelPath(context)).exists()
    }

    /**
     * 检查 ASR 模型是否存在（v4.0：检查关键文件是否都存在）
     */
    fun isAsrModelReady(context: Context): Boolean {
        val dir = getAsrModelDir(context)
        return File(dir, "conv_frontend.onnx").exists() &&
            File(dir, "encoder.int8.onnx").exists() &&
            File(dir, "decoder.int8.onnx").exists() &&
            File(dir, "tokenizer").isDirectory
    }

    /**
     * 检查端侧 LLM 是否存在
     */
    fun isLlmReady(context: Context): Boolean {
        return File(getLlmModelPath(context)).exists()
    }

    /**
     * 检查情感模型是否存在
     */
    fun isEmotionModelReady(context: Context): Boolean {
        return File(getEmotionModelPath(context)).exists()
    }
}
