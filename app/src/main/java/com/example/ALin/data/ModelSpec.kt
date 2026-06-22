package com.example.ALin.data

/**
 * 模型下载源（直链），同一模型可能托管在多个镜像
 */
data class ModelDownloadSource(
    val label: String,
    val url: String,
    val md5: String? = null
)

/**
 * 一个本地 LLM 模型的元数据。供 [LocalModelManager] 在下载/加载时使用。
 *
 * @param supportsVision  true 表示支持图片 + 文本的多模态输入，false 表示纯文本
 */
data class ModelSpec(
    val id: String,
    val displayName: String,
    val shortName: String,
    val family: String,
    val tier: ModelTier,
    val parameterSize: String,
    val fileName: String,
    val approxSizeBytes: Long,
    val minRamGb: Int,
    val description: String,
    val highlights: String,
    val tags: List<String>,
    val supportsVision: Boolean,
    val sources: List<ModelDownloadSource>
) {
    /** 人类可读的文件大小，例如 "1.20 GB" */
    val displaySize: String
        get() = when {
            approxSizeBytes >= 1024L * 1024 * 1024 ->
                "%.2f GB".format(approxSizeBytes / 1024.0 / 1024.0 / 1024.0)
            approxSizeBytes >= 1024L * 1024 ->
                "%.0f MB".format(approxSizeBytes / 1024.0 / 1024.0)
            else ->
                "%.0f KB".format(approxSizeBytes / 1024.0)
        }
}

enum class ModelTier(val label: String) {
    LIGHT("轻量"),
    BALANCED("均衡"),
    QUALITY("高质量")
}

/**
 * 手机端可部署的本地 LLM 模型目录。
 *
 * 所有 .litertlm 文件托管在 Hugging Face / ModelScope 上的
 * `litert-community` 组织下。若个别文件名/路径失效，可到 litert-community
 * 对应仓库确认实际文件名后修改 [ModelSpec.fileName] / [ModelDownloadSource.url]。
 *
 * 选型依据（综合业界对比）：
 * - 文本主力：Google Gemma 4 系列（INT4 极低占用、原生音频、速度最快）
 * - 多模态轻量：Moondream 2（<2B，<1GB 文件，专为"看图说话"）
 * - 多模态均衡：Phi-3 Vision（OCR / 图表越级）、Llama 3.1 Vision 3B（常识稳定）
 * - 多模态高质量：Llama 3.1 Vision 8B（强推理）、Qwen-VL-Chat-Int4（中文 + Bounding Box）
 */
object ModelCatalog {

    // ======================== Gemma 4 系列 (Google 2025 · 文本主力) ========================

    private val gemma4E2B = ModelSpec(
        id = "gemma-4-e2b-it",
        displayName = "Gemma 4 E2B IT",
        shortName = "Gemma 4 E2B",
        family = "gemma4",
        tier = ModelTier.LIGHT,
        parameterSize = "E2B (有效 2B)",
        fileName = "gemma-4-E2B-it.litertlm",
        approxSizeBytes = (1.6 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 4,
        description = "Google Gemma 4 高效版，图/音/文交错输入，可变视觉分辨率，INT4 极低占用，< 1.5GB 即可运行。原生支持音频，适合实时视频流分析、本地语音助手、环境感知。",
        highlights = "INT4 极低占用 · 原生音频",
        tags = listOf("轻量", "中英双语", "速度优先", "Gemma 4"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/gemma-4-E2B-it-litert-lm/resolve/master/gemma-4-E2B-it.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
            )
        )
    )

    private val gemma4E4B = ModelSpec(
        id = "gemma-4-e4b-it",
        displayName = "Gemma 4 E4B IT",
        shortName = "Gemma 4 E4B",
        family = "gemma4",
        tier = ModelTier.QUALITY,
        parameterSize = "E4B (有效 4B)",
        fileName = "gemma-4-E4B-it.litertlm",
        approxSizeBytes = (2.6 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 6,
        description = "Gemma 4 高配版，无编码器设计，INT4 量化下内存极低，6GB 内存即可流畅推理多模态任务。",
        highlights = "Gemma 4 高配 · 多模态旗舰",
        tags = listOf("中英双语", "高质量", "INT4 量化", "Gemma 4"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/gemma-4-E4B-it-litert-lm/resolve/master/gemma-4-E4B-it.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm"
            )
        )
    )

