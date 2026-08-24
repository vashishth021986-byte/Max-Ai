package com.example.data.repository

import com.example.data.db.ActionLogEntity
import com.example.data.db.ChatMessageEntity
import com.example.data.db.MaxDao
import com.example.data.db.VoiceRoutineEntity
import kotlinx.coroutines.flow.Flow

class MaxRepository(private val maxDao: MaxDao) {
    val allMessages: Flow<List<ChatMessageEntity>> = maxDao.getAllMessages()
    val allRoutines: Flow<List<VoiceRoutineEntity>> = maxDao.getAllRoutines()
    val recentActionLogs: Flow<List<ActionLogEntity>> = maxDao.getRecentActionLogs()

    suspend fun saveMessage(sender: String, content: String, actionType: String? = null, actionDetails: String? = null): Long {
        return maxDao.insertMessage(
            ChatMessageEntity(
                sender = sender,
                content = content,
                actionType = actionType,
                actionDetails = actionDetails,
                isActionExecuted = actionType != null
            )
        )
    }

    suspend fun clearMessages() {
        maxDao.clearAllMessages()
    }

    suspend fun addRoutine(routine: VoiceRoutineEntity) {
        maxDao.insertRoutine(routine)
    }

    suspend fun updateRoutine(routine: VoiceRoutineEntity) {
        maxDao.updateRoutine(routine)
    }

    suspend fun deleteRoutine(routineId: Long) {
        maxDao.deleteRoutine(routineId)
    }

    suspend fun logAction(commandText: String, actionType: String, status: String = "SUCCESS", responseSummary: String = "") {
        maxDao.insertActionLog(
            ActionLogEntity(
                commandText = commandText,
                actionType = actionType,
                status = status,
                responseSummary = responseSummary
            )
        )
    }
}
