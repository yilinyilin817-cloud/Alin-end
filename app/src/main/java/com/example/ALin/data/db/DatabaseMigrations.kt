package com.example.ALin.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 数据库迁移脚本集合
 * 包含从版本24到版本37的所有迁移操作
 */

/**
 * 迁移：版本24 -> 25
 * 为角色表添加多气泡功能字段
 */
val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableMultiBubble INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 迁移：版本25 -> 26
 * 为角色表添加随机签到和安静模式时间字段
 */
val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableRandomCheckIn INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN quietModeStart TEXT NOT NULL DEFAULT '23:00'")
        db.execSQL("ALTER TABLE characters ADD COLUMN quietModeEnd TEXT NOT NULL DEFAULT '07:00'")
    }
}

/**
 * 迁移：版本26 -> 27
 * 为角色表添加上下文限制和长上下文功能字段
 */
val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN contextLimit INTEGER NOT NULL DEFAULT 20")
        db.execSQL("ALTER TABLE characters ADD COLUMN enableLongContext INTEGER NOT NULL DEFAULT 1")
    }
}

/**
 * 迁移：版本27 -> 28
 * 为角色表添加聊天背景设置字段
 */
val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN chatBackgroundUrl TEXT")
        db.execSQL("ALTER TABLE characters ADD COLUMN chatBackgroundOpacity REAL NOT NULL DEFAULT 1.0")
    }
}

/**
 * 迁移：版本28 -> 29
 * 为角色表添加静音功能字段
 */
val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN isMuted INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 迁移：版本29 -> 30
 * 为角色表添加核心记忆字段
 */
val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN coreMemory TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * 迁移：版本30 -> 31
 * 为角色表添加朋友圈背景图字段
 */
val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN momentBackgroundUrl TEXT")
    }
}

/**
 * 迁移：版本31 -> 32
 * 为角色表添加语音风格和语音回复功能字段
 */
val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN voiceStyle TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE characters ADD COLUMN enableVoiceReply INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 迁移：版本32 -> 33
 * 为角色表添加多项扩展字段：语音模式、好感度、时间戳、心情值、服装等
 */
val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN enableVoiceOnlyMode INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN affinity INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN showTimestamp INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE characters ADD COLUMN moodScore INTEGER NOT NULL DEFAULT 70")
        db.execSQL("ALTER TABLE characters ADD COLUMN lastMoodEmotion TEXT NOT NULL DEFAULT '开心'")
        db.execSQL("ALTER TABLE characters ADD COLUMN currentOutfitId TEXT")
        db.execSQL("ALTER TABLE characters ADD COLUMN modelUrl TEXT")
    }
}

/**
 * 迁移：版本33 -> 34
 * 为TTS提供商表添加预设、语言、生动模式等字段
 */
val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN preset TEXT NOT NULL DEFAULT 'balance'")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN language TEXT NOT NULL DEFAULT 'auto'")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN vivid INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tts_providers ADD COLUMN promptId TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * 迁移：版本34 -> 35
 * 1. 消息表添加音频时长字段
 * 2. 重建剧本相关表，修复外键和索引问题
 */
val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE chat_messages ADD COLUMN audioDuration INTEGER")

        db.execSQL("DROP TABLE IF EXISTS `scenario_acts` ")
        db.execSQL("DROP TABLE IF EXISTS `scenarios` ")
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenarios` (
                `id` TEXT NOT NULL, 
                `title` TEXT NOT NULL, 
                `subtitle` TEXT NOT NULL, 
                `icon` TEXT NOT NULL, 
                `category` TEXT NOT NULL, 
                `difficulty` INTEGER NOT NULL, 
                `estimatedDuration` INTEGER NOT NULL, 
                `totalActs` INTEGER NOT NULL, 
                `isPremium` INTEGER NOT NULL, 
                `unlockRequirement` TEXT NOT NULL, 
                `summaryPrompt` TEXT NOT NULL, 
                PRIMARY KEY(`id`)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_acts` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `actIndex` INTEGER NOT NULL, 
                `title` TEXT NOT NULL, 
                `scenePrompt` TEXT NOT NULL, 
                `affinityThreshold` INTEGER NOT NULL, 
                `isCheckpoint` INTEGER NOT NULL, 
                `choicesJson` TEXT NOT NULL, 
                FOREIGN KEY(`scenarioId`) REFERENCES `scenarios`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_acts_scenarioId_actIndex` ON `scenario_acts` (`scenarioId`, `actIndex`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, 
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

/**
 * 迁移：版本35 -> 36
 * 重建剧情摘要表，修复外键问题
 */
val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, 
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

/**
 * 迁移：版本36 -> 37
 * 再次重建剧情摘要表，确保外键约束正确
 */
val MIGRATION_36_37 = object : Migration(36, 37) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `scenario_summaries` ")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `scenario_summaries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                `characterId` INTEGER NOT NULL, 
                `scenarioId` TEXT NOT NULL, 
                `fromAct` INTEGER NOT NULL, 
                `toAct` INTEGER NOT NULL, 
                `summary` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL,
                FOREIGN KEY(`characterId`) REFERENCES `characters`(`id`) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scenario_summaries_characterId_scenarioId_fromAct_toAct` ON `scenario_summaries` (`characterId`, `scenarioId`, `fromAct`, `toAct`)")
    }
}

/**
 * 迁移：版本37 -> 38
 * 为评论表添加回复和点赞功能字段
 */
val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE moment_comments ADD COLUMN replyToId INTEGER")
        db.execSQL("ALTER TABLE moment_comments ADD COLUMN replyToName TEXT")
        db.execSQL("ALTER TABLE moment_comments ADD COLUMN likeCount INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 迁移：版本38 -> 39
 * 为角色表添加本地模型优先字段
 */
val MIGRATION_38_39 = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN useLocalLlm INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * 迁移：版本39 -> 40
 * 确保版本一致性的空迁移
 */
val MIGRATION_39_40 = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 无需额外操作，仅为了版本对齐
    }
}

/**
 * 迁移：版本40 -> 41
 * 强制添加 useLocalLlm 字段并设置默认值，解决 schema 不匹配导致崩溃的问题
 */
val MIGRATION_40_41 = object : Migration(40, 41) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. 检查字段是否存在，不存在则添加
        val cursor = db.query("PRAGMA table_info(characters)")
        var exists = false
        while (cursor.moveToNext()) {
            val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
            if (name == "useLocalLlm") {
                exists = true
                break
            }
        }
        cursor.close()
        
        if (!exists) {
            db.execSQL("ALTER TABLE characters ADD COLUMN useLocalLlm INTEGER NOT NULL DEFAULT 0")
        }
    }
}

/**
 * 迁移：版本41 -> 42
 * 增加主动消息频率设置和上次主动消息时间记录
 */
val MIGRATION_41_42 = object : Migration(41, 42) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE characters ADD COLUMN proactiveFrequency INTEGER NOT NULL DEFAULT 2")
        db.execSQL("ALTER TABLE characters ADD COLUMN lastProactiveTime INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_43_44 = object : Migration(43, 44) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE scenario_acts ADD COLUMN atmosphere TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scenario_acts ADD COLUMN mood TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE scenario_acts ADD COLUMN bgHint TEXT NOT NULL DEFAULT ''")
    }
}
