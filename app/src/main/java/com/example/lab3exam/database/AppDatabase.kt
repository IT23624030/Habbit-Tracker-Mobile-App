package com.example.lab3exam.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import android.util.Log
import com.example.lab3exam.database.dao.HabitDao
import com.example.lab3exam.database.dao.MoodEntryDao
import com.example.lab3exam.database.dao.HabitCompletionDao
import com.example.lab3exam.database.dao.WaterIntakeDao
import com.example.lab3exam.database.entities.HabitEntity
import com.example.lab3exam.database.entities.MoodEntryEntity
import com.example.lab3exam.database.entities.HabitCompletionEntity
import com.example.lab3exam.database.entities.WaterIntakeEntity
import java.util.concurrent.Executors

@Database(
    entities = [
        HabitEntity::class,
        MoodEntryEntity::class,
        HabitCompletionEntity::class,
        WaterIntakeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao
    abstract fun moodEntryDao(): MoodEntryDao
    abstract fun habitCompletionDao(): HabitCompletionDao
    abstract fun waterIntakeDao(): WaterIntakeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wellness_database"
                )
                    .fallbackToDestructiveMigration() // For development - removes this in production
                    // ADD SQL QUERY LOGGING - See actual SQLite queries in Logcat
                    .setQueryCallback({ sqlQuery, bindArgs ->
                        Log.d("SQLITE_QUERY", "═══════════════════════════════════════")
                        Log.d("SQLITE_QUERY", "🗄️ SQLite Query: $sqlQuery")
                        if (bindArgs.isNotEmpty()) {
                            Log.d("SQLITE_QUERY", "📋 Parameters: [${bindArgs.joinToString(", ")}]")
                        }
                        Log.d("SQLITE_QUERY", "═══════════════════════════════════════")
                    }, Executors.newSingleThreadExecutor())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}