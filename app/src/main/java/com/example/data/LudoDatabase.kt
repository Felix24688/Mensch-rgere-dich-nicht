package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MatchRecordEntity::class, MatchParticipantEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LudoDatabase : RoomDatabase() {
    abstract fun statsDao(): LudoStatsDao

    companion object {
        @Volatile
        private var INSTANCE: LudoDatabase? = null

        fun getInstance(context: Context): LudoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LudoDatabase::class.java,
                    "mensch_aergere_dich_nicht_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
