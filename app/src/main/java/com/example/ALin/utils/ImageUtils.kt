package com.example.ALin.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * 图片工具类
 * 提供图片处理和存储相关的工具方法
 */
object ImageUtils {
    
    /**
     * 将 Uri 指向的图片保存到 App 私有目录
     * 防止重启或更新后权限失效导致头像消失
     * @param context 上下文
     * @param uri 图片 Uri
     * @return 保存后的文件绝对路径，失败返回 null
     */
    fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val fileName = "avatar_${UUID.randomUUID()}.jpg"
            val file = File(context.filesDir, fileName)
            
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(file).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
