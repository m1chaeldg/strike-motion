package com.kodersoft.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MatchRecordEntity::class,
        PlayerScoreEntity::class,
        AchievementEntity::class,
        CareerWalletEntity::class,
        OwnedCosmeticEntity::class,
        GiftBoardUnlockEntity::class,
        BowlerProfileEntity::class,
        CourtMatchRecordEntity::class,
        SoccerMatchRecordEntity::class,
        BalloonMatchRecordEntity::class,
        JuglrMatchRecordEntity::class,
        PaddleSmashMatchRecordEntity::class,
        BladeOrchardMatchRecordEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class BowlingDatabase : RoomDatabase() {
    abstract fun bowlingDao(): BowlingDao

    companion object {
        @Volatile
        private var INSTANCE: BowlingDatabase? = null

        fun getInstance(context: Context): BowlingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BowlingDatabase::class.java,
                    "strike_motion_db"
                )
                    .addMigrations(*BowlingMigrations.ALL)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
