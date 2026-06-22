package com.example.ALin.data

/**
 * A2 共眠模式 - 主题数据
 * 屏保式全屏画面 + 白噪音 + 助眠语音
 */
data class SleepTheme(
    val key: String,
    val displayName: String,
    val description: String,
    val backgroundColor: Long,        // ARGB
    val accentColor: Long,            // ARGB
    val ambientResName: String,       // 资源名(暂为外部 URL/asset 名)
    val ambientLabel: String,         // "雨声/海浪/篝火/..."
    val morningQuoteStyle: String,    // 早安语风格: poetic/warm/playful
    val iconEmoji: String
)

/**
 * 内置共眠主题
 * 4 套:雨夜、星空、海岸、森林
 */
object SleepThemes {

    val RAIN_NIGHT = SleepTheme(
        key = "rain_night",
        displayName = "雨夜",
        description = "窗外淅沥雨声,陪伴你入眠",
        backgroundColor = 0xFF1A1F3A,
        accentColor = 0xFF4A6FA5,
        ambientResName = "rain_white_noise",
        ambientLabel = "雨声",
        morningQuoteStyle = "poetic",
        iconEmoji = "🌧"
    )

    val STARRY = SleepTheme(
        key = "starry",
        displayName = "星空",
        description = "繁星点点,银河缓缓流动",
        backgroundColor = 0xFF0A0E27,
        accentColor = 0xFF6B4FA5,
        ambientResName = "night_white_noise",
        ambientLabel = "夜虫",
        morningQuoteStyle = "poetic",
        iconEmoji = "✨"
    )

    val COAST = SleepTheme(
        key = "coast",
        displayName = "海岸",
        description = "海浪轻拍,微风拂面",
        backgroundColor = 0xFF0A2540,
        accentColor = 0xFF4FC3F7,
        ambientResName = "ocean_white_noise",
        ambientLabel = "海浪",
        morningQuoteStyle = "warm",
        iconEmoji = "🌊"
    )

    val FOREST = SleepTheme(
        key = "forest",
        displayName = "森林",
        description = "林间微风,篝火轻响",
        backgroundColor = 0xFF1B2D1F,
        accentColor = 0xFF8BC34A,
        ambientResName = "forest_white_noise",
        ambientLabel = "林间",
        morningQuoteStyle = "warm",
        iconEmoji = "🌲"
    )

    val all: List<SleepTheme> = listOf(RAIN_NIGHT, STARRY, COAST, FOREST)

    fun byKey(key: String): SleepTheme = all.firstOrNull { it.key == key } ?: RAIN_NIGHT

    /** 根据当前时间推荐主题 */
    fun recommendForNow(): SleepTheme {
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 20..21 -> RAIN_NIGHT
            in 22..23 -> STARRY
            in 0..2 -> FOREST
            else -> COAST
        }
    }
}
