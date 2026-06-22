package com.example.ALin.data.tts

/**
 * 本地 TTS 模型的元数据（v3.0）
 *
 * 与 [com.example.ALin.data.ModelSpec]（LLM 侧）平行的 TTS 侧元数据。
 * 复用 [com.example.ALin.data.LocalModelManager] 的下载 / 校验 / 通知机制，
 * 路径约定同样为 `${filesDir}/models/tts/${id}/...`。
 *
 * 关键设计：
 * - **多文件模型**：TTS 通常含声学模型 + 声码器 + tokenizer，用 [files] 列表而非单文件
 * - **声纹存储**：克隆能力模型额外要求 [requiresVoiceProfileDir] = true
 * - **语言列表**：写明支持的语言 / 方言；UI 用来做语言筛选
 */
data class TtsModelSpec(
    val id: String,
    val displayName: String,
    val shortName: String,
    val family: String,
    val tier: TtsModelTier,
    val parameterSize: String,
    val approxSizeBytes: Long,
    val minRamGb: Int,
    val description: String,
    val highlights: String,
    val tags: List<String>,
    val languages: List<String>,
    val supportsVoiceClone: Boolean,
    val minCloneAudioSeconds: Int = 0,       // 最小克隆素材长度；0 表示不支持
    val referenceVoices: List<String> = emptyList(),  // 预置音色列表
    val files: List<TtsModelFile>,
    val source: TtsModelSource,
    /** 该模型是否已可用（有有效下载源）。false 时 UI 显示"即将推出" */
    val isAvailable: Boolean = true
) {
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

enum class TtsModelTier(val label: String) {
    /** < 100MB，手机 CPU 实时；用于极速首字节或低端机回退 */
    ULTRA_LIGHT("极速"),
    /** 100MB-1GB，中端机可实时；含克隆 */
    LIGHT("轻量"),
    /** 1-2GB，高端机可实时；SOTA 自然度 */
    BALANCED("均衡"),
    /** 2GB+；建议 PC / 高端旗舰 */
    QUALITY("高质量")
}

/**
 * TTS 模型通常由多个 ONNX 文件组成，每个文件的来源可能不同。
 * 复用 [com.example.ALin.data.ModelDownloadSource] 的语义。
 */
data class TtsModelFile(
    val fileName: String,
    val approxSizeBytes: Long,
    val url: String,
    val md5: String? = null,
    val description: String = "",
    /** v3.1 新增：是否为可选文件（例如额外的音色 bin） */
    val optional: Boolean = false,
    /** v4.0 新增：是否为压缩包（下载后需解压）。支持 tar.bz2 / tar.gz / zip */
    val isArchive: Boolean = false,
    /** v4.0 新增：压缩包解压后应存在的关键文件相对路径（用于校验解压是否完成） */
    val extractedPaths: List<String> = emptyList(),
    /** v4.1 新增：跳过文件大小校验（用于 tokens.txt 等小文件） */
    val skipSizeCheck: Boolean = false,
    /** v4.2 新增：拆分块数。>0 时下载 fileName.part00 ~ partNN 并自动合并，用于大文件 CDN 不稳定场景 */
    val splitChunkCount: Int = 0
)

/**
 * TTS 模型的下载源（主仓 + 镜像）
 */
data class TtsModelSource(
    val primaryUrl: String,
    val mirrors: List<String> = emptyList(),
    val license: String = "Apache-2.0"
)
