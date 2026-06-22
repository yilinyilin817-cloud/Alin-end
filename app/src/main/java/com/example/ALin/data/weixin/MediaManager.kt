package com.example.ALin.data.weixin

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * 媒体管理器
 * 负责媒体文件的上传、加密
 */
class MediaManager(
    private val sessionManager: SessionStateManager,
    private val apiRepository: WeixinApiRepository,
    private val sessionGuard: SessionGuard
) {

    companion object {
        private const val TAG = "MediaManager"
    }

    /**
     * 上传媒体文件到微信 CDN
     * 按照官方协议：生成 AES key → 加密 → 获取上传 URL → 上传到 CDN → 返回 MediaInfo
     * @return 成功时返回 UploadedMediaInfo，失败时返回 null
     */
    suspend fun uploadMedia(file: java.io.File, type: Int): UploadedMediaInfo? {
        return withContext(Dispatchers.IO) {
            try {
                val botToken = sessionManager.getBotToken()
                if (botToken.isEmpty()) {
                    sessionGuard.onSessionExpired("uploadMedia 缺少 botToken")
                    return@withContext null
                }
                val uin = generateWechatUin()

                // 读取文件内容
                val fileBytes = file.readBytes()
                val rawsize = fileBytes.size.toLong()
                
                // 计算文件 MD5
                val md5 = MessageDigest.getInstance("MD5").digest(fileBytes)
                val rawfilemd5 = md5.joinToString("") { "%02x".format(it) }
                
                // 生成随机 AES key (16 bytes)
                val aesKeyBytes = ByteArray(16)
                java.security.SecureRandom().nextBytes(aesKeyBytes)
                val aesKeyHex = aesKeyBytes.joinToString("") { "%02x".format(it) }
                
                // 生成随机 filekey (16 bytes)
                val filekeyBytes = ByteArray(16)
                java.security.SecureRandom().nextBytes(filekeyBytes)
                val filekey = filekeyBytes.joinToString("") { "%02x".format(it) }
                
                // 计算加密后大小 (AES-ECB PKCS7 padding)
                val filesize = ((rawsize + 1 + 15) / 16) * 16

                Log.d(TAG, "Uploading media: type=$type, rawsize=$rawsize, filesize=$filesize, md5=$rawfilemd5")

                // 获取上传 URL
                val request = GetUploadUrlRequest(
                    base_info = BaseInfo("1.0.2"),
                    filekey = filekey,
                    mediaType = type,
                    toUserId = sessionManager.lastFromUserId,
                    rawsize = rawsize,
                    rawfilemd5 = rawfilemd5,
                    filesize = filesize,
                    noNeedThumb = true,
                    aeskey = aesKeyHex
                )
                
                val urlResult = apiRepository.getUploadUrl(botToken, uin, request)
                val response = urlResult.getOrNull()
                Log.d(TAG, "GetUploadUrl result: $response")

                if (response == null || response.ret != 0 || response.uploadParam.isNullOrBlank()) {
                    Log.e(TAG, "Failed to get upload URL: ret=${response?.ret}, msg=${response?.errmsg}")
                    if (SessionErrors.isExpired(response?.ret, response?.errcode)) {
                        sessionGuard.onSessionExpired("媒体上传返回 -14")
                    }
                    return@withContext null
                }

                // 加密文件内容（使用 hex 密钥）
                val encryptedData = CryptoUtils.encryptAesEcbHex(fileBytes, aesKeyHex)
                
                // 构造 CDN 上传 URL
                val cdnUploadUrl = buildCdnUploadUrl(response.uploadParam!!, filekey)
                
                // 上传到 CDN，获取 x-encrypted-param 响应头
                val uploadResult = apiRepository.uploadEncryptedMedia(cdnUploadUrl, encryptedData)
                val downloadParam = uploadResult.getOrNull()
                Log.d(TAG, "CDN upload result: $downloadParam")
                
                if (uploadResult.isFailure || downloadParam.isNullOrBlank()) {
                    Log.e(TAG, "CDN upload failed or missing x-encrypted-param header")
                    return@withContext null
                }

                sessionManager.touchValidated()
                
                // 返回上传信息（包含 CDN 返回的下载参数）
                UploadedMediaInfo(
                    downloadParam = downloadParam,
                    aesKeyHex = aesKeyHex,
                    fileSize = filesize
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to upload media", e)
                null
            }
        }
    }
    
    /**
     * 构造 CDN 上传 URL
     * 官方协议：{baseUrl}/upload?encrypted_query_param={uploadParam}&filekey={filekey}
     */
    private fun buildCdnUploadUrl(uploadParam: String, filekey: String): String {
        return "https://ilinkai.weixin.qq.com/upload?encrypted_query_param=${uploadParam}&filekey=${filekey}"
    }

    private fun generateWechatUin(): String {
        val randomBytes = java.security.SecureRandom().generateSeed(4)
        val uin = (randomBytes[0].toLong() and 0xFF shl 24) or
            (randomBytes[1].toLong() and 0xFF shl 16) or
            (randomBytes[2].toLong() and 0xFF shl 8) or
            (randomBytes[3].toLong() and 0xFF)
        return Base64.encodeToString(uin.toString().toByteArray(), Base64.NO_WRAP)
    }
}

/**
 * 上传后的媒体信息
 */
data class UploadedMediaInfo(
    val downloadParam: String,
    val aesKeyHex: String,
    val fileSize: Long
)
