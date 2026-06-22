package com.example.ALin

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ALin.data.command.SettingCommandRegistry
import com.example.ALin.data.command.WeixinCommandProcessor
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.WeixinILinkService
import com.example.ALin.data.WeixinSyncService
import com.example.ALin.data.db.AppDatabase
import com.example.ALin.worker.CheckInWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import android.os.Build
import android.util.Log
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * 应用程序主类
 * 负责初始化应用级别的组件和服务
 */
class AlinApplication : Application(), ImageLoaderFactory {
    
    companion object {
        private const val TAG = "AlinApplication"
    }
    
    /** 应用级别的协程作用域 */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** 数据库实例（懒加载） */
    val database by lazy { AppDatabase.getDatabase(this) }
    
    /** 微信 OpeniLink 服务（懒加载） */
    val weixinILinkService by lazy { WeixinILinkService(this) }
    
    /** 数据仓库实例（懒加载） */
    val repository by lazy {
        AlinRepository(
            context = this,
            weixinILinkService = weixinILinkService,
            providerDao = database.providerDao(),
            aiModelDao = database.aiModelDao(),
            characterDao = database.characterDao(),
            chatMessageDao = database.chatMessageDao(),
            momentDao = database.momentDao(),
            ttsProviderDao = database.ttsProviderDao(),
            relationshipEventDao = database.relationshipEventDao(),
            sharedDiaryDao = database.sharedDiaryDao(),
            scenarioDao = database.scenarioDao(),
            scenarioProgressDao = database.scenarioProgressDao(),
            scenarioSummaryDao = database.scenarioSummaryDao(),
            userFactDao = database.userFactDao(),
            dailyTaskDao = database.dailyTaskDao(),
            anniversaryDao = database.anniversaryDao(),
            characterDiaryDao = database.characterDiaryDao(),
            loveTokenDao = database.loveTokenDao(),
            compatibilityQuizDao = database.compatibilityQuizDao(),
            habitDao = database.habitDao(),
            habitRecordDao = database.habitRecordDao(),
            emotionWeatherDao = database.emotionWeatherDao(),
            pinnedMessageDao = database.pinnedMessageDao(),
            scheduledMessageDao = database.scheduledMessageDao(),
            miniGameScoreDao = database.miniGameScoreDao(),
            characterOutfitDao = database.characterOutfitDao(),
            todoDao = database.todoDao(),
            notificationDao = database.notificationDao()
        )
    }

    /**
     * 创建全局图片加载器
     * 支持 GIF 解码和长超时配置
     */
    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
            
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .okHttpClient(okHttpClient)
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }

    /**
     * 应用启动时的初始化操作
     */
    override fun onCreate() {
        super.onCreate()

        // 设置全局异常处理器
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "Uncaught exception on ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        // 异步初始化默认数据
        appScope.launch {
            try {
                repository.initializeDefaultData()
            } catch (e: Exception) {
                Log.e(TAG, "initializeDefaultData failed", e)
            }
        }

        // 设置定时签到任务
        setupRandomCheckIn()

        // 初始化微信命令处理器
        val commandProcessor = WeixinCommandProcessor(
            SettingCommandRegistry(repository, weixinILinkService),
            weixinILinkService
        )
        repository.weixinCommandProcessor = commandProcessor
        
        appScope.launch {
            try {
                commandProcessor.initialize()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize command processor", e)
            }
        }

        // 设置微信消息接收回调
        weixinILinkService.onMessageReceived = { content, type, mediaUrl, msgId ->
            repository.handleWeixinIncomingMessage(content, type, mediaUrl, msgId)
        }

        // 如果已登录微信，启动后台同步服务以保活
        appScope.launch {
            weixinILinkService.loginState.collect { state ->
                if (state is WeixinILinkService.LoginState.LoggedIn) {
                    WeixinSyncService.start(this@AlinApplication)
                }
            }
        }
    }

    /**
     * 内存回收时的处理
     * 当 UI 隐藏时自动备份数据到云端
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            appScope.launch(Dispatchers.IO) {
                try {
                    if (repository.isAutoBackup.first()) {
                        val user = repository.currentUsername.first()
                        if (user != "alin_user_default") {
                            repository.uploadChatCloud(user)
                            repository.uploadMomentsCloud(user)
                        }
                    }
                } catch (_: Exception) {
                    // 后台备份失败时静默处理
                }
            }
        }
    }

    /**
     * 设置定时签到任务（每2小时检查一次）
     */
    private fun setupRandomCheckIn() {
        val checkInRequest = PeriodicWorkRequestBuilder<CheckInWorker>(
            2, TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "RandomCheckIn",
            ExistingPeriodicWorkPolicy.KEEP,
            checkInRequest
        )
    }
}

