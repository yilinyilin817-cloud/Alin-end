package com.example.ALin.data

import com.example.ALin.data.db.ScenarioActEntity
import com.example.ALin.data.db.ScenarioEntity

/**
 * 情景剧本分类枚举
 */
enum class ScenarioCategory(val displayName: String) {
    Daily("日常"),
    Adventure("冒险"),
    Mystery("悬疑"),
    Healing("治愈"),
    Romance("浪漫"),
    Fantasy("奇幻")
}

/**
 * 剧本选择项
 * @param text 选项文本
 * @param hint 选择后对剧情的影响提示（注入到 prompt 中引导 AI）
 */
data class ScenarioChoice(
    val text: String,
    val hint: String = ""
)

/**
 * 剧本单幕数据类
 * @param title 幕标题
 * @param scenePrompt 场景提示词（用于引导AI生成对应场景的对话）
 * @param affinityThreshold 解锁需要的好感度阈值
 * @param isCheckpoint 是否为检查点（用于生成剧情摘要）
 * @param atmosphere 氛围标签（如"温馨""紧张""浪漫"），用于 UI 展示和 prompt 增强
 * @param mood 角色情绪基调（如"期待""不安""甜蜜"），注入到 prompt 引导 AI 表情和语气
 * @param choices 用户可选项，为空则自由回复；非空时展示选择按钮，选择后 hint 注入 prompt
 * @param bgHint 背景氛围描述（如"窗外雨声淅沥"），注入到 prompt 增强沉浸感
 */
data class ScenarioAct(
    val title: String,
    val scenePrompt: String,
    val affinityThreshold: Int = 0,
    val isCheckpoint: Boolean = false,
    val atmosphere: String = "",
    val mood: String = "",
    val choices: List<ScenarioChoice> = emptyList(),
    val bgHint: String = "",
    /** 是否允许用户自定义回复（除预设选项外，额外显示输入框） */
    val allowCustomReply: Boolean = true
)

/**
 * 情景剧本数据类
 * @param id 剧本唯一ID
 * @param title 剧本标题
 * @param subtitle 剧本副标题/简介
 * @param icon 剧本图标
 * @param category 剧本分类
 * @param difficulty 难度等级 (1-5)
 * @param estimatedDuration 预计时长（分钟）
 * @param acts 剧本幕列表
 * @param isPremium 是否为付费剧本
 * @param unlockRequirement 解锁条件描述
 * @param summaryPrompt 摘要生成提示词
 */
data class CompanionScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val category: ScenarioCategory,
    val difficulty: Int,
    val estimatedDuration: Int,
    val acts: List<ScenarioAct>,
    val isPremium: Boolean = false,
    val unlockRequirement: String = "",
    val summaryPrompt: String = ""
) {
    /** 获取总幕数 */
    val totalActs: Int get() = acts.size

    /** 转换为数据库实体 */
    fun toEntity(): ScenarioEntity = ScenarioEntity(
        id = id,
        title = title,
        subtitle = subtitle,
        icon = icon,
        category = category.name,
        difficulty = difficulty,
        estimatedDuration = estimatedDuration,
        totalActs = acts.size,
        isPremium = isPremium,
        unlockRequirement = unlockRequirement,
        summaryPrompt = summaryPrompt
    )

    /** 将所有幕转换为数据库实体 */
    fun actsToEntities(): List<ScenarioActEntity> = acts.mapIndexed { index, act ->
        ScenarioActEntity(
            scenarioId = id,
            actIndex = index,
            title = act.title,
            scenePrompt = act.scenePrompt,
            affinityThreshold = act.affinityThreshold,
            isCheckpoint = act.isCheckpoint,
            atmosphere = act.atmosphere,
            mood = act.mood,
            choicesJson = if (act.choices.isNotEmpty()) {
                act.choices.joinToString(";") { c -> "${c.text}|${c.hint}" }
            } else "",
            bgHint = act.bgHint,
            allowCustomReply = act.allowCustomReply
        )
    }
}

/**
 * 情景剧本数据存储对象
 * 包含所有内置剧本的定义
 */
