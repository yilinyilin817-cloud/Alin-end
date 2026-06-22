package com.example.ALin.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.example.ALin.AlinApplication
import com.example.ALin.MainActivity
import com.example.ALin.R
import com.example.ALin.utils.ProactiveMessageManager
import com.example.ALin.utils.ScheduleTemplates
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * 主动消息 Worker
 * 负责在随机时间向用户发送问候消息，并显示通知
 */
class ProactiveMessageWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val CHANNEL_ID = "proactive_messages"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ProactiveMessageWorker"

        /**
         * 调度下一次随机任务
         */
        fun scheduleNext(context: Context, delayMillis: Long, policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
            val workRequest = OneTimeWorkRequestBuilder<ProactiveMessageWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .addTag(TAG)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "ProactiveMessage",
                policy,
                workRequest
            )
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val application = applicationContext as AlinApplication
            val repository = application.repository

            val characters = repository.allCharacters.first()
            val target = characters.find { it.isActive } ?: characters.firstOrNull() ?: return Result.success()
            
            // 频率保护：如果距离上次主动消息不足 30 分钟，跳过发送，仅调度下一次
            val now = System.currentTimeMillis()
            if (now - target.lastProactiveTime < 30 * 60 * 1000) {
                val nextDelay = ProactiveMessageManager.getRandomDelay(target.proactiveFrequency)
                scheduleNext(applicationContext, nextDelay)
                return Result.success()
            }

            // 检查是否开启主动消息
            if (target.proactiveFrequency == 0) return Result.success()
            
            // 检查是否在免打扰模式
            if (isInQuietMode(target.quietModeStart, target.quietModeEnd)) {
                // 如果在免打扰，则重新调度（2小时后再试）
                scheduleNext(applicationContext, 2 * 3600 * 1000)
                return Result.success()
            }

            // ======== A1 同步作息：若开启 scheduleEnabled 且当前在角色睡眠区间内，跳过发送 ========
            if (target.scheduleEnabled) {
                val now = Calendar.getInstance()
                val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
                if (ScheduleTemplates.isInSleepWindow(
                        sleepStart = target.scheduleSleepMinutes,
                        sleepEnd = target.scheduleSleepMinutes + 60,  // 1小时缓冲
                        nowMinutes = nowMin
                    )
                ) {
                    scheduleNext(applicationContext, 2 * 3600 * 1000)
                    return Result.success()
                }
            }

            // 获取随机问候语
            val greeting = ProactiveMessageManager.getProactiveGreeting(target.personality)

            // 插入消息
            repository.insertProactiveCompanionMessage(
                target.id,
                greeting,
                isVoiceOnlyMode = target.enableVoiceOnlyMode
            )
            
            // 更新最后发送时间
            repository.updateCharacter(target.copy(lastProactiveTime = System.currentTimeMillis()))

            // 显示通知
            showNotification(target.name, greeting)

            // 调度下一次
            val nextDelay = ProactiveMessageManager.getRandomDelay(target.proactiveFrequency)
            scheduleNext(applicationContext, nextDelay)

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(characterName: String, content: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "伴侣主动消息",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "当 AI 伴侣主动给你发消息时提醒你"
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(characterName)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun isInQuietMode(start: String, end: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val now = Calendar.getInstance()
            val currentTime = sdf.parse("${now.get(Calendar.HOUR_OF_DAY)}:${now.get(Calendar.MINUTE)}") ?: return false

            val startTime = sdf.parse(start) ?: return false
            val endTime = sdf.parse(end) ?: return false

            if (startTime.before(endTime)) {
                currentTime.after(startTime) && currentTime.before(endTime)
            } else {
                currentTime.after(startTime) || currentTime.before(endTime)
            }
        } catch (e: Exception) {
            false
        }
    }
}
