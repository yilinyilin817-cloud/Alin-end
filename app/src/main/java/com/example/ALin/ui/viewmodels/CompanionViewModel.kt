package com.example.ALin.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.CompanionScenarios
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.RelationshipEventEntity
import com.example.ALin.data.db.ScenarioProgressEntity
import com.example.ALin.data.db.SharedDiaryEntryEntity
import com.example.ALin.data.db.DailyTaskEntity
import com.example.ALin.utils.HolidayInfo
import com.example.ALin.utils.HolidayUtils
import com.example.ALin.utils.ScheduleTemplates
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 伴侣视图模型
 * 管理伴侣模式下的各种功能：每日任务、共同日记、情景剧本、关系事件等
 */
class CompanionViewModel(private val repository: AlinRepository) : ViewModel() {

    /** 当前选中的角色ID */
    private val _characterId = MutableStateFlow<Long?>(null)
    
    /** 今日任务列表 */
    val todayTasks: StateFlow<List<DailyTaskEntity>> = flow {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        repository.refreshDailyTasks(date)
        repository.getDailyTasksForDate(date).collect { emit(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 即将到来的节假日（每小时更新） */
    val upcomingHolidays: StateFlow<List<Pair<HolidayInfo, Int>>> = flow {
        while (true) {
            emit(HolidayUtils.getUpcomingHolidays(14))
            kotlinx.coroutines.delay(3600000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 当前活跃角色 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCharacter: StateFlow<CharacterEntity?> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getCharacterFlowById(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** 关系事件列表 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val relationshipEvents: StateFlow<List<RelationshipEventEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getRelationshipEvents(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 共同日记条目 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val diaryEntries: StateFlow<List<SharedDiaryEntryEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getSharedDiaries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 剧本进度 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val scenarioProgress: StateFlow<List<ScenarioProgressEntity>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getScenarioProgress(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 所有可用剧本 */
    val allScenarios: StateFlow<List<com.example.ALin.data.db.ScenarioEntity>> = flow {
        repository.initializeScenariosIfNeeded()
        repository.getAllScenarios().collect { emit(it) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 剧本静态数据 */
    val scenarios = CompanionScenarios.all

    /** 当前用户是否为VIP */
    val isVip: StateFlow<Boolean> = repository.currentUsername
        .map { repository.isCurrentUserVip() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    private val _isDiaryLoading = MutableStateFlow(false)
    val isDiaryLoading: StateFlow<Boolean> = _isDiaryLoading.asStateFlow()

    fun setCharacter(characterId: Long) {
        _characterId.value = characterId
    }

    fun addDiaryEntry(content: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            _isDiaryLoading.value = true
            val result = repository.addSharedDiaryEntry(id, content)
            _isDiaryLoading.value = false
            if (result.isSuccess) {
                _uiMessage.emit("日记已保存，TA 正在写回应…")
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "保存失败")
            }
        }
    }

    fun startScenario(scenarioId: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val result = repository.startScenario(id, scenarioId)
            if (result.isSuccess) {
                _uiMessage.emit("剧本已开始，去聊天里继续吧")
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "无法开始")
            }
        }
    }

    fun advanceScenario(scenarioId: String) {
        val charId = _characterId.value ?: return
        viewModelScope.launch {
            val result = repository.advanceScenario(charId, scenarioId)
            if (result.isSuccess) {
                val msg = if (result.getOrNull() == "completed") "剧本圆满落幕！" else "已进入下一幕"
                _uiMessage.emit(msg)
            } else {
                _uiMessage.emit(result.exceptionOrNull()?.message ?: "无法推进")
            }
        }
    }

    /** 发送剧本选择（将用户的选择作为消息发送给 AI） */
    fun sendScenarioChoice(scenarioId: String, choice: com.example.ALin.data.ScenarioChoice) {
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

    fun pinMilestone(title: String, description: String) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            repository.pinMilestone(id, title, description)
            _uiMessage.emit("已钉为纪念日")
        }
    }

    fun progressFor(scenarioId: String): ScenarioProgressEntity? =
        scenarioProgress.value.find { it.scenarioId == scenarioId }

    // ======== A1 同步作息 ========

    /** 所有可用的作息模板 */
    val scheduleTemplates = ScheduleTemplates.all

    /** 当前角色与用户的作息重叠分钟数 */
    fun overlapMinutes(): Int {
        val c = activeCharacter.value ?: return 0
        return repository.computeOverlapMinutes(c)
    }

    /** 用户作息(分钟 0-1439) */
    fun userWakeMinutesFlow(characterId: Long): StateFlow<Int> = repository.activeCharacterFlow(characterId)
        .map { it?.userWakeMinutes ?: 7 * 60 + 30 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7 * 60 + 30)

    fun userSleepMinutesFlow(characterId: Long): StateFlow<Int> = repository.activeCharacterFlow(characterId)
        .map { it?.userSleepMinutes ?: 24 * 60 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 24 * 60)

    /** 切换作息同步开关 */
    fun toggleSchedule(enabled: Boolean) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val c = repository.getCharacterById(id) ?: return@launch
            repository.updateCharacter(c.copy(scheduleEnabled = enabled))
            if (enabled) {
                _uiMessage.emit("作息同步已开启，${c.name} 会按节奏陪伴你")
            } else {
                _uiMessage.emit("已关闭作息同步")
            }
        }
    }

    /** 应用作息模板 */
    fun applyScheduleTemplate(templateKey: String) {
        val id = _characterId.value ?: return
        val tpl = ScheduleTemplates.byKey(templateKey)
        viewModelScope.launch {
            val c = repository.getCharacterById(id) ?: return@launch
            repository.updateCharacter(
                c.copy(
                    scheduleTemplate = tpl.key,
                    scheduleWakeMinutes = tpl.wakeMinutes,
                    scheduleSleepMinutes = tpl.sleepMinutes,
                    scheduleEnabled = true
                )
            )
            _uiMessage.emit("已应用「${tpl.displayName}」作息：${tpl.wakeTime} 起，${tpl.sleepTime} 睡")
        }
    }

    /** 自定义作息时间 */
    fun setScheduleTimes(wakeMinutes: Int, sleepMinutes: Int) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val c = repository.getCharacterById(id) ?: return@launch
            repository.updateCharacter(
                c.copy(
                    scheduleWakeMinutes = wakeMinutes.coerceIn(0, 1440),
                    scheduleSleepMinutes = sleepMinutes.coerceIn(0, 1440),
                    scheduleEnabled = true
                )
            )
        }
    }

    /** 切换反向提醒 */
    fun toggleScheduleRemind(enabled: Boolean) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val c = repository.getCharacterById(id) ?: return@launch
            repository.updateCharacter(c.copy(scheduleRemindEnabled = enabled))
        }
    }

    /** 切换共眠联动 */
    fun toggleSleepLink(enabled: Boolean) {
        val id = _characterId.value ?: return
        viewModelScope.launch {
            val c = repository.getCharacterById(id) ?: return@launch
            repository.updateCharacter(c.copy(sleepLinkEnabled = enabled))
        }
    }

    /** 近 7 天共处分钟数 */
    val recentCohabitMinutes: StateFlow<List<Pair<String, Int>>> = _characterId
        .filterNotNull()
        .flatMapLatest { repository.getRecentCohabitMinutes(it, days = 7) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CompanionViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CompanionViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
