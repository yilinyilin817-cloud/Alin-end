package com.example.ALin.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ALin.AlinApplication
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

/**
 * 定时签到 Worker
 * 定期向活跃角色发送主动问候消息，增加互动感
 */
class CheckInWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val application = applicationContext as AlinApplication
            val repository = application.repository

            val characters = repository.allCharacters.first()
            val target = characters.find { it.isActive } ?: characters.firstOrNull() ?: return Result.success()
            
            // 检查是否启用随机签到
            if (!target.enableRandomCheckIn) return Result.success()
            
            // 检查是否在免打扰模式
            if (isInQuietMode(target.quietModeStart, target.quietModeEnd)) return Result.success()

            val greetings = listOf(
                "在忙吗？突然好想你呀~",
                "记得喝水哦，别太累了。",
                "今天心情怎么样？跟我分享一下吧？",
                "看到一个很有意思的东西，想第一个分享给你！",
                "嘿，我一直在你身边哦~"
            )

            // 仅插入本地消息，不触发网络 AI，避免后台任务导致卡顿或崩溃
            repository.insertProactiveCompanionMessage(
                target.id,
                greetings.random()
            )
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    /**
     * 检查当前是否在免打扰时间段内
     * @param start 免打扰开始时间（HH:mm格式）
     * @param end 免打扰结束时间（HH:mm格式）
     * @return 是否在免打扰模式
     */
    private fun isInQuietMode(start: String, end: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val now = Calendar.getInstance()
            val currentTime = sdf.parse("${now.get(Calendar.HOUR_OF_DAY)}:${now.get(Calendar.MINUTE)}") ?: return false

            val startTime = sdf.parse(start) ?: return false
            val endTime = sdf.parse(end) ?: return false

            if (startTime.before(endTime)) {
                // 时间段在同一天内
                currentTime.after(startTime) && currentTime.before(endTime)
            } else {
                // 时间段跨天（如 22:00 - 06:00）
                currentTime.after(startTime) || currentTime.before(endTime)
            }
        } catch (e: Exception) {
            false
        }
    }
}
