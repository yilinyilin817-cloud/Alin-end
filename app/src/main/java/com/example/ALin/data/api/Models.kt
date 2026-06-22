package com.example.ALin.data.api

import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.ToJson

/**
 * 模型列表响应
 */
@JsonClass(generateAdapter = true)
data class ModelListResponse(
    val data: List<ModelResponse>
)

/**
 * 模型响应
 */
@JsonClass(generateAdapter = true)
data class ModelResponse(
    val id: String,
    @Json(name = "object") val objectType: String? = null,
    val created: Long? = null,
    @Json(name = "owned_by") val ownedBy: String? = null
)

/**
 * 聊天请求
 */
@JsonClass(generateAdapter = true)
data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = false,
    @Json(name = "frequency_penalty") val frequencyPenalty: Double? = null
)

/**
 * 聊天消息
 */
@JsonClass(generateAdapter = true)
data class ChatMessage(
    val role: String,
    val content: String
)

/**
 * 聊天响应
 */
@JsonClass(generateAdapter = true)
data class ChatResponse(
    val id: String,
    val choices: List<Choice>
)

/**
 * 流式聊天响应
 */
@JsonClass(generateAdapter = true)
data class ChatStreamResponse(
    val id: String,
    val choices: List<StreamChoice>
)

/**
 * 流式选择项
 */
@JsonClass(generateAdapter = true)
data class StreamChoice(
    val delta: StreamDelta,
    val finish_reason: String?
)

/**
 * 流式增量
 */
@JsonClass(generateAdapter = true)
data class StreamDelta(
    val role: String? = null,
    val content: String? = null
)

/**
 * 选择项
 */
@JsonClass(generateAdapter = true)
data class Choice(
    val message: ChatMessage,
    val finish_reason: String?
)

/**
 * 贴纸响应
 */
@JsonClass(generateAdapter = true)
data class StickerResponse(
    val code: Int,
    val emotion: String,
    val url: String
)

// --- 认证模型 ---

/**
 * 注册请求
 */
@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String,
    val code: String
)

/**
 * 发送邮件验证码请求
 */
@JsonClass(generateAdapter = true)
data class SendEmailRequest(
    val email: String
)

/**
 * 重置密码请求
 */
@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    @Json(name = "new_password") val newPassword: String
)

/**
 * 登录请求
 */
@JsonClass(generateAdapter = true)
data class LoginRequest(
    val username: String,
    val password: String
)

/**
 * 认证响应
 */
@JsonClass(generateAdapter = true)
data class AuthResponse(
    val code: Int,
    val message: String,
    val data: AuthData? = null
)

/**
 * 认证数据
 */
@JsonClass(generateAdapter = true)
data class AuthData(
    @Json(name = "user_id") val userId: Int,
    val username: String
)

/**
 * 通用响应
 */
@JsonClass(generateAdapter = true)
data class CommonResponse(
    val code: Int = 200,
    val message: String
)

// --- VIP和充值模型 ---

/**
 * 兑换请求
 */
@JsonClass(generateAdapter = true)
data class RedeemRequest(
    val username: String,
    val code: String
)

/**
 * 兑换响应
 */
@JsonClass(generateAdapter = true)
data class RedeemResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "vip_name") val vipName: String? = null,
    @Json(name = "vip_level") val vipLevel: Int? = null,
    @Json(name = "remaining_days") val remainingDays: Int? = null,
    @Json(name = "expire_time") val expireTime: String? = null
)

/**
 * VIP状态响应
 */
@JsonClass(generateAdapter = true)
data class VipStatusResponse(
    @Json(name = "vip_level") val vipLevel: Int,
    @Json(name = "vip_name") val vipName: String,
    @Json(name = "expire_time") val expireTime: String?
)

/**
 * 签到请求
 */
@JsonClass(generateAdapter = true)
data class CheckinRequest(
    val username: String
)

/**
 * 签到响应
 */
