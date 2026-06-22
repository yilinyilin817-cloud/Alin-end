package com.example.ALin.data.weixin

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 微信会话状态管理器
 * 统一管理 SharedPreferences 持久化、连接状态和登录状态
 */
class SessionStateManager(context: Context) {

    companion object {
        const val PREFS_NAME = "weixin_ilink_prefs"
        const val DEFAULT_BASE_URL = "https://ilinkai.weixin.qq.com/"

        private const val KEY_BOT_TOKEN = "bot_token"
        private const val KEY_ILINK_BOT_ID = "ilink_bot_id"
        private const val KEY_ILINK_USER_ID = "ilink_user_id"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_LAST_FROM_USER_ID = "last_from_user_id"
        private const val KEY_UPDATE_BUF = "update_buf"
        private const val KEY_LAST_CONTEXT_TOKEN = "last_context_token"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_LOGIN_TIME = "login_time"
        private const val KEY_LAST_VALIDATE_TIME = "last_validate_time"
        private const val KEY_RELOGIN_ATTEMPTS = "relogin_attempts"

        /** 会话被视为可疑（需主动校验）的最大空闲时长 */
        const val SESSION_STALE_THRESHOLD_MS = 30L * 60 * 1000
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    /** API 基础 URL */
    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) {
            prefs.edit().putString(KEY_BASE_URL, value).apply()
        }

    /** 最后一次发送消息的用户 ID */
    var lastFromUserId: String
        get() = prefs.getString(KEY_LAST_FROM_USER_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_FROM_USER_ID, value).apply()

    /** 消息轮询游标 */
    var currentUpdateBuf: String
        get() = prefs.getString(KEY_UPDATE_BUF, "") ?: ""
        set(value) = prefs.edit().putString(KEY_UPDATE_BUF, value).apply()

    /** 获取当前上下文的 token */
    fun getContextToken(): String =
        prefs.getString(KEY_LAST_CONTEXT_TOKEN, "") ?: ""

    /** 保存当前上下文的 token */
    fun setContextToken(token: String) {
        prefs.edit().putString(KEY_LAST_CONTEXT_TOKEN, token).apply()
    }

    /** 获取 botToken */
    fun getBotToken(): String =
        prefs.getString(KEY_BOT_TOKEN, "") ?: ""

    /** 保存会话信息（登录成功后调用） */
    fun saveSession(sessionData: SessionData) {
        val now = System.currentTimeMillis()
        prefs.edit().apply {
            putString(KEY_BOT_TOKEN, sessionData.botToken)
            putString(KEY_ILINK_BOT_ID, sessionData.botId)
            putString(KEY_ILINK_USER_ID, sessionData.userId)
            putString(KEY_NICKNAME, sessionData.nickname)
            putString(KEY_LAST_FROM_USER_ID, sessionData.lastFromUserId)
            putString(KEY_UPDATE_BUF, sessionData.currentUpdateBuf)
            putLong(KEY_LOGIN_TIME, now)
            putLong(KEY_LAST_VALIDATE_TIME, now)
            putInt(KEY_RELOGIN_ATTEMPTS, 0)
            apply()
        }
    }

    /** 从 SharedPreferences 中恢复会话；若不存在则返回 null */
    fun loadSession(): SessionData? {
        val botToken = getBotToken()
        val userId = prefs.getString(KEY_ILINK_USER_ID, "") ?: ""
        if (botToken.isEmpty() || userId.isEmpty()) return null

        return SessionData(
            botToken = botToken,
            botId = prefs.getString(KEY_ILINK_BOT_ID, "") ?: "",
            userId = userId,
            nickname = prefs.getString(KEY_NICKNAME, "") ?: "",
            lastFromUserId = lastFromUserId,
            currentUpdateBuf = currentUpdateBuf
        )
    }

    /** 记录会话最近一次成功通讯（用于判断是否需要主动校验） */
    fun touchValidated() {
        prefs.edit()
            .putLong(KEY_LAST_VALIDATE_TIME, System.currentTimeMillis())
            .apply()
    }

    /** 当前会话是否已经长时间没有成功通讯，需要主动校验 */
    fun isSessionStale(): Boolean {
        val lastValidate = prefs.getLong(KEY_LAST_VALIDATE_TIME, 0L)
        if (lastValidate <= 0L) return true
        return System.currentTimeMillis() - lastValidate > SESSION_STALE_THRESHOLD_MS
    }

    /** 自增并返回连续自动重登失败次数 */
    fun incrementReloginAttempts(): Int {
        val current = prefs.getInt(KEY_RELOGIN_ATTEMPTS, 0) + 1
        prefs.edit().putInt(KEY_RELOGIN_ATTEMPTS, current).apply()
        return current
    }

    /** 重置连续自动重登计数 */
    fun resetReloginAttempts() {
        prefs.edit().putInt(KEY_RELOGIN_ATTEMPTS, 0).apply()
    }

    /** 清除会话（登出时调用） */
    fun clearSession() {
        prefs.edit().clear().apply()
        _loginState.value = LoginState.Idle
        _connectionState.value = ConnectionState.Disconnected
    }

    fun updateLoginState(state: LoginState) {
        _loginState.value = state
    }

    fun updateConnectionState(state: ConnectionState) {
        _connectionState.value = state
    }
}
