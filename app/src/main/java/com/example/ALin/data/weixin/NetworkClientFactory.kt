package com.example.ALin.data.weixin

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

/**
 * 网络客户端工厂
 * 统一创建与配置 OkHttpClient 实例
 *
 * 改进点：
 * 1. 启用连接池（默认 5 个空闲连接，保活 5 分钟）减少 TLS 握手次数。
 * 2. 写入/读取超时 30s 维持原状，避免长轮询被错误中断。
 * 3. 增加 pingOnHttp：长轮询使用「长连接 + ping 帧」比新建连接更稳。
 */
class NetworkClientFactory {

    companion object {
        private const val CONNECT_TIMEOUT_SECONDS = 30L
        private const val READ_TIMEOUT_SECONDS = 30L
        private const val WRITE_TIMEOUT_SECONDS = 30L
        private const val CALL_TIMEOUT_SECONDS = 60L
        private const val KEEP_ALIVE_DURATION_SECONDS = 300L
        private const val MAX_IDLE_CONNECTIONS = 8
    }

    /**
     * 创建配置好的 OkHttpClient 实例
     */
    fun createClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .pingInterval(20, TimeUnit.SECONDS)
            .connectionPool(
                okhttp3.ConnectionPool(
                    MAX_IDLE_CONNECTIONS,
                    KEEP_ALIVE_DURATION_SECONDS,
                    TimeUnit.SECONDS
                )
            )
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()
    }
}
