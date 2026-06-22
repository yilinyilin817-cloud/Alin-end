package com.example.ALin.utils

import androidx.compose.ui.graphics.Color

/**
 * 亲密度工具类
 * 管理角色亲密度等级系统
 */
object AffinityUtils {
    
    /**
     * 亲密度等级数据类
     * @param level 等级编号
     * @param name 等级名称
     * @param icon 等级图标（emoji）
     * @param color 等级颜色
     * @param minPoints 最低分数
     * @param maxPoints 最高分数
     */
    data class AffinityLevel(
        val level: Int,
        val name: String,
        val icon: String,
        val color: Color,
        val minPoints: Int,
        val maxPoints: Int
    )

    /** 所有亲密度等级定义 */
    val levels = listOf(
        AffinityLevel(1, "陌生人", "🤝", Color(0xFF9E9E9E), 0, 199),
        AffinityLevel(2, "初识", "👋", Color(0xFFE0E0E0), 200, 499),
        AffinityLevel(3, "朋友", "😊", Color(0xFF4CAF50), 500, 999),
        AffinityLevel(4, "挚友", "🤗", Color(0xFF8BC34A), 1000, 1999),
        AffinityLevel(5, "知己", "💛", Color(0xFFFFB300), 2000, 3999),
        AffinityLevel(6, "亲密", "💕", Color(0xFFFF9800), 4000, 6999),
        AffinityLevel(7, "暧昧", "💗", Color(0xFFFF5722), 7000, 10999),
        AffinityLevel(8, "心动", "💘", Color(0xFFE91E63), 11000, 15999),
        AffinityLevel(9, "恋人", "💖", Color(0xFF9C27B0), 16000, 21999),
        AffinityLevel(10, "挚爱", "💝", Color(0xFF673AB7), 22000, 29999),
        AffinityLevel(11, "深情", "💞", Color(0xFF5E35B1), 30000, 39999),
        AffinityLevel(12, "不渝", "💟", Color(0xFF512DA8), 40000, 54999),
        AffinityLevel(13, "三生", "🫶", Color(0xFF4527A0), 55000, 74999),
        AffinityLevel(14, "永恒", "💎", Color(0xFF311B92), 75000, 99999),
        AffinityLevel(15, "命定", "🌟", Color(0xFFFFD700), 100000, Int.MAX_VALUE)
    )

    /**
     * 根据亲密度分数获取等级
     * @param affinity 亲密度分数
     * @return 对应的亲密度等级
     */
    fun getLevel(affinity: Int): AffinityLevel {
        return levels.lastOrNull { affinity >= it.minPoints } ?: levels[0]
    }

    /**
     * 获取当前等级的进度百分比
     * @param affinity 亲密度分数
     * @return 0-1之间的进度值
     */
    fun getProgress(affinity: Int): Float {
        val level = getLevel(affinity)
        if (level.maxPoints == Int.MAX_VALUE) return 1f
        val range = level.maxPoints - level.minPoints
        val progress = affinity - level.minPoints
        return (progress.toFloat() / range).coerceIn(0f, 1f)
    }
}