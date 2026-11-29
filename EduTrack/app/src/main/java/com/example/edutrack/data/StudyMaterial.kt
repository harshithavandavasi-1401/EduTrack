package com.example.edutrack.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_materials",
    foreignKeys = [ForeignKey(
        entity = Subject::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId")]
)
data class StudyMaterial(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val type: String,
    val content: String = "",
    val uri: String = "",
    val completed: Boolean = false,
    val completedAtMillis: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)
