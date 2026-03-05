package com.example.lab3exam.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val selectedDays: String, // Store as comma-separated string like "Monday,Wednesday,Friday"
    val priority: Int,
    val selectedIcon: String,
    val priorityText: String,
    val createdDate: Long = System.currentTimeMillis()
)