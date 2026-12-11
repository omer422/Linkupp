package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val initials: String,
    val avatarUrl: String?,
    val isVerified: Boolean,
    val isOnline: Boolean,
    val isMeshGroup: Boolean,
    val isChannel: Boolean,
    val lastMessagePreview: String,
    val timestampLabel: String,
    val unreadCount: Int,
    val pinnedMessage: String?,
    val statusSubtitle: String,
    val sortOrder: Int
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: String,
    val senderName: String,
    val isOutgoing: Boolean,
    val body: String,
    val translatedBody: String? = null,
    val translationLabel: String? = null,
    val isVoiceNote: Boolean = false,
    val voiceDuration: String? = null,
    val voiceTranscription: String? = null,
    val timestampLabel: String,
    val reactionsEncoded: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val handle: String,
    val initials: String,
    val avatarUrl: String?,
    val subtitle: String,
    val statusKind: String, // "online", "away", "offline"
    val isPendingRequest: Boolean,
    val isAdded: Boolean
)

@Entity(tableName = "call_records")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String,
    val contactName: String,
    val initials: String,
    val avatarUrl: String?,
    val callType: String, // "video", "voice"
    val direction: String, // "outgoing", "missed", "incoming"
    val timeLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "status_updates")
data class StatusUpdateEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val initials: String,
    val avatarUrl: String?,
    val isOfficial: Boolean,
    val isMine: Boolean,
    val timeAgo: String,
    val imageUrl: String?,
    val textCardBody: String?,
    val caption: String,
    val viewCount: Int,
    val replyCount: Int,
    val reactionCount: Int,
    val sortOrder: Int
)

@Entity(tableName = "story_activities")
data class StoryActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val storyId: String,
    val actorName: String,
    val initials: String,
    val avatarUrl: String?,
    val timeAgo: String,
    val kind: String, // "reaction", "reply", "view"
    val reactionEmoji: String? = null,
    val replyText: String? = null
)

@Entity(tableName = "mesh_peers")
data class MeshPeerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val initials: String,
    val avatarUrl: String?,
    val transportLabel: String,
    val signalMetric: String,
    val angleDegrees: Float,
    val distanceFraction: Float,
    val isDirectLan: Boolean,
    val isAddedContact: Boolean
)
