package com.example.ALin.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 声音克隆声纹档案（v2.1 Sprint 1.D）
 *
 * 记录用户录制的"我/她/他"参考音频 → 抽出的 256 维 speaker embedding（Chatterbox 格式）
 * + 原始录音文件路径（用于二次分析/试听）。
 *
 * **v2.1 Add-Only**：本实体**不**改 [TtsProviderEntity] 任何字段；只新增独立表。
 */
@Entity(
    tableName = "voice_profiles",
    indices = [
        Index(value = ["characterId"]),
        Index(value = ["ttsModelId"])
    ]
)
data class VoiceProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 关联角色 id（可空：未指定角色的全局声纹） */
    val characterId: Long? = null,
    /** 关联本地 TTS 模型 id（如 chatterbox-0.5b-v1） */
    val ttsModelId: String,
    /** 用户给声纹起的名字，如"我的声音"、"妈妈"、"温柔学姐" */
    val displayName: String,
    /** 原始录音文件绝对路径（wav，16kHz/24kHz） */
    val referenceAudioPath: String,
    /** 录音时长（毫秒） */
    val audioDurationMs: Long,
    /** 提取出的声纹 embedding（16KB 字节序列：256 float32） */
    val embeddingBlob: ByteArray,
    /** 情感强度参数（-50 ~ +150，对应 Chatterbox exaggeration） */
    val exaggeration: Float = 0.0f,
    /** 创建时间 */
    val createdAt: Long = System.currentTimeMillis(),
    /** 最后一次被本地 TTS 引用时间 */
    val lastUsedAt: Long? = null,
    /** 备注 */
    val note: String = ""
) {
    // Room 要求 ByteArray 字段重写 equals/hashCode，否则依赖引用相等会出 bug
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VoiceProfileEntity) return false
        return id == other.id &&
            characterId == other.characterId &&
            ttsModelId == other.ttsModelId &&
            displayName == other.displayName &&
            referenceAudioPath == other.referenceAudioPath &&
            audioDurationMs == other.audioDurationMs &&
            embeddingBlob.contentEquals(other.embeddingBlob) &&
            exaggeration == other.exaggeration &&
            createdAt == other.createdAt &&
            lastUsedAt == other.lastUsedAt &&
            note == other.note
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (characterId?.hashCode() ?: 0)
        result = 31 * result + ttsModelId.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + referenceAudioPath.hashCode()
        result = 31 * result + audioDurationMs.hashCode()
        result = 31 * result + embeddingBlob.contentHashCode()
        result = 31 * result + exaggeration.hashCode()
        result = 31 * result + createdAt.hashCode()
        result = 31 * result + (lastUsedAt?.hashCode() ?: 0)
        result = 31 * result + note.hashCode()
        return result
    }
}
