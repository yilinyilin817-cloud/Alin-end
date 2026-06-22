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
        NotificationEntity::class,
        // ======== A1 同步作息 ========
        ScheduleDayStatEntity::class,
        CohabitLogEntity::class,
        // ======== A3 陪伴专注 ========
        FocusSessionEntity::class,
        // ======== A4 共读/共影 ========
        MediaItemEntity::class,
        MediaSessionEntity::class,
        MediaNoteEntity::class,
        // ======== v2.1 Sprint 1.D 声音克隆声纹档案 ========
        VoiceProfileEntity::class,
        // ======== 技能系统 ========
        CharacterSkillEntity::class,
        SkillTriggerLogEntity::class,
        // ======== 性格标签 ========
        PersonalityTagEntity::class,
        // ======== 角色模板 ========
        CharacterTemplateEntity::class,
        PromptTemplateEntity::class,
        // ======== 睡前故事 ========
        StoryRecordEntity::class,
        StorySegmentAudioEntity::class
    ],
    version = 53,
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
    // ======== A1 同步作息 ========
    abstract fun scheduleDayStatDao(): ScheduleDayStatDao
    abstract fun cohabitLogDao(): CohabitLogDao
    // ======== A3 陪伴专注 ========
    abstract fun focusSessionDao(): FocusSessionDao
    // ======== A4 共读/共影 ========
    abstract fun mediaItemDao(): MediaItemDao
    abstract fun mediaSessionDao(): MediaSessionDao
    abstract fun mediaNoteDao(): MediaNoteDao

    // ======== v2.1 Sprint 1.D 声音克隆声纹档案 ========
    abstract fun voiceProfileDao(): VoiceProfileDao

    // ======== 技能系统 ========
    abstract fun characterSkillDao(): CharacterSkillDao
    abstract fun skillTriggerLogDao(): SkillTriggerLogDao
    // ======== 性格标签 ========
    abstract fun personalityTagDao(): PersonalityTagDao
    // ======== 角色模板 ========
    abstract fun characterTemplateDao(): CharacterTemplateDao
    abstract fun promptTemplateDao(): PromptTemplateDao
    // ======== 睡前故事 ========
    abstract fun storyRecordDao(): StoryRecordDao
    abstract fun storySegmentAudioDao(): StorySegmentAudioDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_42_43 = object : Migration(42, 43) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN isVoiceOnlyMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** A1 同步作息：新增作息统计表与共处记录表 + CharacterEntity 新增 6 个字段 */
        private val MIGRATION_44_45 = object : Migration(44, 45) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS schedule_day_stats (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        firstActiveMinutes INTEGER NOT NULL,
                        lastActiveMinutes INTEGER NOT NULL,
                        totalActiveMinutes INTEGER NOT NULL,
                        messageCount INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS cohabit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        overlapMinutes INTEGER NOT NULL,
                        source TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cohabit_logs_characterId ON cohabit_logs(characterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cohabit_logs_date ON cohabit_logs(date)")
                db.execSQL("ALTER TABLE characters ADD COLUMN scheduleTemplate TEXT NOT NULL DEFAULT 'default'")
                db.execSQL("ALTER TABLE characters ADD COLUMN scheduleEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE characters ADD COLUMN scheduleWakeMinutes INTEGER NOT NULL DEFAULT 420")
                db.execSQL("ALTER TABLE characters ADD COLUMN scheduleSleepMinutes INTEGER NOT NULL DEFAULT 1410")
                db.execSQL("ALTER TABLE characters ADD COLUMN userWakeMinutes INTEGER NOT NULL DEFAULT 450")
                db.execSQL("ALTER TABLE characters ADD COLUMN userSleepMinutes INTEGER NOT NULL DEFAULT 1440")
                db.execSQL("ALTER TABLE characters ADD COLUMN scheduleRemindEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE characters ADD COLUMN sleepLinkEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        /** A3 陪伴专注：新增 focus_sessions 表 */
        private val MIGRATION_45_46 = object : Migration(45, 46) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS focus_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        startTime INTEGER NOT NULL,
                        endTime INTEGER,
                        plannedMinutes INTEGER NOT NULL,
                        actualMinutes INTEGER NOT NULL DEFAULT 0,
                        type TEXT NOT NULL DEFAULT 'pomodoro',
                        completed INTEGER NOT NULL DEFAULT 0,
                        breakCount INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_characterId ON focus_sessions(characterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_date ON focus_sessions(date)")
            }
        }

        /** A4 共读/共影：新增 media_items / media_sessions / media_notes 三表 */
        private val MIGRATION_46_47 = object : Migration(46, 47) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS media_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL DEFAULT '',
                        cover TEXT NOT NULL DEFAULT '',
                        totalUnits INTEGER NOT NULL DEFAULT 0,
                        currentUnit INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'want',
                        rating INTEGER NOT NULL DEFAULT 0,
                        summary TEXT NOT NULL DEFAULT '',
                        tags TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_items_kind ON media_items(kind)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_items_characterId ON media_items(characterId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS media_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        itemId INTEGER NOT NULL,
                        date TEXT NOT NULL,
                        startUnit INTEGER NOT NULL DEFAULT 0,
                        endUnit INTEGER NOT NULL DEFAULT 0,
                        mood TEXT NOT NULL DEFAULT '',
                        note TEXT NOT NULL DEFAULT '',
                        durationMinutes INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(itemId) REFERENCES media_items(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_sessions_itemId ON media_sessions(itemId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_sessions_characterId ON media_sessions(characterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_sessions_date ON media_sessions(date)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS media_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        itemId INTEGER NOT NULL,
                        characterId INTEGER NOT NULL,
                        unit INTEGER NOT NULL DEFAULT 0,
                        content TEXT NOT NULL,
                        author TEXT NOT NULL DEFAULT 'user',
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(itemId) REFERENCES media_items(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_notes_itemId ON media_notes(itemId)")
            }
        }

        /**
         * v2.1 Sprint 1.D：声音克隆 — 新增 voice_profiles 表
         *
         * 旧版本 47 → 新版本 48；不修改任何已有表结构
         */
        private val MIGRATION_47_48 = object : Migration(47, 48) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS voice_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER,
                        ttsModelId TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        referenceAudioPath TEXT NOT NULL,
                        audioDurationMs INTEGER NOT NULL,
                        embeddingBlob BLOB NOT NULL,
                        exaggeration REAL NOT NULL DEFAULT 0.0,
                        createdAt INTEGER NOT NULL,
                        lastUsedAt INTEGER,
                        note TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_profiles_characterId ON voice_profiles(characterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_voice_profiles_ttsModelId ON voice_profiles(ttsModelId)")
            }
        }

        /** 剧本自定义回复：scenario_acts 表新增 allowCustomReply 字段 */
        private val MIGRATION_48_49 = object : Migration(48, 49) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scenario_acts ADD COLUMN allowCustomReply INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_49_50 = object : Migration(49, 50) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 为 chat_messages 表添加 channel 字段，用于区分消息来源（文字聊天/语音通话）
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN channel TEXT NOT NULL DEFAULT 'text'")
            }
        }

        /** A4 共读/共影增强：media_items 新增 commentDensity，media_notes 新增 isSharedMemory */
        private val MIGRATION_50_51 = object : Migration(50, 51) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN commentDensity TEXT NOT NULL DEFAULT 'normal'")
                db.execSQL("ALTER TABLE media_notes ADD COLUMN isSharedMemory INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** 技能系统 + 性格标签 + 角色模板 */
        private val MIGRATION_51_52 = object : Migration(51, 52) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 角色技能表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS character_skills (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        icon TEXT NOT NULL DEFAULT '⭐',
                        level INTEGER NOT NULL DEFAULT 1,
                        currentXp INTEGER NOT NULL DEFAULT 0,
                        xpToNextLevel INTEGER NOT NULL DEFAULT 100,
                        triggerKeywords TEXT NOT NULL DEFAULT '',
                        effectType TEXT NOT NULL DEFAULT 'STYLE',
                        effectDescription TEXT NOT NULL DEFAULT '',
                        effectPrompt TEXT NOT NULL DEFAULT '',
                        isUnlocked INTEGER NOT NULL DEFAULT 1,
                        unlockAffinity INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_character_skills_characterId ON character_skills(characterId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_character_skills_category ON character_skills(category)")

                // 技能触发记录表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS skill_trigger_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        skillId INTEGER NOT NULL,
                        characterId INTEGER NOT NULL,
                        triggerType TEXT NOT NULL,
                        messageId INTEGER,
                        xpGained INTEGER NOT NULL DEFAULT 10,
                        timestamp INTEGER NOT NULL,
                        FOREIGN KEY(skillId) REFERENCES character_skills(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_skill_trigger_logs_skillId ON skill_trigger_logs(skillId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_skill_trigger_logs_characterId ON skill_trigger_logs(characterId)")

                // 性格标签表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS personality_tags (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        characterId INTEGER NOT NULL,
                        tagName TEXT NOT NULL,
                        tagCategory TEXT NOT NULL,
                        intensity INTEGER NOT NULL DEFAULT 3,
                        promptModifier TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(characterId) REFERENCES characters(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_personality_tags_characterId ON personality_tags(characterId)")

                // 角色模板表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS character_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        icon TEXT NOT NULL DEFAULT '📋',
                        personalityTemplate TEXT NOT NULL DEFAULT '',
                        systemPromptTemplate TEXT NOT NULL DEFAULT '',
                        defaultTags TEXT NOT NULL DEFAULT '',
                        defaultSkills TEXT NOT NULL DEFAULT '',
                        isBuiltIn INTEGER NOT NULL DEFAULT 1,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())

                // 系统提示词模板表
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS prompt_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        content TEXT NOT NULL,
                        variables TEXT NOT NULL DEFAULT '',
                        isBuiltIn INTEGER NOT NULL DEFAULT 1,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        /** 睡前故事：新增故事记录表与段落音频表 */
        private val MIGRATION_52_53 = object : Migration(52, 53) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS story_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        themeKey TEXT NOT NULL,
                        themeLabel TEXT NOT NULL,
                        storyText TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        lastPlayedAt INTEGER
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS story_segment_audios (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        storyId INTEGER NOT NULL,
                        segmentIndex INTEGER NOT NULL,
                        audioFileName TEXT NOT NULL,
                        emotion TEXT NOT NULL DEFAULT 'gentle',
                        pauseAfterMs INTEGER NOT NULL DEFAULT 1500,
                        FOREIGN KEY(storyId) REFERENCES story_records(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_story_segment_audios_storyId ON story_segment_audios(storyId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_story_segment_audios_storyId_segmentIndex ON story_segment_audios(storyId, segmentIndex)")
            }
        }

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
                        MIGRATION_40_41,
                        MIGRATION_41_42,
                        MIGRATION_42_43,
                        MIGRATION_43_44,
                        MIGRATION_44_45,
                        MIGRATION_45_46,
                        MIGRATION_46_47,
                        MIGRATION_47_48,
                        MIGRATION_48_49,
                        MIGRATION_49_50,
                        MIGRATION_50_51,
                        MIGRATION_51_52,
                        MIGRATION_52_53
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