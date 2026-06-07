package com.example.data

import kotlinx.coroutines.flow.Flow

class JarvisRepository(private val dao: JarvisDao) {
    val allLogs: Flow<List<JarvisLog>> = dao.getAllLogs()
    val allTasks: Flow<List<JarvisTask>> = dao.getAllTasks()

    suspend fun insertLog(log: JarvisLog) {
        dao.insertLog(log)
    }

    suspend fun clearLogs() {
        dao.clearLogs()
    }

    suspend fun insertTask(task: JarvisTask) {
        dao.insertTask(task)
    }

    suspend fun updateTask(task: JarvisTask) {
        dao.updateTask(task)
    }

    suspend fun deleteTaskById(id: Int) {
        dao.deleteTaskById(id)
    }
}
