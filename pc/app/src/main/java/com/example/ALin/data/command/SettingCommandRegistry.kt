package com.example.ALin.data.command

import com.example.ALin.data.AlinRepository
import com.example.ALin.data.WeixinILinkService

class SettingCommandRegistry(
    private val repository: AlinRepository,
    private val weixinService: WeixinILinkService
) {
    private var characterId: Long = 0
    
    suspend fun buildRegistry(): Map<String, ConfigItem<*>> {
        val character = repository.getActiveCharacter() ?: return emptyMap()
        characterId = character.id
        
        return mapOf(
            "contextLimit" to ConfigItem(
                name = "contextLimit",
                displayName = "上下文",
                aliases = listOf("上下文", "context", "cx", "记忆", "memory"),
                description = "AI记忆的最大对话轮数",
                type = ConfigType.INT,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.contextLimit ?: 0 },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, contextLimit = value) },
                validator = { it in 5..100 },
                formatter = { "${it}条" }
            ),
            "enableMultiBubble" to ConfigItem(
                name = "enableMultiBubble",
                displayName = "连发气泡",
                aliases = listOf("连发气泡", "气泡", "bubble", "qp", "multi"),
                description = "AI回复拆分为多个短气泡",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.enableMultiBubble ?: false },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, enableMultiBubble = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "enableVoiceReply" to ConfigItem(
                name = "enableVoiceReply",
                displayName = "语音回复",
                aliases = listOf("语音回复", "语音", "voice", "yy", "tts"),
                description = "AI回复时自动生成语音",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.enableVoiceReply ?: false },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, enableVoiceReply = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "enableVoiceOnlyMode" to ConfigItem(
                name = "enableVoiceOnlyMode",
                displayName = "仅语音",
                aliases = listOf("仅语音", "语音模式", "voiceonly", "vom", "jyy"),
                description = "隐藏AI文本只播放语音",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.enableVoiceOnlyMode ?: false },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, enableVoiceOnlyMode = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "showTimestamp" to ConfigItem(
                name = "showTimestamp",
                displayName = "时间戳",
                aliases = listOf("时间戳", "timestamp", "sj", "time"),
                description = "消息是否显示发送时间",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.showTimestamp ?: false },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, showTimestamp = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "enableLongContext" to ConfigItem(
                name = "enableLongContext",
                displayName = "长上下文",
                aliases = listOf("长上下文", "长记忆", "longcontext", "lc", "ccx"),
                description = "使用更长的上下文窗口",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.enableLongContext ?: true },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, enableLongContext = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "isMuted" to ConfigItem(
                name = "isMuted",
                displayName = "静音",
                aliases = listOf("静音", "mute", "jy", "silent"),
                description = "关闭AI主动消息",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.isMuted ?: false },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, isMuted = value) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "quietModeStart" to ConfigItem(
                name = "quietModeStart",
                displayName = "免打扰开始",
                aliases = listOf("免打扰开始", "勿扰开始", "quietstart", "qs", "mdrk"),
                description = "免打扰开始时间，格式 HH:mm",
                type = ConfigType.STRING,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.quietModeStart ?: "23:00" },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, quietModeStart = value) },
                validator = { it.matches(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) }
            ),
            "quietModeEnd" to ConfigItem(
                name = "quietModeEnd",
                displayName = "免打扰结束",
                aliases = listOf("免打扰结束", "勿扰结束", "quietend", "qe", "mdrj"),
                description = "免打扰结束时间，格式 HH:mm",
                type = ConfigType.STRING,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.quietModeEnd ?: "07:00" },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, quietModeEnd = value) },
                validator = { it.matches(Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) }
            ),
            "voiceStyle" to ConfigItem(
                name = "voiceStyle",
                displayName = "语音风格",
                aliases = listOf("语音风格", "风格", "voicestyle", "ysfg", "style"),
                description = "TTS语音的情感风格标签",
                type = ConfigType.STRING,
                category = ConfigCategory.CHARACTER,
                getter = { repository.getActiveCharacter()?.voiceStyle ?: "" },
                setter = { value -> repository.updateCharacterSingleSetting(characterId, voiceStyle = value) },
                formatter = { it.ifBlank { "默认" } }
            ),
            "autoBackup" to ConfigItem(
                name = "autoBackup",
                displayName = "自动备份",
                aliases = listOf("自动备份", "备份", "autobackup", "bf", "backup"),
                description = "切后台时自动云端备份",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.APP,
                getter = { repository.isAutoBackup.value },
                setter = { repository.setAutoBackup(it) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "realtimeBackup" to ConfigItem(
                name = "realtimeBackup",
                displayName = "实时备份",
                aliases = listOf("实时备份", "同步", "realtime", "ss", "sync"),
                description = "实时同步消息到云端",
                type = ConfigType.BOOLEAN,
                category = ConfigCategory.APP,
                getter = { repository.isRealtimeBackup.value },
                setter = { repository.setRealtimeBackup(it) },
                formatter = { if (it) "✓" else "✗" }
            ),
            "weixinBaseUrl" to ConfigItem(
                name = "weixinBaseUrl",
                displayName = "服务器地址",
                aliases = listOf("服务器地址", "服务器", "baseurl", "fwq", "url"),
                description = "iLink API基础URL",
                type = ConfigType.STRING,
                category = ConfigCategory.WEIXIN,
                getter = { weixinService.baseUrl },
                setter = { weixinService.baseUrl = it },
                validator = { it.startsWith("http") }
            )
        )
    }
}
