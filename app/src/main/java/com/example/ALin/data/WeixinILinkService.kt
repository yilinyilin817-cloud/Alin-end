package com.example.ALin.data

import android.content.Context
import android.util.Log
import com.example.ALin.data.weixin.LoginManager
import com.example.ALin.data.weixin.MediaManager
import com.example.ALin.data.weixin.MessageManager
import com.example.ALin.data.weixin.NetworkClientFactory
import com.example.ALin.data.weixin.SessionData
import com.example.ALin.data.weixin.SessionGuard
import com.example.ALin.data.weixin.SessionStateManager
import com.example.ALin.data.weixin.WeixinApiRepository
import com.example.ALin.data.weixin.ConnectionState as WxConnectionState
import com.example.ALin.data.weixin.LoginState as WxLoginState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 微信 OpeniLink 服务（协调器）
 *
 * 负责协调各职责单一的子模块：
 * - [SessionStateManager]  状态与持久化
 * - [WeixinApiRepository]  网络通信
 * - [LoginManager]         登录流程
 * - [SessionGuard]         会话守护 / 自动重登
 * - [MessageManager]       消息收发
 * - [MediaManager]         媒体上传
 *
 * 为保持旧 API 完全兼容，对外仍然暴露嵌套 [ConnectionState] / [LoginState]，
 * 内部通过 [weixin] 包的同名 sealed class 实现，并在边界做映射。
 */
class WeixinILinkService(private val context: Context) {

    companion object {
        const val DEFAULT_BASE_URL = "https://ilinkai.weixin.qq.com/"
        private const val TAG = "WeixinILinkService"
        /** 健康检查间隔：定期确保 token 没有静默失效 */
        private const val HEALTH_CHECK_INTERVAL_MS = 10L * 60 * 1000
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 状态与持久化
    private val sessionManager = SessionStateManager(context)

    // 网络通信
    private val networkClient by lazy { NetworkClientFactory().createClient() }
    private val apiRepository = WeixinApiRepository(
        baseUrlProvider = { sessionManager.baseUrl },
        okHttpClient = networkClient
    )

    // 子业务模块
    // 顺序：先 LoginManager，再 SessionGuard，再 MediaManager / MessageManager
    private val loginManager = LoginManager(sessionManager, apiRepository, scope)
    private val sessionGuard = SessionGuard(
        sessionManager = sessionManager,
        loginManager = loginManager,
        apiRepository = apiRepository,
        scope = scope
    )
    private val mediaManager = MediaManager(sessionManager, apiRepository, sessionGuard)
    private val messageManager = MessageManager(
        context = context,
        sessionManager = sessionManager,
        apiRepository = apiRepository,
        mediaManager = mediaManager,
        sessionGuard = sessionGuard,
        scope = scope
    )

    // ===== 对外暴露的状态 =====
    // 嵌套类与 weixin 包下的同名类结构一致，
    // 通过映射 StateFlow 桥接，使旧 UI 代码引用 WeixinILinkService.LoginState.* 仍可工作。

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    init {
        // 启动映射协程，把 weixin 状态转为对外的嵌套类型
        scope.launch {
            sessionManager.connectionState.collect { ws -> _connectionState.value = ws.toPublic() }
        }
        scope.launch {
            sessionManager.loginState.collect { ws -> _loginState.value = ws.toPublic() }
        }
        // 监听登录状态：进入 LoggedIn 时如果消息循环未跑就拉起
        scope.launch {
            sessionManager.loginState.collect { state ->
                when (state) {
                    is WxLoginState.LoggedIn -> {
                        if (!messageManager.isLoopRunning()) {
                            Log.d(TAG, "Login state -> LoggedIn, start message loop")
                            messageManager.startMessageLoop()
                            sessionGuard.reset()
                        }
                    }
                    else -> { /* 其它状态无需特殊处理 */ }
                }
            }
        }
        // 周期性健康检查：发现 token 静默失效时主动触发重登
        scope.launch {
            while (true) {
                delay(HEALTH_CHECK_INTERVAL_MS)
                sessionGuard.validateSessionIfStale()
            }
        }
        // 恢复之前的会话
        resumeSession()
    }

    private fun WxConnectionState.toPublic(): ConnectionState = when (this) {
        is WxConnectionState.Disconnected -> ConnectionState.Disconnected
        is WxConnectionState.Connecting -> ConnectionState.Connecting
        is WxConnectionState.Connected -> ConnectionState.Connected
        is WxConnectionState.Error -> ConnectionState.Error(this.message)
    }

    private fun WxLoginState.toPublic(): LoginState = when (this) {
        is WxLoginState.Idle -> LoginState.Idle
        is WxLoginState.WaitingForScan -> LoginState.WaitingForScan(this.qrCode)
        is WxLoginState.Scaned -> LoginState.Scaned
        is WxLoginState.LoggedIn -> LoginState.LoggedIn(this.botId, this.userId, this.nickname)
        is WxLoginState.ReLoginRequired -> LoginState.ReLoginRequired(
            reason = this.reason,
            attempt = this.attempt,
            nextRetryInMs = this.nextRetryInMs
        )
        is WxLoginState.Error -> LoginState.Error(this.message)
    }

    var baseUrl: String
        get() = sessionManager.baseUrl
        set(value) {
            sessionManager.baseUrl = value
            apiRepository.refreshApi()
        }

    /** 消息接收回调（保持原签名 suspend） */
    var onMessageReceived: (suspend (content: String, type: String, mediaUrl: String?, msgId: String?) -> Unit)? = null
        set(value) {
            field = value
            messageManager.onMessageReceived = value
        }

    /** 恢复会话（公开以保持兼容） */
    fun resumeSession() {
        val session: SessionData = sessionManager.loadSession() ?: return
        sessionManager.updateLoginState(
            WxLoginState.LoggedIn(
                botId = session.botId,
                userId = session.userId,
                nickname = session.nickname
            )
        )
        startMessageLoop()
    }

    /** 启动登录 */
    fun startLogin() {
        sessionGuard.reset()
        loginManager.startLogin()
    }

    /** 启动消息轮询 */
    private fun startMessageLoop() {
        messageManager.startMessageLoop()
    }

    /** 发送消息（公开 API） */
    fun sendMessage(content: String, type: String = "text") {
        messageManager.sendMessage(content, type)
    }

    /** 登出 */
    fun logout() {
        scope.launch {
            try {
                apiRepository.logout()
            } catch (e: Exception) {
                Log.e(TAG, "Logout error", e)
            }
            messageManager.stopMessageLoop()
            sessionGuard.reset()
            sessionManager.clearSession()
        }
    }

    /** 释放资源 */
    fun cleanup() {
        messageManager.stopMessageLoop()
        scope.cancel()
    }

    // ===== 兼容旧内部类型 =====

    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        object Connected : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    sealed class LoginState {
        object Idle : LoginState()
        data class WaitingForScan(val qrCode: String) : LoginState()
        object Scaned : LoginState()
        data class LoggedIn(val botId: String, val userId: String, val nickname: String?) : LoginState()

        /** 自动重登中：原会话已过期，正在重新拉取二维码 */
        data class ReLoginRequired(
            val reason: String,
            val attempt: Int,
            val nextRetryInMs: Long
        ) : LoginState()

        data class Error(val message: String) : LoginState()
    }
}
