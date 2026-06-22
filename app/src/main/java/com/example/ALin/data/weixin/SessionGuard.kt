package com.example.ALin.data.weixin

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * 会话守护器
 *
 * 解决「登录容易过期」问题：任何业务模块在检测到 token 失效时调用 [onSessionExpired]，
 * 由本类统一触发自动重登，避免把状态硬性置为 Error 让用户必须手动重新扫码。
 *
 * 设计要点：
 * 1. 同一时刻只有一个自动重登流程在跑（[inFlight] 防止雪崩）。
 * 2. 采用指数退避（最长 5 分钟），连续多次失败后保留上下文，等待用户介入。
 * 3. 自动重登期间，会话状态被切到 [LoginState.ReLoginRequired]，UI 可以提示用户。
 * 4. 主动校验：[validateSessionIfStale] 在轮询空闲超过阈值时主动发一次轻量请求，
 *    避免一直等到真正发消息才发现 token 已失效。
 */
class SessionGuard(
    private val sessionManager: SessionStateManager,
    private val loginManager: LoginManager,
    private val apiRepository: WeixinApiRepository,
    private val scope: CoroutineScope
) {

    companion object {
        private const val TAG = "SessionGuard"

        /** 首次重登前的等待时间 */
        private const val INITIAL_RETRY_DELAY_MS = 5_000L
        /** 退避上限 */
        private const val MAX_RETRY_DELAY_MS = 5L * 60 * 1000
        /** 自动重登连续失败超过此次数后停止自动尝试 */
        private const val MAX_AUTO_RELOGIN_ATTEMPTS = 12
    }

    @Volatile
    private var inFlight: Job? = null

    /**
     * 当任意业务模块发现会话失效时调用。
     * 重复调用会合并为一次重登，不会触发并发请求。
     */
    fun onSessionExpired(reason: String) {
        if (inFlight?.isActive == true) {
            Log.d(TAG, "Re-login already in flight, ignore: $reason")
            return
        }
        val session = sessionManager.loadSession()
        if (session == null) {
            // 没有可恢复的会话，提示用户手动登录
            Log.w(TAG, "No persisted session, fallback to manual login: $reason")
            sessionManager.updateLoginState(LoginState.Error("登录已过期，请重新扫码"))
            return
        }

        inFlight = scope.launch {
            attemptRelogin(reason, session.userId)
        }
    }

    private suspend fun attemptRelogin(reason: String, userId: String) {
        var attempt = 0
        var delayMs = INITIAL_RETRY_DELAY_MS

        while (attempt < MAX_AUTO_RELOGIN_ATTEMPTS) {
            attempt = sessionManager.incrementReloginAttempts()
            Log.w(TAG, "Auto re-login attempt #$attempt for $userId, reason=$reason")
            sessionManager.updateLoginState(
                LoginState.ReLoginRequired(
                    reason = reason,
                    attempt = attempt,
                    nextRetryInMs = delayMs
                )
            )

            // 给 UI 一个倒计时体验，再开始实际重登
            delay(delayMs)

            // 在退避期间用户可能已经手动登出，状态不再需要重登
            val current = sessionManager.loginState.value
            if (current is LoginState.Error || current is LoginState.LoggedIn) {
                Log.d(TAG, "Abort re-login: state changed to $current")
                return
            }

            val ok = tryRelogin()
            if (ok) {
                Log.i(TAG, "Auto re-login succeeded after $attempt attempts")
                sessionManager.resetReloginAttempts()
                return
            }

            delayMs = min(delayMs * 2, MAX_RETRY_DELAY_MS)
        }

        Log.e(TAG, "Auto re-login exhausted after $MAX_AUTO_RELOGIN_ATTEMPTS attempts")
        sessionManager.updateLoginState(
            LoginState.Error("自动重新登录失败，请手动扫码重新登录")
        )
    }

    /**
     * 真正执行一次重登：复用 [LoginManager.startLogin]。
     * 因为底层在协程中跑，我们只能借助状态机判断是否成功：
     * - 状态进入 LoggedIn 视为成功
     * - 状态进入 Error 或长时间仍是 WaitingForScan/Idle 视为失败
     */
    private suspend fun tryRelogin(): Boolean {
        sessionManager.updateLoginState(LoginState.Idle)
        loginManager.startLogin()

        // 等待至多 65s（>60s 的二维码有效期）
        val deadline = System.currentTimeMillis() + 65_000L
        while (System.currentTimeMillis() < deadline) {
            when (val state = sessionManager.loginState.value) {
                is LoginState.LoggedIn -> return true
                is LoginState.Error -> return false
                is LoginState.Idle,
                is LoginState.WaitingForScan,
                is LoginState.Scaned,
                is LoginState.ReLoginRequired -> { /* 继续等待 */ }
            }
            delay(1_000L)
        }
        Log.w(TAG, "tryRelogin timeout, state=${sessionManager.loginState.value}")
        return false
    }

    /**
     * 在轮询空闲时间过长时主动校验一次 token，
     * 发现失效立刻触发重登，而不是等到下一次 sendMessage 才失败。
     */
    fun validateSessionIfStale() {
        if (sessionManager.loginState.value !is LoginState.LoggedIn) return
        if (!sessionManager.isSessionStale()) return

        scope.launch {
            try {
                val botToken = sessionManager.getBotToken()
                if (botToken.isEmpty()) return@launch
                val uin = apiRepository.let { _ ->
                    // generateUin 与 MessageManager 中的实现保持一致
                    val randomBytes = java.security.SecureRandom().generateSeed(4)
                    val u = (randomBytes[0].toLong() and 0xFF shl 24) or
                        (randomBytes[1].toLong() and 0xFF shl 16) or
                        (randomBytes[2].toLong() and 0xFF shl 8) or
                        (randomBytes[3].toLong() and 0xFF)
                    android.util.Base64.encodeToString(
                        u.toString().toByteArray(), android.util.Base64.NO_WRAP
                    )
                }
                val result = apiRepository.getUpdates(
                    botToken = botToken,
                    uin = uin,
                    request = GetUpdatesRequest(BaseInfo("1.0.2"), sessionManager.currentUpdateBuf)
                )
                val resp = result.getOrNull()
                if (resp != null) {
                    sessionManager.touchValidated()
                    if (SessionErrors.isExpired(resp.ret, resp.errcode)) {
                        Log.w(TAG, "Proactive validation: session expired")
                        onSessionExpired("主动校验发现 token 失效")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Proactive validation network error: ${e.message}")
            }
        }
    }

    /** 重置内部状态（如用户手动重新登录成功后调用） */
    fun reset() {
        inFlight?.cancel()
        inFlight = null
        sessionManager.resetReloginAttempts()
    }
}
