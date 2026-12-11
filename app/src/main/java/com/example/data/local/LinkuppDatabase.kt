package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.LinkuppMedia

@Database(
    entities = [
        ConversationEntity::class,
        ChatMessageEntity::class,
        ContactEntity::class,
        CallRecordEntity::class,
        StatusUpdateEntity::class,
        StoryActivityEntity::class,
        MeshPeerEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LinkuppDatabase : RoomDatabase() {
    abstract fun dao(): LinkuppDao

    companion object {
        @Volatile
        private var INSTANCE: LinkuppDatabase? = null

        fun getInstance(context: Context): LinkuppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LinkuppDatabase::class.java,
                    "linkupp_local.db"
                ).build().also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: LinkuppDao) {
            // No placeholder data seeded per user request.
        }
    }
}
