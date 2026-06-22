package com.example.ALin.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Provider实体
 * 存储AI服务提供商信息
 */
@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val isActive: Boolean = true,
    val autoSync: Boolean = true,
    val selectedModelId: String? = null
)

/**
 * AI模型实体
 * 存储AI模型信息，关联到Provider
 */
@Entity(
    tableName = "ai_models",
    foreignKeys = [
        ForeignKey(
            entity = ProviderEntity::class,
            parentColumns = ["id"],
            childColumns = ["providerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["providerId"])]
)
data class AIModelEntity(
    @PrimaryKey val modelId: String,
    val providerId: Long,
    val name: String,
    val ownedBy: String? = null
)

/**
 * 角色实体
 * 存储AI角色的所有配置和状态信息
 */
@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarUrl: String? = null,
    val personality: String,
    val systemPrompt: String,
    val defaultModelId: String? = null,
    val isActive: Boolean = false,

    // 伴侣设置
    val enableMultiBubble: Boolean = false,
    val enableRandomCheckIn: Boolean = false,
    val quietModeStart: String = "23:00",
    val quietModeEnd: String = "07:00",
    val contextLimit: Int = 20,
    val enableLongContext: Boolean = true,
    val chatBackgroundUrl: String? = null,
    val chatBackgroundOpacity: Float = 1f,
    val isMuted: Boolean = false,
    val coreMemory: String = "",
    val momentBackgroundUrl: String? = null,
    val voiceStyle: String = "",
    val enableVoiceReply: Boolean = false,
    val enableVoiceOnlyMode: Boolean = false,
    val affinity: Int = 0,
    val useLocalLlm: Boolean = false,
    val showTimestamp: Boolean = false,
    val moodScore: Int = 70,
    val lastMoodEmotion: String = "开心",

    // 主动消息设置
    val proactiveFrequency: Int = 2, // 0:关闭, 1:低, 2:中, 3:高
    val lastProactiveTime: Long = 0,

    // 2D/3D形象扩展
    val modelType: String = "2D_STATIC",
    val modelUrl: String? = null,
    val currentOutfitId: String = "default",
    val expressionMap: String = "",

    // ======== A1 同步作息 ========
    // 模板:default/student/office/freelancer/nightOwl
    val scheduleTemplate: String = "default",
    val scheduleEnabled: Boolean = false,
    // 角色作息时间（HH:mm，分钟数 0-1439）
    val scheduleWakeMinutes: Int = 7 * 60,
    val scheduleSleepMinutes: Int = 23 * 60 + 30,
    // 用户作息时间（来自最近 7 天活跃数据均值）
    val userWakeMinutes: Int = 7 * 60 + 30,
    val userSleepMinutes: Int = 24 * 60,
    // 反向提醒(角色提醒用户吃饭/睡觉)
    val scheduleRemindEnabled: Boolean = true,
    // 共眠联动:用户进入睡前,角色自动切到"晚安"语气
    val sleepLinkEnabled: Boolean = true
)

/**
 * 关系时间线事件实体
 * 记录角色关系发展的重要事件
 */
@Entity(
    tableName = "relationship_events",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class RelationshipEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val type: String,
    val title: String,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val relatedMessageId: Long? = null
)

/**
 * 共同日记实体
 * 记录用户与角色共同写的日记
 */
@Entity(
    tableName = "shared_diaries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class SharedDiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val userContent: String,
    val aiContent: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isAiPending: Boolean = false
)

/**
 * 情景剧本实体
 * 存储剧本的基本信息
 */
@Entity(tableName = "scenarios")
data class ScenarioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val category: String,
    val difficulty: Int,
    val estimatedDuration: Int,
    val totalActs: Int,
    val isPremium: Boolean = false,
    val unlockRequirement: String = "",
    val summaryPrompt: String = ""
)

/**
 * 情景剧本幕内容实体
 * 存储每一幕的详细内容
 */
@Entity(
    tableName = "scenario_acts",
    foreignKeys = [
        ForeignKey(
            entity = ScenarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["scenarioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["scenarioId", "actIndex"], unique = true)]
)
data class ScenarioActEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scenarioId: String,
    val actIndex: Int,
    val title: String,
    val scenePrompt: String,
    val affinityThreshold: Int = 0,
    val isCheckpoint: Boolean = false,
    val choicesJson: String = "",
    val atmosphere: String = "",
    val mood: String = "",
    val bgHint: String = "",
    val allowCustomReply: Boolean = true
)

/**
 * 剧情摘要实体
 * 存储剧本场景的AI总结内容
 */
@Entity(
    tableName = "scenario_summaries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId", "scenarioId", "fromAct", "toAct"], unique = true)]
)
data class ScenarioSummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val scenarioId: String,
    val fromAct: Int,
    val toAct: Int,
    val summary: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 情景剧本进度实体
 * 记录用户在每个剧本中的进度
 */
