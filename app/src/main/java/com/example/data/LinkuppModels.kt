package com.example.data

data class UserDirectoryEntry(
    val uid: String,
    val username: String,
    val email: String,
    val initials: String,
    val presenceStatus: String = "online"
)

data class ContactRequestUi(
    val requestId: String,
    val fromUserId: String,
    val fromUsername: String,
    val fromEmail: String,
    val initials: String
)

enum class ContactRelationStatus {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    ADDED
}

data class UserSearchResultUi(
    val uid: String,
    val username: String,
    val email: String,
    val initials: String,
    val relationStatus: ContactRelationStatus
)
