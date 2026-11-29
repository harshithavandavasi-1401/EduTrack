package com.example.edutrack.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts", indices = [Index(value = ["email"], unique = true)])
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String,
    val passwordSalt: ByteArray,
    val passwordHash: ByteArray,
    val createdAt: Long = System.currentTimeMillis()
)
