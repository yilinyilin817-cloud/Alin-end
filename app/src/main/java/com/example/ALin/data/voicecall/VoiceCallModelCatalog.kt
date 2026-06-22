package com.example.ALin.data.voicecall

import com.example.ALin.data.tts.TtsModelFile
import com.example.ALin.data.tts.TtsModelSource
import com.example.ALin.data.tts.TtsModelSpec
import com.example.ALin.data.tts.TtsModelTier

/**
 * 语音通话专用模型目录（VAD / Emotion / ASR）
 * 复用 TtsModelSpec 结构以利用现有的下载中心
 *
 * v4.0 全面修复：
 *  - Silero VAD：修正 URL 和大小（629KB，sherpa-onnx 官方导出版）
 *  - Qwen3-ASR：使用 tar.bz2 压缩包 + 自动解压，包含完整多文件结构
 *    （conv_frontend.onnx + encoder.int8.onnx + decoder.int8.onnx + tokenizer/）
 *  - Emotion2Vec：官方无 ONNX 导出，标记为手动安装，提供 FunASR 导出指南
 */
object VoiceCallModelCatalog {

    /**
     * Silero VAD v5（sherpa-onnx 导出版）
     *
     * 来源：https://k2-fsa.github.io/sherpa/onnx/vad/silero-vad.html
     * 官方确认 URL：https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx
     * 大小：629KB（仅支持 16kHz）
     * 输入：input[1,512] + sr[1] + h[2,1,64] + c[2,1,64]
     * 输出：output[1,1] + hn[2,1,64] + cn[2,1,64]
     */
    val VAD_SILERO = TtsModelSpec(
        id = "vc-vad-silero",
        displayName = "Silero VAD v5",
        shortName = "VAD",
        family = "voicecall-vad",
        tier = TtsModelTier.ULTRA_LIGHT,
        parameterSize = "Small",
        approxSizeBytes = 629 * 1024L,  // 629KB（sherpa-onnx 导出版实际大小）
        minRamGb = 1,
        description = "高性能语音活动检测模型，极低开销。sherpa-onnx 导出的 v5 版本，仅支持 16kHz。",
        highlights = "629KB 极速检测",
        tags = listOf("VAD", "ONNX", "Silero"),
        languages = listOf("Universal"),
        supportsVoiceClone = false,
        files = listOf(
            TtsModelFile(
                fileName = "silero_vad.onnx",
                url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx",
                approxSizeBytes = 629 * 1024L
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models",
            mirrors = listOf(
                // 国内加速镜像
                "https://gh-proxy.com/https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models",
                // snakers4 原仓库 raw 文件
                "https://github.com/snakers4/silero-vad/raw/master/files/silero_vad.onnx"
            ),
            license = "MIT"
        )
    )

    /**
     * Emotion2Vec+ Base 情感识别（ONNX 预导出版）
     *
     * 来源：https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx
     * 由社区预导出的 ONNX 模型，含 model.onnx + labels.txt（9 类情感标签）。
     * 实际大小：373,159,899 字节（约 356MB）
     *
     * 9 类情感：angry / disgusted / fearful / happy / neutral / other / sad / surprised / unknown
     *
     * v4.3 修复（解决下载失败问题）：
     *  - 启用 splitChunkCount=8 走拆分下载，绕过 373MB 单文件直下超时
     *  - 配套产物：.meta(总大小/MD5/分块列表) + .part00~.part07（约 50MB/块）
     *  - PC 端可用 tools/split_emotion2vec.py 一键产出上述分块并推送到设备
     *  - 增加多 CDN 镜像（hf-mirror / gh-proxy / modelscope）
     *  - 修正 approxSizeBytes 为真实值
     */
    val EMOTION_2_VEC = TtsModelSpec(
        id = "vc-emotion-2vec",
        displayName = "Emotion2Vec+ Base",
        shortName = "Emotion",
        family = "voicecall-emotion",
        tier = TtsModelTier.LIGHT,
        parameterSize = "90M",
        approxSizeBytes = 373_159_899L,  // HuggingFace 实际文件大小
        minRamGb = 2,
        description = "端侧情感识别模型，从语调中感知用户 9 类情绪。\n" +
            "基于 emotion2vec+ base，社区预导出 ONNX 格式，支持自动下载。\n" +
            "采用 50MB × 8 块拆分下载，弱网下也能稳定完成。\n" +
            "未安装时自动降级为基于能量的简单情感估计。",
        highlights = "9 类情感 · 分块下载",
        tags = listOf("Emotion", "ONNX", "emotion2vec", "split"),
        languages = listOf("Multilingual"),
        supportsVoiceClone = false,
        files = listOf(
            TtsModelFile(
                fileName = "emotion2vec.onnx",
                url = "https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx/resolve/main/model.onnx",
                approxSizeBytes = 373_159_899L,
                description = "Emotion2Vec+ Base ONNX 模型（9 类情感识别，373MB）",
                // v4.3 修复：启用拆分下载，走 downloadSplitFile + .meta + .part00~part07
                // PC 端可用 tools/split_emotion2vec.py 产出对应分块后推送至设备
                splitChunkCount = 8
            ),
            TtsModelFile(
                fileName = "labels.txt",
                url = "https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx/resolve/main/labels.txt",
                approxSizeBytes = 100L,
                description = "情感标签映射文件（9 类）",
                skipSizeCheck = true  // labels.txt 仅 100B 左右，跳过 5KB 校验
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx",
            mirrors = listOf(
                // 国内 HF 镜像（推荐，含分块文件）
                "https://hf-mirror.com/ykevinc/emotion2vec-plus-base-onnx/resolve/main",
                // GitHub 代理镜像
                "https://gh-proxy.com/https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx/resolve/main",
                // 备选 GitHub 代理
                "https://mirror.ghproxy.com/https://huggingface.co/ykevinc/emotion2vec-plus-base-onnx/resolve/main"
            ),
            license = "Apache-2.0"
        )
    )

    /**
     * Qwen3-ASR 0.6B（sherpa-onnx int8 版）
     *
     * 来源：https://k2-fsa.github.io/sherpa/onnx/qwen3-asr/pretrained.html
     * 下载：sherpa-onnx-qwen3-asr-0.6B-int8-2026-03-25.tar.bz2
     *
     * tar.bz2 解压后包含：
     *  - conv_frontend.onnx  (42MB)  - 卷积前端（特征提取）
     *  - encoder.int8.onnx   (174MB) - 编码器（INT8 量化）
     *  - decoder.int8.onnx   (721MB) - 解码器（INT8 量化）
     *  - tokenizer/          (4.2MB) - 分词器目录
     *    - merges.txt        (1.6MB)
     *    - tokenizer_config.json (12KB)
     *    - vocab.json        (2.6MB)
     *  - test_wavs/          - 测试音频（可忽略）
     *
     * 支持 52 种语言 + 23 种中文方言
     *
     * v4.0 修复：
     *  - 使用 isArchive=true 标记为压缩包
     *  - extractedPaths 列出解压后关键文件，用于校验
     *  - 下载完成后自动解压并删除压缩包
     */
    val QWEN3_ASR_06B = TtsModelSpec(
        id = "vc-asr-qwen3-0.6b",
        displayName = "Qwen3 ASR 0.6B",
        shortName = "ASR",
        family = "voicecall-asr",
        tier = TtsModelTier.BALANCED,
        parameterSize = "0.6B",
        approxSizeBytes = 950L * 1024L * 1024L,  // tar.bz2 压缩包大小
        minRamGb = 4,
        description = "阿里巴巴 Qwen3 系列端侧语音识别模型（sherpa-onnx int8 版）。\n" +
            "支持 52 种语言 + 23 种中文方言，含歌词和说唱识别。\n" +
            "下载 ~950MB tar.bz2 压缩包后自动解压（解压后约 940MB）。",
        highlights = "52 语言 + 23 方言",
        tags = listOf("ASR", "Qwen", "ONNX", "tar.bz2"),
        languages = listOf("zh", "en", "yue", "ja", "ko", "de", "fr", "es", "pt", "ar"),
        supportsVoiceClone = false,
        files = listOf(
            TtsModelFile(
                fileName = "sherpa-onnx-qwen3-asr-0.6B-int8-2026-03-25.tar.bz2",
                url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-qwen3-asr-0.6B-int8-2026-03-25.tar.bz2",
                approxSizeBytes = 950L * 1024L * 1024L,
                description = "完整模型压缩包（含 conv_frontend + encoder + decoder + tokenizer）",
                isArchive = true,
                extractedPaths = listOf(
                    "conv_frontend.onnx",
                    "encoder.int8.onnx",
                    "decoder.int8.onnx",
                    "tokenizer/merges.txt",
                    "tokenizer/vocab.json"
                )
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models",
            // v4.3 修复：补全国内可用的 GitHub 镜像，原配置只有 gh-proxy.com 一个，
            // 一旦该代理挂掉整个下载就完全失败。下载器会按顺序尝试，失败自动回退。
            mirrors = listOf(
                "https://gh-proxy.com/https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models",
                "https://ghfast.top/https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models",
                "https://mirror.ghproxy.com/https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models",
                "https://gh-proxy.net/https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models"
            ),
            license = "Apache-2.0"
        )
    )

    val all = listOf(VAD_SILERO, EMOTION_2_VEC, QWEN3_ASR_06B)

    fun getById(id: String): TtsModelSpec? = all.find { it.id == id }
}
