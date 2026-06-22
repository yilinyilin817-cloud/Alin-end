package com.example.ALin.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.ChatMessageEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * 聊天视图模型
 * 管理聊天界面的状态和交互逻辑
 */
class ChatViewModel(private val repository: AlinRepository) : ViewModel() {

    /** 当前选中的角色ID */
    private val _characterId = MutableStateFlow<Long?>(null)

    /** 当前角色信息 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentCharacter: StateFlow<CharacterEntity?> = _characterId
        .filterNotNull()
        .flatMapLatest { id -> repository.getCharacterFlowById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** 是否正在加载 */
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    /** 是否正在流式响应 */
    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    /** 流式响应的文本内容 */
    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    /** 主动问候任务 */
    private var proactiveGreetingJob: kotlinx.coroutines.Job? = null

    /** 当前角色的聊天消息列表 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessageEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { id -> repository.getMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 当前角色进行中的剧本进度（仅包含未完成的） */
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeScenarioProgress: StateFlow<com.example.ALin.data.db.ScenarioProgressEntity?> = _characterId
        .filterNotNull()
        .flatMapLatest { id -> repository.getScenarioProgress(id) }
        .map { list -> list.firstOrNull { !it.isCompleted } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** 剧本悬浮窗的显示状态：展开 / 折叠 / 隐藏 */
    private val _scenarioBarState = MutableStateFlow(ScenarioBarState.EXPANDED)
    val scenarioBarState: StateFlow<ScenarioBarState> = _scenarioBarState.asStateFlow()

    /** 切换悬浮窗的折叠/展开状态 */
    fun toggleScenarioBarCollapsed() {
        _scenarioBarState.value = if (_scenarioBarState.value == ScenarioBarState.EXPANDED) {
            ScenarioBarState.COLLAPSED
        } else {
            ScenarioBarState.EXPANDED
        }
    }

    /** 隐藏悬浮窗（收起为悬浮小按钮） */
    fun hideScenarioBar() {
        _scenarioBarState.value = ScenarioBarState.HIDDEN
    }

    /** 显示悬浮窗（恢复为展开状态） */
    fun showScenarioBar() {
        _scenarioBarState.value = ScenarioBarState.EXPANDED
    }

    /** 推进剧本下一幕 */
    fun advanceScenario(scenarioId: String) {
        val charId = _characterId.value ?: return
        viewModelScope.launch {
            repository.advanceScenario(charId, scenarioId)
        }
    }

    /** 选择剧本分支项 */
    fun selectScenarioChoice(scenarioId: String, choice: com.example.ALin.data.ScenarioChoice) {
        val charId = _characterId.value ?: return
        viewModelScope.launch {
            repository.sendScenarioChoice(charId, scenarioId, choice)
        }
    }

    /** 发送剧本自定义回复 */
    fun sendCustomScenarioReply(scenarioId: String, customText: String) {
        val charId = _characterId.value ?: return
        if (customText.isBlank()) return
        viewModelScope.launch {
            repository.sendCustomScenarioChoice(charId, scenarioId, customText)
        }
    }

    /** 开始剧本 */
    fun startScenario(scenarioId: String) {
        val charId = _characterId.value ?: return
        viewModelScope.launch {
            repository.startScenario(charId, scenarioId)
        }
    }

    /**
     * 设置当前聊天的角色
     * 如果超过6小时未活跃，会触发主动问候
     */
    fun setCharacter(characterId: Long) {
        if (_characterId.value == characterId) return
        _characterId.value = characterId

        proactiveGreetingJob?.cancel()
        proactiveGreetingJob = viewModelScope.launch {
            try {
                val lastActive = repository.getLastActiveTime()
                val now = System.currentTimeMillis()
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(now))
                val lastActiveDay = if (lastActive > 0) {
                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(lastActive))
                } else ""

                val isFirstToday = lastActiveDay != today
                val isLongAbsence = lastActive > 0 && (now - lastActive) > 6 * 3600 * 1000

                // 如果长时间未活跃，触发主动问候
                if (isLongAbsence) {
                    val weather = repository.getRealWeather()
                    val prompt = if (isFirstToday) {
                        "[今天是${today}，这是你今天第一次和用户对话。当前天气：$weather。请根据当前时间、天气主动打个招呼，表达关心或思念，可以自然地提到今天的天气情况。]"
                    } else {
                        "[你已经超过6小时没见到用户了。现在刚看到他上线，当前天气：$weather。请根据当前时间、天气主动打个招呼，表达关心或思念。]"
                    }
                    repository.sendMessage(characterId, prompt, appMode = 0)
                }
                repository.updateLastActiveTime(now)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** 获取消息列表 */
    fun getMessages(characterId: Long): StateFlow<List<ChatMessageEntity>> = messages

    /**
     * 发送消息
     * @param content 消息内容
     * @param appMode 应用模式 (0=伴侣模式, 2=专家模式)
     */
    fun sendMessage(content: String, appMode: Int = 0) {
        val characterId = _characterId.value ?: return
        if (content.isBlank()) return

        // AI 的时间与场景感知注入
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val dayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == java.util.Calendar.SATURDAY || dayOfWeek == java.util.Calendar.SUNDAY
        
        val timeString = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(calendar.time)
        val weekDayStr = when(dayOfWeek) {
            java.util.Calendar.MONDAY -> "周一"
            java.util.Calendar.TUESDAY -> "周二"
            java.util.Calendar.WEDNESDAY -> "周三"
            java.util.Calendar.THURSDAY -> "周四"
            java.util.Calendar.FRIDAY -> "周五"
            java.util.Calendar.SATURDAY -> "周六"
            else -> "周日"
        }

        // 细化场景感知逻辑
        val scenario = when (hour) {
            in 0..4 -> "深夜，正蜷缩在被窝里熟睡，如果被吵醒会有些迷糊。"
            in 5..6 -> if (isWeekend) "清晨，阳光刚洒进窗户，还在半梦半醒地赖床。" else "清晨，闹钟响了，正挣扎着起床洗漱，准备开启忙碌的一天。"
            in 7..8 -> if (isWeekend) "早晨，悠闲地在阳台吹风，或者刚打算去吃个慢节奏的早餐。" else "早晨，正在通勤路上，周围是拥挤的人潮，手里可能拿着早点。"
            in 9..11 -> "上午，正处于全神贯注的学习或工作状态，间歇性地会伸个懒腰。"
            in 12..13 -> "中午，正结束上午的任务，打算吃顿好的或者正准备趴着午睡一会儿。"
            in 14..17 -> "下午，正处于一天中比较漫长的工作/学习时段，可能会想喝杯下午茶提提神。"
            in 18..19 -> if (isWeekend) "傍晚，可能正在外面散步、逛街或者准备和朋友聚餐。" else "傍晚，正处于下班/放学后的放松时刻，或许在回家的路上，期待着晚餐。"
            in 20..22 -> "晚上，是一天中最惬意的私人时间，可能在追剧、听音乐、洗澡，或者只是安静地发呆。"
            in 23..24 -> "深夜，已经躺在了床上，刷着手机，困意渐渐袭来，准备进入梦乡。"
            else -> "此时此刻，正处于日常生活的某个瞬间。"
        }

        // 随机增加一些“当下”的动态感（小动作）
        val miniActions = listOf(
            "刚喝了一口水", "正看着窗外的一只小鸟", "手机电量还剩一半", 
            "手边放着一本还没看完的书", "正在整理桌上的杂物", "刚才不小心打了个哈欠"
        )
        val currentAction = miniActions.random()

        // 构造丰富的隐性提示
        val timePrefix = "【系统环境感知：今天是 $weekDayStr，当前现实时间是 $timeString。你现在的状态是：$scenario 刚才你 $currentAction。请严格结合这些现实时空背景和你的性格设定进行自然回复，不要生硬地复述这些信息，而是将其融入对话中。】\n"

        // 【新增】：检查是否有进行中的剧本，注入剧本上下文
        val scenarioContext = activeScenarioProgress.value?.let { progress ->
            val scenarioDef = com.example.ALin.data.CompanionScenarios.findById(progress.scenarioId)
            val currentAct = scenarioDef?.acts?.getOrNull(progress.currentAct)
            if (currentAct != null) {
                buildString {
                    append("【当前情景剧本：${scenarioDef.title}】\n")
                    if (currentAct.atmosphere.isNotBlank()) append("【当前氛围】：${currentAct.atmosphere}\n")
                    if (currentAct.mood.isNotBlank()) append("【你的心情】：${currentAct.mood}\n")
                    if (currentAct.bgHint.isNotBlank()) append("【场景背景】：${currentAct.bgHint}\n")
                    append("请在回复中维持这个场景设定，除非用户主动提出跳出。")
                }
            } else ""
        } ?: ""

        val finalPrefix = timePrefix + (if (scenarioContext.isNotBlank()) scenarioContext + "\n" else "")

        viewModelScope.launch {
            try {
                _isLoading.value = true
                _isStreaming.value = true
                _streamingText.value = ""
                
                // 自动拼接场景感知前缀发给底层大模型
                repository.sendMessage(characterId, finalPrefix + content, appMode = appMode) { chunk ->
                    _streamingText.value += chunk
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
                _isStreaming.value = false
                _streamingText.value = ""
            }
        }
    }

    fun updateCharacterSettings(
        limit: Int,
        longContext: Boolean,
        backgroundUrl: String? = null,
        opacity: Float = 1f,
        isMuted: Boolean = false,
        coreMemory: String? = null,
        enableVoiceReply: Boolean? = null,
        enableVoiceOnlyMode: Boolean? = null,
        showTimestamp: Boolean? = null,
        enableMultiBubble: Boolean? = null
    ) {
        val character = currentCharacter.value ?: return
        viewModelScope.launch {
            val updated = character.copy(
                contextLimit = limit,
                enableLongContext = longContext,
                chatBackgroundUrl = backgroundUrl,
                chatBackgroundOpacity = opacity,
                isMuted = isMuted,
                coreMemory = coreMemory ?: character.coreMemory,
                enableVoiceReply = enableVoiceReply ?: character.enableVoiceReply,
                enableVoiceOnlyMode = enableVoiceOnlyMode ?: character.enableVoiceOnlyMode,
                showTimestamp = showTimestamp ?: character.showTimestamp,
                enableMultiBubble = enableMultiBubble ?: character.enableMultiBubble
            )
            repository.updateCharacter(updated)
        }
    }

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()

    fun summarizeCoreMemory() {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            _isSummarizing.value = true
            try {
                repository.summarizeCoreMemory(characterId)
            } catch (e: Exception) {
                Log.e("ChatViewModel", "summarizeCoreMemory failed", e)
            } finally {
                _isSummarizing.value = false
            }
        }
    }

    fun clearMessages(characterId: Long) {
        viewModelScope.launch {
            repository.clearMessages(characterId)
        }
    }

    fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        viewModelScope.launch {
            repository.updateCharacterVoiceStyle(characterId, voiceStyle)
        }
    }

    // ======== 引用回复 ========
    private val _quotedMessage = MutableStateFlow<ChatMessageEntity?>(null)
    val quotedMessage: StateFlow<ChatMessageEntity?> = _quotedMessage.asStateFlow()

    fun setQuoteMessage(msg: ChatMessageEntity?) {
        _quotedMessage.value = msg
    }

    fun sendQuotedMessage(content: String) {
        val characterId = _characterId.value ?: return
        if (content.isBlank()) return
        val quoted = _quotedMessage.value
        _quotedMessage.value = null

        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val timeContext = when (hour) {
            in 5..8 -> "清晨，刚起不久"
            in 9..11 -> "上午，正处在学习或工作状态"
            in 12..13 -> "中午，正处于午休或吃饭时间"
            in 14..17 -> "下午，处于工作或学习状态"
            in 18..19 -> "傍晚，下班或放学，吃晚饭"
            in 20..22 -> "晚上，是一天中放松休息和娱乐的时刻"
            in 23..24 -> "深夜，准备休息睡觉了"
            else -> "凌晨夜深人静，这时候应该在熟睡"
        }
        val timeString = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(calendar.time)
        val timePrefix = "【系统环境感知：当前现实时间是 $timeString($timeContext)，请结合你的设定和此时该做的事自然回复。】\n"

        viewModelScope.launch {
            try {
                _isLoading.value = true
                val fullContent = if (quoted != null) {
                    val quoteText = quoted.content.take(50)
                    "[引用 \"$quoteText\"] $content"
                } else content
                repository.sendMessageWithQuote(characterId, timePrefix + fullContent, quoted?.id, quoted?.content?.take(80))
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ======== 删除消息 & 收藏 ========
    fun deleteMessage(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.deleteMessage(message)
        }
    }

    fun toggleFavorite(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.toggleMessageFavorite(message)
        }
    }

    fun pinMessage(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.pinMessage(message.id, message.characterId, message.content)
        }
    }

    fun unpinMessage(message: ChatMessageEntity) {
        viewModelScope.launch {
            repository.unpinMessage(message.id)
        }
    }

    suspend fun isMessagePinned(messageId: Long): Boolean {
        return repository.isMessagePinned(messageId)
    }

    // ======== 聊天记录导出 ========
    private val _exportedText = MutableStateFlow<String?>(null)
    val exportedText: StateFlow<String?> = _exportedText.asStateFlow()

    fun exportChat() {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            _exportedText.value = repository.exportChatToText(characterId)
        }
    }

    fun clearExportedText() {
        _exportedText.value = null
    }

    // ======== 图片发送 ========
    fun sendImage(imageUrl: String) {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            try {
                _isLoading.value = true
                repository.sendImageMessage(characterId, imageUrl)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ======== 记忆相册 ========
    private val _memories = MutableStateFlow<List<com.example.ALin.data.api.MemoryResponse>>(emptyList())
    val memories: StateFlow<List<com.example.ALin.data.api.MemoryResponse>> = _memories.asStateFlow()

    fun fetchMemories() {
        viewModelScope.launch {
            _memories.value = repository.getUserMemories()
        }
    }

    fun pinMilestone(title: String, description: String) {
        val characterId = _characterId.value ?: return
        viewModelScope.launch {
            repository.pinMilestone(characterId, title, description)
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ChatViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

/** 剧本悬浮窗显示状态 */
enum class ScenarioBarState {
    /** 展开：显示完整剧本信息 */
    EXPANDED,
    /** 折叠：单行最小化模式 */
    COLLAPSED,
    /** 隐藏：仅显示一个小的悬浮还原按钮 */
    HIDDEN
}