package com.example.ALin.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

enum class DownloadSource(val label: String, val url: String, val md5: String? = null) {
    MODELSCOPE("ModelScope (推荐 - 国内加速)", "https://www.modelscope.cn/models/google/gemma-3-1b-it-litert-lm/resolve/master/gemma3-1b-it_int4_ekv4096.bin"),
    HUGGINGFACE("Hugging Face (海外)", "https://huggingface.co/google/gemma-3-1b-it-litert-lm/resolve/main/gemma3-1b-it_int4_ekv4096.bin"),
    CUSTOM("自定义链接", "")
}

class LocalModelManager(private val context: Context) {
    private val modelFileName = "gemma3-1b-it_int4_ekv4096.bin"
    private val requiredSpaceBytes = 2.0 * 1024 * 1024 * 1024

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading

    private val _downloadStatus = MutableStateFlow("未部署")
    val downloadStatus: StateFlow<String> = _downloadStatus

    private val _currentSource = MutableStateFlow(DownloadSource.MODELSCOPE)
    val currentSource: StateFlow<DownloadSource> = _currentSource

    private var downloadJob: Job? = null
    private var lastCustomUrl: String? = null

    private val CHUNK_SIZE = 10 * 1024 * 1024L
    private val MAX_CONCURRENT_CHUNKS = 4

    fun setDownloadSource(source: DownloadSource) {
        _currentSource.value = source
    }

    fun getModelFile(): File {
        val folder = File(context.getExternalFilesDir(null), "models")
        if (!folder.exists()) folder.mkdirs()
        return File(folder, modelFileName)
    }

    fun isModelReady(): Boolean {
        val file = getModelFile()
        return file.exists() && file.length() > 100 * 1024 * 1024
    }

    private fun isStorageSpaceEnough(): Boolean {
        val path = context.getExternalFilesDir(null) ?: return false
        val stat = StatFs(path.path)
        val availableBytes = stat.availableBlocksLong * stat.blockSizeLong
        return availableBytes > requiredSpaceBytes
    }

