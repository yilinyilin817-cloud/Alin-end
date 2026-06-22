package com.example.ALin.data.weixin

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * 微信 API 仓库
 * 负责与微信 OpeniLink Hub 的所有 HTTP 通信
 *
 * 提供两类能力：
 * 1. 基于 Retrofit 的强类型 API 调用（[callApi]）
 * 2. 基于 OkHttp 的通用请求（如媒体上传）
 */
class WeixinApiRepository(
    private val baseUrlProvider: () -> String,
    private val okHttpClient: OkHttpClient
) {

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private var api: OpeniLinkApi? = null

    init {
        rebuildApi()
    }

    private fun rebuildApi() {
        val raw = baseUrlProvider()
        val url = if (raw.isBlank()) {
            "https://ilinkai.weixin.qq.com/"
        } else {
            if (raw.endsWith("/")) raw else "$raw/"
        }
        api = Retrofit.Builder()
            .baseUrl(url)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpeniLinkApi::class.java)
    }

    /** 当 baseUrl 改变时，可调用此方法刷新 API 实例 */
    fun refreshApi() {
        rebuildApi()
    }

    /** 获取底层的 OpeniLinkApi，便于在子类或测试中直接调用 */
    internal fun getApi(): OpeniLinkApi? = api

    /**
     * 通用 API 调用包装：将同步的 suspend 调用包装为 [Result]
     */
    private suspend fun <T> callApi(block: suspend (OpeniLinkApi) -> T): Result<T> {
        val current = api ?: return Result.failure(IllegalStateException("API not initialized"))
        return try {
            Result.success(block(current))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 登录流程 ----

    suspend fun getLoginQr(botType: Int = 3): Result<QrResponse> =
        callApi { it.getLoginQr(botType) }

    suspend fun checkLoginStatus(qrcode: String): Result<StatusResponse> =
        callApi { it.checkLoginStatus(qrcode) }

    suspend fun logout(): Result<CommonResponse> = callApi { it.logout() }

    // ---- 消息流程 ----

    suspend fun getUpdates(
        botToken: String,
        uin: String,
        request: GetUpdatesRequest
    ): Result<GetUpdatesResponse> = callApi {
        it.getUpdates("Bearer $botToken", uin, request)
    }

    suspend fun sendMessage(
        botToken: String,
        uin: String,
        request: SendMessageRequest
    ): Result<CommonResponse> = callApi {
        it.sendMessage("Bearer $botToken", uin, request)
    }

    // ---- 媒体上传 ----

    suspend fun getUploadUrl(
        botToken: String,
        uin: String,
        request: GetUploadUrlRequest
    ): Result<UploadUrlResponse> = callApi {
        it.getUploadUrl("Bearer $botToken", uin, request)
    }

    /**
     * 通过 OkHttp 直接 POST 加密后的媒体数据到 CDN
     * 返回 CDN 响应头中的 x-encrypted-param，用于构造 ImageItem.media.encrypt_query_param
     */
    suspend fun uploadEncryptedMedia(
        url: String,
        encryptedData: ByteArray
    ): Result<String> {
        return try {
            val mediaType = "application/octet-stream".toMediaTypeOrNull()
            val requestBody = RequestBody.create(mediaType, encryptedData)
            val uploadRequest = Request.Builder().url(url).post(requestBody).build()
            val response = okHttpClient.newCall(uploadRequest).execute()
            
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("CDN upload failed: HTTP ${response.code}"))
            }
            
            // 从响应头获取 x-encrypted-param
            val encryptedParam = response.header("x-encrypted-param")
            if (encryptedParam.isNullOrBlank()) {
                return Result.failure(IllegalStateException("CDN response missing x-encrypted-param header"))
            }
            
            Result.success(encryptedParam)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 通过 OkHttp 下载远程文件到本地
     */
    suspend fun downloadToTempFile(url: String, cacheDir: java.io.File): Result<java.io.File> {
        return try {
            val request = Request.Builder().url(url).build()
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("HTTP ${response.code}"))
            }

            val tempFile = java.io.File.createTempFile("weixin_upload", null, cacheDir)
            response.body?.byteStream()?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(tempFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
