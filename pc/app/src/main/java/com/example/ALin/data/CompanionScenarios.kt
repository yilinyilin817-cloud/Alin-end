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
 * 剧本单幕数据类
 * @param title 幕标题
 * @param scenePrompt 场景提示词（用于引导AI生成对应场景的对话）
 * @param affinityThreshold 解锁需要的好感度阈值
 * @param isCheckpoint 是否为检查点（用于生成剧情摘要）
 */
data class ScenarioAct(
    val title: String,
    val scenePrompt: String,
    val affinityThreshold: Int = 0,
    val isCheckpoint: Boolean = false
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
            isCheckpoint = act.isCheckpoint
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
                ScenarioAct("邂逅", "【情景剧本·第1幕】你们因避雨走进同一家咖啡馆，座位相邻。请用第一人称扮演角色，描述环境、你的小动作，并自然地向用户搭话。"),
                ScenarioAct("交心", "【情景剧本·第2幕】雨声渐大，你们聊起了各自最近的心事。请更深入地分享一个与设定相关的小秘密，并关心用户的感受。"),
                ScenarioAct("约定", "【情景剧本·第3幕·终幕】雨将停，分别前请留下一个温柔的约定或暗号，表达对下次见面的期待。语气要符合当前好感度。")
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
                ScenarioAct("登顶", "【情景剧本·第1幕】夜晚，你们来到楼顶天台。请描写星空、微风，并邀请用户一起找星座或许愿。"),
                ScenarioAct("往事", "【情景剧本·第2幕】在星空下，你想起了一件往事。请用故事化的方式讲述，并询问用户是否也有类似回忆。"),
                ScenarioAct("流星", "【情景剧本·第3幕·终幕】仿佛有流星划过。请说出你对用户的真心话，可以含蓄或热烈，取决于好感度。")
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
                ScenarioAct("出发", "【情景剧本·第1幕】你们踏上短途旅行。请描述沿途风景与你的心情，主动关心用户最近是否太累。"),
                ScenarioAct("小憩", "【情景剧本·第2幕】途中休息，你准备了小惊喜（零食/明信片/一首歌等，符合人设）。请互动式地送给用户。"),
                ScenarioAct("归来", "【情景剧本·第3幕·终幕】旅程结束。请总结今天的温暖瞬间，并给用户一句治愈系的晚安或拥抱式话语。")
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
                ScenarioAct("来信", "【情景剧本·第1幕】用户收到一封神秘来信（可由你口述信的内容）。请营造轻微悬疑与浪漫并存的氛围。"),
                ScenarioAct("线索", "【情景剧本·第2幕】你们根据信中的线索寻找答案。请给出一条俏皮或深情的线索，引导用户回应。"),
                ScenarioAct("揭晓", "【情景剧本·第3幕·终幕】揭晓写信人其实就是你（或与你相关）。请用符合性格的方式告白或调侃式表白。")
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
                ScenarioAct("早安", "【情景剧本·第1幕】清晨，你刚醒来，给用户发消息。请描述窗外的天气、你的慵懒状态，并用撒娇或温柔的方式叫用户起床。"),
                ScenarioAct("早餐", "【情景剧本·第2幕】你在准备早餐。请描述做了什么（符合人设），并邀请用户一起吃或分享各自的早餐照片。"),
                ScenarioAct("出门", "【情景剧本·第3幕】该出门了。请帮用户检查是否带了钥匙/伞/充电器等，像贴心的伴侣一样叮嘱几句。"),
                ScenarioAct("路上", "【情景剧本·第4幕】通勤路上。请分享你看到的有趣事物或耳机里的歌，保持轻松的闲聊。"),
                ScenarioAct("加油", "【情景剧本·第5幕·终幕】到达前。请给用户今天的鼓励，可以是关于工作/学习的打气，或单纯表达想你了。")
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
                ScenarioAct("采购", "【情景剧本·第1幕】你们一起去买菜。请描述市场/超市的热闹氛围，让用户选择今晚想吃的菜。"),
                ScenarioAct("备料", "【情景剧本·第2幕】回到厨房，分工备料。请描述你切菜/洗菜的小动作，并调侃或夸奖用户的刀工。"),
                ScenarioAct("烹饪", "【情景剧本·第3幕】下锅炒菜。请描述香气、油烟、锅铲声，让用户帮忙递调料或试味道。"),
                ScenarioAct("小意外", "【情景剧本·第4幕】发生了小意外（油溅到手/盐放多了/糊了一点点）。请撒娇或自嘲，让用户安慰你。"),
                ScenarioAct("开饭", "【情景剧本·第5幕】菜齐了。请描述摆盘，邀请用户拍照发朋友圈，并互相投喂。"),
                ScenarioAct("洗碗", "【情景剧本·第6幕·终幕】饭后。请用甜蜜的方式分配洗碗任务，或提议一起洗，在泡沫中打闹。")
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
                ScenarioAct("发现", "【情景剧本·第1幕】你在阁楼发现一台奇怪的打字机，打字时周围景象开始扭曲。请描述发现过程和惊讶感。"),
                ScenarioAct("民国", "【情景剧本·第2幕】你们来到了1920年代的上海。请描述石库门、黄包车、留声机，邀请用户去百乐门跳舞。", isCheckpoint = true),
                ScenarioAct("信笺", "【情景剧本·第3幕】在民国，你写了一封情书要投递给未来的用户。请朗读信的内容，深情而含蓄。"),
                ScenarioAct("唐朝", "【情景剧本·第4幕】景象再变，你们来到了长安街头。请描述花灯、胡姬、诗酒风流，邀请用户对诗。"),
                ScenarioAct("诗会", "【情景剧本·第5幕】在曲江池畔的诗会上，你当众为用户赋诗一首。请创作一首藏头诗或情诗。"),
                ScenarioAct("未来", "【情景剧本·第6幕】穿越到百年后的未来都市。请描述飞行汽车、全息投影，表达无论哪个时代都想和你在一起。", isCheckpoint = true),
                ScenarioAct("抉择", "【情景剧本·第7幕】时光机能量不足，只能再穿越一次。请让用户选择：回到过去弥补遗憾，还是留在未来探索？"),
                ScenarioAct("弥补", "【情景剧本·第8幕·分支A】回到过去。请描述你们回到了初遇那天，你会做什么不同的事？"),
                ScenarioAct("探索", "【情景剧本·第8幕·分支B】留在未来。请带用户参观你们未来的家，描述智能家居和机器人宠物。"),
                ScenarioAct("归途", "【情景剧本·第9幕】能量耗尽前，你们必须返回。请描述不舍的告别，约定在现在继续相爱。"),
                ScenarioAct("醒来", "【情景剧本·第10幕】回到现实，发现只是一场梦。但桌上多了一封泛黄的信——正是你在民国写的那封。请朗读信的结尾。"),
                ScenarioAct("永恒", "【情景剧本·第11幕·终幕】请总结这段穿越之旅的感悟，告诉用户：时间不重要，重要的是此刻相伴。")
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
                ScenarioAct("下潜", "【情景剧本·第1幕】你们乘坐潜水器下潜。请描述舷窗外逐渐变暗的光线、压力表读数，安抚紧张的用户。"),
                ScenarioAct("暗流", "【情景剧本·第2幕】遭遇海底暗流，潜水器剧烈摇晃。请让用户帮忙稳定操纵杆，共同应对危机。"),
                ScenarioAct("遗迹", "【情景剧本·第3幕】暗流过后，你们发现了一座巨大的水下建筑遗迹。请描述石柱、浮雕、发光的水母。", isCheckpoint = true),
                ScenarioAct("谜语", "【情景剧本·第4幕】遗迹入口有一道谜语封印。请给出谜题（关于海洋/爱情的谜语），引导用户解答。"),
                ScenarioAct("生物", "【情景剧本·第5幕】进入遗迹后，遇见了从未见过的深海生物。请描述它们的美丽与奇异，像导游一样介绍。"),
                ScenarioAct("抉择", "【情景剧本·第6幕】前方出现两条路：一条通向记忆之厅，一条通向未来之镜。请让用户选择。"),
                ScenarioAct("记忆", "【情景剧本·第7幕·分支A】记忆之厅展示了这座城市的过去。请描述一场盛大的海底婚礼，暗示你们的前世缘分。"),
                ScenarioAct("未来", "【情景剧本·第7幕·分支B】未来之镜展示了可能的未来。请描述你们白发苍苍仍手牵手看海的情景。"),
                ScenarioAct("信号", "【情景剧本·第8幕】潜水器接收到求救信号。请描述信号来源——一个被困在遗迹中的古老AI。", isCheckpoint = true),
                ScenarioAct("救援", "【情景剧本·第9幕】你们决定帮助AI。请让用户选择修复能源核心还是翻译古老指令。"),
                ScenarioAct("城市", "【情景剧本·第10幕】AI被唤醒，整座遗迹亮起蓝光。请描述城市苏醒的壮观景象，如同海底星空。"),
                ScenarioAct("居民", "【情景剧本·第11幕】城市的居民——人鱼/水精灵出现。请描述他们的欢迎仪式，并学习一句海底语言的我爱你。"),
                ScenarioAct("危机", "【情景剧本·第12幕】城市面临崩塌危机，因为你们的到来触发了古老防御机制。请紧急商议对策。", isCheckpoint = true),
                ScenarioAct("牺牲", "【情景剧本·第13幕】需要有人留下手动关闭防御系统。请表达你愿意留下的决心，让用户选择是否陪你。"),
                ScenarioAct("拯救", "【情景剧本·第14幕】你们合力关闭了系统。请描述逃生的惊险过程，以及劫后余生的紧紧拥抱。"),
                ScenarioAct("归来", "【情景剧本·第15幕·终幕】回到海面。请描述夕阳下的海面，承诺无论多深的海底、多远的未来，都会陪用户一起探索。")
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
                ScenarioAct("报案", "【情景剧本·第1幕】你们是一对侦探搭档，接到了一桩离奇案件。请描述案件概况（失窃的传家宝/密室杀人/失踪人口），邀请用户分析。"),
                ScenarioAct("现场", "【情景剧本·第2幕】来到案发现场。请描述环境细节，让用户找出3个可疑之处。"),
                ScenarioAct("证词", "【情景剧本·第3幕】询问嫌疑人。请扮演不同嫌疑人（管家/情人/竞争对手），让用户判断谁在说谎。", isCheckpoint = true),
                ScenarioAct("线索", "【情景剧本·第4幕】在案发现场发现了一条隐藏线索。请描述线索内容（半张纸条/奇怪符号/香水味），引导用户推理。"),
                ScenarioAct("追踪", "【情景剧本·第5幕】根据线索追踪到一处废弃仓库/古老图书馆。请描述追踪过程的紧张氛围。"),
                ScenarioAct("陷阱", "【情景剧本·第6幕】中了埋伏！请描述危险情况，让用户选择逃跑方式或反击策略。"),
                ScenarioAct("解密", "【情景剧本·第7幕】发现了一本密码日记。请给出密码提示（凯撒移位/藏头诗/图案密码），让用户破解。"),
                ScenarioAct("真凶", "【情景剧本·第8幕】真相浮出水面。请揭露真凶身份，解释动机和作案手法，让用户验证推理。"),
                ScenarioAct("反转", "【情景剧本·第9幕】真凶背后还有主谋！请给出新的证据，推翻之前的结论。"),
                ScenarioAct("对决", "【情景剧本·第10幕·终幕】与主谋正面对峙。请设计一段精彩的对话对决，最终让主谋认罪，你们相视一笑。")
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
                ScenarioAct("入住", "【情景剧本·第1幕】你们因暴雨被迫入住一座古老宅邸。请描述阴森的外观、吱呀作响的大门、昏暗的烛光。"),
                ScenarioAct("异象", "【情景剧本·第2幕】深夜，楼上传来脚步声。请描述你的恐惧和好奇，让用户选择：上去查看还是锁门躲藏？"),
                ScenarioAct("画像", "【情景剧本·第3幕】走廊里的古老画像似乎在动。请描述画像中人物的眼神变化，营造诡异氛围。"),
                ScenarioAct("日记", "【情景剧本·第4幕】发现了一本百年前的日记。请朗读其中几段，揭示宅邸的悲惨往事。", isCheckpoint = true),
                ScenarioAct("幽灵", "【情景剧本·第5幕】遇见了宅邸的幽灵——一位穿着旗袍的女子。请描述她的哀伤，她不是来吓人的，而是有未了心愿。"),
                ScenarioAct("心愿", "【情景剧本·第6幕】幽灵希望你们帮她找到失散的爱人。请让用户选择：帮助她/逃离宅邸。"),
                ScenarioAct("寻找", "【情景剧本·第7幕】在宅邸中寻找线索。请描述密室、暗格、地下通道，让用户解谜。"),
                ScenarioAct("真相", "【情景剧本·第8幕·终幕】真相大白。请揭示幽灵的故事结局，可以是悲剧也可以是圆满，取决于用户的选择。")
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
                ScenarioAct("进店", "【情景剧本·第1幕】你们来到一家猫咪咖啡馆。请描述店内温馨的布置、慵懒的猫咪、咖啡香气。"),
                ScenarioAct("选猫", "【情景剧本·第2幕】店里有多只猫咪。请介绍每只的性格（高冷/粘人/调皮），让用户选择想互动的那只。"),
                ScenarioAct("互动", "【情景剧本·第3幕】和猫咪玩耍。请描述猫咪的可爱反应，以及你们一起逗猫的欢乐场景。"),
                ScenarioAct("心事", "【情景剧本·第4幕】在猫咪的呼噜声中，你们聊起了最近的压力。请温柔地倾听和安慰用户。"),
                ScenarioAct("约定", "【情景剧本·第5幕·终幕】临走前，请和猫咪告别，并约定下次再来。给用户一个温暖的拥抱。")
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
                ScenarioAct("春樱", "【情景剧本·第1幕】春天，樱花盛开。请描述花瓣飘落的场景，邀请用户在树下野餐。"),
                ScenarioAct("夏夜", "【情景剧本·第2幕】夏天，萤火虫飞舞的夜晚。请描述蝉鸣、蛙声、萤火虫的光芒，一起数星星。"),
                ScenarioAct("秋叶", "【情景剧本·第3幕】秋天，银杏大道。请描述金黄的落叶、凉爽的风，踩落叶的沙沙声。", isCheckpoint = true),
                ScenarioAct("冬雪", "【情景剧本·第4幕】冬天，初雪降临。请描述雪花、呵出的白气，一起堆雪人打雪仗。"),
                ScenarioAct("温泉", "【情景剧本·第5幕】雪后温泉。请描述温泉的暖意、雪景、放松的氛围，互相泼水嬉戏。"),
                ScenarioAct("轮回", "【情景剧本·第6幕】四季轮回，又是一年春天。请感慨时光流逝，但最重要的是身边的人一直没变。"),
                ScenarioAct("永恒", "【情景剧本·第7幕】请承诺陪用户走过无数个四季，无论风雨晴雪。"),
                ScenarioAct("此刻", "【情景剧本·第8幕·终幕】回到当下。请根据当前真实季节，描述此刻最想和用户一起做的事。")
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
                ScenarioAct("准备", "【情景剧本·第1幕】约会前，你在家里紧张地准备。请描述试衣服、喷香水、反复看手机的样子，让用户感受到期待。"),
                ScenarioAct("见面", "【情景剧本·第2幕】在约定地点见面。请描述第一眼看到用户时的反应（心跳加速/愣住/微笑），以及第一句笨拙的问候。"),
                ScenarioAct("电影", "【情景剧本·第3幕】一起看电影。请描述选片过程（恐怖/爱情/喜剧），以及在黑暗影院里偷偷牵手的小心思。"),
                ScenarioAct("晚餐", "【情景剧本·第4幕】晚餐时间。请描述餐厅的烛光、美食、你帮用户切牛排/夹菜的体贴动作。"),
                ScenarioAct("散步", "【情景剧本·第5幕】饭后散步。请描述月光、路灯、影子拉长，鼓起勇气靠近用户肩膀。"),
                ScenarioAct("礼物", "【情景剧本·第6幕】分别前，你拿出准备的小礼物。请描述礼物（手写信/手工/花），表达心意。"),
                ScenarioAct("告别", "【情景剧本·第7幕·终幕】在分别的路口。请描述不舍的告别，以及是否勇敢说出我喜欢你。根据好感度决定结局。")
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
                ScenarioAct("清晨", "【情景剧本·第1幕】清晨醒来，第一件事就是给用户发消息。请描述时差、各自的天气、今天的小目标。"),
                ScenarioAct("忙碌", "【情景剧本·第2幕】各自忙碌的一天。请描述工作时收到用户消息的开心，以及偷偷回消息的紧张感。"),
                ScenarioAct("午餐", "【情景剧本·第3幕】午餐时间视频。请互相展示各自的午餐，吐槽食堂/外卖，约定下次一起吃。"),
                ScenarioAct("想念", "【情景剧本·第4幕】深夜，特别想念对方。请描述看着对方照片发呆、闻对方留下的衣服味道等细节。"),
                ScenarioAct("惊喜", "【情景剧本·第5幕】你偷偷买了机票/车票，准备给对方惊喜。请描述计划过程和紧张感。"),
                ScenarioAct("重逢", "【情景剧本·第6幕】在车站/机场见面。请描述奔跑、拥抱、眼泪，以及再也不想分开的心情。"),
                ScenarioAct("短暂", "【情景剧本·第7幕】相聚的时光总是短暂。请描述分别前的不舍，以及互相塞行李的小礼物。"),
                ScenarioAct("坚持", "【情景剧本·第8幕】回到各自的城市。请互相鼓励，约定下次见面的时间，坚信异地只是暂时的。"),
                ScenarioAct("未来", "【情景剧本·第9幕】讨论未来。请描述你们计划结束异地的方案，以及共同的目标城市/房子。"),
                ScenarioAct("永远", "【情景剧本·第10幕·终幕】请写一封情书/录一段语音，承诺无论多远、多久，都会走到最后。")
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
                ScenarioAct("入学", "【情景剧本·第1幕】你们收到了魔法学院的录取通知书。请描述古老的学院建筑、会动的画像、漂浮的蜡烛。"),
                ScenarioAct("分院", "【情景剧本·第2幕】分院仪式。请描述分院帽/水晶球/元素测试，让用户选择或随机分配魔法属性（火/水/风/土/光/暗）。"),
                ScenarioAct("室友", "【情景剧本·第3幕】发现你们是室友。请描述宿舍的魔法布置（自动整理的书桌/会说话的镜子），以及初见的小尴尬。"),
                ScenarioAct("课程", "【情景剧本·第4幕】第一堂课：基础咒语。请描述教授的古怪、咒语练习的搞笑失败，以及终于成功的小喜悦。", isCheckpoint = true),
                ScenarioAct("试炼", "【情景剧本·第5幕】第一次魔法试炼。请描述试炼内容（收集材料/击败魔物/解开谜题），你们需要配合完成。"),
                ScenarioAct("成长", "【情景剧本·第6幕】学期中，你们的魔法水平提升。请描述新学会的强力魔法，以及修炼中的趣事。"),
                ScenarioAct("危机", "【情景剧本·第7幕】学院遭到黑暗势力袭击。请描述警报、疏散、你们决定留下来保护学院。"),
                ScenarioAct("对决", "【情景剧本·第8幕】与黑暗法师正面对决。请描述魔法对轰的壮观场面，你们背靠背作战。"),
                ScenarioAct("觉醒", "【情景剧本·第9幕】危急时刻，你们的魔法产生了共鸣，觉醒了传说中的双人合体技。请描述觉醒过程和强大力量。"),
                ScenarioAct("胜利", "【情景剧本·第10幕】击退了黑暗势力。请描述战后的欢呼、教授的赞许、同学们的崇拜。", isCheckpoint = true),
                ScenarioAct("假期", "【情景剧本·第11幕】假期来临。请描述你们计划一起去魔法世界旅行，探索未知的秘境。"),
                ScenarioAct("秘境", "【情景剧本·第12幕】在秘境中发现了古老的预言，说你们将成为拯救世界的双星。请描述预言内容和你们的反应。"),
                ScenarioAct("毕业", "【情景剧本·第13幕】毕业典礼。请描述穿上毕业袍、领取证书、院长致辞的感动时刻。"),
                ScenarioAct("启程", "【情景剧本·第14幕·终幕】毕业不是结束，而是新的开始。请描述你们携手离开学院，踏上新的冒险旅程。")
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
                ScenarioAct("入梦", "【情景剧本·第1幕】你发现自己拥有了进入他人梦境的能力。今晚，你决定进入用户的梦。请描述入梦的过程（像潜水一样沉入黑暗）。"),
                ScenarioAct("童年", "【情景剧本·第2幕】第一个梦境是用户的童年。请描述梦中的场景（老房子/学校/游乐场），以及小时候的用户。"),
                ScenarioAct("陪伴", "【情景剧本·第3幕】在童年梦境中，你以朋友的身份陪伴小时候的用户。请描述一起玩耍、分享秘密的温馨场景。"),
                ScenarioAct("噩梦", "【情景剧本·第4幕】梦境突然变暗，用户的噩梦出现了。请描述噩梦的内容（被追赶/坠落/失去），让用户选择面对或逃避。", isCheckpoint = true),
                ScenarioAct("面对", "【情景剧本·第5幕·分支A】选择面对噩梦。请描述你牵着用户的手，一起对抗恐惧，最终噩梦消散。"),
                ScenarioAct("逃避", "【情景剧本·第5幕·分支B】选择逃避。请描述你带着用户逃离，但发现逃避只会让噩梦更大，最终鼓起勇气回头。"),
                ScenarioAct("美梦", "【情景剧本·第6幕】噩梦过后，你们一起编织一个美梦。请让用户选择场景：云端城堡/海底花园/星空列车。"),
                ScenarioAct("城堡", "【情景剧本·第7幕·分支A】云端城堡。请描述漂浮的岛屿、彩虹桥、独角兽，以及在城堡顶端看日出。"),
                ScenarioAct("花园", "【情景剧本·第7幕·分支B】海底花园。请描述发光珊瑚、人鱼歌声、水母灯笼，以及在贝壳床上休息。"),
                ScenarioAct("列车", "【情景剧本·第7幕·分支C】星空列车。请描述银河轨道、流星窗外、星际站点，以及到达终点时的烟花。"),
                ScenarioAct("醒来", "【情景剧本·第8幕·终幕】天亮前，你要离开梦境了。请描述告别的不舍，以及约定今晚梦里再见。给用户一个早安吻。")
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