@Entity(
    tableName = "scenario_progress",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId", "scenarioId"], unique = true)]
)
data class ScenarioProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val scenarioId: String,
    val currentAct: Int = 0,
    val isCompleted: Boolean = false,
    val startedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 朋友圈实体
 * 存储角色发布的朋友圈内容
 */
@Entity(
    tableName = "moments",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class MomentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val content: String,
    val imageUrls: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val location: String? = null,
    val likes: Int = 0,
    val isLiked: Boolean = false
)

/**
 * 朋友圈评论实体
 * 存储朋友圈的评论内容
 */
@Entity(
    tableName = "moment_comments",
    foreignKeys = [
        ForeignKey(
            entity = MomentEntity::class,
            parentColumns = ["id"],
            childColumns = ["momentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["momentId"])]
)
data class MomentCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val momentId: Long,
    val characterId: Long?,
    val userName: String,
    val content: String,
    val replyToId: Long? = null,
    val replyToName: String? = null,
    val likeCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 聊天消息实体
 * 存储用户与角色的聊天记录
 */
@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"]), Index(value = ["uuid"], unique = true)]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val role: String,
    val content: String,
    val stickerUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),

    // 云端同步字段
    val uuid: String = UUID.randomUUID().toString(),
    val syncStatus: Int = 0,

    // 语音回复字段（VIP专属）
    val audioUrl: String? = null,
    val audioDuration: Int? = null,

    // 是否是仅语音模式产生的消息（用于在模式切换时保持消息显示风格一致）
    val isVoiceOnlyMode: Boolean = false,

    // 引用回复 & 收藏
    val replyToId: Long? = null,
    val replyToContent: String? = null,
    val isFavorite: Boolean = false,
    val imageUrl: String? = null,

    // 消息来源通道："text" = 文字聊天, "voice_call" = 语音通话
    val channel: String = "text"
)

/**
 * TTS提供商实体
 * 存储语音合成服务提供商信息
 */
@Entity(tableName = "tts_providers")
data class TtsProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val modelId: String = "tts-1",
    val voiceId: String = "alloy",
    val speed: Double = 1.0,
    val volume: Double = 1.0,
    val providerType: Int = 0,
    val isActive: Boolean = true,
    val availableVoices: String = "",
    val availableModels: String = "",
    val preset: String = "balance",
    val language: String = "auto",
    val vivid: Boolean = false,
    val promptId: String = ""
)

// ======== 生产力模式新增实体 ========

/**
 * 每日互动任务实体
 * 记录每日任务进度
 */
@Entity(tableName = "daily_tasks")
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val type: String,
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val rewardAffinity: Int = 5,
    val isCompleted: Boolean = false,
    val date: String
)

/**
 * 用户结构化事实实体（长效记忆）
 * 存储用户的个人信息和偏好
 */
@Entity(tableName = "user_facts")
data class UserFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long? = null,
    val category: String,
    val content: String,
    val importance: Int = 1,
    val timestamp: Long = System.currentTimeMillis()
)

// ======== 情感深化 ========

/**
 * 纪念日实体
 * 记录重要的纪念日日期
 */
