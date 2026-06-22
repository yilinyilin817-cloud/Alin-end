package com.example.ALin.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.ALin.data.AlinRepository
import com.example.ALin.data.api.SyncResponse
import com.example.ALin.utils.SyncManager
import com.example.ALin.utils.SyncStatus
import com.example.ALin.utils.SyncType
import kotlinx.coroutines.launch

/**
 * 同步视图模型
 * 管理云端数据同步功能，包括聊天记录、朋友圈、角色数据等的上传和下载
 */
class SyncViewModel(application: Application) : AndroidViewModel(application) {
    
    /** 数据仓库实例 */
    private val repository: AlinRepository by lazy {
        (application as com.example.ALin.AlinApplication).repository
    }
    
    /** 同步管理器 */
    private val syncManager: SyncManager = SyncManager.getInstance(application)
    
    /** 同步状态 */
    val syncStatus: LiveData<SyncStatus> = syncManager.syncStatus
    
    /** 同步进度 (0-100) */
    val syncProgress: LiveData<Int> = syncManager.syncProgress
    
    /** 上次同步时间 */
    val lastSyncTime: LiveData<Long> = syncManager.lastSyncTime
    
    /** 当前用户名 */
    val currentUsername = repository.currentUsername.asLiveData()
    
    /** 同步操作结果 */
    private val _syncResult = MutableLiveData<Result<SyncResponse>?>()
    val syncResult: LiveData<Result<SyncResponse>?> = _syncResult
    
    fun syncAll() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            syncManager.syncNow(repository, userId, SyncType.ALL)
        }
    }
    
    fun syncChat() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            syncManager.syncNow(repository, userId, SyncType.CHAT)
        }
    }
    
    fun syncMoments() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            syncManager.syncNow(repository, userId, SyncType.MOMENTS)
        }
    }
    
    fun syncCharacter() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            syncManager.syncNow(repository, userId, SyncType.CHARACTER)
        }
    }
    
    fun cancelSync() {
        syncManager.cancelSync()
    }
    
    fun uploadChatCloud() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            val result = repository.uploadChatCloud(userId)
            _syncResult.postValue(result)
        }
    }
    
    fun downloadChatCloud() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            repository.downloadChatCloud(userId)
        }
    }
    
    fun deleteCloudChat() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            repository.deleteCloudChat(userId)
        }
    }
    
    fun uploadMomentsCloud() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            repository.uploadMomentsCloud(userId)
        }
    }
    
    fun downloadMomentsCloud() {
        val userId = currentUsername.value ?: return
        viewModelScope.launch {
            repository.downloadMomentsCloud(userId)
        }
    }
    
    fun startAutoSync(intervalMinutes: Long = 30) {
        val userId = currentUsername.value ?: return
        syncManager.scheduleAutoSync(repository, userId, intervalMinutes)
    }
    
    fun clearSyncResult() {
        _syncResult.postValue(null)
    }
    
    override fun onCleared() {
        syncManager.cancelSync()
        super.onCleared()
    }
}