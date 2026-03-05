package com.example.lab3exam.database.dao

import androidx.room.*
import com.example.lab3exam.database.entities.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits ORDER BY createdDate DESC")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    suspend fun getHabitById(habitId: String): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabitById(habitId: String)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    // Get habits that are scheduled for a specific day
    @Query("SELECT * FROM habits WHERE selectedDays LIKE '%' || :dayName || '%' OR selectedDays = '' ORDER BY priority DESC")
    suspend fun getHabitsForDay(dayName: String): List<HabitEntity>
}