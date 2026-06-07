package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "jarvis_logs")
data class JarvisLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val command: String,
    val response: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSuccess: Boolean = true
)

@Entity(tableName = "jarvis_tasks")
data class JarvisTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskName: String,
    val isCompleted: Boolean = false,
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val timestamp: Long = System.currentTimeMillis()
)
