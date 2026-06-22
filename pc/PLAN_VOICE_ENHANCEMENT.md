# 语音消息停顿与情感增强方案

## 一、当前实现分析

### 1.1 现有代码位置
- **文本处理**: `AlinRepository.kt` - `buildAudioTagText()` (第899行)
- **语音生成**: `AlinRepository.kt` - `generateSpeech()` (第950行)
- **语音通话**: `VoiceCallScreen.kt` - `playTtsAudio()` (第153行)
- **仅语音模式**: `ChatScreens.kt` - 第1354行相关逻辑

### 1.2 当前停顿处理 (第919-925行)
```kotlin
cleanText = cleanText
    .replace("，", "，...")
    .replace("。", "。。。")
    .replace("！", "！...")
    .replace("？", "？...")
    .replace("……", "...")
```
- 问题: 停顿方式单一,仅使用 `...` 延长
- 问题: 不支持动态停顿时长调整
- 问题: 缺乏情感感知的停顿强化

### 1.3 当前情感注入 (第930-937行)
```kotlin
when (emotionRaw) {
    "开心", "大笑" -> sb.append("[笑]")
    "难过", "哭泣", "委屈" -> sb.append("[叹气]")
    "生气", "愤怒" -> sb.append("[愤怒]")
    "尴尬", "无语" -> sb.append("[汗]")
    "震惊", "惊讶" -> sb.append("[惊叹]")
    "害羞" -> sb.append("[低声]")
}
```
- 问题: 仅支持6种基本情感
- 问题: 情感标签与TTS引擎强耦合
- 问题: 缺乏复合情感表达

### 1.4 语音通话模式问题
在 `VoiceCallScreen.kt` 第189行:
```kotlin
playTtsAudio(lastAssistant.content)  // 直接使用原始文本
```
- 问题: 未经过 `buildAudioTagText` 处理
- 问题: 缺失停顿和情感优化

## 二、目标功能

### 2.1 停顿增强
1. **智能标点停顿**: 根据标点类型和上下文调整停顿时长
2. **情感感知停顿**: 根据情感强度自动调整停顿
3. **呼吸感停顿**: 在长句中间添加自然的短暂停顿
4. **可配置的停顿参数**: 用户可自定义停顿风格

### 2.2 情感增强
1. **扩展情感标签库**: 从6种扩展到15+种情感
2. **复合情感表达**: 支持情感强度和混合情感
3. **动态情感标签**: 根据文本内容智能推断情感
4. **语音风格融合**: 将角色语音风格与情感结合

## 三、技术方案

### 3.1 停顿增强方案

#### 3.1.1 停顿类型设计
```kotlin
enum class PauseType {
    SHORT,      // 短暂停顿 200-300ms (逗号、顿号)
    MEDIUM,     // 中等停顿 400-600ms (分号)
    LONG,       // 较长停顿 800-1200ms (句号、问号、感叹号)
    BREATH,     // 呼吸停顿 150-250ms (长句中间)
    EMOTIONAL   // 情感停顿 600-1000ms (情感强烈处)
}
```

#### 3.1.2 停顿标记语言
```
[pause:short]    - 短暂停顿
[pause:medium]   - 中等停顿
[pause:long]     - 较长停顿
[pause:breath]   - 呼吸停顿
[pause:emotional] - 情感停顿
```
或使用无声音频片段插入。

#### 3.1.3 智能停顿算法
```kotlin
fun buildSmartPause(text: String, emotion: String?, intensity: Float): String {
    return text
        // 1. 基础标点停顿
        .replace("，", "[pause:short]")
        .replace("。", "[pause:long]")
        .replace("！", "[pause:long]")
        .replace("？", "[pause:long]")
        .replace("；", "[pause:medium]")
        
        // 2. 情感增强停顿
        .let { processed ->
            when {
                intensity > 0.8f -> processed.replace(
                    Regex("[。！？]"),
                    "[pause:emotional]"
                )
                else -> processed
            }
        }
        
        // 3. 长句呼吸停顿 (每30+字符添加一次)
        .let { addBreathPauses(it) }
}
```

### 3.2 情感增强方案

