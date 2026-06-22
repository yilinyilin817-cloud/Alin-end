package com.example.ALin.data.tts

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 本地 TTS 模型下载器（v3.1）
 *
 * 功能：
 *  - 单文件多线程分块下载（4 并发）
 *  - 如果服务器不支持 Range/HEAD，自动降级为单线程流式下载
 *  - 主源失败自动回退到镜像源
 *  - 校验 Content-Type，防止下载 HTML 报错页
 *  - 断点续传与进度回调
 */
class LocalTtsModelDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        // v4.3 修复：拆分下载单块仅 50MB，给到 10 分钟；流式下载走分块重试不会用满
        .readTimeout(600, TimeUnit.SECONDS)
        .writeTimeout(600, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS) // 关闭整体调用超时，由分块重试控制
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val CHUNK_SIZE = 8 * 1024 * 1024L          // 8 MB
    private val MAX_CONCURRENT_CHUNKS = 4
    private val MAX_RETRIES_PER_CHUNK = 6

    companion object {
        private const val TAG = "TtsDownloader"
    }

    /**
     * 下载单个 [TtsModelFile] 到 [targetDir]。
     */
    suspend fun downloadFile(
        file: TtsModelFile,
        targetDir: File,
        mirrors: List<String> = emptyList(),
        onProgress: suspend (downloaded: Long, total: Long) -> Unit = { _, _ -> }
    ): Result<File> {
        if (!targetDir.exists()) targetDir.mkdirs()
        val targetFile = File(targetDir, file.fileName)
        val tempFile = File(targetDir, "${file.fileName}.tmp")
        val progressFile = File(targetDir, "${file.fileName}.progress")

        // v4.4 修复：更严谨的已存在检查
        // 1. 文件必须存在
        // 2. 文件大小必须 >= 5KB（防止空文件/错误页面）
        // 3. 如果有 approxSizeBytes，实际大小应 >= 估算值的 90%（防止不完整下载）
        if (targetFile.exists() && targetFile.length() >= 1024 * 5) {
            val sizeCheckPassed = file.approxSizeBytes <= 0 ||
                targetFile.length() >= file.approxSizeBytes * 0.9
            if (sizeCheckPassed) {
                Log.d(TAG, "${file.fileName} 已存在且体积合理，跳过")
                return Result.success(targetFile)
            } else {
                Log.w(TAG, "${file.fileName} 存在但不完整 (${targetFile.length()} / ${file.approxSizeBytes})，重新下载")
                targetFile.delete()
            }
        }

        val urlCandidates = buildUrlCandidates(file, mirrors)

        var lastError: Exception? = null
        for ((index, url) in urlCandidates.withIndex()) {
            try {
                Log.d(TAG, "[${file.fileName}] 尝试源 #${index + 1}: $url")
                val ok = downloadFileOnce(file, url, tempFile, progressFile, onProgress)
                if (ok) {
                    // 校验文件体积（skipSizeCheck 用于 tokens.txt 等小文件）
                    if (!file.skipSizeCheck && tempFile.length() < 1024 * 5) { 
                        throw Exception("下载的文件体积异常小 (${tempFile.length()} 字节)，可能是错误页面。")
                    }

                    if (!file.md5.isNullOrBlank()) {
                        val actualMd5 = computeMd5(tempFile)
                        if (!actualMd5.equals(file.md5, ignoreCase = true)) {
                            tempFile.delete()
                            progressFile.delete()
                            throw Exception("MD5 不匹配：期望 ${file.md5}，实际 $actualMd5")
                        }
                    }
                    if (targetFile.exists()) targetFile.delete()
                    val renamed = tempFile.renameTo(targetFile)
                    if (!renamed) {
                        // v4.4 修复：renameTo 在部分设备/文件系统上可能失败，
                        // 回退到 copyTo + delete 方案
                        Log.w(TAG, "[${file.fileName}] renameTo 失败，尝试 copyTo + delete")
                        try {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        } catch (e: Exception) {
                            Log.e(TAG, "[${file.fileName}] copyTo 也失败: ${e.message}", e)
                            throw Exception("无法完成文件部署: ${file.fileName}")
                        }
                    }
                    progressFile.delete()
                    Log.d(TAG, "[${file.fileName}] 下载完成：${targetFile.absolutePath}")
                    return Result.success(targetFile)
                }
            } catch (e: Exception) {
                Log.w(TAG, "[${file.fileName}] 源 #${index + 1} 失败：${e.message}")
                lastError = e
                // 如果是致命内容错误（HTML），清理现场
                val isContentError = e.message?.contains("HTML", ignoreCase = true) == true ||
                    e.message?.contains("体积异常小", ignoreCase = true) == true
                if (isContentError) {
                    tempFile.delete()
                    progressFile.delete()
                }
            }
        }
        tempFile.delete()
        progressFile.delete()
        return Result.failure(lastError ?: Exception("所有下载源均失败"))
    }

    /**
     * 下载拆分文件（.meta + .part00 ~ .partNN）并自动合并。
     * 用于大文件 CDN 不稳定的场景（如 HuggingFace 373MB ONNX 模型）。
     *
     * v4.3 增强：
     *  - 检测「分块已全部就位但未合并」的场景：直接本地合并，零下载
     *  - 兼容用户手动放置 .meta + .partXX（PC 端用 tools/split_emotion2vec.py 推送）
     */
    suspend fun downloadSplitFile(
        file: TtsModelFile,
        targetDir: File,
        mirrors: List<String> = emptyList(),
        onProgress: suspend (downloaded: Long, total: Long) -> Unit = { _, _ -> }
    ): Result<File> {
        if (!targetDir.exists()) targetDir.mkdirs()
        val targetFile = File(targetDir, file.fileName)

        // 已存在且体积合理，跳过
        if (targetFile.exists() && targetFile.length() >= 1024 * 5) {
            val sizeCheckPassed = file.skipSizeCheck ||
                file.approxSizeBytes <= 0 ||
                targetFile.length() >= file.approxSizeBytes * 0.9
            if (sizeCheckPassed) {
                Log.d(TAG, "${file.fileName} 已存在且体积合理，跳过拆分下载")
                return Result.success(targetFile)
            } else {
                Log.w(TAG, "${file.fileName} 存在但不完整 (${targetFile.length()} / ${file.approxSizeBytes})，重新下载")
                targetFile.delete()
            }
        }

        val urlCandidates = buildUrlCandidates(file, mirrors)

        var lastError: Exception? = null
        for ((index, primaryUrl) in urlCandidates.withIndex()) {
            try {
                val baseUrl = primaryUrl.substringBeforeLast('/')
                Log.d(TAG, "[${file.fileName}] 拆分下载，源 #${index + 1}: $baseUrl")

                // 1. 下载 .meta 文件（本地已存在则跳过网络）
                val metaUrl = "$baseUrl/${file.fileName}.meta"
                val metaFile = File(targetDir, "${file.fileName}.meta")
                if (metaFile.exists() && metaFile.length() > 0) {
                    Log.d(TAG, "  meta 已存在: ${metaFile.absolutePath}")
                } else {
                    val metaResult = downloadSingleChunk(metaUrl, metaFile)
                    if (metaResult.isFailure) {
                        throw Exception("下载 meta 文件失败: ${metaResult.exceptionOrNull()?.message}")
                    }
                }

                // 2. 解析 meta
                val meta = parseMetaFile(metaFile)
                val expectedMd5 = meta["md5"] as? String
                val chunks = meta["chunks"] as? List<*> ?: throw Exception("meta 文件格式错误")
                val totalSize = (meta["total_size"] as? Number)?.toLong() ?: file.approxSizeBytes

                Log.d(TAG, "拆分文件信息: 总大小=${totalSize}, 块数=${chunks.size}, MD5=$expectedMd5")

                // 3. 逐块下载（已存在且大小匹配的块自动跳过）
                var downloadedTotal = 0L
                val chunkFiles = mutableListOf<File>()
                for ((chunkIdx, chunkInfo) in chunks.withIndex()) {
                    val chunkMap = chunkInfo as? Map<*, *> ?: throw Exception("chunk 格式错误")
                    val chunkName = chunkMap["name"] as? String ?: throw Exception("chunk 缺少 name")
                    val expectedChunkSize = (chunkMap["size"] as? Number)?.toLong()
                    val chunkUrl = "$baseUrl/$chunkName"
                    val chunkFile = File(targetDir, chunkName)

                    // 已下载的块跳过
                    if (chunkFile.exists() && expectedChunkSize != null && chunkFile.length() == expectedChunkSize) {
                        Log.d(TAG, "块已存在: $chunkName")
                        downloadedTotal += chunkFile.length()
                        chunkFiles.add(chunkFile)
                        continue
                    }

                    val chunkResult = downloadSingleChunk(chunkUrl, chunkFile) { downloaded, _ ->
                        onProgress(downloadedTotal + downloaded, totalSize)
                    }

                    if (chunkResult.isSuccess) {
                        downloadedTotal += chunkFile.length()
                        chunkFiles.add(chunkFile)
                        Log.d(TAG, "块下载完成 [$chunkIdx/${chunks.size}]: $chunkName")
                    } else {
                        throw Exception("块 $chunkName 下载失败: ${chunkResult.exceptionOrNull()?.message}")
                    }
                }

                // 4. 合并所有块
                Log.d(TAG, "开始合并 ${chunkFiles.size} 个块...")
                java.io.FileOutputStream(targetFile).use { out ->
                    for (chunkFile in chunkFiles.sortedBy { it.name }) {
                        chunkFile.inputStream().use { inp ->
                            inp.copyTo(out)
                        }
                    }
                }

                // 5. 校验 MD5
                if (!expectedMd5.isNullOrBlank()) {
                    val actualMd5 = computeMd5(targetFile)
                    if (!actualMd5.equals(expectedMd5, ignoreCase = true)) {
                        targetFile.delete()
                        throw Exception("MD5 不匹配: 期望 $expectedMd5, 实际 $actualMd5")
                    }
                    Log.d(TAG, "MD5 校验通过")
                }

                // 6. 合并成功后清理临时块文件（meta 保留以便下次校验）
                for (chunkFile in chunkFiles) chunkFile.delete()

                Log.d(TAG, "[${file.fileName}] 拆分下载合并完成: ${targetFile.absolutePath} (${targetFile.length()} bytes)")
                return Result.success(targetFile)

            } catch (e: Exception) {
                Log.w(TAG, "[${file.fileName}] 拆分下载源 #${index + 1} 失败: ${e.message}")
                lastError = e
                // v4.4 修复：失败时清理已合并的 targetFile，避免下次误判为"已下载"
                if (targetFile.exists()) targetFile.delete()
                // 解析/校验失败时清掉坏 meta，避免下次无限重试
                if (e.message?.contains("meta 文件格式", ignoreCase = true) == true ||
                    e.message?.contains("MD5 不匹配", ignoreCase = true) == true) {
                    File(targetDir, "${file.fileName}.meta").delete()
                }
            }
        }
        return Result.failure(lastError ?: Exception("所有拆分下载源均失败"))
    }

    /**
     * 下载单个小文件（用于 meta 文件或拆分块）
     */
    private suspend fun downloadSingleChunk(
        url: String,
        targetFile: File,
        onProgress: suspend (downloaded: Long, total: Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        var attempt = 0
        while (attempt < 6) {
            try {
                val req = Request.Builder().url(url).header("User-Agent", "ALin-App/1.0").build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw Exception("HTTP ${resp.code}")
                    val body = resp.body ?: throw Exception("Empty body")
                    val totalSize = body.contentLength()

                    targetFile.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        var downloaded = 0L
                        val stream = body.byteStream()
                        while (stream.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            downloaded += read
                            onProgress(downloaded, totalSize)
                        }
                    }
                }
                return@withContext Result.success(targetFile)
            } catch (e: Exception) {
                attempt++
                Log.w(TAG, "下载块失败 (attempt $attempt): ${e.message}")
                if (attempt < 6) delay(2000L * attempt)
            }
        }
        Result.failure(Exception("下载失败"))
    }

    /**
     * 解析 .meta JSON 文件
     */
    private fun parseMetaFile(metaFile: File): Map<String, Any> {
        val text = metaFile.readText()
        val json = org.json.JSONObject(text)
        val result = mutableMapOf<String, Any>()
        result["original_name"] = json.optString("original_name")
        result["total_size"] = json.optLong("total_size")
        result["md5"] = json.optString("md5")
        result["chunk_size"] = json.optLong("chunk_size")
        val chunksArray = json.optJSONArray("chunks")
        val chunks = mutableListOf<Map<String, Any>>()
        if (chunksArray != null) {
            for (i in 0 until chunksArray.length()) {
                val obj = chunksArray.getJSONObject(i)
                chunks.add(mapOf("name" to obj.getString("name"), "size" to obj.getLong("size")))
            }
        }
        result["chunks"] = chunks
        return result
    }

    /**
     * 单次下载逻辑
     */
    private suspend fun downloadFileOnce(
        file: TtsModelFile,
        url: String,
        tempFile: File,
        progressFile: File,
        onProgress: suspend (Long, Long) -> Unit
    ): Boolean {
        val info = fetchFileInfo(url)
        
        // v3.1 修复：如果无法通过 HEAD/Range 获取大小（如 ModelScope 部分链接），降级为单线程流式
        if (info == null) {
            Log.w(TAG, "无法通过 HEAD/Range 获取文件大小，尝试单流直下：$url")
            return downloadFileStreaming(url, tempFile, file.approxSizeBytes, onProgress)
        }

        val totalSize = info.first
        val etag = info.second
        
        // 如果服务器返回大小为 0，说明成功命中但大小未知，也走流式
        if (totalSize <= 0) {
            return downloadFileStreaming(url, tempFile, file.approxSizeBytes, onProgress)
        }

        val completedChunks: MutableSet<Int> = loadProgress(progressFile)
        val expectedChunks = ((totalSize + CHUNK_SIZE - 1) / CHUNK_SIZE).toInt()

        val savedEtag = loadEtag(progressFile)
        if (savedEtag != null && etag != null && savedEtag != etag) {
            completedChunks.clear()
            tempFile.delete()
        }
        saveEtag(progressFile, etag)

        RandomAccessFile(tempFile, "rw").use { raf ->
            if (raf.length() != totalSize) raf.setLength(totalSize)
        }

        val remaining = (0 until expectedChunks).filter { it !in completedChunks }
        if (remaining.isEmpty()) return true

        val downloadedBytes = AtomicLong(completedChunks.size.toLong() * CHUNK_SIZE)
        val lastReportTime = AtomicLong(0L)

        coroutineScope {
            val jobs = mutableListOf<Job>()
            val workList = remaining.toMutableList()
            repeat(MAX_CONCURRENT_CHUNKS) {
                jobs += async(Dispatchers.IO) {
                    while (isActive) {
                        val idx: Int = synchronized(workList) {
                            if (workList.isEmpty()) return@async
                            workList.removeAt(0)
                        }
                        val start = idx.toLong() * CHUNK_SIZE
                        val end = minOf(start + CHUNK_SIZE - 1, totalSize - 1)
                        downloadChunkWithRetry(url, tempFile, start, end, downloadedBytes, totalSize, lastReportTime, onProgress)
                        markChunkCompleted(progressFile, idx, etag)
                    }
                }
            }
            jobs.joinAll()
        }
        return tempFile.length() == totalSize
    }

    /**
     * 兜底：单线程流式下载（用于不支持 Range/HEAD 的服务器）
     */
    private suspend fun downloadFileStreaming(
        url: String,
        tempFile: File,
        approxTotalSize: Long,
        onProgress: suspend (Long, Long) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        var attempt = 0
        val maxRetries = 6
        while (attempt < maxRetries) {
            try {
                val existingSize = if (tempFile.exists()) tempFile.length() else 0L
                val reqBuilder = Request.Builder().url(url).header("User-Agent", "ALin-App/1.0")
                if (existingSize > 0) {
                    reqBuilder.header("Range", "bytes=$existingSize-")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.code == 416) {
                        // 已下载完成
                        return@withContext true
                    }
                    if (!resp.isSuccessful && resp.code != 206) throw Exception("HTTP ${resp.code}")
                    val body = resp.body ?: throw Exception("Empty body")
                    val serverSize = body.contentLength()
                    val totalSize = if (serverSize > 0) serverSize + existingSize else approxTotalSize

                    val contentType = resp.header("Content-Type") ?: ""
                    if (contentType.contains("text/html", ignoreCase = true)) {
                        throw Exception("下载源返回了 HTML 内容而非二进制文件。")
                    }

                    var downloaded = existingSize
                    // 如果是续传，追加写入；否则覆盖
                    val outputStream = if (resp.code == 206 && existingSize > 0) {
                        java.io.FileOutputStream(tempFile, true)
                    } else {
                        java.io.FileOutputStream(tempFile)
                    }
                    outputStream.use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        val stream = body.byteStream()
                        var lastReport = 0L
                        while (stream.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 500) {
                                onProgress(downloaded, if (totalSize > 0) totalSize else downloaded + 1024 * 1024)
                                lastReport = now
                            }
                        }
                    }
                }
                return@withContext true
            } catch (e: Exception) {
                attempt++
                Log.w(TAG, "流式下载失败 (attempt $attempt/$maxRetries): ${e.message}")
                if (attempt < maxRetries) {
                    delay(2000L * attempt)
                }
            }
        }
        false
    }

    private suspend fun downloadChunkWithRetry(
        url: String,
        file: File,
        start: Long,
        end: Long,
        downloadedBytes: AtomicLong,
        totalSize: Long,
        lastReportTime: AtomicLong,
        onProgress: suspend (Long, Long) -> Unit
    ) {
        var attempt = 0
        while (attempt < MAX_RETRIES_PER_CHUNK) {
            try {
                // 每次重试时计算当前分块已下载的字节数
                val chunkExpectedSize = end - start + 1
                val req = Request.Builder().url(url)
                    .header("Range", "bytes=$start-$end")
                    .header("User-Agent", "ALin-App/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) throw Exception("HTTP ${resp.code}")
                    val body = resp.body ?: throw Exception("Empty body")
                    val contentType = resp.header("Content-Type") ?: ""
                    if (contentType.contains("text/html", ignoreCase = true)) throw Exception("HTML Content Error")

                    var chunkDownloaded = 0L
                    RandomAccessFile(file, "rw").use { raf ->
                        raf.seek(start)
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        val stream = body.byteStream()
                        while (stream.read(buf).also { read = it } != -1) {
                            raf.write(buf, 0, read)
                            chunkDownloaded += read
                            downloadedBytes.addAndGet(read.toLong())
                            val now = System.currentTimeMillis()
                            if (now - lastReportTime.get() >= 500) {
                                onProgress(downloadedBytes.get(), totalSize)
                                lastReportTime.set(now)
                            }
                        }
                    }
                    // 校验分块是否完整下载
                    if (chunkDownloaded < chunkExpectedSize) {
                        throw Exception("分块不完整: 期望 $chunkExpectedSize 字节, 实际 $chunkDownloaded 字节")
                    }
                }
                return
            } catch (e: Exception) {
                attempt++
                Log.w(TAG, "分块下载失败 (attempt $attempt/$MAX_RETRIES_PER_CHUNK): ${e.message}")
                if (attempt < MAX_RETRIES_PER_CHUNK) {
                    delay(2000L * attempt)  // 递增延迟: 2s, 4s, 6s, 8s, 10s
                }
            }
        }
        throw Exception("分块下载失败，已重试 $MAX_RETRIES_PER_CHUNK 次")
    }

    private fun fetchFileInfo(url: String): Pair<Long, String?>? {
        try {
            client.newCall(Request.Builder().url(url).head().header("User-Agent", "ALin-App/1.0").build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    val size = resp.header("Content-Length")?.toLongOrNull()
                    if (size != null && size > 0) return size to (resp.header("ETag")?.removeSurrounding("\""))
                    return 0L to null
                }
            }
        } catch (_: Exception) {}
        try {
            val req = Request.Builder().url(url).header("Range", "bytes=0-0").header("User-Agent", "ALin-App/1.0").build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 206) {
                    val cr = resp.header("Content-Range")
                    val total = cr?.substringAfter("/")?.toLongOrNull()
                    if (total != null && total > 0) return total to resp.header("ETag")?.removeSurrounding("\"")
                    return 0L to null
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun buildUrlCandidates(file: TtsModelFile, mirrors: List<String>): List<String> {
        val candidates = mutableListOf<String>()
        val primary = file.url.trim()
        if (primary.isNotBlank()) candidates += primary
        mirrors.filter { it.isNotBlank() }.forEach { mirror ->
            val mirrorBase = mirror.trimEnd('/')
            val fileName = primary.substringAfterLast('/')
            if (primary.contains("/resolve/main/")) {
                // HuggingFace 风格: mirror 已含 /resolve/main/ 路径，直接拼文件名
                candidates += "$mirrorBase/$fileName"
            } else {
                candidates += "$mirrorBase/$fileName"
            }
        }
        return candidates.distinct()
    }

    private fun loadProgress(progressFile: File): MutableSet<Int> {
        if (!progressFile.exists()) return mutableSetOf()
        return try {
            val text = progressFile.readText()
            text.substringAfter("CHUNKS:").split(",").filter { it.isNotBlank() }.map { it.toInt() }.toMutableSet()
        } catch (_: Exception) { mutableSetOf() }
    }

    private fun markChunkCompleted(progressFile: File, chunkIndex: Int, etag: String?) {
        synchronized(progressFile) {
            val current = loadProgress(progressFile)
            current.add(chunkIndex)
            progressFile.writeText("ETAG:${etag ?: ""}\nCHUNKS:${current.joinToString(",")}")
        }
    }

    private fun loadEtag(progressFile: File): String? {
        if (!progressFile.exists()) return null
        return progressFile.readLines().firstOrNull { it.startsWith("ETAG:") }?.removePrefix("ETAG:")?.ifBlank { null }
    }

    private fun saveEtag(progressFile: File, etag: String?) {
        synchronized(progressFile) {
            val current = loadProgress(progressFile)
            progressFile.writeText("ETAG:${etag ?: ""}\nCHUNKS:${current.joinToString(",")}")
        }
    }

    private fun computeMd5(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            var read: Int
            while (input.read(buf).also { read = it } != -1) digest.update(buf, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

data class TtsModelDownloadState(
    val specId: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val fileStates: Map<String, TtsFileDownloadState>,
    val statusText: String,
    val isActive: Boolean,
    val isCompleted: Boolean,
    val errorMessage: String? = null
) {
    val progress: Float get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

data class TtsFileDownloadState(
    val fileName: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val isCompleted: Boolean,
    val isActive: Boolean,
    val errorMessage: String? = null
) {
    val progress: Float get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

/**
 * 压缩包解压工具（v4.0 新增）
 *
 * 支持 tar.bz2 / tar.gz 格式，用于 sherpa-onnx 等模型包的自动解压。
 * 解压策略：
 *  - 如果压缩包内只有一个顶层目录，将该目录内容提升到 targetDir 根
 *  - 否则直接解压到 targetDir
 *  - 解压完成后删除压缩包
 */
object ArchiveExtractor {

    private const val TAG = "ArchiveExtractor"

    /**
     * 解压压缩包到目标目录
     *
     * v4.3 新增 [onProgress] 回调：报告"已读压缩字节 / 压缩包总大小"作为解压进度。
     * 由于 bzip2/gzip 是单向流，无法预知解压后真实大小，因此使用压缩包体积作为进度参考。
     * 这样可以避免 950MB 压缩包解压时 UI 进度条"卡住"2~3 分钟的体验问题。
     *
     * @param archiveFile 压缩包文件
     * @param targetDir 目标目录
     * @param onProgress 进度回调 (bytesProcessed, totalBytes)
     * @return 解压是否成功
     */
    suspend fun extract(
        archiveFile: File,
        targetDir: File,
        onProgress: suspend (bytesProcessed: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Boolean = withContext(Dispatchers.IO) {
        val totalSize = archiveFile.length()
        // 桥接 suspend 回调 -> 同步回调：在 IO 线程上通过 launch 安全触发挂起函数
        val progressScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val syncProgress: (Long, Long) -> Unit = { processed, total ->
            progressScope.launch { onProgress(processed, total) }
        }
        try {
            val name = archiveFile.name.lowercase()
            when {
                name.endsWith(".tar.bz2") || name.endsWith(".tbz2") ->
                    extractTarBz2(archiveFile, targetDir, totalSize, syncProgress)
                name.endsWith(".tar.gz") || name.endsWith(".tgz") ->
                    extractTarGz(archiveFile, targetDir, totalSize, syncProgress)
                else -> {
                    Log.e(TAG, "不支持的压缩格式: ${archiveFile.name}")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "解压失败: ${archiveFile.name}", e)
            false
        } finally {
            // 等所有 in-flight 进度回调落地后，再取消 scope
            progressScope.coroutineContext[Job]?.children?.toList()?.joinAll()
            progressScope.cancel()
        }
    }

    private fun extractTarBz2(
        archiveFile: File,
        targetDir: File,
        totalSize: Long,
        onProgress: (Long, Long) -> Unit
    ): Boolean {
        archiveFile.inputStream().use { fis ->
            BZip2CompressorInputStream(fis).use { bzIn ->
                extractTar(CountingInputStream(bzIn), targetDir, totalSize, onProgress)
            }
        }
        // 收尾确保进度到 100%
        onProgress(totalSize, totalSize)
        return true
    }

    private fun extractTarGz(
        archiveFile: File,
        targetDir: File,
        totalSize: Long,
        onProgress: (Long, Long) -> Unit
    ): Boolean {
        archiveFile.inputStream().use { fis ->
            GzipCompressorInputStream(fis).use { gzIn ->
                extractTar(CountingInputStream(gzIn), targetDir, totalSize, onProgress)
            }
        }
        onProgress(totalSize, totalSize)
        return true
    }

    /**
     * 流式解压 tar，周期上报已读取的压缩字节作为进度。
     *
     * v4.4 修复：
     *  - tempDir 改为 targetDir 内部的子目录，避免与已有同名目录冲突
     *  - 用 copyRecursively + deleteRecursively 替代 renameTo，解决 Windows 文件锁问题
     */
    private fun extractTar(
        countingStream: CountingInputStream,
        targetDir: File,
        totalArchiveSize: Long,
        onProgress: (Long, Long) -> Unit
    ) {
        if (!targetDir.exists()) targetDir.mkdirs()

        // v4.4 修复：tempDir 放在 targetDir 内部，避免与已有同名目录冲突
        val tempDir = File(targetDir, ".extract_tmp")
        if (tempDir.exists()) tempDir.deleteRecursively()
        tempDir.mkdirs()

        var lastReport = 0L
        try {
            TarArchiveInputStream(countingStream).use { tarIn ->
                var entry = tarIn.nextTarEntry
                while (entry != null) {
                    val entryFile = File(tempDir, entry.name)
                    // 安全检查：防止路径穿越
                    if (!entryFile.canonicalPath.startsWith(tempDir.canonicalPath)) {
                        Log.w(TAG, "跳过可疑路径: ${entry.name}")
                        entry = tarIn.nextTarEntry
                        continue
                    }
                    if (entry.isDirectory) {
                        entryFile.mkdirs()
                    } else {
                        entryFile.parentFile?.mkdirs()
                        entryFile.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var read: Int
                            while (tarIn.read(buf).also { read = it } != -1) {
                                out.write(buf, 0, read)
                            }
                        }
                    }
                    entry = tarIn.nextTarEntry

                    // 每读取约 256KB 压缩数据上报一次进度（节流）
                    val processed = countingStream.count
                    if (processed - lastReport >= 256L * 1024) {
                        lastReport = processed
                        onProgress(processed, totalArchiveSize)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "解压过程中出错: ${e.message}", e)
            tempDir.deleteRecursively()
            throw e
        }

        // 检查是否只有一个顶层目录（如 sherpa-onnx-qwen3-asr-0.6B-int8-2026-03-25/）
        val topEntries = tempDir.listFiles()?.toList() ?: emptyList()
        val singleDir = topEntries.size == 1 && topEntries[0].isDirectory

        if (singleDir) {
            // v4.4 修复：用 copyRecursively + deleteRecursively 替代 renameTo，
            // 解决 Windows 上 renameTo 因文件锁/跨分区失败的隐患
            val innerDir = topEntries[0]
            innerDir.listFiles()?.forEach { file ->
                val dest = File(targetDir, file.name)
                if (dest.exists()) dest.deleteRecursively()
                try {
                    if (file.isDirectory) {
                        file.copyRecursively(dest, overwrite = true)
                    } else {
                        file.copyTo(dest, overwrite = true)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "移动解压文件失败: ${file.name} -> ${dest.name}", e)
                }
            }
            tempDir.deleteRecursively()
        } else {
            // 直接将临时目录内容复制到 targetDir
            tempDir.listFiles()?.forEach { file ->
                val dest = File(targetDir, file.name)
                if (dest.exists()) dest.deleteRecursively()
                try {
                    if (file.isDirectory) {
                        file.copyRecursively(dest, overwrite = true)
                    } else {
                        file.copyTo(dest, overwrite = true)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "移动解压文件失败: ${file.name} -> ${dest.name}", e)
                }
            }
            tempDir.deleteRecursively()
        }

        Log.d(TAG, "解压完成: ${targetDir.absolutePath}")
    }

    /**
     * 包装 InputStream 以统计已读取的字节数。
     */
    private class CountingInputStream(private val delegate: java.io.InputStream) : java.io.InputStream() {
        var count: Long = 0L
            private set
        override fun read(): Int {
            val b = delegate.read()
            if (b >= 0) count++
            return b
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = delegate.read(b, off, len)
            if (n > 0) count += n
            return n
        }
        override fun close() { delegate.close() }
    }
}

class TtsDownloadCenter(private val appContext: Context) {
    companion object { private const val TAG = "TtsDownloadCenter" }
    private val downloader = LocalTtsModelDownloader(appContext)
    private val modelJobs = mutableMapOf<String, Job>()
    private val modelStates = mutableMapOf<String, MutableStateFlow<TtsModelDownloadState>>()
    private val fileStateFlows = mutableMapOf<String, MutableMap<String, MutableStateFlow<TtsFileDownloadState>>>()
    @Volatile private var engineRegistrar: ((TtsModelSpec) -> Unit)? = null

    fun bindEngineRegistrar(registrar: (TtsModelSpec) -> Unit) { this.engineRegistrar = registrar }
    fun observeModel(specId: String): StateFlow<TtsModelDownloadState> = stateFor(specId)

    private fun stateFor(specId: String): MutableStateFlow<TtsModelDownloadState> {
        return modelStates.getOrPut(specId) {
            MutableStateFlow(TtsModelDownloadState(specId, 0, 0, emptyMap(), "等待中", false, false))
        }
    }

    private fun fileFlowFor(specId: String, fileName: String): MutableStateFlow<TtsFileDownloadState> {
        return fileStateFlows.getOrPut(specId) { mutableMapOf() }.getOrPut(fileName) {
            MutableStateFlow(TtsFileDownloadState(fileName, 0, 0, false, false))
        }
    }

    fun downloadModel(scope: CoroutineScope, spec: TtsModelSpec) {
        modelJobs[spec.id]?.cancel()
        val targetDir = LocalTtsEngineFactory.modelDir(appContext, spec)
        val stateFlow = stateFor(spec.id)
        val totalBytes = spec.files.sumOf { it.approxSizeBytes }
        val perFileFlows = spec.files.associate { f -> f.fileName to fileFlowFor(spec.id, f.fileName) }

        val job = scope.launch(Dispatchers.IO) {
            try {
                spec.files.forEach { f ->
                    val fs = perFileFlows[f.fileName]!!

                    // v4.0: 压缩包文件 - 检查解压后的关键文件是否已存在
                    if (f.isArchive && f.extractedPaths.isNotEmpty()) {
                        val allExtracted = f.extractedPaths.all { path ->
                            val extractedFile = File(targetDir, path)
                            extractedFile.exists() && extractedFile.length() > 0
                        }
                        if (allExtracted) {
                            Log.d(TAG, "${f.fileName} 已解压完成，跳过")
                            fs.value = fs.value.copy(isCompleted = true, downloadedBytes = f.approxSizeBytes)
                            return@forEach
                        }
                    }

                    // 普通文件 - 检查是否已存在
                    if (!f.isArchive && File(targetDir, f.fileName).exists()) {
                        fs.value = fs.value.copy(isCompleted = true, downloadedBytes = f.approxSizeBytes)
                        return@forEach
                    }

                    fs.value = fs.value.copy(isActive = true)

                    // v4.2: 拆分文件使用专用下载器
                    val result = if (f.splitChunkCount > 0) {
                        downloader.downloadSplitFile(f, targetDir, spec.source.mirrors) { d, t ->
                            fs.value = fs.value.copy(downloadedBytes = d, totalBytes = t)
                            publishAggregate(spec.id, perFileFlows, totalBytes, "下载中 ${f.fileName} (分块)")
                        }
                    } else {
                        downloader.downloadFile(f, targetDir, spec.source.mirrors) { d, t ->
                            fs.value = fs.value.copy(downloadedBytes = d, totalBytes = t)
                            publishAggregate(spec.id, perFileFlows, totalBytes, "下载中 ${f.fileName}")
                        }
                    }

                    if (result.isSuccess && f.isArchive) {
                        // v4.0: 下载完成后解压压缩包
                        // v4.3: 透传解压进度到 UI，避免 950MB 压缩包解压时进度条"卡住"2~3 分钟
                        val archiveFile = File(targetDir, f.fileName)
                        if (archiveFile.exists()) {
                            val archiveSizeBytes = archiveFile.length()
                            publishAggregate(spec.id, perFileFlows, totalBytes, formatExtractStatus(0L, archiveSizeBytes))
                            try {
                                val extracted = ArchiveExtractor.extract(archiveFile, targetDir) { processed, total ->
                                    publishAggregate(
                                        spec.id, perFileFlows, totalBytes,
                                        formatExtractStatus(processed, total)
                                    )
                                }
                                if (extracted) {
                                    // 解压成功，删除压缩包
                                    archiveFile.delete()
                                    Log.d(TAG, "压缩包 ${f.fileName} 解压完成并已删除")
                                } else {
                                    Log.e(TAG, "压缩包 ${f.fileName} 解压失败")
                                    // v4.4 修复：解压失败时删除压缩包，避免下次误判为"已下载"
                                    archiveFile.delete()
                                    fs.value = fs.value.copy(isActive = false, errorMessage = "解压失败，已清理压缩包")
                                    return@forEach
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "压缩包 ${f.fileName} 解压异常: ${e.message}", e)
                                // v4.4 修复：解压异常时也删除压缩包
                                archiveFile.delete()
                                fs.value = fs.value.copy(isActive = false, errorMessage = "解压异常: ${e.message}")
                                return@forEach
                            }
                        }
                    }

                    fs.value = if (result.isSuccess) fs.value.copy(isActive = false, isCompleted = true)
                    else fs.value.copy(isActive = false, errorMessage = result.exceptionOrNull()?.message ?: "错误")
                }
                val allDone = perFileFlows.values.all { it.value.isCompleted }
                stateFlow.value = stateFlow.value.copy(isActive = false, isCompleted = allDone, statusText = if (allDone) "完成" else "失败")
                if (allDone) engineRegistrar?.invoke(spec)
            } catch (e: Exception) {
                stateFlow.value = stateFlow.value.copy(isActive = false, statusText = "异常: ${e.message}")
            } finally { modelJobs.remove(spec.id) }
        }
        modelJobs[spec.id] = job
    }

    fun downloadFile(scope: CoroutineScope, spec: TtsModelSpec, file: TtsModelFile) {
        val targetDir = LocalTtsEngineFactory.modelDir(appContext, spec)
        val fs = fileFlowFor(spec.id, file.fileName)
        val job = scope.launch(Dispatchers.IO) {
            fs.value = fs.value.copy(isActive = true)
            val result = if (file.splitChunkCount > 0) {
                downloader.downloadSplitFile(file, targetDir, spec.source.mirrors) { d, t ->
                    fs.value = fs.value.copy(downloadedBytes = d, totalBytes = t)
                }
            } else {
                downloader.downloadFile(file, targetDir, spec.source.mirrors) { d, t ->
                    fs.value = fs.value.copy(downloadedBytes = d, totalBytes = t)
                }
            }
            fs.value = fs.value.copy(isActive = false, isCompleted = result.isSuccess)
            if (LocalTtsEngineFactory.isSpecFullyDownloaded(appContext, spec)) engineRegistrar?.invoke(spec)
        }
        modelJobs[spec.id] = job
    }

    fun cancelModel(specId: String) { modelJobs[specId]?.cancel(); modelJobs.remove(specId) }

    /**
     * v4.3 新增：用户从系统文件选择器导入本地已下载的压缩包，跳过网络下载。
     * 适用于：所有镜像源都不可用时，用户可用浏览器/迅雷等下载后导入。
     *
     * @param sourceUri 用户选择的本地文件 URI（content:// 或 file://）
     * @param scope 用于驱动导入+解压的协程作用域
     * @param spec 模型规格（用于决定目标目录和预期文件名）
     */
    fun importLocalArchive(
        scope: CoroutineScope,
        spec: TtsModelSpec,
        sourceUri: android.net.Uri
    ) {
        modelJobs[spec.id]?.cancel()
        val targetDir = LocalTtsEngineFactory.modelDir(appContext, spec)
        val stateFlow = stateFor(spec.id)
        val perFileFlows = spec.files.associate { f -> f.fileName to fileFlowFor(spec.id, f.fileName) }
        val totalBytes = spec.files.sumOf { it.approxSizeBytes }

        val job = scope.launch(Dispatchers.IO) {
            try {
                spec.files.forEach { f ->
                    val fs = perFileFlows[f.fileName]!!
                    if (!f.isArchive) {
                        // 当前只支持压缩包导入，普通文件保持原状
                        return@forEach
                    }

                    fs.value = fs.value.copy(isActive = true)
                    publishAggregate(
                        spec.id, perFileFlows, totalBytes,
                        "正在读取本地文件…"
                    )

                    val archiveFile = File(targetDir, f.fileName)
                    if (!targetDir.exists()) targetDir.mkdirs()

                    // 1. 将 content:// 或 file:// 拷贝到目标目录
                    val resolver = appContext.contentResolver
                    val totalLocal = runCatching {
                        resolver.openAssetFileDescriptor(sourceUri, "r")?.use { it.length }
                    }.getOrNull() ?: -1L

                    resolver.openInputStream(sourceUri).use { input ->
                        if (input == null) throw Exception("无法打开选择的文件")
                        java.io.FileOutputStream(archiveFile).use { out ->
                            val buf = ByteArray(64 * 1024)
                            var read: Int
                            var copied = 0L
                            var lastReport = 0L
                            while (input.read(buf).also { read = it } != -1) {
                                out.write(buf, 0, read)
                                copied += read
                                // 同步更新文件状态 + 聚合进度，让进度条真正动起来
                                fs.value = fs.value.copy(downloadedBytes = copied)
                                if (copied - lastReport >= 256L * 1024) {
                                    lastReport = copied
                                    val percent = if (totalLocal > 0)
                                        (copied * 100 / totalLocal).toInt() else -1
                                    val label = if (percent >= 0)
                                        "复制中 $percent% (${copied / 1024 / 1024}MB / ${totalLocal / 1024 / 1024}MB)"
                                    else "复制中 ${copied / 1024 / 1024}MB"
                                    publishAggregate(spec.id, perFileFlows, totalBytes, label)
                                }
                            }
                        }
                    }

                    Log.d(TAG, "[${f.fileName}] 本地文件复制完成: ${archiveFile.absolutePath} (${archiveFile.length()} bytes)")

                    // 2. 解压（带进度）
                    val archiveSizeBytes = archiveFile.length()
                    // 把文件状态记为"已下载"以便进度条立刻到 100%
                    fs.value = fs.value.copy(
                        downloadedBytes = archiveSizeBytes,
                        totalBytes = archiveSizeBytes
                    )
                    publishAggregate(spec.id, perFileFlows, totalBytes, formatExtractStatus(0L, archiveSizeBytes))
                    val extracted = ArchiveExtractor.extract(archiveFile, targetDir) { processed, total ->
                        publishAggregate(
                            spec.id, perFileFlows, totalBytes,
                            formatExtractStatus(processed, total)
                        )
                    }
                    if (!extracted) {
                        archiveFile.delete()
                        fs.value = fs.value.copy(isActive = false, errorMessage = "解压失败")
                        return@forEach
                    }
                    archiveFile.delete()

                    fs.value = fs.value.copy(
                        isActive = false,
                        isCompleted = true
                    )
                }
                val allDone = perFileFlows.values.all { it.value.isCompleted }
                stateFlow.value = stateFlow.value.copy(
                    isActive = false,
                    isCompleted = allDone,
                    statusText = if (allDone) "导入完成" else "导入失败"
                )
                if (allDone) engineRegistrar?.invoke(spec)
            } catch (e: Exception) {
                Log.e(TAG, "本地导入失败: ${e.message}", e)
                stateFlow.value = stateFlow.value.copy(
                    isActive = false,
                    isCompleted = false,
                    errorMessage = "导入失败: ${e.message}"
                )
            } finally {
                modelJobs.remove(spec.id)
            }
        }
        modelJobs[spec.id] = job
    }

    private fun publishAggregate(specId: String, perFileFlows: Map<String, MutableStateFlow<TtsFileDownloadState>>, totalBytes: Long, statusText: String) {
        val snap = perFileFlows.mapValues { it.value.value }
        val downloaded = snap.values.sumOf { it.downloadedBytes }
        stateFor(specId).value = stateFor(specId).value.copy(downloadedBytes = downloaded, totalBytes = totalBytes, fileStates = snap, statusText = statusText, isActive = snap.values.any { it.isActive })
    }

    /**
     * v4.3 格式化解压进度文案。
     * 例：解压中 35% (332MB / 950MB)
     */
    private fun formatExtractStatus(processed: Long, total: Long): String {
        if (total <= 0) return "解压中…"
        val percent = (processed * 100 / total).toInt().coerceIn(0, 100)
        val processedMB = processed / 1024 / 1024
        val totalMB = total / 1024 / 1024
        return "解压中 $percent% (${processedMB}MB / ${totalMB}MB)"
    }
}
