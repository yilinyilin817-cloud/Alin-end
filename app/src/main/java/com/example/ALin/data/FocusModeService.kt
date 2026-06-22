package com.example.ALin.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.ALin.MainActivity
import com.example.ALin.R
import com.example.ALin.data.db.CharacterEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.max

/**
 * A3 陪伴专注 - 前台服务
 *
 * 番茄钟 (25+5) / 自定义 / 深度模式
 * - 启动前台服务保持长连
 * - 通过 StateFlow 暴露剩余时间
 * - 通知栏常驻,显示剩余分钟
 * - 完成后插入一条 ChatMessageEntity 写入聊天
 */
class FocusModeService : Service() {

    companion object {
        private const val TAG = "FocusModeService"
        private const val CHANNEL_ID = "focus_session"
        private const val NOTIFICATION_ID = 3001
        const val ACTION_START = "com.example.ALin.action.FOCUS_START"
        const val ACTION_STOP = "com.example.ALin.action.FOCUS_STOP"
        const val ACTION_TICK = "com.example.ALin.action.FOCUS_TICK"
        const val EXTRA_CHARACTER_ID = "character_id"
        const val EXTRA_CHARACTER_NAME = "character_name"
        const val EXTRA_PLANNED_MINUTES = "planned_minutes"
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_TYPE = "type"

        private val _state = MutableStateFlow<FocusState?>(null)
        val state: StateFlow<FocusState?> = _state.asStateFlow()

        fun start(
            context: Context,
            character: CharacterEntity,
            sessionId: Long,
            plannedMinutes: Int,
            type: String = "pomodoro"
        ) {
            val intent = Intent(context, FocusModeService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CHARACTER_ID, character.id)
                putExtra(EXTRA_CHARACTER_NAME, character.name)
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_PLANNED_MINUTES, plannedMinutes)
                putExtra(EXTRA_TYPE, type)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusModeService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var characterName: String = ""
    private var sessionId: Long = 0L
    private var plannedMinutes: Int = 25
    private var endRealtimeMs: Long = 0L
    private var type: String = "pomodoro"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                characterName = intent.getStringExtra(EXTRA_CHARACTER_NAME) ?: "TA"
                sessionId = intent.getLongExtra(EXTRA_SESSION_ID, 0L)
                plannedMinutes = intent.getIntExtra(EXTRA_PLANNED_MINUTES, 25)
                type = intent.getStringExtra(EXTRA_TYPE) ?: "pomodoro"
                endRealtimeMs = SystemClock.elapsedRealtime() + plannedMinutes * 60_000L
                startForeground(NOTIFICATION_ID, buildNotification(plannedMinutes * 60_000L))
                _state.value = FocusState(
                    characterName = characterName,
                    sessionId = sessionId,
                    startTimeMs = System.currentTimeMillis(),
                    plannedMinutes = plannedMinutes,
                    remainingMs = plannedMinutes * 60_000L,
                    type = type,
                    isRunning = true
                )
                // 1Hz tick 由 UI 端驱动(Composable LaunchedEffect),服务只发通知更新
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                _state.value = null
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _state.value = null
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "专注会话",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "番茄钟与陪伴专注"
                    setShowBadge(false)
                }
            )
        }
    }

    private fun buildNotification(remainingMs: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, FocusModeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val minutes = max(0, (remainingMs / 60_000L).toInt())
        val seconds = max(0, ((remainingMs % 60_000L) / 1000L).toInt())
        val timeStr = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$characterName 在陪你专注")
            .setContentText("剩余 $timeStr")
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, "结束专注", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}

/** 专注会话实时状态 */
data class FocusState(
    val characterName: String,
    val sessionId: Long,
    val startTimeMs: Long,
    val plannedMinutes: Int,
    val remainingMs: Long,
    val type: String,
    val isRunning: Boolean
) {
    val progress: Float
        get() = if (plannedMinutes > 0) {
            1f - (remainingMs / (plannedMinutes * 60_000f)).coerceIn(0f, 1f)
        } else 0f

    val displayTime: String
        get() {
            val total = (remainingMs / 1000L).toInt().coerceAtLeast(0)
            val m = total / 60
            val s = total % 60
            return String.format(Locale.getDefault(), "%02d:%02d", m, s)
        }
}
