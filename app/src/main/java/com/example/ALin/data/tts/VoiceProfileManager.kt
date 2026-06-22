package com.example.ALin.data.tts

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import com.example.ALin.data.db.VoiceProfileDao
import com.example.ALin.data.db.VoiceProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 声音克隆声纹管理器（v2.1 Sprint 1.D）
 *
 * 端到端流程：
 * 1. 录音（MediaRecorder 16kHz mono PCM）→ 写到 wav 文件
 * 2. 调 [LocalChatterboxService.extractSpeakerEmbedding] → 256 维 float32
 * 3. 写 [VoiceProfileEntity] 进 Room
 * 4. 释放 MediaRecorder
 *
 * 录音相关权限由 [com.example.ALin.voice.SoundPermissionHelper] 在调用 [startRecording] 前校验；
 * 本类只关心文件 IO 和 DB 写入。
 */
class VoiceProfileManager(
    private val appContext: Context,
    private val voiceProfileDao: VoiceProfileDao,
    private val chatterboxService: LocalChatterboxService
) {
    private val tag = "VoiceProfileManager"

    /** 当前正在录音的 MediaRecorder（如有） */
    @Volatile private var activeRecorder: MediaRecorder? = null

    /** 当前正在录音的临时 wav 文件路径 */
    @Volatile private var currentRecordingPath: String? = null

    private val voiceProfileDir: File by lazy {
        File(appContext.filesDir, "voice_profiles").also { it.mkdirs() }
    }

    val allProfiles = voiceProfileDao.getAll()
    fun profilesForModel(ttsModelId: String) = voiceProfileDao.getByModel(ttsModelId)
    fun profilesForCharacter(characterId: Long) = voiceProfileDao.getByCharacter(characterId)

    // =================================================================
    // 录音控制
    // =================================================================

    /**
     * 开始录音
     *
     * @return 临时 wav 文件路径；失败返回 null
     */
    suspend fun startRecording(ttsModelId: String = "chatterbox-0.5b-v1"): RecordingResult = withContext(Dispatchers.IO) {
        // 清理上次遗留
        cancelRecording()

        val outputFile = File(voiceProfileDir, "rec_${System.currentTimeMillis()}.wav")
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(16000)
            recorder.setAudioChannels(1)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setOutputFile(outputFile.absolutePath)
            recorder.prepare()
            recorder.start()
            activeRecorder = recorder
            currentRecordingPath = outputFile.absolutePath
            Log.i(tag, "Recording started: ${outputFile.absolutePath}")
            RecordingResult.Started(outputFile.absolutePath, outputFile.name)
        } catch (e: Exception) {
            Log.e(tag, "Failed to start recording: ${e.message}", e)
            runCatching { activeRecorder?.release() }
            activeRecorder = null
            currentRecordingPath = null
            RecordingResult.Failed("start_failed: ${e.message}")
        }
    }

    /**
     * 停止录音 + 提取声纹 + 写入数据库
     */
    suspend fun stopAndSaveProfile(
        displayName: String,
        characterId: Long? = null,
        ttsModelId: String = "chatterbox-0.5b-v1",
        exaggeration: Float = 0.0f,
        note: String = ""
    ): ProfileSaveResult = withContext(Dispatchers.IO) {
        val recorder = activeRecorder
        val path = currentRecordingPath
        try {
            recorder?.stop()
        } catch (e: Exception) {
            Log.w(tag, "Recorder stop threw: ${e.message}")
        }
        runCatching { recorder?.release() }
        activeRecorder = null
        currentRecordingPath = null

        if (path == null) return@withContext ProfileSaveResult.Failed("no_active_recording")
        val wavFile = File(path)
        if (!wavFile.exists() || wavFile.length() < 1024) {
            return@withContext ProfileSaveResult.Failed("recording_too_short")
        }

        val durationMs = estimateWavDurationMs(wavFile)
        if (durationMs < 3000) {
            // 至少 3 秒（Chatterbox 最低 5 秒更佳，但 UI 兜底）
            return@withContext ProfileSaveResult.TooShort(durationMs)
        }

        // 提取 embedding
        val result = chatterboxService.extractSpeakerEmbedding(wavFile)
        if (result is LocalChatterboxService.Result.Failure) {
            return@withContext ProfileSaveResult.Failed("embedding_failed: ${result.message}")
        }
        val embedding = (result as LocalChatterboxService.Result.Success).value
        val embedBlob = floatArrayToBlob(embedding)

        // 写库
        val profile = VoiceProfileEntity(
            characterId = characterId,
            ttsModelId = ttsModelId,
            displayName = displayName.ifBlank { "我的声音" },
            referenceAudioPath = path,
            audioDurationMs = durationMs,
            embeddingBlob = embedBlob,
            exaggeration = exaggeration,
            note = note
        )
        val id = voiceProfileDao.insert(profile)
        Log.i(tag, "Voice profile saved: id=$id, name=${profile.displayName}, duration=${durationMs}ms")
        ProfileSaveResult.Saved(id, profile.displayName, durationMs)
    }

    /** 取消录音（不保存） */
    suspend fun cancelRecording() = withContext(Dispatchers.IO) {
        runCatching { activeRecorder?.stop() }
        runCatching { activeRecorder?.release() }
        activeRecorder = null
        currentRecordingPath?.let { File(it).delete() }
        currentRecordingPath = null
    }

    // =================================================================
    // 声纹管理
    // =================================================================

    suspend fun deleteProfile(id: Long) = withContext(Dispatchers.IO) {
        val profile = voiceProfileDao.getById(id) ?: return@withContext
        runCatching { File(profile.referenceAudioPath).delete() }
        voiceProfileDao.deleteById(id)
        Log.i(tag, "Voice profile deleted: id=$id")
    }

    suspend fun touchLastUsed(id: Long) = voiceProfileDao.touchLastUsed(id)

    suspend fun updateProfile(profile: VoiceProfileEntity) = voiceProfileDao.update(profile)

    suspend fun loadEmbeddingFor(profile: VoiceProfileEntity): FloatArray =
        blobToFloatArray(profile.embeddingBlob)

    // =================================================================
    // 工具：float32 ↔ ByteArray
    // =================================================================

    private fun floatArrayToBlob(arr: FloatArray): ByteArray {
        val bb = ByteBuffer.allocate(arr.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (v in arr) bb.putFloat(v)
        return bb.array()
    }

    private fun blobToFloatArray(blob: ByteArray): FloatArray {
        val bb = ByteBuffer.wrap(blob).order(ByteOrder.LITTLE_ENDIAN)
        val arr = FloatArray(blob.size / 4)
        for (i in arr.indices) arr[i] = bb.float
        return arr
    }

    /**
     * 估算 WAV 时长（基于文件大小 / 比特率）
     * AAC 64kbps 单声道 → bytes/sec = 8000
     */
    private fun estimateWavDurationMs(file: File): Long {
        val sizeBytes = file.length()
        // 64kbps ≈ 8000 bytes/sec
        return (sizeBytes * 1000L / 8000L).coerceAtLeast(0)
    }

    // =================================================================
    // Result 类型
    // =================================================================

    sealed class RecordingResult {
        data class Started(val filePath: String, val fileName: String) : RecordingResult()
        data class Failed(val reason: String) : RecordingResult()
    }

    sealed class ProfileSaveResult {
        data class Saved(val profileId: Long, val displayName: String, val durationMs: Long) : ProfileSaveResult()
        data class TooShort(val durationMs: Long) : ProfileSaveResult()
        data class Failed(val reason: String) : ProfileSaveResult()
    }
}
