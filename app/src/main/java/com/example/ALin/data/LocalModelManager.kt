package com.example.ALin.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 管理本地 LLM 模型的下载、校验、删除与目录切换。
 *
 * 设计要点：
 * - 支持 [ModelCatalog.allModels] 中的任意模型，可热切换
 * - 每个模型自带若干下载源 ([ModelSpec.sources])
 * - 切换模型不会自动删除磁盘上其它模型的文件，方便随时切回
 * - 选中的模型 ID 与下载源 label 持久化到 SharedPreferences
 */
class LocalModelManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("alin_local_model_prefs", Context.MODE_PRIVATE)

    private val systemChecker = SystemChecker(context)
    private val fileValidator = FileValidator()

    // ---- 当前选中的模型 / 源 ----
    private val _currentModel = MutableStateFlow(loadInitialModel())
    val currentModel: StateFlow<ModelSpec> = _currentModel

    private val _currentSource = MutableStateFlow(loadInitialSource(_currentModel.value))
    val currentSource: StateFlow<ModelDownloadSource> = _currentSource

    // ---- 下载状态 ----
    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading

    private val _downloadStatus = MutableStateFlow("未部署")
    val downloadStatus: StateFlow<String> = _downloadStatus

    // ---- 已下载文件（自动刷新） ----
    private val _downloadedFileNames = MutableStateFlow(scanDownloadedFileNames())
    val downloadedFileNames: StateFlow<Set<String>> = _downloadedFileNames

    private var downloadJob: Job? = null
    private var lastCustomUrl: String? = null

    // 当前是否在走「自定义 URL」模式（不属于任何已注册的 source）
    private var customSourceActive: Boolean = false

    private val CHUNK_SIZE = 10 * 1024 * 1024L
    private val MAX_CONCURRENT_CHUNKS = 4

    // ============== 模型与源的选择 ==============

    val availableModels: List<ModelSpec> get() = ModelCatalog.allModels

    fun availableSourcesForCurrentModel(): List<ModelDownloadSource> =
        _currentModel.value.sources

    /**
     * 切换当前模型。会重置自定义 URL、关闭当前下载任务（若在下载中）。
     * 切换后不自动删除已下载的其它模型文件。
     */
    fun selectModel(modelId: String) {
        val spec = ModelCatalog.findById(modelId)
        if (spec.id == _currentModel.value.id) return
        downloadJob?.cancel()
        customSourceActive = false
        lastCustomUrl = null
        _currentModel.value = spec
        _currentSource.value = spec.sources.first()
        prefs.edit()
            .putString(KEY_MODEL_ID, spec.id)
            .putString(KEY_SOURCE_LABEL, spec.sources.first().label)
            .remove(KEY_CUSTOM_URL)
            .apply()
    }

    /**
     * 在当前模型下切换下载源。
     */
    fun selectSource(source: ModelDownloadSource) {
        customSourceActive = false
        lastCustomUrl = null
        _currentSource.value = source
        prefs.edit()
            .putString(KEY_SOURCE_LABEL, source.label)
            .remove(KEY_CUSTOM_URL)
            .apply()
    }

    /**
     * 进入自定义 URL 模式（用于下载用户自行准备的 .litertlm 文件）。
     */
    fun setCustomSourceActive(active: Boolean) {
        customSourceActive = active
        if (!active) {
            lastCustomUrl = null
            prefs.edit().remove(KEY_CUSTOM_URL).apply()
        }
    }

    fun isCustomSourceActive(): Boolean = customSourceActive

    // ============== 文件系统辅助 ==============

    /**
     * 返回当前选中模型的目标文件。
     */
    fun getModelFile(): File {
        val folder = File(context.getExternalFilesDir(null), "models")
        if (!folder.exists()) folder.mkdirs()
        return File(folder, _currentModel.value.fileName)
    }

    fun isModelReady(): Boolean {
        val file = getModelFile()
        return file.exists() && file.length() > 100 * 1024 * 1024
    }

    /**
     * 目录中所有已下载的模型文件。
     */
    fun listDownloadedModels(): List<Pair<ModelSpec, File>> {
        return _downloadedFileNames.value.mapNotNull { name ->
            val spec = ModelCatalog.allModels.firstOrNull { it.fileName == name } ?: return@mapNotNull null
            val file = File(File(context.getExternalFilesDir(null), "models"), name)
            spec to file
        }
    }

    /**
     * 重新扫描 models 目录，更新已下载文件列表。
     * UI 在每次下载完成/删除后会自动收到最新状态。
     */
    fun refreshDownloadedFiles() {
        _downloadedFileNames.value = scanDownloadedFileNames()
    }

    private fun scanDownloadedFileNames(): Set<String> {
        val folder = File(context.getExternalFilesDir(null), "models")
        if (!folder.exists()) return emptySet()
        val knownNames = ModelCatalog.allModels.map { it.fileName }.toSet()
        return folder.listFiles()
            ?.filter { it.isFile && it.length() > 100 * 1024 * 1024 && it.name in knownNames }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()
    }

    // ============== 持久化 ==============

    private fun loadInitialModel(): ModelSpec {
        val savedId = prefs.getString(KEY_MODEL_ID, null)
        return ModelCatalog.findById(savedId)
    }

    private fun loadInitialSource(model: ModelSpec): ModelDownloadSource {
        val savedLabel = prefs.getString(KEY_SOURCE_LABEL, null)
        return model.sources.firstOrNull { it.label == savedLabel } ?: model.sources.first()
    }

    // ============== 下载主入口 ==============

    /**
     * @param customUrl 仅在 [setCustomSourceActive] 之后使用，传入时优先于 source.url
     */
    fun downloadModel(scope: CoroutineScope, customUrl: String? = null) {
        if (isDownloading.value || isModelReady()) return

        val modelSpec = _currentModel.value
        val url = if (customSourceActive) {
            val effective = if (!customUrl.isNullOrBlank()) customUrl else lastCustomUrl
            if (!effective.isNullOrBlank()) lastCustomUrl = effective
            effective
        } else {
            _currentSource.value.url
        }
        if (url.isNullOrBlank()) {
            _downloadStatus.value = "错误：下载链接无效"
            return
        }

        when (systemChecker.checkStorageSpace(modelSpec.approxSizeBytes)) {
            is SpaceCheckResult.Insufficient, is SpaceCheckResult.NoAccess -> {
                _downloadStatus.value = "存储空间不足 (需 ${modelSpec.displaySize}+)"
                return
            }
            is SpaceCheckResult.Sufficient -> {}
        }

        when (systemChecker.checkNotificationPermission()) {
            is PermissionCheckResult.Denied -> {
                _downloadStatus.value = "请授权通知权限以开始下载"
                return
            }
            is PermissionCheckResult.Granted -> {}
        }

        _isDownloading.value = true
        _downloadStatus.value = "准备连接服务器..."

        downloadJob = scope.launch(Dispatchers.IO) {
            try {
                // v4.4 修复：主源失败时自动回退到镜像源
                val sources = if (customSourceActive) {
                    listOf(url)
                } else {
                    // ModelCatalog 中每个 ModelDownloadSource 就是一个镜像源
                    modelSpec.sources.map { it.url }
                }
                var lastException: Exception? = null
                for ((idx, tryUrl) in sources.withIndex()) {
                    try {
                        if (idx > 0) {
                            Log.w("LocalModelManager", "主源失败，回退到镜像 #$idx: $tryUrl")
                            withContext(Dispatchers.Main) {
                                _downloadStatus.value = "主源失败，尝试镜像 #$idx..."
                            }
                        }
                        parallelDownloadEngine(modelSpec, tryUrl)
                        return@launch  // 下载成功，退出
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastException = e
                        Log.w("LocalModelManager", "源 #$idx 失败: ${e.message}")
                        // 清理临时文件，避免下一个源被误判
                        val tempFile = File(getModelFile().parent, "${modelSpec.fileName}.tmp")
                        if (tempFile.exists()) tempFile.delete()
                        val progressFile = File(getModelFile().parent, "${modelSpec.fileName}.progress")
                        if (progressFile.exists()) progressFile.delete()
                    }
                }
                throw lastException ?: Exception("所有下载源均失败")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isActive) {
                    withContext(Dispatchers.Main) {
                        _downloadStatus.value = "失败：${e.localizedMessage ?: "网络异常"}"
                        _isDownloading.value = false
                    }
                }
            }
        }
    }

    private suspend fun parallelDownloadEngine(modelSpec: ModelSpec, url: String) {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val fileInfo = fetchFileInfo(client, url)
        if (fileInfo.size <= 0) throw Exception("无法获取文件大小，请检查下载链接是否有效")

        val modelFile = getModelFile()
        val tempFile = File(modelFile.parent, "${modelSpec.fileName}.tmp")
        val progressFile = File(modelFile.parent, "${modelSpec.fileName}.progress")
        val progressManager = DownloadProgressManager(progressFile)

        val numChunks = (fileInfo.size + CHUNK_SIZE - 1) / CHUNK_SIZE
        val progressInfo = progressManager.loadProgress(numChunks)
        val completedChunks = progressInfo.completedChunks
        val savedEtag = progressInfo.etag

        if (savedEtag != null && fileInfo.etag != null && savedEtag != fileInfo.etag) {
            Log.w("LocalModelManager", "ETag changed: $savedEtag -> ${fileInfo.etag}, restarting download")
            tempFile.delete()
            progressManager.clearProgress()
            return parallelDownloadEngine(modelSpec, url)
        }

        if (tempFile.exists() && tempFile.length() != fileInfo.size) {
            tempFile.delete()
            progressManager.clearProgress()
            return parallelDownloadEngine(modelSpec, url)
        }

        RandomAccessFile(tempFile, "rw").use { raf ->
            if (raf.length() != fileInfo.size) {
                raf.setLength(fileInfo.size)
            }
        }

        val alreadyDownloaded = completedChunks.size.toLong() * CHUNK_SIZE
        val downloadedBytes = AtomicLong(alreadyDownloaded)

        _downloadStatus.value = if (completedChunks.isNotEmpty()) {
            "恢复下载中 (已完成 ${completedChunks.size}/$numChunks 块)..."
        } else {
            "多线程并行下载中..."
        }

        if (_downloadProgress.value < 1.0f) {
            _downloadProgress.value = alreadyDownloaded.toFloat() / fileInfo.size
        }

        val chunkQueue = (0 until numChunks).filter { it !in completedChunks }.toMutableList()

        if (chunkQueue.isEmpty()) {
            verifyAndComplete(tempFile, modelFile, progressFile, _currentSource.value.md5)
            return
        }

        val lastUpdateTime = AtomicLong(System.currentTimeMillis())

        coroutineScope {
            val jobs = mutableListOf<Job>()

            repeat(MAX_CONCURRENT_CHUNKS) {
                jobs += launch {
                    while (isActive) {
                        val chunkIndex = synchronized(chunkQueue) {
                            if (chunkQueue.isEmpty()) null else chunkQueue.removeAt(0)
                        } ?: break

                        val start = chunkIndex * CHUNK_SIZE
                        val end = minOf(start + CHUNK_SIZE - 1, fileInfo.size - 1)

                        downloadChunk(client, url, tempFile, start, end, downloadedBytes, fileInfo.size, lastUpdateTime)
                        progressManager.saveProgress(fileInfo.etag, chunkIndex)
                    }
                }
            }
            jobs.joinAll()
        }

        if (tempFile.length() == fileInfo.size) {
            verifyAndComplete(tempFile, modelFile, progressFile, _currentSource.value.md5)
        } else {
            throw Exception("下载不完整 (${tempFile.length()}/${fileInfo.size})")
        }
    }

    private data class FileInfo(val size: Long, val etag: String?)

    private suspend fun fetchFileInfo(client: OkHttpClient, url: String): FileInfo {
        var etag: String? = null

        try {
            val headRequest = Request.Builder().url(url).head().build()
            client.newCall(headRequest).execute().use { response ->
                if (response.isSuccessful) {
                    etag = response.header("ETag")?.removeSurrounding("\"")
                    val size = response.header("Content-Length")?.toLongOrNull()
                    if (size != null && size > 0) return FileInfo(size, etag)
                }
            }
        } catch (e: Exception) {
            Log.w("LocalModelManager", "HEAD request failed, trying GET: ${e.message}")
        }

        try {
            val getRequest = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .build()
            client.newCall(getRequest).execute().use { response ->
                if (response.isSuccessful || response.code == 206) {
                    etag = response.header("ETag")?.removeSurrounding("\"")
                    val contentRange = response.header("Content-Range")
                    if (contentRange != null) {
                        val total = contentRange.substringAfter("/").toLongOrNull()
                        if (total != null && total > 0) return FileInfo(total, etag)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("LocalModelManager", "GET range request failed: ${e.message}")
        }

        return FileInfo(-1L, etag)
    }

    private suspend fun downloadChunk(
        client: OkHttpClient,
        url: String,
        file: File,
        start: Long,
        end: Long,
        totalDownloaded: AtomicLong,
        totalSize: Long,
        lastUpdateTime: AtomicLong
    ) {
        var retryCount = 0
        while (retryCount < 5) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Range", "bytes=$start-$end")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw Exception("HTTP ${response.code}")
                    }

                    val body = response.body ?: throw Exception("Empty body")
                    RandomAccessFile(file, "rw").use { raf ->
                        raf.seek(start)
                        val source = body.source()
                        val buffer = ByteArray(64 * 1024)
                        var read: Int
                        while (source.read(buffer).also { read = it } != -1) {
                            raf.write(buffer, 0, read)
                            totalDownloaded.addAndGet(read.toLong())

                            val now = System.currentTimeMillis()
                            val last = lastUpdateTime.get()
                            if (now - last >= 500 && lastUpdateTime.compareAndSet(last, now)) {
                                val current = totalDownloaded.get()
                                withContext(Dispatchers.Main) {
                                    _downloadProgress.value = current.toFloat() / totalSize
                                    _downloadStatus.value = "极速部署中: ${"%.2f".format(current / 1024.0 / 1024.0 / 1024.0)}G / ${"%.2f".format(totalSize / 1024.0 / 1024.0 / 1024.0)}G"
                                }
                            }
                        }
                    }
                }
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                retryCount++
                Log.w("LocalModelManager", "Chunk $start-$end failed ($retryCount): ${e.message}")
                delay(2000L * retryCount)
            }
        }
        throw Exception("分块下载多次失败，请检查网络")
    }

    private suspend fun verifyAndComplete(
        tempFile: File,
        modelFile: File,
        progressFile: File,
        expectedMd5: String?
    ) {
        withContext(Dispatchers.Main) {
            _downloadStatus.value = "正在进行大脑完整性校验..."
        }

        val result = fileValidator.validateFile(tempFile, expectedMd5)

        when (result) {
            is ValidationResult.Success -> {
                if (modelFile.exists()) modelFile.delete()
                val renamed = tempFile.renameTo(modelFile)
                if (!renamed) {
                    // v4.4 修复：renameTo 在部分设备/文件系统上可能失败，
                    // 回退到 copyTo + delete 方案
                    Log.w("LocalModelManager", "renameTo 失败，尝试 copyTo + delete 方案")
                    try {
                        tempFile.copyTo(modelFile, overwrite = true)
                        tempFile.delete()
                    } catch (e: Exception) {
                        Log.e("LocalModelManager", "copyTo 也失败: ${e.message}", e)
                        throw Exception("文件系统锁定，无法完成部署")
                    }
                }
                progressFile.delete()
                refreshDownloadedFiles()
                withContext(Dispatchers.Main) {
                    _downloadProgress.value = 1.0f
                    _downloadStatus.value = "大脑部署成功！"
                    _isDownloading.value = false
                }
            }
            is ValidationResult.Failure -> {
                tempFile.delete()
                progressFile.delete()
                throw Exception("完整性校验失败，文件已损坏")
            }
        }
    }

    fun stopDownload() {
        downloadJob?.cancel()
        _isDownloading.value = false
        _downloadStatus.value = "下载已暂停"
    }

    /**
     * 删除当前选中的模型文件（其它已下载的模型不受影响）。
     */
    fun deleteModel() {
        downloadJob?.cancel()
        val spec = _currentModel.value
        val folder = File(context.getExternalFilesDir(null), "models")
        val file = File(folder, spec.fileName)
        if (file.exists()) file.delete()
        val tmp = File(folder, "${spec.fileName}.tmp")
        if (tmp.exists()) tmp.delete()
        val progress = File(folder, "${spec.fileName}.progress")
        if (progress.exists()) progress.delete()
        _downloadProgress.value = 0f
        _downloadStatus.value = "未部署"
        _isDownloading.value = false
        refreshDownloadedFiles()
    }

    companion object {
        private const val KEY_MODEL_ID = "current_model_id"
        private const val KEY_SOURCE_LABEL = "current_source_label"
        private const val KEY_CUSTOM_URL = "current_custom_url"
    }
}
