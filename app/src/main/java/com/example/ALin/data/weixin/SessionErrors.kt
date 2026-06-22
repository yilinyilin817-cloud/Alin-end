package com.example.ALin.data.weixin

/**
 * 统一表示「当前 botToken/botId 已失效」的错误码。
 * 业务侧捕获后应触发自动重登流程，而不是简单地把状态置为 Error。
 *
 * 服务端在 [WeixinApiRepository] 的所有返回中都可能携带 -14，
 * 集中起来便于在多个 Manager 中复用，并方便后续做埋点/限流。
 */
object SessionErrors {
    /** 服务端约定的「session 已过期」错误码 */
    const val EXPIRED_CODE = -14

    /** 在响应体（无论 ret / errcode）里统一判断是否表示会话失效 */
    fun isExpired(ret: Int?): Boolean = ret == EXPIRED_CODE
    fun isExpired(ret: Int?, errcode: Int?): Boolean =
        ret == EXPIRED_CODE || errcode == EXPIRED_CODE
}

/**
 * 抛出的会话失效异常，调用方应中止当前轮询并等待自动重登。
 */
class SessionExpiredException(
    val context: String = "",
    cause: Throwable? = null
) : RuntimeException("WeChat session expired: $context", cause)
