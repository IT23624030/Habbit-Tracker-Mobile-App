package com.example.lab3exam.database

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.lab3exam.database.entities.HabitEntity
import com.example.lab3exam.database.entities.MoodEntryEntity
import com.example.lab3exam.database.entities.WaterIntakeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DataMigrationHelper(private val context: Context) {

    private val database = AppDatabase.getDatabase(context)

    fun migrateAllDataToRoom() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                migrateHabitsData()
                migrateMoodData()
                migrateWaterData()
                markMigrationComplete()
            } catch (e: Exception) {
                Log.e("DataMigration", "Error during migration: ${e.message}")
            }
        }
    }

    private suspend fun migrateHabitsData() {
        val habitsPrefs = context.getSharedPreferences("HabitsData", Context.MODE_PRIVATE)
        val habitCount = habitsPrefs.getInt("habit_count", 0)

        Log.d("DataMigration", "Migrating $habitCount habits...")

        for (i in 0 until habitCount) {
            val habitKey = "habit_$i"
            val id = habitsPrefs.getString("${habitKey}_id", "") ?: ""
            val name = habitsPrefs.getString("${habitKey}_name", "") ?: ""
            val days = habitsPrefs.getString("${habitKey}_days", "") ?: ""
            val priority = habitsPrefs.getInt("${habitKey}_priority", 0)
            val icon = habitsPrefs.getString("${habitKey}_icon", "iconBook") ?: "iconBook"
            val priorityText =
                habitsPrefs.getString("${habitKey}_priority_text", "Medium") ?: "Medium"
            val createdDate =
                habitsPrefs.getLong("${habitKey}_createdDate_timestamp", System.currentTimeMillis())

            if (id.isNotEmpty() && name.isNotEmpty()) {
                val habitEntity = HabitEntity(
                    id = id,
                    name = name,
                    selectedDays = days,
                    priority = priority,
                    selectedIcon = icon,
                    priorityText = priorityText,
                    createdDate = createdDate
                )

                try {
                    database.habitDao().insertHabit(habitEntity)
                    Log.d("DataMigration", "Migrated habit: $name")
                } catch (e: Exception) {
                    Log.e("DataMigration", "Failed to migrate habit $name: ${e.message}")
                }
            }
        }
    }

    private suspend fun migrateMoodData() {
        val feelingPrefs = context.getSharedPreferences("FeelingData", Context.MODE_PRIVATE)
        val allPrefs = feelingPrefs.all

        Log.d("DataMigration", "Migrating mood data...")

        // Group preferences by date
        val moodsByDate = mutableMapOf<String, MutableMap<String, Any>>()

        for ((key, value) in allPrefs) {
            when {
                key.startsWith("mood_") && !key.contains("_value_") -> {
                    val date = key.removePrefix("mood_")
                    if (date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        moodsByDate.getOrPut(date) { mutableMapOf() }["mood"] = value as String
                    }
                }

                key.startsWith("mood_value_") -> {
                    val date = key.removePrefix("mood_value_")
                    if (date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        moodsByDate.getOrPut(date) { mutableMapOf() }["moodValue"] = value as Int
                    }
                }

                key.startsWith("notes_") -> {
                    val date = key.removePrefix("notes_")
                    if (date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        moodsByDate.getOrPut(date) { mutableMapOf() }["notes"] = value as String
                    }
                }

                key.startsWith("timestamp_") -> {
                    val date = key.removePrefix("timestamp_")
                    if (date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                        moodsByDate.getOrPut(date) { mutableMapOf() }["timestamp"] = value as Long
                    }
                }
            }
        }

        // Create mood entries
        for ((date, moodData) in moodsByDate) {
            val mood = moodData["mood"] as? String ?: continue
            val moodValue = moodData["moodValue"] as? Int ?: 3
            val notes = moodData["notes"] as? String ?: ""
            val timestamp = moodData["timestamp"] as? Long ?: System.currentTimeMillis()

            val moodEntry = MoodEntryEntity(
                id = "${date}_${System.currentTimeMillis()}",
                date = date,
                mood = mood,
                moodValue = moodValue,
                notes = notes,
                timestamp = timestamp
            )

            try {
                database.moodEntryDao().insertMoodEntry(moodEntry)
                Log.d("DataMigration", "Migrated mood entry for: $date")
            } catch (e: Exception) {
                Log.e("DataMigration", "Failed to migrate mood for $date: ${e.message}")
            }
        }
    }

    private suspend fun migrateWaterData() {
        val habitsPrefs = context.getSharedPreferences("HabitsData", Context.MODE_PRIVATE)
        val allPrefs = habitsPrefs.all

        Log.d("DataMigration", "Migrating water intake data...")

        for ((key, value) in allPrefs) {
            if (key.startsWith("water_count_")) {
                val date = key.removePrefix("water_count_")
                if (date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    val glassCount = value as? Int ?: 0
                    val goalAchieved = glassCount >= 8 // Assuming goal is 8 glasses

                    val waterIntake = WaterIntakeEntity(
                        date = date,
                        glassCount = glassCount,
                        goalAchieved = goalAchieved
                    )

                    try {
                        database.waterIntakeDao().insertWaterIntake(waterIntake)
                        Log.d(
                            "DataMigration",
                            "Migrated water intake for: $date ($glassCount glasses)"
                        )
                    } catch (e: Exception) {
                        Log.e(
                            "DataMigration",
                            "Failed to migrate water data for $date: ${e.message}"
                        )
                    }
                }
            }
        }
    }

    private fun markMigrationComplete() {
        val migrationPrefs = context.getSharedPreferences("Migration", Context.MODE_PRIVATE)
        migrationPrefs.edit()
            .putBoolean("data_migrated_to_room", true)
            .putLong("migration_timestamp", System.currentTimeMillis())
            .apply()

        Log.d("DataMigration", "Data migration completed successfully!")
    }

    fun isMigrationNeeded(): Boolean {
        val migrationPrefs = context.getSharedPreferences("Migration", Context.MODE_PRIVATE)
        return !migrationPrefs.getBoolean("data_migrated_to_room", false)
    }
}