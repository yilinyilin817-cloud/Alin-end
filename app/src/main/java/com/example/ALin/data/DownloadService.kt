package com.example.ALin.data

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.ALin.AlinApplication
import com.example.ALin.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

class DownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var modelManager: LocalModelManager

    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "model_download_channel"

    override fun onCreate() {
        super.onCreate()
        modelManager = (application as AlinApplication).repository.localModelManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification("准备下载...", 0f))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 1) 切换模型（如有）
        val modelId = intent?.getStringExtra(EXTRA_MODEL_ID)
        if (!modelId.isNullOrBlank() && modelManager.currentModel.value.id != modelId) {
            modelManager.selectModel(modelId)
        }

        // 2) 自定义 URL 模式（如有）
        val customUrl = intent?.getStringExtra(EXTRA_CUSTOM_URL)
        if (!customUrl.isNullOrBlank()) {
            modelManager.setCustomSourceActive(true)
        } else if (intent?.hasExtra(EXTRA_CUSTOM_URL) == true) {
            // explicit null/empty passed in
            modelManager.setCustomSourceActive(false)
        }

        modelManager.downloadModel(serviceScope, customUrl)
        observeDownloadProgress()
        return START_NOT_STICKY
    }

    private fun observeDownloadProgress() {
        serviceScope.launch {
            modelManager.downloadProgress.collectLatest { progress ->
                updateNotification(modelManager.downloadStatus.value, progress)
            }
        }

        serviceScope.launch {
            modelManager.isDownloading.collectLatest { isDownloading ->
                if (!isDownloading) {
                    val progress = modelManager.downloadProgress.value
                    val status = modelManager.downloadStatus.value
                    if (progress >= 1.0f) {
                        updateNotification("部署成功！", 1.0f)
                    } else if (status.startsWith("失败")) {
                        updateNotification(status, progress)
                    } else {
                        updateNotification("下载已暂停", progress)
                    }
                    delay(1000)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "模型部署通知",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "显示本地 LLM 模型的部署进度"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(status: String, progress: Float): Notification {
        val intent = Intent(this, com.example.ALin.MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("正在部署本地大脑")
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            // v3.2 修复：把进度 clamp 到 [0, 1] 再乘 100，避免极端情况下显示 >100%
            .setProgress(100, (progress.coerceIn(0f, 1f) * 100).toInt(), false)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(status: String, progress: Float) {
        val notification = createNotification(status, progress)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val EXTRA_MODEL_ID = "model_id"
        const val EXTRA_CUSTOM_URL = "custom_url"
    }
}