@JsonClass(generateAdapter = true)
data class CheckinResponse(
    val success: Boolean,
    val message: String = "",
    val streak: Int = 0,
    @Json(name = "checked_today") val checkedToday: Boolean = false,
    @Json(name = "points_added") val pointsAdded: Int = 0,
    @Json(name = "points_total") val pointsTotal: Int = 0
)

/**
 * 签到状态响应
 */
@JsonClass(generateAdapter = true)
data class CheckinStatusResponse(
    val success: Boolean,
    @Json(name = "checked_today") val checkedToday: Boolean,
    val streak: Int,
    val message: String
)

/**
 * 积分信息响应
 */
@JsonClass(generateAdapter = true)
data class PointsInfoResponse(
    @Json(name = "total_points") val totalPoints: Int = 0,
    @Json(name = "checkin_points") val checkinPoints: Int = 0,
    @Json(name = "recharge_points") val rechargePoints: Int = 0,
    val level: Int = 1,
    val exp: Int = 0,
    @Json(name = "last_mode") val lastMode: Int = 0
)

/**
 * 角色同步请求
 */
@JsonClass(generateAdapter = true)
data class CharacterSyncRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "character_id") val characterId: Long,
    val affinity: Int,
    @Json(name = "settings_json") val settingsJson: String = "{}"
)

/**
 * 积分消耗请求
 */
@JsonClass(generateAdapter = true)
data class ConsumePointsRequest(
    val username: String,
    val amount: Int,
    val reason: String = "consume"
)

/**
 * 添加经验请求
 */
@JsonClass(generateAdapter = true)
data class AddExpRequest(
    val username: String,
    val amount: Int
)

/**
 * 任务状态响应
 */
@JsonClass(generateAdapter = true)
data class TaskStatusResponse(
    @Json(name = "task_id") val taskId: String,
    val title: String,
    val points: Int,
    @Json(name = "is_completed") val isCompleted: Boolean,
    @Json(name = "is_claimed") val isClaimed: Boolean
)

/**
 * 任务完成请求
 */
@JsonClass(generateAdapter = true)
data class TaskCompleteRequest(
    val username: String,
    @Json(name = "task_id") val taskId: String
)

/**
 * 记忆响应
 */
@JsonClass(generateAdapter = true)
data class MemoryResponse(
    val id: Long,
    @Json(name = "character_id") val characterId: Long,
    @Json(name = "memory_type") val memoryType: String,
    @Json(name = "content_url") val contentUrl: String,
    val description: String,
    val timestamp: Long
)

/**
 * 成就响应
 */
@JsonClass(generateAdapter = true)
data class AchievementResponse(
    @Json(name = "achievement_id") val achievementId: String,
    @Json(name = "unlocked_at") val unlockedAt: String
)

/**
 * 成就解锁请求
 */
@JsonClass(generateAdapter = true)
data class UnlockAchievementRequest(
    val username: String,
    @Json(name = "achievement_id") val achievementId: String
)

/**
 * 充值URL响应
 */
@JsonClass(generateAdapter = true)
data class RechargeUrlResponse(
    val url: String? = null,
    val message: String = ""
)

// --- 同步模型 ---

/**
 * 聊天消息同步项
 */
@JsonClass(generateAdapter = true)
data class ChatMessageSyncItem(
    @Json(name = "local_msg_id") val localMsgId: String,
    val role: String,
    val content: String,
    val timestamp: Long
)

/**
 * 同步上传请求
 */
@JsonClass(generateAdapter = true)
data class SyncUploadRequest(
    @Json(name = "user_id") val userId: String,
    val messages: List<ChatMessageSyncItem>
)

/**
 * 同步响应
 */
@JsonClass(generateAdapter = true)
data class SyncResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "synced_count") val syncedCount: Int = 0
)

/**
 * 朋友圈同步请求
 */
@JsonClass(generateAdapter = true)
data class SyncMomentsRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "moments_data") val momentsData: String
)