    // ======================== Moondream 2 (极致瘦身多模态) ========================

    private val moondream2 = ModelSpec(
        id = "moondream2",
        displayName = "Moondream 2",
        shortName = "Moondream 2",
        family = "moondream",
        tier = ModelTier.LIGHT,
        parameterSize = "1.86B",
        fileName = "moondream2.litertlm",
        approxSizeBytes = (0.9 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 2,
        description = "体积超小 (< 1GB) 的多模态模型，完全专注于\"看图说话\"：极速图像描述、基础视觉问答。几乎可以在任何几年前的旧安卓手机上跑起来，适合极简物联网设备、手表端图像反馈。",
        highlights = "< 1GB 极小 · 看图说话",
        tags = listOf("超轻量", "图文理解", "极速", "Moondream 2"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/moondream2-litert-lm/resolve/master/moondream2.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/moondream2-litert-lm/resolve/main/moondream2.litertlm"
            )
        )
    )

    // ======================== Phi-3 Vision (微软端侧利器) ========================

    private val phi3Vision = ModelSpec(
        id = "phi-3-vision",
        displayName = "Phi-3 Vision",
        shortName = "Phi-3 Vision",
        family = "phi-vision",
        tier = ModelTier.BALANCED,
        parameterSize = "3.8B",
        fileName = "Phi-3-vision.litertlm",
        approxSizeBytes = (2.8 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 5,
        description = "微软专为边缘设备优化的视觉模型，38 亿参数但 OCR / 图表理解能力常能越级打败 7B 模型。ONNX 运行时在 Android 上支持非常成熟，强烈推荐给文档、表格、代码截图相关场景。",
        highlights = "微软端侧 · OCR 越级",
        tags = listOf("图文理解", "OCR 强", "图表分析", "ONNX 友好", "Phi-3"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/Phi-3-vision-litert-lm/resolve/master/Phi-3-vision.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/Phi-3-vision-litert-lm/resolve/main/Phi-3-vision.litertlm"
            )
        )
    )

    // ======================== Llama 3.1 Vision (Meta 生态) ========================

    private val llama31Vision3B = ModelSpec(
        id = "llama-3.1-vision-3b",
        displayName = "Llama 3.1 Vision 3B",
        shortName = "Llama 3.1 Vision 3B",
        family = "llama-vision",
        tier = ModelTier.BALANCED,
        parameterSize = "3B",
        fileName = "Llama-3.1-Vision-3B.litertlm",
        approxSizeBytes = (2.0 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 4,
        description = "Meta 开源生态强大的视觉模型，ExecuTorch / PyTorch Mobile 在 Android 上支持成熟。3B 体积下图像推理与常识理解非常稳定，适合复杂的图像问答、本地相册智能搜索。",
        highlights = "Meta 生态 · 常识稳定",
        tags = listOf("图文理解", "图像推理", "ExecuTorch", "Llama 3.1"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/Llama-3.1-Vision-3B-litert-lm/resolve/master/Llama-3.1-Vision-3B.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/Llama-3.1-Vision-3B-litert-lm/resolve/main/Llama-3.1-Vision-3B.litertlm"
            )
        )
    )

