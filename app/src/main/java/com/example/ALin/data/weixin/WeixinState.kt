package com.example.ALin.data.weixin

/**
 * 微信服务连接状态
 */
sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    object Connected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

/**
 * 微信服务登录状态
 */
sealed class LoginState {
    object Idle : LoginState()
    data class WaitingForScan(val qrCode: String) : LoginState()
    object Scaned : LoginState()
    data class LoggedIn(val botId: String, val userId: String, val nickname: String?) : LoginState()

    /** 自动重新登录中（已检测到原会话过期，正在重新拉取二维码） */
    data class ReLoginRequired(
        val reason: String,
        val attempt: Int,
        val nextRetryInMs: Long
    ) : LoginState()

    data class Error(val message: String) : LoginState()
}

/**
 * 持久化的会话数据
 */
data class SessionData(
    val botToken: String = "",
    val botId: String = "",
    val userId: String = "",
    val nickname: String? = null,
    val lastFromUserId: String = "",
    val currentUpdateBuf: String = ""
)
