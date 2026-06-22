package com.example.ALin.ui.viewmodels

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ALin.R
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.db.AIModelEntity
import com.example.ALin.data.db.CharacterEntity
import com.example.ALin.data.db.CharacterSkillEntity
import com.example.ALin.data.db.CharacterTemplateEntity
import com.example.ALin.data.db.MomentEntity
import com.example.ALin.data.db.PersonalityTagEntity
import com.example.ALin.data.db.ProviderEntity
import com.example.ALin.data.db.PromptTemplateEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ProviderViewModel(application: Application, private val repository: AlinRepository) : AndroidViewModel(application) {

    val allProviders: StateFlow<List<ProviderEntity>> = repository.allProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getModelsByProvider(providerId: Long) = repository.getModelsByProvider(providerId)

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    fun saveProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            try {
                if (provider.id == 0L) {
                    repository.insertProvider(provider)
                } else {
                    repository.updateProvider(provider)
                }
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_provider_saved)))

                val updatedProviders = repository.allProviders.first()
                val savedProvider = updatedProviders.find { it.name == provider.name && it.baseUrl == provider.baseUrl }

                savedProvider?.let {
                    val result = repository.syncModels(it)
                    if (result.isSuccess) {
                        _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_models_synced)))
                    } else {
                        _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_sync_failed, result.exceptionOrNull()?.message ?: "")))
                    }
                }
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_save_error, e.message ?: "")))
            }
        }
    }

    fun testProvider(providerId: Long) {
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowSnackbar("正在连接并发送测试消息..."))
            try {
                repository.sendMessage(1L, "Connection Test: Hello!")
                _uiEvent.emit(UiEvent.ShowSnackbar("测试成功：消息已成功送达模型"))
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowSnackbar("测试失败: ${e.message}"))
            }
        }
    }

    fun syncModels(provider: ProviderEntity) {
        viewModelScope.launch {
            val result = repository.syncModels(provider)
            if (result.isSuccess) {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_models_synced)))
            } else {
                _uiEvent.emit(UiEvent.ShowSnackbar(getApplication<Application>().getString(R.string.msg_sync_failed, result.exceptionOrNull()?.message ?: "")))
            }
        }
    }

    // --- 本地模型管理 ---
    val localModelReady: StateFlow<Boolean> = flow {
        while(true) {
            emit(repository.localModelManager.isModelReady())
            kotlinx.coroutines.delay(2000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.localModelManager.isModelReady())

    val downloadProgress = repository.localModelManager.downloadProgress
    val isDownloading = repository.localModelManager.isDownloading
    val downloadStatus = repository.localModelManager.downloadStatus
    val useLocalLLM = repository.useLocalLLM

    val availableModels: List<com.example.ALin.data.ModelSpec> = repository.localModelManager.availableModels
    val currentModel: StateFlow<com.example.ALin.data.ModelSpec> = repository.localModelManager.currentModel
    val currentDownloadSource: StateFlow<com.example.ALin.data.ModelDownloadSource> = repository.localModelManager.currentSource
    val downloadedFileNames: StateFlow<Set<String>> = repository.localModelManager.downloadedFileNames
    val engineStatus = repository.gemmaLocalService.engineStatus
    val engineErrorMessage = repository.gemmaLocalService.errorMessage

    init {
        // 视图模型初始化时刷新一次磁盘上的模型列表
        repository.localModelManager.refreshDownloadedFiles()
    }

    fun refreshLocalModelList() {
        repository.localModelManager.refreshDownloadedFiles()
    }

    fun selectLocalModel(modelId: String) {
        repository.localModelManager.selectModel(modelId)
    }

    fun selectLocalSource(source: com.example.ALin.data.ModelDownloadSource) {
        repository.localModelManager.selectSource(source)
    }

    fun setLocalCustomSourceActive(active: Boolean) {
        repository.localModelManager.setCustomSourceActive(active)
    }

    fun isLocalCustomSourceActive(): Boolean = repository.localModelManager.isCustomSourceActive()

    /**
     * 启动模型下载的 Foreground Service。
     * @param modelId  要下载的模型 ID（默认沿用当前选中的）
     * @param customUrl 仅在自定义 URL 模式下使用
     */
    fun downloadLocalModel(modelId: String? = null, customUrl: String? = null) {
        val intent = android.content.Intent(getApplication(), com.example.ALin.data.DownloadService::class.java).apply {
            if (!modelId.isNullOrBlank()) putExtra(com.example.ALin.data.DownloadService.EXTRA_MODEL_ID, modelId)
            if (customUrl != null) putExtra(com.example.ALin.data.DownloadService.EXTRA_CUSTOM_URL, customUrl)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    fun stopLocalModelDownload() {
        repository.localModelManager.stopDownload()
    }

    fun deleteLocalModel() {
        repository.localModelManager.deleteModel()
    }

    fun setUseLocalLLM(enabled: Boolean) {
        repository.setUseLocalLLM(enabled)
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
    }

    class Factory(private val application: Application, private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProviderViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return ProviderViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class CharacterViewModel(private val repository: AlinRepository) : ViewModel() {

    val allCharacters: StateFlow<List<CharacterEntity>> = repository.allCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProviders = repository.allProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ======== 技能系统 ========
    private val _selectedCharacterId = MutableStateFlow(0L)
    val selectedCharacterId: StateFlow<Long> = _selectedCharacterId

    val characterSkills: StateFlow<List<CharacterSkillEntity>> = _selectedCharacterId.flatMapLatest { id ->
        if (id > 0) repository.getCharacterSkills(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val skillCategories: StateFlow<List<String>> = _selectedCharacterId.flatMapLatest { id ->
        if (id > 0) repository.getSkillCategories(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ======== 性格标签 ========
    val personalityTags: StateFlow<List<PersonalityTagEntity>> = _selectedCharacterId.flatMapLatest { id ->
        if (id > 0) repository.getPersonalityTags(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ======== 角色模板 ========
    val allTemplates: StateFlow<List<CharacterTemplateEntity>> = repository.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ======== 提示词模板 ========
    val allPromptTemplates: StateFlow<List<PromptTemplateEntity>> = repository.getAllPromptTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedCharacter(characterId: Long) {
        _selectedCharacterId.value = characterId
    }

    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>> {
        return repository.getModelsByProvider(providerId)
    }

    fun saveCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            if (character.id == 0L) {
                repository.insertCharacter(character)
            } else {
                repository.updateCharacter(character)
            }
        }
    }

    fun selectCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.setActiveCharacter(character.id)
        }
    }

    fun deleteCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.deleteCharacter(character)
        }
    }

    fun updateCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.updateCharacter(character)
        }
    }

    // ======== 技能管理 ========

    fun addSkill(skill: CharacterSkillEntity) {
        viewModelScope.launch { repository.insertSkill(skill) }
    }

    fun updateSkill(skill: CharacterSkillEntity) {
        viewModelScope.launch { repository.updateSkill(skill) }
    }

    fun deleteSkill(skill: CharacterSkillEntity) {
        viewModelScope.launch { repository.deleteSkill(skill) }
    }

    fun triggerSkill(skillId: Long, characterId: Long, triggerType: String) {
        viewModelScope.launch { repository.triggerSkill(skillId, characterId, triggerType) }
    }

    // ======== 性格标签管理 ========

    fun addPersonalityTag(tag: PersonalityTagEntity) {
        viewModelScope.launch { repository.insertPersonalityTag(tag) }
    }

    fun updatePersonalityTag(tag: PersonalityTagEntity) {
        viewModelScope.launch { repository.updatePersonalityTag(tag) }
    }

    fun deletePersonalityTag(tag: PersonalityTagEntity) {
        viewModelScope.launch { repository.deletePersonalityTag(tag) }
    }

    // ======== 模板管理 ========

    fun createFromTemplate(templateId: Long, name: String, avatarUrl: String? = null) {
        viewModelScope.launch { repository.createCharacterFromTemplate(templateId, name, avatarUrl) }
    }

    fun exportCharacter(character: CharacterEntity): String {
        return repository.exportCharacterConfig(character)
    }

    fun importCharacter(json: String) {
        viewModelScope.launch { repository.importCharacterFromJson(json) }
    }

    // ======== 提示词模板 ========

    fun addPromptTemplate(template: PromptTemplateEntity) {
        viewModelScope.launch { repository.insertPromptTemplate(template) }
    }

    fun updatePromptTemplate(template: PromptTemplateEntity) {
        viewModelScope.launch { repository.updatePromptTemplate(template) }
    }

    fun deletePromptTemplate(template: PromptTemplateEntity) {
        viewModelScope.launch { repository.deletePromptTemplate(template) }
    }

    fun initBuiltInTemplates() {
        viewModelScope.launch { repository.initBuiltInTemplates() }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CharacterViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CharacterViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// 【注意】：ChatViewModel 已经被移除了，因为它现在独立存在于 ChatViewModel.kt 文件中

class MomentViewModel(private val repository: AlinRepository) : ViewModel() {
    val allMoments: StateFlow<List<MomentEntity>> = repository.allMoments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCharacters = repository.allCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getComments(momentId: Long) = repository.getCommentsByMoment(momentId)

    fun toggleLike(momentId: Long) {
        viewModelScope.launch { repository.toggleLike(momentId) }
    }

    fun addComment(momentId: Long, content: String) {
        viewModelScope.launch { repository.addComment(momentId, content) }
    }

    fun replyComment(momentId: Long, content: String, replyToId: Long, replyToName: String) {
        viewModelScope.launch { repository.addComment(momentId, content, replyToId = replyToId, replyToName = replyToName) }
    }

    fun likeComment(commentId: Long) {
        viewModelScope.launch { repository.likeComment(commentId) }
    }

    fun deleteMoment(momentId: Long) {
        viewModelScope.launch { repository.deleteMoment(momentId) }
    }

    fun postUserMoment(content: String) {
        viewModelScope.launch {
            try {
                repository.postUserMoment(content)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun generateMoment(characterId: Long) {
        viewModelScope.launch { repository.generateMoment(characterId) }
    }

    fun updateMomentBackground(characterId: Long, url: String) {
        viewModelScope.launch {
            val character = repository.getCharacterById(characterId) ?: return@launch
            repository.updateCharacter(character.copy(momentBackgroundUrl = url))
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MomentViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MomentViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class UserViewModel(private val repository: AlinRepository) : ViewModel() {
    val username: StateFlow<String> = repository.currentUsername

    private val _vipStatus = MutableStateFlow<com.example.ALin.data.api.VipStatusResponse?>(null)
    val vipStatus: StateFlow<com.example.ALin.data.api.VipStatusResponse?> = _vipStatus.asStateFlow()

    private val _pointsInfo = MutableStateFlow<com.example.ALin.data.api.PointsInfoResponse?>(null)
    val pointsInfo: StateFlow<com.example.ALin.data.api.PointsInfoResponse?> = _pointsInfo.asStateFlow()

    private val _checkinStatus = MutableStateFlow<com.example.ALin.data.api.CheckinStatusResponse?>(null)
    val checkinStatus: StateFlow<com.example.ALin.data.api.CheckinStatusResponse?> = _checkinStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message = _message.asSharedFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _countdown = MutableStateFlow(0)
    val countdown: StateFlow<Int> = _countdown.asStateFlow()

    private val _isSendingCode = MutableStateFlow(false)
    val isSendingCode: StateFlow<Boolean> = _isSendingCode.asStateFlow()

    val isRealtimeBackup = repository.isRealtimeBackup
    val isAutoBackup = repository.isAutoBackup
    
    val userLevel = repository.userLevel
    val userExp = repository.userExp

    fun setRealtimeBackup(enabled: Boolean) {
        repository.setRealtimeBackup(enabled)
    }

    fun setAutoBackup(enabled: Boolean) {
        repository.setAutoBackup(enabled)
    }

    init {
        viewModelScope.launch {
            username.collect { name ->
                _isLoggedIn.value = name != "alin_user_default"
                if (_isLoggedIn.value) {
                    refreshUserInfo()
                }
            }
        }
    }

    fun login(user: String, pass: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.login(com.example.ALin.data.api.LoginRequest(user, pass))
            if (result.isSuccess) {
                _message.emit("登录成功")
            } else {
                _message.emit("登录失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun register(user: String, pass: String, email: String, code: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.register(com.example.ALin.data.api.RegisterRequest(user, pass, email, code))
            if (result.isSuccess) {
                _message.emit("注册成功，请登录")
            } else {
                _message.emit("注册失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun sendVerificationCode(email: String) {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            viewModelScope.launch { _message.emit("请输入有效的邮箱地址") }
            return
        }
        
        viewModelScope.launch {
            _isSendingCode.value = true
            val result = repository.sendEmailCode(email)
            if (result.isSuccess) {
                _message.emit("验证码已发送")
                startCountdown()
            } else {
                _message.emit("发送失败: ${result.exceptionOrNull()?.message}")
            }
            _isSendingCode.value = false
        }
    }

    fun sendResetPasswordCode(email: String, onSuccess: () -> Unit) {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            viewModelScope.launch { _message.emit("请输入有效的邮箱地址") }
            return
        }

        viewModelScope.launch {
            _isSendingCode.value = true
            val result = repository.sendResetCode(email)
            if (result.isSuccess) {
                _message.emit("重置码已发送")
                startCountdown()
                onSuccess()
            } else {
                _message.emit("发送失败: ${result.exceptionOrNull()?.message}")
            }
            _isSendingCode.value = false
        }
    }

    fun resetPassword(email: String, code: String, newPass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.resetPassword(com.example.ALin.data.api.ResetPasswordRequest(email, code, newPass))
            if (result.isSuccess) {
                _message.emit("密码已重置，请登录")
                onSuccess()
            } else {
                _message.emit("重置失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    private fun startCountdown() {
        viewModelScope.launch {
            _countdown.value = 60
            while (_countdown.value > 0) {
                delay(1000)
                _countdown.value -= 1
            }
        }
    }

    fun logout() {
        repository.logout()
    }

    fun refreshUserInfo() {
        viewModelScope.launch {
            _isLoading.value = true
            val user = username.value

            val vipResult = repository.getVipStatus(user)
            if (vipResult.isSuccess) {
                _vipStatus.value = vipResult.getOrNull()
                vipResult.getOrNull()?.let { repository.updateCachedVipLevel(it.vipLevel) }
            }

            val pointsResult = repository.getUserPoints(user)
            if (pointsResult.isSuccess) _pointsInfo.value = pointsResult.getOrNull()

            val checkinResult = repository.getCheckinStatus(user)
            if (checkinResult.isSuccess) _checkinStatus.value = checkinResult.getOrNull()

            _isLoading.value = false
        }
    }

    fun checkin() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.checkin(username.value)
            if (result.isSuccess) {
                val response = result.getOrThrow()
                _message.emit(response.message)
                refreshUserInfo()
            } else {
                _message.emit("签到失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun redeemCode(code: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.redeemCode(username.value, code)
            if (result.isSuccess) {
                val response = result.getOrThrow()
                _message.emit(response.message)
                if (response.success) refreshUserInfo()
            } else {
                _message.emit("兑换失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun getRechargeUrl(onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.getRechargeUrl(username.value)
            if (result.isSuccess) {
                onSuccess(result.getOrThrow())
            } else {
                _message.emit("获取充值链接失败: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun uploadChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.uploadChatCloud(username.value)
            if (result.isSuccess) {
                _message.emit("聊天记录上传成功: ${result.getOrThrow().message}")
            } else {
                _message.emit("上传失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun downloadChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.downloadChatCloud(username.value)
            if (result.isSuccess) {
                _message.emit("聊天记录下载成功，同步了 ${result.getOrThrow()} 条消息")
            } else {
                _message.emit("下载失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun deleteCloudChat() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteCloudChat(username.value)
            if (result.isSuccess) {
                _message.emit("云端聊天记录已清空")
            } else {
                _message.emit("清空失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun uploadMoments() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.uploadMomentsCloud(username.value)
            if (result.isSuccess) {
                _message.emit("朋友圈上传成功: ${result.getOrThrow().message}")
            } else {
                _message.emit("上传失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun downloadMoments() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.downloadMomentsCloud(username.value)
            if (result.isSuccess) {
                _message.emit("朋友圈同步成功")
            } else {
                _message.emit("同步失败: ${result.exceptionOrNull()?.message}")
            }
            _isLoading.value = false
        }
    }

    fun sendGift(characterId: Long, giftName: String, points: Int, affinityGain: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.sendGift(characterId, giftName, points, affinityGain)
            if (result.isSuccess) {
                _message.emit("赠送成功！好感度 +$affinityGain")
                refreshUserInfo() // Refresh points
            } else {
                _message.emit(result.exceptionOrNull()?.message ?: "赠送失败")
            }
            _isLoading.value = false
        }
    }

    fun getAffinityTitle(affinity: Int) = repository.getAffinityTitle(affinity)
    fun getAffinityLevel(affinity: Int) = repository.getAffinityLevel(affinity)

    // --- Daily Tasks ---
    private val _dailyTasks = MutableStateFlow<List<com.example.ALin.data.api.TaskStatusResponse>>(emptyList())
    val dailyTasks: StateFlow<List<com.example.ALin.data.api.TaskStatusResponse>> = _dailyTasks.asStateFlow()

    fun fetchDailyTasks() {
        viewModelScope.launch {
            _dailyTasks.value = repository.getDailyTasks()
        }
    }

    fun completeTask(taskId: String) {
        viewModelScope.launch {
            repository.completeTask(taskId)
            fetchDailyTasks()
        }
    }

    fun claimTaskPoints(taskId: String) {
        viewModelScope.launch {
            val result = repository.claimTaskPoints(taskId)
            if (result.isSuccess) {
                _message.emit("成功领取积分！")
                fetchDailyTasks()
                refreshUserInfo()
            }
        }
    }

    // --- Achievements ---
    private val _achievements = MutableStateFlow<List<com.example.ALin.data.api.AchievementResponse>>(emptyList())
    val achievements: StateFlow<List<com.example.ALin.data.api.AchievementResponse>> = _achievements.asStateFlow()

    fun fetchAchievements() {
        viewModelScope.launch {
            _achievements.value = repository.getUserAchievements()
        }
    }

    fun exchangePoints(points: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.exchangePointsForExp(points)
            if (result.isSuccess) {
                _message.emit("兑换成功，Exp +${points * 10}")
                refreshUserInfo()
            } else {
                _message.emit(result.exceptionOrNull()?.message ?: "兑换失败")
            }
            _isLoading.value = false
        }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UserViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return UserViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// ================= 全局个性化 MainViewModel =================
class MainViewModel(application: Application, private val repository: AlinRepository) : AndroidViewModel(application), SensorEventListener {
    private val prefs = application.getSharedPreferences("alin_main_prefs", Context.MODE_PRIVATE)
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val _sensorX = mutableFloatStateOf(0f)
    val sensorX: State<Float> = _sensorX
    private val _sensorY = mutableFloatStateOf(0f)
    val sensorY: State<Float> = _sensorY

    private val _parallaxEnabled = mutableStateOf(prefs.getBoolean("parallax_enabled", true))
    val parallaxEnabled: State<Boolean> = _parallaxEnabled

    fun setParallaxEnabled(enabled: Boolean) {
        _parallaxEnabled.value = enabled
        prefs.edit().putBoolean("parallax_enabled", enabled).apply()
        if (!enabled) {
            _sensorX.floatValue = 0f
            _sensorY.floatValue = 0f
        }
    }

    // ================ v2.1 Sprint 1.F: TTS 引擎切换状态 ================
    private val _activeTtsEngineId = mutableStateOf<String?>(
        prefs.getString("active_tts_engine_id", null)
    )
    val activeTtsEngineId: String? get() = _activeTtsEngineId.value

    private val _isTtsPickerVisible = mutableStateOf(false)
    val isTtsPickerVisible: Boolean get() = _isTtsPickerVisible.value

    fun setActiveTtsEngine(engineId: String?) {
        _activeTtsEngineId.value = engineId
        prefs.edit().putString("active_tts_engine_id", engineId).apply()
        // 同步通知 router（router 自己也会读 SharedPreferences 兜底）
        try {
            val router = repository.ttsEngineRouter
            if (engineId == null) router.selectLegacy() else router.selectEngine(engineId)
        } catch (e: Exception) {
            // router 还未初始化（早期）—— 忽略，下次调用会重新读 prefs
        }
    }

    fun showTtsEnginePicker() {
        _isTtsPickerVisible.value = true
    }

    fun hideTtsEnginePicker() {
        _isTtsPickerVisible.value = false
    }

    private var lastSensorEmitMs = 0L

    init {
        rotationSensor?.let {
            // SENSOR_DELAY_UI 比 GAME 频率更低，平衡流畅度与功耗，减少主线程重组压力
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!_parallaxEnabled.value) return
        try {
            val now = System.currentTimeMillis()
            // 进一步节流：至少间隔 60ms 触发一次重组 (约 16fps，对视差背景足够)
            if (now - lastSensorEmitMs < 60L) return
            if (event?.sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val roll = orientation[2].coerceIn(-0.5f, 0.5f)
                val pitch = orientation[1].coerceIn(-0.4f, 0.4f)
                // 低通滤波，减少抖动与重组次数
                val smoothX = _sensorX.floatValue * 0.82f + roll * 0.18f
                val smoothY = _sensorY.floatValue * 0.82f + pitch * 0.18f
                if (kotlin.math.abs(smoothX - _sensorX.floatValue) > 0.008f ||
                    kotlin.math.abs(smoothY - _sensorY.floatValue) > 0.008f
                ) {
                    _sensorX.floatValue = smoothX
                    _sensorY.floatValue = smoothY
                    lastSensorEmitMs = now
                }
            }
        } catch (_: Exception) {
            // Ignore sensor errors to avoid crashes
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }

    private val _userAvatarPath = mutableStateOf<String?>(prefs.getString("userAvatar", null))
    val userAvatarPath: State<String?> = _userAvatarPath
    fun setUserAvatar(path: String?) {
        _userAvatarPath.value = path
        prefs.edit().putString("userAvatar", path).apply()
    }

    private val _chatBackgroundPath = mutableStateOf<String?>(prefs.getString("chatBg", null))
    val chatBackgroundPath: State<String?> = _chatBackgroundPath
    fun setChatBackground(path: String?) {
        _chatBackgroundPath.value = path
        prefs.edit().putString("chatBg", path).apply()
    }

    private val _momentsBackgroundPath = mutableStateOf<String?>(prefs.getString("momentsBg", null))
    val momentsBackgroundPath: State<String?> = _momentsBackgroundPath
    fun setMomentsBackground(path: String?) {
        _momentsBackgroundPath.value = path
        prefs.edit().putString("momentsBg", path).apply()
    }

    private val _splashBackgroundPath = mutableStateOf<String?>(prefs.getString("splashBg", null))
    val splashBackgroundPath: State<String?> = _splashBackgroundPath
    fun setSplashBackground(path: String?) {
        _splashBackgroundPath.value = path
        prefs.edit().putString("splashBg", path).apply()
    }

    private val _chatBackgroundOpacity = mutableFloatStateOf(prefs.getFloat("chatOpacity", 0.7f))
    val chatBackgroundOpacity: State<Float> = _chatBackgroundOpacity
    fun setChatBackgroundOpacity(opacity: Float) {
        _chatBackgroundOpacity.floatValue = opacity
        prefs.edit().putFloat("chatOpacity", opacity).apply()
    }

    private val _bubbleStyle = mutableIntStateOf(prefs.getInt("bubbleStyle", if (prefs.getBoolean("streamer", true)) 1 else 0))
    val bubbleStyle: State<Int> = _bubbleStyle

    val enableStreamerBubble = derivedStateOf { _bubbleStyle.intValue > 0 }

    fun setBubbleStyle(style: Int) {
        _bubbleStyle.intValue = style
        prefs.edit().putInt("bubbleStyle", style).apply()
        prefs.edit().putBoolean("streamer", style > 0).apply()
    }

    private val _enableParticles = mutableStateOf(prefs.getBoolean("particles", true))
    val enableParticles: State<Boolean> = _enableParticles
    fun setParticles(enable: Boolean) {
        _enableParticles.value = enable
        prefs.edit().putBoolean("particles", enable).apply()
    }

    // Particle density: 0=low (30), 1=medium (50), 2=high (80)
    private val _particleDensity = mutableIntStateOf(prefs.getInt("particleDensity", 1))
    val particleDensity: State<Int> = _particleDensity
    fun setParticleDensity(density: Int) {
        _particleDensity.intValue = density.coerceIn(0, 2)
        prefs.edit().putInt("particleDensity", density.coerceIn(0, 2)).apply()
    }

    fun getParticleCount(): Int = when (_particleDensity.intValue) {
        0 -> 30
        1 -> 50
        2 -> 80
        else -> 50
    }

    // Theme selection (VIP exclusive themes)
    private val _themeId = mutableIntStateOf(prefs.getInt("themeId", 0))
    val themeId: State<Int> = _themeId
    fun setThemeId(id: Int) {
        _themeId.intValue = id
        prefs.edit().putInt("themeId", id).apply()
    }

    // Dark mode: 0=跟随系统, 1=浅色, 2=深色
    private val _darkMode = mutableIntStateOf(prefs.getInt("darkMode", 0))
    val darkMode: State<Int> = _darkMode
    fun setDarkMode(mode: Int) {
        _darkMode.intValue = mode
        prefs.edit().putInt("darkMode", mode).apply()
    }

    // Bubble style range extended
    private val _enableReadReceipt = mutableStateOf(prefs.getBoolean("readReceipt", false))
    val enableReadReceipt: State<Boolean> = _enableReadReceipt
    fun setReadReceipt(enable: Boolean) {
        _enableReadReceipt.value = enable
        prefs.edit().putBoolean("readReceipt", enable).apply()
    }

    // --- App Mode Switching (Ai-1 v3.0 Engine) ---
    // 0 = COMPANION (Default), 2 = EXPERT
    private val _appMode = mutableIntStateOf(prefs.getInt("appMode", 0))
    val appMode: State<Int> = _appMode

    fun setAppMode(mode: Int) {
        _appMode.intValue = mode
        prefs.edit().putInt("appMode", mode).apply()
    }

    class Factory(private val application: Application, private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MainViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class TtsProviderViewModel(private val repository: AlinRepository) : ViewModel() {
    val allTtsProviders: StateFlow<List<com.example.ALin.data.db.TtsProviderEntity>> = repository.allTtsProviders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncStatus = MutableStateFlow("")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    fun saveTtsProvider(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch { repository.saveTtsProvider(provider) }
    }

    fun deleteTtsProvider(provider: com.example.ALin.data.db.TtsProviderEntity) {
        viewModelScope.launch { repository.deleteTtsProvider(provider) }
    }

    fun syncVoices(provider: com.example.ALin.data.db.TtsProviderEntity, onResult: ((Long, List<Pair<String, String>>, List<String>) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                _syncStatus.value = "正在同步语音与模型列表..."
                val voices = repository.syncTtsVoices(provider)
                val models = repository.syncTtsModels(provider)

                if (voices.isNotEmpty() || models.isNotEmpty()) {
                    val voicesJson = voices.joinToString(",") { "${it.voice_id}:${it.name}" }
                    val modelsJson = models.joinToString(",")

                    val toSave = provider.copy(
                        availableVoices = voicesJson,
                        availableModels = modelsJson
                    )
                    val savedId = repository.saveTtsProvider(toSave)
                    val voicePairs = voices.map { it.voice_id to it.name }
                    _syncStatus.value = "同步成功：${voices.size}个语音，${models.size}个模型"
                    onResult?.invoke(savedId, voicePairs, models)
                } else {
                    _syncStatus.value = "同步失败，请检查服务商配置"
                }
            } catch (e: Exception) {
                _syncStatus.value = "同步出错: ${e.message}"
            }
            kotlinx.coroutines.delay(3000)
            _syncStatus.value = ""
        }
    }

    fun getAvailableModels(provider: com.example.ALin.data.db.TtsProviderEntity): List<String> {
        if (provider.availableModels.isBlank()) return emptyList()
        return provider.availableModels.split(",").filter { it.isNotBlank() }
    }

    fun getAvailableVoices(provider: com.example.ALin.data.db.TtsProviderEntity): List<Pair<String, String>> {
        if (provider.availableVoices.isBlank()) return emptyList()
        return provider.availableVoices.split(",").mapNotNull {
            val parts = it.split(":", limit = 2)
            if (parts.size == 2) Pair(parts[0], parts[1]) else null
        }
    }

    private var mediaPlayer: android.media.MediaPlayer? = null

    fun testTts(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val provider = repository.getActiveTtsProvider()
            val volume = provider?.volume?.toFloat() ?: 1.0f
            val file = repository.generateSpeech("你好，这是语音测试。")
            if (file != null) {
                try {
                    mediaPlayer?.release()
                    mediaPlayer = android.media.MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setVolume(volume, volume)
                        prepare()
                        start()
                        setOnCompletionListener { 
                            it.release()
                            if (mediaPlayer == it) mediaPlayer = null
                            file.delete() 
                        }
                    }
                    onResult(true, "语音生成成功，时长 ${file.length() / 1024}KB")
                } catch (e: Exception) {
                    onResult(false, "播放失败: ${e.message}")
                    file.delete()
                }
            } else {
                onResult(false, "语音生成失败，请检查配置")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun updateCharacterVoiceStyle(characterId: Long, voiceStyle: String) {
        viewModelScope.launch { repository.updateCharacterVoiceStyle(characterId, voiceStyle) }
    }

    class Factory(private val repository: AlinRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TtsProviderViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return TtsProviderViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

class VoiceCallViewModel(
    private val repository: AlinRepository,
    private val appContext: android.content.Context
) : ViewModel() {

    enum class CallState { IDLE, LISTENING, PROCESSING, THINKING, SPEAKING }

    data class CallMessage(
        val role: String, // "user" or "assistant"
        val content: String,
        val timestamp: Long = System.currentTimeMillis(),
        val emotion: String? = null // 情感标签
    )

    private val _callState = MutableStateFlow(CallState.IDLE)
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private val _currentSubtitle = MutableStateFlow("")
    val currentSubtitle: StateFlow<String> = _currentSubtitle.asStateFlow()

    private val _callHistory = MutableStateFlow<List<CallMessage>>(emptyList())
    val callHistory: StateFlow<List<CallMessage>> = _callHistory.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    // VAD 概率（用于 UI 显示）
    private val _vadProbability = MutableStateFlow(0f)
    val vadProbability: StateFlow<Float> = _vadProbability.asStateFlow()

    // 情感识别结果
    private val _currentEmotion = MutableStateFlow<com.example.ALin.data.voicecall.EmotionResult?>(null)
    val currentEmotion: StateFlow<com.example.ALin.data.voicecall.EmotionResult?> = _currentEmotion.asStateFlow()

    // 管线状态
    private val _pipelineState = MutableStateFlow<com.example.ALin.data.voicecall.PipelineState?>(null)
    val pipelineState: StateFlow<com.example.ALin.data.voicecall.PipelineState?> = _pipelineState.asStateFlow()

    // 错误信息
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var currentCharacterId: Long = 0L
    private var pipeline: com.example.ALin.data.voicecall.VoiceCallPipeline? = null
    private var eventCollectionJob: kotlinx.coroutines.Job? = null

    fun setCharacter(characterId: Long) {
        currentCharacterId = characterId
    }

    /**
     * 初始化管线
     * v4.4 修复：先释放旧管线再创建新的，避免重复初始化导致资源泄漏和状态混乱
     */
    suspend fun initializePipeline(): Boolean {
        // 释放旧管线（如果存在）
        pipeline?.release()
        pipeline = null
        eventCollectionJob?.cancel()
        eventCollectionJob = null

        pipeline = com.example.ALin.data.voicecall.VoiceCallPipeline(appContext, repository)
        val success = pipeline?.initialize(currentCharacterId) ?: false

        if (success) {
            // 收集管线事件
            eventCollectionJob = viewModelScope.launch {
                pipeline?.events?.collect { event ->
                    handlePipelineEvent(event)
                }
            }
        } else {
            _errorMessage.value = "语音通话初始化失败，请检查模型是否已下载"
        }

        return success
    }

    /**
     * 开始通话
     * v4.4 修复：检查 pipeline 是否已初始化，避免未初始化时点击按钮无反应
     */
    fun startCall() {
        if (_callState.value != CallState.IDLE) return

        if (pipeline == null) {
            _errorMessage.value = "语音通话未初始化，请返回重试"
            return
        }

        pipeline?.startCall()
        _callState.value = CallState.LISTENING
        _currentSubtitle.value = "聆听中..."
        _callHistory.value = emptyList()
    }

    /**
     * 结束通话
     */
    fun endCall() {
        pipeline?.endCall()
        _callState.value = CallState.IDLE
        _currentSubtitle.value = ""
        _vadProbability.value = 0f
        _currentEmotion.value = null
    }

    /**
     * 处理管线事件
     */
    private fun handlePipelineEvent(event: com.example.ALin.data.voicecall.PipelineEvent) {
        when (event) {
            is com.example.ALin.data.voicecall.PipelineEvent.StateChanged -> {
                _pipelineState.value = event.state
                _callState.value = when (event.state) {
                    com.example.ALin.data.voicecall.PipelineState.IDLE -> CallState.IDLE
                    com.example.ALin.data.voicecall.PipelineState.LISTENING -> CallState.LISTENING
                    com.example.ALin.data.voicecall.PipelineState.PROCESSING -> CallState.PROCESSING
                    com.example.ALin.data.voicecall.PipelineState.THINKING -> CallState.THINKING
                    com.example.ALin.data.voicecall.PipelineState.SPEAKING -> CallState.SPEAKING
                    com.example.ALin.data.voicecall.PipelineState.ERROR -> CallState.IDLE
                }

                when (event.state) {
                    com.example.ALin.data.voicecall.PipelineState.LISTENING -> {
                        _currentSubtitle.value = "聆听中..."
                    }
                    com.example.ALin.data.voicecall.PipelineState.PROCESSING -> {
                        _currentSubtitle.value = "识别中..."
                    }
                    com.example.ALin.data.voicecall.PipelineState.THINKING -> {
                        _currentSubtitle.value = "思考中..."
                    }
                    else -> {}
                }
            }

            is com.example.ALin.data.voicecall.PipelineEvent.VadProbability -> {
                _vadProbability.value = event.probability
            }

            is com.example.ALin.data.voicecall.PipelineEvent.PartialResult -> {
                _currentSubtitle.value = event.text
            }

            is com.example.ALin.data.voicecall.PipelineEvent.Recognized -> {
                if (event.text.isNotBlank()) {
                    _callHistory.value = _callHistory.value + CallMessage("user", event.text)
                }
            }

            is com.example.ALin.data.voicecall.PipelineEvent.EmotionDetected -> {
                _currentEmotion.value = event.emotion
            }

            is com.example.ALin.data.voicecall.PipelineEvent.AiResponseChunk -> {
                // 流式更新字幕
                _currentSubtitle.value = (_currentSubtitle.value + event.chunk)
                    .replace("思考中...", "")
                    .replace("识别中...", "")
                    .trim()
            }

            is com.example.ALin.data.voicecall.PipelineEvent.AiResponseComplete -> {
                val cleanedText = com.example.ALin.data.voicecall.VoiceCallPromptBuilder.cleanResponseForVoice(event.fullText)
                _callHistory.value = _callHistory.value + CallMessage("assistant", cleanedText, emotion = _currentEmotion.value?.label)
                _currentSubtitle.value = cleanedText
            }

            is com.example.ALin.data.voicecall.PipelineEvent.TtsPlaybackStarted -> {
                _callState.value = CallState.SPEAKING
                _currentSubtitle.value = event.text
            }

            com.example.ALin.data.voicecall.PipelineEvent.TtsPlaybackFinished -> {
                _callState.value = CallState.LISTENING
                _currentSubtitle.value = "聆听中..."
            }

            is com.example.ALin.data.voicecall.PipelineEvent.Error -> {
                _errorMessage.value = event.message
            }

            com.example.ALin.data.voicecall.PipelineEvent.SpeechStart -> {
                _currentSubtitle.value = "检测到语音..."
            }

            com.example.ALin.data.voicecall.PipelineEvent.SpeechEnd -> {
                _currentSubtitle.value = "处理中..."
            }
        }
    }

    /**
     * TTS 播放完成
     */
    fun onSpeechFinished() {
        _callState.value = CallState.LISTENING
        _currentSubtitle.value = "聆听中..."
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * 检查是否有录音权限
     */
    fun hasPermission(): Boolean {
        return pipeline != null // pipeline 存在说明已初始化
    }

    override fun onCleared() {
        super.onCleared()
        eventCollectionJob?.cancel()
        pipeline?.release()
        pipeline = null
    }

    class Factory(
        private val repository: AlinRepository,
        private val appContext: android.content.Context
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VoiceCallViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return VoiceCallViewModel(repository, appContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}