#### 3.2.1 扩展情感标签库
```kotlin
enum class EmotionTag(val tags: List<String>, val audioTag: String) {
    HAPPY(listOf("开心", "大笑", "高兴", "兴奋", "愉快"), "[笑]"),
    SAD(listOf("难过", "哭泣", "委屈", "伤心", "沮丧"), "[叹气]"),
    ANGRY(listOf("生气", "愤怒", "恼怒", "气愤"), "[愤怒]"),
    EMBARRASSED(listOf("尴尬", "无语", "窘迫"), "[汗]"),
    SURPRISED(listOf("震惊", "惊讶", "吃惊", "意外"), "[惊叹]"),
    SHY(listOf("害羞", "羞涩", "脸红"), "[低声]"),
    FEARFUL(listOf("害怕", "恐惧", "担心"), "[深呼吸]"),
    LOVING(listOf("喜欢", "爱", "心动", "温柔"), "[轻声]"),
    CONFUSED(listOf("困惑", "迷茫", "疑惑"), "[疑问]"),
    TIRED(listOf("疲惫", "困倦", "累"), "[叹气]"),
    PROUD(listOf("骄傲", "自豪", "得意"), "[得意]"),
    REGRETFUL(listOf("后悔", "遗憾", "可惜"), "[叹气]"),
    EXCITED(listOf("激动", "振奋", "沸腾"), "[高声]"),
    WHISPERING(listOf("低声", "耳语", "悄悄话"), "[耳语]"),
    TEASING(listOf("调侃", "打趣", "戏弄"), "[俏皮]")
}
```

#### 3.2.2 情感强度映射
```kotlin
data class EmotionConfig(
    val primary: EmotionTag,
    val intensity: Float = 0.5f,  // 0.0 - 1.0
    val secondary: EmotionTag? = null
)

// 示例:
// "非常开心" -> EmotionConfig(HAPPY, intensity=0.9f)
// "有点难过" -> EmotionConfig(SAD, intensity=0.4f)
// "既兴奋又紧张" -> EmotionConfig(EXCITED, intensity=0.7f, secondary=FEARFUL)
```

#### 3.2.3 情感推断算法
```kotlin
fun inferEmotion(text: String): EmotionConfig? {
    val emotionKeywords = mapOf(
        "开心" to EmotionTag.HAPPY,
        "大笑" to EmotionTag.HAPPY,
        "难过" to EmotionTag.SAD,
        "哭泣" to EmotionTag.SAD,
        "生气" to EmotionTag.ANGRY,
        // ... 更多关键词
    )
    
    // 1. 精确匹配
    for ((keyword, emotion) in emotionKeywords) {
        if (text.contains(keyword)) {
            val intensity = calculateIntensity(text, keyword)
            return EmotionConfig(emotion, intensity)
        }
    }
    
    // 2. 情感词强度分析
    val intensityIndicators = listOf(
        "非常" to 0.3f,
        "特别" to 0.3f,
        "有点" to -0.2f,
        "稍微" to -0.2f
    )
    
    // 3. 感叹号数量
    val exclamationCount = text.count { it == '!' }
    if (exclamationCount >= 2) {
        return EmotionConfig(EXCITED, 0.7f + exclamationCount * 0.1f)
    }
    
    return null
}
```

### 3.3 语音通话模式修复

#### 3.3.1 方案一: 统一文本处理管道
修改 `VoiceCallScreen.kt`:
```kotlin
// 第189行
playTtsAudio(lastAssistant.content)

// 改为
val processedText = repository.processTextForSpeech(
    lastAssistant.content, 
    characterId
)
playTtsAudio(processedText)
```

新增 `AlinRepository.kt`:
```kotlin
fun processTextForSpeech(rawText: String, characterId: Long): String {
    val character = characterDao.getCharacterById(characterId)
    val voiceStyle = character?.voiceStyle ?: ""
    return buildAudioTagText(rawText, voiceStyle)
}
```

#### 3.3.2 方案二: 集成停顿和情感系统 (推荐)
创建新的文本处理器:
```kotlin
class VoiceMessageProcessor(private val repository: AlinRepository) {
    
    suspend fun process(rawText: String, characterId: Long?): ProcessedVoiceText {
        // 1. 情感推断
        val emotion = inferEmotion(rawText)
        
        // 2. 获取角色语音风格
        val voiceStyle = characterId?.let {
            repository.getCharacter(it)?.voiceStyle
        } ?: ""
        
        // 3. 构建增强文本
        val enhancedText = buildEnhancedAudioText(
            rawText,
            voiceStyle,
            emotion
        )
        
        return ProcessedVoiceText(
            text = enhancedText,
            emotion = emotion,
            estimatedDuration = estimateDuration(enhancedText)
        )
    }
}
```

## 四、具体实现步骤

