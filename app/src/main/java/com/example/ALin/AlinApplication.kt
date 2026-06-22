package com.example.ALin

import android.app.Application
import com.example.ALin.data.command.SettingCommandRegistry
import com.example.ALin.data.command.WeixinCommandProcessor
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.WeixinILinkService
import com.example.ALin.data.WeixinSyncService
import com.example.ALin.data.db.AppDatabase
import com.example.ALin.worker.ProactiveMessageWorker
import com.example.ALin.worker.ScheduleSyncWorker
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

    /**
     * v3.1 新增：单例 TTS 下载中心，由 [registerTtsEngines] 注入。
     * UI 端优先复用本字段，避免在每个 Composable 中重复 [TtsDownloadCenter]。
     */
    var ttsDownloadCenter: com.example.ALin.data.tts.TtsDownloadCenter? = null
        private set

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
            notificationDao = database.notificationDao(),
            // ======== A1 同步作息 ========
            scheduleDayStatDao = database.scheduleDayStatDao(),
            cohabitLogDao = database.cohabitLogDao(),
            // ======== A3 陪伴专注 ========
            focusSessionDao = database.focusSessionDao(),
            // ======== A4 共读/共影 ========
            mediaItemDao = database.mediaItemDao(),
            mediaSessionDao = database.mediaSessionDao(),
            mediaNoteDao = database.mediaNoteDao(),
            // ======== 技能系统 ========
            characterSkillDao = database.characterSkillDao(),
            skillTriggerLogDao = database.skillTriggerLogDao(),
            // ======== 性格标签 ========
            personalityTagDao = database.personalityTagDao(),
            // ======== 角色模板 ========
            characterTemplateDao = database.characterTemplateDao(),
            promptTemplateDao = database.promptTemplateDao(),
            // ======== 睡前故事 ========
            storyRecordDao = database.storyRecordDao(),
            storySegmentAudioDao = database.storySegmentAudioDao()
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

        // v2.1 注册 TTS 引擎（不影响 v4.6 行为；router 默认关闭）
        registerTtsEngines()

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
     * 设置定时签到任务（改为主动消息随机调度）
     */
    private fun setupRandomCheckIn() {
        // 使用 KEEP 策略：如果已经有任务在排队（例如由于频率设置调度的3小时任务），则保持原样，不重置
        ProactiveMessageWorker.scheduleNext(this, 1000, androidx.work.ExistingWorkPolicy.KEEP)
        // A1 同步作息：每 12 小时同步一次作息数据
        ScheduleSyncWorker.schedule(this)
    }

    /**
     * v2.1 注册 TTS 引擎到 [com.example.ALin.data.tts.TtsEngineRegistry]
     *
     * **行为契约**：
     * - 注册**不**改变 v4.6 的 TTS 行为；router 默认关闭
     * - 注册**不**接触任何现有的 `AlinRepository.generateSpeech()` 代码
     * - 引擎顺序会影响 [com.example.ALin.data.tts.TtsEngineRouter.synthesize] 的降级链顺序
     *
     * Sprint 1.A 阶段：注册 SystemTtsEngine（可独立工作）+ 4 个云端引擎骨架 + 扫描已下载的本地引擎
     * Sprint 1.B 阶段：根据 TtsProviderEntity 数据库内容动态注册云端引擎
     * v3.1 增量：把引擎注册回调注入 [TtsDownloadCenter]，让运行时下载的新模型
     *          能立即被 [com.example.ALin.data.tts.TtsEngineRegistry] 看到
     */
    private fun registerTtsEngines() {
        val registry = com.example.ALin.data.tts.TtsEngineRegistry
        val voiceProfileDao = database.voiceProfileDao()

        // 0) 扫描已下载的本地 TTS 模型（v3.0 选型：Kokoro / Chatterbox / Qwen3-TTS）
        try {
            val localEngines = com.example.ALin.data.tts.LocalTtsEngineFactory
                .scanAndRegister(applicationContext, voiceProfileDao)
            Log.d(TAG, "Registered ${localEngines.size} local TTS engines from catalog")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to scan local TTS models", e)
        }

        // 0.5) v3.1 增量：把"下载完成后自动注册引擎"的回调注入下载中心
        try {
            val downloadCenter = com.example.ALin.data.tts.TtsDownloadCenter(applicationContext)
            downloadCenter.bindEngineRegistrar { spec ->
                com.example.ALin.data.tts.LocalTtsEngineFactory
                    .registerSpec(applicationContext, spec, voiceProfileDao)
            }
            // 同时把已存在的实例挂到 Application 字段上，供外部复用（避免重复创建）
            this.ttsDownloadCenter = downloadCenter
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind engine registrar", e)
        }

        // 1) Android 系统 TTS — 永远可用的兜底
        val systemEngine = com.example.ALin.data.tts.engines.SystemTtsEngine(applicationContext)
        registry.register(systemEngine)

        // 2) 云端引擎骨架：根据当前数据库中的 TtsProviderEntity 动态注册
        //    Sprint 1.A 阶段先注册 1 个 unbound 占位引擎（不绑定具体 provider），
        //    确保 PickerSheet 至少有"系统 TTS + 占位"两项可选。
        //    Sprint 1.B 阶段：完成 4 个云端引擎的真实业务代码注入（LegacyTtsCaller）。
        try {
            appScope.launch {
                try {
                    // Sprint 1.B：创建 LegacyTtsCaller 闭包（连接 4 个云端引擎 → 老业务代码）
                    val legacyCaller = repository.createLegacyTtsCaller()
                    val providers = repository.allTtsProviders.first()
                    providers.forEach { provider ->
                        val engine: com.example.ALin.data.tts.TtsEngine? = when {
                            // 注意：v4.6 中 providerType=1 是 Fish；providerType=0/3 是 OpenAI 兼容（含硅基）
                            // providerType=2 是悟声；这里按字符串拼装，UI 中可读
                            provider.providerType == 2 -> {
                                com.example.ALin.data.tts.engines.WushengTtsEngine(
                                    boundProviderId = provider.id,
                                    providerDisplayName = provider.name
                                )
                            }
                            provider.providerType == 1 -> {
                                com.example.ALin.data.tts.engines.FishTtsEngine(
                                    boundProviderId = provider.id,
                                    providerDisplayName = provider.name
                                )
                            }
                            provider.baseUrl.contains("siliconflow", ignoreCase = true) -> {
                                com.example.ALin.data.tts.engines.SiliconTtsEngine(
                                    boundProviderId = provider.id,
                                    providerDisplayName = provider.name
                                )
                            }
                            else -> {
                                com.example.ALin.data.tts.engines.OpenAiCompatTtsEngine(
                                    boundProviderId = provider.id,
                                    providerDisplayName = provider.name
                                )
                            }
                        }
                        engine?.let {
                            // Sprint 1.B：把 caller 注入到引擎，使 synthesize 真正能调通
                            (it as? com.example.ALin.data.tts.engines.BaseCloudTtsEngine)
                                ?.bindLegacyCaller(legacyCaller)
                            registry.register(it)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to register cloud TTS engines", e)
                }
            }
        } catch (e: Exception) {
            // 注册失败不影响 v4.6 行为；router 仍处于关闭状态
            Log.e(TAG, "registerTtsEngines failed: ${e.message}", e)
        }
    }
}