/**
 * 朋友圈同步响应
 */
@JsonClass(generateAdapter = true)
data class SyncMomentsResponse(
    val success: Boolean,
    val message: String,
    @Json(name = "moments_data") val momentsData: String = ""
)

// --- TTS模型 ---

/**
 * TTS请求
 */
@JsonClass(generateAdapter = true)
data class TtsRequest(
    val model: String,
    val input: String,
    val voice: String,
    val response_format: String = "mp3",
    val speed: Double = 1.0
)

// --- Fish Audio TTS模型 ---

/**
 * Fish语音请求
 */
@JsonClass(generateAdapter = true)
data class FishTtsRequest(
    val contents: List<FishTtsContent>,
    val srt: Boolean? = null
)

/**
 * Fish语音内容
 */
@JsonClass(generateAdapter = true)
data class FishTtsContent(
    val text: String,
    @Json(name = "voiceId") val voiceId: String,
    @Json(name = "promptId") val promptId: String? = null,
    val language: String? = "auto",
    val preset: String? = "balance",
    val speechRate: Double? = 1.0,
    val seed: Int? = -1,
    val vivid: Boolean? = false,
    val flash: Boolean? = false,
    @Json(name = "emo_switch") val emoSwitch: List<Int>? = null
)

// --- Fish Audio语音列表模型 ---

/**
 * Fish语音列表响应
 */
@JsonClass(generateAdapter = true)
data class FishVoiceListResponse(
    val data: List<FishVoice>,
    val message: String? = "",
    val status: Long? = 0
)

/**
 * Fish语音
 */
@JsonClass(generateAdapter = true)
data class FishVoice(
    val id: String,
    val name: String,
    val metadata: FishMetadata? = null,
    val status: String? = null,
    val version: String? = null
)

/**
 * Fish语音元数据
 */
@JsonClass(generateAdapter = true)
data class FishMetadata(
    val avatar: String? = null,
    val description: String? = null,
    val prompts: List<FishPrompt> = emptyList()
)

/**
 * Fish语音提示
 */
@JsonClass(generateAdapter = true)
data class FishPrompt(
    val id: String,
    val name: String,
    val language: String? = "auto",
    val description: String? = null,
    val playBackAudio: String? = null,
    @Json(name = "promptOriginAudioStorageUrl") val promptOriginAudioStorageURL: String? = null
)

// --- 悟声TTS模型 ---

/**
 * 悟声简单TTS请求
 */
@JsonClass(generateAdapter = true)
data class WushengSimpleTtsRequest(
    val text: String,
    @Json(name = "voiceId") val voiceId: String,
    val promptId: String? = null,
    val language: String? = null,
    val preset: String? = null,
    val speed: Double? = null,
    val speechRate: Double? = null,
    val vivid: Boolean? = null,
    val format: String? = "mp3",
    val volume: Double? = 1.0
)

/**
 * 悟声TTS请求
 */
@JsonClass(generateAdapter = true)
data class WushengTtsRequest(
    val contents: List<WushengTtsContent>,
    val stream: Boolean? = null
)

/**
 * 悟声TTS内容
 */
@JsonClass(generateAdapter = true)
data class WushengTtsContent(
    val text: String,
    @Json(name = "voiceId") val voiceId: String,
    @Json(name = "promptId") val promptId: String? = null,
    val language: String? = null,
    val preset: String? = null,
    val speechRate: Double? = null,
    val seed: Long? = null,
    val vivid: Boolean? = null,
    val flash: Boolean? = null
)

/**
 * 悟声语音列表响应
 */
@JsonClass(generateAdapter = true)
data class WushengVoiceListResponse(
    val code: Int = 0,
    val message: String = "",
    val data: List<WushengVoice> = emptyList()
)

/**
 * 悟声语音
 */
