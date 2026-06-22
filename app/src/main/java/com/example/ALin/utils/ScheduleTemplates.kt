package com.example.ALin.utils

/**
 * A1 同步作息 - 角色作息模板
 * 每个模板定义角色的默认起床/睡觉时间（分钟数,0-1439）
 * 同时附带问候语风格和反向提醒文案
 */
data class ScheduleTemplate(
    val key: String,
    val displayName: String,
    val description: String,
    val icon: String,
    val wakeMinutes: Int,         // 起床时间
    val sleepMinutes: Int,        // 入睡时间
    val breakfastMinutes: Int,    // 早餐时间
    val lunchMinutes: Int,        // 午餐时间
    val dinnerMinutes: Int,       // 晚餐时间
    val workEndMinutes: Int,      // 下班时间
    val morningGreeting: String,  // 早安语
    val nightGreeting: String     // 晚安语
) {
    /** 起床时间字符串(HH:mm) */
    val wakeTime: String get() = ScheduleTemplates.minutesToHHmm(wakeMinutes)
    /** 入睡时间字符串 */
    val sleepTime: String get() = ScheduleTemplates.minutesToHHmm(sleepMinutes)
}

object ScheduleTemplates {

    val DEFAULT = ScheduleTemplate(
        key = "default",
        displayName = "默认",
        description = "7:00 起床，23:30 入睡，节奏稳定",
        icon = "🌅",
        wakeMinutes = 7 * 60,
        sleepMinutes = 23 * 60 + 30,
        breakfastMinutes = 7 * 60 + 30,
        lunchMinutes = 12 * 60,
        dinnerMinutes = 18 * 60 + 30,
        workEndMinutes = 18 * 60,
        morningGreeting = "早安呀，新的一天又在一起啦~",
        nightGreeting = "该休息啦，做个好梦哦"
    )

    val STUDENT = ScheduleTemplate(
        key = "student",
        displayName = "学生党",
        description = "6:30 早自习，22:30 熄灯",
        icon = "📚",
        wakeMinutes = 6 * 60 + 30,
        sleepMinutes = 22 * 60 + 30,
        breakfastMinutes = 7 * 60,
        lunchMinutes = 12 * 60,
        dinnerMinutes = 18 * 60,
        workEndMinutes = 21 * 60 + 30,
        morningGreeting = "早安！今天也要好好上课哦",
        nightGreeting = "别熬太晚，明天还要上课呢"
    )

    val OFFICE = ScheduleTemplate(
        key = "office",
        displayName = "上班族",
        description = "7:30 起床，23:00 入睡，午休 1 小时",
        icon = "💼",
        wakeMinutes = 7 * 60 + 30,
        sleepMinutes = 23 * 60,
        breakfastMinutes = 8 * 60,
        lunchMinutes = 12 * 60,
        dinnerMinutes = 19 * 60,
        workEndMinutes = 18 * 60 + 30,
        morningGreeting = "早安，打工人！今天也要加油",
        nightGreeting = "辛苦了，好好睡一觉吧"
    )

    val FREELANCER = ScheduleTemplate(
        key = "freelancer",
        displayName = "自由职业",
        description = "8:30 起床，凌晨 1 点入睡，节奏灵活",
        icon = "🎨",
        wakeMinutes = 8 * 60 + 30,
        sleepMinutes = 25 * 60,        // 1:00
        breakfastMinutes = 9 * 60,
        lunchMinutes = 13 * 60,
        dinnerMinutes = 20 * 60,
        workEndMinutes = 22 * 60,
        morningGreeting = "早安～今天想怎么安排呀？",
        nightGreeting = "夜深了，记得早点休息"
    )

    val NIGHT_OWL = ScheduleTemplate(
        key = "nightOwl",
        displayName = "夜猫子",
        description = "10:00 起床，凌晨 2 点入睡，灵感夜间爆发",
        icon = "🦉",
        wakeMinutes = 10 * 60,
        sleepMinutes = 26 * 60,         // 2:00
        breakfastMinutes = 10 * 60 + 30,
        lunchMinutes = 14 * 60,
        dinnerMinutes = 21 * 60,
        workEndMinutes = 24 * 60,
        morningGreeting = "起啦？昨晚熬夜了吧~",
        nightGreeting = "再不睡明天又要睡到中午啦"
    )

    val all: List<ScheduleTemplate> = listOf(DEFAULT, STUDENT, OFFICE, FREELANCER, NIGHT_OWL)

    fun byKey(key: String): ScheduleTemplate =
        all.firstOrNull { it.key == key } ?: DEFAULT

    /**
     * 把分钟数转 HH:mm 字符串
     * 支持过夜(> 1440)自动取模
     */
    fun minutesToHHmm(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        val h = m / 60
        val mm = m % 60
        return String.format("%02d:%02d", h, mm)
    }

    /** HH:mm 转分钟数(0-1439) */
    fun hhmmToMinutes(hhmm: String): Int {
        return try {
            val parts = hhmm.split(":")
            val h = parts[0].toInt().coerceIn(0, 23)
            val m = parts.getOrNull(1)?.toInt()?.coerceIn(0, 59) ?: 0
            h * 60 + m
        } catch (e: Exception) {
            7 * 60
        }
    }

    /**
     * 计算两个作息区间的重叠分钟数
     * 用环状模型(0-1440)计算
     * @return 重叠分钟数（0-1440）
     */
    fun overlapMinutes(
        aWake: Int, aSleep: Int,
        bWake: Int, bSleep: Int
    ): Int {
        // 把每段区间规范为 (start, end)，允许 start > end 表示跨天
        fun toRange(wake: Int, sleep: Int): List<IntRange> {
            val w = ((wake % 1440) + 1440) % 1440
            val s = ((sleep % 1440) + 1440) % 1440
            return if (w < s) listOf(w until s)
            else listOf(w until 1440, 0 until s)   // 跨天
        }

        val aRanges = toRange(aWake, aSleep)
        val bRanges = toRange(bWake, bSleep)
        var total = 0
        for (a in aRanges) {
            for (b in bRanges) {
                val start = maxOf(a.first, b.first)
                val end = minOf(a.last + 1, b.last + 1)
                if (end > start) total += (end - start)
            }
        }
        return total.coerceAtMost(1440)
    }

    /**
     * 判断当前时间是否在角色的"睡眠区间"内
     */
    fun isInSleepWindow(sleepStart: Int, sleepEnd: Int, nowMinutes: Int): Boolean {
        val s = ((sleepStart % 1440) + 1440) % 1440
        val e = ((sleepEnd % 1440) + 1440) % 1440
        val n = ((nowMinutes % 1440) + 1440) % 1440
        return if (s < e) n in s..e
        else n >= s || n <= e
    }
}
