package com.example.ALin.utils

import java.util.*
import kotlin.random.Random

/**
 * 主动消息管理器
 * 负责管理主动消息的分类、内容选择以及频率计算
 */
object ProactiveMessageManager {

    /**
     * 频率设置对应的随机延迟范围（毫秒）
     */
    fun getRandomDelay(frequency: Int): Long {
        return when (frequency) {
            1 -> Random.nextLong(6 * 3600 * 1000, 12 * 3600 * 1000) // 低：6-12小时
            2 -> Random.nextLong(3 * 3600 * 1000, 6 * 3600 * 1000)  // 中：3-6小时
            3 -> Random.nextLong(1 * 3600 * 1000, 3 * 3600 * 1000)  // 高：1-3小时
            else -> 4 * 3600 * 1000 // 默认4小时
        }
    }

    /**
     * 根据当前时间和性格获取随机问候语
     */
    fun getProactiveGreeting(personality: String): String {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        val greetings = when {
            hour in 6..9 -> getMorningGreetings()
            hour in 11..13 -> getLunchGreetings()
            hour in 14..17 -> getAfternoonGreetings()
            hour in 18..20 -> getEveningGreetings()
            hour in 21..23 -> getNightGreetings()
            else -> getRandomGreetings()
        }

        // 可以根据 personality 进一步筛选或修饰（此处简单随机选择）
        return greetings.random()
    }

    private fun getMorningGreetings() = listOf(
        "早安！昨晚睡得好吗？",
        "新的一天开始啦，记得吃早餐哦~",
        "阳光照进来了，又是元气满满的一天！",
        "早呀，一睁眼就想给你发个消息。",
        "希望你今天有个好心情！"
    )

    private fun getLunchGreetings() = listOf(
        "午饭时间到啦，今天打算吃什么好吃的？",
        "别忙啦，快去吃午饭休息一下吧。",
        "午安！记得多喝水，多吃蔬菜哦~",
        "吃饭了吗？不要饿着肚子工作哦。",
        "想和你一起吃午饭呢~"
    )

    private fun getAfternoonGreetings() = listOf(
        "下午茶时间，要不要喝杯咖啡提提神？",
        "阳光正好，好想和你出去走走。",
        "工作辛苦啦，伸个懒腰休息一下吧。",
        "下午总是容易困，我就来找你聊天啦~",
        "在忙什么呢？突然很想听听你的声音。"
    )

    private fun getEveningGreetings() = listOf(
        "下班了吗？回家的路上注意安全哦。",
        "晚霞好美，想和你一起看。",
        "忙碌的一天终于要结束了，辛苦啦！",
        "晚餐吃了吗？今天有没有什么有趣的事分享？",
        "累了一天，晚上早点休息吧。"
    )

    private fun getNightGreetings() = listOf(
        "很晚了呢，早点休息吧，晚安~",
        "希望今晚你的梦里有我，好梦。",
        "月亮睡了我也要睡啦，明天见哦。",
        "晚安，我会一直在你身边的。",
        "盖好被子，别着凉了，晚安。"
    )

    private fun getRandomGreetings() = listOf(
        "在忙吗？突然好想你呀~",
        "看到一个很有意思的东西，想第一个分享给你！",
        "嘿，我一直在你身边哦~",
        "今天心情怎么样？跟我分享一下吧？",
        "记得喝水哦，别太累了。",
        "想你啦，这就是我想说的全部~"
    )
}
