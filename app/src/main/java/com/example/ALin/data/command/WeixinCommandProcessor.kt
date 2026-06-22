package com.example.ALin.data.command

import com.example.ALin.data.WeixinILinkService
import kotlinx.coroutines.runBlocking

class WeixinCommandProcessor(
    private val registry: SettingCommandRegistry,
    private val weixinService: WeixinILinkService
) {
    private var configMap: Map<String, ConfigItem<*>> = emptyMap()
    
    suspend fun initialize() {
        configMap = registry.buildRegistry()
    }
    
    suspend fun processCommand(rawText: String): String {
        val command = CommandParser.parse(rawText.trim()) ?: return ""
        
        return when (command) {
            is Command.Menu -> handleMenu()
            is Command.Toggle -> handleToggle(command.key)
            is Command.Set -> handleSet(command.key, command.rawValue)
            is Command.Increment -> handleIncrement(command.key, command.delta)
            is Command.Decrement -> handleDecrement(command.key, command.delta)
            is Command.Help -> handleHelp()
            is Command.Unknown -> "未知指令。发送 /gm help 查看帮助。"
        }
    }
    
    private fun findConfigItem(key: String): ConfigItem<*>? {
        configMap[key]?.let { return it }
        
        return configMap.values.find { item ->
            item.aliases.any { it.equals(key, ignoreCase = true) }
        }
    }
    
    private fun formatBoolean(value: Boolean): String = if (value) "[开]" else "[关]"
    
    private suspend fun handleMenu(): String {
        if (configMap.isEmpty()) return "暂无可配置项。"
        
        val sb = StringBuilder()
        sb.appendLine("━━━━━━━━━━━━ 设置菜单 ━━━━━━━━━━━━")
        sb.appendLine()
        
        ConfigCategory.values().forEach { category ->
            val items = configMap.values.filter { it.category == category }
            if (items.isNotEmpty()) {
                sb.appendLine(category.displayName)
                
                val boolItems = items.filter { it.type == ConfigType.BOOLEAN }
                boolItems.chunked(3).forEach { chunk ->
                    val line = chunk.joinToString("    ") { item ->
                        val value = runBlocking { item.getter() }
                        @Suppress("UNCHECKED_CAST")
                        val boolValue = value as? Boolean ?: false
                        "${formatBoolean(boolValue)} ${item.displayName}"
                    }
                    sb.appendLine("  $line")
                }
                
                val otherItems = items.filter { it.type != ConfigType.BOOLEAN }
                otherItems.forEach { item ->
                    val value = runBlocking { item.getter() }
                    @Suppress("UNCHECKED_CAST")
                    val formatter = item.formatter as? (Any) -> String
                    val formatted = if (value != null) formatter?.invoke(value) ?: value.toString() else "null"
                    sb.appendLine("  ${item.displayName}: $formatted")
                }
                
                sb.appendLine()
            }
        }
        
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        sb.appendLine("💡 用法: /gm <配置名> 切换或修改")
        sb.appendLine("   例: /gm 语音回复  /gm 上下文 30")
        return sb.toString()
    }
    
    private suspend fun handleToggle(key: String): String {
        val item = findConfigItem(key) ?: return "未知配置项: $key。发送 /gm 查看菜单。"
        
        if (item.type != ConfigType.BOOLEAN) {
            return "【${item.displayName}】不是开关项，不能直接切换。请使用 /gm ${item.displayName} <值>"
        }
        
        @Suppress("UNCHECKED_CAST")
        val typedItem = item as ConfigItem<Boolean>
        
        if (typedItem.setter == null) {
            return "【${item.displayName}】是只读配置，无法修改。"
        }
        
        val currentValue = typedItem.getter()
        val newValue = !currentValue
        
        typedItem.setter(newValue)
        
        return if (newValue) {
            "✅ 已开启【${item.displayName}】"
        } else {
            "❌ 已关闭【${item.displayName}】"
        }
    }
    
    private suspend fun handleSet(key: String, rawValue: String): String {
        val item = findConfigItem(key) ?: return "未知配置项: $key。发送 /gm 查看菜单。"
        
        if (item.setter == null) {
            return "【${item.displayName}】是只读配置，无法修改。"
        }
        
        val parsedValue = when (item.type) {
            ConfigType.BOOLEAN -> parseBoolean(rawValue)
            ConfigType.INT -> rawValue.toIntOrNull()
            ConfigType.FLOAT -> rawValue.toFloatOrNull()
            ConfigType.STRING -> rawValue
            ConfigType.ENUM -> rawValue
        } ?: return "值格式错误。【${item.displayName}】需要 ${item.type} 类型。"
        
        @Suppress("UNCHECKED_CAST")
        val validator = item.validator as? (Any) -> Boolean
        if (validator != null && !validator(parsedValue)) {
            return "值校验失败。${item.description}"
        }
        
        @Suppress("UNCHECKED_CAST")
        val setter = item.setter as suspend (Any) -> Unit
        setter(parsedValue)
        
        @Suppress("UNCHECKED_CAST")
        val formatter = item.formatter as? (Any) -> String
        val formatted = formatter?.invoke(parsedValue) ?: parsedValue.toString()
        return "✅ 已设置【${item.displayName}】为: $formatted"
    }
    
    private suspend fun handleIncrement(key: String, delta: String): String {
        val item = findConfigItem(key) ?: return "未知配置项: $key"
        
        if (item.type != ConfigType.INT && item.type != ConfigType.FLOAT) {
            return "【${item.displayName}】不支持增量操作。"
        }
        
        val deltaValue = delta.toIntOrNull() ?: return "增量值格式错误"
        val currentValue = item.getter()
        
        return when (item.type) {
            ConfigType.INT -> {
                @Suppress("UNCHECKED_CAST")
                val typedItem = item as ConfigItem<Int>
                val newValue = (currentValue as Int) + deltaValue
                
                @Suppress("UNCHECKED_CAST")
                val validator = typedItem.validator as? (Int) -> Boolean
                if (validator != null && !validator(newValue)) {
                    return "增加后超出有效范围。${item.description}"
                }
                
                typedItem.setter?.invoke(newValue)
                "✅ 【${item.displayName}】从 $currentValue 增加到 $newValue"
            }
            ConfigType.FLOAT -> {
                @Suppress("UNCHECKED_CAST")
                val typedItem = item as ConfigItem<Float>
                val newValue = (currentValue as Float) + deltaValue.toFloat()
                typedItem.setter?.invoke(newValue)
                "✅ 【${item.displayName}】从 $currentValue 增加到 $newValue"
            }
            else -> "不支持的操作"
        }
    }
    
    private suspend fun handleDecrement(key: String, delta: String): String {
        val item = findConfigItem(key) ?: return "未知配置项: $key"
        
        if (item.type != ConfigType.INT && item.type != ConfigType.FLOAT) {
            return "【${item.displayName}】不支持增量操作。"
        }
        
        val deltaValue = delta.toIntOrNull() ?: return "减量值格式错误"
        val currentValue = item.getter()
        
        return when (item.type) {
            ConfigType.INT -> {
                @Suppress("UNCHECKED_CAST")
                val typedItem = item as ConfigItem<Int>
                val newValue = (currentValue as Int) - deltaValue
                
                @Suppress("UNCHECKED_CAST")
                val validator = typedItem.validator as? (Int) -> Boolean
                if (validator != null && !validator(newValue)) {
                    return "减少后超出有效范围。${item.description}"
                }
                
                typedItem.setter?.invoke(newValue)
                "✅ 【${item.displayName}】从 $currentValue 减少到 $newValue"
            }
            ConfigType.FLOAT -> {
                @Suppress("UNCHECKED_CAST")
                val typedItem = item as ConfigItem<Float>
                val newValue = (currentValue as Float) - deltaValue.toFloat()
                typedItem.setter?.invoke(newValue)
                "✅ 【${item.displayName}】从 $currentValue 减少到 $newValue"
            }
            else -> "不支持的操作"
        }
    }
    
    private fun handleHelp(): String {
        return """
            🤖 /gm 指令帮助
            
            📋 查看菜单:
            /gm
            
            🔘 一键切换（布尔配置）:
            /gm <配置名>
            例: /gm 语音回复    → 自动切换 开/关
            
            ✏️ 修改数值:
            /gm <配置名> <值>
            例: /gm 上下文 30   → 设置上下文为30条
            例: /gm 免打扰开始 23:00
            
            ➕ 增量修改:
            /gm <配置名> +<值>  → 增加
            /gm <配置名> -<值>  → 减少
            例: /gm 上下文 +10  → 增加10条
            例: /gm 上下文 -5   → 减少5条
            
            💡 支持别名:
            /gm 语音回复  =  /gm yy  =  /gm voice
            /gm 上下文    =  /gm cx  =  /gm context
        """.trimIndent()
    }
    
    private fun parseBoolean(raw: String): Boolean? {
        return when (raw.lowercase()) {
            "true", "1", "开", "开启", "on", "yes", "y" -> true
            "false", "0", "关", "关闭", "off", "no", "n" -> false
            else -> null
        }
    }
    
    fun isCommand(text: String): Boolean {
        return text.trim().startsWith("/gm")
    }
}
