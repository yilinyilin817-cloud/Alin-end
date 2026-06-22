package com.example.ALin.data.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * AI模型接口服务
 * 用于获取可用的AI模型列表
 */
interface ModelApi {
    /**
     * 获取模型列表
     * @param apiKey 认证密钥
     * @return 模型列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("models")
    suspend fun getModels(
        @Header("Authorization") apiKey: String
    ): ModelListResponse
}

/**
 * 聊天接口服务
 * 提供AI对话功能，支持普通模式和流式模式
 */
interface ChatApi {
    /**
     * 普通聊天完成接口
     * @param apiKey 认证密钥
     * @param request 聊天请求体
     * @return 聊天响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @POST("chat/completions")
    suspend fun chatCompletion(
        @Header("Authorization") apiKey: String,
        @Body request: ChatRequest
    ): ChatResponse

    /**
     * 流式聊天完成接口
     * @param apiKey 认证密钥
     * @param request 聊天请求体
     * @return 流式响应体
     */
    @Headers("Accept: text/event-stream", "User-Agent: ALin/1.0.0")
    @POST("chat/completions")
    @retrofit2.http.Streaming
    suspend fun chatCompletionStream(
        @Header("Authorization") apiKey: String,
        @Body request: ChatRequest
    ): okhttp3.ResponseBody
}

/**
 * 表情贴纸接口服务
 * 根据情绪获取对应的贴纸资源
 */
interface StickerApi {
    /**
     * 根据情绪获取贴纸
     * @param emotion 情绪标签
     * @return 贴纸响应
     */
    @GET("sticker_api.php")
    suspend fun getSticker(
        @Query("emotion") emotion: String
    ): StickerResponse
}

/**
 * TTS语音合成接口服务
 * 支持多种语音服务提供商
 */
interface TtsApi {
    /**
     * 获取语音列表（OpenAI风格）
     * @param apiKey 认证密钥
     * @return 语音列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("audio/voices")
    suspend fun getVoices(
        @Header("Authorization") apiKey: String
    ): TtsVoicesResponse

    /**
     * 获取硅基语音列表
     * @param apiKey 认证密钥
     * @return 硅基语音列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("audio/voice/list")
    suspend fun getSiliconVoices(
        @Header("Authorization") apiKey: String
    ): SiliconVoiceListResponse

    /**
     * 获取模型列表（语音服务）
     * @param apiKey 认证密钥
     * @return 模型列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("models")
    suspend fun getModels(
        @Header("Authorization") apiKey: String
    ): ModelListResponse

    /**
     * 获取Fish Audio语音列表
     * @param apiKey 认证密钥
     * @return Fish语音列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("v1/voice")
    suspend fun getFishVoices(
        @Header("Authorization") apiKey: String
    ): FishVoiceListResponse

    /**
     * 获取悟声语音列表
     * @param apiKey 认证密钥
     * @return 悟声语音列表响应
     */
    @Headers("Accept: application/json", "User-Agent: ALin/1.0.0")
    @GET("api/voice/list")
    suspend fun getWushengVoices(
        @Header("Authorization") apiKey: String
    ): WushengVoiceListResponse

    /**
     * 生成悟声语音（简单模式）
     * @param apiKey 认证密钥
     * @param request 语音生成请求
     * @return 音频响应体
     */
    @Headers("Accept: */*", "User-Agent: ALin/1.0.0")
    @POST("api/tts/simple-generate")
    suspend fun generateWushengSpeech(
        @Header("Authorization") apiKey: String,
        @Body request: WushengSimpleTtsRequest
    ): okhttp3.ResponseBody
}

/**
 * TTS流式语音合成接口服务
 * 支持流式音频输出
 */
interface TtsStreamApi {
    /**
     * 流式生成语音（OpenAI风格）
     * @param apiKey 认证密钥
     * @param request 语音生成请求
     * @return 音频响应体
     */
    @Headers("Accept: audio/mpeg", "User-Agent: ALin/1.0.0")
    @retrofit2.http.Streaming
    @POST("audio/speech")
    suspend fun generateSpeech(
        @Header("Authorization") apiKey: String,
        @Body request: TtsRequest
    ): okhttp3.ResponseBody