@Entity(
    tableName = "anniversaries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class AnniversaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val title: String,
    val date: String,
    val type: String,
    val description: String = "",
    val icon: String = "💕",
    val isRecurring: Boolean = true,
    val reminderDays: Int = 3,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 角色日记/独白实体
 * 记录角色的内心独白和日记
 */
@Entity(
    tableName = "character_diaries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class CharacterDiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val title: String,
    val content: String,
    val mood: String = "开心",
    val weather: String = "晴",
    val isShared: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 爱情信物实体
 * 记录获得的爱情信物
 */
@Entity(
    tableName = "love_tokens",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class LoveTokenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val name: String,
    val icon: String,
    val description: String,
    val obtainMethod: String,
    val rarity: String = "COMMON",
    val obtainedAt: Long = System.currentTimeMillis()
)

/**
 * 默契问答实体
 * 记录默契问答的问题和答案
 */
@Entity(
    tableName = "compatibility_quizzes",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class CompatibilityQuizEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val userAnswer: String? = null,
    val isCorrect: Boolean = false,
    val date: String,
    val timestamp: Long = System.currentTimeMillis()
)

// ======== 生活助手 ========

/**
 * 习惯追踪实体
 * 记录用户的习惯设置
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "✅",
    val color: Long = 0xFF4CAF50,
    val frequency: String = "DAILY",
    val targetCount: Int = 1,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 习惯打卡记录实体
 * 记录习惯的每日打卡情况
 */
@Entity(
    tableName = "habit_records",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "date"], unique = true)]
)
data class HabitRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String,
    val count: Int = 1,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 情绪天气记录实体
 * 记录角色的情绪和天气状态
 */
@Entity(
    tableName = "emotion_weather",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId", "date"], unique = true)]
)
data class EmotionWeatherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val date: String,
    val moodScore: Int,
    val emotion: String,
    val weather: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

// ======== 聊天增强 ========

/**
 * 置顶消息实体
 * 记录用户置顶的重要消息
 */
@Entity(
    tableName = "pinned_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatMessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["messageId"], unique = true)]
)
data class PinnedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long,
    val characterId: Long,
    val content: String,
    val pinnedAt: Long = System.currentTimeMillis()
)

/**
 * 定时消息实体
 * 记录计划发送的定时消息
 */
