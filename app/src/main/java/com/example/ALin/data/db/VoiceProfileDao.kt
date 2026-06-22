package com.example.ALin.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 声音克隆声纹档案 DAO（v2.1 Sprint 1.D）
 */
@Dao
interface VoiceProfileDao {

    @Query("SELECT * FROM voice_profiles ORDER BY createdAt DESC")
    fun getAll(): Flow<List<VoiceProfileEntity>>

    @Query("SELECT * FROM voice_profiles WHERE ttsModelId = :ttsModelId ORDER BY createdAt DESC")
    fun getByModel(ttsModelId: String): Flow<List<VoiceProfileEntity>>

    @Query("SELECT * FROM voice_profiles WHERE characterId = :characterId ORDER BY createdAt DESC")
    fun getByCharacter(characterId: Long): Flow<List<VoiceProfileEntity>>

    @Query("SELECT * FROM voice_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VoiceProfileEntity?

    @Query("SELECT * FROM voice_profiles WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<VoiceProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: VoiceProfileEntity): Long

    @Update
    suspend fun update(profile: VoiceProfileEntity)

    @Delete
    suspend fun delete(profile: VoiceProfileEntity)

    @Query("UPDATE voice_profiles SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun touchLastUsed(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM voice_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}
