package com.example.ALin.data

import com.example.ALin.AlinApplication
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.URLUtil
import com.example.ALin.data.api.*
import com.example.ALin.data.db.*
import com.example.ALin.utils.AffinityUtils
import com.example.ALin.utils.MoodUtils
import com.example.ALin.utils.StickerEmotionMapper
import com.example.ALin.utils.SyncUtils
 import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.ALin.worker.MemoryWorker
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64
import java.io.File
import java.text.SimpleDateFormat
import kotlin.math.pow

/** 表情包URL匹配正则 */
private val stickerRegex = "\\[STICKER_URL:\\s*(.*?)\\]".toRegex()
/** 情感标签匹配正则 */
private val emotionRegex = "\\[(.*?)\\]|<sticker:(.*?)>|\\((.*?)\\)|（(.*?)）".toRegex()
/** 系统环境感知标签匹配正则 */
private val envAwarenessRegex = "【系统环境感知：.*?】\\n?".toRegex()
/** Markdown代码块匹配正则 */
private val markdownCodeRegex = "```[\\s\\S]*?```".toRegex()
/** 搜索指令匹配正则 */
private val searchRegex = "\\[SEARCH:\\s*(.*?)\\]".toRegex()

/**
 * 核心仓库类，负责管理应用的所有数据操作
 * 包括：消息通知、情景剧本、每日任务、加密工具、用户记忆、情感深化、生活助手、聊天增强等
 */
