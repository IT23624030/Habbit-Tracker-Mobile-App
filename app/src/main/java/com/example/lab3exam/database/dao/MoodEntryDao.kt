package com.example.lab3exam.database.dao

import androidx.room.*
import com.example.lab3exam.database.entities.MoodEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodEntryDao {

    @Query("SELECT * FROM mood_entries ORDER BY timestamp DESC")
    fun getAllMoodEntries(): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries WHERE date = :date")
    suspend fun getMoodEntryByDate(date: String): MoodEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoodEntry(moodEntry: MoodEntryEntity)

    @Update
    suspend fun updateMoodEntry(moodEntry: MoodEntryEntity)

    @Delete
    suspend fun deleteMoodEntry(moodEntry: MoodEntryEntity)

    @Query("DELETE FROM mood_entries")
    suspend fun deleteAllMoodEntries()

    @Query("SELECT COUNT(*) FROM mood_entries")
    suspend fun getMoodEntryCount(): Int

    // Get mood entries for the last N days
    @Query("SELECT * FROM mood_entries ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMoodEntries(limit: Int): List<MoodEntryEntity>

    // Get mood entries for a date range
    @Query("SELECT * FROM mood_entries WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMoodEntriesInRange(startTime: Long, endTime: Long): List<MoodEntryEntity>

    // Get average mood value for the last N days
    @Query("SELECT AVG(moodValue) FROM mood_entries WHERE timestamp > :since")
    suspend fun getAverageMoodSince(since: Long): Double?
}