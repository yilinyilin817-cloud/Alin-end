package com.example.ALin.utils

import java.util.*
import java.text.SimpleDateFormat

/**
 * 节假日信息数据类
 * @param name 节日名称
 * @param date 日期（MM-dd格式）
 * @param suggestedActivities 建议活动列表
 * @param suggestedLocations 建议地点列表
 */
data class HolidayInfo(
    val name: String,
    val date: String,
    val suggestedActivities: List<String>,
    val suggestedLocations: List<String>
)

/**
 * 节假日工具类
 * 提供节假日相关的查询和建议功能
 */
object HolidayUtils {
    
    /** 2025年主要节假日列表（部分农历节日已转换为公历） */
    private val holidays = listOf(
        HolidayInfo("春节", "01-29", listOf("包饺子", "贴春联", "看春晚", "放烟花"), listOf("家里", "庙会", "热闹的步行街")),
        HolidayInfo("情人节", "02-14", listOf("互换礼物", "浪漫晚餐", "看电影", "漫步公园"), listOf("西餐厅", "电影院", "玫瑰园")),
        HolidayInfo("清明节", "04-04", listOf("郊游踏青", "放风筝", "吃青团"), listOf("郊外公园", "植物园", "安静的山间")),
        HolidayInfo("劳动节", "05-01", listOf("短途旅行", "户外野餐", "逛创意市集"), listOf("露营地", "网红商圈", "森林公园")),
        HolidayInfo("端午节", "05-31", listOf("包粽子", "看龙舟赛", "挂艾草祈福"), listOf("河边", "民俗文化村", "厨房")),
        HolidayInfo("七夕节", "08-28", listOf("一起看星星", "手工DIY礼物", "浪漫约会"), listOf("天文台", "DIY工坊", "湖边")),
        HolidayInfo("教师节", "09-10", listOf("制作贺卡", "回访母校"), listOf("校园", "书店")),
        HolidayInfo("中秋节", "10-06", listOf("赏月", "品尝月饼", "制作手提灯笼"), listOf("庭院", "江边观景台", "公园草坪")),
        HolidayInfo("国庆节", "10-01", listOf("长途旅游", "参加国庆庆典", "宅家拼模型"), listOf("旅游名胜", "城市广场", "电影院")),
        HolidayInfo("万圣节", "10-31", listOf("刻南瓜灯", "化妆派对", "看恐怖片"), listOf("主题乐园", "聚会酒吧", "电影院")),
        HolidayInfo("双十一", "11-11", listOf("疯狂购物", "挑选礼物"), listOf("商场", "电脑前")),
        HolidayInfo("感恩节", "11-27", listOf("准备大餐", "表达谢意"), listOf("餐厅", "家里")),
        HolidayInfo("圣诞节", "12-25", listOf("布置圣诞树", "准备惊喜礼物", "吃圣诞大餐"), listOf("装饰华丽的商场", "滑冰场", "温暖的室内"))
    )

    /**
     * 获取即将到来的节假日
     * @param daysAhead 未来多少天内的节日
     * @return 节日信息和距离天数的配对列表（按天数排序）
     */
    fun getUpcomingHolidays(daysAhead: Int = 10): List<Pair<HolidayInfo, Int>> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentYear = calendar.get(Calendar.YEAR)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        val results = mutableListOf<Pair<HolidayInfo, Int>>()
        
        holidays.forEach { holiday ->
            val holidayDateStr = "$currentYear-${holiday.date}"
            val holidayDate = try { sdf.parse(holidayDateStr) } catch (_: Exception) { null } ?: return@forEach
            val holidayCal = Calendar.getInstance().apply {
                time = holidayDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            // 如果节日已过，查看明年的日期
            if (holidayCal.before(calendar)) {
                holidayCal.add(Calendar.YEAR, 1)
            }
            
            val diffMillis = holidayCal.timeInMillis - calendar.timeInMillis
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt()
            
            if (diffDays in 0..daysAhead) {
                results.add(holiday to diffDays)
            }
        }
        
        return results.sortedBy { it.second }
    }
}
