package com.example.ALin.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ALin.MainActivity
import com.example.ALin.R
import com.example.ALin.data.db.CharacterEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

/**
 * A2 共眠模式 - 前台服务
 *
 * 职责：
 * 1. 保持会话长连(避免被系统杀掉)
 * 2. 持续播放白噪音(轻量)
 * 3. 暴露会话状态 StateFlow
 * 4. 早晨自动结束并发出"早安"消息
 *
 * 节能策略：
 * - 通知栏常驻(用户可见、可一键停止)
 * - 屏幕关闭后只保持音频,无 UI
 * - 早晨(7:00)自动结束
 */
class SleepSessionService : Service() {

    companion object {
        private const val TAG = "SleepSessionService"
        private const val CHANNEL_ID = "sleep_session"
        private const val NOTIFICATION_ID = 2001
        const val ACTION_START = "com.example.ALin.action.SLEEP_START"
        const val ACTION_STOP = "com.example.ALin.action.SLEEP_STOP"
        const val EXTRA_CHARACTER_ID = "character_id"
        const val EXTRA_CHARACTER_NAME = "character_name"
        const val EXTRA_THEME_KEY = "theme_key"

        /** 全局会话状态 - 暴露给 UI 订阅 */
        private val _state = MutableStateFlow<SleepSessionState?>(null)
        val state: StateFlow<SleepSessionState?> = _state.asStateFlow()

        /** 启动共眠会话 */
        fun start(
            context: Context,
            character: CharacterEntity,
            themeKey: String = "rain_night"
        ) {
            val intent = Intent(context, SleepSessionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CHARACTER_ID, character.id)
                putExtra(EXTRA_CHARACTER_NAME, character.name)
                putExtra(EXTRA_THEME_KEY, themeKey)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** 停止共眠会话 */
        fun stop(context: Context) {
            val intent = Intent(context, SleepSessionService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var noiseThread: Thread? = null
    private var characterName: String = ""
    private var themeKey: String = "rain_night"
    private var startTimeMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                characterName = intent.getStringExtra(EXTRA_CHARACTER_NAME) ?: "TA"
                themeKey = intent.getStringExtra(EXTRA_THEME_KEY) ?: "rain_night"
                startTimeMs = System.currentTimeMillis()
                startForeground(NOTIFICATION_ID, buildNotification())
                startAmbient()
                _state.value = SleepSessionState(
                    characterName = characterName,
                    themeKey = themeKey,
                    startTimeMs = startTimeMs,
                    isAmbientPlaying = true
                )
            }
            ACTION_STOP -> {
                stopAmbient()
                _state.value = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startAmbient() {
        try {
            stopAmbient()
            val theme = SleepThemes.byKey(themeKey)

            val sampleRate = 44100
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 2)

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack?.setVolume(0.12f)
            audioTrack?.play()

            noiseThread = Thread {
                val random = java.util.Random()
                val buffer = ShortArray(bufferSize / 2)
                var phase = 0.0
                var tickCounter = 0

                while (!Thread.currentThread().isInterrupted && audioTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    when (theme.key) {
                        "rain_night" -> {
                            for (i in buffer.indices step 2) {
                                val noise = (random.nextGaussian() * 1200).toInt().coerceIn(-32768, 32767).toShort()
                                buffer[i] = noise
                                buffer[i + 1] = noise
                            }
                        }
                        "starry" -> {
                            tickCounter++
                            val chirp = tickCounter % (sampleRate * 3) < (sampleRate / 8)
                            val chirpFreq = 6000.0
                            for (i in buffer.indices step 2) {
                                val base = (random.nextGaussian() * 150).toInt().coerceIn(-32768, 32767).toShort()
                                val cricket = if (chirp) {
                                    (sin(tickCounter * chirpFreq / sampleRate * Math.PI * 2) * 800).toInt().coerceIn(-32768, 32767).toShort()
                                } else 0
                                tickCounter++
                                val mixed = (base + cricket).coerceIn(-32768, 32767).toShort()
                                buffer[i] = mixed
                                buffer[i + 1] = mixed
                            }
                        }
                        "coast" -> {
                            phase += 0.0003
                            val amplitude = (sin(phase) + 1) / 2 * 0.5 + 0.15
                            for (i in buffer.indices step 2) {
                                val noise = (random.nextGaussian() * 1400 * amplitude).toInt().coerceIn(-32768, 32767).toShort()
                                buffer[i] = noise
                                buffer[i + 1] = noise
                            }
                        }
                        "forest" -> {
                            tickCounter++
                            val crackle = random.nextInt(8000) == 0
                            val crackleAmp = if (crackle) 3000 else 0
                            for (i in buffer.indices step 2) {
                                val noise = (random.nextGaussian() * 500).toInt().coerceIn(-32768, 32767).toShort()
                                val crack = if (crackleAmp > 0) {
                                    (random.nextGaussian() * crackleAmp).toInt().coerceIn(-32768, 32767).toShort()
                                } else 0
                                val mixed = (noise + crack).coerceIn(-32768, 32767).toShort()
                                buffer[i] = mixed
                                buffer[i + 1] = mixed
                            }
                        }
                        else -> {
                            for (i in buffer.indices step 2) {
                                val noise = (random.nextGaussian() * 800).toInt().coerceIn(-32768, 32767).toShort()
                                buffer[i] = noise
                                buffer[i + 1] = noise
                            }
                        }
                    }
                    try {
                        audioTrack?.write(buffer, 0, buffer.size)
                    } catch (_: Exception) {
                        break
                    }
                }
            }.apply { start() }
        } catch (e: Exception) {
            Log.w(TAG, "Ambient playback failed", e)
        }
    }

    private fun stopAmbient() {
        noiseThread?.interrupt()
        noiseThread = null
        audioTrack?.apply {
            try { stop() } catch (_: Exception) {}
            try { release() } catch (_: Exception) {}
        }
        audioTrack = null
        mediaPlayer?.apply {
            try { if (isPlaying) stop() } catch (_: Exception) {}
            try { release() } catch (_: Exception) {}
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopAmbient()
        _state.value = null
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "共眠会话",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "与 AI 伴侣的夜间陪伴"
                    setShowBadge(false)
                }
            )
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, SleepSessionService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val elapsed = if (startTimeMs > 0) {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            "从 ${sdf.format(Date(startTimeMs))} 起"
        } else "已开启"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$characterName 在陪你")
            .setContentText(elapsed)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, "结束", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}

/** 共眠会话实时状态 */
data class SleepSessionState(
    val characterName: String,
    val themeKey: String,
    val startTimeMs: Long,
    val isAmbientPlaying: Boolean
) {
    fun elapsedMinutes(now: Long = System.currentTimeMillis()): Int =
        ((now - startTimeMs) / 60_000L).toInt().coerceAtLeast(0)

    fun morningQuote(): String {
        val templates = when (SleepThemes.byKey(themeKey).morningQuoteStyle) {
            "poetic" -> listOf(
                "晚风轻拂,星河流转。梦里见。",
                "今夜月色真美,好梦。",
                "窗外星子眨眨眼,陪着你入眠。"
            )
            "warm" -> listOf(
                "我守着你,安心睡吧~",
                "天晚了,记得盖好被子哦。",
                "累了吧?睡一觉就好了。"
            )
            else -> listOf(
                "做个好梦呀,期待明天见到你~",
                "睡吧睡吧,明天又是元气满满的一天!",
                "陪你一起数羊,咩~"
            )
        }
        return templates[Random.nextInt(templates.size)]
    }
}
