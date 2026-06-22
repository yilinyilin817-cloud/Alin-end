package com.example.ALin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

sealed class ValidationResult {
    data object Success : ValidationResult()
    data class Failure(val reason: String) : ValidationResult()
}

class FileValidator {

    suspend fun validateFile(file: File, expectedMD5: String?): ValidationResult {
        if (expectedMD5.isNullOrBlank()) return ValidationResult.Success
        if (!file.exists()) return ValidationResult.Failure("文件不存在")

        val actualMD5 = withContext(Dispatchers.IO) {
            calculateMD5(file)
        }

        return if (actualMD5 == expectedMD5) {
            ValidationResult.Success
        } else {
            ValidationResult.Failure("MD5 校验失败: 期望 $expectedMD5, 实际 $actualMD5")
        }
    }

    fun calculateMD5(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().use { input ->
            val buffer = ByteArray(1024 * 1024)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
