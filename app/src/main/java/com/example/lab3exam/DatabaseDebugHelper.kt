package com.example.lab3exam

import android.content.Context
import android.util.Log
import com.example.lab3exam.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DatabaseDebugHelper(private val context: Context) {

    private val database = AppDatabase.getDatabase(context)

    fun logAllDatabaseContents() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("DATABASE_DEBUG", "==========================================")
                Log.d("DATABASE_DEBUG", "        DATABASE CONTENTS VIEWER")
                Log.d("DATABASE_DEBUG", "==========================================")

                logHabits()
                logMoodEntries()
                logHabitCompletions()
                logWaterIntake()

                Log.d("DATABASE_DEBUG", "==========================================")
                Log.d("DATABASE_DEBUG", "        END OF DATABASE CONTENTS")
                Log.d("DATABASE_DEBUG", "==========================================")

            } catch (e: Exception) {
                Log.e("DATABASE_DEBUG", "Error reading database: ${e.message}")
            }
        }
    }

    private suspend fun logHabits() {
        try {
            val habits = database.habitDao().getAllHabits()
            habits.collect { habitList ->
                Log.d("DATABASE_DEBUG", "")
                Log.d("DATABASE_DEBUG", "📋 HABITS TABLE (${habitList.size} records):")
                Log.d("DATABASE_DEBUG", "----------------------------------------")

                if (habitList.isEmpty()) {
                    Log.d("DATABASE_DEBUG", "No habits found")
                } else {
                    habitList.forEachIndexed { index, habit ->
                        Log.d("DATABASE_DEBUG", "Habit ${index + 1}:")
                        Log.d("DATABASE_DEBUG", "  ID: ${habit.id}")
                        Log.d("DATABASE_DEBUG", "  Name: ${habit.name}")
                        Log.d("DATABASE_DEBUG", "  Days: ${habit.selectedDays}")
                        Log.d(
                            "DATABASE_DEBUG",
                            "  Priority: ${habit.priority} (${habit.priorityText})"
                        )
                        Log.d("DATABASE_DEBUG", "  Icon: ${habit.selectedIcon}")
                        Log.d("DATABASE_DEBUG", "  Created: ${java.util.Date(habit.createdDate)}")
                        Log.d("DATABASE_DEBUG", "")
                    }
                }

                // Only log once, then stop collecting
                return@collect
            }
        } catch (e: Exception) {
            Log.e("DATABASE_DEBUG", "Error reading habits: ${e.message}")
        }
    }

    private suspend fun logMoodEntries() {
        try {
            val moods = database.moodEntryDao().getRecentMoodEntries(10)
            Log.d("DATABASE_DEBUG", "😊 MOOD ENTRIES TABLE (${moods.size} recent records):")
            Log.d("DATABASE_DEBUG", "----------------------------------------")

            if (moods.isEmpty()) {
                Log.d("DATABASE_DEBUG", "No mood entries found")
            } else {
                moods.forEachIndexed { index, mood ->
                    Log.d("DATABASE_DEBUG", "Mood ${index + 1}:")
                    Log.d("DATABASE_DEBUG", "  ID: ${mood.id}")
                    Log.d("DATABASE_DEBUG", "  Date: ${mood.date}")
                    Log.d("DATABASE_DEBUG", "  Mood: ${mood.mood} (${mood.moodValue}/5)")
                    Log.d("DATABASE_DEBUG", "  Notes: ${mood.notes}")
                    Log.d("DATABASE_DEBUG", "  Timestamp: ${java.util.Date(mood.timestamp)}")
                    Log.d("DATABASE_DEBUG", "")
                }
            }
        } catch (e: Exception) {
            Log.e("DATABASE_DEBUG", "Error reading mood entries: ${e.message}")
        }
    }

    private suspend fun logHabitCompletions() {
        try {
            val completions = database.habitCompletionDao().getAllHabitCompletions()
            completions.collect { completionList ->
                Log.d(
                    "DATABASE_DEBUG",
                    "✓ HABIT COMPLETIONS TABLE (${completionList.size} records):"
                )
                Log.d("DATABASE_DEBUG", "----------------------------------------")

                if (completionList.isEmpty()) {
                    Log.d("DATABASE_DEBUG", "No habit completions found")
                } else {
                    completionList.take(10).forEachIndexed { index, completion ->
                        Log.d("DATABASE_DEBUG", "Completion ${index + 1}:")
                        Log.d("DATABASE_DEBUG", "  Habit ID: ${completion.habitId}")
                        Log.d("DATABASE_DEBUG", "  Date: ${completion.date}")
                        Log.d("DATABASE_DEBUG", "  Completed: ${completion.isCompleted}")
                        Log.d(
                            "DATABASE_DEBUG",
                            "  Timestamp: ${java.util.Date(completion.timestamp)}"
                        )
                        Log.d("DATABASE_DEBUG", "")
                    }
                    if (completionList.size > 10) {
                        Log.d("DATABASE_DEBUG", "... and ${completionList.size - 10} more records")
                    }
                }

                // Only log once, then stop collecting
                return@collect
            }
        } catch (e: Exception) {
            Log.e("DATABASE_DEBUG", "Error reading habit completions: ${e.message}")
        }
    }

    private suspend fun logWaterIntake() {
        try {
            val waterRecords = database.waterIntakeDao().getRecentWaterIntakes(7)
            Log.d("DATABASE_DEBUG", "💧 WATER INTAKE TABLE (${waterRecords.size} recent records):")
            Log.d("DATABASE_DEBUG", "----------------------------------------")

            if (waterRecords.isEmpty()) {
                Log.d("DATABASE_DEBUG", "No water intake records found")
            } else {
                waterRecords.forEachIndexed { index, water ->
                    Log.d("DATABASE_DEBUG", "Water ${index + 1}:")
                    Log.d("DATABASE_DEBUG", "  Date: ${water.date}")
                    Log.d("DATABASE_DEBUG", "  Glasses: ${water.glassCount}")
                    Log.d("DATABASE_DEBUG", "  Goal Achieved: ${water.goalAchieved}")
                    Log.d("DATABASE_DEBUG", "  Last Updated: ${java.util.Date(water.lastUpdated)}")
                    Log.d("DATABASE_DEBUG", "")
                }
            }
        } catch (e: Exception) {
            Log.e("DATABASE_DEBUG", "Error reading water intake: ${e.message}")
        }
    }
}