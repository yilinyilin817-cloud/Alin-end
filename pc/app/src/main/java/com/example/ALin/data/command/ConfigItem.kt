package com.example.ALin.data.command

/**
 * 配置类型枚举
 * 定义配置项支持的数据类型
 */
enum class ConfigType {
    BOOLEAN, INT, FLOAT, STRING, ENUM
}

/**
 * 配置分类枚举
 * 定义配置项的分类及显示名称
 */
enum class ConfigCategory(val displayName: String) {
    CHARACTER("🎭 角色设置"),
    APP("⚙️ App设置"),
    WEIXIN("📡 微信设置"),
    READONLY("🔒 只读")
}

/**
 * 配置项数据类
 * 封装单个配置项的元数据和操作方法
 * @param T 配置项的数据类型
 */
data class ConfigItem<T>(
    val name: String,
    val displayName: String,
    val aliases: List<String>,
    val description: String,
    val type: ConfigType,
    val category: ConfigCategory,
    val getter: suspend () -> T,
    val setter: (suspend (T) -> Unit)?,
    val validator: ((T) -> Boolean)? = null,
    val formatter: ((T) -> String)? = null
)
