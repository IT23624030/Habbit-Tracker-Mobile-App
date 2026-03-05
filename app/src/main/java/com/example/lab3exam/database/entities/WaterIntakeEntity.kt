package com.example.lab3exam.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intake")
data class WaterIntakeEntity(
    @PrimaryKey val date: String, // Format: "yyyy-MM-dd" - one record per day
    val glassCount: Int,
    val goalAchieved: Boolean,
    val lastUpdated: Long = System.currentTimeMillis()
)