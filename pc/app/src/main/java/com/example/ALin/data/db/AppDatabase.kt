package com.example.ALin.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * ALin 应用数据库
 * 继承自 RoomDatabase，管理所有数据库实体和 DAO
 */
@Database(
    entities = [
        ProviderEntity::class,
        AIModelEntity::class,
        CharacterEntity::class,
        ChatMessageEntity::class,
        MomentEntity::class,
        MomentCommentEntity::class,
        TtsProviderEntity::class,
        RelationshipEventEntity::class,
        SharedDiaryEntryEntity::class,
        ScenarioEntity::class,
        ScenarioActEntity::class,
        ScenarioSummaryEntity::class,
        ScenarioProgressEntity::class,
        UserFactEntity::class,
        DailyTaskEntity::class,
        AnniversaryEntity::class,
        CharacterDiaryEntity::class,
        LoveTokenEntity::class,
        CompatibilityQuizEntity::class,
        HabitEntity::class,
        HabitRecordEntity::class,
        EmotionWeatherEntity::class,
        PinnedMessageEntity::class,
        ScheduledMessageEntity::class,
        MiniGameScoreEntity::class,
        CharacterOutfitEntity::class,
        TodoEntity::class,
        NotificationEntity::class
    ],
    version = 41,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun providerDao(): ProviderDao
    abstract fun aiModelDao(): AIModelDao
    abstract fun characterDao(): CharacterDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun momentDao(): MomentDao
    abstract fun ttsProviderDao(): TtsProviderDao
    abstract fun relationshipEventDao(): RelationshipEventDao
    abstract fun sharedDiaryDao(): SharedDiaryDao
    abstract fun scenarioDao(): ScenarioDao
    abstract fun scenarioProgressDao(): ScenarioProgressDao
    abstract fun scenarioSummaryDao(): ScenarioSummaryDao
    abstract fun userFactDao(): UserFactDao
    abstract fun dailyTaskDao(): DailyTaskDao
    abstract fun anniversaryDao(): AnniversaryDao
    abstract fun characterDiaryDao(): CharacterDiaryDao
    abstract fun loveTokenDao(): LoveTokenDao
    abstract fun compatibilityQuizDao(): CompatibilityQuizDao
    abstract fun habitDao(): HabitDao
    abstract fun habitRecordDao(): HabitRecordDao
    abstract fun emotionWeatherDao(): EmotionWeatherDao
    abstract fun pinnedMessageDao(): PinnedMessageDao
    abstract fun scheduledMessageDao(): ScheduledMessageDao
    abstract fun miniGameScoreDao(): MiniGameScoreDao
    abstract fun characterOutfitDao(): CharacterOutfitDao
    abstract fun todoDao(): TodoDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * 获取数据库实例（单例模式）
         * @param context 应用上下文
         * @return 数据库实例
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alin_database"
                )
                    .addMigrations(
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        MIGRATION_32_33,
                        MIGRATION_33_34,
                        MIGRATION_34_35,
                        MIGRATION_35_36,
                        MIGRATION_36_37,
                        MIGRATION_37_38,
                        MIGRATION_38_39,
                        MIGRATION_39_40,
                        MIGRATION_40_41
                    )
                    .fallbackToDestructiveMigration(true)
                    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}