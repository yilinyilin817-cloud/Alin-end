package com.example.ALin.utils

/**
 * 表情贴纸情绪映射器
 * 将 AI 输出的情绪状态映射到服务器文件夹名称
 * 遵循 Ai-1 v2.1 协议
 */
object StickerEmotionMapper {

    /** 有效的服务器文件夹名称集合（与服务器完全一致） */
    private val validFolders = setOf(
        "开心", "害羞", "摸头", "盯你", "挑衅", "尴尬", 
        "无语", "震惊", "生气", "疑问", "难过", "害怕", 
        "点赞", "确认", "累了", "搞怪"
    )

    /**
     * 将 AI 状态映射为服务器文件夹名称
     * @param aiStatus AI 返回的情绪状态字符串
     * @return 服务器文件夹名称
     */
    fun mapToFolder(aiStatus: String): String {
        // 预处理：去掉各种包裹符号和前缀
        val cleanStatus = aiStatus.trim()
            .replace("[", "").replace("]", "")
            .replace("(", "").replace(")", "")
            .replace("（", "").replace("）", "")
            .replace("<", "").replace(">", "")
            .replace("表情:", "").replace("sticker:", "")
            .replace("emotion:", "")

        // 1. 如果 AI 输出的词语完全命中文件夹名称，直接返回
        if (validFolders.contains(cleanStatus)) {
            return cleanStatus
        }

        // 2. 容错映射（处理 AI 可能发散的近义词或旧标签）
        return when (cleanStatus) {
            "委屈", "哭泣", "emo" -> "难过"
            "傲娇", "炸毛", "吃醋" -> "生气"
            "发呆", "无聊" -> "无语"
            "盯你着", "撒娇", "求抱抱", "盯着看", "盯着你" -> "盯你"
            "乖巧", "听话" -> "摸头"
            "辛苦", "熬夜" -> "累了"
            "不可思议", "惊讶" -> "震惊"
            "OK", "好", "知道了" -> "确认"
            // 3. 默认 Fallback 兜底
            else -> "开心"
        }
    }
}
