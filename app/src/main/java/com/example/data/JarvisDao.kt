package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface JarvisDao {
    @Query("SELECT * FROM jarvis_logs ORDER BY timestamp DESC LIMIT 100")
    fun getAllLogs(): Flow<List<JarvisLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: JarvisLog)

    @Query("DELETE FROM jarvis_logs")
    suspend fun clearLogs()

    @Query("SELECT * FROM jarvis_tasks ORDER BY isCompleted ASC, timestamp DESC")
    fun getAllTasks(): Flow<List<JarvisTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: JarvisTask)

    @Update
    suspend fun updateTask(task: JarvisTask)

    @Query("DELETE FROM jarvis_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)
}
