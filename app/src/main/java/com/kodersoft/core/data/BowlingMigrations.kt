package com.kodersoft.core.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room schema migrations from v1 through v11 for [BowlingDatabase].
 */
internal object BowlingMigrations {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `achievements` (
                    `id` TEXT NOT NULL,
                    `starsAwarded` INTEGER NOT NULL,
                    `unlockedAtMs` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `match_records` ADD COLUMN `gameMode` TEXT NOT NULL DEFAULT 'STANDARD'")
            db.execSQL("ALTER TABLE `match_records` ADD COLUMN `frameCount` INTEGER NOT NULL DEFAULT 10")
            db.execSQL("ALTER TABLE `match_records` ADD COLUMN `specialLaneId` TEXT")

            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `gameMode` TEXT NOT NULL DEFAULT 'STANDARD'")
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `frameCount` INTEGER NOT NULL DEFAULT 10")
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `specialLaneId` TEXT")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `career_wallet` (
                    `id` INTEGER NOT NULL,
                    `careerMatches` INTEGER NOT NULL DEFAULT 0,
                    `careerStrikes` INTEGER NOT NULL DEFAULT 0,
                    `strikeCoins` INTEGER NOT NULL DEFAULT 0,
                    `giftTokens` INTEGER NOT NULL DEFAULT 1,
                    `rewardMeterPoints` INTEGER NOT NULL DEFAULT 0,
                    `dailyStreak` INTEGER NOT NULL DEFAULT 0,
                    `lastPlayEpochDay` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `career_wallet` (
                    `id`, `careerMatches`, `careerStrikes`, `strikeCoins`,
                    `giftTokens`, `rewardMeterPoints`, `dailyStreak`, `lastPlayEpochDay`
                )
                VALUES (
                    1,
                    (SELECT COUNT(*) FROM `match_records`),
                    (SELECT COALESCE(SUM(`strikes`), 0) FROM `player_scores`),
                    (SELECT COUNT(*) FROM `match_records`) * 40,
                    1,
                    0,
                    0,
                    0
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `owned_cosmetics` (
                    `itemId` TEXT NOT NULL,
                    `unlockedAtMs` INTEGER NOT NULL,
                    PRIMARY KEY(`itemId`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `gift_board_unlocks` (
                    `tileKey` TEXT NOT NULL,
                    `boardId` TEXT NOT NULL,
                    `itemId` TEXT NOT NULL,
                    `unlockedAtMs` INTEGER NOT NULL,
                    PRIMARY KEY(`tileKey`)
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `framesJson` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `isAi` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `handednessName` TEXT NOT NULL DEFAULT 'RIGHT'")
            db.execSQL("ALTER TABLE `player_scores` ADD COLUMN `loadoutJson` TEXT NOT NULL DEFAULT ''")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bowler_profiles` (
                    `slotIndex` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `ballThemeName` TEXT NOT NULL,
                    `avatarName` TEXT NOT NULL DEFAULT 'STRIKER',
                    `handednessName` TEXT NOT NULL DEFAULT 'RIGHT',
                    `bumpersEnabled` INTEGER NOT NULL DEFAULT 0,
                    `hatId` TEXT NOT NULL DEFAULT 'hat_none',
                    `costumeId` TEXT NOT NULL DEFAULT 'costume_classic_polo',
                    `eyewearId` TEXT NOT NULL DEFAULT 'eye_none',
                    `titleId` TEXT NOT NULL DEFAULT 'title_rookie',
                    `skinToneIndex` INTEGER NOT NULL DEFAULT 1,
                    `hairColorIndex` INTEGER NOT NULL DEFAULT 0,
                    `matchesPlayed` INTEGER NOT NULL DEFAULT 0,
                    `highScore` INTEGER NOT NULL DEFAULT 0,
                    `totalPins` INTEGER NOT NULL DEFAULT 0,
                    `totalStrikes` INTEGER NOT NULL DEFAULT 0,
                    `totalSpares` INTEGER NOT NULL DEFAULT 0,
                    `wins` INTEGER NOT NULL DEFAULT 0,
                    `updatedAtMs` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`slotIndex`)
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `bowler_profiles` ADD COLUMN `poseSignatureJson` TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `court_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `sportName` TEXT NOT NULL,
                    `playModeLabel` TEXT NOT NULL,
                    `difficultyName` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `opponentLabel` TEXT NOT NULL,
                    `playerWon` INTEGER NOT NULL,
                    `scoreSummary` TEXT NOT NULL,
                    `playerScoreValue` INTEGER NOT NULL,
                    `opponentScoreValue` INTEGER NOT NULL,
                    `winnersCount` INTEGER NOT NULL,
                    `acesCount` INTEGER NOT NULL,
                    `smashesCount` INTEGER NOT NULL,
                    `bestRally` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `soccer_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `playModeLabel` TEXT NOT NULL,
                    `difficultyName` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `opponentLabel` TEXT NOT NULL,
                    `playerWon` INTEGER NOT NULL,
                    `scoreSummary` TEXT NOT NULL,
                    `goalsScored` INTEGER NOT NULL,
                    `shotsTaken` INTEGER NOT NULL,
                    `topBinGoals` INTEGER NOT NULL,
                    `powerGoals` INTEGER NOT NULL,
                    `bestStreak` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `balloon_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `playModeLabel` TEXT NOT NULL,
                    `difficultyName` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `winnerName` TEXT NOT NULL,
                    `playerWon` INTEGER NOT NULL,
                    `scoreSummary` TEXT NOT NULL,
                    `topScore` INTEGER NOT NULL,
                    `balloonsPopped` INTEGER NOT NULL,
                    `goldenPopped` INTEGER NOT NULL,
                    `rainbowPopped` INTEGER NOT NULL,
                    `bestCombo` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `juglr_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `playModeLabel` TEXT NOT NULL,
                    `difficultyName` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `winnerName` TEXT NOT NULL,
                    `playerWon` INTEGER NOT NULL,
                    `scoreSummary` TEXT NOT NULL,
                    `topScore` INTEGER NOT NULL,
                    `totalBounces` INTEGER NOT NULL,
                    `bestCombo` INTEGER NOT NULL,
                    `flowBonuses` INTEGER NOT NULL,
                    `goldenStarsPopped` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `paddle_smash_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `playModeLabel` TEXT NOT NULL,
                    `controlModeLabel` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `stageReached` INTEGER NOT NULL,
                    `score` INTEGER NOT NULL,
                    `bricksBroken` INTEGER NOT NULL,
                    `bestCombo` INTEGER NOT NULL,
                    `powerUpsCaught` INTEGER NOT NULL,
                    `won` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `blade_orchard_matches` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestampMs` INTEGER NOT NULL,
                    `gameMode` TEXT NOT NULL,
                    `playerMode` TEXT NOT NULL,
                    `player1Name` TEXT NOT NULL,
                    `player2Name` TEXT NOT NULL,
                    `p1Score` INTEGER NOT NULL,
                    `p2Score` INTEGER NOT NULL,
                    `bestCombo` INTEGER NOT NULL,
                    `fruitsSliced` INTEGER NOT NULL,
                    `durationSec` INTEGER NOT NULL,
                    `winnerLabel` TEXT NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
        MIGRATION_10_11
    )
}
