package com.example.ALin.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ======== 情感深化 ViewModel ========

class EmotionViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _characterId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val anniversaries: StateFlow<List<AnniversaryEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getAnniversaries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val characterDiaries: StateFlow<List<CharacterDiaryEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getCharacterDiaries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val loveTokens: StateFlow<List<LoveTokenEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getLoveTokens(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentQuiz = MutableStateFlow<CompatibilityQuizEntity?>(null)
    val currentQuiz: StateFlow<CompatibilityQuizEntity?> = _currentQuiz.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
    }

    fun addAnniversary(title: String, date: String, type: String, description: String = "", icon: String = "💕") {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.insertAnniversary(AnniversaryEntity(
                characterId = id, title = title, date = date, type = type,
                description = description, icon = icon
            ))
            _message.emit("纪念日已添加")
        }
    }

    fun deleteAnniversary(anniversary: AnniversaryEntity) {
        viewModelScope.launch {
            repository.deleteAnniversary(anniversary)
        }
    }

    fun generateDiary() {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.generateCharacterDiary(id)
            _isLoading.value = false
            if (result.isSuccess) {
                _message.emit("TA 的日记已生成")
            } else {
                _message.emit(result.exceptionOrNull()?.message ?: "生成失败")
            }
        }
    }

    fun deleteDiary(diary: CharacterDiaryEntity) {
        viewModelScope.launch { repository.deleteCharacterDiary(diary) }
    }

    fun loadQuiz() {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val quiz = repository.getOrCreateQuiz(id)
            _currentQuiz.value = quiz
            _isLoading.value = false
        }
    }

    fun submitAnswer(answer: String) {
        val quiz = _currentQuiz.value ?: return
        viewModelScope.launch {
            repository.submitQuizAnswer(quiz, answer)
            _currentQuiz.value = quiz.copy(userAnswer = answer, isCorrect = quiz.correctAnswer == answer)
            if (quiz.correctAnswer == answer) {
                _message.emit("答对了！好感度 +10")
            } else {
                _message.emit("答错了，正确答案是 ${quiz.correctAnswer}")
            }
        }
    }

    fun checkLoveTokens() {
        val id = _characterId.value ?: return
        viewModelScope.launch { repository.checkAndAwardLoveTokens(id) }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return EmotionViewModel(repository) as T
        }
    }
}

// ======== 生活助手 ViewModel ========

class LifeAssistantViewModel(private val repository: AlinRepository) : ViewModel() {

    val habits: StateFlow<List<HabitEntity>> = repository.getActiveHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _habitStreaks = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val habitStreaks: StateFlow<Map<Long, Int>> = _habitStreaks.asStateFlow()

    private val _todayRecords = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val todayRecords: StateFlow<Map<Long, Boolean>> = _todayRecords.asStateFlow()

    private val _characterId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val emotionWeatherHistory: StateFlow<List<EmotionWeatherEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getEmotionWeatherHistory(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    init {
        viewModelScope.launch {
            habits.collect { habitList ->
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val recordMap = mutableMapOf<Long, Boolean>()
                val streakMap = mutableMapOf<Long, Int>()
                habitList.forEach { habit ->
                    val streak = repository.getHabitStreak(habit.id)
                    streakMap[habit.id] = streak
                    recordMap[habit.id] = false
                }
                _habitStreaks.value = streakMap
                _todayRecords.value = recordMap
            }
        }
    }

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
        viewModelScope.launch { repository.recordEmotionWeather(characterId) }
    }

    fun addHabit(name: String, icon: String, color: Long) {
        viewModelScope.launch {
            repository.insertHabit(HabitEntity(name = name, icon = icon, color = color))
            _message.emit("习惯已添加")
        }
    }

    fun checkInHabit(habitId: Long) {
        viewModelScope.launch {
            repository.checkInHabit(habitId)
            _todayRecords.value = _todayRecords.value.toMutableMap().apply { put(habitId, true) }
            val streak = repository.getHabitStreak(habitId)
            _habitStreaks.value = _habitStreaks.value.toMutableMap().apply { put(habitId, streak) }
            _message.emit("打卡成功！连续 $streak 天")
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch { repository.deleteHabit(habit) }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return LifeAssistantViewModel(repository) as T
        }
    }
}

// ======== 聊天增强 ViewModel ========

class ChatEnhanceViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _characterId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val pinnedMessages: StateFlow<List<PinnedMessageEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getPinnedMessages(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val scheduledMessages: StateFlow<List<ScheduledMessageEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getScheduledMessages(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
    }

    fun pinMessage(messageId: Long, content: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.pinMessage(messageId, id, content)
            _message.emit("消息已置顶")
        }
    }

    fun unpinMessage(messageId: Long) {
        viewModelScope.launch {
            repository.unpinMessage(messageId)
            _message.emit("已取消置顶")
        }
    }

    fun scheduleMessage(content: String, scheduledTime: Long, isRecurring: Boolean = false, pattern: String? = null) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.scheduleMessage(ScheduledMessageEntity(
                characterId = id, content = content,
                scheduledTime = scheduledTime,
                isRecurring = isRecurring,
                recurringPattern = pattern
            ))
            _message.emit("定时消息已设置")
        }
    }

    fun cancelScheduledMessage(message: ScheduledMessageEntity) {
        viewModelScope.launch {
            repository.cancelScheduledMessage(message)
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return ChatEnhanceViewModel(repository) as T
        }
    }
}

// ======== 娱乐社交 ViewModel ========

class EntertainmentViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _characterId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val gameScores: StateFlow<List<MiniGameScoreEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getMiniGameScores(it, "RPS") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _rpsResult = MutableStateFlow<Triple<String, String, String>?>(null)
    val rpsResult: StateFlow<Triple<String, String, String>?> = _rpsResult.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
    }

    fun playRPS(playerChoice: String) {
        val id = _characterId.value ?: return
        val choices = listOf("石头", "剪刀", "布")
        val aiChoice = choices.random()

        val result = when {
            playerChoice == aiChoice -> "DRAW"
            (playerChoice == "石头" && aiChoice == "剪刀") ||
            (playerChoice == "剪刀" && aiChoice == "布") ||
            (playerChoice == "布" && aiChoice == "石头") -> "WIN"
            else -> "LOSE"
        }

        _rpsResult.value = Triple(playerChoice, aiChoice, result)

        viewModelScope.launch {
            repository.insertMiniGameScore(MiniGameScoreEntity(
                characterId = id, gameType = "RPS",
                score = if (result == "WIN") 10 else 0,
                result = result,
                details = "玩家:$playerChoice AI:$aiChoice"
            ))
            val msg = when (result) {
                "WIN" -> "你赢了！🎉"
                "LOSE" -> "你输了～ 😜"
                else -> "平局！🤝"
            }
            _message.emit(msg)
        }
    }

    fun clearResult() {
        _rpsResult.value = null
    }

    // ======== 换装系统 ========

    @OptIn(ExperimentalCoroutinesApi::class)
    val outfits: StateFlow<List<CharacterOutfitEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getCharacterOutfits(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun equipOutfit(outfitId: Long) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.equipOutfit(outfitId, id)
            _message.emit("换装成功！")
        }
    }

    fun initOutfits() {
        val id = _characterId.value ?: return
        viewModelScope.launch { repository.initDefaultOutfits(id) }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return EntertainmentViewModel(repository) as T
        }
    }
}

// ======== 消息通知 ViewModel ========

class NotificationViewModel(private val repository: AlinRepository) : ViewModel() {

    private val _filterType = MutableStateFlow<String?>(null)
    val filterType: StateFlow<String?> = _filterType.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEntity>> = _filterType
        .flatMapLatest { type ->
            if (type == null) {
                repository.getAllNotifications()
            } else {
                repository.getNotificationsByType(type)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotifications: StateFlow<List<NotificationEntity>> = repository.getUnreadNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = repository.getUnreadNotificationCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedNotification = MutableStateFlow<NotificationEntity?>(null)
    val selectedNotification: StateFlow<NotificationEntity?> = _selectedNotification.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun setFilterType(type: String?) {
        _filterType.value = type
    }

    fun selectNotification(notification: NotificationEntity?) {
        _selectedNotification.value = notification
    }

    fun markAsRead(notificationId: Long) {
        viewModelScope.launch {
            repository.markNotificationAsRead(notificationId)
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead()
            _message.emit("所有通知已标记为已读")
        }
    }

    fun archiveNotification(notificationId: Long) {
        viewModelScope.launch {
            repository.archiveNotification(notificationId)
            _message.emit("通知已移入归档")
        }
    }

    fun archiveAll() {
        viewModelScope.launch {
            repository.archiveAllNotifications()
            _message.emit("所有通知已归档")
        }
    }

    fun deleteNotification(notification: NotificationEntity) {
        viewModelScope.launch {
            repository.deleteNotification(notification)
            _message.emit("通知已删除")
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            _message.emit("所有通知已清除")
        }
    }

    fun cleanExpired() {
        viewModelScope.launch {
            repository.deleteExpiredNotifications()
        }
    }

    fun createNotification(
        type: String,
        title: String,
        content: String,
        priority: String = "NORMAL",
        characterId: Long? = null
    ) {
        viewModelScope.launch {
            repository.createLocalNotification(type, title, content, priority, characterId)
            _message.emit("新通知已创建")
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return NotificationViewModel(repository) as T
        }
    }
}
