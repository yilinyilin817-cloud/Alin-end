package com.example.ALin.data.tts

/**
 * v3.0 本地 TTS 模型目录（联网 SOTA 选型）
 *
 * 选型依据：2025-2026 SOTA 调研结果（详见方案 v3.0 第 2.1 节）。
 *
 * 等级梯度：
 * - **极速**（Kokoro-82M）：< 100MB，CPU 实时
 * - **轻量**（Chatterbox）：~1GB，含 5 秒零样本克隆
 * - **均衡**（Qwen3-TTS 0.6B）：~1.5GB，SOTA 自然度 + 3 秒克隆
 *
 * URL 占位说明：v3.0 阶段先固化元数据与 ONNX 集成路径；具体下载 URL 在
 * Sprint 1.C（Kokoro）/ Sprint 1.D（Chatterbox）/ Sprint 2（Qwen3）阶段
 * 由对应的 ONNX 导出 PR 同步更新。下载时由 [com.example.ALin.data.LocalModelManager]
 * 的 DownloadService 处理（无需本文件暴露 HTTPS 调用）。
 */
object TtsModelCatalog {

    // ===================================================================
    // 阶段零 · 极速（< 100MB，无克隆）
    // ===================================================================

    /**
     * **Kokoro-82M**（StyleTTS 2 + ISTFTNet 集成声码器）
     *
     * - 体积：~80 MB
     * - 能力：50+ 预置音色，多语种（中英韩日西法葡等）
     * - 限制：中文音色较少
     * - 用途：极速首字节 / 低端机回退 / 未下载大模型时的过渡
     * - 来源：Hexgrad/Kokoro-82M（Apache-2.0）
     */
    private val kokoro82M = TtsModelSpec(
        id = "kokoro-82m-multi-lang-v1.0",
        displayName = "Kokoro 82M",
        shortName = "Kokoro",
        family = "kokoro",
        tier = TtsModelTier.ULTRA_LIGHT,
        parameterSize = "82M",
        approxSizeBytes = (400L * 1024 * 1024),
        minRamGb = 2,
        description = "Hexgrad 出品的极致轻量 TTS，通过 sherpa-onnx 引擎推理。" +
            "内置 espeak-ng phonemizer + 中英词典，完整支持中英文混合文本。" +
            "预置 53 个音色（含 8 个中文音色、20+ 英文音色），集成声码器无需额外 vocoder。",
        highlights = "~400MB · CPU 实时 · 中英混合 · 53 音色",
        tags = listOf("超轻量", "CPU 实时", "中英混合", "多语种"),
        languages = listOf("zh", "en", "ja", "ko", "es", "fr", "pt", "it", "hi"),
        supportsVoiceClone = false,
        minCloneAudioSeconds = 0,
        referenceVoices = listOf(
            // 中文音色
            "zf_xiaobei", "zf_xiaoni", "zf_xiaoxiao", "zf_xiaoyi",
            "zm_yunjian", "zm_yunxi", "zm_yunxia", "zm_yunyang",
            // 英文音色
            "af_sky", "af_nicole", "af_bella", "af_nova",
            "am_adam", "am_michael", "am_echo", "am_puck"
        ),
        files = listOf(
            TtsModelFile(
                fileName = "kokoro-multi-lang-v1_0.tar.bz2",
                approxSizeBytes = (349L * 1024 * 1024),
                url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2",
                description = "Kokoro 完整模型包（含 model、voices、tokens、espeak-ng-data、lexicon）",
                isArchive = true,
                extractedPaths = listOf("model.onnx", "voices.bin", "tokens.txt", "espeak-ng-data/phontab")
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://huggingface.co/csukuangfj/kokoro-multi-lang-v1_0",
            mirrors = listOf(
                "https://hf-mirror.com/csukuangfj/kokoro-multi-lang-v1_0",
                "https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models"
            ),
            license = "Apache-2.0"
        )
    )

    // ===================================================================
    // 阶段一 · 轻量（含 5 秒零样本克隆，主推）
    // ===================================================================

    /**
     * **Chatterbox**（Resemble AI, 2025）
     * 
     * v3.1 修复：URL 改用更稳定的镜像路径。
     * v4.2 修复：ONNX 模型已更新为外部数据格式（.onnx 仅含图结构，权重在 .onnx_data）。
     *            改用 Q4F16 量化版语言模型（305MB vs 原始 2.08GB），更适合移动端。
     */
    private val chatterbox = TtsModelSpec(
        id = "chatterbox-0.5b-v1",
        displayName = "Chatterbox 0.5B",
        shortName = "Chatterbox",
        family = "chatterbox",
        tier = TtsModelTier.LIGHT,
        parameterSize = "0.5B",
        approxSizeBytes = (990L * 1024 * 1024),
        minRamGb = 4,
        description = "Resemble AI 出品，Llama backbone 0.5B 参数。" +
            "**内置零样本克隆**（仅需 5 秒参考音频），情感强度可调。" +
            "采用 Q4F16 量化语言模型，体积更小适合移动端。",
        highlights = "5 秒克隆 · 情感可调 · 23 语种 · Q4F16 量化",
        tags = listOf("声音克隆", "零样本", "Llama", "多语种"),
        languages = listOf(
            "zh", "en", "fr", "de", "es", "it", "pt", "ru", "ja", "ko",
            "ar", "hi", "tr", "vi", "th", "id", "ms", "fa", "ur", "bn",
            "ta", "te", "ml"
        ),
        supportsVoiceClone = true,
        minCloneAudioSeconds = 5,
        referenceVoices = listOf(
            "preset_female_warm",
            "preset_male_calm",
            "preset_female_energetic",
            "preset_male_deep"
        ),
        files = listOf(
            TtsModelFile(
                fileName = "language_model_q4f16.onnx",
                approxSizeBytes = (229L * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/language_model_q4f16.onnx",
                description = "Chatterbox 0.5B Q4F16 量化语言模型图结构"
            ),
            TtsModelFile(
                fileName = "language_model_q4f16.onnx_data",
                approxSizeBytes = (305L * 1024 * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/language_model_q4f16.onnx_data",
                description = "Chatterbox 0.5B Q4F16 量化语言模型权重"
            ),
            TtsModelFile(
                fileName = "conditional_decoder.onnx",
                approxSizeBytes = (6350L * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/conditional_decoder.onnx",
                description = "条件解码器图结构"
            ),
            TtsModelFile(
                fileName = "conditional_decoder.onnx_data",
                approxSizeBytes = (534L * 1024 * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/conditional_decoder.onnx_data",
                description = "条件解码器权重"
            ),
            TtsModelFile(
                fileName = "speech_encoder.onnx",
                approxSizeBytes = (1180L * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/speech_encoder.onnx",
                description = "说话人编码器图结构"
            ),
            TtsModelFile(
                fileName = "speech_encoder.onnx_data",
                approxSizeBytes = (591L * 1024 * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/speech_encoder.onnx_data",
                description = "说话人编码器权重"
            ),
            TtsModelFile(
                fileName = "embed_tokens.onnx",
                approxSizeBytes = (14L * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/embed_tokens.onnx",
                description = "Token embedding 图结构"
            ),
            TtsModelFile(
                fileName = "embed_tokens.onnx_data",
                approxSizeBytes = (62L * 1024 * 1024),
                url = "https://hf-mirror.com/onnx-community/chatterbox-onnx/resolve/main/onnx/embed_tokens.onnx_data",
                description = "Token embedding 权重"
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://huggingface.co/onnx-community/chatterbox-onnx",
            mirrors = listOf(
                "https://hf-mirror.com/onnx-community/chatterbox-onnx"
            ),
            license = "MIT"
        )
    )

    // ===================================================================
    // 阶段二 · 均衡（SOTA 旗舰）
    // ===================================================================

    /**
     * **Qwen3-TTS 0.6B**（Alibaba, 2025-11）
     *
     * - 体积：~1.5 GB
     * - 能力：**3 秒克隆**（业内最短）；10 语种原生；97ms 首包延迟；
     *         多 codebook tokenizer 保留笑声/叹气/呼吸；CER 0.89% 同级
     * - 用途：替换 YourTTS，自然度 SOTA
     * - 来源：Qwen/Qwen3-TTS-0.6B（Apache-2.0）
     *
     * 风险：官方未提供官方 ONNX 移动端版本，需自行导出。Sprint 2 评估。
     */
    private val qwen3Tts = TtsModelSpec(
        id = "qwen3-tts-0.6b-base",
        displayName = "Qwen3-TTS 0.6B",
        shortName = "Qwen3-TTS",
        family = "qwen3-tts",
        tier = TtsModelTier.BALANCED,
        parameterSize = "0.6B",
        approxSizeBytes = (1500L * 1024 * 1024),
        minRamGb = 6,
        description = "阿里 2025-11 出品，多 codebook tokenizer + DiT。" +
            "**3 秒克隆**业内最短，10 语种原生，97ms 首包延迟，" +
            "**自然度 SOTA**（与 GLM-TTS 同级 0.89% CER）。",
        highlights = "3 秒克隆 · SOTA 自然度 · 10 语种",
        tags = listOf("声音克隆", "零样本", "SOTA", "多 codebook"),
        languages = listOf("zh", "en", "ja", "ko", "de", "fr", "ru", "pt", "es", "it"),
        supportsVoiceClone = true,
        minCloneAudioSeconds = 3,
        referenceVoices = listOf(
            "Vivian", "Ryan", "Serena", "Aiden", "Dylan", "Eric",
            "Uncle_Fu", "Anna", "Momo", "Sherry"
        ),
        files = listOf(
            TtsModelFile(
                fileName = "qwen3-tts-0.6b-base.onnx",
                approxSizeBytes = (1200L * 1024 * 1024),
                url = "https://hf-mirror.com/Qwen/Qwen3-TTS-12Hz-0.6B-Base/resolve/main/onnx/model.onnx",
                description = "Qwen3-TTS 0.6B 主模型（含 12Hz dual-track tokenizer）"
            ),
            TtsModelFile(
                fileName = "qwen3-tts-vocos.onnx",
                approxSizeBytes = (300L * 1024 * 1024),
                url = "https://hf-mirror.com/Qwen/Qwen3-TTS-12Hz-0.6B-Base/resolve/main/onnx/vocos/model.onnx",
                description = "Vocos 声码器（48kHz 输出）"
            )
        ),
        source = TtsModelSource(
            primaryUrl = "https://huggingface.co/Qwen/Qwen3-TTS-12Hz-0.6B-Base",
            mirrors = listOf(
                "https://hf-mirror.com/Qwen/Qwen3-TTS-12Hz-0.6B-Base",
                "https://www.modelscope.cn/models/Qwen/Qwen3-TTS-12Hz-0.6B-Base"
            ),
            license = "Apache-2.0"
        ),
        isAvailable = false
    )

    // ===================================================================
    // 公开 API
    // ===================================================================

    val all: List<TtsModelSpec> = listOf(
        kokoro82M,
        chatterbox,
        qwen3Tts
    )

    fun get(id: String): TtsModelSpec? = all.firstOrNull { it.id == id }

    fun byTier(tier: TtsModelTier): List<TtsModelSpec> = all.filter { it.tier == tier }

    fun supportedLanguages(): List<String> =
        all.flatMap { it.languages }.distinct().sorted()
}
