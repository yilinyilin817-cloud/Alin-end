package com.example.ALin.data

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ALin.AlinApplication
import com.example.ALin.MainActivity
import com.example.ALin.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

/**
 * 微信同步前台服务
 * 负责在后台/锁屏状态下维持微信消息轮询，并持有 WakeLock 防止 CPU 进入休眠
 */
class WeixinSyncService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var wakeLock: PowerManager.WakeLock? = null
    
    companion object {
        private const val TAG = "WeixinSyncService"
        private const val NOTIFICATION_ID = 8888
        private const val CHANNEL_ID = "weixin_sync_channel"
        
        fun start(context: Context) {
            val intent = Intent(context, WeixinSyncService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stop(context: Context) {
            val intent = Intent(context, WeixinSyncService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "WeixinSyncService created")
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification("微信同步正在运行..."))
        
        acquireWakeLock()
        observeLoginState()
        startRecoveryMonitor()
    }

    private fun startRecoveryMonitor() {
        val weixinService = (application as AlinApplication).weixinILinkService
        serviceScope.launch {
            while (isActive) {
                delay(15 * 60 * 1000) // 每15分钟巡检一次
                val currentState = weixinService.loginState.value
                if (currentState is WeixinILinkService.LoginState.Error) {
                    Log.i(TAG, "Monitor detected error state, attempting silent recovery...")
                    weixinService.resumeSession()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ALin::WeixinSyncWakeLock").apply {
            acquire()
        }
        Log.d(TAG, "WakeLock acquired")
    }

    private fun observeLoginState() {
        val weixinService = (application as AlinApplication).weixinILinkService
        serviceScope.launch {
            weixinService.loginState.collectLatest { state ->
                when (state) {
                    is WeixinILinkService.LoginState.LoggedIn -> {
                        updateNotification("已连接微信: ${state.nickname ?: state.userId}")
                    }
                    is WeixinILinkService.LoginState.Error -> {
                        updateNotification("微信登录异常: ${state.message}")
                    }
                    else -> {
                        updateNotification("微信机器人未登录")
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "微信同步机器人",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保证 App 在锁屏状态下仍能接收并回复微信消息"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ALin 微信助手")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(content: String) {
        val notification = createNotification(content)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        Log.d(TAG, "WeixinSyncService destroyed")
        serviceScope.cancel()
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        super.onDestroy()
    }
}
