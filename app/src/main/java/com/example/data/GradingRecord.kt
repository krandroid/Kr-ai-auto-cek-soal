package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "grading_records")
data class GradingRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentName: String,
    val score: Int,
    val maxScore: Int = 100,
    val grade: String,
    val date: String,
    val subjectName: String
)