### 阶段一: 基础停顿增强 (第1-2天)
1. 创建 `PauseType` 枚举
2. 重构 `buildAudioTagText` 中的停顿逻辑
3. 添加可配置的停顿参数
4. 单元测试停顿处理

### 阶段二: 情感系统扩展 (第3-4天)
1. 创建 `EmotionTag` 枚举和配置类
2. 实现 `inferEmotion` 情感推断函数
3. 扩展 `buildAudioTagText` 的情感注入
4. 添加复合情感支持

### 阶段三: 语音通话模式集成 (第5天)
1. 修复 `VoiceCallScreen` 中的文本处理
2. 创建 `VoiceMessageProcessor` 处理器
3. 集成停顿和情感系统
4. 端到端测试

### 阶段四: 用户可配置性 (第6天)
1. 添加用户设置界面
2. 实现停顿风格选择
3. 情感增强开关
4. 预览功能

## 五、数据结构设计

### 5.1 新增配置项
```kotlin
// TtsProvider 配置扩展
data class TtsSettings(
    val pauseEnabled: Boolean = true,
    val pauseStyle: PauseStyle = PauseStyle.NATURAL,
    val emotionEnhancement: Boolean = true,
    val emotionSensitivity: Float = 0.5f,
    val breathPauseEnabled: Boolean = true
)

enum class PauseStyle {
    MINIMAL,    // 最小停顿
    NATURAL,    // 自然停顿 (推荐)
    DRAMATIC,   // 戏剧性停顿
    CUSTOM      // 自定义
}
```

### 5.2 角色配置扩展
```kotlin
// Character 实体扩展
data class CharacterVoiceConfig(
    val voiceStyle: String,           // 现有字段
    val emotionPreference: List<EmotionTag>,  // 角色偏好情感
    val defaultPauseStyle: PauseStyle,        // 角色特色停顿
    val speechRateModifier: Float = 1.0f      // 语速修正
)
```

## 六、兼容性考虑

### 6.1 向后兼容
- 保持现有情感标签 `[笑]` `[叹气]` 等的兼容性
- 默认使用 `NATURAL` 停顿风格,行为接近现有实现
- 所有新功能都有开关控制

### 6.2 TTS引擎适配
```kotlin
// 标记标签到不同引擎的映射
val emotionTagMapping = mapOf(
    "fish" to mapOf(
        "[笑]" to "[laugh]",
        "[叹气]" to "[sigh]",
        // ...
    ),
    "wusheng" to mapOf(
        "[笑]" to "[happy]",
        "[叹气]" to "[sad]",
        // ...
    )
)
```

## 七、测试计划

### 7.1 单元测试
- 停顿处理正确性测试
- 情感推断准确性测试
- 复合情感解析测试

### 7.2 集成测试
- 语音通话模式端到端测试
- 不同TTS引擎兼容性测试
- 性能基准测试 (延迟和资源占用)

### 7.3 用户测试
- 不同语言文本测试
- 边界条件测试 (超长文本、特殊字符)
- 用户反馈收集和迭代

## 八、风险与缓解

### 8.1 风险: TTS引擎不支持复杂标签
**缓解**: 
- 添加标签过滤机制,仅传递引擎支持的标签
- 为每个TTS引擎维护独立的标签映射表

### 8.2 风险: 停顿处理增加延迟
**缓解**:
- 使用异步处理
- 缓存处理结果
- 限制停顿标记数量

### 8.3 风险: 情感推断不准确
**缓解**:
- 提供用户纠正机制
- 允许手动指定情感
- 渐进式学习和优化

## 九、后续优化方向

1. **机器学习情感分析**: 使用ML模型提高情感推断准确率
2. **个性化停顿**: 根据用户偏好学习最佳停顿模式
3. **多语言支持**: 扩展停顿和情感系统支持其他语言
4. **实时预览**: 开发TTS效果实时预览工具

## 十、总结

本方案通过以下核心改进增强仅语音模式的体验:

1. **更自然的停顿**: 从简单的 `...` 延长升级为多层次、情感感知的智能停顿
2. **更丰富的情感**: 从6种基本情感扩展到15+种,并支持复合情感和强度调节
3. **统一的处理管道**: 修复语音通话模式的文本处理缺失,确保所有语音输出都经过优化
4. **高度可配置**: 提供灵活的设置选项,满足不同用户的个性化需求

方案采用渐进式实现策略,确保每个阶段都能交付可用功能,降低风险。
