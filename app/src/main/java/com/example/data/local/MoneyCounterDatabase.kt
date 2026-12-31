package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CountingRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MoneyCounterDatabase : RoomDatabase() {
    abstract fun countingHistoryDao(): CountingHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyCounterDatabase? = null

        fun getInstance(context: Context): MoneyCounterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoneyCounterDatabase::class.java,
                    "money_counter_india.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
