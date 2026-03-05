package com.example.lab3exam.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mood_entries")
data class MoodEntryEntity(
    @PrimaryKey val id: String,
    val date: String, // Format: "yyyy-MM-dd"
    val mood: String, // "excellent", "good", "okay", "bad", "terrible"
    val moodValue: Int, // 1-5 rating
    val notes: String,
    val timestamp: Long = System.currentTimeMillis()
)