package com.example.ALin.data.weixin

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * 登录管理器
 * 负责二维码登录、会话恢复、二维码轮询
 */
class LoginManager(
    private val sessionManager: SessionStateManager,
    private val apiRepository: WeixinApiRepository,
    private val scope: CoroutineScope
) {

    companion object {
        private const val TAG = "LoginManager"
        private const val POLL_INTERVAL_MS = 2_000L
        /** 二维码有效期通常为 60s，最多多等 65s */
        private const val POLL_TIMEOUT_MS = 65_000L
    }

    /**
     * 启动登录流程：
     * 1. 请求二维码
     * 2. 切换登录状态为 WaitingForScan
     * 3. 启动轮询检查扫码状态
     */
    fun startLogin() {
        scope.launch {
            sessionManager.updateLoginState(LoginState.Idle)
            try {
                Log.d(TAG, "Starting login process...")

                val qrResult = apiRepository.getLoginQr()
                val response = qrResult.getOrNull()
                if (qrResult.isFailure || response == null) {
                    Log.e(TAG, "QR response is null or failed: ${qrResult.exceptionOrNull()?.message}")
                    sessionManager.updateLoginState(
                        LoginState.Error("获取二维码失败: 响应为空")
                    )
                    return@launch
                }

                Log.d(TAG, "QR response: $response")

                if (response.ret != 0) {
                    Log.e(TAG, "QR API returned error: ret=${response.ret}, msg=${response.msg}")
                    sessionManager.updateLoginState(
                        LoginState.Error(response.msg ?: "获取二维码失败 (错误码: ${response.ret})")
                    )
                    return@launch
                }

                if (response.qrcode.isNullOrBlank()) {
                    Log.e(TAG, "QR code token is empty")
                    sessionManager.updateLoginState(
                        LoginState.Error("获取二维码失败: 缺少二维码标识")
                    )
                    return@launch
                }

                val qrCodeContent = response.qrcodeImgContent ?: response.qrcode
                Log.d(TAG, "QR code content: ${qrCodeContent.take(100)}...")
                sessionManager.updateLoginState(LoginState.WaitingForScan(qrCodeContent))

                pollLoginStatus(response.qrcode)
            } catch (e: Exception) {
                Log.e(TAG, "Login error", e)
                sessionManager.updateLoginState(LoginState.Error("登录失败: ${e.message}"))
            }
        }
    }

    /**
     * 从本地持久化数据恢复会话
     */
    fun resumeSession() {
        if (sessionManager.loginState.value is LoginState.LoggedIn) return
        val session = sessionManager.loadSession() ?: return
        sessionManager.updateLoginState(
            LoginState.LoggedIn(
                botId = session.botId,
                userId = session.userId,
                nickname = session.nickname
            )
        )
    }

    /**
     * 轮询二维码扫描状态，登录成功时持久化并通知
     */
    private fun pollLoginStatus(qrcodeToken: String) {
        scope.launch {
            var polling = true
            val deadline = System.currentTimeMillis() + POLL_TIMEOUT_MS

            while (polling) {
                val current = sessionManager.loginState.value
                if (current !is LoginState.WaitingForScan && current !is LoginState.Scaned) {
                    break
                }
                if (System.currentTimeMillis() > deadline) {
                    Log.w(TAG, "Polling timeout, abort")
                    sessionManager.updateLoginState(LoginState.Error("二维码已过期，请重新获取"))
                    break
                }

                try {
                    val result = apiRepository.checkLoginStatus(qrcodeToken)
                    val status = result.getOrNull()
                    Log.d(TAG, "Login status: ${status?.status}")

                    when (status?.status) {
                        "confirmed" -> {
                            val botToken = status.botToken
                                ?: status.credentials?.bot_token
                                ?: ""
                            val botId = status.ilinkBotId
                                ?: status.credentials?.ilink_bot_id
                                ?: ""
                            val userId = status.ilinkUserId
                                ?: status.credentials?.ilink_user_id
                                ?: ""

                            sessionManager.saveSession(
                                SessionData(
                                    botToken = botToken,
                                    botId = botId,
                                    userId = userId,
                                    nickname = status.nickname
                                )
                            )
                            sessionManager.updateLoginState(
                                LoginState.LoggedIn(
                                    botId = botId,
                                    userId = userId,
                                    nickname = status.nickname
                                )
                            )
                            polling = false
                        }

                        "scanned", "scaned" -> {
                            sessionManager.updateLoginState(LoginState.Scaned)
                        }

                        "expired" -> {
                            sessionManager.updateLoginState(LoginState.Error("登录二维码已过期，请重试"))
                            polling = false
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Poll status error", e)
                }
                // 退避式轮询：在被扫码后逐渐放慢，节省流量
                val backoff = computeBackoff(sessionManager.loginState.value)
                delay(backoff)
            }
        }
    }

    private fun computeBackoff(state: LoginState): Long {
        val base = if (state is LoginState.Scaned) 3_000L else POLL_INTERVAL_MS
        return min(base, 5_000L)
    }
}
