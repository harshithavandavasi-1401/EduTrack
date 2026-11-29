package com.example.edutrack.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val weeklyGoalHours: Double,
    @ColumnInfo(defaultValue = "0") val ownerAccountId: Long = 0L
)
