package com.example.ALin.data.command

/**
 * 命令解析器
 * 用于解析用户输入的指令，支持格式：/gm [命令] [参数]
 */
object CommandParser {
    /**
     * 解析输入字符串为命令对象
     * @param input 用户输入的命令字符串
     * @return 解析后的命令对象，如果无法解析则返回 null
     */
    fun parse(input: String): Command? {
        val trimmed = input.trim()
        if (!trimmed.startsWith("/gm")) return null
        
        val args = trimmed.removePrefix("/gm").trim().split(Regex("\\s+"))
        
        return when {
            args.isEmpty() || args.first().isBlank() -> Command.Menu
            args.first().equals("help", ignoreCase = true) -> Command.Help
            args.size == 1 -> Command.Toggle(args.first())
            args.size >= 2 -> {
                val key = args.first()
                val valueStr = args.drop(1).joinToString(" ")
                
                when {
                    valueStr.startsWith("+") -> Command.Increment(key, valueStr.removePrefix("+"))
                    valueStr.startsWith("-") -> Command.Decrement(key, valueStr.removePrefix("-"))
                    else -> Command.Set(key, valueStr)
                }
            }
            else -> Command.Unknown
        }
    }
}

/**
 * 命令密封类
 * 定义所有支持的命令类型
 */
sealed class Command {
    object Menu : Command()
    data class Toggle(val key: String) : Command()
    data class Set(val key: String, val rawValue: String) : Command()
    data class Increment(val key: String, val delta: String) : Command()
    data class Decrement(val key: String, val delta: String) : Command()
    object Help : Command()
    object Unknown : Command()
}