@JsonClass(generateAdapter = true)
data class WushengVoice(
    @Json(name = "from") val from: WushengFrom,
    val id: String,
    val metadata: WushengMetadata,
    val name: String,
    val status: WushengStatus,
    val version: WushengVersion
)

/**
 * 悟声语音元数据
 */
@JsonClass(generateAdapter = true)
data class WushengMetadata(
    val avatar: String? = null,
    val description: String? = null,
    val prompts: List<WushengPrompt>
)

/**
 * 悟声语音提示
 */
@JsonClass(generateAdapter = true)
data class WushengPrompt(
    val description: String? = null,
    val id: String,
    val language: WushengLanguage,
    val name: String,
    @Json(name = "playBackAudio") val playBackAudio: String,
    @Json(name = "promptOriginAudioStorageUrl") val promptOriginAudioStorageURL: String,
    @Json(name = "vocalFilter") val vocalFilter: Boolean? = null
)

/**
 * 悟声音源来源
 */
enum class WushengFrom(val value: String) {
    Market("market"),
    Upload("upload"),
    Unknown("unknown");

    companion object {
        @FromJson
        fun fromValue(value: String): WushengFrom =
            entries.firstOrNull { it.value == value } ?: Unknown

        @ToJson
        fun toJson(enum: WushengFrom): String = enum.value
    }
}

/**
 * 悟声语言类型
 */
enum class WushengLanguage(val value: String) {
    Auto("auto"),
    De("de"),
    En("en"),
    Es("es"),
    Fr("fr"),
    Ja("ja"),
    Ko("ko"),
    Pt("pt"),
    Yue("yue"),
    Zh("zh");

    companion object {
        @FromJson
        fun fromValue(value: String): WushengLanguage = when (value) {
            "auto" -> Auto
            "de" -> De
            "en" -> En
            "es" -> Es
            "fr" -> Fr
            "ja" -> Ja
            "ko" -> Ko
            "pt" -> Pt
            "yue" -> Yue
            "zh" -> Zh
            else -> throw IllegalArgumentException("Unknown WushengLanguage: $value")
        }

        @ToJson
        fun toJson(enum: WushengLanguage): String = enum.value
    }
}

/**
 * 悟声音源状态
 */
enum class WushengStatus(val value: String) {
    LoraFailed("lora-failed"),
    LoraPending("lora-pending"),
    LoraSuccess("lora-success"),
    Pending("pending");

    companion object {
        @FromJson
        fun fromValue(value: String): WushengStatus = when (value) {
            "lora-failed" -> LoraFailed
            "lora-pending" -> LoraPending
            "lora-success" -> LoraSuccess
            "pending" -> Pending
            else -> throw IllegalArgumentException("Unknown WushengStatus: $value")
        }

        @ToJson
        fun toJson(enum: WushengStatus): String = enum.value
    }
}

/**
 * 悟声音源版本
 */
enum class WushengVersion(val value: String) {
    V20("v2.0"),
    V30("v3.0");

    companion object {
        @FromJson
        fun fromValue(value: String): WushengVersion = when (value) {
            "v2.0" -> V20
            "v3.0" -> V30
            else -> throw IllegalArgumentException("Unknown WushengVersion: $value")
        }

        @ToJson
        fun toJson(enum: WushengVersion): String = enum.value
    }
}

/**
 * 悟声预设模式
 */
enum class WushengPreset(val value: String) {
    Balance("balance"),
    Creative("creative"),
    Stable("stable");

    companion object {
        @FromJson
        fun fromValue(value: String): WushengPreset = when (value) {
            "balance" -> Balance
            "creative" -> Creative
            "stable" -> Stable
            else -> throw IllegalArgumentException("Unknown WushengPreset: $value")
        }

        @ToJson
        fun toJson(enum: WushengPreset): String = enum.value
    }
}

/**
 * 悟声TTS响应
 */
@JsonClass(generateAdapter = true)
data class WushengTtsResponse(
    val status: Long,
    val message: String,
    val data: WushengTtsData? = null
)

