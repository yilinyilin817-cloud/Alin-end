package com.example.ALin.utils

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.KeyGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 同步工具类
 * 提供数据同步相关的加密、签名、编码等工具方法
 */
object SyncUtils {
    private const val SECRET_KEY = "aialin_super_secret_key_888"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "alin_sync_encryption_key"

    /**
     * 生成请求签名
     * @param userId 用户ID
     * @param timestampSec 时间戳（秒）
     * @return 签名字符串
     */
    fun generateSignature(userId: String, timestampSec: String): String {
        val dataToSign = "$userId$timestampSec"
        val mac = Mac.getInstance("HmacSHA256")
        val secretKeySpec = SecretKeySpec(SECRET_KEY.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(secretKeySpec)
        return mac.doFinal(dataToSign.toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    /**
     * URL编码内容
     */
    fun encodeContent(content: String): String {
        return java.net.URLEncoder.encode(content, "UTF-8")
    }

    /**
     * URL解码内容
     */
    fun decodeContent(encodedContent: String): String {
        return java.net.URLDecoder.decode(encodedContent, "UTF-8")
    }

    // ========== 端到端加密相关方法 ==========

    /**
     * 获取或创建密钥（使用Android KeyStore）
     */
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return keyGenerator.generateKey()
    }

    /**
     * 使用AES/GCM加密数据
     */
    fun encryptAesGcm(data: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(data.toByteArray(StandardCharsets.UTF_8))
        val combined = iv + encrypted
        return Base64.encodeToString(combined, Base64.DEFAULT)
    }

    /**
     * 使用AES/GCM解密数据
     */
    fun decryptAesGcm(encryptedBase64: String): String {
        val combined = Base64.decode(encryptedBase64, Base64.DEFAULT)
        val iv = combined.sliceArray(0 until 12)
        val encrypted = combined.sliceArray(12 until combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    /**
     * 使用密码加密数据（PBKDF2 + AES/GCM）
     */
    fun encryptWithPassword(data: String, password: String): String {
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val iv = ByteArray(12).apply { SecureRandom().nextBytes(this) }
        
        val key = deriveKeyFromPassword(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(data.toByteArray(StandardCharsets.UTF_8))
        
        val result = salt + iv + encrypted
        return Base64.encodeToString(result, Base64.DEFAULT)
    }

    /**
     * 使用密码解密数据
     */
    fun decryptWithPassword(encryptedBase64: String, password: String): String {
        val combined = Base64.decode(encryptedBase64, Base64.DEFAULT)
        val salt = combined.sliceArray(0 until 16)
        val iv = combined.sliceArray(16 until 28)
        val encrypted = combined.sliceArray(28 until combined.size)
        
        val key = deriveKeyFromPassword(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    /**
     * 从密码派生密钥（PBKDF2）
     */
    private fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKey {
        val iterations = 65536
        val keyLength = 256
        val spec: KeySpec = PBEKeySpec(password.toCharArray(), salt, iterations, keyLength)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    /**
     * 生成随机密钥
     */
    fun generateRandomKey(): String {
        val key = ByteArray(32)
        SecureRandom().nextBytes(key)
        return Base64.encodeToString(key, Base64.DEFAULT)
    }

    /**
     * 生成用户ID的SHA-256哈希
     */
    fun generateUserIdHash(userId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(userId.toByteArray(StandardCharsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    /**
     * 生成消息ID（UUID）
     */
    fun generateMessageId(): String {
        return java.util.UUID.randomUUID().toString()
    }

    /**
     * 生成同步校验和（MD5）
     */
    fun generateSyncChecksum(data: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(data.toByteArray(StandardCharsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    /**
     * 检查字符串是否为Base64编码
     */
    fun isBase64Encoded(str: String): Boolean {
        return try {
            Base64.decode(str, Base64.DEFAULT)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 验证签名是否有效
     */
    fun isValidSignature(userId: String, timestamp: String, signature: String): Boolean {
        val expected = generateSignature(userId, timestamp)
        return signature.equals(expected, ignoreCase = true)
    }
}