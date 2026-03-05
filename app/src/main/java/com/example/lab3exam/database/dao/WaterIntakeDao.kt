package com.example.lab3exam.database.dao

import androidx.room.*
import com.example.lab3exam.database.entities.WaterIntakeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterIntakeDao {

    @Query("SELECT * FROM water_intake ORDER BY date DESC")
    fun getAllWaterIntakes(): Flow<List<WaterIntakeEntity>>

    @Query("SELECT * FROM water_intake WHERE date = :date")
    suspend fun getWaterIntakeByDate(date: String): WaterIntakeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterIntake(waterIntake: WaterIntakeEntity)

    @Update
    suspend fun updateWaterIntake(waterIntake: WaterIntakeEntity)

    @Delete
    suspend fun deleteWaterIntake(waterIntake: WaterIntakeEntity)

    @Query("DELETE FROM water_intake")
    suspend fun deleteAllWaterIntakes()

    // Get water intake for the last N days
    @Query("SELECT * FROM water_intake ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentWaterIntakes(limit: Int): List<WaterIntakeEntity>

    // Count days where goal was achieved
    @Query("SELECT COUNT(*) FROM water_intake WHERE goalAchieved = 1")
    suspend fun getGoalAchievedDays(): Int

    // Get average glasses per day
    @Query("SELECT AVG(glassCount) FROM water_intake")
    suspend fun getAverageGlassesPerDay(): Double?
}