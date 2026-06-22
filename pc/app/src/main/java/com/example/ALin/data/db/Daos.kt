package com.example.ALin.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Provider 数据访问对象
 * 提供对 providers 表的操作方法
 */
@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers")
    fun getAllProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers WHERE id = :id")
    suspend fun getProviderById(id: Long): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: ProviderEntity): Long

    @Update
    suspend fun updateProvider(provider: ProviderEntity)

    @Delete
    suspend fun deleteProvider(provider: ProviderEntity)
}

/**
 * AI模型数据访问对象
 * 提供对 ai_models 表的操作方法
 */
@Dao
interface AIModelDao {
    @Query("SELECT * FROM ai_models WHERE providerId = :providerId")
    fun getModelsByProvider(providerId: Long): Flow<List<AIModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<AIModelEntity>)

    @Query("DELETE FROM ai_models WHERE providerId = :providerId")
    suspend fun deleteModelsByProvider(providerId: Long)

    @Query("SELECT * FROM ai_models WHERE modelId = :modelId")
    suspend fun getModelById(modelId: String): AIModelEntity?

    @Query("SELECT * FROM ai_models")
    fun getAllModels(): Flow<List<AIModelEntity>>
}

/**
 * 角色数据访问对象
 * 提供对 characters 表的操作方法
 */
@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters")
    fun getAllCharacters(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacterById(id: Long): CharacterEntity?

    @Query("SELECT * FROM characters WHERE id = :id")
    fun getCharacterFlowById(id: Long): Flow<CharacterEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterEntity): Long

    @Update
    suspend fun updateCharacter(character: CharacterEntity)

    @Delete
    suspend fun deleteCharacter(character: CharacterEntity)

    @Query("UPDATE characters SET affinity = affinity + :amount WHERE id = :characterId")
    suspend fun incrementAffinity(characterId: Long, amount: Int)
}

/**
 * 聊天消息数据访问对象
 * 提供对 chat_messages 表的操作方法
 */
