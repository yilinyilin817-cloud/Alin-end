package com.example.ALin.data

import android.content.Context
import android.util.Log
import com.example.ALin.data.api.ChatRequest
import com.example.ALin.data.api.ChatResponse
import com.example.ALin.data.db.ChatMessageEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.util.concurrent.TimeUnit

/**
 * 微信 OpeniLink 服务类
 * 用于与微信 OpeniLink Hub (ClawBot) 进行交互
 * 直接连接，无云端中间层
 */
class WeixinILinkService(private val context: Context) {

    companion object {
        /** 默认的 OpeniLink API 基础URL */
        const val DEFAULT_BASE_URL = "https://ilinkai.weixin.qq.com/"
        /** 日志标签 */
        private const val TAG = "WeixinILinkService"
    }

    /** SharedPreferences 实例，用于存储配置和会话信息 */
    private val prefs = context.getSharedPreferences("weixin_ilink_prefs", Context.MODE_PRIVATE)
    
    /** Moshi JSON解析器 */
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    /** OkHttpClient 实例，配置了30秒超时和日志拦截器 */
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    /** 连接状态密封类 */
    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        object Connected : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    /** 登录状态密封类 */
    sealed class LoginState {
        object Idle : LoginState()
        data class WaitingForScan(val qrCode: String) : LoginState()
        object Scaned : LoginState()
        data class LoggedIn(val botId: String, val userId: String, val nickname: String?) : LoginState()
        data class Error(val message: String) : LoginState()
    }

    /** 连接状态流 */
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    /** 登录状态流 */
    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    /** 消息接收回调 */
    var onMessageReceived: (suspend (content: String, type: String, mediaUrl: String?, msgId: String?) -> Unit)? = null

    /** API基础URL */
    var baseUrl: String
        get() = prefs.getString("base_url", DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) {
            prefs.edit().putString("base_url", value).apply()
            rebuildApi()
        }

    /** OpeniLink API 实例 */
    private var api: OpeniLinkApi? = null
    
    /** 协程作用域 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /** 最后发送消息的用户ID */
    private var lastFromUserId: String
        get() = prefs.getString("last_from_user_id", "") ?: ""
        set(value) = prefs.edit().putString("last_from_user_id", value).apply()

    /** 当前更新缓冲区（用于消息轮询） */
    private var currentUpdateBuf: String
        get() = prefs.getString("update_buf", "") ?: ""
        set(value) = prefs.edit().putString("update_buf", value).apply()

    /** 消息轮询循环是否正在运行 */
    private var isLoopRunning = false

    /** 初始化：重建API并尝试恢复会话 */
    init {
        rebuildApi()
        resumeSession()
    }

    /** 恢复之前的登录会话 */
    fun resumeSession() {
        if (_loginState.value is LoginState.LoggedIn && isLoopRunning) return
        val botToken = prefs.getString("bot_token", "") ?: ""
        val userId = prefs.getString("ilink_user_id", "") ?: ""
        if (botToken.isNotEmpty() && userId.isNotEmpty()) {
            _loginState.value = LoginState.LoggedIn(
                botId = prefs.getString("ilink_bot_id", "") ?: "",
                userId = userId,
                nickname = prefs.getString("nickname", "") ?: ""
            )
            startMessageLoop()
        }
    }

