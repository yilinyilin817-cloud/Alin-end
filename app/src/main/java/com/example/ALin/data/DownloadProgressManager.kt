package com.example.ALin.data

import android.util.Log
import java.io.File

data class ProgressInfo(
    val completedChunks: MutableSet<Long>,
    val etag: String?
)

class DownloadProgressManager(private val progressFile: File) {

    @Synchronized
    fun saveProgress(etag: String?, chunkIndex: Long) {
        try {
            val existingChunks = if (progressFile.exists()) {
                val content = progressFile.readText()
                content.split("|||", limit = 2).getOrNull(1) ?: ""
            } else {
                ""
            }
            val newContent = "${etag ?: ""}|||${existingChunks}${chunkIndex},"
            progressFile.writeText(newContent)
        } catch (e: Exception) {
            Log.w("DownloadProgressManager", "Failed to save progress: ${e.message}")
        }
    }

    fun loadProgress(numChunks: Long): ProgressInfo {
        if (!progressFile.exists()) return ProgressInfo(mutableSetOf(), null)
        return try {
            val content = progressFile.readText()
            val parts = content.split("|||", limit = 2)
            val etag = if (parts.size > 1) parts[0].takeIf { it.isNotBlank() } else null
            val chunks = if (parts.size > 1) {
                parts[1].split(",")
                    .filter { it.isNotBlank() }
                    .mapNotNull { it.trim().toLongOrNull() }
                    .filter { it in 0 until numChunks }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
            ProgressInfo(chunks, etag)
        } catch (e: Exception) {
            Log.w("DownloadProgressManager", "Failed to load progress: ${e.message}")
            ProgressInfo(mutableSetOf(), null)
        }
    }

    fun clearProgress() {
        if (progressFile.exists()) progressFile.delete()
    }

    fun exists(): Boolean = progressFile.exists()
}
