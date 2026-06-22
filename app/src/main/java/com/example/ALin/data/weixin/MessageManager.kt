package com.example.ALin.data.weixin

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.min

/**
 * 消息管理器
 * 负责消息轮询、消息解析、消息发送
 */
class MessageManager(
    private val context: Context,
    private val sessionManager: SessionStateManager,
    private val apiRepository: WeixinApiRepository,
    private val mediaManager: MediaManager,
    private val sessionGuard: SessionGuard,
    private val scope: CoroutineScope
) {

    companion object {
        private const val TAG = "MessageManager"
        private const val HEARTBEAT_INTERVAL_MS = 10L * 60 * 1000
        /** 主动校验：超过该空闲时长时，主动发一次轻量请求以验证 token */
        private const val STALE_CHECK_INTERVAL_MS = 30L * 60 * 1000
        private const val MAX_NORMAL_BACKOFF_MS = 30_000L
        private const val MAX_NETWORK_BACKOFF_MS = 60_000L
        private const val TEXT_TYPE = 1
        private const val IMAGE_TYPE = 2
        private const val VOICE_TYPE = 3
        private const val FILE_TYPE = 4
        private const val VIDEO_TYPE = 5
    }

    /** 消息接收回调 */
    var onMessageReceived: (suspend (content: String, type: String, mediaUrl: String?, msgId: String?) -> Unit)? =
        null

    @Volatile
    private var isLoopRunning = false
    private var loopJob: Job? = null

    /** 当前消息轮询是否在跑（供 WeixinILinkService 判断是否需要重启） */
    fun isLoopRunning(): Boolean = isLoopRunning

    /**
     * 启动消息轮询（如果已经在运行则忽略）
     */
    fun startMessageLoop() {
        if (isLoopRunning) return
        isLoopRunning = true

        loopJob = scope.launch {
            var lastSuccessTime = System.currentTimeMillis()
            var lastStaleCheck = System.currentTimeMillis()
            var errorCount = 0

            while (sessionManager.loginState.value is LoginState.LoggedIn) {
                try {
                    val botToken = sessionManager.getBotToken()
                    if (botToken.isEmpty()) {
                        // 没有可用 token，触发自动重登
                        Log.w(TAG, "Empty botToken, trigger re-login")
                        sessionGuard.onSessionExpired("本地缺少 botToken")
                        break
                    }
                    val uin = generateWechatUin()

                    val now = System.currentTimeMillis()
                    if (now - lastSuccessTime > HEARTBEAT_INTERVAL_MS) {
                        Log.i(TAG, "Sending proactive heartbeat...")
                    }
                    if (now - lastStaleCheck > STALE_CHECK_INTERVAL_MS) {
                        lastStaleCheck = now
                        sessionGuard.validateSessionIfStale()
                    }

                    val buf = sessionManager.currentUpdateBuf
                    Log.d(TAG, "Polling for updates with buf: ${buf.take(20)}...")
                    val result = apiRepository.getUpdates(
                        botToken = botToken,
                        uin = uin,
                        request = GetUpdatesRequest(BaseInfo("1.0.2"), buf)
                    )

                    val response = result.getOrNull()
                    Log.d(TAG, "GetUpdates response: $response")

                    if (response != null && isSuccessResponse(response)) {
                        lastSuccessTime = System.currentTimeMillis()
                        errorCount = 0
                        sessionManager.touchValidated()
                        sessionManager.currentUpdateBuf =
                            response.get_updates_buf ?: response.sync_buf ?: sessionManager.currentUpdateBuf
                        val messages = response.msgs ?: response.msg_list
                        messages?.forEach { msg -> handleIncomingMessage(msg) }
                    } else if (SessionErrors.isExpired(response?.ret, response?.errcode)) {
                        // 会话失效：交给 SessionGuard 自动重登，不要把状态置为 Error
                        Log.w(TAG, "Session expired (${SessionErrors.EXPIRED_CODE})")
                        sessionGuard.onSessionExpired("消息轮询返回 -14")
                        break
                    } else {
                        Log.w(TAG, "GetUpdates returned non-zero ret: ${response?.ret ?: response?.errcode}")
                        errorCount++
                        val backoff = (2_000L * errorCount).coerceAtMost(MAX_NORMAL_BACKOFF_MS)
                        delay(backoff)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "GetUpdates network error", e)
                    errorCount++
                    val backoff = min(5_000L * errorCount, MAX_NETWORK_BACKOFF_MS)
                    delay(backoff)
                }
            }
            isLoopRunning = false
        }
    }

    fun stopMessageLoop() {
        loopJob?.cancel()
        loopJob = null
        isLoopRunning = false
    }

    /**
     * 发送一条消息
     */
    fun sendMessage(content: String, type: String = "text") {
        if (sessionManager.loginState.value !is LoginState.LoggedIn) {
            Log.w(TAG, "Skipping sendMessage: Not logged in")
            return
        }

        scope.launch {
            try {
                val botToken = sessionManager.getBotToken()
                if (botToken.isEmpty()) {
                    sessionGuard.onSessionExpired("sendMessage 缺少 botToken")
                    return@launch
                }
                val uin = generateWechatUin()
                val contextToken = sessionManager.getContextToken()
                val lastFromUserId = sessionManager.lastFromUserId

                if (lastFromUserId.isBlank()) {
                    Log.w(TAG, "Skipping sendMessage: lastFromUserId is empty")
                    return@launch
                }

                val clientId = "android-${UUID.randomUUID()}"
                Log.d(TAG, "Sending message ($type) to $lastFromUserId...")

                var uploadedMediaInfo: UploadedMediaInfo? = null
                if (type == "image" || type == "voice") {
                    val mediaTypeInt = if (type == "image") IMAGE_TYPE else VOICE_TYPE
                    val file = resolveMediaFile(content)
                    if (file != null) {
                        uploadedMediaInfo = mediaManager.uploadMedia(file, mediaTypeInt)
                    }
                }

                val item = when (type) {
                    "image" -> {
                        // 根据官方协议构造 ImageItem
                        val mediaInfo = if (uploadedMediaInfo != null) {
                            // 将 hex 格式的 aeskey 转换为 base64 格式
                            val aesKeyBytes = hexStringToByteArray(uploadedMediaInfo.aesKeyHex)
                            val aesKeyBase64 = android.util.Base64.encodeToString(aesKeyBytes, android.util.Base64.NO_WRAP)
                            MediaInfo(
                                encrypt_query_param = uploadedMediaInfo.downloadParam,
                                aes_key = aesKeyBase64,
                                encrypt_type = 1
                            )
                        } else null
                        
                        MessageItem(
                            type = IMAGE_TYPE,
                            text_item = null,
                            image_item = ImageItem(
                                media = mediaInfo,
                                mid_size = uploadedMediaInfo?.fileSize
                            ),
                            voice_item = null,
                            file_item = null,
                            video_item = null
                        )
                    }

                    "voice" -> {
                        val mediaInfo = if (uploadedMediaInfo != null) {
                            val aesKeyBytes = hexStringToByteArray(uploadedMediaInfo.aesKeyHex)
                            val aesKeyBase64 = android.util.Base64.encodeToString(aesKeyBytes, android.util.Base64.NO_WRAP)
                            MediaInfo(
                                encrypt_query_param = uploadedMediaInfo.downloadParam,
                                aes_key = aesKeyBase64,
                                encrypt_type = 1
                            )
                        } else null
                        
                        MessageItem(
                            type = VOICE_TYPE,
                            text_item = null,
                            image_item = null,
                            voice_item = VoiceItem(media = mediaInfo, text = null),
                            file_item = null,
                            video_item = null
                        )
                    }

                    else -> MessageItem(
                        type = TEXT_TYPE,
                        text_item = TextItem(text = content),
                        image_item = null,
                        voice_item = null,
                        file_item = null,
                        video_item = null
                    )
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

                val result = apiRepository.sendMessage(botToken, uin, request)
                val resp = result.getOrNull()
                if (SessionErrors.isExpired(resp?.ret, resp?.errcode)) {
                    Log.w(TAG, "sendMessage: session expired")
                    sessionGuard.onSessionExpired("sendMessage 返回 -14")
                } else {
                    sessionManager.touchValidated()
                }
                Log.d(TAG, "SendMessage result: $result")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send msg", e)
            }
        }
    }

    /**
     * 解析媒体文件：远程 URL 先下载到本地，否则直接使用本地路径
     */
    private suspend fun resolveMediaFile(content: String): java.io.File? {
        return if (content.startsWith("http")) {
            val result = apiRepository.downloadToTempFile(content, context.cacheDir)
            result.getOrNull()
        } else {
            val f = java.io.File(content)
            if (f.exists()) f else null
        }
    }

    private suspend fun handleIncomingMessage(msg: ILinkMsg) {
        sessionManager.setContextToken(msg.context_token)
        sessionManager.lastFromUserId = msg.from_user_id ?: ""

        val content = extractText(msg)
        val type = when {
            msg.item_list?.any { it.type == TEXT_TYPE } == true -> "text"
            msg.item_list?.any { it.type == IMAGE_TYPE } == true -> "image"
            msg.item_list?.any { it.type == VOICE_TYPE } == true -> "voice"
            else -> "other"
        }
        onMessageReceived?.invoke(content, type, null, msg.msg_id)
    }

    private fun extractText(message: ILinkMsg): String {
        message.item_list?.forEach { item ->
            when (item.type) {
                TEXT_TYPE -> item.text_item?.text?.let { return it }
                VOICE_TYPE -> item.voice_item?.text?.let { return "[语音] $it" }
                IMAGE_TYPE -> return "[图片]"
                FILE_TYPE -> return "[文件] ${item.file_item?.file_name ?: ""}"
                VIDEO_TYPE -> return "[视频]"
            }
        }
        return "[空消息]"
    }

    private fun isSuccessResponse(response: GetUpdatesResponse): Boolean {
        return response.ret == 0 || response.errcode == 0 ||
            (response.ret == null && response.errcode == null)
    }

    private fun generateWechatUin(): String {
        val randomBytes = SecureRandom().generateSeed(4)
        val uin = (randomBytes[0].toLong() and 0xFF shl 24) or
            (randomBytes[1].toLong() and 0xFF shl 16) or
            (randomBytes[2].toLong() and 0xFF shl 8) or
            (randomBytes[3].toLong() and 0xFF)
        return Base64.encodeToString(uin.toString().toByteArray(), Base64.NO_WRAP)
    }

    /**
     * 将十六进制字符串转换为字节数组
     */
    private fun hexStringToByteArray(hex: String): ByteArray {
        val len = hex.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }
}