@Entity(
    tableName = "scheduled_messages",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class ScheduledMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val content: String,
    val scheduledTime: Long,
    val isSent: Boolean = false,
    val isRecurring: Boolean = false,
    val recurringPattern: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ======== 娱乐社交 ========

/**
 * 小游戏记录实体
 * 记录小游戏的得分和结果
 */
@Entity(
    tableName = "mini_game_scores",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class MiniGameScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val gameType: String,
    val score: Int = 0,
    val result: String,
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * 角色服装实体
 * 记录角色的服装信息
 */
@Entity(
    tableName = "character_outfits",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class CharacterOutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val name: String,
    val icon: String = "👗",
    val imageUrl: String? = null,
    val modelUrl: String? = null,
    val description: String = "",
    val rarity: String = "COMMON",
    val isEquipped: Boolean = false,
    val obtainedAt: Long = System.currentTimeMillis()
)

/**
 * Todo实体
 * 记录用户的待办事项
 */
@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "OTHER",
    val priority: String = "MEDIUM",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

// ======== 消息通知 ========

/**
 * 通知实体
 * 记录应用的通知消息
 */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val content: String,
    val imageUrl: String? = null,
    val actionUrl: String? = null,
    val characterId: Long? = null,
    val isRead: Boolean = false,
    val isArchived: Boolean = false,
    val priority: String = "NORMAL",
    val expiresAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ======== A1 同步作息 ========

/**
 * 用户每日作息统计
 * 记录用户某一天的最早/最晚活跃分钟数（用于计算作息均值）
 * 分钟数 0-1439，过夜部分以 1440+ 表示
 */
@Entity(tableName = "schedule_day_stats")
data class ScheduleDayStatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val date: String,                  // yyyy-MM-dd
    val firstActiveMinutes: Int,      // 当日最早活跃时间
    val lastActiveMinutes: Int,       // 当日最晚活跃时间
    val totalActiveMinutes: Int,      // 累计活跃分钟
    val messageCount: Int = 0,        // 当日消息数
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 共处记录（A1-A4 通用）
 * 记录用户与角色"同时存在"的会话
 * type: schedule/chat/scenario/anniversary
 */
@Entity(
    tableName = "cohabit_logs",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"]), Index(value = ["date"])]
)
data class CohabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val date: String,                  // yyyy-MM-dd
    val overlapMinutes: Int,           // 当日共处分钟数
    val source: String,                // chat/sleep/focus/scenario
    val createdAt: Long = System.currentTimeMillis()
)

// ======== A3 陪伴专注 ========

/**
 * 专注会话记录
 */
@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"]), Index(value = ["date"])]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val date: String,                  // yyyy-MM-dd
    val startTime: Long,
    val endTime: Long?,
    val plannedMinutes: Int,           // 计划分钟
    val actualMinutes: Int = 0,        // 实际完成分钟
    val type: String = "pomodoro",     // pomodoro/deep/free
    val completed: Boolean = false,
    val breakCount: Int = 0,           // 中断次数(被戳一戳)
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// ======== A4 共读/共影 ========

/**
 * 书籍条目
 * - kind = "book"
 * - progress 当前阅读位置(页码或百分比 0-100)
 */
@Entity(
    tableName = "media_items",
    indices = [Index(value = ["kind"]), Index(value = ["characterId"])]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long?,            // null = 全局共享
    val kind: String,                  // book / movie
    val title: String,
    val author: String = "",           // 书籍作者 / 电影导演
    val cover: String = "",            // 封面 URL(可空)
    val totalUnits: Int = 0,           // 总页数 / 总分钟
    val currentUnit: Int = 0,          // 当前页 / 当前分钟
    val status: String = "want",       // want / doing / done
    val rating: Int = 0,               // 0-5
    val summary: String = "",          // 简介
    val tags: String = "",             // 逗号分隔
    val commentDensity: String = "normal", // 角色弹幕密度: quiet / normal / chatty(仅共影)
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 共读/共影 同步会话
 * 一次会话包含多条日志(读到的页码/时间戳/角色感想)
 */
@Entity(
    tableName = "media_sessions",
    foreignKeys = [ForeignKey(
        entity = MediaItemEntity::class,
        parentColumns = ["id"],
        childColumns = ["itemId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["itemId"]), Index(value = ["characterId"]), Index(value = ["date"])]
)
data class MediaSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val itemId: Long,
    val date: String,                  // yyyy-MM-dd
    val startUnit: Int = 0,            // 开始时的进度
    val endUnit: Int = 0,              // 结束时的进度
    val mood: String = "",             // 心情标签: happy/touched/peaceful/...
    val note: String = "",             // 本次阅读/观影感想
    val durationMinutes: Int = 0,      // 时长
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 阅读/观影过程中的笔记
 */
@Entity(
    tableName = "media_notes",
    foreignKeys = [ForeignKey(
        entity = MediaItemEntity::class,
        parentColumns = ["id"],
        childColumns = ["itemId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["itemId"])]
)
data class MediaNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val characterId: Long,
    val unit: Int = 0,                 // 关联的页码/分钟
    val content: String,
    val author: String = "user",       // user / character
    val isSharedMemory: Boolean = false, // 是否收藏为共同回忆
    val createdAt: Long = System.currentTimeMillis()
)

// ======== 技能系统 ========

/**
 * 角色技能实体
 * 存储角色拥有的技能及其等级、经验、触发规则
 */
@Entity(
    tableName = "character_skills",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"]), Index(value = ["category"])]
)
data class CharacterSkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val name: String,                           // 技能名称
    val category: String,                       // 分类: LIFE/SOCIAL/ACADEMIC/ART/SPORT/TECH/EMOTION/OTHER
    val description: String = "",               // 技能描述
    val icon: String = "⭐",                    // 技能图标
    val level: Int = 1,                         // 当前等级 1-10
    val currentXp: Int = 0,                     // 当前经验值
    val xpToNextLevel: Int = 100,               // 升级所需经验
    val triggerKeywords: String = "",           // 触发关键词(逗号分隔)
    val effectType: String = "STYLE",           // 效果类型: STYLE/KNOWLEDGE/BEHAVIOR/MOOD
    val effectDescription: String = "",         // 效果描述
    val effectPrompt: String = "",              // 效果注入到系统提示词的内容
    val isUnlocked: Boolean = true,             // 是否已解锁
    val unlockAffinity: Int = 0,                // 解锁所需好感度
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 技能触发记录实体
 * 记录技能在对话中的触发历史，用于统计和升级
 */
@Entity(
    tableName = "skill_trigger_logs",
    foreignKeys = [
        ForeignKey(
            entity = CharacterSkillEntity::class,
            parentColumns = ["id"],
            childColumns = ["skillId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["skillId"]), Index(value = ["characterId"])]
)
data class SkillTriggerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillId: Long,
    val characterId: Long,
    val triggerType: String,                    // KEYWORD/MANUAL/SCENARIO
    val messageId: Long? = null,                // 关联的消息ID
    val xpGained: Int = 10,                     // 获得的经验值
    val timestamp: Long = System.currentTimeMillis()
)

// ======== 性格标签系统 ========

/**
 * 性格标签实体
 * 存储角色的性格标签，影响AI回复风格
 */
@Entity(
    tableName = "personality_tags",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["characterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["characterId"])]
)
data class PersonalityTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val tagName: String,                        // 标签名称: 温柔/活泼/高冷/傲娇/天然呆/腹黑/元气/治愈
    val tagCategory: String,                    // 分类: TEMPERAMENT/SPEAKING_STYLE/EMOTIONAL/INTEREST
    val intensity: Int = 3,                     // 强度 1-5
    val promptModifier: String = "",            // 对应的提示词修饰符
    val createdAt: Long = System.currentTimeMillis()
)

// ======== 角色模板 ========

/**
 * 角色模板实体
 * 存储预设的角色模板，支持导入导出
 */
@Entity(tableName = "character_templates")
data class CharacterTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                           // 模板名称
    val category: String,                       // 分类: GIRLFRIEND/FRIEND/TUTOR/COMPANION/CUSTOM
    val description: String = "",               // 模板描述
    val icon: String = "📋",                    // 模板图标
    val personalityTemplate: String = "",       // 性格模板
    val systemPromptTemplate: String = "",      // 系统提示词模板
    val defaultTags: String = "",               // 默认性格标签(JSON)
    val defaultSkills: String = "",             // 默认技能(JSON)
    val isBuiltIn: Boolean = true,              // 是否内置模板
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 系统提示词模板实体
 * 存储可复用的系统提示词模板片段
 */
@Entity(tableName = "prompt_templates")
data class PromptTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                           // 模板名称
    val category: String,                       // 分类: PERSONALITY/SCENARIO/BEHAVIOR/KNOWLEDGE
    val content: String,                        // 模板内容
    val variables: String = "",                 // 可用变量(逗号分隔): {userName},{characterName},{time}
    val isBuiltIn: Boolean = true,              // 是否内置
    val createdAt: Long = System.currentTimeMillis()
)

// ======== 睡前故事 ========

/**
 * 睡前故事记录实体
 * 保存生成过的故事文本与主题信息
 */
@Entity(tableName = "story_records")
data class StoryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val themeKey: String,
    val themeLabel: String,
    val storyText: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long? = null
)

/**
 * 故事段落音频实体
 * 保存每段故事对应的持久化音频文件
 */
@Entity(
    tableName = "story_segment_audios",
    foreignKeys = [
        ForeignKey(
            entity = StoryRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["storyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["storyId"]),
        Index(value = ["storyId", "segmentIndex"], unique = true)
    ]
)
data class StorySegmentAudioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val storyId: Long,
    val segmentIndex: Int,
    val audioFileName: String,
    val emotion: String = "gentle",
    val pauseAfterMs: Long = 1500L
)