    /**
     * 流式生成Fish Audio语音
     * @param apiKey 认证密钥
     * @param request Fish语音生成请求
     * @return 音频响应体
     */
    @Headers("Accept: audio/mpeg", "User-Agent: ALin/1.0.0")
    @retrofit2.http.Streaming
    @POST("v1/tts")
    suspend fun generateFishSpeech(
        @Header("Authorization") apiKey: String,
        @Body request: FishTtsRequest
    ): okhttp3.ResponseBody
}

/**
 * 天气接口服务
 * 提供IP定位和天气查询功能
 */
interface WeatherApi {
    /**
     * 通过IP获取地理位置
     * @return IP定位响应
     */
    @GET("json/")
    suspend fun getIpLocation(): IpLocationResponse

    /**
     * 通过城市名获取天气
     * @param city 城市名称
     * @param apiKey 天气API密钥
     * @param units 单位（默认metric）
     * @param lang 语言（默认中文）
     * @return 天气响应
     */
    @GET("data/2.5/weather")
    suspend fun getWeatherByCity(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "zh_cn"
    ): WeatherResponse

    /**
     * 通过经纬度获取天气
     * @param lat 纬度
     * @param lon 经度
     * @param apiKey 天气API密钥
     * @param units 单位（默认metric）
     * @param lang 语言（默认中文）
     * @return 天气响应
     */
    @GET("data/2.5/weather")
    suspend fun getWeatherByCoords(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "zh_cn"
    ): WeatherResponse
}

/**
 * ALin后端接口服务
 * 提供用户认证、VIP、积分、同步等核心业务功能
 */
interface AlinBackendApi {
    /**
     * 用户注册
     * @param request 注册请求
     * @return 认证响应
     */
    @POST("api/app/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    /**
     * 发送邮件验证码
     * @param request 发送邮件请求
     * @return 通用响应
     */
    @POST("api/app/send_email_code")
    suspend fun sendEmailCode(@Body request: SendEmailRequest): CommonResponse

    /**
     * 发送重置密码邮件验证码
     */
    @POST("api/app/send_reset_code")
    suspend fun sendResetCode(@Body request: SendEmailRequest): CommonResponse

    /**
     * 重置密码
     */
    @POST("api/app/reset_password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): CommonResponse

    /**
     * 用户登录
     * @param request 登录请求
     * @return 认证响应
     */
    @POST("api/app/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    /**
     * 检查数据库连接状态
     * @return 通用响应
     */
    @GET("api/app/check_db")
    suspend fun checkDb(): CommonResponse

    /**
     * 兑换VIP激活码
     * @param request 兑换请求
     * @return 兑换响应
     */
    @POST("api/app/redeem")
    suspend fun redeemCode(@Body request: RedeemRequest): RedeemResponse

    /**
     * 获取用户VIP状态
     * @param username 用户名
     * @return VIP状态响应
     */
    @GET("api/user/{username}/vip")
    suspend fun getVipStatus(@retrofit2.http.Path("username") username: String): VipStatusResponse

    /**
     * 用户签到
     * @param request 签到请求
     * @return 签到响应
     */
    @POST("api/checkin")
    suspend fun checkin(@Body request: CheckinRequest): CheckinResponse

    /**
     * 获取用户签到状态
     * @param username 用户名
     * @return 签到状态响应
     */
    @GET("api/checkin/status/{username}")
    suspend fun getCheckinStatus(@retrofit2.http.Path("username") username: String): CheckinStatusResponse

    /**
     * 获取用户积分信息
     * @param username 用户名
     * @return 积分信息响应
     */
    @GET("api/user/{username}/points")
    suspend fun getUserPoints(@retrofit2.http.Path("username") username: String): PointsInfoResponse

    /**
     * 消耗积分
     * @param request 积分消耗请求
     * @return 通用响应
     */
    @POST("api/user/consume_points")
    suspend fun consumePoints(@Body request: ConsumePointsRequest): CommonResponse

    /**
     * 添加用户经验值
     * @param request 经验值添加请求
     * @return 通用响应
     */
    @POST("api/user/add_exp")
    suspend fun addUserExp(@Body request: AddExpRequest): CommonResponse

    /**
     * 同步角色数据
     * @param request 角色同步请求
     * @return 通用响应
     */
    @POST("api/sync/character")
    suspend fun syncCharacterData(@Body request: CharacterSyncRequest): CommonResponse

    /**
     * 获取用户每日任务
     * @param username 用户名
     * @return 任务状态列表
     */
    @GET("api/tasks/{username}")
    suspend fun getDailyTasks(@retrofit2.http.Path("username") username: String): List<TaskStatusResponse>

    /**
     * 完成任务
     * @param request 任务完成请求
     * @return 通用响应
     */
    @POST("api/tasks/complete")
    suspend fun completeTask(@Body request: TaskCompleteRequest): CommonResponse

    /**
     * 领取任务奖励
     * @param request 任务完成请求
     * @return 通用响应
     */
    @POST("api/tasks/claim")
    suspend fun claimTaskPoints(@Body request: TaskCompleteRequest): CommonResponse

    /**
     * 获取用户记忆画廊
     * @param username 用户名
     * @return 记忆列表
     */
    @GET("api/memories/{username}")
    suspend fun getMemories(@retrofit2.http.Path("username") username: String): List<MemoryResponse>

    /**
     * 获取用户成就列表
     * @param username 用户名
     * @return 成就列表
     */
    @GET("api/achievements/{username}")
    suspend fun getAchievements(@retrofit2.http.Path("username") username: String): List<AchievementResponse>

    /**
     * 解锁成就
     * @param request 成就解锁请求
     * @return 通用响应
     */
    @POST("api/achievements/unlock")
    suspend fun unlockAchievement(@Body request: UnlockAchievementRequest): CommonResponse

    /**
     * 获取充值URL
     * @param username 用户名
     * @return 充值URL响应
     */
    @GET("api/recharge/url")
    suspend fun getRechargeUrl(@Query("username") username: String): RechargeUrlResponse

    /**
     * 上传聊天消息到云端
     * @param userId 用户ID
     * @param timestamp 时间戳
     * @param signature 签名
     * @param request 同步上传请求
     * @return 同步响应
     */
    @POST("api/sync/upload")
    suspend fun uploadMessages(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String,
        @Body request: SyncUploadRequest
    ): SyncResponse

    /**
     * 从云端下载聊天消息
     * @param userId 用户ID
     * @param verifiedUserId 验证用户ID
     * @param timestamp 时间戳
     * @param signature 签名
     * @return 聊天消息同步列表
     */
    @GET("api/sync/download/{user_id}")
    suspend fun downloadMessages(
        @retrofit2.http.Path("user_id") userId: String,
        @Header("X-User-Id") verifiedUserId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): List<ChatMessageSyncItem>

    /**
     * 上传朋友圈数据到云端
     * @param userId 用户ID
     * @param timestamp 时间戳
     * @param signature 签名
     * @param request 朋友圈同步请求
     * @return 同步响应
     */
    @POST("api/sync/moments/upload")
    suspend fun uploadMoments(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String,
        @Body request: SyncMomentsRequest
    ): SyncResponse

    /**
     * 从云端下载朋友圈数据
     * @param userId 用户ID
     * @param verifiedUserId 验证用户ID
     * @param timestamp 时间戳
     * @param signature 签名
     * @return 朋友圈同步响应
     */
    @GET("api/sync/moments/download/{user_id}")
    suspend fun downloadMoments(
        @retrofit2.http.Path("user_id") userId: String,
        @Header("X-User-Id") verifiedUserId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): SyncMomentsResponse

    /**
     * 删除云端聊天记录
     * @param userId 用户ID
     * @param timestamp 时间戳
     * @param signature 签名
     * @return 同步响应
     */
    @retrofit2.http.DELETE("api/sync/chat")
    suspend fun deleteCloudChat(
        @Header("X-User-Id") userId: String,
        @Header("X-Timestamp") timestamp: String,
        @Header("X-Signature") signature: String
    ): SyncResponse
}

