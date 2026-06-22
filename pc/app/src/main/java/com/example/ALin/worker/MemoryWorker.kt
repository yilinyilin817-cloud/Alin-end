package com.example.ALin.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ALin.AlinApplication
import com.example.ALin.data.db.UserFactEntity

/**
 * 记忆提取 Worker
 * 从聊天内容中提取用户的喜好、厌恶等信息，存储到用户记忆库中
 */
class MemoryWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as AlinApplication).repository
        val content = inputData.getString("chat_content") ?: return Result.success()
        val characterId = inputData.getLong("character_id", -1L)

        return try {
            // 简单模拟：识别"我喜欢"、"我讨厌"、"我的生日"等关键词
            // 实际应使用 LLM 进行结构化提取，此处先实现基础框架
            val facts = mutableListOf<UserFactEntity>()
            
            if (content.contains("我喜欢")) {
                val hobby = content.substringAfter("我喜欢").take(10).trim()
                facts.add(UserFactEntity(category = "Hobby", content = "用户喜欢$hobby", characterId = if (characterId == -1L) null else characterId))
            }
            
            if (content.contains("我讨厌")) {
                val anti = content.substringAfter("我讨厌").take(10).trim()
                facts.add(UserFactEntity(category = "AntiPreference", content = "用户讨厌$anti", characterId = if (characterId == -1L) null else characterId))
            }

            facts.forEach { repository.insertFact(it) }
            
            Result.success()
        } catch (e: Exception) {
            Log.e("MemoryWorker", "Failed to extract facts", e)
            Result.retry()
        }
    }
}