@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE characterId = :characterId ORDER BY timestamp ASC, id ASC")
    fun getMessagesByCharacter(characterId: Long): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE characterId = :characterId")
    suspend fun deleteMessagesByCharacter(characterId: Long)

    @Query("SELECT * FROM chat_messages")
    suspend fun getAllMessages(): List<ChatMessageEntity>

    // ======== 云端同步相关方法 ========

    @Query("SELECT * FROM chat_messages WHERE syncStatus = 0")
    suspend fun getUnsyncedMessages(): List<ChatMessageEntity>

    @Query("UPDATE chat_messages SET syncStatus = 1 WHERE uuid IN (:uuids)")
    suspend fun markMessagesAsSynced(uuids: List<String>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnoreMessages(messages: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    @Query("UPDATE chat_messages SET isFavorite = :isFavorite WHERE id = :messageId")
    suspend fun updateMessageFavorite(messageId: Long, isFavorite: Boolean)

    suspend fun deleteMessage(message: ChatMessageEntity) {
        deleteMessageById(message.id)
    }

    @Query("""
        SELECT * FROM chat_messages 
        WHERE characterId = :characterId 
        AND role = 'system' 
        AND content LIKE '%【情景剧本】%' 
        AND timestamp >= (
            SELECT timestamp FROM chat_messages 
            WHERE characterId = :characterId 
            AND content LIKE '%【情景剧本】%' 
            ORDER BY timestamp ASC 
            LIMIT 1 OFFSET :startAct
        )
        AND timestamp <= (
            SELECT timestamp FROM chat_messages 
            WHERE characterId = :characterId 
            AND content LIKE '%【情景剧本】%' 
            ORDER BY timestamp ASC 
            LIMIT 1 OFFSET :endAct
        )
        ORDER BY timestamp ASC
    """)
    suspend fun getMessagesForScenario(characterId: Long, startAct: Int, endAct: Int): List<ChatMessageEntity>
}

/**
 * 朋友圈数据访问对象
 * 提供对 moments 和 moment_comments 表的操作方法
 */
@Dao
interface MomentDao {
    @Query("SELECT * FROM moments ORDER BY timestamp DESC")
    fun getAllMoments(): Flow<List<MomentEntity>>

    @Query("SELECT * FROM moments WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getMomentsByCharacter(characterId: Long): Flow<List<MomentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoment(moment: MomentEntity): Long

    @Update
    suspend fun updateMoment(moment: MomentEntity)

    @Delete
    suspend fun deleteMoment(moment: MomentEntity)

    @Query("SELECT * FROM moments WHERE id = :id")
    suspend fun getMomentById(id: Long): MomentEntity?

    @Query("SELECT * FROM moment_comments WHERE momentId = :momentId ORDER BY timestamp ASC")
    fun getCommentsByMoment(momentId: Long): Flow<List<MomentCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: MomentCommentEntity)

    @Query("UPDATE moment_comments SET likeCount = likeCount + 1 WHERE id = :commentId")
    suspend fun incrementCommentLike(commentId: Long)

    @Query("SELECT * FROM moments")
    suspend fun getAllMomentsSync(): List<MomentEntity>
}

/**
 * 关系事件数据访问对象
 * 提供对 relationship_events 表的操作方法
 */
@Dao
interface RelationshipEventDao {
    @Query("SELECT * FROM relationship_events WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getEventsByCharacter(characterId: Long): Flow<List<RelationshipEventEntity>>

    @Insert
    suspend fun insertEvent(event: RelationshipEventEntity): Long

    @Query("SELECT COUNT(*) FROM relationship_events WHERE characterId = :characterId AND type = :type")
    suspend fun countByType(characterId: Long, type: String): Int
}

/**
 * 共同日记数据访问对象
 * 提供对 shared_diaries 表的操作方法
 */
@Dao
interface SharedDiaryDao {
    @Query("SELECT * FROM shared_diaries WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getDiariesByCharacter(characterId: Long): Flow<List<SharedDiaryEntryEntity>>

    @Insert
    suspend fun insertEntry(entry: SharedDiaryEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: SharedDiaryEntryEntity)

    @Query("SELECT * FROM shared_diaries WHERE id = :id")
    suspend fun getEntryById(id: Long): SharedDiaryEntryEntity?
}

/**
 * 情景剧本数据访问对象
 * 提供对 scenarios 和 scenario_acts 表的操作方法
 */
@Dao
interface ScenarioDao {
    @Query("SELECT * FROM scenarios ORDER BY category, difficulty")
    fun getAllScenarios(): Flow<List<ScenarioEntity>>

    @Query("SELECT * FROM scenarios WHERE id = :id LIMIT 1")
    suspend fun getScenarioById(id: String): ScenarioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenario(scenario: ScenarioEntity)

    @Query("SELECT * FROM scenario_acts WHERE scenarioId = :scenarioId ORDER BY actIndex")
    suspend fun getActsByScenario(scenarioId: String): List<ScenarioActEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAct(act: ScenarioActEntity)

    @Query("DELETE FROM scenarios")
    suspend fun clearAllScenarios()

    @Query("DELETE FROM scenario_acts")
    suspend fun clearAllActs()
}

/**
 * 情景剧本进度数据访问对象
 * 提供对 scenario_progress 表的操作方法
 */
@Dao
interface ScenarioProgressDao {
    @Query("SELECT * FROM scenario_progress WHERE characterId = :characterId")
    fun getProgressByCharacter(characterId: Long): Flow<List<ScenarioProgressEntity>>

    @Query("SELECT * FROM scenario_progress WHERE characterId = :characterId AND scenarioId = :scenarioId LIMIT 1")
    suspend fun getProgress(characterId: Long, scenarioId: String): ScenarioProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ScenarioProgressEntity): Long

    @Update
    suspend fun updateProgress(progress: ScenarioProgressEntity)
}

/**
 * 情景剧本摘要数据访问对象
 * 提供对 scenario_summaries 表的操作方法
 */
@Dao
interface ScenarioSummaryDao {
    @Query("SELECT * FROM scenario_summaries WHERE characterId = :characterId AND scenarioId = :scenarioId AND fromAct = :fromAct AND toAct = :toAct LIMIT 1")
    suspend fun getSummary(characterId: Long, scenarioId: String, fromAct: Int, toAct: Int): ScenarioSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummary(summary: ScenarioSummaryEntity)

    @Query("SELECT * FROM scenario_summaries WHERE characterId = :characterId AND scenarioId = :scenarioId ORDER BY toAct DESC")
    suspend fun getLatestSummary(characterId: Long, scenarioId: String): ScenarioSummaryEntity?
}

/**
 * TTS提供商数据访问对象
 * 提供对 tts_providers 表的操作方法
 */
@Dao
interface TtsProviderDao {
    @Query("SELECT * FROM tts_providers")
    fun getAllTtsProviders(): Flow<List<TtsProviderEntity>>

    @Query("SELECT * FROM tts_providers WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveTtsProvider(): TtsProviderEntity?

    @Query("SELECT * FROM tts_providers WHERE id = :id")
    suspend fun getTtsProviderById(id: Long): TtsProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTtsProvider(provider: TtsProviderEntity): Long

    @Update
    suspend fun updateTtsProvider(provider: TtsProviderEntity)

    @Delete
    suspend fun deleteTtsProvider(provider: TtsProviderEntity)
}

// ======== 生产力模式 DAO ========

/**
 * 用户事实数据访问对象
 * 提供对 user_facts 表的操作方法（长效记忆）
 */
@Dao
interface UserFactDao {
    @Query("SELECT * FROM user_facts ORDER BY timestamp DESC")
    fun getAllFacts(): Flow<List<UserFactEntity>>

    @Query("SELECT * FROM user_facts WHERE characterId = :characterId OR characterId IS NULL ORDER BY timestamp DESC")
    fun getFactsForCharacter(characterId: Long): Flow<List<UserFactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFact(fact: UserFactEntity): Long

    @Delete
    suspend fun deleteFact(fact: UserFactEntity)
}

/**
 * 每日任务数据访问对象
 * 提供对 daily_tasks 表的操作方法
 */
@Dao
interface DailyTaskDao {
    @Query("SELECT * FROM daily_tasks WHERE date = :date")
    fun getTasksByDate(date: String): Flow<List<DailyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<DailyTaskEntity>)

    @Update
    suspend fun updateTask(task: DailyTaskEntity)

    @Query("UPDATE daily_tasks SET currentCount = currentCount + 1 WHERE type = :type AND date = :date AND isCompleted = 0")
    suspend fun incrementProgress(type: String, date: String)

    @Query("SELECT * FROM daily_tasks WHERE isCompleted = 0 AND currentCount >= targetCount")
    suspend fun getNewlyCompletedTasks(): List<DailyTaskEntity>
}

// ======== 情感深化 DAO ========

/**
 * 纪念日数据访问对象
 * 提供对 anniversaries 表的操作方法
 */
@Dao
interface AnniversaryDao {
    @Query("SELECT * FROM anniversaries WHERE characterId = :characterId ORDER BY date ASC")
    fun getByCharacter(characterId: Long): Flow<List<AnniversaryEntity>>

    @Query("SELECT * FROM anniversaries WHERE characterId = :characterId AND isRecurring = 1")
    suspend fun getRecurring(characterId: Long): List<AnniversaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(anniversary: AnniversaryEntity): Long

    @Update
    suspend fun update(anniversary: AnniversaryEntity)

    @Delete
    suspend fun delete(anniversary: AnniversaryEntity)

    @Query("SELECT * FROM anniversaries WHERE id = :id")
    suspend fun getById(id: Long): AnniversaryEntity?
}

/**
 * 角色日记数据访问对象
 * 提供对 character_diaries 表的操作方法
 */
@Dao
interface CharacterDiaryDao {
    @Query("SELECT * FROM character_diaries WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getByCharacter(characterId: Long): Flow<List<CharacterDiaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(diary: CharacterDiaryEntity): Long

    @Update
    suspend fun update(diary: CharacterDiaryEntity)

    @Delete
    suspend fun delete(diary: CharacterDiaryEntity)
}

/**
 * 爱情信物数据访问对象
 * 提供对 love_tokens 表的操作方法
 */
@Dao
interface LoveTokenDao {
    @Query("SELECT * FROM love_tokens WHERE characterId = :characterId ORDER BY obtainedAt DESC")
    fun getByCharacter(characterId: Long): Flow<List<LoveTokenEntity>>

    @Query("SELECT * FROM love_tokens WHERE characterId = :characterId AND rarity = :rarity")
    fun getByRarity(characterId: Long, rarity: String): Flow<List<LoveTokenEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(token: LoveTokenEntity): Long

    @Delete
    suspend fun delete(token: LoveTokenEntity)

    @Query("SELECT COUNT(*) FROM love_tokens WHERE characterId = :characterId")
    suspend fun countByCharacter(characterId: Long): Int
}

/**
 * 默契问答数据访问对象
 * 提供对 compatibility_quizzes 表的操作方法
 */
@Dao
interface CompatibilityQuizDao {
    @Query("SELECT * FROM compatibility_quizzes WHERE characterId = :characterId AND date = :date LIMIT 1")
    suspend fun getByDate(characterId: Long, date: String): CompatibilityQuizEntity?

    @Query("SELECT * FROM compatibility_quizzes WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getByCharacter(characterId: Long): Flow<List<CompatibilityQuizEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quiz: CompatibilityQuizEntity): Long

    @Update
    suspend fun update(quiz: CompatibilityQuizEntity)

    @Query("SELECT COUNT(*) FROM compatibility_quizzes WHERE characterId = :characterId AND isCorrect = 1")
    suspend fun countCorrect(characterId: Long): Int

    @Query("SELECT COUNT(*) FROM compatibility_quizzes WHERE characterId = :characterId")
    suspend fun countTotal(characterId: Long): Int
}

// ======== 生活助手 DAO ========

/**
 * 习惯数据访问对象
 * 提供对 habits 表的操作方法
 */
@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt DESC")
    fun getAll(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Delete
    suspend fun delete(habit: HabitEntity)

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: Long): HabitEntity?
}

/**
 * 习惯打卡记录数据访问对象
 * 提供对 habit_records 表的操作方法
 */
@Dao
interface HabitRecordDao {
    @Query("SELECT * FROM habit_records WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getRecord(habitId: Long, date: String): HabitRecordEntity?

    @Query("SELECT * FROM habit_records WHERE habitId = :habitId ORDER BY date DESC LIMIT :limit")
    fun getRecentRecords(habitId: Long, limit: Int = 30): Flow<List<HabitRecordEntity>>

    @Query("SELECT * FROM habit_records WHERE date = :date")
    suspend fun getRecordsByDate(date: String): List<HabitRecordEntity>

    @Query("SELECT COUNT(*) FROM habit_records WHERE habitId = :habitId")
    suspend fun countByHabit(habitId: Long): Int

    @Query("SELECT COUNT(*) FROM habit_records WHERE habitId = :habitId AND date >= :since")
    suspend fun countSince(habitId: Long, since: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: HabitRecordEntity): Long

    @Update
    suspend fun update(record: HabitRecordEntity)

    @Delete
    suspend fun delete(record: HabitRecordEntity)
}

/**
 * 情绪天气数据访问对象
 * 提供对 emotion_weather 表的操作方法
 */
@Dao
interface EmotionWeatherDao {
    @Query("SELECT * FROM emotion_weather WHERE characterId = :characterId ORDER BY date DESC LIMIT :limit")
    fun getRecent(characterId: Long, limit: Int = 30): Flow<List<EmotionWeatherEntity>>

    @Query("SELECT * FROM emotion_weather WHERE characterId = :characterId AND date = :date LIMIT 1")
    suspend fun getByDate(characterId: Long, date: String): EmotionWeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EmotionWeatherEntity): Long

    @Update
    suspend fun update(entity: EmotionWeatherEntity)
}

// ======== 聊天增强 DAO ========

/**
 * 置顶消息数据访问对象
 * 提供对 pinned_messages 表的操作方法
 */
@Dao
interface PinnedMessageDao {
    @Query("SELECT * FROM pinned_messages WHERE characterId = :characterId ORDER BY pinnedAt DESC")
    fun getByCharacter(characterId: Long): Flow<List<PinnedMessageEntity>>

    @Query("SELECT * FROM pinned_messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getByMessageId(messageId: Long): PinnedMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pinned: PinnedMessageEntity): Long

    @Delete
    suspend fun delete(pinned: PinnedMessageEntity)

    @Query("DELETE FROM pinned_messages WHERE messageId = :messageId")
    suspend fun deleteByMessageId(messageId: Long)
}

/**
 * 定时消息数据访问对象
 * 提供对 scheduled_messages 表的操作方法
 */
@Dao
interface ScheduledMessageDao {
    @Query("SELECT * FROM scheduled_messages WHERE characterId = :characterId AND isSent = 0 ORDER BY scheduledTime ASC")
    fun getPending(characterId: Long): Flow<List<ScheduledMessageEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE isSent = 0 AND scheduledTime <= :now")
    suspend fun getDueMessages(now: Long): List<ScheduledMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ScheduledMessageEntity): Long

    @Update
    suspend fun update(message: ScheduledMessageEntity)

    @Delete
    suspend fun delete(message: ScheduledMessageEntity)
}

// ======== 娱乐社交 DAO ========

/**
 * 小游戏记录数据访问对象
 * 提供对 mini_game_scores 表的操作方法
 */
@Dao
interface MiniGameScoreDao {
    @Query("SELECT * FROM mini_game_scores WHERE characterId = :characterId AND gameType = :gameType ORDER BY timestamp DESC LIMIT :limit")
    fun getScores(characterId: Long, gameType: String, limit: Int = 10): Flow<List<MiniGameScoreEntity>>

    @Query("SELECT * FROM mini_game_scores WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getAllScores(characterId: Long): Flow<List<MiniGameScoreEntity>>

    @Insert
    suspend fun insert(score: MiniGameScoreEntity): Long

    @Query("SELECT COUNT(*) FROM mini_game_scores WHERE characterId = :characterId AND result = 'WIN' AND gameType = :gameType")
    suspend fun countWins(characterId: Long, gameType: String): Int
}

/**
 * 角色服装数据访问对象
 * 提供对 character_outfits 表的操作方法
 */
@Dao
interface CharacterOutfitDao {
    @Query("SELECT * FROM character_outfits WHERE characterId = :characterId ORDER BY obtainedAt DESC")
    fun getByCharacter(characterId: Long): Flow<List<CharacterOutfitEntity>>

    @Query("SELECT * FROM character_outfits WHERE characterId = :characterId AND isEquipped = 1 LIMIT 1")
    suspend fun getEquipped(characterId: Long): CharacterOutfitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(outfit: CharacterOutfitEntity): Long

    @Update
    suspend fun update(outfit: CharacterOutfitEntity)

    @Delete
    suspend fun delete(outfit: CharacterOutfitEntity)

    @Query("UPDATE character_outfits SET isEquipped = 0 WHERE characterId = :characterId")
    suspend fun unequipAll(characterId: Long)

    @Query("UPDATE character_outfits SET isEquipped = 1 WHERE id = :outfitId")
    suspend fun equip(outfitId: Long)
}

/**
 * Todo数据访问对象
 * 提供对 todos 表的操作方法
 */
@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY isCompleted ASC, CASE priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 WHEN 'LOW' THEN 2 END ASC, createdAt DESC")
    fun getAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE isCompleted = 0")
    fun getPending(): Flow<List<TodoEntity>>

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity)

    @Query("SELECT COUNT(*) FROM todos WHERE isCompleted = 1 AND date(completedAt/1000, 'unixepoch') = date('now')")
    suspend fun countCompletedToday(): Int

    @Query("SELECT COUNT(*) FROM todos WHERE isCompleted = 0")
    suspend fun countPending(): Int
}

// ======== 消息通知 DAO ========

/**
 * 通知数据访问对象
 * 提供对 notifications 表的操作方法
 */
@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE isArchived = 0 ORDER BY CASE priority WHEN 'URGENT' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'NORMAL' THEN 2 WHEN 'LOW' THEN 3 END, createdAt DESC")
    fun getAllActive(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE isRead = 0 AND isArchived = 0 ORDER BY createdAt DESC")
    fun getUnread(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE isArchived = 0 ORDER BY createdAt DESC LIMIT :limit")
    fun getRecent(limit: Int = 20): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE characterId = :characterId AND isArchived = 0 ORDER BY createdAt DESC")
    fun getByCharacter(characterId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE type = :type AND isArchived = 0 ORDER BY createdAt DESC")
    fun getByType(type: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0 AND isArchived = 0")
    fun getUnreadCount(): Flow<Int>

    @Query("SELECT * FROM notifications WHERE id = :id")
    suspend fun getById(id: Long): NotificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(notification: NotificationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notifications: List<NotificationEntity>)

    @Update
    suspend fun update(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("UPDATE notifications SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("UPDATE notifications SET isArchived = 1")
    suspend fun archiveAll()

    @Delete
    suspend fun delete(notification: NotificationEntity)

    @Query("DELETE FROM notifications WHERE expiresAt IS NOT NULL AND expiresAt < :currentTime")
    suspend fun deleteExpired(currentTime: Long)

    @Query("DELETE FROM notifications")
    suspend fun deleteAll()
}