    private val llama31Vision8B = ModelSpec(
        id = "llama-3.1-vision-8b",
        displayName = "Llama 3.1 Vision 8B",
        shortName = "Llama 3.1 Vision 8B",
        family = "llama-vision",
        tier = ModelTier.QUALITY,
        parameterSize = "8B",
        fileName = "Llama-3.1-Vision-8B.litertlm",
        approxSizeBytes = (5.0 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 8,
        description = "Meta Llama 3.1 Vision 高配版，8B 参数提供强大的图像推理与常识理解，适合平板或 8GB+ 内存的旗舰手机做复杂多模态任务。",
        highlights = "Llama 3.1 旗舰多模态",
        tags = listOf("图文理解", "高质量", "需要 8GB+ 内存", "Llama 3.1"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/Llama-3.1-Vision-8B-litert-lm/resolve/master/Llama-3.1-Vision-8B.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/Llama-3.1-Vision-8B-litert-lm/resolve/main/Llama-3.1-Vision-8B.litertlm"
            )
        )
    )

    // ======================== Qwen-VL-Chat-Int4 (阿里通义 + BBox) ========================

    private val qwenVLChatInt4 = ModelSpec(
        id = "qwen-vl-chat-int4",
        displayName = "Qwen-VL-Chat-Int4",
        shortName = "Qwen-VL-Chat Int4",
        family = "qwen-vl",
        tier = ModelTier.QUALITY,
        parameterSize = "~7B (INT4 量化)",
        fileName = "Qwen-VL-Chat-Int4.litertlm",
        approxSizeBytes = (4.5 * 1024 * 1024 * 1024).toLong(),
        minRamGb = 7,
        description = "阿里云开源的多模态模型，INT4 量化下 ~4-5GB 文件，~7B 原生精度。支持图文多轮对话与细粒度图像定位 (Bounding Box)，能返回图片中物体的坐标，对中文支持极好，UI 元素精准点击、辅助视障人士等场景首选。",
        highlights = "中文多模态 · Bounding Box",
        tags = listOf("图文理解", "中文优秀", "BBox 定位", "INT4 量化", "Qwen-VL"),
        supportsVision = true,
        sources = listOf(
            ModelDownloadSource(
                label = "ModelScope (国内加速)",
                url = "https://www.modelscope.cn/models/litert-community/Qwen-VL-Chat-Int4-litert-lm/resolve/master/Qwen-VL-Chat-Int4.litertlm"
            ),
            ModelDownloadSource(
                label = "Hugging Face (海外)",
                url = "https://huggingface.co/litert-community/Qwen-VL-Chat-Int4-litert-lm/resolve/main/Qwen-VL-Chat-Int4.litertlm"
            )
        )
    )

    /**
     * 全部模型：
     * - 文本 / 多模态主力在前：Gemma 4 系列
     * - 多模态轻量：Moondream 2
     * - 多模态均衡：Phi-3 Vision、Llama 3.1 Vision 3B
     * - 多模态高质量：Llama 3.1 Vision 8B、Qwen-VL-Chat-Int4
     */
    val allModels: List<ModelSpec> = listOf(
        // 主力 (含多模态)
        gemma4E2B,
        gemma4E4B,
        // 多模态轻量
        moondream2,
        // 多模态均衡
        phi3Vision,
        llama31Vision3B,
        // 多模态高质量
        llama31Vision8B,
        qwenVLChatInt4
    )

    /** 缺省模型 */
    val defaultModelId: String = gemma4E2B.id

    fun findById(id: String?): ModelSpec =
        allModels.firstOrNull { it.id == id } ?: allModels.first { it.id == defaultModelId }

    /** 按 family 分组（用于设置页 UI） */
    fun groupedByFamily(): List<Pair<String, List<ModelSpec>>> {
        val order = listOf("gemma4", "moondream", "phi-vision", "llama-vision", "qwen-vl")
        val labels = mapOf(
            "gemma4" to "Gemma 4 · Google (2025 · 默认主力)",
            "moondream" to "Moondream 2 · 看图说话",
            "phi-vision" to "Phi-3 Vision · 微软端侧利器",
            "llama-vision" to "Llama 3.1 Vision · Meta",
            "qwen-vl" to "Qwen-VL-Chat-Int4 · 阿里通义"
        )
        return order.mapNotNull { fam ->
            val items = allModels.filter { it.family == fam }
            if (items.isEmpty()) null else (labels[fam] ?: fam) to items
        }
    }
}
