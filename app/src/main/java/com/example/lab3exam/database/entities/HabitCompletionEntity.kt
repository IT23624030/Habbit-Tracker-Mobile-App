package com.example.lab3exam.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habit_completions", primaryKeys = ["habitId", "date"])
data class HabitCompletionEntity(
    val habitId: String,
    val date: String, // Format: "yyyy-MM-dd"
    val isCompleted: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)