    private fun checkPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotificationPermission = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotificationPermission) {
                _downloadStatus.value = "请授权通知权限以开始下载"
                return false
            }
        }
        return true
    }

    fun downloadModel(scope: CoroutineScope, customUrl: String? = null) {
        if (isDownloading.value || isModelReady()) return

        val url = if (_currentSource.value == DownloadSource.CUSTOM) {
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

        if (!isStorageSpaceEnough()) {
            _downloadStatus.value = "存储空间不足 (需 3.2GB+)"
            return
        }

        if (!checkPermissions()) return

        _isDownloading.value = true
        _downloadStatus.value = "准备连接服务器..."

        downloadJob = scope.launch(Dispatchers.IO) {
            try {
                parallelDownloadEngine(url)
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

    private suspend fun parallelDownloadEngine(url: String) {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        val totalSize = fetchFileSize(client, url)
        if (totalSize <= 0) throw Exception("无法获取文件大小，请检查下载链接是否有效")

        val modelFile = getModelFile()
        val tempFile = File(modelFile.parent, "${modelFileName}.tmp")
        val progressFile = File(modelFile.parent, "${modelFileName}.progress")

        val numChunks = (totalSize + CHUNK_SIZE - 1) / CHUNK_SIZE
        val completedChunks = loadCompletedChunks(progressFile, numChunks)

        if (tempFile.exists() && tempFile.length() != totalSize) {
            tempFile.delete()
            progressFile.delete()
        }

        RandomAccessFile(tempFile, "rw").use { raf ->
            if (raf.length() != totalSize) {
                raf.setLength(totalSize)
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
            _downloadProgress.value = alreadyDownloaded.toFloat() / totalSize
        }

        val chunkQueue = (0 until numChunks).filter { it !in completedChunks }.toMutableList()

        if (chunkQueue.isEmpty()) {
            verifyAndComplete(tempFile, modelFile, progressFile)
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
                        val end = minOf(start + CHUNK_SIZE - 1, totalSize - 1)

                        downloadChunk(client, url, tempFile, start, end, downloadedBytes, totalSize, lastUpdateTime)
                        saveCompletedChunk(progressFile, chunkIndex)
                    }
                }
            }
            jobs.joinAll()
        }

        if (tempFile.length() == totalSize) {
            verifyAndComplete(tempFile, modelFile, progressFile)
        } else {
            throw Exception("下载不完整 (${tempFile.length()}/$totalSize)")
        }
    }

    private suspend fun fetchFileSize(client: OkHttpClient, url: String): Long {
        try {
            val headRequest = Request.Builder().url(url).head().build()
            client.newCall(headRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val size = response.header("Content-Length")?.toLongOrNull()
                    if (size != null && size > 0) return size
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
                    val contentRange = response.header("Content-Range")
                    if (contentRange != null) {
                        val total = contentRange.substringAfter("/").toLongOrNull()
                        if (total != null && total > 0) return total
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("LocalModelManager", "GET range request failed: ${e.message}")
        }

        return -1L
    }

    private fun loadCompletedChunks(progressFile: File, numChunks: Long): MutableSet<Long> {
        if (!progressFile.exists()) return mutableSetOf()
        return try {
            progressFile.readText()
                .split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { it in 0 until numChunks }
                .toMutableSet()
        } catch (e: Exception) {
            Log.w("LocalModelManager", "Failed to load progress: ${e.message}")
            mutableSetOf()
        }
    }

    @Synchronized
    private fun saveCompletedChunk(progressFile: File, chunkIndex: Long) {
        try {
            progressFile.appendText("$chunkIndex,")
        } catch (e: Exception) {
            Log.w("LocalModelManager", "Failed to save progress: ${e.message}")
        }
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
                                    _downloadStatus.value = "极速部署中: ${"%.1f".format(current / 1024.0 / 1024.0 / 1024.0)}G / ${"%.1f".format(totalSize / 1024.0 / 1024.0 / 1024.0)}G"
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

    private suspend fun verifyAndComplete(tempFile: File, modelFile: File, progressFile: File) {
        withContext(Dispatchers.Main) {
            _downloadStatus.value = "正在进行大脑完整性校验..."
        }

        val expected = _currentSource.value.md5
        val isValid = if (expected.isNullOrBlank()) {
            true
        } else {
            withContext(Dispatchers.IO) {
                val md5 = calculateMD5(tempFile)
                Log.d("LocalModelManager", "MD5: $md5, Expected: $expected")
                md5 == expected
            }
        }

        if (isValid) {
            if (modelFile.exists()) modelFile.delete()
            if (tempFile.renameTo(modelFile)) {
                progressFile.delete()
                withContext(Dispatchers.Main) {
                    _downloadProgress.value = 1.0f
                    _downloadStatus.value = "大脑部署成功！"
                    _isDownloading.value = false
                }
            } else {
                throw Exception("文件系统锁定，无法完成部署")
            }
        } else {
            tempFile.delete()
            progressFile.delete()
            throw Exception("完整性校验失败，文件已损坏")
        }
    }

    private fun calculateMD5(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buffer = ByteArray(1024 * 1024)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun stopDownload() {
        downloadJob?.cancel()
        _isDownloading.value = false
        _downloadStatus.value = "下载已暂停"
    }

    fun deleteModel() {
        downloadJob?.cancel()
        val file = getModelFile()
        if (file.exists()) file.delete()
        val tmp = File(file.parent, "${modelFileName}.tmp")
        if (tmp.exists()) tmp.delete()
        val progress = File(file.parent, "${modelFileName}.progress")
        if (progress.exists()) progress.delete()
        _downloadProgress.value = 0f
        _downloadStatus.value = "未部署"
        _isDownloading.value = false
    }
}
