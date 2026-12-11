package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkuppDao {
    // Conversations
    @Query("SELECT * FROM conversations ORDER BY sortOrder ASC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(items: List<ConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(item: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun markConversationRead(conversationId: String)

    @Query("UPDATE conversations SET lastMessagePreview = :preview, timestampLabel = :timeLabel WHERE id = :conversationId")
    suspend fun updateConversationPreview(conversationId: String, preview: String, timeLabel: String)

    // Messages
    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT COUNT(*) FROM chat_messages")
    fun observeMessageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(items: List<ChatMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(item: ChatMessageEntity)

    @Query("UPDATE chat_messages SET reactionsEncoded = :encoded WHERE id = :messageId")
    suspend fun updateMessageReactions(messageId: Long, encoded: String)

    // Contacts
    @Query("SELECT * FROM contacts ORDER BY isPendingRequest DESC, name ASC")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(items: List<ContactEntity>)

    @Query("UPDATE contacts SET isPendingRequest = 0, isAdded = 1, subtitle = 'E2EE key verified' WHERE id = :contactId")
    suspend fun acceptContactRequest(contactId: String)

    @Query("DELETE FROM contacts WHERE id = :contactId")
    suspend fun deleteContact(contactId: String)

    @Query("UPDATE contacts SET isAdded = 1 WHERE id = :contactId")
    suspend fun addSearchContact(contactId: String)

    // Calls
    @Query("SELECT * FROM call_records ORDER BY createdAt DESC, id DESC")
    fun observeCallRecords(): Flow<List<CallRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallRecords(items: List<CallRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallRecord(item: CallRecordEntity)

    // Statuses & Stories
    @Query("SELECT * FROM status_updates ORDER BY sortOrder ASC")
    fun observeStatusUpdates(): Flow<List<StatusUpdateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusUpdates(items: List<StatusUpdateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatusUpdate(item: StatusUpdateEntity)

    @Query("SELECT * FROM story_activities WHERE storyId = :storyId ORDER BY id ASC")
    fun observeStoryActivities(storyId: String): Flow<List<StoryActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoryActivities(items: List<StoryActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoryActivity(item: StoryActivityEntity)

    @Query("UPDATE status_updates SET reactionCount = reactionCount + 1 WHERE id = :storyId")
    suspend fun incrementStoryReactionCount(storyId: String)

    @Query("UPDATE status_updates SET replyCount = replyCount + 1 WHERE id = :storyId")
    suspend fun incrementStoryReplyCount(storyId: String)

    // Mesh Peers
    @Query("SELECT * FROM mesh_peers")
    fun observeMeshPeers(): Flow<List<MeshPeerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeshPeers(items: List<MeshPeerEntity>)

    @Query("UPDATE mesh_peers SET isAddedContact = 1 WHERE id = :peerId")
    suspend fun markPeerAdded(peerId: String)

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun countConversations(): Int
}