    /** 重建API实例 */
    private fun rebuildApi() {
        val url = if (baseUrl.isBlank() || baseUrl == DEFAULT_BASE_URL) "https://ilinkai.weixin.qq.com/" else (if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
        try {
            api = Retrofit.Builder()
                .baseUrl(url)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(OpeniLinkApi::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to build API", e)
        }
    }

    /**
     * Start the login process by getting a QR code
     */
    fun startLogin() {
        scope.launch {
            _loginState.value = LoginState.Idle
            try {
                Log.d(TAG, "Starting login process...")

                val response = api?.getLoginQr()
                Log.d(TAG, "QR response: $response")

                if (response == null) {
                    Log.e(TAG, "QR response is null")
                    _loginState.value = LoginState.Error("获取二维码失败: 响应为空")
                    return@launch
                }

                if (response.ret != 0) {
                    Log.e(TAG, "QR API returned error: ret=${response.ret}, msg=${response.msg}")
                    _loginState.value = LoginState.Error(response.msg ?: "获取二维码失败 (错误码: ${response.ret})")
                    return@launch
                }

                if (response.qrcode.isNullOrBlank()) {
                    Log.e(TAG, "QR code token is empty")
                    _loginState.value = LoginState.Error("获取二维码失败: 缺少二维码标识")
                    return@launch
                }

                val qrCodeContent = response.qrcodeImgContent ?: response.qrcode!!
                Log.d(TAG, "QR code content: ${qrCodeContent.take(100)}...")
                _loginState.value = LoginState.WaitingForScan(qrCodeContent)
                pollLoginStatus(response.qrcode)

            } catch (e: Exception) {
                Log.e(TAG, "Login error", e)
                _loginState.value = LoginState.Error("登录失败: ${e.message}")
            }
        }
    }

    private fun pollLoginStatus(qrcodeToken: String) {
        scope.launch {
            var polling = true
            while (polling && (_loginState.value is LoginState.WaitingForScan || _loginState.value is LoginState.Scaned)) {
                try {
                    val status = api?.checkLoginStatus(qrcodeToken)
                    Log.d(TAG, "Login status: ${status?.status}")

                    when (status?.status) {
                        "confirmed" -> {
                            val botToken = status.botToken ?: status.credentials?.bot_token ?: ""
                            val botId = status.ilinkBotId ?: status.credentials?.ilink_bot_id ?: ""
                            val userId = status.ilinkUserId ?: status.credentials?.ilink_user_id ?: ""

                            prefs.edit().apply {
                                putString("bot_token", botToken)
                                putString("ilink_bot_id", botId)
                                putString("ilink_user_id", userId)
                                putString("nickname", status.nickname)
                                apply()
                            }

                            _loginState.value = LoginState.LoggedIn(
                                botId = botId,
                                userId = userId,
                                nickname = status.nickname
                            )
                            polling = false
                            startMessageLoop()
                        }
                        "scanned", "scaned" -> {
                            _loginState.value = LoginState.Scaned
                        }
                        "expired" -> {
                            _loginState.value = LoginState.Error("登录二维码已过期，请重试")
                            polling = false
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Poll status error", e)
                }
                delay(2000)
            }
        }
    }

    private fun startMessageLoop() {
        if (isLoopRunning) return
        isLoopRunning = true
        
        scope.launch {
            var lastSuccessTime = System.currentTimeMillis()
            var errorCount = 0
            
            while (_loginState.value is LoginState.LoggedIn) {
                try {
                    val botToken = prefs.getString("bot_token", "") ?: ""
                    val uin = generateWechatUin()
                    
                    // 主动心跳：如果超过10分钟无消息，发送一次保活请求
                    val now = System.currentTimeMillis()
                    if (now - lastSuccessTime > 10 * 60 * 1000) {
                        Log.i(TAG, "Sending proactive heartbeat...")
                    }

                    Log.d(TAG, "Polling for updates with buf: ${currentUpdateBuf.take(20)}...")
                    val response = api?.getUpdates(
                        auth = "Bearer $botToken",
                        uin = uin,
                        request = GetUpdatesRequest(BaseInfo("1.0.2"), currentUpdateBuf)
                    )
                    Log.d(TAG, "GetUpdates response: $response")
                    
                    if (response != null && (response.ret == 0 || response.errcode == 0 || (response.ret == null && response.errcode == null))) {
                        lastSuccessTime = System.currentTimeMillis()
                        errorCount = 0
                        currentUpdateBuf = response.get_updates_buf ?: response.sync_buf ?: currentUpdateBuf
                        val messages = response.msgs ?: response.msg_list
                        messages?.forEach { msg ->
                            handleIncomingMessage(msg)
                        }
                    } else if (response?.ret == -14 || response?.errcode == -14) {
                        Log.w(TAG, "Session expired (-14)")
                        _loginState.value = LoginState.Error("Session已过期")
                        break
                    } else {
                        Log.w(TAG, "GetUpdates returned non-zero ret: ${response?.ret ?: response?.errcode}")
                        errorCount++
                        val delay = (2000L * errorCount).coerceAtMost(30000L)
                        delay(delay)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "GetUpdates network error", e)
                    errorCount++
                    val delay = (5000L * errorCount).coerceAtMost(60000L)
                    delay(delay)
                }
            }
            isLoopRunning = false
        }
    }

    private fun generateWechatUin(): String {
        val randomBytes = java.security.SecureRandom().generateSeed(4)
        val uin = (randomBytes[0].toLong() and 0xFF shl 24) or
                  (randomBytes[1].toLong() and 0xFF shl 16) or
                  (randomBytes[2].toLong() and 0xFF shl 8) or
                  (randomBytes[3].toLong() and 0xFF)
        return android.util.Base64.encodeToString(uin.toString().toByteArray(), android.util.Base64.NO_WRAP)
    }

    private fun handleIncomingMessage(msg: ILinkMsg) {
        scope.launch {
            prefs.edit().putString("last_context_token", msg.context_token).apply()
            lastFromUserId = msg.from_user_id ?: ""

            val content = extractText(msg)
            val type = when {
                msg.item_list?.any { it.type == 1 } == true -> "text"
                msg.item_list?.any { it.type == 2 } == true -> "image"
                msg.item_list?.any { it.type == 3 } == true -> "voice"
                else -> "other"
            }
            onMessageReceived?.invoke(content, type, null, msg.msg_id)
        }
    }

    private fun extractText(message: ILinkMsg): String {
        message.item_list?.forEach { item ->
            when (item.type) {
                1 -> item.text_item?.text?.let { return it }
                3 -> item.voice_item?.text?.let { return "[语音] $it" }
                2 -> return "[图片]"
                4 -> return "[文件] ${item.file_item?.file_name ?: ""}"
                5 -> return "[视频]"
            }
        }
        return "[空消息]"
    }

    fun sendMessage(content: String, type: String = "text") {
        if (_loginState.value !is LoginState.LoggedIn) {
            Log.w(TAG, "Skipping sendMessage: Not logged in")
            return
        }

        scope.launch {
            try {
                val botToken = prefs.getString("bot_token", "") ?: ""
                val uin = generateWechatUin()
                val contextToken = prefs.getString("last_context_token", "") ?: ""

                if (lastFromUserId.isBlank()) {
                    Log.w(TAG, "Skipping sendMessage: lastFromUserId is empty")
                    return@launch
                }

                val clientId = "android-${java.util.UUID.randomUUID()}"
                Log.d(TAG, "Sending message ($type) to $lastFromUserId...")

                var mediaInfo: MediaInfo? = null
                if (type == "image" || type == "voice") {
                    val file = if (content.startsWith("http")) {
                        downloadToTempFile(content)
                    } else {
                        val f = java.io.File(content)
                        if (f.exists()) f else null
                    }
                    
                    if (file != null) {
                        mediaInfo = uploadMedia(file, if (type == "image") 2 else 3)
                    }
                }

                val item = when (type) {
                    "image" -> MessageItem(type = 2, text_item = null, image_item = ImageItem(media = mediaInfo, url = content), voice_item = null, file_item = null, video_item = null)
                    "voice" -> MessageItem(type = 3, text_item = null, image_item = null, voice_item = VoiceItem(media = mediaInfo, text = null), file_item = null, video_item = null)
                    else -> MessageItem(type = 1, text_item = TextItem(text = content), image_item = null, voice_item = null, file_item = null, video_item = null)
                }

                val request = SendMessageRequest(
                    base_info = BaseInfo("1.0.2"),
                    msg = MessageBody(
                        to_user_id = lastFromUserId,
                        client_id = clientId,
                        message_type = 2,
                        message_state = 2,
                        context_token = contextToken,
                        item_list = listOf(item)
                    )
                )

                val response = api?.sendMessage("Bearer $botToken", uin, request)
                Log.d(TAG, "SendMessage response: $response")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send msg", e)
            }
        }
    }

    private suspend fun downloadToTempFile(url: String): java.io.File? {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(url).build()
                val response = okHttpClient.newCall(request).execute()
                if (!response.isSuccessful) return@withContext null
                
                val tempFile = java.io.File.createTempFile("weixin_upload", null, context.cacheDir)
                response.body?.byteStream()?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                tempFile
            } catch (e: Exception) {
                Log.e(TAG, "Failed to download temp file", e)
                null
            }
        }
    }

    private suspend fun uploadMedia(file: java.io.File, type: Int): MediaInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val botToken = prefs.getString("bot_token", "") ?: ""
                val uin = generateWechatUin()
                
                Log.d(TAG, "Getting upload URL for type $type, size ${file.length()}...")
                val response = api?.getUploadUrl("Bearer $botToken", uin, type, file.length())
                Log.d(TAG, "UploadUrl response: $response")

                if (response?.errcode == -14) {
                    Log.w(TAG, "Session expired during upload, triggering re-login...")
                    _loginState.value = LoginState.Error("Session已过期")
                    return@withContext null
                }
                
                if (response?.ret != 0 || response?.url.isNullOrBlank()) {
                    Log.e(TAG, "Failed to get upload URL: ret=${response?.ret}, msg=${response?.errmsg}")
                    return@withContext null
                }
                
                val aesKey = response.aesKey ?: ""
                val encryptedData = encryptAesEcb(file.readBytes(), aesKey)
                
                val mediaType = "application/octet-stream".toMediaTypeOrNull()
                val requestBody = RequestBody.create(mediaType, encryptedData)
                val uploadRequest = Request.Builder().url(response.url!!).put(requestBody).build()
                
                val uploadResponse = okHttpClient.newCall(uploadRequest).execute()
                Log.d(TAG, "Media upload response: ${uploadResponse.code}")
                if (!uploadResponse.isSuccessful) return@withContext null
                
                MediaInfo(
                    encrypt_query_param = response.encryptQueryParam,
                    aes_key = aesKey,
                    encrypt_type = 1
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload media", e)
                null
            }
        }
    }