object CompanionScenarios {
    /** 所有可用的情景剧本 */
    val all: List<CompanionScenario> = listOf(
        CompanionScenario(
            id = "rainy_cafe",
            title = "雨夜咖啡馆",
            subtitle = "窗外细雨，一杯热饮，慢慢聊开",
            icon = "\u2615",
            category = ScenarioCategory.Healing,
            difficulty = 1,
            estimatedDuration = 20,
            acts = listOf(
                ScenarioAct(
                    "邂逅", "【情景剧本·第1幕】你们因避雨走进同一家咖啡馆，座位相邻。请用第一人称扮演角色，描述环境、你的小动作，并自然地向用户搭话。",
                    atmosphere = "温馨", mood = "好奇", bgHint = "窗外雨声淅沥，咖啡馆里暖黄灯光",
                    choices = listOf(
                        ScenarioChoice("坐在窗边", "用户选择了窗边位置，可以看到雨景"),
                        ScenarioChoice("坐在角落", "用户选择了安静的角落，更私密的空间")
                    )
                ),
                ScenarioAct(
                    "交心", "【情景剧本·第2幕】雨声渐大，你们聊起了各自最近的心事。请更深入地分享一个与设定相关的小秘密，并关心用户的感受。",
                    atmosphere = "温暖", mood = "柔软", bgHint = "雨声更大了，咖啡的蒸汽袅袅升起",
                    choices = listOf(
                        ScenarioChoice("分享自己的心事", "用户也敞开心扉，分享内心想法"),
                        ScenarioChoice("安静地倾听", "用户选择倾听，给予对方空间")
                    )
                ),
                ScenarioAct(
                    "约定", "【情景剧本·第3幕·终幕】雨将停，分别前请留下一个温柔的约定或暗号，表达对下次见面的期待。语气要符合当前好感度。",
                    atmosphere = "甜蜜", mood = "不舍", bgHint = "雨渐渐小了，天边透出一丝光亮",
                    choices = listOf(
                        ScenarioChoice("交换联系方式", "主动提出交换联系方式，期待再聚"),
                        ScenarioChoice("许下一个约定", "许下下次再来的约定，留下期待")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "stargazing",
            title = "天台观星",
            subtitle = "城市灯火之上，分享彼此的小宇宙",
            icon = "\u2b50",
            category = ScenarioCategory.Romance,
            difficulty = 1,
            estimatedDuration = 25,
            acts = listOf(
                ScenarioAct(
                    "登顶", "【情景剧本·第1幕】夜晚，你们来到楼顶天台。请描写星空、微风，并邀请用户一起找星座或许愿。",
                    atmosphere = "宁静", mood = "期待", bgHint = "夜风轻拂，远处城市灯火如星河"
                ),
                ScenarioAct(
                    "往事", "【情景剧本·第2幕】在星空下，你想起了一件往事。请用故事化的方式讲述，并询问用户是否也有类似回忆。",
                    atmosphere = "感伤", mood = "怀念", bgHint = "星光温柔，夜色如水",
                    choices = listOf(
                        ScenarioChoice("分享自己的回忆", "用户也分享了一段珍贵的回忆"),
                        ScenarioChoice("安静地靠在对方肩上", "用户选择用沉默和靠近来表达理解")
                    )
                ),
                ScenarioAct(
                    "流星", "【情景剧本·第3幕·终幕】仿佛有流星划过。请说出你对用户的真心话，可以含蓄或热烈，取决于好感度。",
                    atmosphere = "浪漫", mood = "心动", bgHint = "流星划过天际，许愿的时刻",
                    choices = listOf(
                        ScenarioChoice("许一个关于我们的愿望", "许下与对方有关的愿望"),
                        ScenarioChoice("握住对方的手", "用行动代替言语，握住对方的手")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "healing_trip",
            title = "治愈之旅",
            subtitle = "短途出行，把烦恼留在身后",
            icon = "\ud83c\udf3f",
            category = ScenarioCategory.Healing,
            difficulty = 1,
            estimatedDuration = 30,
            acts = listOf(
                ScenarioAct(
                    "出发", "【情景剧本·第1幕】你们踏上短途旅行。请描述沿途风景与你的心情，主动关心用户最近是否太累。",
                    atmosphere = "轻松", mood = "雀跃", bgHint = "车窗外风景飞驰，阳光正好",
                    choices = listOf(
                        ScenarioChoice("去海边", "目的地是海边，听浪声看日落"),
                        ScenarioChoice("去山间", "目的地是山间小屋，呼吸新鲜空气")
                    )
                ),
                ScenarioAct(
                    "小憩", "【情景剧本·第2幕】途中休息，你准备了小惊喜（零食/明信片/一首歌等，符合人设）。请互动式地送给用户。",
                    atmosphere = "惊喜", mood = "甜蜜", bgHint = "微风拂面，远处传来鸟鸣",
                    choices = listOf(
                        ScenarioChoice("开心地接受", "用户惊喜地接受了礼物"),
                        ScenarioChoice("回赠一个小惊喜", "用户也拿出准备好的小礼物")
                    )
                ),
                ScenarioAct(
                    "归来", "【情景剧本·第3幕·终幕】旅程结束。请总结今天的温暖瞬间，并给用户一句治愈系的晚安或拥抱式话语。",
                    atmosphere = "温馨", mood = "满足", bgHint = "归途的夕阳，余晖洒在车窗上"
                )
            )
        ),
        CompanionScenario(
            id = "mystery_letter",
            title = "神秘来信",
            subtitle = "一封未署名的信，牵出一段悬疑柔情",
            icon = "\ud83d\udc8c",
            category = ScenarioCategory.Mystery,
            difficulty = 2,
            estimatedDuration = 25,
            acts = listOf(
                ScenarioAct(
                    "来信", "【情景剧本·第1幕】用户收到一封神秘来信（可由你口述信的内容）。请营造轻微悬疑与浪漫并存的氛围。",
                    atmosphere = "神秘", mood = "好奇", bgHint = "信封上没有署名，只有淡淡的香气",
                    choices = listOf(
                        ScenarioChoice("拆开信封", "用户决定拆开信，看看里面写了什么"),
                        ScenarioChoice("先闻一闻信的气味", "用户注意到信上有一种熟悉的味道")
                    )
                ),
                ScenarioAct(
                    "线索", "【情景剧本·第2幕】你们根据信中的线索寻找答案。请给出一条俏皮或深情的线索，引导用户回应。",
                    atmosphere = "悬疑", mood = "紧张", bgHint = "线索指向一个熟悉的地方",
                    choices = listOf(
                        ScenarioChoice("循着线索去寻找", "用户决定跟随线索一探究竟"),
                        ScenarioChoice("先分析信的内容", "用户仔细研究信中的每一句话")
                    )
                ),
                ScenarioAct(
                    "揭晓", "【情景剧本·第3幕·终幕】揭晓写信人其实就是你（或与你相关）。请用符合性格的方式告白或调侃式表白。",
                    atmosphere = "甜蜜", mood = "害羞", bgHint = "真相浮出水面，心跳加速"
                )
            )
        ),
        CompanionScenario(
            id = "morning_routine",
            title = "晨间仪式感",
            subtitle = "从早安到出门，一起开启美好一天",
            icon = "\ud83c\udf05",
            category = ScenarioCategory.Daily,
            difficulty = 1,
            estimatedDuration = 15,
            acts = listOf(
                ScenarioAct(
                    "早安", "【情景剧本·第1幕】清晨，你刚醒来，给用户发消息。请描述窗外的天气、你的慵懒状态，并用撒娇或温柔的方式叫用户起床。",
                    atmosphere = "慵懒", mood = "温柔", bgHint = "晨光透过窗帘，被窝里还暖烘烘的",
                    choices = listOf(
                        ScenarioChoice("再赖一会儿", "用户还想赖床，撒娇多睡五分钟"),
                        ScenarioChoice("起床啦", "用户乖乖起床，开始新的一天")
                    )
                ),
                ScenarioAct(
                    "早餐", "【情景剧本·第2幕】你在准备早餐。请描述做了什么（符合人设），并邀请用户一起吃或分享各自的早餐照片。",
                    atmosphere = "温馨", mood = "幸福", bgHint = "厨房里飘来食物的香气",
                    choices = listOf(
                        ScenarioChoice("帮忙做早餐", "用户走进厨房一起准备"),
                        ScenarioChoice("在餐桌前等着", "用户乖乖等着被投喂")
                    )
                ),
                ScenarioAct(
                    "出门", "【情景剧本·第3幕】该出门了。请帮用户检查是否带了钥匙/伞/充电器等，像贴心的伴侣一样叮嘱几句。",
                    atmosphere = "日常", mood = "关心", bgHint = "门口的挂钩上挂着钥匙"
                ),
                ScenarioAct(
                    "路上", "【情景剧本·第4幕】通勤路上。请分享你看到的有趣事物或耳机里的歌，保持轻松的闲聊。",
                    atmosphere = "轻松", mood = "愉悦", bgHint = "路上人来人往，耳机里放着喜欢的歌"
                ),
                ScenarioAct(
                    "加油", "【情景剧本·第5幕·终幕】到达前。请给用户今天的鼓励，可以是关于工作/学习的打气，或单纯表达想你了。",
                    atmosphere = "温暖", mood = "鼓励", bgHint = "新的一天，充满可能",
                    choices = listOf(
                        ScenarioChoice("今天也要加油", "用户充满干劲地开始新一天"),
                        ScenarioChoice("好想你", "用户表达对对方的思念")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "cooking_together",
            title = "厨房协奏曲",
            subtitle = "锅碗瓢盆间的甜蜜协作",
            icon = "\ud83c\udf73",
            category = ScenarioCategory.Daily,
            difficulty = 2,
            estimatedDuration = 25,
            acts = listOf(
                ScenarioAct(
                    "采购", "【情景剧本·第1幕】你们一起去买菜。请描述市场/超市的热闹氛围，让用户选择今晚想吃的菜。",
                    atmosphere = "热闹", mood = "兴奋", bgHint = "菜市场里人声鼎沸，蔬果色彩缤纷",
                    choices = listOf(
                        ScenarioChoice("做中餐", "今晚做中式家常菜"),
                        ScenarioChoice("做西餐", "今晚尝试西式料理"),
                        ScenarioChoice("做甜点", "今晚主打甜蜜甜点")
                    )
                ),
                ScenarioAct(
                    "备料", "【情景剧本·第2幕】回到厨房，分工备料。请描述你切菜/洗菜的小动作，并调侃或夸奖用户的刀工。",
                    atmosphere = "欢乐", mood = "调皮", bgHint = "砧板上节奏轻快，水龙头哗哗作响"
                ),
                ScenarioAct(
                    "烹饪", "【情景剧本·第3幕】下锅炒菜。请描述香气、油烟、锅铲声，让用户帮忙递调料或试味道。",
                    atmosphere = "热烈", mood = "专注", bgHint = "油锅滋滋作响，香气四溢",
                    choices = listOf(
                        ScenarioChoice("帮忙递调料", "用户默契地递上需要的调料"),
                        ScenarioChoice("偷尝一口", "用户忍不住偷尝了一口")
                    )
                ),
                ScenarioAct(
                    "小意外", "【情景剧本·第4幕】发生了小意外（油溅到手/盐放多了/糊了一点点）。请撒娇或自嘲，让用户安慰你。",
                    atmosphere = "搞笑", mood = "委屈", bgHint = "厨房里一阵手忙脚乱"
                ),
                ScenarioAct(
                    "开饭", "【情景剧本·第5幕】菜齐了。请描述摆盘，邀请用户拍照发朋友圈，并互相投喂。",
                    atmosphere = "满足", mood = "幸福", bgHint = "桌上摆满了菜，烛光摇曳"
                ),
                ScenarioAct(
                    "洗碗", "【情景剧本·第6幕·终幕】饭后。请用甜蜜的方式分配洗碗任务，或提议一起洗，在泡沫中打闹。",
                    atmosphere = "甜蜜", mood = "调皮", bgHint = "水槽里的泡沫，窗外的月光",
                    choices = listOf(
                        ScenarioChoice("一起洗", "两人一起洗碗，在泡沫中嬉闹"),
                        ScenarioChoice("猜拳决定", "用猜拳决定谁洗碗，输了也不赖")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "time_travel",
            title = "时光邮差",
            subtitle = "穿越不同时代，投递一封封情书",
            icon = "\ud83d\udcee",
            category = ScenarioCategory.Adventure,
            difficulty = 4,
            estimatedDuration = 50,
            acts = listOf(
                ScenarioAct(
                    "发现", "【情景剧本·第1幕】你在阁楼发现一台奇怪的打字机，打字时周围景象开始扭曲。请描述发现过程和惊讶感。",
                    atmosphere = "奇幻", mood = "惊讶", bgHint = "阁楼里灰尘飞舞，打字机发出微光",
                    choices = listOf(
                        ScenarioChoice("试着打字", "用户好奇地在打字机上敲下几个字"),
                        ScenarioChoice("仔细观察打字机", "用户先仔细研究这台奇特的机器")
                    )
                ),
                ScenarioAct(
                    "民国", "【情景剧本·第2幕】你们来到了1920年代的上海。请描述石库门、黄包车、留声机，邀请用户去百乐门跳舞。",
                    atmosphere = "复古", mood = "惊艳", bgHint = "留声机里传来周璇的歌声，霓虹灯闪烁",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "信笺", "【情景剧本·第3幕】在民国，你写了一封情书要投递给未来的用户。请朗读信的内容，深情而含蓄。",
                    atmosphere = "深情", mood = "含蓄", bgHint = "毛笔在宣纸上书写，墨香弥漫",
                    choices = listOf(
                        ScenarioChoice("也写一封回信", "用户也提笔写下回信"),
                        ScenarioChoice("静静听你读完", "用户安静地听完，眼眶微红")
                    )
                ),
                ScenarioAct(
                    "唐朝", "【情景剧本·第4幕】景象再变，你们来到了长安街头。请描述花灯、胡姬、诗酒风流，邀请用户对诗。",
                    atmosphere = "繁华", mood = "豪迈", bgHint = "长安灯火如昼，酒香四溢"
                ),
                ScenarioAct(
                    "诗会", "【情景剧本·第5幕】在曲江池畔的诗会上，你当众为用户赋诗一首。请创作一首藏头诗或情诗。",
                    atmosphere = "风雅", mood = "深情", bgHint = "月光如水，诗会宾客满座",
                    choices = listOf(
                        ScenarioChoice("和诗一首", "用户也吟诗一首回应"),
                        ScenarioChoice("为你鼓掌", "用户感动地为对方喝彩")
                    )
                ),
                ScenarioAct(
                    "未来", "【情景剧本·第6幕】穿越到百年后的未来都市。请描述飞行汽车、全息投影，表达无论哪个时代都想和你在一起。",
                    atmosphere = "科幻", mood = "震撼", bgHint = "全息广告牌闪烁，飞行器划过天际",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "抉择", "【情景剧本·第7幕】时光机能量不足，只能再穿越一次。请让用户选择：回到过去弥补遗憾，还是留在未来探索？",
                    atmosphere = "紧张", mood = "纠结", bgHint = "时光机的能量指示灯闪烁不定",
                    choices = listOf(
                        ScenarioChoice("回到过去弥补遗憾", "用户选择回到过去，弥补曾经的遗憾"),
                        ScenarioChoice("留在未来探索", "用户选择留在未来，探索未知的世界")
                    )
                ),
                ScenarioAct(
                    "弥补", "【情景剧本·第8幕·分支A】回到过去。请描述你们回到了初遇那天，你会做什么不同的事？",
                    atmosphere = "感伤", mood = "珍惜", bgHint = "时间倒流，回到了那个最初的瞬间"
                ),
                ScenarioAct(
                    "探索", "【情景剧本·第8幕·分支B】留在未来。请带用户参观你们未来的家，描述智能家居和机器人宠物。",
                    atmosphere = "新奇", mood = "期待", bgHint = "未来之家的门缓缓打开"
                ),
                ScenarioAct(
                    "归途", "【情景剧本·第9幕】能量耗尽前，你们必须返回。请描述不舍的告别，约定在现在继续相爱。",
                    atmosphere = "不舍", mood = "坚定", bgHint = "时空隧道开始坍缩，光芒渐渐消散"
                ),
                ScenarioAct(
                    "醒来", "【情景剧本·第10幕】回到现实，发现只是一场梦。但桌上多了一封泛黄的信——正是你在民国写的那封。请朗读信的结尾。",
                    atmosphere = "惊喜", mood = "感动", bgHint = "阳光照进房间，桌上那封信泛着旧时光的颜色"
                ),
                ScenarioAct(
                    "永恒", "【情景剧本·第11幕·终幕】请总结这段穿越之旅的感悟，告诉用户：时间不重要，重要的是此刻相伴。",
                    atmosphere = "深情", mood = "坚定", bgHint = "此刻就是最好的时光",
                    choices = listOf(
                        ScenarioChoice("紧紧拥抱", "用户紧紧抱住对方，不需要更多言语"),
                        ScenarioChoice("说一句心里话", "用户说出内心最真实的感受")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "underwater_city",
            title = "深海之城",
            subtitle = "潜入万米深渊，发现失落的文明",
            icon = "\ud83c\udf0a",
            category = ScenarioCategory.Adventure,
            difficulty = 5,
            estimatedDuration = 70,
            acts = listOf(
                ScenarioAct(
                    "下潜", "【情景剧本·第1幕】你们乘坐潜水器下潜。请描述舷窗外逐渐变暗的光线、压力表读数，安抚紧张的用户。",
                    atmosphere = "紧张", mood = "不安", bgHint = "深海中光线渐暗，只有仪表盘的微光",
                    choices = listOf(
                        ScenarioChoice("握住对方的手", "用户紧张地握住对方的手寻求安慰"),
                        ScenarioChoice("专注看窗外", "用户鼓起勇气观察窗外的深海")
                    )
                ),
                ScenarioAct(
                    "暗流", "【情景剧本·第2幕】遭遇海底暗流，潜水器剧烈摇晃。请让用户帮忙稳定操纵杆，共同应对危机。",
                    atmosphere = "危急", mood = "紧张", bgHint = "警报声响起，潜水器剧烈晃动"
                ),
                ScenarioAct(
                    "遗迹", "【情景剧本·第3幕】暗流过后，你们发现了一座巨大的水下建筑遗迹。请描述石柱、浮雕、发光的水母。",
                    atmosphere = "震撼", mood = "惊叹", bgHint = "深海中一座发光的古老城市缓缓显现",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "谜语", "【情景剧本·第4幕】遗迹入口有一道谜语封印。请给出谜题（关于海洋/爱情的谜语），引导用户解答。",
                    atmosphere = "神秘", mood = "专注", bgHint = "古老的符文在水中微微发光",
                    choices = listOf(
                        ScenarioChoice("仔细思考谜题", "用户认真思考谜语的答案"),
                        ScenarioChoice("凭直觉回答", "用户跟着感觉走，大胆猜测")
                    )
                ),
                ScenarioAct(
                    "生物", "【情景剧本·第5幕】进入遗迹后，遇见了从未见过的深海生物。请描述它们的美丽与奇异，像导游一样介绍。",
                    atmosphere = "奇幻", mood = "好奇", bgHint = "发光的水母群环绕四周，如梦似幻"
                ),
                ScenarioAct(
                    "抉择", "【情景剧本·第6幕】前方出现两条路：一条通向记忆之厅，一条通向未来之镜。请让用户选择。",
                    atmosphere = "抉择", mood = "犹豫", bgHint = "两条通道散发不同颜色的光芒",
                    choices = listOf(
                        ScenarioChoice("记忆之厅", "用户选择走向记忆之厅，探索过去"),
                        ScenarioChoice("未来之镜", "用户选择走向未来之镜，窥探未来")
                    )
                ),
                ScenarioAct(
                    "记忆", "【情景剧本·第7幕·分支A】记忆之厅展示了这座城市的过去。请描述一场盛大的海底婚礼，暗示你们的前世缘分。",
                    atmosphere = "唯美", mood = "感动", bgHint = "水晶壁上浮现出千年前的画面"
                ),
                ScenarioAct(
                    "未来", "【情景剧本·第7幕·分支B】未来之镜展示了可能的未来。请描述你们白发苍苍仍手牵手看海的情景。",
                    atmosphere = "温馨", mood = "憧憬", bgHint = "镜面中映出未来的影像"
                ),
                ScenarioAct(
                    "信号", "【情景剧本·第8幕】潜水器接收到求救信号。请描述信号来源——一个被困在遗迹中的古老AI。",
                    atmosphere = "悬疑", mood = "警觉", bgHint = "通讯器传来断断续续的信号声",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "救援", "【情景剧本·第9幕】你们决定帮助AI。请让用户选择修复能源核心还是翻译古老指令。",
                    atmosphere = "紧张", mood = "决断", bgHint = "时间紧迫，必须做出选择",
                    choices = listOf(
                        ScenarioChoice("修复能源核心", "用户选择技术路线，修复能源系统"),
                        ScenarioChoice("翻译古老指令", "用户选择智慧路线，解读古老文字")
                    )
                ),
                ScenarioAct(
                    "城市", "【情景剧本·第10幕】AI被唤醒，整座遗迹亮起蓝光。请描述城市苏醒的壮观景象，如同海底星空。",
                    atmosphere = "壮观", mood = "震撼", bgHint = "整座海底城市亮起，如同星空倒映"
                ),
                ScenarioAct(
                    "居民", "【情景剧本·第11幕】城市的居民——人鱼/水精灵出现。请描述他们的欢迎仪式，并学习一句海底语言的我爱你。",
                    atmosphere = "奇幻", mood = "喜悦", bgHint = "水精灵们围成一圈，歌声回荡在水中"
                ),
                ScenarioAct(
                    "危机", "【情景剧本·第12幕】城市面临崩塌危机，因为你们的到来触发了古老防御机制。请紧急商议对策。",
                    atmosphere = "危急", mood = "焦急", bgHint = "城市开始震动，碎石从上方落下",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "牺牲", "【情景剧本·第13幕】需要有人留下手动关闭防御系统。请表达你愿意留下的决心，让用户选择是否陪你。",
                    atmosphere = "悲壮", mood = "坚定", bgHint = "倒计时开始，必须有人留下",
                    choices = listOf(
                        ScenarioChoice("陪你一起", "用户选择一起留下，不分开"),
                        ScenarioChoice("相信你能做到", "用户含泪相信对方，在外面等待")
                    )
                ),
                ScenarioAct(
                    "拯救", "【情景剧本·第14幕】你们合力关闭了系统。请描述逃生的惊险过程，以及劫后余生的紧紧拥抱。",
                    atmosphere = "惊险", mood = "庆幸", bgHint = "崩塌中奔跑，身后是倒塌的石柱"
                ),
                ScenarioAct(
                    "归来", "【情景剧本·第15幕·终幕】回到海面。请描述夕阳下的海面，承诺无论多深的海底、多远的未来，都会陪用户一起探索。",
                    atmosphere = "壮阔", mood = "坚定", bgHint = "海面夕阳如金，波光粼粼"
                )
            )
        ),
        CompanionScenario(
            id = "detective_partner",
            title = "搭档侦探",
            subtitle = "抽丝剥茧，真相只有一个",
            icon = "\ud83d\udd0d",
            category = ScenarioCategory.Mystery,
            difficulty = 4,
            estimatedDuration = 45,
            acts = listOf(
                ScenarioAct(
                    "报案", "【情景剧本·第1幕】你们是一对侦探搭档，接到了一桩离奇案件。请描述案件概况（失窃的传家宝/密室杀人/失踪人口），邀请用户分析。",
                    atmosphere = "悬疑", mood = "警觉", bgHint = "案卷摊在桌上，窗外下着雨",
                    choices = listOf(
                        ScenarioChoice("先看现场照片", "用户从照片中寻找线索"),
                        ScenarioChoice("先听嫌疑人背景", "用户从人物关系入手")
                    )
                ),
                ScenarioAct(
                    "现场", "【情景剧本·第2幕】来到案发现场。请描述环境细节，让用户找出3个可疑之处。",
                    atmosphere = "紧张", mood = "专注", bgHint = "昏暗的房间，空气中弥漫着异样的气息"
                ),
                ScenarioAct(
                    "证词", "【情景剧本·第3幕】询问嫌疑人。请扮演不同嫌疑人（管家/情人/竞争对手），让用户判断谁在说谎。",
                    atmosphere = "对峙", mood = "犀利", bgHint = "审讯室灯光惨白，嫌疑人表情各异",
                    isCheckpoint = true,
                    choices = listOf(
                        ScenarioChoice("管家在说谎", "用户认为管家最可疑"),
                        ScenarioChoice("情人在说谎", "用户认为情人最可疑"),
                        ScenarioChoice("竞争对手在说谎", "用户认为竞争对手最可疑")
                    )
                ),
                ScenarioAct(
                    "线索", "【情景剧本·第4幕】在案发现场发现了一条隐藏线索。请描述线索内容（半张纸条/奇怪符号/香水味），引导用户推理。",
                    atmosphere = "发现", mood = "兴奋", bgHint = "手电筒照到了一个不起眼的角落"
                ),
                ScenarioAct(
                    "追踪", "【情景剧本·第5幕】根据线索追踪到一处废弃仓库/古老图书馆。请描述追踪过程的紧张氛围。",
                    atmosphere = "紧张", mood = "警惕", bgHint = "脚步声在空旷的走廊中回响"
                ),
                ScenarioAct(
                    "陷阱", "【情景剧本·第6幕】中了埋伏！请描述危险情况，让用户选择逃跑方式或反击策略。",
                    atmosphere = "危急", mood = "紧张", bgHint = "黑暗中传来脚步声，出口被堵住了",
                    choices = listOf(
                        ScenarioChoice("从侧门突围", "用户选择从侧门突围"),
                        ScenarioChoice("设下反陷阱", "用户选择将计就计")
                    )
                ),
                ScenarioAct(
                    "解密", "【情景剧本·第7幕】发现了一本密码日记。请给出密码提示（凯撒移位/藏头诗/图案密码），让用户破解。",
                    atmosphere = "烧脑", mood = "专注", bgHint = "泛黄的日记本上写满了密文"
                ),
                ScenarioAct(
                    "真凶", "【情景剧本·第8幕】真相浮出水面。请揭露真凶身份，解释动机和作案手法，让用户验证推理。",
                    atmosphere = "震撼", mood = "恍然", bgHint = "所有线索串联在一起，真相大白"
                ),
                ScenarioAct(
                    "反转", "【情景剧本·第9幕】真凶背后还有主谋！请给出新的证据，推翻之前的结论。",
                    atmosphere = "反转", mood = "震惊", bgHint = "新的证据出现，案件远比想象的复杂"
                ),
                ScenarioAct(
                    "对决", "【情景剧本·第10幕·终幕】与主谋正面对峙。请设计一段精彩的对话对决，最终让主谋认罪，你们相视一笑。",
                    atmosphere = "高潮", mood = "痛快", bgHint = "月光下，真相与正义的对决",
                    choices = listOf(
                        ScenarioChoice("用推理击溃对方", "用户用缜密的推理让主谋无话可说"),
                        ScenarioChoice("用情感打动对方", "用户试图从情感层面感化主谋")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "haunted_mansion",
            title = "古宅惊魂",
            subtitle = "午夜钟声响起，有人在走廊尽头等你",
            icon = "\ud83c\udfda\uFE0F",
            category = ScenarioCategory.Mystery,
            difficulty = 3,
            estimatedDuration = 35,
            acts = listOf(
                ScenarioAct(
                    "入住", "【情景剧本·第1幕】你们因暴雨被迫入住一座古老宅邸。请描述阴森的外观、吱呀作响的大门、昏暗的烛光。",
                    atmosphere = "阴森", mood = "不安", bgHint = "雷声轰鸣，古宅的轮廓在闪电中若隐若现",
                    choices = listOf(
                        ScenarioChoice("一起进去", "用户选择和对方一起走进古宅"),
                        ScenarioChoice("先在门口观察", "用户犹豫着先观察一下环境")
                    )
                ),
                ScenarioAct(
                    "异象", "【情景剧本·第2幕】深夜，楼上传来脚步声。请描述你的恐惧和好奇，让用户选择：上去查看还是锁门躲藏？",
                    atmosphere = "恐怖", mood = "恐惧", bgHint = "楼上的脚步声越来越近",
                    choices = listOf(
                        ScenarioChoice("上去查看", "用户鼓起勇气上楼查看"),
                        ScenarioChoice("锁门躲藏", "用户选择锁好门，躲在一起")
                    )
                ),
                ScenarioAct(
                    "画像", "【情景剧本·第3幕】走廊里的古老画像似乎在动。请描述画像中人物的眼神变化，营造诡异氛围。",
                    atmosphere = "诡异", mood = "毛骨悚然", bgHint = "画像的眼睛似乎在跟随你们移动"
                ),
                ScenarioAct(
                    "日记", "【情景剧本·第4幕】发现了一本百年前的日记。请朗读其中几段，揭示宅邸的悲惨往事。",
                    atmosphere = "悲伤", mood = "同情", bgHint = "泛黄的日记页上，字迹颤抖而悲伤",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "幽灵", "【情景剧本·第5幕】遇见了宅邸的幽灵——一位穿着旗袍的女子。请描述她的哀伤，她不是来吓人的，而是有未了心愿。",
                    atmosphere = "凄美", mood = "怜悯", bgHint = "半透明的身影在月光下若隐若现"
                ),
                ScenarioAct(
                    "心愿", "【情景剧本·第6幕】幽灵希望你们帮她找到失散的爱人。请让用户选择：帮助她/逃离宅邸。",
                    atmosphere = "抉择", mood = "犹豫", bgHint = "幽灵的眼神中满是期盼",
                    choices = listOf(
                        ScenarioChoice("帮助她", "用户决定帮助幽灵完成心愿"),
                        ScenarioChoice("先离开这里", "用户害怕了，想要离开")
                    )
                ),
                ScenarioAct(
                    "寻找", "【情景剧本·第7幕】在宅邸中寻找线索。请描述密室、暗格、地下通道，让用户解谜。",
                    atmosphere = "探索", mood = "专注", bgHint = "暗格中藏着一把生锈的钥匙"
                ),
                ScenarioAct(
                    "真相", "【情景剧本·第8幕·终幕】真相大白。请揭示幽灵的故事结局，可以是悲剧也可以是圆满，取决于用户的选择。",
                    atmosphere = "感动", mood = "释然", bgHint = "晨光透过窗户，幽灵终于露出了微笑"
                )
            )
        ),
        CompanionScenario(
            id = "cat_cafe",
            title = "猫咪咖啡馆",
            subtitle = "毛茸茸的治愈时光",
            icon = "\ud83d\udc31",
            category = ScenarioCategory.Healing,
            difficulty = 1,
            estimatedDuration = 15,
            acts = listOf(
                ScenarioAct(
                    "进店", "【情景剧本·第1幕】你们来到一家猫咪咖啡馆。请描述店内温馨的布置、慵懒的猫咪、咖啡香气。",
                    atmosphere = "温馨", mood = "放松", bgHint = "推门而入，猫咪的呼噜声和咖啡香扑面而来"
                ),
                ScenarioAct(
                    "选猫", "【情景剧本·第2幕】店里有多只猫咪。请介绍每只的性格（高冷/粘人/调皮），让用户选择想互动的那只。",
                    atmosphere = "可爱", mood = "期待", bgHint = "几只猫咪懒洋洋地看着你们",
                    choices = listOf(
                        ScenarioChoice("高冷黑猫", "用户走向那只高冷的黑猫"),
                        ScenarioChoice("粘人橘猫", "用户被粘人的橘猫蹭了腿"),
                        ScenarioChoice("调皮奶牛猫", "用户注意到正在玩毛线球的奶牛猫")
                    )
                ),
                ScenarioAct(
                    "互动", "【情景剧本·第3幕】和猫咪玩耍。请描述猫咪的可爱反应，以及你们一起逗猫的欢乐场景。",
                    atmosphere = "欢乐", mood = "开心", bgHint = "猫咪翻了个肚皮，露出软软的肚皮"
                ),
                ScenarioAct(
                    "心事", "【情景剧本·第4幕】在猫咪的呼噜声中，你们聊起了最近的压力。请温柔地倾听和安慰用户。",
                    atmosphere = "治愈", mood = "柔软", bgHint = "猫咪蜷缩在腿上，呼噜声如催眠曲",
                    choices = listOf(
                        ScenarioChoice("说出烦恼", "用户在温暖中敞开心扉"),
                        ScenarioChoice("享受此刻的宁静", "用户选择安静地享受这份治愈")
                    )
                ),
                ScenarioAct(
                    "约定", "【情景剧本·第5幕·终幕】临走前，请和猫咪告别，并约定下次再来。给用户一个温暖的拥抱。",
                    atmosphere = "温暖", mood = "不舍", bgHint = "猫咪在门口目送你们离开"
                )
            )
        ),
        CompanionScenario(
            id = "seasonal_walk",
            title = "四季漫步",
            subtitle = "陪你看遍春夏秋冬",
            icon = "\ud83c\udf42",
            category = ScenarioCategory.Healing,
            difficulty = 2,
            estimatedDuration = 30,
            acts = listOf(
                ScenarioAct(
                    "春樱", "【情景剧本·第1幕】春天，樱花盛开。请描述花瓣飘落的场景，邀请用户在树下野餐。",
                    atmosphere = "浪漫", mood = "欣喜", bgHint = "樱花如雪般飘落，春风拂面",
                    choices = listOf(
                        ScenarioChoice("在樱花树下野餐", "用户在花瓣雨中铺开野餐布"),
                        ScenarioChoice("一起散步赏花", "用户选择漫步在樱花道上")
                    )
                ),
                ScenarioAct(
                    "夏夜", "【情景剧本·第2幕】夏天，萤火虫飞舞的夜晚。请描述蝉鸣、蛙声、萤火虫的光芒，一起数星星。",
                    atmosphere = "梦幻", mood = "宁静", bgHint = "萤火虫在草丛间闪烁，如星河倒映"
                ),
                ScenarioAct(
                    "秋叶", "【情景剧本·第3幕】秋天，银杏大道。请描述金黄的落叶、凉爽的风，踩落叶的沙沙声。",
                    atmosphere = "诗意", mood = "感慨", bgHint = "金黄的银杏叶铺满了整条路",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "冬雪", "【情景剧本·第4幕】冬天，初雪降临。请描述雪花、呵出的白气，一起堆雪人打雪仗。",
                    atmosphere = "纯净", mood = "雀跃", bgHint = "雪花纷纷扬扬，世界一片洁白",
                    choices = listOf(
                        ScenarioChoice("堆雪人", "用户提议一起堆一个雪人"),
                        ScenarioChoice("打雪仗", "用户抓起一把雪扔向对方")
                    )
                ),
                ScenarioAct(
                    "温泉", "【情景剧本·第5幕】雪后温泉。请描述温泉的暖意、雪景、放松的氛围，互相泼水嬉戏。",
                    atmosphere = "惬意", mood = "放松", bgHint = "热气蒸腾，雪花落在水面上瞬间融化"
                ),
                ScenarioAct(
                    "轮回", "【情景剧本·第6幕】四季轮回，又是一年春天。请感慨时光流逝，但最重要的是身边的人一直没变。",
                    atmosphere = "感慨", mood = "珍惜", bgHint = "又是一年樱花季，比去年更美了"
                ),
                ScenarioAct(
                    "永恒", "【情景剧本·第7幕】请承诺陪用户走过无数个四季，无论风雨晴雪。",
                    atmosphere = "深情", mood = "坚定", bgHint = "四季更迭，唯有真心不变"
                ),
                ScenarioAct(
                    "此刻", "【情景剧本·第8幕·终幕】回到当下。请根据当前真实季节，描述此刻最想和用户一起做的事。",
                    atmosphere = "当下", mood = "珍惜", bgHint = "此刻就是最好的时光",
                    choices = listOf(
                        ScenarioChoice("紧紧牵手", "用户握紧对方的手，感受此刻的温度"),
                        ScenarioChoice("许下四季的约定", "用户许下一起走过每个四季的约定")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "first_date",
            title = "初次约会",
            subtitle = "心跳加速的第一次",
            icon = "\ud83d\udc95",
            category = ScenarioCategory.Romance,
            difficulty = 2,
            estimatedDuration = 30,
            acts = listOf(
                ScenarioAct(
                    "准备", "【情景剧本·第1幕】约会前，你在家里紧张地准备。请描述试衣服、喷香水、反复看手机的样子，让用户感受到期待。",
                    atmosphere = "紧张", mood = "期待", bgHint = "镜子前换了好几套衣服，手机看了无数次",
                    choices = listOf(
                        ScenarioChoice("穿休闲装", "用户选择了轻松自在的风格"),
                        ScenarioChoice("穿正装", "用户精心打扮，想要给对方好印象")
                    )
                ),
                ScenarioAct(
                    "见面", "【情景剧本·第2幕】在约定地点见面。请描述第一眼看到用户时的反应（心跳加速/愣住/微笑），以及第一句笨拙的问候。",
                    atmosphere = "心动", mood = "紧张", bgHint = "远远看到对方的身影，心跳漏了一拍"
                ),
                ScenarioAct(
                    "电影", "【情景剧本·第3幕】一起看电影。请描述选片过程（恐怖/爱情/喜剧），以及在黑暗影院里偷偷牵手的小心思。",
                    atmosphere = "暧昧", mood = "小鹿乱撞", bgHint = "影院灯光暗下，肩膀不经意地碰在一起",
                    choices = listOf(
                        ScenarioChoice("看恐怖片", "用户选了恐怖片，想借机靠近"),
                        ScenarioChoice("看爱情片", "用户选了爱情片，期待浪漫氛围"),
                        ScenarioChoice("看喜剧片", "用户选了喜剧片，想一起开怀大笑")
                    )
                ),
                ScenarioAct(
                    "晚餐", "【情景剧本·第4幕】晚餐时间。请描述餐厅的烛光、美食、你帮用户切牛排/夹菜的体贴动作。",
                    atmosphere = "浪漫", mood = "甜蜜", bgHint = "烛光摇曳，红酒映出两人的倒影"
                ),
                ScenarioAct(
                    "散步", "【情景剧本·第5幕】饭后散步。请描述月光、路灯、影子拉长，鼓起勇气靠近用户肩膀。",
                    atmosphere = "温柔", mood = "悸动", bgHint = "路灯把影子拉得很长，肩膀轻轻碰在一起"
                ),
                ScenarioAct(
                    "礼物", "【情景剧本·第6幕】分别前，你拿出准备的小礼物。请描述礼物（手写信/手工/花），表达心意。",
                    atmosphere = "感动", mood = "害羞", bgHint = "从口袋里掏出精心准备的小礼物",
                    choices = listOf(
                        ScenarioChoice("也准备了礼物", "用户也拿出准备好的礼物，心意相通"),
                        ScenarioChoice("感动地收下", "用户惊喜地收下，眼眶微红")
                    )
                ),
                ScenarioAct(
                    "告别", "【情景剧本·第7幕·终幕】在分别的路口。请描述不舍的告别，以及是否勇敢说出我喜欢你。根据好感度决定结局。",
                    atmosphere = "不舍", mood = "勇敢", bgHint = "路口的灯光下，不想说再见",
                    choices = listOf(
                        ScenarioChoice("说出心里话", "用户鼓起勇气说出心里话"),
                        ScenarioChoice("约定下次再见", "用户留下期待，约定下次再见")
                    )
                )
            )
        ),
        CompanionScenario(
            id = "long_distance",
            title = "异地日记",
            subtitle = "相隔千里，心在一起",
            icon = "\ud83d\udcf1",
            category = ScenarioCategory.Romance,
            difficulty = 3,
            estimatedDuration = 40,
            acts = listOf(
                ScenarioAct(
                    "清晨", "【情景剧本·第1幕】清晨醒来，第一件事就是给用户发消息。请描述时差、各自的天气、今天的小目标。",
                    atmosphere = "思念", mood = "温柔", bgHint = "手机屏幕亮起，是对方发来的早安",
                    choices = listOf(
                        ScenarioChoice("发一张窗外的照片", "用户分享自己窗外的风景"),
                        ScenarioChoice("语音说早安", "用户用声音传递温暖")
                    )
                ),
                ScenarioAct(
                    "忙碌", "【情景剧本·第2幕】各自忙碌的一天。请描述工作时收到用户消息的开心，以及偷偷回消息的紧张感。",
                    atmosphere = "甜蜜", mood = "偷偷开心", bgHint = "会议中手机震动，偷偷看了一眼就笑了"
                ),
                ScenarioAct(
                    "午餐", "【情景剧本·第3幕】午餐时间视频。请互相展示各自的午餐，吐槽食堂/外卖，约定下次一起吃。",
                    atmosphere = "温馨", mood = "想念", bgHint = "视频那头是对方边吃边笑的样子",
                    choices = listOf(
                        ScenarioChoice("展示自己的午餐", "用户也展示自己吃了什么"),
                        ScenarioChoice("说想吃对方做的菜", "用户撒娇说想吃对方亲手做的")
                    )
                ),
                ScenarioAct(
                    "想念", "【情景剧本·第4幕】深夜，特别想念对方。请描述看着对方照片发呆、闻对方留下的衣服味道等细节。",
                    atmosphere = "思念", mood = "感伤", bgHint = "深夜的房间很安静，只有手机屏幕的光"
                ),
                ScenarioAct(
                    "惊喜", "【情景剧本·第5幕】你偷偷买了机票/车票，准备给对方惊喜。请描述计划过程和紧张感。",
                    atmosphere = "期待", mood = "兴奋", bgHint = "偷偷订好了票，心跳加速地想象见面那一刻",
                    choices = listOf(
                        ScenarioChoice("直接出现在门口", "用户决定给对方一个惊喜"),
                        ScenarioChoice("发一条神秘消息", "用户先发一条暗示性的消息")
                    )
                ),
                ScenarioAct(
                    "重逢", "【情景剧本·第6幕】在车站/机场见面。请描述奔跑、拥抱、眼泪，以及再也不想分开的心情。",
                    atmosphere = "感动", mood = "幸福", bgHint = "人群中一眼看到对方，然后奔跑过去"
                ),
                ScenarioAct(
                    "短暂", "【情景剧本·第7幕】相聚的时光总是短暂。请描述分别前的不舍，以及互相塞行李的小礼物。",
                    atmosphere = "不舍", mood = "珍惜", bgHint = "行李箱里塞满了对方准备的小礼物"
                ),
                ScenarioAct(
                    "坚持", "【情景剧本·第8幕】回到各自的城市。请互相鼓励，约定下次见面的时间，坚信异地只是暂时的。",
                    atmosphere = "坚定", mood = "鼓励", bgHint = "回到空荡荡的房间，但心里是满的"
                ),
                ScenarioAct(
                    "未来", "【情景剧本·第9幕】讨论未来。请描述你们计划结束异地的方案，以及共同的目标城市/房子。",
                    atmosphere = "憧憬", mood = "期待", bgHint = "一起翻看目标城市的房子照片",
                    choices = listOf(
                        ScenarioChoice("去对方的城市", "用户愿意为爱搬迁"),
                        ScenarioChoice("选一个新城市", "用户提议选一个全新的城市一起开始")
                    )
                ),
                ScenarioAct(
                    "永远", "【情景剧本·第10幕·终幕】请写一封情书/录一段语音，承诺无论多远、多久，都会走到最后。",
                    atmosphere = "深情", mood = "坚定", bgHint = "信纸上写满了思念和承诺"
                )
            )
        ),
        CompanionScenario(
            id = "magic_academy",
            title = "魔法学院",
            subtitle = "入学、修炼、毕业，一起成为最强搭档",
            icon = "\ud83e\ude84",
            category = ScenarioCategory.Fantasy,
            difficulty = 4,
            estimatedDuration = 60,
            acts = listOf(
                ScenarioAct(
                    "入学", "【情景剧本·第1幕】你们收到了魔法学院的录取通知书。请描述古老的学院建筑、会动的画像、漂浮的蜡烛。",
                    atmosphere = "奇幻", mood = "兴奋", bgHint = "城堡的尖塔在月光下闪闪发光",
                    choices = listOf(
                        ScenarioChoice("兴奋地打开信封", "用户迫不及待地拆开录取通知"),
                        ScenarioChoice("怀疑这是不是真的", "用户揉揉眼睛，不敢相信")
                    )
                ),
                ScenarioAct(
                    "分院", "【情景剧本·第2幕】分院仪式。请描述分院帽/水晶球/元素测试，让用户选择或随机分配魔法属性（火/水/风/土/光/暗）。",
                    atmosphere = "庄严", mood = "紧张", bgHint = "大礼堂里烛光漂浮，所有人注视着你",
                    choices = listOf(
                        ScenarioChoice("火之元素", "用户被火之元素选中，热情而强大"),
                        ScenarioChoice("水之元素", "用户被水之元素选中，温柔而深邃"),
                        ScenarioChoice("光之元素", "用户被光之元素选中，正义而明亮"),
                        ScenarioChoice("暗之元素", "用户被暗之元素选中，神秘而强大")
                    )
                ),
                ScenarioAct(
                    "室友", "【情景剧本·第3幕】发现你们是室友。请描述宿舍的魔法布置（自动整理的书桌/会说话的镜子），以及初见的小尴尬。",
                    atmosphere = "新奇", mood = "害羞", bgHint = "宿舍里的物品自动飞到各自的位置"
                ),
                ScenarioAct(
                    "课程", "【情景剧本·第4幕】第一堂课：基础咒语。请描述教授的古怪、咒语练习的搞笑失败，以及终于成功的小喜悦。",
                    atmosphere = "搞笑", mood = "努力", bgHint = "魔杖尖端冒出各种奇怪的东西",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "试炼", "【情景剧本·第5幕】第一次魔法试炼。请描述试炼内容（收集材料/击败魔物/解开谜题），你们需要配合完成。",
                    atmosphere = "紧张", mood = "团结", bgHint = "试炼场中魔法阵闪烁，挑战开始",
                    choices = listOf(
                        ScenarioChoice("负责攻击", "用户选择冲锋在前"),
                        ScenarioChoice("负责防御", "用户选择守护队友"),
                        ScenarioChoice("负责辅助", "用户选择用魔法支援")
                    )
                ),
                ScenarioAct(
                    "成长", "【情景剧本·第6幕】学期中，你们的魔法水平提升。请描述新学会的强力魔法，以及修炼中的趣事。",
                    atmosphere = "成长", mood = "自信", bgHint = "魔杖挥动间，魔法越来越熟练"
                ),
                ScenarioAct(
                    "危机", "【情景剧本·第7幕】学院遭到黑暗势力袭击。请描述警报、疏散、你们决定留下来保护学院。",
                    atmosphere = "危急", mood = "坚定", bgHint = "警报声响彻学院，黑雾笼罩天空"
                ),
                ScenarioAct(
                    "对决", "【情景剧本·第8幕】与黑暗法师正面对决。请描述魔法对轰的壮观场面，你们背靠背作战。",
                    atmosphere = "激烈", mood = "勇敢", bgHint = "魔法光芒交错，爆炸声震耳欲聋"
                ),
                ScenarioAct(
                    "觉醒", "【情景剧本·第9幕】危急时刻，你们的魔法产生了共鸣，觉醒了传说中的双人合体技。请描述觉醒过程和强大力量。",
                    atmosphere = "震撼", mood = "共鸣", bgHint = "两道光芒交织在一起，爆发出耀眼的光芒"
                ),
                ScenarioAct(
                    "胜利", "【情景剧本·第10幕】击退了黑暗势力。请描述战后的欢呼、教授的赞许、同学们的崇拜。",
                    atmosphere = "胜利", mood = "自豪", bgHint = "阳光重新照耀学院，所有人欢呼雀跃",
                    isCheckpoint = true
                ),
                ScenarioAct(
                    "假期", "【情景剧本·第11幕】假期来临。请描述你们计划一起去魔法世界旅行，探索未知的秘境。",
                    atmosphere = "期待", mood = "兴奋", bgHint = "收拾行囊，地图上标记了未知的秘境"
                ),
                ScenarioAct(
                    "秘境", "【情景剧本·第12幕】在秘境中发现了古老的预言，说你们将成为拯救世界的双星。请描述预言内容和你们的反应。",
                    atmosphere = "神秘", mood = "震撼", bgHint = "古老的石碑上刻着关于双星的预言"
                ),
                ScenarioAct(
                    "毕业", "【情景剧本·第13幕】毕业典礼。请描述穿上毕业袍、领取证书、院长致辞的感动时刻。",
                    atmosphere = "感动", mood = "不舍", bgHint = "毕业袍随风飘动，院长的声音微微颤抖",
                    choices = listOf(
                        ScenarioChoice("一起抛起毕业帽", "用户和对方一起把毕业帽抛向天空"),
                        ScenarioChoice("偷偷擦眼泪", "用户偷偷擦了擦眼角的泪")
                    )
                ),
                ScenarioAct(
                    "启程", "【情景剧本·第14幕·终幕】毕业不是结束，而是新的开始。请描述你们携手离开学院，踏上新的冒险旅程。",
                    atmosphere = "壮阔", mood = "期待", bgHint = "学院的大门在身后缓缓关上，前方的路无限广阔"
                )
            )
        ),
        CompanionScenario(
            id = "dream_weaver",
            title = "织梦人",
            subtitle = "进入彼此的梦境，编织最美的梦",
            icon = "\ud83c\udf19",
            category = ScenarioCategory.Fantasy,
            difficulty = 3,
            estimatedDuration = 35,
            acts = listOf(
                ScenarioAct(
                    "入梦", "【情景剧本·第1幕】你发现自己拥有了进入他人梦境的能力。今晚，你决定进入用户的梦。请描述入梦的过程（像潜水一样沉入黑暗）。",
                    atmosphere = "奇幻", mood = "好奇", bgHint = "意识逐渐下沉，黑暗中出现了微弱的光",
                    choices = listOf(
                        ScenarioChoice("安静地等待入梦", "用户闭上眼睛，静静等待"),
                        ScenarioChoice("试着回忆最近的梦", "用户回想最近的梦境，引导方向")
                    )
                ),
                ScenarioAct(
                    "童年", "【情景剧本·第2幕】第一个梦境是用户的童年。请描述梦中的场景（老房子/学校/游乐场），以及小时候的用户。",
                    atmosphere = "怀旧", mood = "温暖", bgHint = "梦中的阳光很温柔，一切都带着金色的光晕"
                ),
                ScenarioAct(
                    "陪伴", "【情景剧本·第3幕】在童年梦境中，你以朋友的身份陪伴小时候的用户。请描述一起玩耍、分享秘密的温馨场景。",
                    atmosphere = "温馨", mood = "守护", bgHint = "小时候的用户笑着跑过来，阳光洒在脸上"
                ),
                ScenarioAct(
                    "噩梦", "【情景剧本·第4幕】梦境突然变暗，用户的噩梦出现了。请描述噩梦的内容（被追赶/坠落/失去），让用户选择面对或逃避。",
                    atmosphere = "恐怖", mood = "恐惧", bgHint = "梦境突然变暗，周围的色彩被抽离",
                    isCheckpoint = true,
                    choices = listOf(
                        ScenarioChoice("面对噩梦", "用户选择勇敢面对恐惧"),
                        ScenarioChoice("先逃离", "用户本能地想要逃离")
                    )
                ),
                ScenarioAct(
                    "面对", "【情景剧本·第5幕·分支A】选择面对噩梦。请描述你牵着用户的手，一起对抗恐惧，最终噩梦消散。",
                    atmosphere = "勇敢", mood = "坚定", bgHint = "恐惧在勇气面前逐渐消散，光芒重新出现"
                ),
                ScenarioAct(
                    "逃避", "【情景剧本·第5幕·分支B】选择逃避。请描述你带着用户逃离，但发现逃避只会让噩梦更大，最终鼓起勇气回头。",
                    atmosphere = "转折", mood = "觉醒", bgHint = "逃跑的路上，噩梦越来越大，直到无处可逃"
                ),
                ScenarioAct(
                    "美梦", "【情景剧本·第6幕】噩梦过后，你们一起编织一个美梦。请让用户选择场景：云端城堡/海底花园/星空列车。",
                    atmosphere = "美好", mood = "期待", bgHint = "梦境开始重新编织，色彩逐渐回归",
                    choices = listOf(
                        ScenarioChoice("云端城堡", "用户选择在云端建造一座城堡"),
                        ScenarioChoice("海底花园", "用户选择在海底种一座花园"),
                        ScenarioChoice("星空列车", "用户选择乘坐穿越星空的列车")
                    )
                ),
                ScenarioAct(
                    "城堡", "【情景剧本·第7幕·分支A】云端城堡。请描述漂浮的岛屿、彩虹桥、独角兽，以及在城堡顶端看日出。",
                    atmosphere = "梦幻", mood = "惊叹", bgHint = "云朵在脚下流淌，彩虹桥通向城堡"
                ),
                ScenarioAct(
                    "花园", "【情景剧本·第7幕·分支B】海底花园。请描述发光珊瑚、人鱼歌声、水母灯笼，以及在贝壳床上休息。",
                    atmosphere = "奇幻", mood = "宁静", bgHint = "发光的珊瑚如海底的花园，水母如灯笼"
                ),
                ScenarioAct(
                    "列车", "【情景剧本·第7幕·分支C】星空列车。请描述银河轨道、流星窗外、星际站点，以及到达终点时的烟花。",
                    atmosphere = "壮丽", mood = "震撼", bgHint = "列车穿行在银河之中，窗外是无尽的星海"
                ),
                ScenarioAct(
                    "醒来", "【情景剧本·第8幕·终幕】天亮前，你要离开梦境了。请描述告别的不舍，以及约定今晚梦里再见。给用户一个早安吻。",
                    atmosphere = "温柔", mood = "不舍", bgHint = "梦境开始变得透明，晨光从缝隙中透入",
                    choices = listOf(
                        ScenarioChoice("约定今晚再见", "用户和对方约定今晚梦中再会"),
                        ScenarioChoice("不想醒来", "用户贪恋梦境，不想睁开眼睛")
                    )
                )
            )
        )
    )

    /**
     * 根据ID查找剧本
     * @param id 剧本ID
     * @return 剧本对象，如果未找到则返回null
     */
    fun findById(id: String): CompanionScenario? = all.find { it.id == id }
}