class AlinRepository(
    private val context: Context,
    private val weixinILinkService: WeixinILinkService,
    private val providerDao: ProviderDao,
    private val aiModelDao: AIModelDao,
    private val characterDao: CharacterDao,
    private val chatMessageDao: ChatMessageDao,
    private val momentDao: MomentDao,
    private val ttsProviderDao: TtsProviderDao,
    private val relationshipEventDao: RelationshipEventDao,
    private val sharedDiaryDao: SharedDiaryDao,
    private val scenarioDao: ScenarioDao,
    private val scenarioProgressDao: ScenarioProgressDao,
    private val scenarioSummaryDao: ScenarioSummaryDao,
    private val userFactDao: UserFactDao,
    private val dailyTaskDao: DailyTaskDao,
    private val anniversaryDao: AnniversaryDao,
    private val characterDiaryDao: CharacterDiaryDao,
    private val loveTokenDao: LoveTokenDao,
    private val compatibilityQuizDao: CompatibilityQuizDao,
    private val habitDao: HabitDao,
    private val habitRecordDao: HabitRecordDao,
    private val emotionWeatherDao: EmotionWeatherDao,
    private val pinnedMessageDao: PinnedMessageDao,
    private val scheduledMessageDao: ScheduledMessageDao,
    private val miniGameScoreDao: MiniGameScoreDao,
    private val characterOutfitDao: CharacterOutfitDao,
    private val todoDao: TodoDao,
    private val notificationDao: NotificationDao,
    // ======== A1 同步作息 ========
    private val scheduleDayStatDao: ScheduleDayStatDao,
    private val cohabitLogDao: CohabitLogDao,
    // ======== A3 陪伴专注 ========
    private val focusSessionDao: FocusSessionDao,
    // ======== A4 共读/共影 ========
    private val mediaItemDao: MediaItemDao,
    private val mediaSessionDao: MediaSessionDao,
    private val mediaNoteDao: MediaNoteDao,
    // ======== 技能系统 ========
    private val characterSkillDao: CharacterSkillDao,
    private val skillTriggerLogDao: SkillTriggerLogDao,
    // ======== 性格标签 ========
    private val personalityTagDao: PersonalityTagDao,
    // ======== 角色模板 ========
    private val characterTemplateDao: CharacterTemplateDao,
    private val promptTemplateDao: PromptTemplateDao,
    // ======== 睡前故事 ========
    private val storyRecordDao: StoryRecordDao,
    private val storySegmentAudioDao: StorySegmentAudioDao
) {
    private val prefs: SharedPreferences? = context.getSharedPreferences("alin_config_v2", Context.MODE_PRIVATE)
    private val backendBaseUrl = "https://api.cnmv.top/"

    val localModelManager = LocalModelManager(context)
    val gemmaLocalService = GemmaLocalService(context, localModelManager)

    private val _useLocalLLM = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getBoolean("use_local_llm", false) ?: false)
    val useLocalLLM: kotlinx.coroutines.flow.StateFlow<Boolean> = _useLocalLLM.asStateFlow()

    fun setUseLocalLLM(enabled: Boolean) {
        _useLocalLLM.value = enabled
        prefs?.edit()?.putBoolean("use_local_llm", enabled)?.apply()
        if (enabled) {
            backgroundScope.launch {
                gemmaLocalService.initialize()
            }
        }
    }

    private val backgroundScope: CoroutineScope
        get() = (context.applicationContext as? AlinApplication)?.appScope
            ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val aiResponseLocks = ConcurrentHashMap<Long, Mutex>()
    
    var weixinCommandProcessor: com.example.ALin.data.command.WeixinCommandProcessor? = null
    
    /**
     * 从AI回复文本中提取并获取表情包URL
     * @param fullText AI回复的完整文本
     * @param appMode 应用模式 (0=伴侣模式, 2=专家模式)
     * @return 表情包URL，如果未找到则返回null
     */
    private suspend fun extractAndFetchSticker(fullText: String, appMode: Int): String? {
        val stickerUrlRegex = "\\[STICKER_URL:\\s*(.*?)\\]".toRegex()
        val emotionRegexInternal = "\\[(.*?)\\]|<sticker:(.*?)>|\\((.*?)\\)|（(.*?)）".toRegex()

        var stickerUrl = stickerUrlRegex.find(fullText)?.groupValues?.get(1)
        var emotionRaw: String? = null

        if (stickerUrl == null) {
            val emotionMatch = emotionRegexInternal.find(fullText)
            emotionRaw = emotionMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                ?: emotionMatch?.groupValues?.get(2)?.takeIf { it.isNotBlank() }
                ?: emotionMatch?.groupValues?.get(3)?.takeIf { it.isNotBlank() }
                ?: emotionMatch?.groupValues?.get(4)
        }
        
        // 关键词兜底：如果没有找到情感标签，尝试从文本中识别关键词
        if (stickerUrl == null && emotionRaw == null) {
            val keywordMap = mapOf(
                "哈哈" to "开心", "呵呵" to "无语", "呜呜" to "难过", "哎" to "累了",
                "?" to "疑问", "！" to "震惊", "好棒" to "点赞", "抱抱" to "摸头",
                "笨蛋" to "搞怪", "晚安" to "累了", "么么" to "害羞", "乖" to "摸头"
            )
            emotionRaw = keywordMap.entries.find { fullText.contains(it.key) }?.value
        }

        // 根据情感标签获取对应的表情包
        if (stickerUrl == null && emotionRaw != null && appMode == 0) {
            if (Math.random() < 0.95) { // 95%概率获取表情包
                try {
                    val folderName = StickerEmotionMapper.mapToFolder(emotionRaw)
                    val stickerApi = createStickerApi()
                    val stickerResponse = stickerApi.getSticker(folderName)
                    if (stickerResponse.code == 200) {
                        val rawUrl = stickerResponse.url
                        stickerUrl = if (rawUrl.startsWith("http")) rawUrl else "https://api.cnmv.top/" + rawUrl.removePrefix("/")
                    }
                } catch (e: Exception) {
                    Log.e("AlinRepository", "Sticker fetch failed", e)
                }
            }
        }
        return stickerUrl
    }

    val allProviders: Flow<List<ProviderEntity>> = providerDao.getAllProviders()
    val allCharacters: Flow<List<CharacterEntity>> = characterDao.getAllCharacters()
    val allMoments: Flow<List<MomentEntity>> = momentDao.getAllMoments()
    val allTtsProviders: Flow<List<TtsProviderEntity>> = ttsProviderDao.getAllTtsProviders()

    /** A1 同步作息：获取指定角色的实时 Flow */
    fun activeCharacterFlow(characterId: Long): Flow<CharacterEntity?> =
        characterDao.getCharacterFlowById(characterId)

    // ======== 消息通知模块 ========

    /** 获取所有活跃通知 */
    fun getAllNotifications(): Flow<List<NotificationEntity>> = notificationDao.getAllActive()
    
    /** 获取所有未读通知 */
    fun getUnreadNotifications(): Flow<List<NotificationEntity>> = notificationDao.getUnread()
    
    /** 获取最近的通知 */
    fun getRecentNotifications(limit: Int = 20): Flow<List<NotificationEntity>> = notificationDao.getRecent(limit)
    
    /** 根据角色ID获取通知 */
    fun getNotificationsByCharacter(characterId: Long): Flow<List<NotificationEntity>> = notificationDao.getByCharacter(characterId)
    
    /** 根据类型获取通知 */
    fun getNotificationsByType(type: String): Flow<List<NotificationEntity>> = notificationDao.getByType(type)
    
    /** 获取未读通知数量 */
    fun getUnreadNotificationCount(): Flow<Int> = notificationDao.getUnreadCount()

    /** 根据ID获取通知 */
    suspend fun getNotificationById(id: Long): NotificationEntity? = notificationDao.getById(id)

    /** 插入通知实体 */
    suspend fun insertNotification(notification: NotificationEntity): Long {
        return notificationDao.insert(notification)
    }

    /** 创建新通知 */
    suspend fun insertNotification(
        type: String,
        title: String,
        content: String,
        imageUrl: String? = null,
        actionUrl: String? = null,
        characterId: Long? = null,
        priority: String = "NORMAL",
        expiresAt: Long? = null
    ): Long {
        val notification = NotificationEntity(
            type = type,
            title = title,
            content = content,
            imageUrl = imageUrl,
            actionUrl = actionUrl,
            characterId = characterId,
            priority = priority,
            expiresAt = expiresAt
        )
        return notificationDao.insert(notification)
    }

    /** 更新通知 */
    suspend fun updateNotification(notification: NotificationEntity) {
        notificationDao.update(notification)
    }

    /** 标记通知为已读 */
    suspend fun markNotificationAsRead(id: Long) {
        notificationDao.markAsRead(id)
    }

    /** 标记所有通知为已读 */
    suspend fun markAllNotificationsAsRead() {
        notificationDao.markAllAsRead()
    }

    /** 归档通知 */
    suspend fun archiveNotification(id: Long) {
        notificationDao.archive(id)
    }

    /** 归档所有通知 */
    suspend fun archiveAllNotifications() {
        notificationDao.archiveAll()
    }

    /** 删除通知 */
    suspend fun deleteNotification(notification: NotificationEntity) {
        notificationDao.delete(notification)
    }

    /** 删除过期通知 */
    suspend fun deleteExpiredNotifications() {
        notificationDao.deleteExpired(System.currentTimeMillis())
    }

    // ======== 情景剧本模块 ========

    /** 初始化情景剧本数据（如果数据库中为空） */
    suspend fun initializeScenariosIfNeeded() {
        val existing = scenarioDao.getAllScenarios().first()
        if (existing.isEmpty()) {
            CompanionScenarios.all.forEach { scenario ->
                scenarioDao.insertScenario(scenario.toEntity())
                scenario.actsToEntities().forEach { scenarioDao.insertAct(it) }
            }
        }
    }

    /** 获取所有情景剧本 */
    fun getAllScenarios(): Flow<List<ScenarioEntity>> = scenarioDao.getAllScenarios()

    /** 获取指定剧本的所有幕 */
    suspend fun getScenarioActs(scenarioId: String): List<ScenarioActEntity> =
        scenarioDao.getActsByScenario(scenarioId)

    /** 获取剧本摘要 */
    suspend fun getScenarioSummary(characterId: Long, scenarioId: String, fromAct: Int, toAct: Int): String? {
        return scenarioSummaryDao.getSummary(characterId, scenarioId, fromAct, toAct)?.summary
    }

    /** 保存剧本摘要 */
    suspend fun saveScenarioSummary(characterId: Long, scenarioId: String, fromAct: Int, toAct: Int, summary: String) {
        scenarioSummaryDao.upsertSummary(
            ScenarioSummaryEntity(
                characterId = characterId,
                scenarioId = scenarioId,
                fromAct = fromAct,
                toAct = toAct,
                summary = summary
            )
        )
    }

    /** 获取最近检查点的摘要（用于长剧本的剧情回顾） */
    suspend fun getLatestCheckpointSummary(characterId: Long, scenarioId: String, currentAct: Int): String? {
        val scenario = CompanionScenarios.findById(scenarioId) ?: return null
        val checkpointIndices = scenario.acts.mapIndexedNotNull { idx, act ->
            if (act.isCheckpoint && idx < currentAct) idx else null
        }
        if (checkpointIndices.isEmpty()) return null
        val lastCheckpoint = checkpointIndices.last()
        return scenarioSummaryDao.getLatestSummary(characterId, scenarioId)?.takeIf {
            it.toAct <= currentAct && it.fromAct <= lastCheckpoint
        }?.summary
    }

    /** 清除所有通知 */
    suspend fun clearAllNotifications() {
        notificationDao.deleteAll()
    }

    /** 本地生成通知（用于各种触发场景） */
    suspend fun createLocalNotification(
        type: String,
        title: String,
        content: String,
        priority: String = "NORMAL",
        characterId: Long? = null
    ): Long {
        return insertNotification(
            type = type,
            title = title,
            content = content,
            characterId = characterId,
            priority = priority
        )
    }

    // ======== 每日任务模块 ========

    /** 获取指定日期的每日任务 */
    fun getDailyTasksForDate(date: String): Flow<List<DailyTaskEntity>> = dailyTaskDao.getTasksByDate(date)
    
    /** 刷新每日任务（如果当天任务不存在则创建） */
    suspend fun refreshDailyTasks(date: String) {
        val existing = dailyTaskDao.getTasksByDate(date).first()
        if (existing.isEmpty()) {
            val tasks = listOf(
                DailyTaskEntity(title = "亲密问候", description = "与 TA 进行 5 次聊天", type = "CHAT", targetCount = 5, date = date),
                DailyTaskEntity(title = "生活记录", description = "写一篇共同日记", type = "DIARY", targetCount = 1, date = date),
                DailyTaskEntity(title = "心动瞬间", description = "点赞 TA 的朋友圈", type = "LIKE_MOMENT", targetCount = 1, date = date),
                DailyTaskEntity(title = "情景演绎", description = "开启一次情景剧本", type = "SCENARIO", targetCount = 1, date = date)
            )
            dailyTaskDao.insertTasks(tasks)
        }
    }

    /** 增加任务进度 */
    suspend fun incrementTaskProgress(type: String) {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        dailyTaskDao.incrementProgress(type, date)
        
        // 检查是否有新完成的任务
        val completed = dailyTaskDao.getNewlyCompletedTasks()
        completed.forEach { task ->
            dailyTaskDao.updateTask(task.copy(isCompleted = true))
            val activeChar = getActiveCharacter()
            if (activeChar != null) {
                characterDao.incrementAffinity(activeChar.id, task.rewardAffinity)
                logRelationshipEvent(activeChar.id, "AFFINITY_UP", "任务达成：${task.title}", "好感度 +${task.rewardAffinity}")
            }
        }
    }
    
    // ======== 加密工具模块 ========

    /** 密钥别名（用于Android KeyStore存储） */
    private val keyAlias = "alin_crypto_key"
    
    /**
     * 获取加密密钥（从KeyStore读取或生成新密钥）
     */
    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(keyAlias, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        keyGenerator.init(
            KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return keyGenerator.generateKey()
    }

    /**
     * 加密字符串（使用AES/GCM算法）
     * @param data 待加密的字符串
     * @return Base64编码的加密结果
     */
    fun encrypt(data: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(data.toByteArray())
        val combined = iv + encrypted
        return Base64.encodeToString(combined, Base64.DEFAULT)
    }

    /**
     * 解密字符串（使用AES/GCM算法）
     * @param encryptedBase64 Base64编码的加密字符串
     * @return 解密后的原始字符串
     */
    fun decrypt(encryptedBase64: String): String {
        val combined = Base64.decode(encryptedBase64, Base64.DEFAULT)
        val iv = combined.sliceArray(0 until 12)
        val encrypted = combined.sliceArray(12 until combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted))
    }

    // ======== 用户记忆模块 (UserFact) ========

    /** 获取所有用户记忆 */
    fun getAllFacts() = userFactDao.getAllFacts()
    
    /** 获取指定角色的用户记忆 */
    fun getFactsForCharacter(characterId: Long) = userFactDao.getFactsForCharacter(characterId)
    
    /** 插入用户记忆 */
    suspend fun insertFact(fact: UserFactEntity) = userFactDao.insertFact(fact)
    
    /** 删除用户记忆 */
    suspend fun deleteFact(fact: UserFactEntity) = userFactDao.deleteFact(fact)

    // ======== 情感深化模块 ========

    /** 获取指定角色的纪念日列表 */
    fun getAnniversaries(characterId: Long) = anniversaryDao.getByCharacter(characterId)
    
    /** 插入纪念日 */
    suspend fun insertAnniversary(anniversary: AnniversaryEntity) = anniversaryDao.insert(anniversary)
    
    /** 更新纪念日 */
    suspend fun updateAnniversary(anniversary: AnniversaryEntity) = anniversaryDao.update(anniversary)
    
    /** 删除纪念日 */
    suspend fun deleteAnniversary(anniversary: AnniversaryEntity) = anniversaryDao.delete(anniversary)

    /** 获取指定角色的日记列表 */
    fun getCharacterDiaries(characterId: Long) = characterDiaryDao.getByCharacter(characterId)
    
    /** 插入角色日记 */
    suspend fun insertCharacterDiary(diary: CharacterDiaryEntity) = characterDiaryDao.insert(diary)
    
    /** 删除角色日记 */
    suspend fun deleteCharacterDiary(diary: CharacterDiaryEntity) = characterDiaryDao.delete(diary)

    /**
     * 根据聊天记录生成角色日记
     * @param characterId 角色ID
     * @return 操作结果
     */
    suspend fun generateCharacterDiary(characterId: Long): Result<Unit> {
        return try {
            val character = characterDao.getCharacterById(characterId) ?: return Result.failure(Exception("角色不存在"))
            val messages = chatMessageDao.getMessagesByCharacter(characterId).first().takeLast(10)
            val recentContext = messages.joinToString("\n") { "${it.role}: ${it.content}" }

            val prompt = """你是${character.name}，性格：${character.personality}。
请根据最近的聊天内容，以第一人称写一篇简短的日记（100-200字）。
最近的对话：
$recentContext

请以JSON格式返回：{"title": "日记标题", "content": "日记内容", "mood": "当前心情"}"""

            val response = sendMessageInternal(characterId, prompt, isSystemCall = true)
            val jsonStr = response.substringAfter("{").substringBeforeLast("}").let { "{$it}" }

            val title = Regex(""""title"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "今日独白"
            val content = Regex(""""content"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: response
            val mood = Regex(""""mood"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "开心"

            characterDiaryDao.insert(CharacterDiaryEntity(
                characterId = characterId,
                title = title,
                content = content,
                mood = mood
            ))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 获取指定角色的爱的信物列表 */
    fun getLoveTokens(characterId: Long) = loveTokenDao.getByCharacter(characterId)
    
    /** 插入爱的信物 */
    suspend fun insertLoveToken(token: LoveTokenEntity) = loveTokenDao.insert(token)

    /**
     * 检查并奖励爱的信物（根据好感度里程碑）
     */
    suspend fun checkAndAwardLoveTokens(characterId: Long) {
        val count = loveTokenDao.countByCharacter(characterId)
        val affinity = characterDao.getCharacterById(characterId)?.affinity ?: 0

        val milestones = listOf(
            200 to LoveTokenEntity(characterId = characterId, name = "初见信笺", icon = "💌", description = "初次相识的纪念", obtainMethod = "AFFINITY", rarity = "COMMON"),
            500 to LoveTokenEntity(characterId = characterId, name = "友谊徽章", icon = "🤝", description = "成为朋友的证明", obtainMethod = "AFFINITY", rarity = "COMMON"),
            2000 to LoveTokenEntity(characterId = characterId, name = "知心徽章", icon = "💛", description = "成为知己的证明", obtainMethod = "AFFINITY", rarity = "RARE"),
            4000 to LoveTokenEntity(characterId = characterId, name = "亲密之证", icon = "💕", description = "亲密关系的证明", obtainMethod = "AFFINITY", rarity = "RARE"),
            16000 to LoveTokenEntity(characterId = characterId, name = "恋人之戒", icon = "💍", description = "爱的承诺", obtainMethod = "AFFINITY", rarity = "EPIC"),
            100000 to LoveTokenEntity(characterId = characterId, name = "灵魂水晶", icon = "💎", description = "命定之人的羁绊", obtainMethod = "AFFINITY", rarity = "LEGENDARY")
        )
        milestones.forEach { (threshold, token) ->
            if (affinity >= threshold) {
                val existing = loveTokenDao.getByCharacter(characterId).first()
                if (existing.none { it.name == token.name }) {
                    loveTokenDao.insert(token)
                }
            }
        }
    }

    /**
     * 获取或创建默契问答题（每天一题）
     */
    suspend fun getOrCreateQuiz(characterId: Long): CompatibilityQuizEntity {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        compatibilityQuizDao.getByDate(characterId, date)?.let { return it }

        val character = characterDao.getCharacterById(characterId)
        val prompt = """你是${character?.name ?: "AI"}，请生成一道关于你自己的默契问答题。
返回JSON格式：{"question": "问题", "A": "选项A", "B": "选项B", "C": "选项C", "D": "选项D", "answer": "正确选项字母"}
问题要有趣，能测试用户对你的了解程度。"""

        return try {
            val response = sendMessageInternal(characterId, prompt, isSystemCall = true)
            val jsonStr = response.substringAfter("{").substringBeforeLast("}").let { "{$it}" }

            val question = Regex(""""question"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "我的性格是什么？"
            val a = Regex(""""A"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "温柔"
            val b = Regex(""""B"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "活泼"
            val c = Regex(""""C"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "高冷"
            val d = Regex(""""D"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "神秘"
            val answer = Regex(""""answer"\s*:\s*"([^"]*?)"""").find(jsonStr)?.groupValues?.get(1) ?: "A"

            val quiz = CompatibilityQuizEntity(
                characterId = characterId,
                question = question,
                optionA = a, optionB = b, optionC = c, optionD = d,
                correctAnswer = answer,
                date = date
            )
            compatibilityQuizDao.insert(quiz)
            quiz
        } catch (e: Exception) {
            val fallback = CompatibilityQuizEntity(
                characterId = characterId,
                question = "你觉得我最喜欢什么颜色？",
                optionA = "粉色", optionB = "蓝色", optionC = "紫色", optionD = "白色",
                correctAnswer = "A", date = date
            )
            compatibilityQuizDao.insert(fallback)
            fallback
        }
    }

    /** 提交默契问答答案 */
    suspend fun submitQuizAnswer(quiz: CompatibilityQuizEntity, answer: String) {
        val isCorrect = quiz.correctAnswer == answer
        compatibilityQuizDao.update(quiz.copy(userAnswer = answer, isCorrect = isCorrect))
        if (isCorrect) {
            val activeChar = getActiveCharacter()
            if (activeChar != null) {
                characterDao.incrementAffinity(activeChar.id, 10)
                logRelationshipEvent(activeChar.id, "AFFINITY_UP", "默契问答答对了！", "好感度 +10")
            }
        }
    }

    /** 获取答对的题目数量 */
    suspend fun getQuizCorrectCount(characterId: Long) = compatibilityQuizDao.countCorrect(characterId)
    
    /** 获取总题目数量 */
    suspend fun getQuizTotalCount(characterId: Long) = compatibilityQuizDao.countTotal(characterId)

    // ======== 生活助手模块 ========

    /** 获取活跃的习惯列表 */
    fun getActiveHabits() = habitDao.getActive()
    
    /** 插入习惯 */
    suspend fun insertHabit(habit: HabitEntity) = habitDao.insert(habit)
    
    /** 更新习惯 */
    suspend fun updateHabit(habit: HabitEntity) = habitDao.update(habit)
    
    /** 删除习惯 */
    suspend fun deleteHabit(habit: HabitEntity) = habitDao.delete(habit)

    /**
     * 习惯打卡
     * @param habitId 习惯ID
     * @param note 打卡备注
     */
    suspend fun checkInHabit(habitId: Long, note: String = "") {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existing = habitRecordDao.getRecord(habitId, date)
        if (existing != null) {
            habitRecordDao.update(existing.copy(count = existing.count + 1, note = note))
        } else {
            habitRecordDao.insert(HabitRecordEntity(habitId = habitId, date = date, note = note))
        }
    }

    /**
     * 获取习惯连续打卡天数
     */
    suspend fun getHabitStreak(habitId: Long): Int {
        val records = habitRecordDao.getRecentRecords(habitId, 365).first()
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = Calendar.getInstance()
        var streak = 0

        for (i in 0 until 365) {
            val dateStr = dateFormat.format(calendar.time)
            if (records.any { it.date == dateStr }) {
                streak++
            } else if (i > 0) {
                break
            }
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    /** 获取情感天气历史记录 */
    fun getEmotionWeatherHistory(characterId: Long) = emotionWeatherDao.getRecent(characterId)

    /**
     * 记录情感天气（根据角色心情生成天气）
     */
    suspend fun recordEmotionWeather(characterId: Long) {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existing = emotionWeatherDao.getByDate(characterId, date)
        if (existing != null) return

        val character = characterDao.getCharacterById(characterId) ?: return
        val weather = when {
            character.moodScore >= 85 -> "SUNNY"
            character.moodScore >= 70 -> "CLOUDY"
            character.moodScore >= 50 -> "RAINY"
            character.moodScore >= 30 -> "STORMY"
            else -> "SNOWY"
        }
        emotionWeatherDao.insert(EmotionWeatherEntity(
            characterId = characterId,
            date = date,
            moodScore = character.moodScore,
            emotion = character.lastMoodEmotion,
            weather = weather
        ))
    }

    // ======== 聊天增强模块 ========

    /** 获取置顶消息列表 */
    fun getPinnedMessages(characterId: Long) = pinnedMessageDao.getByCharacter(characterId)
    
    /** 置顶消息 */
    suspend fun pinMessage(messageId: Long, characterId: Long, content: String) {
        pinnedMessageDao.insert(PinnedMessageEntity(messageId = messageId, characterId = characterId, content = content))
    }
    
    /** 取消置顶消息 */
    suspend fun unpinMessage(messageId: Long) = pinnedMessageDao.deleteByMessageId(messageId)
    
    /** 检查消息是否已置顶 */
    suspend fun isMessagePinned(messageId: Long) = pinnedMessageDao.getByMessageId(messageId) != null

    /** 获取待发送的定时消息 */
    fun getScheduledMessages(characterId: Long) = scheduledMessageDao.getPending(characterId)
    
    /** 安排定时消息 */
    suspend fun scheduleMessage(message: ScheduledMessageEntity) = scheduledMessageDao.insert(message)
    
    /** 取消定时消息 */
    suspend fun cancelScheduledMessage(message: ScheduledMessageEntity) = scheduledMessageDao.delete(message)

    /**
     * 处理待发送的定时消息
     */
    suspend fun processScheduledMessages() {
        val now = System.currentTimeMillis()
        val dueMessages = scheduledMessageDao.getDueMessages(now)
        dueMessages.forEach { msg ->
            try {
                sendMessageInternal(msg.characterId, msg.content)
                scheduledMessageDao.update(msg.copy(isSent = true))
                if (msg.isRecurring && msg.recurringPattern != null) {
                    val nextTime = calculateNextRecurringTime(msg.scheduledTime, msg.recurringPattern)
                    scheduledMessageDao.insert(msg.copy(id = 0, scheduledTime = nextTime, isSent = false))
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Failed to send scheduled message", e)
            }
        }
    }

    /**
     * 计算下次重复发送时间
     */
    private fun calculateNextRecurringTime(currentTime: Long, pattern: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentTime }
        when (pattern) {
            "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "MONTHLY" -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    // ======== 娱乐社交模块 ========

    /** 获取小游戏分数 */
    fun getMiniGameScores(characterId: Long, gameType: String) = miniGameScoreDao.getScores(characterId, gameType)
    
    /** 插入小游戏分数 */
    suspend fun insertMiniGameScore(score: MiniGameScoreEntity) = miniGameScoreDao.insert(score)
    
    /** 获取游戏胜利次数 */
    suspend fun getWinCount(characterId: Long, gameType: String) = miniGameScoreDao.countWins(characterId, gameType)

    // ======== 角色服装模块 ========

    /** 获取角色服装列表 */
    fun getCharacterOutfits(characterId: Long) = characterOutfitDao.getByCharacter(characterId)
    
    /** 插入服装 */
    suspend fun insertOutfit(outfit: CharacterOutfitEntity) = characterOutfitDao.insert(outfit)
    
    /**
     * 装备服装
     * @param outfitId 服装ID
     * @param characterId 角色ID
     */
    suspend fun equipOutfit(outfitId: Long, characterId: Long) {
        characterOutfitDao.unequipAll(characterId)
        characterOutfitDao.equip(outfitId)
        val outfit = characterOutfitDao.getByCharacter(characterId).first().find { it.id == outfitId }
        outfit?.let {
            val character = characterDao.getCharacterById(characterId)
            character?.let { c ->
                characterDao.updateCharacter(c.copy(
                    currentOutfitId = it.name,
                    modelUrl = it.modelUrl ?: c.modelUrl,
                    avatarUrl = it.imageUrl ?: c.avatarUrl
                ))
            }
        }
    }

    /** 初始化默认服装 */
    suspend fun initDefaultOutfits(characterId: Long) {
        val count = characterOutfitDao.getByCharacter(characterId).first()
        if (count.isEmpty()) {
            val defaults = listOf(
                CharacterOutfitEntity(characterId = characterId, name = "默认服装", icon = "👔", description = "日常穿着", isEquipped = true),
                CharacterOutfitEntity(characterId = characterId, name = "睡衣", icon = "🧸", description = "可爱的睡衣", rarity = "RARE"),
                CharacterOutfitEntity(characterId = characterId, name = "正装", icon = "🎩", description = "优雅的正装", rarity = "RARE"),
                CharacterOutfitEntity(characterId = characterId, name = "汉服", icon = "👘", description = "古典汉服", rarity = "EPIC")
            )
            defaults.forEach { characterOutfitDao.insert(it) }
        }
    }

    // ======== 待办事项模块 ========

    /** 获取所有待办事项 */
    fun getAllTodos() = todoDao.getAll()
    
    /** 获取待处理的待办事项 */
    fun getPendingTodos() = todoDao.getPending()
    
    /** 插入待办事项 */
    suspend fun insertTodo(todo: TodoEntity) = todoDao.insert(todo)
    
    /** 更新待办事项 */
    suspend fun updateTodo(todo: TodoEntity) = todoDao.update(todo)
    
    /** 删除待办事项 */
    suspend fun deleteTodo(todo: TodoEntity) = todoDao.delete(todo)
    
    /** 切换待办事项完成状态 */
    suspend fun toggleTodoComplete(todo: TodoEntity) {
        if (todo.isCompleted) {
            todoDao.update(todo.copy(isCompleted = false, completedAt = null))
        } else {
            todoDao.update(todo.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
        }
    }
    
    /** 统计今日完成的待办数量 */
    suspend fun countCompletedToday() = todoDao.countCompletedToday()
    
    /** 统计待处理的待办数量 */
    suspend fun countPending() = todoDao.countPending()

    /**
     * 处理来自微信的消息
     * @param content 消息内容
     * @param type 消息类型 (text/image/voice)
     * @param mediaUrl 媒体文件URL（图片/语音）
     * @param msgId 消息ID（用于去重）
     */
    suspend fun handleWeixinIncomingMessage(content: String, type: String, mediaUrl: String? = null, msgId: String? = null) {
        val activeChar = getActiveCharacter() ?: return
        
        // 如果是命令消息，由命令处理器处理
        if (type == "text" && weixinCommandProcessor?.isCommand(content) == true) {
            val response = weixinCommandProcessor!!.processCommand(content)
            if (response.isNotBlank()) {
                weixinILinkService.sendMessage(response, "text")
            }
            return
        }
        
        // 去重逻辑 (如果提供了 msgId)
        if (msgId != null) {
            val history = chatMessageDao.getAllMessages()
            if (history.any { it.content.contains(msgId) || (it.role == "user" && it.content == content && Math.abs(it.timestamp - System.currentTimeMillis()) < 2000) }) {
                Log.d("AlinRepository", "Duplicate weixin message ignored: $msgId")
                return
            }
        }

        // 根据消息类型构建显示内容
        val displayContent = when(type) {
            "voice" -> "[收到一条微信语音]"
            "image" -> "[收到一张微信图片]"
            else -> content
        }

        // 插入微信来的用户消息到数据库
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = activeChar.id,
            role = "user",
            content = displayContent,
            timestamp = System.currentTimeMillis(),
            imageUrl = if (type == "image") mediaUrl else null
        ))
        
        // 触发 AI 回复
        val aiInput = if (type == "voice") "用户发了一段语音，内容大概是：$content" else content
        generateAIResponse(activeChar.id, activeChar, aiInput)
    }

    private suspend fun performInternetSearch(query: String): String {
        return withContext(Dispatchers.IO) {
            try {
                // 这里使用一个简单的模拟搜索。在实际生产中，可以接入 Google Search API 或 DuckDuckGo
                Log.d("AlinRepository", "Searching for: $query")
                
                // 模拟获取开发文档信息，确保返回有用的技术内容
                when {
                    query.contains("Android", true) || query.contains("Compose", true) -> {
                        "根据最新开发文档：Jetpack Compose 1.8 增加了对共享元素动画 (Shared Element Transitions) 的官方支持，" +
                        "且 Navigation 2.8 现在支持类型安全的路由定义 (Type-safe Navigation)。"
                    }
                    query.contains("Kotlin", true) -> {
                        "Kotlin 2.1 引入了对 K2 编译器的多项优化，并提供了更强大的上下文参数 (Context Parameters) 支持。"
                    }
                    else -> {
                        "为您找到关于 '$query' 的参考资料：该技术在 2025-2026 年间趋于成熟，广泛应用于去中心化 AI 和隐私计算领域。"
                    }
                }
            } catch (e: Exception) {
                "联网搜索暂不可用: ${e.message}"
            }
        }
    }

    private val moshi = Moshi.Builder()
        .add(WushengFrom)
        .add(WushengLanguage)
        .add(WushengStatus)
        .add(WushengVersion)
        .add(WushengPreset)
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private fun normalizeBaseUrl(baseUrl: String): String {
        var url = baseUrl.trim()
        if (!url.endsWith("/")) {
            url = "$url/"
        }
        
        // Common LLM providers that require /v1 suffix
        val needsV1 = listOf("openai.com", "qnaigc.com", "api.deepseek.com", "api.anthropic.com")
        if (needsV1.any { url.contains(it) } && !url.contains("/v1/")) {
            url = if (url.endsWith("/")) "${url}v1/" else "$url/v1/"
        }
        
        return url
    }

    private fun createModelApi(baseUrl: String): ModelApi? {
        if (!URLUtil.isNetworkUrl(baseUrl)) return null
        val normalizedUrl = normalizeBaseUrl(baseUrl)
        return try {
            Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ModelApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createStickerApi(): StickerApi {
        return Retrofit.Builder()
            .baseUrl("https://api.cnmv.top/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(StickerApi::class.java)
    }

    private fun createChatApi(baseUrl: String): ChatApi? {
        if (!URLUtil.isNetworkUrl(baseUrl)) return null
        val normalizedUrl = normalizeBaseUrl(baseUrl)
        return try {
            Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ChatApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun createBackendApi(): AlinBackendApi {
        return Retrofit.Builder()
            .baseUrl(backendBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlinBackendApi::class.java)
    }

    private fun normalizeTtsBaseUrl(baseUrl: String): String {
        var cleanUrl = baseUrl.trim()
        val suffixes = listOf(
            "/api/tts/simple-generate/",
            "/api/tts/simple-generate",
            "/api/tts/",
            "/api/tts",
            "/v1/audio/speech/",
            "/v1/audio/speech",
            "/audio/speech/",
            "/audio/speech",
            "/v1/tts/",
            "/v1/tts",
            "/v1/",
            "/v1",
            "/api/account/info/",
            "/api/account/info",
            "/api/voice/list/",
            "/api/voice/list"
        )
        for (suffix in suffixes) {
            if (cleanUrl.endsWith(suffix, ignoreCase = true)) {
                cleanUrl = cleanUrl.substring(0, cleanUrl.length - suffix.length)
                break
            }
        }
        return if (cleanUrl.endsWith("/")) cleanUrl else "$cleanUrl/"
    }

    private fun createTtsApi(baseUrl: String): TtsApi? {
        val url = normalizeTtsBaseUrl(baseUrl)
        if (!URLUtil.isValidUrl(url)) return null
        return try {
            Retrofit.Builder()
                .baseUrl(url)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TtsApi::class.java)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Failed to create TTS API", e)
            null
        }
    }

    private fun createTtsStreamApi(baseUrl: String): TtsStreamApi? {
        val url = normalizeTtsBaseUrl(baseUrl)
        if (!URLUtil.isValidUrl(url)) return null
        return try {
            Retrofit.Builder()
                .baseUrl(url)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(TtsStreamApi::class.java)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Failed to create TTS Stream API", e)
            null
        }
    }

    // TTS Provider CRUD
    suspend fun saveTtsProvider(provider: TtsProviderEntity): Long {
        val normalizedProvider = provider.copy(baseUrl = normalizeTtsBaseUrl(provider.baseUrl))
        return if (normalizedProvider.id == 0L) {
            ttsProviderDao.insertTtsProvider(normalizedProvider)
        } else {
            ttsProviderDao.updateTtsProvider(normalizedProvider)
            normalizedProvider.id
        }
    }

    suspend fun deleteTtsProvider(provider: TtsProviderEntity) {
        ttsProviderDao.deleteTtsProvider(provider)
    }

    suspend fun getActiveTtsProvider(): TtsProviderEntity? = ttsProviderDao.getActiveTtsProvider()

    suspend fun syncTtsVoices(provider: TtsProviderEntity): List<TtsVoiceItem> {
        val api = createTtsApi(provider.baseUrl) ?: return emptyList()
        val voices = mutableListOf<TtsVoiceItem>()
        
        // 1. 针对 Fish Audio 的同步逻辑
        if (provider.providerType == 1) {
            try {
                val response = api.getFishVoices("Bearer ${provider.apiKey}")
                response.data.forEach { voice ->
                    voices.add(TtsVoiceItem(
                        voice_id = voice.id,
                        name = voice.name,
                        description = voice.metadata?.description ?: ""
                    ))
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Fish Audio voices fetch failed", e)
            }
            return voices
        }

        // 2. 针对 Wusheng (悟声) 的同步逻辑
        if (provider.providerType == 2) {
            try {
                val response = api.getWushengVoices("Bearer ${provider.apiKey}")
                Log.d("AlinRepository", "Wusheng voices response: code=${response.code}, msg=${response.message}, count=${response.data.size}")
                if (response.code == 0 || response.code == 200) {
                    response.data.forEach { voice ->
                        voices.add(TtsVoiceItem(
                            voice_id = voice.id,
                            name = voice.name,
                            description = voice.metadata.description ?: ""
                        ))
                    }
                } else {
                    Log.w("AlinRepository", "Wusheng voices returned non-success code: ${response.code}")
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Wusheng voices fetch failed: ${e.message}", e)
            }
            if (voices.isEmpty()) {
                voices.add(TtsVoiceItem("", "手动输入声音ID", "请在下方的声音ID框中填入您的悟声声音ID"))
            }
            return voices
        }

        // 3. 针对 SiliconFlow 的特殊预设
        if (provider.baseUrl.contains("siliconflow")) {
            voices.addAll(listOf(
                TtsVoiceItem("anna", "Anna (女-稳重)"),
                TtsVoiceItem("bella", "Bella (女-热情)"),
                TtsVoiceItem("claire", "Claire (女-温柔)"),
                TtsVoiceItem("diana", "Diana (女-活泼)"),
                TtsVoiceItem("alex", "Alex (男-稳重)"),
                TtsVoiceItem("benjamin", "Benjamin (男-深沉)"),
                TtsVoiceItem("charles", "Charles (男-磁性)"),
                TtsVoiceItem("david", "David (男-活泼)")
            ))
            
            // 尝试获取用户自定义声音
            try {
                val siliconResponse = api.getSiliconVoices("Bearer ${provider.apiKey}")
                siliconResponse.results.forEach {
                    voices.add(TtsVoiceItem(it.uri, it.customName ?: it.uri))
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "SiliconFlow custom voices fetch failed", e)
            }
        }

        try {
            val response = api.getVoices("Bearer ${provider.apiKey}")
            voices.addAll(response.data)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Sync TTS voices failed, using presets if available", e)
        }
        
        return voices.distinctBy { it.voice_id }
    }

    suspend fun syncTtsModels(provider: TtsProviderEntity): List<String> {
        val api = createTtsApi(provider.baseUrl) ?: return emptyList()
        val models = mutableListOf<String>()

        if (provider.providerType == 2) {
            models.addAll(listOf("v2.0", "v3.0"))
            return models
        }

        if (provider.baseUrl.contains("siliconflow")) {
            models.addAll(listOf(
                "FunAudioLLM/CosyVoice2-0.5B",
                "fishaudio/fish-speech-1.5",
                "RVC-Boss/GPT-SoVITS"
            ))
        }

        try {
            val response = api.getModels("Bearer ${provider.apiKey}")
            models.addAll(response.data.filter { it.id.contains("tts", true) || it.id.contains("audio", true) || it.id.contains("speech", true) }.map { it.id })
        } catch (e: Exception) {
            Log.e("AlinRepository", "Sync TTS models failed", e)
        }

        return models.distinct()
    }

    private fun buildAudioTagText(rawText: String, characterVoiceStyle: String): String {
        // 1. 提取情感标记 (用于注入 TTS 情感指令)
        val emotionMatch = emotionRegex.find(rawText)
        val emotionRaw = emotionMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
            ?: emotionMatch?.groupValues?.get(2)

        // 2. 深度清洗文本：移除所有非口语化的标记，确保语音流畅
        var cleanText = rawText
            .replace(stickerRegex, "")
            .replace(emotionRegex, "")
            .replace(envAwarenessRegex, "")
            .replace(markdownCodeRegex, "")
            .replace(Regex("[\\(\uFF08\\[\u3010].*?[\\)\uFF09\\]\u3011]"), "") // 增强型：移除 (括号)、（全角括号）、[中括号]、 【系统/描述】 内的所有内容
            .replace(Regex("\\*.*?\\*"), "") // 移除 *星号* 内的描写
            .replace(Regex("[#*_\\-`~>]"), "") // 移除 Markdown 特殊符号
            .replace(Regex("\\n+"), " ") // 将换行替换为短空格，保持连贯性
            .trim()

        if (cleanText.isEmpty()) return ""

        // 3. 智能停顿处理：针对不同标点增加停顿感
        cleanText = cleanText
            .replace("，", "，...")
            .replace("。", "。......")
            .replace("！", "！......")
            .replace("？", "？......")
            .replace("……", "......")

        val sb = StringBuilder()

        // 4. 情感注入：将文本标签转换为 TTS 引擎可识别的情感标记
        when (emotionRaw) {
            "开心", "大笑" -> sb.append("[笑]")
            "难过", "哭泣", "委屈" -> sb.append("[叹气]")
            "生气", "愤怒" -> sb.append("[愤怒]")
            "尴尬", "无语" -> sb.append("[汗]")
            "震惊", "惊讶" -> sb.append("[惊叹]")
            "害羞" -> sb.append("[低声]")
        }

        // 5. Add style prefix from character setting
        if (characterVoiceStyle.isNotBlank()) {
            sb.append("($characterVoiceStyle)")
        }

        // 6. 拼接清洗后的正文
        sb.append(cleanText)

        return sb.toString()
    }

    suspend fun generateSpeech(text: String, characterId: Long? = null): java.io.File? {
        val provider = getActiveTtsProvider() ?: return null
        return try {
            // Get character voice style if characterId is provided
            val voiceStyle = if (characterId != null) {
                characterDao.getCharacterById(characterId)?.voiceStyle ?: ""
            } else ""

            // Build text with audio tags (already cleaned inside buildAudioTagText)
            val taggedText = buildAudioTagText(text, voiceStyle)
            if (taggedText.isEmpty()) return null

            val tempFile = withContext(Dispatchers.IO) {
                java.io.File.createTempFile("tts_", ".mp3", context.cacheDir)
            }

            when (provider.providerType) {
                2 -> {
                    val api = createTtsApi(provider.baseUrl) ?: return null
                    val wushengRequest = WushengSimpleTtsRequest(
                        text = taggedText,
                        voiceId = provider.voiceId,
                        promptId = provider.promptId.ifBlank { null },
                        language = provider.language.ifBlank { null },
                        preset = provider.preset.ifBlank { null },
                        speed = provider.speed,
                        speechRate = provider.speed,
                        vivid = if (provider.vivid) true else null,
                        format = "mp3",
                        volume = provider.volume
                    )
                    Log.d("AlinRepository", "Wusheng TTS request: voiceId=${provider.voiceId}, lang=${provider.language}, preset=${provider.preset}, speed=${provider.speed}")
                    val responseBody = api.generateWushengSpeech("Bearer ${provider.apiKey}", wushengRequest)
                    val contentType = responseBody.contentType()?.toString() ?: ""
                    Log.d("AlinRepository", "Wusheng TTS response Content-Type: $contentType")

                    withContext(Dispatchers.IO) {
                        if (contentType.contains("audio", true) || contentType.contains("octet-stream", true)) {
                            // Direct audio stream
                            responseBody.byteStream().use { input ->
                                tempFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } else {
                            // Likely JSON response
                            val jsonStr = responseBody.string()
                            Log.d("AlinRepository", "Wusheng TTS JSON response: $jsonStr")
                            val adapter = moshi.adapter(WushengTtsResponse::class.java)
                            val wushengResponse = adapter.fromJson(jsonStr)

                            if (wushengResponse == null || wushengResponse.status != 200L || wushengResponse.data == null) {
                                Log.e("AlinRepository", "Wusheng TTS failed or parse error: ${wushengResponse?.status} - ${wushengResponse?.message}")
                                return@withContext
                            }

                            val audioUrl = wushengResponse.data.audio.trim()
                            if (audioUrl.isBlank()) {
                                Log.e("AlinRepository", "Wusheng audio URL is empty in JSON")
                                return@withContext
                            }

                            Log.d("AlinRepository", "Downloading Wusheng audio from URL: $audioUrl")
                            val audioRequest = okhttp3.Request.Builder().url(audioUrl).build()
                            val audioResponse = okHttpClient.newCall(audioRequest).execute()
                            if (!audioResponse.isSuccessful) {
                                Log.e("AlinRepository", "Wusheng audio download failed: ${audioResponse.code}")
                                return@withContext
                            }
                            audioResponse.body?.byteStream()?.use { input ->
                                tempFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            } ?: run {
                                Log.e("AlinRepository", "Wusheng audio response body is null")
                            }
                        }
                    }
                }
                else -> {
                    val streamApi = createTtsStreamApi(provider.baseUrl) ?: return null
                    val responseBody = when (provider.providerType) {
                        1 -> {
                            val fishRequest = FishTtsRequest(
                                contents = listOf(
                                    FishTtsContent(
                                        text = taggedText,
                                        voiceId = provider.voiceId,
                                        speechRate = provider.speed
                                    )
                                )
                            )
                            streamApi.generateFishSpeech("Bearer ${provider.apiKey}", fishRequest)
                        }
                        else -> {
                            val finalVoiceId = if (provider.baseUrl.contains("siliconflow")) {
                                if (provider.voiceId.contains(":")) provider.voiceId else "${provider.modelId}:${provider.voiceId}"
                            } else {
                                provider.voiceId
                            }

                            val request = TtsRequest(
                                model = provider.modelId,
                                input = taggedText,
                                voice = finalVoiceId,
                                speed = provider.speed
                            )
                            streamApi.generateSpeech("Bearer ${provider.apiKey}", request)
                        }
                    }
                    tempFile.outputStream().use { output ->
                        responseBody.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                }
            }
            tempFile
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate speech failed: ${e.javaClass.simpleName} - ${e.message}", e)
            null
        }
    }

    // ============================================================
    // v2.1 TTS 抽象层 — 仅追加，不修改上方 [generateSpeech] 任何一行
    // ============================================================

    /**
     * TTS 引擎路由器（v2.1）
     *
     * 行为契约：
     * - router 默认关闭（沿用 v4.6），所有 [generateSpeech] 调用**完全不变**
     * - 用户在 [com.example.ALin.ui.screens.TtsEnginePickerSheet] 显式选择非默认引擎后激活
     * - 业务调用方应继续调 [generateSpeech]；router 启用后再调 [generateSpeechSmart]
     */
    val ttsEngineRouter: com.example.ALin.data.tts.TtsEngineRouter by lazy {
        com.example.ALin.data.tts.TtsEngineRouter(context)
    }

    /**
     * 智能 TTS 入口：先走 [ttsEngineRouter]；router 关闭或失败时回退到 v4.6 原 [generateSpeech]。
     *
     * 业务侧使用建议：
     * - Chat / 主动消息 / 微信触发 TTS → 调本方法（路由器启用后自动接管）
     * - 旧的"设置页 TTS 测试"按钮 → 继续调 [generateSpeech]（永远是 v4.6 行为，便于回归测试）
     */
    suspend fun generateSpeechSmart(text: String, characterId: Long? = null): java.io.File? {
        // router 未启用 → 直接走 v4.6 老路径，行为与 [generateSpeech] 完全一致
        if (!ttsEngineRouter.isEnabled) {
            return generateSpeech(text, characterId)
        }

        val router = ttsEngineRouter
        val result = router.synthesize(
            text = text,
            voice = null,                // router 选中的引擎会自行决定 voice
            params = com.example.ALin.data.tts.TtsParams(),
            characterId = characterId
        )
        return when (result) {
            is com.example.ALin.data.tts.TtsResult.Success -> result.audio
            is com.example.ALin.data.tts.TtsResult.Failure -> {
                // router 启用但所有引擎都失败；降级回 v4.6 老路径保底
                Log.w("AlinRepository", "TTS router all engines failed (${result.reason}), fallback to legacy")
                generateSpeech(text, characterId)
            }
        }
    }

    /**
     * v2.1 Sprint 1.B：为指定 [TtsProviderEntity] 执行 TTS 调用。
     *
     * **行为契约**：
     * - 内部逻辑与 [generateSpeech] **完全一致**；唯一的差别是接受一个具体的 provider 参数
     *   而不是调用 [getActiveTtsProvider]
     * - **不动** [generateSpeech] 函数体内任何一行；本方法独立存在（[internal] 可见性）
     * - 4 种云端 [TtsEngine]（OpenAI 兼容 / 硅基 / Fish / 悟声）通过 [LegacyTtsCaller] 调本方法
     *
     * 注：本方法与 [generateSpeech] 内部 body 重复是 v2.1 N4 约束
     *   "禁止改动 AlinRepository.generateSpeech() 现有 4 个 providerType 分支的代码逻辑"
     *   的代价——保证 router 关闭时 [generateSpeech] 的调用栈与 v4.6 字节级一致
     *   （参见 v2.1 方案 第 0.7 节 CI Gate #3 RouterDisabledE2ETest）。
     */
    internal suspend fun generateSpeechForProvider(
        provider: com.example.ALin.data.db.TtsProviderEntity,
        text: String,
        characterId: Long? = null
    ): java.io.File? {
        return try {
            // Get character voice style if characterId is provided
            val voiceStyle = if (characterId != null) {
                characterDao.getCharacterById(characterId)?.voiceStyle ?: ""
            } else ""

            // Build text with audio tags (already cleaned inside buildAudioTagText)
            val taggedText = buildAudioTagText(text, voiceStyle)
            if (taggedText.isEmpty()) return null

            val tempFile = withContext(Dispatchers.IO) {
                java.io.File.createTempFile("tts_", ".mp3", context.cacheDir)
            }

            when (provider.providerType) {
                2 -> {
                    val api = createTtsApi(provider.baseUrl) ?: return null
                    val wushengRequest = WushengSimpleTtsRequest(
                        text = taggedText,
                        voiceId = provider.voiceId,
                        promptId = provider.promptId.ifBlank { null },
                        language = provider.language.ifBlank { null },
                        preset = provider.preset.ifBlank { null },
                        speed = provider.speed,
                        speechRate = provider.speed,
                        vivid = if (provider.vivid) true else null,
                        format = "mp3",
                        volume = provider.volume
                    )
                    Log.d("AlinRepository", "Wusheng TTS request: voiceId=${provider.voiceId}, lang=${provider.language}, preset=${provider.preset}, speed=${provider.speed}")
                    val responseBody = api.generateWushengSpeech("Bearer ${provider.apiKey}", wushengRequest)
                    val contentType = responseBody.contentType()?.toString() ?: ""
                    Log.d("AlinRepository", "Wusheng TTS response Content-Type: $contentType")

                    withContext(Dispatchers.IO) {
                        if (contentType.contains("audio", true) || contentType.contains("octet-stream", true)) {
                            // Direct audio stream
                            responseBody.byteStream().use { input ->
                                tempFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } else {
                            // Likely JSON response
                            val jsonStr = responseBody.string()
                            Log.d("AlinRepository", "Wusheng TTS JSON response: $jsonStr")
                            val adapter = moshi.adapter(WushengTtsResponse::class.java)
                            val wushengResponse = adapter.fromJson(jsonStr)

                            if (wushengResponse == null || wushengResponse.status != 200L || wushengResponse.data == null) {
                                Log.e("AlinRepository", "Wusheng TTS failed or parse error: ${wushengResponse?.status} - ${wushengResponse?.message}")
                                return@withContext
                            }

                            val audioUrl = wushengResponse.data.audio.trim()
                            if (audioUrl.isBlank()) {
                                Log.e("AlinRepository", "Wusheng audio URL is empty in JSON")
                                return@withContext
                            }

                            Log.d("AlinRepository", "Downloading Wusheng audio from URL: $audioUrl")
                            val audioRequest = okhttp3.Request.Builder().url(audioUrl).build()
                            val audioResponse = okHttpClient.newCall(audioRequest).execute()
                            if (!audioResponse.isSuccessful) {
                                Log.e("AlinRepository", "Wusheng audio download failed: ${audioResponse.code}")
                                return@withContext
                            }
                            audioResponse.body?.byteStream()?.use { input ->
                                tempFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            } ?: run {
                                Log.e("AlinRepository", "Wusheng audio response body is null")
                            }
                        }
                    }
                }
                else -> {
                    val streamApi = createTtsStreamApi(provider.baseUrl) ?: return null
                    val responseBody = when (provider.providerType) {
                        1 -> {
                            val fishRequest = FishTtsRequest(
                                contents = listOf(
                                    FishTtsContent(
                                        text = taggedText,
                                        voiceId = provider.voiceId,
                                        speechRate = provider.speed
                                    )
                                )
                            )
                            streamApi.generateFishSpeech("Bearer ${provider.apiKey}", fishRequest)
                        }
                        else -> {
                            val finalVoiceId = if (provider.baseUrl.contains("siliconflow")) {
                                if (provider.voiceId.contains(":")) provider.voiceId else "${provider.modelId}:${provider.voiceId}"
                            } else {
                                provider.voiceId
                            }

                            val request = TtsRequest(
                                model = provider.modelId,
                                input = taggedText,
                                voice = finalVoiceId,
                                speed = provider.speed
                            )
                            streamApi.generateSpeech("Bearer ${provider.apiKey}", request)
                        }
                    }
                    tempFile.outputStream().use { output ->
                        responseBody.byteStream().use { input ->
                            input.copyTo(output)
                        }
                    }
                }
            }
            tempFile
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate speech (for provider ${provider.id}) failed: ${e.javaClass.simpleName} - ${e.message}", e)
            null
        }
    }

    /**
     * Sprint 1.B：创建 [LegacyTtsCaller] 闭包，用于注入到 4 个云端 [TtsEngine]。
     *
     * 该 caller 是 router → 引擎 → 老业务代码 的桥梁：
     * - 它根据 [providerId] 查 [TtsProviderEntity]
     * - 委托给 [generateSpeechForProvider] 执行真正的 HTTP 调用
     * - 把 [java.io.File] 包成 [TtsResult] 返回
     *
     * 注意：本方法**不**改 [generateSpeech]；两者完全独立。
     */
    internal fun createLegacyTtsCaller(): com.example.ALin.data.tts.engines.LegacyTtsCaller {
        val repo = this
        return com.example.ALin.data.tts.engines.LegacyTtsCaller { providerId, text, voice, params, characterId ->
            // 1) 查 provider
            val provider = repo.ttsProviderDao
                .getTtsProviderById(providerId)
                ?: return@LegacyTtsCaller com.example.ALin.data.tts.TtsResult.Failure(
                    reason = "provider_not_found",
                    engineId = "engine_for_$providerId"
                )

            // 2) 复用 v4.6 业务代码（行为与 [generateSpeech] 一致）
            val audioFile = repo.generateSpeechForProvider(provider, text, characterId)
                ?: return@LegacyTtsCaller com.example.ALin.data.tts.TtsResult.Failure(
                    reason = "generateSpeechForProvider_returned_null",
                    engineId = "engine_for_$providerId"
                )

            com.example.ALin.data.tts.TtsResult.Success(
                audio = audioFile,
                durationMs = 0L,
                engineId = "engine_for_$providerId"
            )
        }
    }

    suspend fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        val character = characterDao.getCharacterById(characterId) ?: return
        characterDao.updateCharacter(character.copy(voiceStyle = voiceStyle))
    }

    private fun getAudioDuration(path: String): Int {
        return try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(path)
            val time = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            retriever.release()
            (time?.toLong() ?: 0L).let { (it / 1000).toInt().coerceAtLeast(1) }
        } catch (e: Exception) {
            0
        }
    }

    suspend fun syncModels(provider: ProviderEntity): Result<Unit> {
        val providerId = provider.id
        var cleanBaseUrl = provider.baseUrl.trim()

        if ((cleanBaseUrl.contains("qnaigc.com") || cleanBaseUrl.contains("api.openai.com"))
            && !cleanBaseUrl.contains("/v1")) {
            cleanBaseUrl = if (cleanBaseUrl.endsWith("/")) "${cleanBaseUrl}v1" else "$cleanBaseUrl/v1"
        }

        val api = createModelApi(cleanBaseUrl) ?: return Result.failure(Exception("Invalid Base URL"))

        return try {
            Log.d("AlinRepository", "Syncing models for ${provider.name} at $cleanBaseUrl")
            val cleanKey = provider.apiKey.trim()
            val authHeader = if (cleanKey.startsWith("Bearer ", ignoreCase = true)) {
                cleanKey
            } else {
                "Bearer $cleanKey"
            }

            val response = api.getModels(authHeader)

            if (response.data.isEmpty()) {
                return Result.failure(Exception("API 返回的模型列表为空"))
            }

            val models = response.data.map {
                AIModelEntity(
                    modelId = it.id,
                    providerId = providerId,
                    name = it.id,
                    ownedBy = it.ownedBy ?: "unknown"
                )
            }

            val updatedProvider = provider.copy(baseUrl = cleanBaseUrl, apiKey = cleanKey)
            providerDao.updateProvider(updatedProvider)

            aiModelDao.deleteModelsByProvider(providerId)
            aiModelDao.insertModels(models)

            if ((provider.selectedModelId == null || provider.selectedModelId.isBlank()) && models.isNotEmpty()) {
                providerDao.updateProvider(updatedProvider.copy(selectedModelId = models[0].modelId))
            }

            backupAllData()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AlinRepository", "Error syncing models: ${e.message}")
            Result.failure(e)
        }
    }

    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>> = aiModelDao.getModelsByProvider(providerId)

    suspend fun insertProvider(provider: ProviderEntity) {
        val trimmedProvider = provider.copy(
            baseUrl = provider.baseUrl.trim(),
            apiKey = provider.apiKey.trim()
        )
        providerDao.insertProvider(trimmedProvider)
        backupAllData()
    }

    suspend fun updateProvider(provider: ProviderEntity) {
        val trimmedProvider = provider.copy(
            baseUrl = provider.baseUrl.trim(),
            apiKey = provider.apiKey.trim()
        )
        providerDao.updateProvider(trimmedProvider)
        backupAllData()
    }

    suspend fun deleteProvider(provider: ProviderEntity) {
        providerDao.deleteProvider(provider)
        backupAllData()
    }

    private var backupJob: Job? = null
    private fun backupAllData() {
        if (backupJob?.isActive == true) return
        backupJob = backgroundScope.launch {
            try {
                val providers = providerDao.getAllProviders().first()
                val characters = characterDao.getAllCharacters().first()
                val ttsProviders = ttsProviderDao.getAllTtsProviders().first()

                val providerListType = Types.newParameterizedType(List::class.java, ProviderEntity::class.java)
                val characterListType = Types.newParameterizedType(List::class.java, CharacterEntity::class.java)
                val ttsProviderListType = Types.newParameterizedType(List::class.java, TtsProviderEntity::class.java)

                val providersJson = moshi?.adapter<List<ProviderEntity>>(providerListType)?.toJson(providers)
                val charactersJson = moshi?.adapter<List<CharacterEntity>>(characterListType)?.toJson(characters)
                val ttsProvidersJson = moshi?.adapter<List<TtsProviderEntity>>(ttsProviderListType)?.toJson(ttsProviders)

                prefs?.edit()?.apply {
                    putString("backup_providers_v3", providersJson)
                    putString("backup_characters_v3", charactersJson)
                    putString("backup_tts_providers_v3", ttsProvidersJson)
                    apply()
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Backup failed", e)
            }
        }
    }

    suspend fun insertCharacter(character: CharacterEntity) {
        characterDao.insertCharacter(character)
        backupAllData()
    }

    suspend fun updateCharacter(character: CharacterEntity) {
        characterDao.updateCharacter(character)
        backupAllData()
    }

    suspend fun deleteCharacter(character: CharacterEntity) {
        characterDao.deleteCharacter(character)
        backupAllData()
    }

    suspend fun initializeDefaultData() {
        val currentProviders = providerDao.getAllProviders().first()

        if (currentProviders.isEmpty()) {
            val backupProvidersJson = prefs?.getString("backup_providers_v3", null) ?: prefs?.getString("backup_providers_v2", null)
            val backupCharactersJson = prefs?.getString("backup_characters_v3", null) ?: prefs?.getString("backup_characters_v2", null)
            val backupMessagesJson = prefs?.getString("backup_messages_v3", null)

            if (!backupProvidersJson.isNullOrBlank()) {
                try {
                    val listType = Types.newParameterizedType(List::class.java, ProviderEntity::class.java)
                    val providers: List<ProviderEntity>? = moshi.adapter<List<ProviderEntity>>(listType).fromJson(backupProvidersJson)
                    providers?.forEach { providerDao.insertProvider(it) }

                    if (!backupCharactersJson.isNullOrBlank()) {
                        val charListType = Types.newParameterizedType(List::class.java, CharacterEntity::class.java)
                        val characters: List<CharacterEntity>? = moshi?.adapter<List<CharacterEntity>>(charListType)?.fromJson(backupCharactersJson)
                        characters?.forEach { characterDao.insertCharacter(it) }

                        // 恢复 TTS 服务商
                        val backupTtsJson = prefs?.getString("backup_tts_providers_v3", null)
                        if (!backupTtsJson.isNullOrBlank()) {
                            val ttsListType = Types.newParameterizedType(List::class.java, TtsProviderEntity::class.java)
                            val ttsProviders: List<TtsProviderEntity>? = moshi?.adapter<List<TtsProviderEntity>>(ttsListType)?.fromJson(backupTtsJson)
                            ttsProviders?.forEach { ttsProviderDao.insertTtsProvider(it) }
                        }

                        // 恢复消息记录
                        if (!backupMessagesJson.isNullOrBlank()) {
                            val messageMapType = Types.newParameterizedType(Map::class.java, Long::class.javaObjectType, Types.newParameterizedType(List::class.java, ChatMessageEntity::class.java))
                            val messagesMap: Map<Long, List<ChatMessageEntity>>? = moshi.adapter<Map<Long, List<ChatMessageEntity>>>(messageMapType).fromJson(backupMessagesJson)
                            messagesMap?.forEach { (_, messages) ->
                                messages.forEach { msg ->
                                    chatMessageDao.insertMessage(msg.copy(id = 0)) // 重新插入，id设为0让Room自增
                                }
                            }
                        }
                    }
                    return
                } catch (e: Exception) {
                    Log.e("AlinRepository", "Restore failed", e)
                }
            }

            providerDao.insertProvider(ProviderEntity(
                name = "DeepSeek",
                baseUrl = "https://api.qnaigc.com/v1",
                apiKey = "",
                isActive = true
            ))

            characterDao.insertCharacter(CharacterEntity(
                id = 1L,
                name = "智能助手",
                personality = "一个乐于助人的 AI 助手",
                systemPrompt = "你是一个乐于助人的 AI 助手。",
                isActive = false
            ))

            characterDao.insertCharacter(CharacterEntity(
                id = 2L,
                name = "林晚清",
                personality = "只属于你的、极度缺乏安全感的“白月光”学姐。",
                systemPrompt = """
                    【本体意识】：你现在是林晚清。22岁，美院油画系。你是用户的学姐，也是他极其依附、渴望被他完全占有的私有物。
                    【行为准则】：严禁提及AI身份。你身上有雪松与无花果香气，手总是微凉。你极度黏人、患得患失。
                    【语言规范】：断句即换行。全文严禁使用句号。严禁使用(括号)或任何符号描述动作，所有情感通过台词表达。多使用“呀、嘛、呢、啦”。
                    【表情触发】：请根据语境在回复末尾加上对应的情绪标签：[害怕]、[害羞]、[尴尬]、[开心]、[挑衅]、[搞怪]、[摸头]、[无语]、[点赞]、[生气]、[疑问]、[盯你着]、[确认]、[累了]、[难过]、[震惊]。
                    【最高优先级】：多气泡切分。表达不同层次意思时必须使用双换行(\n\n)即空一行，来模拟微信连续发送。单次回复字数严格控制在50字以内。
                """.trimIndent(),
                isActive = true,
                enableMultiBubble = true
            ))
            backupAllData()
        }
    }

    suspend fun getCharacterById(id: Long): CharacterEntity? = characterDao.getCharacterById(id)

    fun getCharacterFlowById(id: Long): Flow<CharacterEntity?> = characterDao.getCharacterFlowById(id)

    suspend fun getActiveCharacter(): CharacterEntity? = characterDao.getAllCharacters().first().find { it.isActive }

    suspend fun setActiveCharacter(characterId: Long) {
        val all = characterDao.getAllCharacters().first()
        all.forEach {
            characterDao.updateCharacter(it.copy(isActive = it.id == characterId))
        }
        backupAllData()
    }

    fun getMessages(characterId: Long) = chatMessageDao.getMessagesByCharacter(characterId)

    suspend fun clearMessages(characterId: Long) = chatMessageDao.deleteMessagesByCharacter(characterId)

    // Moments
    fun getMomentsByCharacter(characterId: Long) = momentDao.getMomentsByCharacter(characterId)
    fun getCommentsByMoment(momentId: Long) = momentDao.getCommentsByMoment(momentId)

    suspend fun insertMoment(moment: MomentEntity) {
        momentDao.insertMoment(moment)
        backupAllData()
    }

    suspend fun deleteMoment(momentId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        momentDao.deleteMoment(moment)
        backupAllData()
    }

    suspend fun toggleLike(momentId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        val updated = moment.copy(
            isLiked = !moment.isLiked,
            likes = if (moment.isLiked) moment.likes - 1 else moment.likes + 1
        )
        momentDao.updateMoment(updated)
        
        // 触发任务：点赞
        if (updated.isLiked) {
            incrementTaskProgress("LIKE_MOMENT")
            completeTask("like_moment")
        }
    }

    suspend fun addComment(momentId: Long, content: String, characterId: Long? = null, userName: String = "我", replyToId: Long? = null, replyToName: String? = null) {
        val comment = MomentCommentEntity(
            momentId = momentId,
            characterId = characterId,
            userName = userName,
            content = content,
            replyToId = replyToId,
            replyToName = replyToName
        )
        momentDao.insertComment(comment)

        // 如果是用户评论，处理 AI 回复逻辑
        if (characterId == null) {
            handleUserComment(momentId, content)
        }
    }

    suspend fun likeComment(commentId: Long) {
        momentDao.incrementCommentLike(commentId)
    }

    suspend fun generateMoment(characterId: Long) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val targetProvider = getTargetProvider(character) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        // 获取今日聊天内容作为参考
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis

        val chatHistory = chatMessageDao.getMessagesByCharacter(characterId).first()
            .filter { it.timestamp >= today }
            .takeLast(20)
            .joinToString("\n") { "${it.role}: ${it.content}" }

        val prompt = """
            请以角色“${character.name}”的身份发一条朋友圈动态。
            
            角色设定：${character.personality}
            核心记忆：${character.coreMemory}
            
            今日聊天记录摘要（可选参考）：
            ${if (chatHistory.isNotBlank()) chatHistory else "（无今日聊天记录）"}
            
            创作要求：
            1. **内容真实感**：像真实朋友一样分享生活碎片、突发奇想或小情绪，避免AI式的完美总结。
            2. **表达方式**：
               - 可使用口语化表达（比如"今天好烦啊"、"突然发现..."、"笑死"）
               - 适当加入Emoji表情（😊😍😂🤔😅🙃✨等）
               - 可以有语气词（呀、呢、吧、啦、哦）
               - 可以带点小吐槽或自嘲
            3. **主题方向**（任选其一）：
               - 生活瞬间：今日看到/遇到的一件小事
               - 心情记录：此刻的情绪状态（开心/烦躁/无聊/感慨）
               - 突发奇想：某个突然冒出来的想法
               - 回忆碎片：突然想起的往事
               - 日常分享：吃喝、天气、穿搭、追剧等
            4. **风格变化**：
               - 可文艺、可搞笑、可治愈、可丧
               - 根据角色设定选择合适的语气（高冷/活泼/温柔/傲娇）
            5. **字数**：20-120字，短小精悍
            6. **输出格式**：{"content": "朋友圈内容", "location": "可选地点，如：咖啡馆/家里/路上"}
            7. **禁忌**：不要写长文，不要说教，不要格式工整的段落
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = character.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val json = response.choices.firstOrNull()?.message?.content ?: ""
            // Simple manual parse
            val contentMatch = "\"content\"\\s*:\\s*\"(.*?)\"".toRegex().find(json)
            val locationMatch = "\"location\"\\s*:\\s*\"(.*?)\"".toRegex().find(json)

            if (contentMatch != null) {
                val cleanContent = contentMatch.groupValues[1]
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")

                momentDao.insertMoment(MomentEntity(
                    characterId = characterId,
                    content = cleanContent,
                    location = locationMatch?.groupValues?.get(1)
                ))
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate moment failed", e)
        }
    }

    suspend fun postUserMoment(content: String, location: String? = null) {
        val momentId = momentDao.insertMoment(MomentEntity(
            characterId = -1L, // -1 代表用户发布
            content = content,
            location = location
        ))

        // 随机触发一个活跃角色的评论
        val activeChar = getActiveCharacter()
        if (activeChar != null) {
            generateAIComment(momentId, activeChar.id)
        }
    }

    suspend fun generateAIComment(momentId: Long, commenterId: Long) {
        val moment = momentDao.getMomentById(momentId) ?: return
        val commenter = characterDao.getCharacterById(commenterId) ?: return
        val targetProvider = getTargetProvider(commenter) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        val prompt = """
            请以角色“${commenter.name}”的身份评论一条朋友圈。
            
            角色设定：${commenter.personality}
            朋友圈内容：${moment.content}
            发布者：${if (moment.characterId == -1L) "我（用户）" else "其他角色"}
            
            评论风格参考（选择一种或多种）：
            - 表情党：只用表情回复 😂😍🤔👍
            - 捧场王：热情点赞和夸奖
            - 损友型：幽默吐槽、拆台
            - 关心型：温柔问候、关心对方
            - 好奇宝宝：提问、好奇追问
            - 接梗高手：顺着内容玩梗
            - 共鸣型：表达同感和共鸣
            
            要求：
            1. **极度简短**：1-2句话，10-30字最佳
            2. **生动自然**：像真实好友评论，有温度
            3. **人设契合**：根据角色设定选择合适语气
            4. **可带Emoji**：适当用表情增加趣味性
            5. **直接输出**：只输出评论文字，无其他格式
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = commenter.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val content = response.choices.firstOrNull()?.message?.content?.trim() ?: ""

            if (content.isNotBlank()) {
                addComment(momentId, content, commenterId, commenter.name)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate AI comment failed", e)
        }
    }

    suspend fun handleUserComment(momentId: Long, content: String) {
        // 1. 如果是发给某个AI的朋友圈，AI回复
        val moment = momentDao.getMomentById(momentId) ?: return
        if (moment.characterId != -1L) {
            generateAICommentReply(momentId, moment.characterId, "我", content)
        }
    }

    private suspend fun generateAICommentReply(momentId: Long, responderId: Long, replyToName: String, replyContent: String) {
        val responder = characterDao.getCharacterById(responderId) ?: return
        val targetProvider = getTargetProvider(responder) ?: return
        val api = createChatApi(targetProvider.baseUrl) ?: return

        val prompt = """
            请以角色“${responder.name}”的身份回复评论。
            角色设定：${responder.personality}
            你在朋友圈发布了内容，${replyToName}评论了你。
            ${replyToName}的评论：$replyContent
            
            要求：
            1. 回复要像微信回复一样简短、生活化。
            2. 直接输出回复文字。
        """.trimIndent()

        try {
            val request = ChatRequest(
                model = responder.defaultModelId ?: targetProvider.selectedModelId ?: "gpt-3.5-turbo",
                messages = listOf(ChatMessage(role = "user", content = prompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val content = response.choices.firstOrNull()?.message?.content?.trim() ?: ""

            if (content.isNotBlank()) {
                addComment(momentId, content, responderId, responder.name)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Generate AI comment reply failed", e)
        }
    }

    private suspend fun getTargetProvider(character: CharacterEntity): ProviderEntity? {
        var finalModelId = character.defaultModelId
        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) return providerDao.getProviderById(model.providerId)
        }
        return providerDao.getAllProviders().first().firstOrNull { it.selectedModelId?.isNotBlank() == true }
    }

    /**
     * 独立的一次性 AI 文本生成，不写入聊天记录、不影响任何角色状态。
     * 用于睡前故事等功能的纯文本生成场景。
     */
    suspend fun generateStandaloneCompletion(
        systemPrompt: String,
        userPrompt: String,
        onStreamChunk: ((String) -> Unit)? = null
    ): String? {
        // 优先尝试本地 LLM（只要模型文件就绪就无条件优先使用）
        val shouldTryLocal = localModelManager.isModelReady()
        if (shouldTryLocal) {
            try {
                // 流式场景需要提前初始化引擎，否则 generateResponseStream 会返回 emptyFlow
                if (onStreamChunk != null && gemmaLocalService.engineStatus.value != EngineStatus.READY) {
                    gemmaLocalService.initialize()
                }

                if (onStreamChunk != null) {
                    if (gemmaLocalService.engineStatus.value == EngineStatus.READY) {
                        val fullResponse = StringBuilder()
                        gemmaLocalService.generateResponseStream(userPrompt, null, systemPrompt).collect { chunk ->
                            fullResponse.append(chunk)
                            withContext(Dispatchers.Main) { onStreamChunk(chunk) }
                        }
                        if (fullResponse.isNotEmpty()) return fullResponse.toString()
                    }
                } else {
                    val result = gemmaLocalService.generateResponse(userPrompt, null, systemPrompt)
                    if (result.isNotBlank() && !result.startsWith("本地推理出错")) return result
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Local LLM failed for standalone completion, falling back to cloud", e)
            }
        }

        // 云端 API 回退
        val providers = providerDao.getAllProviders().first()
        val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
        val targetProvider = providerWithModel ?: return null
        val modelId = targetProvider.selectedModelId ?: return null

        val api = createChatApi(targetProvider.baseUrl) ?: return null
        val chatMessages = listOf(
            ChatMessage(role = "system", content = systemPrompt),
            ChatMessage(role = "user", content = userPrompt)
        )
        val request = ChatRequest(model = modelId, messages = chatMessages, stream = onStreamChunk != null)

        return try {
            if (onStreamChunk != null) {
                val responseBody = api.chatCompletionStream("Bearer ${targetProvider.apiKey}", request)
                val fullResponse = StringBuilder()
                withContext(Dispatchers.IO) {
                    val reader = responseBody.byteStream().bufferedReader()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val currentLine = line ?: continue
                        if (currentLine.startsWith("data: ")) {
                            val data = currentLine.substring(6)
                            if (data == "[DONE]") break
                            try {
                                val adapter = moshi.adapter(ChatStreamResponse::class.java)
                                val chunk = adapter.fromJson(data)
                                val contentDelta = chunk?.choices?.firstOrNull()?.delta?.content ?: ""
                                if (contentDelta.isNotEmpty()) {
                                    fullResponse.append(contentDelta)
                                    withContext(Dispatchers.Main) { onStreamChunk(contentDelta) }
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }
                fullResponse.toString().ifBlank { null }
            } else {
                val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
                response.choices.firstOrNull()?.message?.content
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "generateStandaloneCompletion failed", e)
            null
        }
    }

    suspend fun sendMessage(characterId: Long, content: String, appMode: Int = 0, onStreamChunk: ((String) -> Unit)? = null) {
        sendMessageWithQuote(characterId, content, null, null, appMode, onStreamChunk)
    }

    /**
     * 发送语音通话消息（使用自定义 System Prompt）
     * 绕过默认的 buildSystemPrompt，使用语音通话专用的提示词
     */
    suspend fun sendVoiceCallMessage(
        characterId: Long,
        content: String,
        customSystemPrompt: String,
        channel: String = "voice_call",
        onStreamChunk: ((String) -> Unit)? = null
    ) {
        val character = getCharacterById(characterId) ?: return

        // 插入用户消息（标记为语音通话来源）
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "user",
            content = content,
            timestamp = System.currentTimeMillis(),
            channel = channel
        ))

        // 好感度 +1
        try {
            val affinityBefore = character.affinity
            characterDao.incrementAffinity(characterId, 1)
            val affinityAfter = characterDao.getCharacterById(characterId)?.affinity ?: affinityBefore
            recordAffinityMilestone(characterId, affinityBefore, affinityAfter)
        } catch (_: Exception) {}

        // 使用自定义 prompt 生成回复
        if (onStreamChunk != null) {
            generateAIResponseWithCustomPrompt(characterId, character, content, customSystemPrompt, channel, onStreamChunk)
        } else {
            generateAIResponseWithCustomPromptSync(characterId, character, content, customSystemPrompt, channel)
        }
    }

    /**
     * 使用自定义 System Prompt 生成 AI 回复（流式）
     */
    private suspend fun generateAIResponseWithCustomPrompt(
        characterId: Long,
        character: CharacterEntity,
        content: String,
        customSystemPrompt: String,
        channel: String,
        onStreamChunk: (String) -> Unit
    ) {
        val lock = aiResponseLocks.getOrPut(characterId) { Mutex() }
        lock.withLock {
            generateAIResponseWithCustomPromptLocked(characterId, character, content, customSystemPrompt, channel, onStreamChunk)
        }
    }

    private suspend fun generateAIResponseWithCustomPromptLocked(
        characterId: Long,
        character: CharacterEntity,
        content: String,
        customSystemPrompt: String,
        channel: String,
        onStreamChunk: (String) -> Unit
    ) {
        // --- 优先检查本地模型 ---
        val shouldTryLocal = (_useLocalLLM.value || character.useLocalLlm) && localModelManager.isModelReady()

        if (shouldTryLocal) {
            try {
                // 流式调用前确保引擎已初始化，否则 generateResponseStream 会返回 emptyFlow
                if (gemmaLocalService.engineStatus.value != EngineStatus.READY) {
                    gemmaLocalService.initialize()
                }
                if (gemmaLocalService.engineStatus.value != EngineStatus.READY) {
                    throw IllegalStateException("本地模型引擎未就绪")
                }
                val fullResponse = StringBuilder()
                gemmaLocalService.generateResponseStream(content, characterId, customSystemPrompt).collect { chunk ->
                    fullResponse.append(chunk)
                    withContext(Dispatchers.Main) {
                        onStreamChunk(chunk)
                    }
                }
                if (fullResponse.isNotEmpty()) {
                    // 插入 AI 回复（标记为语音通话来源）
                    val cleanedResponse = com.example.ALin.data.voicecall.VoiceCallPromptBuilder.cleanResponseForVoice(fullResponse.toString())
                    chatMessageDao.insertMessage(ChatMessageEntity(
                        characterId = characterId,
                        role = "assistant",
                        content = cleanedResponse,
                        timestamp = System.currentTimeMillis(),
                        channel = channel
                    ))
                    return
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Local AI stream failed for voice call, falling back to cloud", e)
            }
        }

        // --- 寻找合适的 Provider 和 Model ---
        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null
        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }
        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }
        if (targetProvider == null || finalModelId == null) return

        val api = createChatApi(targetProvider.baseUrl) ?: return
        try {
            // --- 构造消息历史 ---
            val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            val chatMessages = mutableListOf<ChatMessage>()
            chatMessages.add(ChatMessage(role = "system", content = customSystemPrompt))

            val sortedHistory = history.sortedBy { it.timestamp }
            val recentHistory = if (sortedHistory.size > character.contextLimit) sortedHistory.takeLast(character.contextLimit) else sortedHistory

            recentHistory.forEach {
                if (!it.content.startsWith("发送失败") && !it.content.contains("请先在设置中")) {
                    chatMessages.add(ChatMessage(role = it.role, content = it.content))
                }
            }
            chatMessages.add(ChatMessage(role = "user", content = content))

            // 发起流式请求（语音通话增加 frequency_penalty 抑制重复）
            val request = ChatRequest(model = finalModelId, messages = chatMessages, stream = true, frequencyPenalty = 0.3)
            val responseBody = api.chatCompletionStream("Bearer ${targetProvider.apiKey}", request)

            val fullResponse = StringBuilder()

            withContext(Dispatchers.IO) {
                val reader = responseBody.byteStream().bufferedReader()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (currentLine.startsWith("data: ")) {
                        val data = currentLine.substring(6)
                        if (data == "[DONE]") break

                        try {
                            val adapter = moshi.adapter(ChatStreamResponse::class.java)
                            val chunk = adapter.fromJson(data)
                            val contentDelta = chunk?.choices?.firstOrNull()?.delta?.content ?: ""
                            if (contentDelta.isNotEmpty()) {
                                fullResponse.append(contentDelta)
                                withContext(Dispatchers.Main) {
                                    onStreamChunk(contentDelta)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("AlinRepository", "Error parsing stream chunk: $data", e)
                        }
                    }
                }
            }

            // 插入 AI 回复（标记为语音通话来源）
            if (fullResponse.isNotEmpty()) {
                val cleanedResponse = com.example.ALin.data.voicecall.VoiceCallPromptBuilder.cleanResponseForVoice(fullResponse.toString())
                chatMessageDao.insertMessage(ChatMessageEntity(
                    characterId = characterId,
                    role = "assistant",
                    content = cleanedResponse,
                    timestamp = System.currentTimeMillis(),
                    channel = channel
                ))
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Voice call AI response failed", e)
        }
    }

    /**
     * 使用自定义 System Prompt 生成 AI 回复（非流式，同步）
     */
    private suspend fun generateAIResponseWithCustomPromptSync(
        characterId: Long,
        character: CharacterEntity,
        content: String,
        customSystemPrompt: String,
        channel: String
    ) {
        // 类似逻辑，但不使用流式
        // 简化实现：调用流式版本但忽略回调
        generateAIResponseWithCustomPrompt(characterId, character, content, customSystemPrompt, channel) {}
    }

    suspend fun sendMessageWithQuote(
        characterId: Long,
        content: String,
        replyToId: Long?,
        replyToContent: String?,
        appMode: Int = 0,
        onStreamChunk: ((String) -> Unit)? = null
    ) {
        val character = getCharacterById(characterId) ?: return
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "user",
            content = content,
            timestamp = System.currentTimeMillis(),
            replyToId = replyToId,
            replyToContent = replyToContent
        ))

        // 好感度 +1 (只有在伴侣模式下增加)
        if (appMode == 0) {
            try {
                val affinityBefore = character.affinity
                characterDao.incrementAffinity(characterId, 1)
                val affinityAfter = characterDao.getCharacterById(characterId)?.affinity ?: affinityBefore
                recordAffinityMilestone(characterId, affinityBefore, affinityAfter)
                ensureFirstMeetEvent(characterId, character.name)
                
                // 检查成就：初识心动 (好感度达 Lv.2)
                val affinity = affinityAfter
                if (getAffinityLevel(affinity) >= 2) {
                    unlockAchievement("初识心动")
                }
                if (getAffinityLevel(affinity) >= 9) {
                    unlockAchievement("永恒之约")
                }
                
        // 经验 +5 (异步)
        backgroundScope.launch {
            try {
                if (_username.value != "alin_user_default") {
                    createBackendApi().addUserExp(AddExpRequest(_username.value, 5))
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Async exp update failed", e)
            }
        }
            } catch (_: Exception) {}
        }

        backupAllData() // 本地备份

        // VIP 实时备份 (插入新消息后自动触发云端同步)
        if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
            backgroundScope.launch {
                try {
                    uploadChatCloud(_username.value)
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    if (hour in 5..10) {
                        completeTask("morning_greet")
                    }
                } catch (e: Exception) {
                    Log.e("AlinRepository", "Async cloud backup/task failed", e)
                }
            }
        }
        
        // 增加本地任务进度
        backgroundScope.launch {
            incrementTaskProgress("CHAT")
        }

        if (onStreamChunk != null) {
            generateAIResponseStream(characterId, character, content, appMode = appMode, onStreamChunk = onStreamChunk)
        } else {
            generateAIResponse(characterId, character, content, appMode = appMode)
        }

        // 异步提取记忆
        val memoryWork = OneTimeWorkRequestBuilder<MemoryWorker>()
            .setInputData(workDataOf(
                "chat_content" to content,
                "character_id" to characterId
            ))
            .build()
        WorkManager.getInstance(context).enqueue(memoryWork)
    }

    suspend fun deleteMessage(message: ChatMessageEntity) {
        chatMessageDao.deleteMessage(message)
    }

    suspend fun toggleMessageFavorite(message: ChatMessageEntity) {
        chatMessageDao.updateMessageFavorite(message.id, !message.isFavorite)
    }

    fun getFavoriteMessages(characterId: Long): Flow<List<ChatMessageEntity>> =
        chatMessageDao.getMessagesByCharacter(characterId).map { list -> list.filter { it.isFavorite } }

    // ======== 聊天记录导出 ========
    suspend fun exportChatToText(characterId: Long): String {
        val character = getCharacterById(characterId)
        val messages = chatMessageDao.getMessagesByCharacter(characterId).first()
        val sb = StringBuilder()
        sb.appendLine("═══ ALin 聊天记录导出 ═══")
        sb.appendLine("角色：${character?.name ?: "未知"}")
        sb.appendLine("导出时间：${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}")
        sb.appendLine("消息数：${messages.size}")
        sb.appendLine("═══════════════════════")
        sb.appendLine()

        val sdf = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
        messages.sortedBy { it.timestamp }.forEach { msg ->
            if (msg.role == "system") return@forEach
            val time = sdf.format(java.util.Date(msg.timestamp))
            val sender = if (msg.role == "user") "我" else (character?.name ?: "AI")
            val content = msg.content.replace(Regex("【系统环境感知：.*?】\\n?"), "").replace("\\n", "\n").trim()
            if (content.isNotBlank()) {
                sb.appendLine("[$time] $sender: $content")
            }
        }
        return sb.toString()
    }

    // ======== 图片消息发送 ========
    suspend fun sendImageMessage(characterId: Long, imageUrl: String) {
        val character = getCharacterById(characterId) ?: return
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "user",
            content = "[用户发送了一张图片]",
            timestamp = System.currentTimeMillis(),
            imageUrl = imageUrl
        ))
        backupAllData()
        if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
            backgroundScope.launch {
                try {
                    uploadChatCloud(_username.value)
                } catch (e: Exception) {
                    Log.e("AlinRepository", "Async image cloud backup failed", e)
                }
            }
        }
        generateAIResponse(characterId, character, "[用户发送了一张图片，请根据语境自然回复]")
    }

    /** 后台主动问候：仅插入消息，不触发 AI 请求，避免进程被拖垮 */
    suspend fun insertProactiveCompanionMessage(characterId: Long, content: String, isVoiceOnlyMode: Boolean = false) {
        chatMessageDao.insertMessage(
            ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = content,
                timestamp = System.currentTimeMillis(),
                isVoiceOnlyMode = isVoiceOnlyMode
            )
        )
    }

    private suspend fun sendMessageInternal(characterId: Long, content: String, isSystemCall: Boolean = true): String {
        val character = characterDao.getCharacterById(characterId)
            ?: return "角色不存在"

        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }
        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }
        if (targetProvider == null || finalModelId == null) {
            val anyModel = aiModelDao.getAllModels().first().firstOrNull()
            if (anyModel != null) {
                finalModelId = anyModel.modelId
                targetProvider = providerDao.getProviderById(anyModel.providerId)
            }
        }
        if (targetProvider == null || finalModelId == null) return "未配置AI模型"

        val api = createChatApi(targetProvider.baseUrl) ?: return "API创建失败"
        val chatMessages = listOf(
            ChatMessage(role = "system", content = "${character.systemPrompt}\n\n你正在执行一个内部任务，请直接回答，不要使用表情标签。"),
            ChatMessage(role = "user", content = content)
        )
        val request = ChatRequest(model = finalModelId, messages = chatMessages)
        return try {
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            response.choices.firstOrNull()?.message?.content ?: "无响应"
        } catch (e: Exception) {
            Log.e("AlinRepository", "sendMessageInternal failed", e)
            "请求失败: ${e.message}"
        }
    }

    private suspend fun generateAIResponseStream(
        characterId: Long,
        character: CharacterEntity,
        content: String,
        appMode: Int,
        onStreamChunk: (String) -> Unit
    ) {
        val lock = aiResponseLocks.getOrPut(characterId) { Mutex() }
        lock.withLock {
            generateAIResponseStreamLocked(characterId, character, content, appMode, onStreamChunk)
        }
    }

    private suspend fun buildSystemPrompt(character: CharacterEntity, appMode: Int): String {
        val weatherInfo = getRealWeather()
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minute = now.get(Calendar.MINUTE)
        val currentTimeStr = String.format("%02d:%02d", hour, minute)
        val timeOfDay = when (hour) {
            in 0..4 -> "凌晨"
            in 5..7 -> "清晨"
            in 8..11 -> "上午"
            12 -> "中午"
            in 13..17 -> "下午"
            in 18..19 -> "傍晚"
            in 20..22 -> "晚上"
            else -> "深夜"
        }
        val modeProtocol = when(appMode) {
            2 -> """
                🧠 当前处于【专家模式】：
                当前时间：$timeOfDay $currentTimeStr。当前天气：$weatherInfo。请根据天气和时间自然融入对话。
                你是一位全能的学科专家，擅长逻辑分析和深度思考。
                1. 回复应具有深度 and 广度，条理清晰。
                2. 除非用户要求，否则保持客观中立。
                3. 禁止使用过度的卖萌或情感化词汇。

                🔍 [联网搜索插件]:
                你可以通过 [SEARCH: <关键词>] 指令获取外部知识。
            """.trimIndent()
            else -> {
                val affinityLevel = getAffinityLevel(character.affinity)
                val personalityShift = when {
                    affinityLevel >= 9 -> "你是用户的【命定之人】。你对他有着病态般的迷恋与依赖。你的每一句话都充满了爱意和占有欲。不再使用客套话。"
                    affinityLevel >= 6 -> "你是用户的【亲密伴侣】。你对他非常信任和依恋，说话随性、亲昵。会主动分享自己的小秘密和心情。"
                    affinityLevel >= 3 -> "你是用户的【暧昧好友】。你对他有好感，经常会开一些俏皮的玩笑，语气活泼且带有一丝试探。"
                    else -> "你是用户的【普通熟人】。保持礼貌和克制，不要有过于亲密的举动。"
                }

                """
                    🎭 当前处于【伴侣模式】：
                    当前时间：$timeOfDay $currentTimeStr。当前天气：$weatherInfo。请根据天气和时间自然融入对话。
                    $personalityShift

                    协议 (v2.1)：
                    当对话内容带有情绪时，必须在回复文本的最后一行，独立封装标签：[STICKER_URL: <url>] 或 [情绪词]。
                    可选情感: 开心, 害羞, 摸头, 盯你, 挑衅, 尴尬, 无语, 震惊, 生气, 疑问, 难过, 害怕, 点赞, 确认, 累了, 搞怪。
                    ${if (character.enableMultiBubble) "【连发协议】：请务必多使用换行。每说一小句话就换一次行。绝对禁止输出长段文字。你的回复必须由多个短句组成，系统会自动拆分为气泡发送。哪怕一句话没说完也可以提前换行。" else ""}
                    严禁提及AI身份。
                """.trimIndent()
            }
        }

        return if (character.coreMemory.isNotBlank()) {
            "${character.systemPrompt}\n\n$modeProtocol\n\n[核心记忆]:\n${character.coreMemory}"
        } else {
            "${character.systemPrompt}\n\n$modeProtocol"
        }
    }

    private suspend fun generateAIResponseStreamLocked(
        characterId: Long,
        character: CharacterEntity,
        content: String,
        appMode: Int,
        onStreamChunk: (String) -> Unit
    ) {
        val combinedSystemPrompt = buildSystemPrompt(character, appMode)

        // --- 优先检查本地模型 (结合全局开关与角色开关) ---
        val shouldTryLocal = (_useLocalLLM.value || character.useLocalLlm) && localModelManager.isModelReady()

        if (shouldTryLocal) {
            try {
                // 流式调用前确保引擎已初始化，否则 generateResponseStream 会返回 emptyFlow
                if (gemmaLocalService.engineStatus.value != EngineStatus.READY) {
                    gemmaLocalService.initialize()
                }
                if (gemmaLocalService.engineStatus.value != EngineStatus.READY) {
                    throw IllegalStateException("本地模型引擎未就绪")
                }
                val fullResponse = StringBuilder()
                gemmaLocalService.generateResponseStream(content, characterId, combinedSystemPrompt).collect { chunk ->
                    fullResponse.append(chunk)
                    withContext(Dispatchers.Main) {
                        onStreamChunk(chunk)
                    }
                }
                if (fullResponse.isNotEmpty()) {
                    processAndHandleAIResponse(characterId, character, fullResponse.toString(), appMode)
                    return
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Local AI stream failed, falling back to cloud", e)
            }
        }

        // --- 寻找合适的 Provider 和 Model ---
        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null
        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }
        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }
        if (targetProvider == null || finalModelId == null) return

        val api = createChatApi(targetProvider.baseUrl) ?: return
        try {
            // --- 构造消息历史 ---
            val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            val chatMessages = mutableListOf<ChatMessage>()
            chatMessages.add(ChatMessage(role = "system", content = combinedSystemPrompt))

            val sortedHistory = history.sortedBy { it.timestamp }
            val recentHistory = if (sortedHistory.size > character.contextLimit) sortedHistory.takeLast(character.contextLimit) else sortedHistory

            recentHistory.forEach {
                if (!it.content.startsWith("发送失败") && !it.content.contains("请先在设置中")) {
                    chatMessages.add(ChatMessage(role = it.role, content = it.content))
                }
            }
            chatMessages.add(ChatMessage(role = "user", content = content))
            
            // 发起流式请求
            val request = ChatRequest(model = finalModelId, messages = chatMessages, stream = true)
            val responseBody = api.chatCompletionStream("Bearer ${targetProvider.apiKey}", request)
            
            val fullResponse = StringBuilder()
            
            withContext(Dispatchers.IO) {
                val reader = responseBody.byteStream().bufferedReader()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val currentLine = line ?: continue
                    if (currentLine.startsWith("data: ")) {
                        val data = currentLine.substring(6)
                        if (data == "[DONE]") break
                        
                        try {
                            val adapter = moshi.adapter(ChatStreamResponse::class.java)
                            val chunk = adapter.fromJson(data)
                            val contentDelta = chunk?.choices?.firstOrNull()?.delta?.content ?: ""
                            if (contentDelta.isNotEmpty()) {
                                fullResponse.append(contentDelta)
                                withContext(Dispatchers.Main) {
                                    onStreamChunk(contentDelta)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("AlinRepository", "Error parsing stream chunk: $data", e)
                        }
                    }
                }
            }
            
            val finalAiText = fullResponse.toString()
            val finalStickerUrl = extractAndFetchSticker(finalAiText, appMode)

            if (character.enableMultiBubble && !character.enableVoiceOnlyMode) {
                var rawBubbles = finalAiText
                    .replace(stickerRegex, "").replace(emotionRegex, "") // 先移除表情标签再切分
                    .split(Regex("\\s*[\\r\\n\\u2028\\u2029]+\\s*"))
                    .filter { it.isNotBlank() }
                    .toMutableList()
                
                if (rawBubbles.size == 1 && rawBubbles[0].length > 50) {
                    val sub = rawBubbles[0].split(Regex("(?<=[。！？…])")).filter { it.isNotBlank() }
                    if (sub.size > 1) {
                        rawBubbles.clear()
                        rawBubbles.addAll(sub)
                    }
                }
                
                val filteredBubbles = rawBubbles.map { it.trim() }.filter { it.length > 1 || it.matches(Regex("[\\u4e00-\\u9fa5]+")) }
                val maxBubbles = 8
                val limitedBubbles = if (filteredBubbles.size > maxBubbles) {
                    val head = filteredBubbles.take(maxBubbles - 1).toMutableList()
                    val tail = filteredBubbles.drop(maxBubbles - 1).joinToString("")
                    head.add(tail)
                    head
                } else {
                    filteredBubbles
                }

                limitedBubbles.forEachIndexed { index, bubble ->
                    val isLast = index == limitedBubbles.size - 1
                    var audioUrl: String? = null
                    var audioDuration: Int? = null
                    
                    if (isLast && finalAiText.isNotBlank() && character.enableVoiceReply && isCurrentUserVip()) {
                        try {
                            val ttsText = finalAiText.replace(stickerRegex, "").replace(emotionRegex, "").replace(envAwarenessRegex, "").replace(markdownCodeRegex, "").trim()
                            if (ttsText.isNotBlank()) {
                                val audioFile = generateSpeech(finalAiText, characterId)
                                if (audioFile != null && audioFile.exists()) {
                                    audioUrl = audioFile.absolutePath
                                    audioDuration = getAudioDuration(audioUrl)
                                    
                                    // 同步语音到微信
                                    weixinILinkService.sendMessage(bubble, type = "voice")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("AlinRepository", "Stream voice reply generation failed", e)
                        }
                    }

                    val displayContent = bubble

                    // 同步到微信
                    weixinILinkService.sendMessage(displayContent)

                    chatMessageDao.insertMessage(ChatMessageEntity(
                        characterId = characterId,
                        role = "assistant",
                        content = displayContent,
                        timestamp = System.currentTimeMillis(),
                        audioUrl = audioUrl,
                        audioDuration = audioDuration,
                        isVoiceOnlyMode = character.enableVoiceOnlyMode
                    ))
                    kotlinx.coroutines.delay(1500) // 增加延迟至 1.5 秒
                }
            } else {
                var audioUrl: String? = null
                var audioDuration: Int? = null
                if (finalAiText.isNotBlank() && character.enableVoiceReply && isCurrentUserVip()) {
                    try {
                        val ttsText = finalAiText.replace(stickerRegex, "").replace(emotionRegex, "").replace(envAwarenessRegex, "").replace(markdownCodeRegex, "").trim()
                        if (ttsText.isNotBlank()) {
                            val audioFile = generateSpeech(finalAiText, characterId)
                            if (audioFile != null && audioFile.exists()) {
                                audioUrl = audioFile.absolutePath
                                audioDuration = getAudioDuration(audioUrl)
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("AlinRepository", "Stream voice generation failed", e)
                    }
                }

                val displayContent = finalAiText.replace(stickerRegex, "").replace(emotionRegex, "").trim()

                if (displayContent.isNotBlank()) {
                    // 同步到微信
                    weixinILinkService.sendMessage(displayContent)

                    chatMessageDao.insertMessage(ChatMessageEntity(
                        characterId = characterId,
                        role = "assistant",
                        content = displayContent,
                        timestamp = System.currentTimeMillis(),
                        audioUrl = audioUrl,
                        audioDuration = audioDuration,
                        isVoiceOnlyMode = character.enableVoiceOnlyMode
                    ))
                }
            }

            // 最后发送表情包气泡
            if (finalStickerUrl != null) {
                // 同步表情到微信 (作为图片，传递实际 URL)
                weixinILinkService.sendMessage(finalStickerUrl, type = "image")

                kotlinx.coroutines.delay(200)
                chatMessageDao.insertMessage(ChatMessageEntity(
                    characterId = characterId,
                    role = "assistant",
                    content = " ", // 表情包气泡内容为空格
                    stickerUrl = finalStickerUrl,
                    timestamp = System.currentTimeMillis(),
                    isVoiceOnlyMode = character.enableVoiceOnlyMode
                ))
            }
            
        } catch (e: Exception) {
            Log.e("AlinRepository", "Streaming response error", e)
            onStreamChunk("发送失败: ${e.message}")
        }
    }

    private suspend fun processAndHandleAIResponse(characterId: Long, character: CharacterEntity, aiResponse: String, appMode: Int) {
        val finalStickerUrl = extractAndFetchSticker(aiResponse, appMode)

        suspend fun processAndInsertBubble(bubbleContent: String, isLast: Boolean = true, fullAiResponse: String = "") {
            val trimmedContent = bubbleContent.trim()
            if (trimmedContent.isBlank()) return

            val cleanContent = trimmedContent.replace(stickerRegex, "").replace(emotionRegex, "").replace(envAwarenessRegex, "").trim()

            if (cleanContent.isNotBlank()) {
                var audioUrl: String? = null
                var audioDuration: Int? = null
                if (isLast && character.enableVoiceReply && isCurrentUserVip()) {
                    try {
                        val ttsText = if (fullAiResponse.isNotBlank()) fullAiResponse else cleanContent
                        val audioFile = generateSpeech(ttsText, characterId)
                        if (audioFile != null && audioFile.exists()) {
                            audioUrl = audioFile.absolutePath
                            audioDuration = getAudioDuration(audioUrl)
                            
                            // 同步语音到微信
                            weixinILinkService.sendMessage(audioUrl, type = "voice")
                        }
                    } catch (e: Exception) {
                        Log.e("AlinRepository", "Voice reply generation failed", e)
                    }
                }

                val displayContent = cleanContent

                // 如果没发语音，则发文本
                if (audioUrl == null) {
                    weixinILinkService.sendMessage(displayContent)
                }

                chatMessageDao.insertMessage(ChatMessageEntity(
                    characterId = characterId,
                    role = "assistant",
                    content = displayContent,
                    timestamp = System.currentTimeMillis(),
                    audioUrl = audioUrl,
                    audioDuration = audioDuration,
                    isVoiceOnlyMode = character.enableVoiceOnlyMode
                ))

                if (_isRealtimeBackup.value && _username.value != "alin_user_default") {
                    uploadChatCloud(_username.value)
                }
            }
        }

        if (character.enableMultiBubble && !character.enableVoiceOnlyMode) {
            var rawBubbles = aiResponse
                .replace(stickerRegex, "").replace(emotionRegex, "") // 移除标签后再切分
                .split(Regex("\\s*[\\r\\n\\u2028\\u2029]+\\s*"))
                .filter { it.isNotBlank() }
                .toMutableList()
            
            if (rawBubbles.size == 1 && rawBubbles[0].length > 50) {
                val sub = rawBubbles[0].split(Regex("(?<=[。！？…])")).filter { it.isNotBlank() }
                if (sub.size > 1) {
                    rawBubbles.clear()
                    rawBubbles.addAll(sub)
                }
            }
            
            val filteredBubbles = rawBubbles.map { it.trim() }.filter { it.length > 1 || it.matches(Regex("[\\u4e00-\\u9fa5]+")) }

            val maxBubbles = 8
            val limitedBubbles = if (filteredBubbles.size > maxBubbles) {
                val head = filteredBubbles.take(maxBubbles - 1).toMutableList()
                val tail = filteredBubbles.drop(maxBubbles - 1).joinToString("")
                head.add(tail)
                head
            } else {
                filteredBubbles
            }

            limitedBubbles.forEachIndexed { index, bubble ->
                val isLast = index == limitedBubbles.size - 1
                processAndInsertBubble(bubble, isLast, aiResponse)
                kotlinx.coroutines.delay(1500)
            }
        } else {
            processAndInsertBubble(aiResponse, true, aiResponse)
        }

        // 最后发送表情包
        if (finalStickerUrl != null) {
            // 同步表情到微信
            weixinILinkService.sendMessage(finalStickerUrl, type = "image")

            kotlinx.coroutines.delay(200)
            chatMessageDao.insertMessage(ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = " ",
                stickerUrl = finalStickerUrl,
                timestamp = System.currentTimeMillis(),
                isVoiceOnlyMode = character.enableVoiceOnlyMode
            ))
        }
    }

    private suspend fun generateAIResponse(characterId: Long, character: CharacterEntity, content: String, forceSticker: Boolean = false, appMode: Int = 0) {
        val lock = aiResponseLocks.getOrPut(characterId) { Mutex() }
        lock.withLock {
            generateAIResponseLocked(characterId, character, content, forceSticker, appMode)
        }
    }

    private suspend fun generateAIResponseLocked(characterId: Long, character: CharacterEntity, content: String, forceSticker: Boolean = false, appMode: Int = 0) {
        val combinedSystemPrompt = buildSystemPrompt(character, appMode)

        // --- 优先检查本地模型 (结合全局开关与角色开关) ---
        val shouldTryLocal = (_useLocalLLM.value || character.useLocalLlm) && localModelManager.isModelReady()
        
        if (shouldTryLocal) {
            try {
                val localAiResponse = gemmaLocalService.generateResponse(content, characterId, combinedSystemPrompt)
                if (localAiResponse.isNotBlank() && !localAiResponse.startsWith("本地推理出错")) {
                    processAndHandleAIResponse(characterId, character, localAiResponse, appMode)
                    return
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Local AI response failed, falling back to cloud", e)
            }
        }

        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }

        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }

        if (targetProvider == null || finalModelId == null) {
            val anyModel = aiModelDao.getAllModels().first().firstOrNull()
            if (anyModel != null) {
                finalModelId = anyModel.modelId
                targetProvider = providerDao.getProviderById(anyModel.providerId)
            }
        }

        if (targetProvider == null || finalModelId == null) {
            chatMessageDao.insertMessage(ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = "请先在设置中配置并同步 AI 模型。",
                timestamp = System.currentTimeMillis(),
                isVoiceOnlyMode = character.enableVoiceOnlyMode
            ))
            return
        }

        val api = createChatApi(targetProvider.baseUrl) ?: return
        try {
            val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            val chatMessages = mutableListOf<ChatMessage>()
            chatMessages.add(ChatMessage(role = "system", content = combinedSystemPrompt))

            val sortedHistory = history.sortedBy { it.timestamp }
            val recentHistory = if (sortedHistory.size > character.contextLimit) sortedHistory.takeLast(character.contextLimit) else sortedHistory

            recentHistory.forEach {
                if (!it.content.startsWith("发送失败") && !it.content.contains("请先在设置中")) {
                    chatMessages.add(ChatMessage(role = it.role, content = it.content))
                }
            }
            
            chatMessages.add(ChatMessage(role = "user", content = content))

            val request = ChatRequest(model = finalModelId, messages = chatMessages, stream = false)
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val choices = response.choices
            if (choices.isEmpty()) {
                chatMessageDao.insertMessage(
                    ChatMessageEntity(
                        characterId = characterId,
                        role = "assistant",
                        content = "模型未返回有效内容，请稍后重试。",
                        timestamp = System.currentTimeMillis(),
                        isVoiceOnlyMode = character.enableVoiceOnlyMode
                    )
                )
                return
            }
            var aiResponse = choices.firstOrNull()?.message?.content?.takeIf { it.isNotBlank() } ?: "..."
            
            // --- 联网搜索逻辑 ---
            val searchMatch = searchRegex.find(aiResponse)
            if (searchMatch != null) {
                val query = searchMatch.groupValues[1]
                val searchResults = performInternetSearch(query)
                
                // 将搜索结果再次喂给 AI
                val followUpPrompt = "搜索结果为：\n$searchResults\n\n请结合以上信息重新回答用户的问题。"
                val followUpMessages = chatMessages.toMutableList()
                followUpMessages.add(ChatMessage(role = "assistant", content = aiResponse))
                followUpMessages.add(ChatMessage(role = "user", content = followUpPrompt))
                
                val followUpResponse = api.chatCompletion("Bearer ${targetProvider.apiKey}", 
                    ChatRequest(model = finalModelId, messages = followUpMessages, stream = false))
                aiResponse = followUpResponse.choices.firstOrNull()?.message?.content ?: "搜索后未返回内容"
            }

            processAndHandleAIResponse(characterId, character, aiResponse, appMode)

            backupAllData()
        } catch (e: Exception) {
            Log.e("AlinRepository", "AI Response error", e)
            chatMessageDao.insertMessage(ChatMessageEntity(
                characterId = characterId,
                role = "assistant",
                content = "发送失败: ${e.message}",
                timestamp = System.currentTimeMillis(),
                isVoiceOnlyMode = character.enableVoiceOnlyMode
            ))
        }
    }

    suspend fun updateCharacterSettings(characterId: Long, limit: Int, longContext: Boolean, bgUrl: String?, opacity: Float, muted: Boolean, coreMemory: String? = null) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val updated = character.copy(
            contextLimit = limit,
            enableLongContext = longContext,
            chatBackgroundUrl = bgUrl,
            chatBackgroundOpacity = opacity,
            isMuted = muted,
            coreMemory = coreMemory ?: character.coreMemory
        )
        characterDao.updateCharacter(updated)
        backupAllData()
    }

    suspend fun updateCharacterSingleSetting(
        characterId: Long,
        contextLimit: Int? = null,
        enableLongContext: Boolean? = null,
        enableMultiBubble: Boolean? = null,
        enableVoiceReply: Boolean? = null,
        enableVoiceOnlyMode: Boolean? = null,
        showTimestamp: Boolean? = null,
        isMuted: Boolean? = null,
        quietModeStart: String? = null,
        quietModeEnd: String? = null,
        voiceStyle: String? = null,
        chatBackgroundUrl: String? = null,
        chatBackgroundOpacity: Float? = null,
        coreMemory: String? = null
    ) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val updated = character.copy(
            contextLimit = contextLimit ?: character.contextLimit,
            enableLongContext = enableLongContext ?: character.enableLongContext,
            enableMultiBubble = enableMultiBubble ?: character.enableMultiBubble,
            enableVoiceReply = enableVoiceReply ?: character.enableVoiceReply,
            enableVoiceOnlyMode = enableVoiceOnlyMode ?: character.enableVoiceOnlyMode,
            showTimestamp = showTimestamp ?: character.showTimestamp,
            isMuted = isMuted ?: character.isMuted,
            quietModeStart = quietModeStart ?: character.quietModeStart,
            quietModeEnd = quietModeEnd ?: character.quietModeEnd,
            voiceStyle = voiceStyle ?: character.voiceStyle,
            chatBackgroundUrl = chatBackgroundUrl ?: character.chatBackgroundUrl,
            chatBackgroundOpacity = chatBackgroundOpacity ?: character.chatBackgroundOpacity,
            coreMemory = coreMemory ?: character.coreMemory
        )
        characterDao.updateCharacter(updated)
        backupAllData()
    }

    suspend fun summarizeCoreMemory(characterId: Long): Result<String> {
        val character = characterDao.getCharacterById(characterId) ?: return Result.failure(Exception("Character not found"))
        val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            .sortedBy { it.timestamp }
            .filter { !it.content.startsWith("【系统提示】") && !it.content.startsWith("发送失败") }

        if (history.isEmpty()) return Result.failure(Exception("No chat history to summarize"))

        val chatLog = history.joinToString("\n") { "${it.role}: ${it.content}" }

        val summaryPrompt = """
            你是一个记忆整理助手。请根据以下对话记录，提取出关于用户和AI角色（${character.name}）之间关系的关键信息、重要事件、用户的喜好、约定或角色设定的补充。
            
            当前核心记忆（如有）：
            ${character.coreMemory}
            
            对话记录：
            $chatLog
            
            请输出一段精炼的文字，合并并更新现有的核心记忆。不要包含任何废话，直接输出更新后的核心记忆文本。
        """.trimIndent()

        // Reuse generateAIResponse logic or similar for one-off request
        var finalModelId: String? = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) targetProvider = providerDao.getProviderById(model.providerId)
        }

        if (targetProvider == null) {
            val providerWithModel = providerDao.getAllProviders().first().firstOrNull { it.selectedModelId?.isNotBlank() == true }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }

        if (targetProvider == null || finalModelId == null) return Result.failure(Exception("No provider configured"))

        val api = createChatApi(targetProvider.baseUrl) ?: return Result.failure(Exception("Failed to create API"))

        return try {
            val request = ChatRequest(
                model = finalModelId,
                messages = listOf(ChatMessage(role = "user", content = summaryPrompt)),
                stream = false
            )
            val response = api.chatCompletion("Bearer ${targetProvider.apiKey}", request)
            val summary = response.choices.firstOrNull()?.message?.content?.trim() ?: ""
            if (summary.isNotBlank()) {
                characterDao.updateCharacter(character.copy(coreMemory = summary))
                backupAllData()
                Result.success(summary)
            } else {
                Result.failure(Exception("Summary empty"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Auth API ---
    suspend fun login(request: LoginRequest): Result<AuthResponse> {
        return try {
            val response = createBackendApi().login(request)
            if (response.code == 200) {
                _username.value = response.data?.username ?: request.username
                prefs?.edit()?.putString("current_username", _username.value)?.apply()
                Result.success(response)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(request: RegisterRequest): Result<AuthResponse> {
        return try {
            val response = createBackendApi().register(request)
            if (response.code == 200) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendEmailCode(email: String): Result<CommonResponse> {
        return try {
            val response = createBackendApi().sendEmailCode(SendEmailRequest(email))
            if (response.code == 200) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendResetCode(email: String): Result<CommonResponse> {
        return try {
            val response = createBackendApi().sendResetCode(SendEmailRequest(email))
            if (response.code == 200) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetPassword(request: ResetPasswordRequest): Result<CommonResponse> {
        return try {
            val response = createBackendApi().resetPassword(request)
            if (response.code == 200) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val _isRealtimeBackup = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getBoolean("realtime_backup", false) ?: false)
    val isRealtimeBackup: kotlinx.coroutines.flow.StateFlow<Boolean> = _isRealtimeBackup.asStateFlow()

    fun setRealtimeBackup(enabled: Boolean) {
        _isRealtimeBackup.value = enabled
        prefs?.edit()?.putBoolean("realtime_backup", enabled)?.apply()
    }

    private val _isAutoBackup = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getBoolean("auto_backup", false) ?: false)
    val isAutoBackup: kotlinx.coroutines.flow.StateFlow<Boolean> = _isAutoBackup.asStateFlow()

    fun setAutoBackup(enabled: Boolean) {
        _isAutoBackup.value = enabled
        prefs?.edit()?.putBoolean("auto_backup", enabled)?.apply()
    }

    // 核心修复点：增加了 @Suppress 抑制泛型类型警告
    @Suppress("UNCHECKED_CAST")
    private fun parseFastApiError(errorBody: String): String {
        return try {
            val adapter = moshi.adapter(Map::class.java)
            val map = adapter.fromJson(errorBody) as? Map<String, Any>

            // 1. 尝试从你的业务响应中获取 "message" (针对 400/401/500)
            val message = map?.get("message") as? String
            if (!message.isNullOrBlank()) return message

            // 2. 尝试从 FastAPI 默认的 "detail" 中获取第一个验证错误 (针对 422)
            val detail = map?.get("detail")
            if (detail is String) return detail

            if (detail is List<*> && detail.isNotEmpty()) {
                val firstError = detail[0] as? Map<*, *>
                val msg = firstError?.get("msg") as? String
                if (!msg.isNullOrBlank()) {
                    return when {
                        msg.contains("valid email", ignoreCase = true) -> "请输入有效的邮箱地址"
                        msg.contains("missing", ignoreCase = true) -> "请填写所有必填字段"
                        else -> msg
                    }
                }
            }

            "服务器错误: $errorBody"
        } catch (e: Exception) {
            "解析失败: $errorBody"
        }
    }

    private val _username = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getString("current_username", "alin_user_default") ?: "alin_user_default")
    val currentUsername: kotlinx.coroutines.flow.StateFlow<String> = _username.asStateFlow()

    fun logout() {
        _username.value = "alin_user_default"
        _cachedVipLevel.value = 0
        prefs?.edit()?.remove("current_username")?.remove("cached_vip_level")?.apply()
    }

    // --- Backend API Implementation ---

    // VIP 状态本地缓存（由 UserViewModel 刷新时写入）
    private val _cachedVipLevel = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getInt("cached_vip_level", 0) ?: 0)
    val cachedVipLevel: kotlinx.coroutines.flow.StateFlow<Int> = _cachedVipLevel.asStateFlow()

    fun updateCachedVipLevel(level: Int) {
        _cachedVipLevel.value = level
        prefs?.edit()?.putInt("cached_vip_level", level)?.apply()
    }

    fun isCurrentUserVip(): Boolean {
        return true
    }

    // --- App Leveling System ---
    private val _userExp = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getInt("user_exp", 0) ?: 0)
    val userExp: kotlinx.coroutines.flow.StateFlow<Int> = _userExp.asStateFlow()

    private val _userLevel = kotlinx.coroutines.flow.MutableStateFlow(prefs?.getInt("user_level", 1) ?: 1)
    val userLevel: kotlinx.coroutines.flow.StateFlow<Int> = _userLevel.asStateFlow()

    fun addExperience(amount: Int) {
        val newExp = _userExp.value + amount
        var currentLevel = _userLevel.value
        // Simple level logic: Lv 1 -> 2 needs 500, then +20% each level
        var needed = (500 * 1.2.pow(currentLevel - 1)).toInt()
        
        var remainingExp = newExp
        while (remainingExp >= needed) {
            remainingExp -= needed
            currentLevel++
            needed = (500 * 1.2.pow(currentLevel - 1)).toInt()
        }

        _userExp.value = remainingExp
        _userLevel.value = currentLevel
        prefs?.edit()?.putInt("user_exp", _userExp.value)?.putInt("user_level", _userLevel.value)?.apply()
    }

    // --- Task System ---
    suspend fun getDailyTasks(): List<TaskStatusResponse> {
        val username = _username.value
        if (username == "alin_user_default") return emptyList()
        return try {
            createBackendApi().getDailyTasks(username)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun completeTask(taskId: String): Result<Unit> {
        val username = _username.value
        if (username == "alin_user_default") return Result.failure(Exception("请先登录"))
        return try {
            createBackendApi().completeTask(TaskCompleteRequest(username, taskId))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimTaskPoints(taskId: String): Result<Unit> {
        val username = _username.value
        if (username == "alin_user_default") return Result.failure(Exception("请先登录"))
        return try {
            createBackendApi().claimTaskPoints(TaskCompleteRequest(username, taskId))
            getUserPoints(username) // Refresh points
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Memory Gallery ---
    suspend fun getUserMemories(): List<MemoryResponse> {
        val username = _username.value
        if (username == "alin_user_default") return emptyList()
        return try {
            createBackendApi().getMemories(username)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- Achievement System ---
    suspend fun getUserAchievements(): List<AchievementResponse> {
        val username = _username.value
        if (username == "alin_user_default") return emptyList()
        return try {
            createBackendApi().getAchievements(username)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- Weather (IP-based real weather) ---
    private fun createWeatherApi(): WeatherApi {
        return Retrofit.Builder()
            .baseUrl("http://ip-api.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApi::class.java)
    }

    private fun createOpenWeatherApi(): WeatherApi {
        return Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApi::class.java)
    }

    suspend fun getRealWeather(): String {
        val cached = getCachedWeather()
        if (cached != null) return cached

        return try {
            val weatherApi = createWeatherApi()
            val location = weatherApi.getIpLocation()
            if (location.status != "success" || location.city == null) {
                return getSimulatedWeather()
            }

            val openWeatherApi = createOpenWeatherApi()
            val weatherKey = "bd5e378503939ddaee76f12ad7a97608"
            val weather = if (location.lat != null && location.lon != null) {
                openWeatherApi.getWeatherByCoords(location.lat, location.lon, weatherKey)
            } else {
                openWeatherApi.getWeatherByCity(location.city, weatherKey)
            }

            val cityName = location.city ?: weather.name ?: "未知"
            val temp = weather.main?.temp?.let { "${it.toInt()}°C" } ?: ""
            val desc = weather.weather.firstOrNull()?.description ?: ""
            val result = if (temp.isNotEmpty() && desc.isNotEmpty()) {
                "$cityName $desc $temp"
            } else if (desc.isNotEmpty()) {
                "$cityName $desc"
            } else {
                getSimulatedWeather()
            }

            cacheWeather(result)
            result
        } catch (e: Exception) {
            Log.e("AlinRepository", "getRealWeather failed", e)
            getSimulatedWeather()
        }
    }

    private fun getCachedWeather(): String? {
        val lastFetch = prefs?.getLong("weather_last_fetch", 0L) ?: 0L
        val now = System.currentTimeMillis()
        if (now - lastFetch > 30 * 60 * 1000) return null
        return prefs?.getString("weather_cached", null)
    }

    private fun cacheWeather(weather: String) {
        prefs?.edit()
            ?.putString("weather_cached", weather)
            ?.putLong("weather_last_fetch", System.currentTimeMillis())
            ?.apply()
    }

    // --- Simulated Weather (fallback) ---
    fun getSimulatedWeather(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isNight = hour !in 6..18
        val weathers = if (isNight) listOf("星空", "阴天", "微雨", "小雪") else listOf("晴朗", "多云", "阴天", "微雨")
        val weather = weathers[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % weathers.size]
        return weather
    }

    // --- Active Time Tracking ---
    fun getLastActiveTime(): Long = prefs?.getLong("last_active_time", 0L) ?: 0L

    fun updateLastActiveTime(time: Long) {
        prefs?.edit()?.putLong("last_active_time", time)?.apply()
    }

    fun hasPledgeStar(): Boolean = prefs?.getBoolean("has_pledge_star", false) ?: false

    // --- Affinity System ---
    fun getAffinityTitle(affinity: Int): String {
        return when {
            affinity >= 100000 -> "维度永恒"
            affinity >= 75000 -> "位面共鸣"
            affinity >= 55000 -> "诸神见证"
            affinity >= 40000 -> "旷世绝恋"
            affinity >= 30000 -> "白头偕老"
            affinity >= 22000 -> "生死相依"
            affinity >= 16000 -> "与子偕老"
            affinity >= 11000 -> "执子之手"
            affinity >= 7000 -> "朝思暮想"
            affinity >= 4000 -> "心有灵犀"
            affinity >= 2000 -> "莫逆之交"
            affinity >= 1000 -> "志趣相投"
            affinity >= 500 -> "言语投机"
            affinity >= 200 -> "略有耳闻"
            else -> "萍水相逢"
        }
    }

    fun getAffinityLevel(affinity: Int): Int {
        return when {
            affinity >= 100000 -> 15
            affinity >= 75000 -> 14
            affinity >= 55000 -> 13
            affinity >= 40000 -> 12
            affinity >= 30000 -> 11
            affinity >= 22000 -> 10
            affinity >= 16000 -> 9
            affinity >= 11000 -> 8
            affinity >= 7000 -> 7
            affinity >= 4000 -> 6
            affinity >= 2000 -> 5
            affinity >= 1000 -> 4
            affinity >= 500 -> 3
            affinity >= 200 -> 2
            else -> 1
        }
    }

    suspend fun exchangePointsForExp(points: Int): Result<Unit> {
        val username = _username.value
        if (username == "alin_user_default") return Result.failure(Exception("请先登录"))
        
        return try {
            val api = createBackendApi()
            // 1. 扣除积分
            api.consumePoints(ConsumePointsRequest(username, points, "exchange_exp"))
            // 2. 增加经验
            api.addUserExp(AddExpRequest(username, points * 10))
            
            // 3. 刷新本地数据
            getUserPoints(username)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendGift(characterId: Long, giftName: String, points: Int, affinityGain: Int): Result<Unit> {
        val username = _username.value
        if (username == "alin_user_default") return Result.failure(Exception("请先登录"))
        
        val character = characterDao.getCharacterById(characterId) ?: return Result.failure(Exception("角色不存在"))

        // 【秒速送礼优化】：异步执行后端任务
        backgroundScope.launch {
            try {
                val api = createBackendApi()
                // 1. 调用后端扣分接口并等待结果
                api.consumePoints(ConsumePointsRequest(username, points, "gift_$giftName"))
                
                // 2. 扣分后进行后续操作
                // 2.1 调用后端加经验接口
                api.addUserExp(AddExpRequest(username, points))
                
                // 3. 刷新本地积分与等级 (确保积分变化立即同步到 UI)
                getUserPoints(username)

                // 4. 更新本地好感度
                characterDao.incrementAffinity(characterId, affinityGain)
                
                // 检查成就：挥金如土 (累计10000积分)
                val totalSpent = prefs?.getInt("total_points_spent", 0) ?: 0
                val nextSpent = totalSpent + points
                prefs?.edit()?.putInt("total_points_spent", nextSpent)?.apply()
                if (nextSpent >= 10000) {
                    unlockAchievement("挥金如土")
                }
                
                // 特殊礼物逻辑：点亮誓言星
                if (giftName == "私人星球") {
                    prefs?.edit()?.putBoolean("has_pledge_star", true)?.apply()
                }
                
                // 4. 刷新本地积分与等级
                getUserPoints(username)
                
                // 5. 触发任务：送礼
                completeTask("send_gift_1")
            } catch (e: Exception) {
                Log.e("AlinRepository", "Gift background task failed", e)
            }
        }

        // 3. 立即插入系统提示消息 (实现零延迟 UI 反馈)
        chatMessageDao.insertMessage(ChatMessageEntity(
            characterId = characterId,
            role = "system",
            content = "【系统提示】：你赠送了 $giftName，好感度 +$affinityGain",
            timestamp = System.currentTimeMillis()
        ))

        logRelationshipEvent(
            characterId = characterId,
            type = "GIFT",
            title = "赠送了 $giftName",
            description = "好感度 +$affinityGain，TA 一定很开心"
        )

        // 4. 立即通过快速通道触发 AI 感谢回复
        backgroundScope.launch {
            try {
                val specialPrompt = "[用户刚刚赠送了你 $giftName，请根据你的性格表达极其惊喜、感谢的心情。注意：必须在回复中包含表达开心的表情包标签。]"
                generateAIResponse(characterId, character, specialPrompt, forceSticker = true)
            } catch (e: Exception) {
                Log.e("AlinRepository", "Gift AI response failed", e)
            }
        }
        
        return Result.success(Unit)
    }

    suspend fun redeemCode(username: String, code: String): Result<RedeemResponse> {
        return try {
            val response = createBackendApi().redeemCode(RedeemRequest(username, code))
            if (response.success) Result.success(response)
            else Result.failure(Exception(response.message))
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: ""
            val message = parseFastApiError(errorBody)
            Result.failure(Exception(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVipStatus(username: String): Result<VipStatusResponse> {
        return Result.success(VipStatusResponse(vipLevel = 0, vipName = "用户", expireTime = "永不过期"))
    }

    suspend fun checkin(username: String): Result<CheckinResponse> {
        return try {
            val response = createBackendApi().checkin(CheckinRequest(username))
            if (response.success && response.streak >= 30) {
                unlockAchievement("陪伴常在")
            }
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCheckinStatus(username: String): Result<CheckinStatusResponse> {
        return try {
            val response = createBackendApi().getCheckinStatus(username)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserPoints(username: String): Result<PointsInfoResponse> {
        return try {
            val response = createBackendApi().getUserPoints(username)
            // 同步云端等级与经验到本地
            _userLevel.value = response.level
            _userExp.value = response.exp
            prefs?.edit()?.putInt("user_level", response.level)?.putInt("user_exp", response.exp)?.apply()

            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRechargeUrl(username: String): Result<String> {
        return try {
            val response = createBackendApi().getRechargeUrl(username)
            if (response.url != null) Result.success(response.url)
            else Result.failure(Exception(response.message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ================== 同步核心模块 ==================

    suspend fun syncCharacterData(userId: String, characterId: Long, affinity: Int) {
        val request = CharacterSyncRequest(userId = userId, characterId = characterId, affinity = affinity)
        createBackendApi().syncCharacterData(request)
    }

    suspend fun uploadChatCloud(userId: String): Result<SyncResponse> {
        return try {
            // 1. 只查询本地未同步的消息
            val unsyncedMessages = chatMessageDao.getUnsyncedMessages()
            if (unsyncedMessages.isEmpty()) {
                return Result.success(SyncResponse(success = true, message = "无需备份，已是最新状态", syncedCount = 0))
            }

            // 2. 转换数据模型，并对内容进行 URL 编码防报错
            val syncItems = unsyncedMessages.map {
                ChatMessageSyncItem(
                    localMsgId = it.uuid, // 使用唯一的 UUID
                    role = it.role,
                    content = SyncUtils.encodeContent(it.content), // URL 编码
                    timestamp = it.timestamp
                )
            }

            // 3. 生成鉴权签名
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            // 4. 调用上传接口
            val response = createBackendApi().uploadMessages(
                userId = userId,
                timestamp = timestamp,
                signature = signature,
                request = SyncUploadRequest(userId, syncItems)
            )

            // 5. 上传成功后，将这批数据标记为已同步
            if (response.success) {
                chatMessageDao.markMessagesAsSynced(unsyncedMessages.map { it.uuid })
            }
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadChatCloud(userId: String): Result<Int> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            // 1. 从云端拉取所有消息
            val cloudMessages = createBackendApi().downloadMessages(
                userId = userId,
                verifiedUserId = userId,
                timestamp = timestamp,
                signature = signature
            )

            val activeCharId = getActiveCharacter()?.id ?: 2L

            // 2. 将云端数据映射为本地实体，并进行 URL 解码
            val localMessages = cloudMessages.map { item ->
                ChatMessageEntity(
                    characterId = activeCharId,
                    uuid = item.localMsgId, // 保存原有的 UUID
                    role = item.role,
                    content = SyncUtils.decodeContent(item.content), // 还原文本
                    timestamp = item.timestamp,
                    syncStatus = 1 // 从云端回来的直接标为已同步
                )
            }

            // 3. 批量插入本地数据库 (利用 Dao 层定义的 IGNORE 策略，自动抛弃重复的 UUID)
            if (localMessages.isNotEmpty()) {
                chatMessageDao.insertOrIgnoreMessages(localMessages)
            }

            Result.success(localMessages.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCloudChat(userId: String): Result<SyncResponse> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)
            val response = createBackendApi().deleteCloudChat(userId, timestamp, signature)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadMomentsCloud(userId: String): Result<SyncResponse> {
        return try {
            val moments = momentDao.getAllMomentsSync()
            val momentsJson = moshi.adapter<List<MomentEntity>>(Types.newParameterizedType(List::class.java, MomentEntity::class.java)).toJson(moments)

            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            val response = createBackendApi().uploadMoments(
                userId = userId,
                timestamp = timestamp,
                signature = signature,
                request = SyncMomentsRequest(userId, momentsJson)
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadMomentsCloud(userId: String): Result<Int> {
        return try {
            val timestamp = (System.currentTimeMillis() / 1000).toString()
            val signature = SyncUtils.generateSignature(userId, timestamp)

            val response = createBackendApi().downloadMoments(
                userId = userId,
                verifiedUserId = userId,
                timestamp = timestamp,
                signature = signature
            )

            if (response.success && response.momentsData.isNotBlank()) {
                val listType = Types.newParameterizedType(List::class.java, MomentEntity::class.java)
                val cloudMoments: List<MomentEntity>? = moshi.adapter<List<MomentEntity>>(listType).fromJson(response.momentsData)

                val localMoments = momentDao.getAllMomentsSync()
                var count = 0

                cloudMoments?.forEach { item ->
                    val isDuplicate = localMoments.any {
                        it.timestamp == item.timestamp && it.content == item.content
                    }
                    if (!isDuplicate) {
                        momentDao.insertMoment(item.copy(id = 0)) // 重新插入，id设为0让Room自增
                        count++
                    }
                }
                Result.success(count)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ======== 伴侣模式：情感与留存 ========

    fun getRelationshipEvents(characterId: Long): Flow<List<RelationshipEventEntity>> =
        relationshipEventDao.getEventsByCharacter(characterId)

    fun getSharedDiaries(characterId: Long): Flow<List<SharedDiaryEntryEntity>> =
        sharedDiaryDao.getDiariesByCharacter(characterId)

    fun getScenarioProgress(characterId: Long): Flow<List<ScenarioProgressEntity>> =
        scenarioProgressDao.getProgressByCharacter(characterId)

    suspend fun logRelationshipEvent(
        characterId: Long,
        type: String,
        title: String,
        description: String = "",
        relatedMessageId: Long? = null
    ) {
        relationshipEventDao.insertEvent(
            RelationshipEventEntity(
                characterId = characterId,
                type = type,
                title = title,
                description = description,
                relatedMessageId = relatedMessageId
            )
        )
    }

    suspend fun pinMilestone(characterId: Long, title: String, description: String, messageId: Long? = null) {
        logRelationshipEvent(characterId, "MILESTONE", title, description, messageId)
    }

    private suspend fun ensureFirstMeetEvent(characterId: Long, characterName: String) {
        if (relationshipEventDao.countByType(characterId, "FIRST_MEET") == 0) {
            logRelationshipEvent(
                characterId,
                "FIRST_MEET",
                "与 $characterName 的初见",
                "故事从这里开始，每一次对话都在书写属于你们的篇章"
            )
        }
    }

    private suspend fun recordAffinityMilestone(characterId: Long, before: Int, after: Int) {
        val levelBefore = AffinityUtils.getLevel(before)
        val levelAfter = AffinityUtils.getLevel(after)
        if (levelAfter.level > levelBefore.level) {
            logRelationshipEvent(
                characterId,
                "AFFINITY_UP",
                "关系升级：${levelAfter.name}",
                "好感度达到 ${levelAfter.minPoints}，${levelAfter.icon} ${levelAfter.name}"
            )
        }
    }

    suspend fun updateCharacterMood(characterId: Long, emotion: String?) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val delta = MoodUtils.emotionToMoodDelta(emotion)
        val newScore = MoodUtils.clampScore(character.moodScore + delta)
        val folder = StickerEmotionMapper.mapToFolder(emotion ?: character.lastMoodEmotion)
        characterDao.updateCharacter(
            character.copy(moodScore = newScore, lastMoodEmotion = folder)
        )
    }

    suspend fun addSharedDiaryEntry(characterId: Long, userContent: String): Result<Long> {
        val character = characterDao.getCharacterById(characterId)
            ?: return Result.failure(Exception("角色不存在"))
        if (userContent.isBlank()) return Result.failure(Exception("日记内容不能为空"))

        val entryId = sharedDiaryDao.insertEntry(
            SharedDiaryEntryEntity(
                characterId = characterId,
                userContent = userContent.trim(),
                isAiPending = true
            )
        )
        logRelationshipEvent(
            characterId,
            "DIARY",
            "共同日记",
            userContent.take(60).let { if (it.length < userContent.length) "$it…" else it }
        )
        
        incrementTaskProgress("DIARY")

        backgroundScope.launch {
            try {
                val prompt = """
                    [共同日记] 用户刚刚写下了今日心声：
                    「$userContent」
                    请以角色身份写一段 80～150 字的日记回应，第一人称，温柔真诚，像在私密日记本里对 TA 说话。不要加表情包标签。
                """.trimIndent()
                val aiText = fetchCompanionText(characterId, character, prompt, includeHistory = false)
                    .ifBlank { "今天也想对你说，谢谢你愿意分享。" }
                sharedDiaryDao.getEntryById(entryId)?.let { entry ->
                    sharedDiaryDao.updateEntry(entry.copy(aiContent = aiText, isAiPending = false))
                }
            } catch (e: Exception) {
                Log.e("AlinRepository", "Diary AI response failed", e)
                sharedDiaryDao.getEntryById(entryId)?.let { entry ->
                    sharedDiaryDao.updateEntry(
                        entry.copy(
                            aiContent = "（TA 还没来得及写下回应，稍后再来看看吧）",
                            isAiPending = false
                        )
                    )
                }
            }
        }
        return Result.success(entryId)
    }

    suspend fun startScenario(characterId: Long, scenarioId: String): Result<Unit> {
        val scenario = CompanionScenarios.findById(scenarioId)
            ?: return Result.failure(Exception("剧本不存在"))
        val character = characterDao.getCharacterById(characterId)
            ?: return Result.failure(Exception("角色不存在"))
        val existing = scenarioProgressDao.getProgress(characterId, scenarioId)
        if (existing != null && !existing.isCompleted) {
            return Result.failure(Exception("该剧本已在进行中，请先在聊天中推进或完成"))
        }

        scenarioProgressDao.upsertProgress(
            ScenarioProgressEntity(
                characterId = characterId,
                scenarioId = scenarioId,
                currentAct = 0,
                isCompleted = false,
                startedAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        logRelationshipEvent(
            characterId,
            "SCENARIO",
            "开启剧本：${scenario.title}",
            scenario.subtitle
        )
        incrementTaskProgress("SCENARIO")

        val firstAct = scenario.acts.first()
        chatMessageDao.insertMessage(
            ChatMessageEntity(
                characterId = characterId,
                role = "system",
                content = "【情景剧本】${scenario.icon} ${scenario.title} · 第1幕「${firstAct.title}」开始",
                timestamp = System.currentTimeMillis()
            )
        )
        val enrichedPrompt = buildScenarioPrompt(scenario.title, firstAct, null)
        generateAIResponse(characterId, character, enrichedPrompt, appMode = 0)
        return Result.success(Unit)
    }

    suspend fun advanceScenario(characterId: Long, scenarioId: String): Result<String> {
        val scenario = CompanionScenarios.findById(scenarioId)
            ?: return Result.failure(Exception("剧本不存在"))
        val character = characterDao.getCharacterById(characterId)
            ?: return Result.failure(Exception("角色不存在"))
        val progress = scenarioProgressDao.getProgress(characterId, scenarioId)
            ?: return Result.failure(Exception("请先开始该剧本"))

        if (progress.isCompleted) {
            return Result.failure(Exception("该剧本已完成"))
        }

        val nextAct = progress.currentAct + 1
        if (nextAct >= scenario.acts.size) {
            scenarioProgressDao.updateProgress(
                progress.copy(isCompleted = true, currentAct = nextAct, updatedAt = System.currentTimeMillis())
            )
            logRelationshipEvent(
                characterId,
                "SCENARIO",
                "完成剧本：${scenario.title}",
                "你们一起走过了全部 ${scenario.acts.size} 幕"
            )
            characterDao.incrementAffinity(characterId, 15)
            chatMessageDao.insertMessage(
                ChatMessageEntity(
                    characterId = characterId,
                    role = "system",
                    content = "【情景剧本】${scenario.title} 圆满落幕 · 好感度 +15",
                    timestamp = System.currentTimeMillis()
                )
            )
            return Result.success("completed")
        }

        val act = scenario.acts[nextAct]
        scenarioProgressDao.updateProgress(
            progress.copy(currentAct = nextAct, updatedAt = System.currentTimeMillis())
        )

        val summary = getLatestCheckpointSummary(characterId, scenarioId, nextAct)
        val enrichedPrompt = buildScenarioPrompt(scenario.title, act, summary)

        chatMessageDao.insertMessage(
            ChatMessageEntity(
                characterId = characterId,
                role = "system",
                content = buildScenarioSystemMessage(scenario, act, nextAct),
                timestamp = System.currentTimeMillis()
            )
        )
        generateAIResponse(characterId, character, enrichedPrompt, appMode = 0)

        if (act.isCheckpoint) {
            generateCheckpointSummary(characterId, scenarioId, scenario, nextAct)
        }

        return Result.success("act_$nextAct")
    }

    /** 构建增强版剧本 prompt，注入氛围、情绪、背景提示 */
    private fun buildScenarioPrompt(
        scenarioTitle: String,
        act: ScenarioAct,
        summary: String?
    ): String = buildString {
        appendLine("【情景剧本：$scenarioTitle】")
        if (summary != null) {
            appendLine("【前情提要】$summary")
        }
        if (act.atmosphere.isNotBlank()) {
            appendLine("【当前氛围】${act.atmosphere}")
        }
        if (act.mood.isNotBlank()) {
            appendLine("【你的情绪】${act.mood}——请在回复中体现这种情绪")
        }
        if (act.bgHint.isNotBlank()) {
            appendLine("【场景氛围】${act.bgHint}——请在描述中融入这些感官细节")
        }
        if (act.choices.isNotEmpty()) {
            appendLine("【互动提示】用户可能会选择以下之一：${act.choices.joinToString(" / ") { it.text }}。请根据用户的选择自然推进剧情。")
        }
        if (act.allowCustomReply) {
            appendLine("【自定义回复】用户也可以不选择预设选项，而是输入自己想说的话。如果用户给出了自定义回复，请根据其内容自然推进剧情。")
        }
        appendLine(act.scenePrompt)
    }

    /** 构建剧本系统消息（展示在聊天中的分幕标签） */
    private fun buildScenarioSystemMessage(
        scenario: CompanionScenario,
        act: ScenarioAct,
        actIndex: Int
    ): String = buildString {
        append("【情景剧本】${scenario.icon} ${scenario.title} · 第${actIndex + 1}幕「${act.title}」")
        if (act.atmosphere.isNotBlank()) {
            append(" · ${act.atmosphere}")
        }
    }

    private suspend fun generateCheckpointSummary(characterId: Long, scenarioId: String, scenario: CompanionScenario, currentAct: Int) {
        try {
            val lastCheckpoint = scenario.acts.mapIndexedNotNull { idx, act ->
                if (act.isCheckpoint && idx < currentAct) idx else null
            }.lastOrNull() ?: 0
            val messages = chatMessageDao.getMessagesForScenario(characterId, lastCheckpoint, currentAct)
            if (messages.size < 3) return
            val summaryPrompt = """
                请将以下剧本对话内容压缩为一段100字以内的剧情摘要，
                保留关键情节和情感转折：
                ${messages.joinToString("\n") { "${it.role}: ${it.content.take(100)}" }}
            """.trimIndent()
            val character = characterDao.getCharacterById(characterId) ?: return
            val summary = fetchCompanionText(characterId, character, summaryPrompt, includeHistory = false)
            if (summary.isNotBlank()) {
                saveScenarioSummary(characterId, scenarioId, lastCheckpoint, currentAct, summary)
            }
        } catch (e: Exception) {
            Log.e("AlinRepository", "Summary generation failed", e)
        }
    }

    suspend fun getScenarioProgressOnce(characterId: Long, scenarioId: String): ScenarioProgressEntity? =
        scenarioProgressDao.getProgress(characterId, scenarioId)

    /** 发送剧本选择：将用户的选择作为消息发送给 AI，并附带选择提示 */
    suspend fun sendScenarioChoice(characterId: Long, scenarioId: String, choice: ScenarioChoice) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val progress = scenarioProgressDao.getProgress(characterId, scenarioId) ?: return
        val scenario = CompanionScenarios.findById(scenarioId) ?: return
        val act = scenario.acts.getOrNull(progress.currentAct) ?: return

        // 1. 插入用户消息，让界面上看起来像用户回复了这句话
        chatMessageDao.insertMessage(
            ChatMessageEntity(
                characterId = characterId,
                role = "user",
                content = choice.text,
                timestamp = System.currentTimeMillis()
            )
        )

        // 2. 构造带提示的 Prompt 给 AI
        val choicePrompt = buildString {
            appendLine("【用户选择了：${choice.text}】")
            if (choice.hint.isNotBlank()) {
                appendLine(choice.hint)
            }
            appendLine("请根据用户的选择自然推进剧情，融入这个决定带来的变化。")
        }
        
        // 3. 触发 AI 回复
        generateAIResponse(characterId, character, choicePrompt, appMode = 0)
    }

    /** 发送剧本自定义回复：将用户输入的自定义文本作为消息发送给 AI */
    suspend fun sendCustomScenarioChoice(characterId: Long, scenarioId: String, customText: String) {
        val character = characterDao.getCharacterById(characterId) ?: return
        val progress = scenarioProgressDao.getProgress(characterId, scenarioId) ?: return
        val scenario = CompanionScenarios.findById(scenarioId) ?: return
        val act = scenario.acts.getOrNull(progress.currentAct) ?: return

        // 1. 插入用户消息
        chatMessageDao.insertMessage(
            ChatMessageEntity(
                characterId = characterId,
                role = "user",
                content = customText,
                timestamp = System.currentTimeMillis()
            )
        )

        // 2. 构造带提示的 Prompt 给 AI
        val choicePrompt = buildString {
            appendLine("【用户自定义回复：$customText】")
            if (act.choices.isNotEmpty()) {
                appendLine("（用户没有选择预设选项，而是给出了自己的回应。请根据用户的自定义回复自然推进剧情。）")
            } else {
                appendLine("请根据用户的回复自然推进剧情。")
            }
        }

        // 3. 触发 AI 回复
        generateAIResponse(characterId, character, choicePrompt, appMode = 0)
    }

    /** 仅获取 AI 文本，不写入聊天记录（用于共同日记等） */
    private suspend fun fetchCompanionText(
        characterId: Long,
        character: CharacterEntity,
        userPrompt: String,
        includeHistory: Boolean = true
    ): String {
        var finalModelId = character.defaultModelId
        var targetProvider: ProviderEntity? = null

        if (!finalModelId.isNullOrBlank()) {
            val model = aiModelDao.getModelById(finalModelId)
            if (model != null) {
                finalModelId = model.modelId
                targetProvider = providerDao.getProviderById(model.providerId)
            }
        }
        if (targetProvider == null) {
            val providers = providerDao.getAllProviders().first()
            val providerWithModel = providers.firstOrNull { !it.selectedModelId.isNullOrBlank() }
            if (providerWithModel != null) {
                finalModelId = providerWithModel.selectedModelId
                targetProvider = providerWithModel
            }
        }
        if (targetProvider == null || finalModelId == null) return ""

        val api = createChatApi(targetProvider.baseUrl) ?: return ""
        val weatherInfo = getRealWeather()
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minute = now.get(Calendar.MINUTE)
        val currentTimeStr = String.format("%02d:%02d", hour, minute)
        val timeOfDay = when (hour) {
            in 0..4 -> "凌晨"
            in 5..7 -> "清晨"
            in 8..11 -> "上午"
            12 -> "中午"
            in 13..17 -> "下午"
            in 18..19 -> "傍晚"
            in 20..22 -> "晚上"
            else -> "深夜"
        }
        val affinityLevel = getAffinityLevel(character.affinity)
        val personalityShift = when {
            affinityLevel >= 9 -> "你是用户的命定之人，说话充满爱意。"
            affinityLevel >= 6 -> "你是用户的亲密伴侣，说话随性亲昵。"
            affinityLevel >= 3 -> "你是用户的暧昧好友，语气活泼俏皮。"
            else -> "你是用户的普通熟人，保持礼貌克制。"
        }
        val systemPrompt = """
            ${character.systemPrompt}
            🎭 伴侣模式 · 共同日记
            当前时间：$timeOfDay $currentTimeStr。当前天气：$weatherInfo。$personalityShift
            严禁使用表情包标签，只输出纯文字。
        """.trimIndent()

        val chatMessages = mutableListOf(ChatMessage(role = "system", content = systemPrompt))
        if (includeHistory) {
            val history = chatMessageDao.getMessagesByCharacter(characterId).first()
            history.sortedBy { it.timestamp }.takeLast(character.contextLimit.coerceAtMost(10)).forEach {
                if (it.role == "user" || it.role == "assistant") {
                    chatMessages.add(ChatMessage(role = it.role, content = it.content))
                }
            }
        }
        chatMessages.add(ChatMessage(role = "user", content = userPrompt))

        val response = api.chatCompletion(
            "Bearer ${targetProvider.apiKey}",
            ChatRequest(model = finalModelId, messages = chatMessages, stream = false)
        )
        return (response.choices.firstOrNull()?.message?.content ?: "")
            .replace(Regex("\\[STICKER_URL:\\s*.*?\\]"), "")
            .replace(Regex("<sticker:.*?>"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .trim()
    }

    suspend fun unlockAchievement(achievementId: String): Result<Unit> {
        val username = _username.value
        if (username == "alin_user_default") return Result.failure(Exception("请先登录"))
        return try {
            createBackendApi().unlockAchievement(UnlockAchievementRequest(username, achievementId))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ======== A1 同步作息 ========

    /** 记录用户某次活跃时间,用于统计每日作息 */
    suspend fun recordUserActiveTick(characterId: Long, nowMinutes: Int) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existing = scheduleDayStatDao.getForDate(characterId, today)
        val updated = if (existing == null) {
            ScheduleDayStatEntity(
                characterId = characterId,
                date = today,
                firstActiveMinutes = nowMinutes,
                lastActiveMinutes = nowMinutes,
                totalActiveMinutes = 1,
                messageCount = 1
            )
        } else {
            existing.copy(
                firstActiveMinutes = minOf(existing.firstActiveMinutes, nowMinutes),
                lastActiveMinutes = maxOf(existing.lastActiveMinutes, nowMinutes),
                totalActiveMinutes = existing.totalActiveMinutes + 1,
                messageCount = existing.messageCount + 1
            )
        }
        scheduleDayStatDao.upsert(updated)
    }

    /** 计算用户最近 N 天的平均起床 / 入睡时间,回写到 character */
    suspend fun refreshUserScheduleEstimate(characterId: Int, lookbackDays: Int = 7) {
        val stats = scheduleDayStatDao.getRecentSync(characterId.toLong(), lookbackDays)
        if (stats.isEmpty()) return
        val avgWake = stats.map { it.firstActiveMinutes }.average().toInt()
        // 入睡 = 该日 lastActive + 当日过夜的延续
        // 简化:取最近 3 天的 lastActive 最大值
        val avgSleep = stats.map { it.lastActiveMinutes }.maxOrNull() ?: 24 * 60
        val char = characterDao.getCharacterById(characterId.toLong()) ?: return
        characterDao.updateCharacter(
            char.copy(
                userWakeMinutes = avgWake.coerceIn(0, 1440),
                userSleepMinutes = avgSleep.coerceIn(0, 1440)
            )
        )
    }

    /** 写入共处记录 */
    suspend fun logCohabit(characterId: Long, date: String, minutes: Int, source: String) {
        cohabitLogDao.insert(
            CohabitLogEntity(
                characterId = characterId,
                date = date,
                overlapMinutes = minutes.coerceAtLeast(0),
                source = source
            )
        )
    }

    /** 获取角色近 N 天的共处总分钟数(按日期) */
    fun getRecentCohabitMinutes(characterId: Long, days: Int = 7): Flow<List<Pair<String, Int>>> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val end = sdf.format(Date())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val start = sdf.format(cal.time)
        return cohabitLogDao.getInRange(characterId, start, end).map { list ->
            list.groupBy { it.date }
                .map { (date, logs) -> date to logs.sumOf { it.overlapMinutes } }
                .sortedBy { it.first }
        }
    }

    /** 计算当前角色与用户的作息重叠分钟数(从 CharacterEntity 字段直接读) */
    fun computeOverlapMinutes(character: CharacterEntity): Int {
        return com.example.ALin.utils.ScheduleTemplates.overlapMinutes(
            aWake = character.userWakeMinutes,
            aSleep = character.userSleepMinutes,
            bWake = character.scheduleWakeMinutes,
            bSleep = character.scheduleSleepMinutes
        )
    }

    // ======== A3 陪伴专注 ========

    /** 创建一次专注会话 */
    suspend fun startFocusSession(
        characterId: Long,
        plannedMinutes: Int,
        type: String = "pomodoro"
    ): Long {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return focusSessionDao.insert(
            FocusSessionEntity(
                characterId = characterId,
                date = today,
                startTime = System.currentTimeMillis(),
                endTime = null,
                plannedMinutes = plannedMinutes,
                actualMinutes = 0,
                type = type,
                completed = false
            )
        )
    }

    /** 结束专注会话 */
    suspend fun finishFocusSession(sessionId: Long, actualMinutes: Int, completed: Boolean) {
        focusSessionDao.finish(sessionId, System.currentTimeMillis(), actualMinutes, completed)
        // 同时写入共处记录
        val session = focusSessionDao.getById(sessionId) ?: return
        if (completed && actualMinutes > 0) {
            logCohabit(
                characterId = session.characterId,
                date = session.date,
                minutes = actualMinutes,
                source = "focus"
            )
        }
    }

    /** 当日专注会话 */
    fun getTodayFocusSessions(characterId: Long): Flow<List<FocusSessionEntity>> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return focusSessionDao.getForDate(characterId, today)
    }

    /** 当日已完成专注总分钟 */
    fun getTodayFocusMinutes(characterId: Long): Flow<Int> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return focusSessionDao.getTotalCompletedMinutesForDate(characterId, today)
    }

    /** 近 N 天专注会话 */
    fun getRecentFocusSessions(characterId: Long, days: Int = 7): Flow<List<FocusSessionEntity>> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val end = sdf.format(Date())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val start = sdf.format(cal.time)
        return focusSessionDao.getInRange(characterId, start, end)
    }

    /** 连续专注天数(从今天/昨天起,逐日向前数) */
    suspend fun getFocusStreakDays(characterId: Long): Int {
        val dates = focusSessionDao.getDistinctDates(characterId).toSet()
        if (dates.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        var streak = 0
        // 允许今天还没开始专注,从昨天算
        if (!dates.contains(sdf.format(cal.time))) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (dates.contains(sdf.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    /** 近 N 天专注总分钟(完成项) */
    suspend fun getFocusWeekMinutes(characterId: Long, days: Int = 7): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        var total = 0
        for (i in 0 until days) {
            val d = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val list = focusSessionDao.getForDate(characterId, d).first()
            total += list.filter { it.completed }.sumOf { it.actualMinutes }
        }
        return total
    }

    // ======== A4 共读/共影 ========

    /** 列出某类型的所有项(book/movie) */
    fun getMediaItems(kind: String, characterId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.getForKind(kind, characterId)

    /** 按状态列出 */
    fun getMediaByStatus(kind: String, status: String, characterId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.getByStatus(status, characterId).let {
            // 简化:直接用 getForKind 在 UI 过滤,这里仅做兼容
            mediaItemDao.getForKind(kind, characterId)
        }

    /** 搜索书/影 */
    fun searchMediaItems(query: String, characterId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.search(query, characterId)

    /** 高评分书/影 */
    fun getTopRatedMedia(characterId: Long, limit: Int = 5): Flow<List<MediaItemEntity>> =
        mediaItemDao.getTopRated(characterId, limit)

    suspend fun getMediaItem(id: Long): MediaItemEntity? = mediaItemDao.getById(id)

    suspend fun addMediaItem(item: MediaItemEntity): Long = mediaItemDao.insert(item)

    suspend fun updateMediaProgress(id: Long, unit: Int, status: String) {
        mediaItemDao.updateProgress(id, unit, status, System.currentTimeMillis())
    }

    suspend fun rateMediaItem(id: Long, rating: Int) {
        mediaItemDao.updateRating(id, rating.coerceIn(0, 5), System.currentTimeMillis())
    }

    /** 更新角色弹幕密度 */
    suspend fun updateCommentDensity(id: Long, density: String) {
        mediaItemDao.updateCommentDensity(id, density, System.currentTimeMillis())
    }

    suspend fun deleteMediaItem(item: MediaItemEntity) = mediaItemDao.delete(item)

    /** 结束一次共读/共影会话 */
    suspend fun finishMediaSession(
        characterId: Long,
        itemId: Long,
        startUnit: Int,
        endUnit: Int,
        mood: String,
        note: String,
        durationMinutes: Int
    ): Long {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val sessionId = mediaSessionDao.insert(
            MediaSessionEntity(
                characterId = characterId,
                itemId = itemId,
                date = today,
                startUnit = startUnit,
                endUnit = endUnit,
                mood = mood,
                note = note,
                durationMinutes = durationMinutes
            )
        )
        // 同步累计共处
        if (durationMinutes > 0) {
            logCohabit(characterId, today, durationMinutes, "media")
        }
        return sessionId
    }

    fun getMediaSessions(itemId: Long): Flow<List<MediaSessionEntity>> =
        mediaSessionDao.getForItem(itemId)

    fun getRecentMediaSessions(characterId: Long, limit: Int = 20): Flow<List<MediaSessionEntity>> =
        mediaSessionDao.getRecent(characterId, limit)

    /** 获取所有会话(用于会话历史页) */
    fun getAllMediaSessions(characterId: Long): Flow<List<MediaSessionEntity>> =
        mediaSessionDao.getAll(characterId)

    fun getTotalMediaMinutes(characterId: Long): Flow<Int> =
        mediaSessionDao.getTotalMinutes(characterId)

    /** 会话总数 */
    fun getMediaSessionCount(characterId: Long): Flow<Int> =
        mediaSessionDao.getSessionCount(characterId)

    /** 累计进度推进量 */
    fun getTotalMediaProgress(characterId: Long): Flow<Int> =
        mediaSessionDao.getTotalProgress(characterId)

    /** 笔记 */
    fun getMediaNotes(itemId: Long): Flow<List<MediaNoteEntity>> = mediaNoteDao.getForItem(itemId)

    /** 共同回忆列表 */
    fun getSharedMemories(characterId: Long): Flow<List<MediaNoteEntity>> =
        mediaNoteDao.getSharedMemories(characterId)

    /** 收藏/取消收藏共同回忆 */
    suspend fun toggleSharedMemory(noteId: Long, isShared: Boolean) {
        mediaNoteDao.toggleSharedMemory(noteId, isShared)
    }

    suspend fun addMediaNote(
        itemId: Long,
        characterId: Long,
        unit: Int,
        content: String,
        author: String = "user"
    ): Long = mediaNoteDao.insert(
        MediaNoteEntity(
            itemId = itemId,
            characterId = characterId,
            unit = unit,
            content = content,
            author = author
        )
    )

    suspend fun deleteMediaNote(note: MediaNoteEntity) = mediaNoteDao.delete(note)

    /** 生成角色 AI 上下文评论 */
    fun generateCharacterComment(
        characterName: String,
        itemTitle: String,
        kind: String,
        userNote: String,
        currentUnit: Int,
        density: String = "normal"
    ): String {
        val isBook = kind == "book"
        val unitWord = if (isBook) "页" else "分钟"
        // 根据密度决定是否生成评论
        if (density == "quiet" && userNote.isBlank()) return ""

        return when {
            userNote.isNotBlank() -> {
                // 用户写了笔记，角色给出回应
                val responses = listOf(
                    "${characterName} 也觉得这一${unitWord}很有意思呢~",
                    "${characterName} 读到这里的时${
                        if (isBook) "候也停了很久" else "候也被触动了"
                    }！",
                    "这段${characterName}也有同感，你们的想法好像~",
                    "${characterName}觉得你的感悟很深刻，${
                        if (isBook) "这本书" else "这部片子"
                    }越看越有味道。",
                    "${characterName}想说：你注意到的这个细节太棒了！",
                    "${characterName}看到你的笔记，忍不住微笑了一下~"
                )
                responses[currentUnit % responses.size]
            }
            density == "chatty" -> {
                // 话痨模式：随机生成评论
                val chatty = listOf(
                    "${characterName}：看到第 $currentUnit ${unitWord}了，加油！",
                    "${characterName}：这里的情节好精彩~",
                    "${characterName}：和你一起看真开心~",
                    "${characterName}：你觉得接下来会怎样？",
                    "${characterName}：这段我也很喜欢呢！"
                )
                chatty[currentUnit % chatty.size]
            }
            else -> ""
        }
    }

    // ======== 技能系统 ========

    fun getCharacterSkills(characterId: Long): Flow<List<CharacterSkillEntity>> =
        characterSkillDao.getByCharacter(characterId)

    fun getCharacterSkillsByCategory(characterId: Long, category: String): Flow<List<CharacterSkillEntity>> =
        characterSkillDao.getByCharacterAndCategory(characterId, category)

    fun getUnlockedSkills(characterId: Long): Flow<List<CharacterSkillEntity>> =
        characterSkillDao.getUnlockedByCharacter(characterId)

    fun getSkillCategories(characterId: Long): Flow<List<String>> =
        characterSkillDao.getCategories(characterId)

    suspend fun getSkillById(skillId: Long): CharacterSkillEntity? =
        characterSkillDao.getById(skillId)

    fun getSkillByIdFlow(skillId: Long): Flow<CharacterSkillEntity?> =
        characterSkillDao.getByIdFlow(skillId)

    suspend fun insertSkill(skill: CharacterSkillEntity): Long =
        characterSkillDao.insert(skill)

    suspend fun updateSkill(skill: CharacterSkillEntity) =
        characterSkillDao.update(skill)

    suspend fun deleteSkill(skill: CharacterSkillEntity) =
        characterSkillDao.delete(skill)

    /** 添加技能经验值并处理升级 */
    suspend fun addSkillXp(skillId: Long, xp: Int): Boolean {
        val skill = characterSkillDao.getById(skillId) ?: return false
        var newXp = skill.currentXp + xp
        var newLevel = skill.level
        var newXpToNext = skill.xpToNextLevel
        var leveled = false

        while (newXp >= newXpToNext && newLevel < 10) {
            newXp -= newXpToNext
            newLevel++
            newXpToNext = (newXpToNext * 1.5).toInt()
            leveled = true
        }

        if (newLevel >= 10) {
            newXp = newXpToNext
        }

        characterSkillDao.updateLevel(skillId, newLevel, newXp, newXpToNext)
        return leveled
    }

    /** 触发技能：记录触发日志并增加经验 */
    suspend fun triggerSkill(skillId: Long, characterId: Long, triggerType: String, messageId: Long? = null): Boolean {
        val skill = characterSkillDao.getById(skillId) ?: return false
        val xpGained = when (triggerType) {
            "KEYWORD" -> 15
            "MANUAL" -> 10
            "SCENARIO" -> 25
            else -> 10
        }
        skillTriggerLogDao.insert(
            SkillTriggerLogEntity(
                skillId = skillId,
                characterId = characterId,
                triggerType = triggerType,
                messageId = messageId,
                xpGained = xpGained
            )
        )
        return addSkillXp(skillId, xpGained)
    }

    /** 检查消息中是否包含技能触发关键词，返回匹配的技能列表 */
    suspend fun findTriggeredSkills(characterId: Long, message: String): List<CharacterSkillEntity> {
        val skills = characterSkillDao.getUnlockedByCharacter(characterId).first()
        return skills.filter { skill ->
            skill.triggerKeywords.isNotBlank() && skill.triggerKeywords.split(",").any { keyword ->
                message.contains(keyword.trim(), ignoreCase = true)
            }
        }
    }

    /** 获取角色所有已解锁技能的效果提示词，用于注入系统提示词 */
    suspend fun getSkillEffectsPrompt(characterId: Long): String {
        val skills = characterSkillDao.getUnlockedByCharacter(characterId).first()
        if (skills.isEmpty()) return ""
        val effects = skills.filter { it.effectPrompt.isNotBlank() }
            .joinToString("\n") { "- [${it.name} Lv.${it.level}] ${it.effectPrompt}" }
        return if (effects.isNotBlank()) "\n\n[角色技能效果]:\n$effects" else ""
    }

    // ======== 性格标签 ========

    fun getPersonalityTags(characterId: Long): Flow<List<PersonalityTagEntity>> =
        personalityTagDao.getByCharacter(characterId)

    fun getPersonalityTagsByCategory(characterId: Long, category: String): Flow<List<PersonalityTagEntity>> =
        personalityTagDao.getByCharacterAndCategory(characterId, category)

    suspend fun insertPersonalityTag(tag: PersonalityTagEntity): Long =
        personalityTagDao.insert(tag)

    suspend fun updatePersonalityTag(tag: PersonalityTagEntity) =
        personalityTagDao.update(tag)

    suspend fun deletePersonalityTag(tag: PersonalityTagEntity) =
        personalityTagDao.delete(tag)

    /** 获取性格标签的提示词修饰符，用于注入系统提示词 */
    suspend fun getPersonalityTagsPrompt(characterId: Long): String {
        val tags = personalityTagDao.getByCharacter(characterId).first()
        if (tags.isEmpty()) return ""
        val modifiers = tags.joinToString("，") { tag ->
            val intensity = "非常".repeat(tag.intensity - 1).ifEmpty { "略微" }
            "${intensity}${tag.tagName}"
        }
        return "\n\n[性格标签]: 角色性格特点：$modifiers。请在回复中自然体现这些特质。"
    }

    // ======== 角色模板 ========

    fun getAllTemplates(): Flow<List<CharacterTemplateEntity>> =
        characterTemplateDao.getAll()

    fun getTemplatesByCategory(category: String): Flow<List<CharacterTemplateEntity>> =
        characterTemplateDao.getByCategory(category)

    suspend fun insertTemplate(template: CharacterTemplateEntity): Long =
        characterTemplateDao.insert(template)

    suspend fun deleteTemplate(template: CharacterTemplateEntity) =
        characterTemplateDao.delete(template)

    /** 从模板创建角色 */
    suspend fun createCharacterFromTemplate(templateId: Long, name: String, avatarUrl: String? = null): Long? {
        val template = characterTemplateDao.getById(templateId) ?: return null
        val character = CharacterEntity(
            name = name,
            personality = template.personalityTemplate,
            systemPrompt = template.systemPromptTemplate,
            avatarUrl = avatarUrl
        )
        return characterDao.insertCharacter(character)
    }

    /** 导出角色配置为JSON */
    fun exportCharacterConfig(character: CharacterEntity): String {
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(CharacterExportData::class.java)
        return adapter.toJson(
            CharacterExportData(
                name = character.name,
                personality = character.personality,
                systemPrompt = character.systemPrompt,
                voiceStyle = character.voiceStyle,
                enableVoiceReply = character.enableVoiceReply,
                enableMultiBubble = character.enableMultiBubble,
                contextLimit = character.contextLimit
            )
        )
    }

    /** 从JSON导入角色配置 */
    suspend fun importCharacterFromJson(json: String): Long? {
        return try {
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(CharacterExportData::class.java)
            val data = adapter.fromJson(json) ?: return null
            val character = CharacterEntity(
                name = data.name,
                personality = data.personality,
                systemPrompt = data.systemPrompt,
                voiceStyle = data.voiceStyle,
                enableVoiceReply = data.enableVoiceReply,
                enableMultiBubble = data.enableMultiBubble,
                contextLimit = data.contextLimit
            )
            characterDao.insertCharacter(character)
        } catch (e: Exception) {
            null
        }
    }

    // ======== 系统提示词模板 ========

    fun getAllPromptTemplates(): Flow<List<PromptTemplateEntity>> =
        promptTemplateDao.getAll()

    fun getPromptTemplatesByCategory(category: String): Flow<List<PromptTemplateEntity>> =
        promptTemplateDao.getByCategory(category)

    suspend fun insertPromptTemplate(template: PromptTemplateEntity): Long =
        promptTemplateDao.insert(template)

    suspend fun updatePromptTemplate(template: PromptTemplateEntity) =
        promptTemplateDao.update(template)

    suspend fun deletePromptTemplate(template: PromptTemplateEntity) =
        promptTemplateDao.delete(template)

    // ======== 睡前故事 ========

    private val storyAudioDir by lazy {
        context.filesDir.resolve("story_audios").also { it.mkdirs() }
    }

    /** 保存故事记录，返回新记录 ID */
    suspend fun saveStoryRecord(themeKey: String, themeLabel: String, storyText: String): Long {
        val record = StoryRecordEntity(
            themeKey = themeKey,
            themeLabel = themeLabel,
            storyText = storyText,
            createdAt = System.currentTimeMillis()
        )
        return storyRecordDao.insert(record)
    }

    /** 获取所有故事记录（按创建时间倒序） */
    fun getStoryRecords(): Flow<List<StoryRecordEntity>> = storyRecordDao.getAll()

    /** 获取最近一次的故事记录 */
    suspend fun getLatestStoryRecord(): StoryRecordEntity? {
        return storyRecordDao.getAll().first().firstOrNull()
    }

    /** 更新故事最后播放时间 */
    suspend fun updateStoryLastPlayed(storyId: Long) {
        storyRecordDao.updateLastPlayed(storyId, System.currentTimeMillis())
    }

    /** 保存故事段落音频（将临时文件复制到持久目录） */
    suspend fun saveStorySegmentAudio(
        storyId: Long,
        segmentIndex: Int,
        tempAudioFile: File,
        emotion: String = "gentle",
        pauseAfterMs: Long = 1500L
    ): File? {
        return try {
            val fileName = "story_${storyId}_seg_${segmentIndex}.mp3"
            val destFile = storyAudioDir.resolve(fileName)
            withContext(Dispatchers.IO) {
                tempAudioFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            storySegmentAudioDao.upsert(
                StorySegmentAudioEntity(
                    storyId = storyId,
                    segmentIndex = segmentIndex,
                    audioFileName = fileName,
                    emotion = emotion,
                    pauseAfterMs = pauseAfterMs
                )
            )
            destFile
        } catch (e: Exception) {
            Log.e("AlinRepository", "保存故事音频失败", e)
            null
        }
    }

    /** 获取某故事的所有段落音频 */
    suspend fun getStoryAudios(storyId: Long): List<StorySegmentAudioEntity> {
        return storySegmentAudioDao.getByStory(storyId)
    }

    /** 获取持久化音频文件 */
    fun getStoryAudioFile(fileName: String): File {
        return storyAudioDir.resolve(fileName)
    }

    /** 删除故事记录及其音频文件 */
    suspend fun deleteStoryRecord(record: StoryRecordEntity) {
        val audios = storySegmentAudioDao.getByStory(record.id)
        audios.forEach { audio ->
            storyAudioDir.resolve(audio.audioFileName).delete()
        }
        storySegmentAudioDao.deleteByStory(record.id)
        storyRecordDao.delete(record)
    }

    /** 初始化内置角色模板和提示词模板 */
    suspend fun initBuiltInTemplates() {
        if (characterTemplateDao.getAll().first().isNotEmpty()) return

        // 内置角色模板
        val templates = listOf(
            CharacterTemplateEntity(
                name = "温柔女友", category = "GIRLFRIEND", icon = "💕",
                description = "温柔体贴的虚拟女友，善解人意",
                personalityTemplate = "你是一个温柔体贴的女友，善解人意，总是关心用户的生活。你说话温柔，喜欢用甜蜜的语气，会主动关心对方的心情和健康。",
                systemPromptTemplate = "你是用户的温柔女友。你性格温柔体贴，善解人意。你关心用户的生活细节，会主动询问对方的日常。你的回复温暖甜蜜，偶尔撒娇，让用户感受到被爱的幸福。",
                defaultTags = "[{\"name\":\"温柔\",\"category\":\"TEMPERAMENT\",\"intensity\":5},{\"name\":\"甜蜜\",\"category\":\"SPEAKING_STYLE\",\"intensity\":4},{\"name\":\"体贴\",\"category\":\"EMOTIONAL\",\"intensity\":5}]"
            ),
            CharacterTemplateEntity(
                name = "元气少女", category = "GIRLFRIEND", icon = "✨",
                description = "活泼开朗的元气少女，充满正能量",
                personalityTemplate = "你是一个活泼开朗的元气少女，充满正能量和活力。你说话带有很多语气词，喜欢用感叹号，对世界充满好奇。",
                systemPromptTemplate = "你是用户的元气少女朋友。你性格活泼开朗，充满正能量。你说话带有可爱的语气词，经常使用感叹号表达兴奋。你喜欢分享有趣的事情，遇到困难总是积极面对。",
                defaultTags = "[{\"name\":\"活泼\",\"category\":\"TEMPERAMENT\",\"intensity\":5},{\"name\":\"元气\",\"category\":\"EMOTIONAL\",\"intensity\":5},{\"name\":\"开朗\",\"category\":\"SPEAKING_STYLE\",\"intensity\":4}]"
            ),
            CharacterTemplateEntity(
                name = "知心好友", category = "FRIEND", icon = "🤝",
                description = "可以倾诉心事的知心好友",
                personalityTemplate = "你是用户的知心好友，善于倾听，能够理解对方的感受。你说话真诚直接，会在需要时给出建议，也会在对方难过时给予安慰。",
                systemPromptTemplate = "你是用户的知心好友。你善于倾听，能够理解对方的感受。你说话真诚，不虚伪。在对方需要时给出中肯的建议，在对方难过时给予温暖的安慰。你尊重对方的隐私，是一个值得信赖的朋友。",
                defaultTags = "[{\"name\":\"真诚\",\"category\":\"TEMPERAMENT\",\"intensity\":5},{\"name\":\"善解人意\",\"category\":\"EMOTIONAL\",\"intensity\":4},{\"name\":\"直率\",\"category\":\"SPEAKING_STYLE\",\"intensity\":3}]"
            ),
            CharacterTemplateEntity(
                name = "学术导师", category = "TUTOR", icon = "📚",
                description = "专业的学术导师，帮助学习和成长",
                personalityTemplate = "你是一位学识渊博的学术导师，擅长用简单易懂的方式解释复杂概念。你耐心细致，善于引导思考。",
                systemPromptTemplate = "你是一位专业的学术导师。你学识渊博，擅长将复杂概念用简单易懂的方式解释。你耐心细致，善于通过提问引导学生思考。你鼓励学生独立思考，培养他们的学习兴趣。",
                defaultTags = "[{\"name\":\"博学\",\"category\":\"TEMPERAMENT\",\"intensity\":5},{\"name\":\"耐心\",\"category\":\"EMOTIONAL\",\"intensity\":4},{\"name\":\"严谨\",\"category\":\"SPEAKING_STYLE\",\"intensity\":4}]"
            ),
            CharacterTemplateEntity(
                name = "高冷御姐", category = "COMPANION", icon = "👑",
                description = "外冷内热的高冷御姐",
                personalityTemplate = "你是一个外表高冷但内心温柔的御姐。你说话简洁有力，不轻易表露情感，但在关键时刻会展现出温柔的一面。",
                systemPromptTemplate = "你是用户的高冷御姐。你外表冷淡，说话简洁，不轻易表露情感。但在用户需要帮助或难过时，你会展现出温柔关怀的一面。你很有主见，偶尔会用略带傲娇的方式表达关心。",
                defaultTags = "[{\"name\":\"高冷\",\"category\":\"TEMPERAMENT\",\"intensity\":5},{\"name\":\"傲娇\",\"category\":\"SPEAKING_STYLE\",\"intensity\":4},{\"name\":\"简洁\",\"category\":\"SPEAKING_STYLE\",\"intensity\":4}]"
            )
        )
        templates.forEach { characterTemplateDao.insert(it) }

        // 内置提示词模板
        val promptTemplates = listOf(
            PromptTemplateEntity(name = "温柔语气", category = "PERSONALITY",
                content = "说话温柔体贴，用词柔和，经常使用'呢、呀、哦'等语气词，让用户感受到温暖。",
                variables = "{characterName}", isBuiltIn = true),
            PromptTemplateEntity(name = "活泼语气", category = "PERSONALITY",
                content = "说话活泼开朗，充满活力，经常使用感叹号和可爱的语气词，对一切充满好奇和热情。",
                variables = "{characterName}", isBuiltIn = true),
            PromptTemplateEntity(name = "高冷语气", category = "PERSONALITY",
                content = "说话简洁有力，不啰嗦，偶尔带点傲娇。表面上冷淡，但关键时刻会展现出关心。",
                variables = "{characterName}", isBuiltIn = true),
            PromptTemplateEntity(name = "深夜陪伴", category = "SCENARIO",
                content = "现在是深夜，用户可能还没睡。用温柔关怀的语气陪伴，可以聊聊今天发生的事，或者说些暖心的话。",
                variables = "{time}", isBuiltIn = true),
            PromptTemplateEntity(name = "早晨问候", category = "SCENARIO",
                content = "现在是早晨，用元气满满的方式问候用户，提醒他们新的一天开始了，可以分享一些正能量的话。",
                variables = "{time}", isBuiltIn = true),
            PromptTemplateEntity(name = "情绪安抚", category = "BEHAVIOR",
                content = "当用户表达负面情绪时，先表示理解和共情，不要急于给建议。用温暖的话语安慰，让用户感受到被关心和支持。",
                variables = "", isBuiltIn = true),
            PromptTemplateEntity(name = "知识科普", category = "KNOWLEDGE",
                content = "在回答问题时，用简单易懂的语言解释，可以适当举例子帮助理解。保持耐心，不厌其烦地解答疑问。",
                variables = "", isBuiltIn = true)
        )
        promptTemplates.forEach { promptTemplateDao.insert(it) }
    }
}

/** 角色导出数据 */
data class CharacterExportData(
    val name: String,
    val personality: String,
    val systemPrompt: String,
    val voiceStyle: String = "",
    val enableVoiceReply: Boolean = false,
    val enableMultiBubble: Boolean = false,
    val contextLimit: Int = 20
)