    private fun encryptAesEcb(data: ByteArray, keyBase64: String): ByteArray {
        val keyBytes = android.util.Base64.decode(keyBase64, android.util.Base64.DEFAULT)
        val secretKey = javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
        val cipher = javax.crypto.Cipher.getInstance("AES/ECB/PKCS7Padding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(data)
    }

    fun logout() {
        scope.launch {
            try {
                api?.logout()
                _loginState.value = LoginState.Idle
                _connectionState.value = ConnectionState.Disconnected
            } catch (e: Exception) {
                Log.e(TAG, "Logout error", e)
            }
        }
    }

    interface OpeniLinkApi {
        @GET("ilink/bot/get_bot_qrcode")
        suspend fun getLoginQr(@Query("bot_type") botType: Int = 3): QrResponse

        @GET("ilink/bot/get_qrcode_status")
        suspend fun checkLoginStatus(@Query("qrcode") qrcode: String): StatusResponse

        @GET("ilink/bot/getuploadurl")
        suspend fun getUploadUrl(
            @Header("Authorization") auth: String,
            @Header("X-WECHAT-UIN") uin: String,
            @Query("type") type: Int,
            @Query("file_size") fileSize: Long
        ): UploadUrlResponse

        @Headers("AuthorizationType: ilink_bot_token")
        @POST("ilink/bot/getupdates")
        suspend fun getUpdates(
            @Header("Authorization") auth: String,
            @Header("X-WECHAT-UIN") uin: String,
            @Body request: GetUpdatesRequest
        ): GetUpdatesResponse

        @Headers("AuthorizationType: ilink_bot_token")
        @POST("ilink/bot/sendmessage")
        suspend fun sendMessage(
            @Header("Authorization") auth: String,
            @Header("X-WECHAT-UIN") uin: String,
            @Body request: SendMessageRequest
        ): CommonResponse

        @POST("ilink/bot/channel_reset")
        suspend fun logout(): CommonResponse
    }

    data class BaseInfo(val channel_version: String)
    data class BaseInfoRequest(val base_info: BaseInfo)
    
    data class QrResponse(
        val ret: Int,
        val msg: String?,
        val qrcode: String?,
        @com.squareup.moshi.Json(name = "qrcode_img_content") val qrcodeImgContent: String?,
        @com.squareup.moshi.Json(name = "expire_time") val expireTime: Long?
    )

    data class UploadUrlResponse(
        val ret: Int? = null,
        val errcode: Int? = null,
        val errmsg: String? = null,
        val url: String? = null,
        @com.squareup.moshi.Json(name = "encrypt_query_param") val encryptQueryParam: String? = null,
        @com.squareup.moshi.Json(name = "aes_key") val aesKey: String? = null
    )

    data class StatusResponse(
        val ret: Int?,
        val status: String?,
        val nickname: String?,
        @com.squareup.moshi.Json(name = "bot_token") val botToken: String?,
        @com.squareup.moshi.Json(name = "ilink_bot_id") val ilinkBotId: String?,
        @com.squareup.moshi.Json(name = "ilink_user_id") val ilinkUserId: String?,
        val baseurl: String?,
        val credentials: Credentials?
    )
    data class Credentials(
        @com.squareup.moshi.Json(name = "bot_token") val bot_token: String,
        @com.squareup.moshi.Json(name = "ilink_bot_id") val ilink_bot_id: String,
        @com.squareup.moshi.Json(name = "ilink_user_id") val ilink_user_id: String
    )

    data class GetUpdatesRequest(val base_info: BaseInfo, val get_updates_buf: String)
    data class GetUpdatesResponse(
        val ret: Int? = null,
        val errcode: Int? = null,
        val sync_buf: String? = null,
        val get_updates_buf: String? = null,
        val msg_list: List<ILinkMsg>? = null,
        val msgs: List<ILinkMsg>? = null
    )

    data class ILinkMsg(
        @com.squareup.moshi.Json(name = "msg_id") val msg_id: String?,
        @com.squareup.moshi.Json(name = "from_user_id") val from_user_id: String?,
        @com.squareup.moshi.Json(name = "to_user_id") val to_user_id: String?,
        @com.squareup.moshi.Json(name = "message_type") val message_type: Int?,
        @com.squareup.moshi.Json(name = "message_state") val message_state: Int?,
        @com.squareup.moshi.Json(name = "context_token") val context_token: String,
        @com.squareup.moshi.Json(name = "create_time_ms") val create_time_ms: Long?,
        @com.squareup.moshi.Json(name = "item_list") val item_list: List<MessageItem>?
    )

    data class MessageItem(
        val type: Int,
        @com.squareup.moshi.Json(name = "text_item") val text_item: TextItem?,
        @com.squareup.moshi.Json(name = "image_item") val image_item: ImageItem?,
        @com.squareup.moshi.Json(name = "voice_item") val voice_item: VoiceItem?,
        @com.squareup.moshi.Json(name = "file_item") val file_item: FileItem?,
        @com.squareup.moshi.Json(name = "video_item") val video_item: VideoItem?
    )

    data class TextItem(val text: String?)
    data class ImageItem(val media: MediaInfo?, @com.squareup.moshi.Json(name = "thumb_media") val thumb_media: MediaInfo? = null, val url: String? = null)
    data class VoiceItem(val media: MediaInfo?, val text: String?)
    data class FileItem(@com.squareup.moshi.Json(name = "file_name") val file_name: String?, val media: MediaInfo?, val len: String?)
    data class VideoItem(val media: MediaInfo?, @com.squareup.moshi.Json(name = "thumb_media") val thumb_media: MediaInfo?)
    data class MediaInfo(
        @com.squareup.moshi.Json(name = "encrypt_query_param") val encrypt_query_param: String?,
        @com.squareup.moshi.Json(name = "aes_key") val aes_key: String?,
        @com.squareup.moshi.Json(name = "encrypt_type") val encrypt_type: Int?
    )

    data class TextMsg(val content: String)
    
    data class SendMessageRequest(
        val base_info: BaseInfo,
        val msg: MessageBody
    )

    data class MessageBody(
        val from_user_id: String = "",
        val to_user_id: String,
        val client_id: String,
        val message_type: Int,
        val message_state: Int,
        val context_token: String,
        val item_list: List<MessageItem>
    )

    data class CommonResponse(
        val ret: Int? = null,
        val errcode: Int? = null,
        val msg: String? = null,
        val errmsg: String? = null
    )
}
