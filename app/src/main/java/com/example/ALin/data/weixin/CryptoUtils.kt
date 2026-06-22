package com.example.ALin.data.weixin

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * 数据加密工具类
 * 提供 AES 加密/解密等通用加密能力，与具体业务逻辑解耦
 */
object CryptoUtils {

    private const val AES_ALGORITHM = "AES/ECB/PKCS7Padding"
    private const val AES_KEY_LENGTH = 16 // 128-bit key

    /**
     * 使用 AES/ECB/PKCS7Padding 算法加密数据
     *
     * @param data 待加密的原始字节
     * @param keyBase64 Base64 编码的密钥
     * @return 加密后的字节
     */
    fun encryptAesEcb(data: ByteArray, keyBase64: String): ByteArray {
        val keyBytes = Base64.decode(keyBase64, Base64.DEFAULT)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(data)
    }

    /**
     * 使用 AES/ECB/PKCS7Padding 算法加密数据（十六进制密钥版本）
     * 微信 iLink 协议要求使用十六进制编码的 AES 密钥
     *
     * @param data 待加密的原始字节
     * @param keyHex 十六进制编码的密钥（32个字符 = 16字节）
     * @return 加密后的字节
     */
    fun encryptAesEcbHex(data: ByteArray, keyHex: String): ByteArray {
        val keyBytes = hexStringToByteArray(keyHex)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(data)
    }

    /**
     * 使用 AES/ECB/PKCS7Padding 算法解密数据
     *
     * @param encryptedData 加密后的字节
     * @param keyBase64 Base64 编码的密钥
     * @return 解密后的原始字节
     */
    fun decryptAesEcb(encryptedData: ByteArray, keyBase64: String): ByteArray {
        val keyBytes = Base64.decode(keyBase64, Base64.DEFAULT)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey)
        return cipher.doFinal(encryptedData)
    }

    /**
     * 使用 AES/ECB/PKCS7Padding 算法解密数据（十六进制密钥版本）
     *
     * @param encryptedData 加密后的字节
     * @param keyHex 十六进制编码的密钥
     * @return 解密后的原始字节
     */
    fun decryptAesEcbHex(encryptedData: ByteArray, keyHex: String): ByteArray {
        val keyBytes = hexStringToByteArray(keyHex)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey)
        return cipher.doFinal(encryptedData)
    }

    /**
     * 生成随机的 AES 密钥（Base64 编码）
     */
    fun generateRandomKey(): String {
        val keyBytes = ByteArray(AES_KEY_LENGTH)
        SecureRandom().nextBytes(keyBytes)
        return Base64.encodeToString(keyBytes, Base64.NO_WRAP)
    }

    /**
     * 生成随机的 AES 密钥（十六进制编码）
     * 微信 iLink 协议要求使用十六进制编码的密钥
     */
    fun generateRandomKeyHex(): String {
        val keyBytes = ByteArray(AES_KEY_LENGTH)
        SecureRandom().nextBytes(keyBytes)
        return keyBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * 将十六进制字符串转换为字节数组
     */
    private fun hexStringToByteArray(hex: String): ByteArray {
        val len = hex.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    /**
     * 将字节数组转换为十六进制字符串
     */
    fun byteArrayToHexString(bytes: ByteArray): String {
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
