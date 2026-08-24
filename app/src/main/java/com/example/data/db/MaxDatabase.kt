package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ChatMessageEntity::class,
        VoiceRoutineEntity::class,
        ActionLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MaxDatabase : RoomDatabase() {
    abstract fun maxDao(): MaxDao

    companion object {
        @Volatile
        private var INSTANCE: MaxDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): MaxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MaxDatabase::class.java,
                    "max_ai_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database.maxDao())
                    }
                }
            }
        }

        private suspend fun populateInitialData(dao: MaxDao) {
            // Welcome message
            dao.insertMessage(
                ChatMessageEntity(
                    sender = "max",
                    content = "Namaste Boss! Main hoon Max, aapka personal AI device assistant! Bolo Boss, kya seva karu? Apps open karna, volume badhana, hotspot on karna, ya kisi ko reply bhejna—sab sambhal lunga!",
                    actionType = "ASSISTANT_READY",
                    actionDetails = "Max System Online"
                )
            )

            // Built-in routines
            val initialRoutines = listOf(
                VoiceRoutineEntity(
                    title = "Good Morning Boss",
                    triggerPhrase = "Good morning Max",
                    description = "Sets volume to 80%, checks settings, and greets Boss enthusiastically.",
                    iconName = "wb_sunny",
                    actionsJson = "SET_VOLUME:80,GREETING:morning",
                    isEnabled = true,
                    isBuiltIn = true
                ),
                VoiceRoutineEntity(
                    title = "Party Mode",
                    triggerPhrase = "Party mode on karo",
                    description = "Maxes out music volume to 100% and turns on flashlight beat!",
                    iconName = "celebration",
                    actionsJson = "SET_VOLUME:100,TOGGLE_TORCH:true",
                    isEnabled = true,
                    isBuiltIn = true
                ),
                VoiceRoutineEntity(
                    title = "Focus / Meeting Mode",
                    triggerPhrase = "Meeting mode on karo",
                    description = "Mutes volume, opens DND/Sound settings for zero interruptions.",
                    iconName = "do_not_disturb_on",
                    actionsJson = "SET_VOLUME:0,OPEN_SETTINGS:sound",
                    isEnabled = true,
                    isBuiltIn = true
                ),
                VoiceRoutineEntity(
                    title = "Gaming Mode",
                    triggerPhrase = "Gaming mode on",
                    description = "Optimizes volume to 90% and readies system for heavy gaming.",
                    iconName = "sports_esports",
                    actionsJson = "SET_VOLUME:90",
                    isEnabled = true,
                    isBuiltIn = true
                ),
                VoiceRoutineEntity(
                    title = "Night Mode",
                    triggerPhrase = "Good night Max",
                    description = "Turns off torch, lowers volume to 15%, and wishes Boss sweet dreams.",
                    iconName = "bedtime",
                    actionsJson = "TOGGLE_TORCH:false,SET_VOLUME:15,GREETING:night",
                    isEnabled = true,
                    isBuiltIn = true
                )
            )
            dao.insertAllRoutines(initialRoutines)
        }
    }
}
