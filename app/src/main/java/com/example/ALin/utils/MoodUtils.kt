package com.example.ALin.utils

import androidx.compose.ui.graphics.Color

/**
 * 心情状态工具类
 * 管理角色心情值计算和状态映射
 */
object MoodUtils {

    /**
     * 心情状态数据类
     * @param score 心情分数（0-100）
     * @param emotion 当前情绪
     * @param label 心情标签
     * @param emoji 心情图标
     * @param color 心情颜色
     */
    data class MoodState(
        val score: Int,
        val emotion: String,
        val label: String,
        val emoji: String,
        val color: Color
    )

    /** 情绪到表情符号的映射 */
    private val emotionEmoji = mapOf(
        "开心" to "😊", "害羞" to "😳", "摸头" to "🥰", "盯你" to "👀",
        "生气" to "😤", "难过" to "😢", "害怕" to "😨", "累了" to "😴",
        "无语" to "😑", "震惊" to "😲", "尴尬" to "😅", "点赞" to "👍",
        "确认" to "✅", "搞怪" to "🤪", "疑问" to "🤔"
    )

    /**
     * 将情绪转换为心情变化量
     * @param emotion 情绪字符串
     * @return 心情变化值
     */
    fun emotionToMoodDelta(emotion: String?): Int {
        val folder = StickerEmotionMapper.mapToFolder(emotion ?: "开心")
        return when (folder) {
            "开心", "害羞", "点赞", "确认", "摸头", "搞怪" -> 5
            "难过", "生气", "害怕" -> -10
            "累了", "无语", "尴尬" -> -4
            "震惊", "疑问" -> 0
            else -> 2
        }
    }

    /**
     * 将心情分数限制在 0-100 范围内
     */
    fun clampScore(score: Int): Int = score.coerceIn(0, 100)

    /**
     * 根据心情分数和情绪生成完整的心情状态
     * @param score 心情分数
     * @param emotion 当前情绪
     * @return 心情状态对象
     */
    fun moodFrom(score: Int, emotion: String): MoodState {
        val folder = StickerEmotionMapper.mapToFolder(emotion)
        val (label, color) = when {
            score >= 85 -> "心花怒放" to Color(0xFFE91E63)
            score >= 70 -> "心情不错" to Color(0xFF4CAF50)
            score >= 50 -> "平静淡然" to Color(0xFF2196F3)
            score >= 30 -> "有点低落" to Color(0xFFFF9800)
            else -> "需要陪伴" to Color(0xFF9E9E9E)
        }
        return MoodState(
            score = score,
            emotion = folder,
            label = label,
            emoji = emotionEmoji[folder] ?: "💭",
            color = color
        )
    }
}