/**
 * 悟声TTS数据
 */
@JsonClass(generateAdapter = true)
data class WushengTtsData(
    val id: String,
    val audio: String,
    @Json(name = "streamUrl") val streamUrl: String? = null,
    @Json(name = "credit_used") val creditUsed: Long
)

/**
 * TTS语音列表响应
 */
@JsonClass(generateAdapter = true)
data class TtsVoicesResponse(
    val data: List<TtsVoiceItem> = emptyList()
)

/**
 * 硅基语音列表响应
 */
@JsonClass(generateAdapter = true)
data class SiliconVoiceListResponse(
    val results: List<SiliconVoiceItem> = emptyList()
)

/**
 * 硅基语音项
 */
@JsonClass(generateAdapter = true)
data class SiliconVoiceItem(
    val uri: String,
    val customName: String? = null,
    val model: String? = null
)

/**
 * TTS语音项
 */
@JsonClass(generateAdapter = true)
data class TtsVoiceItem(
    val voice_id: String,
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val preview_url: String? = null
)

// --- 通知模型 ---

/**
 * 通知项
 */
@JsonClass(generateAdapter = true)
data class NotificationItem(
    val id: Long,
    val type: String,
    val title: String,
    val content: String,
    val imageUrl: String? = null,
    val actionUrl: String? = null,
    val characterId: Long? = null,
    val priority: String = "NORMAL",
    val expiresAt: Long? = null,
    val createdAt: Long
)

/**
 * 通知列表响应
 */
@JsonClass(generateAdapter = true)
data class NotificationListResponse(
    val success: Boolean,
    val notifications: List<NotificationItem> = emptyList(),
    val total: Int = 0,
    val unreadCount: Int = 0
)

/**
 * 标记已读请求
 */
@JsonClass(generateAdapter = true)
data class MarkReadRequest(
    @Json(name = "user_id") val userId: String,
    @Json(name = "notification_ids") val notificationIds: List<Long>
)

/**
 * 标记已读响应
 */
@JsonClass(generateAdapter = true)
data class MarkReadResponse(
    val success: Boolean,
    val message: String = ""
)

// --- 天气模型 ---

/**
 * IP定位响应
 */
@JsonClass(generateAdapter = true)
data class IpLocationResponse(
    val status: String = "fail",
    val country: String? = null,
    val countryCode: String? = null,
    val region: String? = null,
    val regionName: String? = null,
    val city: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val timezone: String? = null,
    val isp: String? = null,
    val query: String? = null
)

/**
 * 天气响应
 */
@JsonClass(generateAdapter = true)
data class WeatherResponse(
    val coord: WeatherCoord? = null,
    val weather: List<WeatherItem> = emptyList(),
    val main: WeatherMain? = null,
    val wind: WeatherWind? = null,
    val clouds: WeatherClouds? = null,
    val name: String? = null,
    val dt: Long? = null
)

/**
 * 天气坐标
 */
@JsonClass(generateAdapter = true)
data class WeatherCoord(
    val lon: Double? = null,
    val lat: Double? = null
)

/**
 * 天气项
 */
@JsonClass(generateAdapter = true)
data class WeatherItem(
    val id: Int? = null,
    val main: String? = null,
    val description: String? = null,
    val icon: String? = null
)

/**
 * 天气主要信息
 */
@JsonClass(generateAdapter = true)
data class WeatherMain(
    val temp: Double? = null,
    val feels_like: Double? = null,
    val temp_min: Double? = null,
    val temp_max: Double? = null,
    val pressure: Int? = null,
    val humidity: Int? = null
)

/**
 * 天气风力信息
 */
@JsonClass(generateAdapter = true)
data class WeatherWind(
    val speed: Double? = null,
    val deg: Int? = null
)

/**
 * 天气云量信息
 */
@JsonClass(generateAdapter = true)
data class WeatherClouds(
    val all: Int? = null
)

