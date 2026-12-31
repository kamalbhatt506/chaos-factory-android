package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LevelProgressEntity::class,
        UnlockedItemEntity::class,
        AchievementEntity::class,
        GameProfileEntity::class,
        DailyRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ChaosDatabase : RoomDatabase() {
    abstract fun chaosDao(): ChaosDao

    companion object {
        @Volatile
        private var instance: ChaosDatabase? = null

        fun getInstance(context: Context): ChaosDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChaosDatabase::class.java,
                    "chaos_factory_save.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
