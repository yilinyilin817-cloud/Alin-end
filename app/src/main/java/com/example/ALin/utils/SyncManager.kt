package com.example.ALin.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.ALin.data.AlinRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 同步状态枚举
 */
enum class SyncStatus {
    IDLE,      // 空闲
    UPLOADING, // 上传中
    DOWNLOADING, // 下载中
    SYNCING,   // 同步中
    ERROR      // 错误
}

/**
 * 同步类型枚举
 */
enum class SyncType {
    CHAT,      // 聊天记录
    MOMENTS,   // 朋友圈
    CHARACTER, // 角色数据
    ALL        // 全部
}

/**
 * 同步结果数据类
 */
data class SyncResult(
    val success: Boolean,
    val message: String,
    val syncedCount: Int = 0,
    val syncType: SyncType
)

/**
 * 同步管理器（单例）
 * 管理云端数据同步，支持聊天记录、朋友圈和角色数据的上传下载
 */
class SyncManager private constructor(private val context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("sync_manager", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    
    /** 当前同步状态 */
    private val _syncStatus = MutableLiveData<SyncStatus>(SyncStatus.IDLE)
    val syncStatus: LiveData<SyncStatus> = _syncStatus
    
    /** 上次同步时间 */
    private val _lastSyncTime = MutableLiveData<Long>(0)
    val lastSyncTime: LiveData<Long> = _lastSyncTime
    
    /** 同步进度（0-100） */
    private val _syncProgress = MutableLiveData<Int>(0)
    val syncProgress: LiveData<Int> = _syncProgress
    
    private var currentJob: Job? = null
    private val syncLocks = ConcurrentHashMap<SyncType, AtomicBoolean>()
    
    init {
        _lastSyncTime.value = prefs.getLong("last_sync_time", 0)
    }
    
    /**
     * 立即执行同步
     * @param repository 数据仓库
     * @param userId 用户ID
     * @param type 同步类型
     * @return 同步任务 Job
     */
    fun syncNow(repository: AlinRepository, userId: String, type: SyncType = SyncType.ALL): Job {
        if (currentJob?.isActive == true) {
            Log.w("SyncManager", "Sync already in progress")
            return currentJob!!
        }
        
        currentJob = scope.launch {
            try {
                _syncStatus.postValue(SyncStatus.SYNCING)
                _syncProgress.postValue(0)
                
                when (type) {
                    SyncType.CHAT -> syncChat(repository, userId)
                    SyncType.MOMENTS -> syncMoments(repository, userId)
                    SyncType.CHARACTER -> syncCharacter(repository, userId)
                    SyncType.ALL -> syncAll(repository, userId)
                }
                
                _syncProgress.postValue(100)
                _syncStatus.postValue(SyncStatus.IDLE)
                saveLastSyncTime()
            } catch (e: Exception) {
                Log.e("SyncManager", "Sync failed", e)
                _syncStatus.postValue(SyncStatus.ERROR)
            } finally {
                currentJob = null
            }
        }
        
        return currentJob!!
    }
    
    /** 同步聊天记录 */
    private suspend fun syncChat(repository: AlinRepository, userId: String) {
        val lock = syncLocks.computeIfAbsent(SyncType.CHAT) { AtomicBoolean(false) }
        
        while (!lock.compareAndSet(false, true)) {
            delay(100)
        }
        
        try {
            _syncStatus.postValue(SyncStatus.DOWNLOADING)
            repository.downloadChatCloud(userId)
            
            delay(500)
            
            _syncStatus.postValue(SyncStatus.UPLOADING)
            repository.uploadChatCloud(userId)
        } finally {
            lock.set(false)
        }
    }
    
    /** 同步朋友圈 */
    private suspend fun syncMoments(repository: AlinRepository, userId: String) {
        val lock = syncLocks.computeIfAbsent(SyncType.MOMENTS) { AtomicBoolean(false) }
        
        while (!lock.compareAndSet(false, true)) {
            delay(100)
        }
        
        try {
            _syncStatus.postValue(SyncStatus.DOWNLOADING)
            repository.downloadMomentsCloud(userId)
            
            delay(500)
            
            _syncStatus.postValue(SyncStatus.UPLOADING)
            repository.uploadMomentsCloud(userId)
        } finally {
            lock.set(false)
        }
    }
    
    /** 同步角色数据 */
    private suspend fun syncCharacter(repository: AlinRepository, userId: String) {
        val lock = syncLocks.computeIfAbsent(SyncType.CHARACTER) { AtomicBoolean(false) }
        
        while (!lock.compareAndSet(false, true)) {
            delay(100)
        }
        
        try {
            val activeChar = repository.getActiveCharacter()
            activeChar?.let {
                repository.syncCharacterData(
                    userId = userId,
                    characterId = it.id,
                    affinity = it.affinity
                )
            }
        } finally {
            lock.set(false)
        }
    }
    
    /** 同步所有数据 */
    private suspend fun syncAll(repository: AlinRepository, userId: String) {
        _syncProgress.postValue(10)
        syncCharacter(repository, userId)
        
        _syncProgress.postValue(30)
        syncChat(repository, userId)
        
        _syncProgress.postValue(70)
        syncMoments(repository, userId)
        
        _syncProgress.postValue(100)
    }
    
    /**
     * 定时自动同步
     * @param intervalMinutes 同步间隔（分钟）
     */
    fun scheduleAutoSync(repository: AlinRepository, userId: String, intervalMinutes: Long = 30) {
        scope.launch {
            while (true) {
                delay(intervalMinutes * 60 * 1000)
                if (_syncStatus.value == SyncStatus.IDLE) {
                    syncNow(repository, userId, SyncType.CHAT)
                }
            }
        }
    }
    
    /** 取消当前同步 */
    fun cancelSync() {
        currentJob?.cancel()
        _syncStatus.postValue(SyncStatus.IDLE)
    }
    
    /** 是否正在同步中 */
    fun isSyncing(): Boolean {
        return _syncStatus.value != SyncStatus.IDLE
    }
    
    /** 获取上次同步时间 */
    fun getLastSyncTime(): Long {
        return prefs.getLong("last_sync_time", 0)
    }
    
    /** 保存上次同步时间 */
    private fun saveLastSyncTime() {
        val now = System.currentTimeMillis()
        _lastSyncTime.postValue(now)
        prefs.edit().putLong("last_sync_time", now).apply()
    }
    
    /** 重置同步状态 */
    fun resetSyncStatus() {
        _syncStatus.postValue(SyncStatus.IDLE)
        _syncProgress.postValue(0)
    }
    
    /** 单例实例 */
    companion object {
        @Volatile
        private var instance: SyncManager? = null
        
        fun getInstance(context: Context): SyncManager {
            return instance ?: synchronized(this) {
                instance ?: SyncManager(context.applicationContext).also { instance = it }
            }
        }
    }
}