package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String, // "boss" or "max"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionType: String? = null,
    val actionDetails: String? = null,
    val isActionExecuted: Boolean = false
)

@Entity(tableName = "voice_routines")
data class VoiceRoutineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val triggerPhrase: String,
    val description: String,
    val iconName: String,
    val actionsJson: String, // Comma separated or json action tokens
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "action_logs")
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val commandText: String,
    val actionType: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "SUCCESS",
    val responseSummary: String = ""
)
