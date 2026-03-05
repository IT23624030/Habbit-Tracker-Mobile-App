package com.example.lab3exam.database.dao

import androidx.room.*
import com.example.lab3exam.database.entities.HabitCompletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitCompletionDao {

    @Query("SELECT * FROM habit_completions ORDER BY timestamp DESC")
    fun getAllHabitCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND date = :date")
    suspend fun getHabitCompletion(habitId: String, date: String): HabitCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitCompletion(completion: HabitCompletionEntity)

    @Update
    suspend fun updateHabitCompletion(completion: HabitCompletionEntity)

    @Delete
    suspend fun deleteHabitCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId")
    suspend fun deleteCompletionsForHabit(habitId: String)

    @Query("DELETE FROM habit_completions")
    suspend fun deleteAllHabitCompletions()

    // Get completed habits for a specific date
    @Query("SELECT * FROM habit_completions WHERE date = :date AND isCompleted = 1")
    suspend fun getCompletedHabitsForDate(date: String): List<HabitCompletionEntity>

    // Count completed habits for a specific date
    @Query("SELECT COUNT(*) FROM habit_completions WHERE date = :date AND isCompleted = 1")
    suspend fun getCompletedHabitsCountForDate(date: String): Int

    // Get habit completion streak (consecutive days completed)
    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY date DESC")
    suspend fun getHabitCompletionHistory(habitId: String): List<HabitCompletionEntity>
}