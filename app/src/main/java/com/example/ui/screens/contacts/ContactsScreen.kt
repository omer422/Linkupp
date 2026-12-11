package com.example.ui.screens.contacts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContactRelationStatus
import com.example.data.ContactRequestUi
import com.example.data.UserSearchResultUi
import com.example.data.local.ContactEntity
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors

@Composable
fun ContactsScreen(
    contacts: List<ContactEntity>,
    incomingRequests: List<ContactRequestUi>,
    searchResults: List<UserSearchResultUi>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSendRequest: (UserSearchResultUi) -> Unit,
    onAcceptRequest: (ContactRequestUi) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onOpenChat: (ContactEntity) -> Unit,
    onCallContact: (ContactEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    var searchQuery by remember { mutableStateOf("") }

    val addedContacts = remember(contacts) { contacts.filter { it.isAdded && !it.isPendingRequest } }
    val filteredAdded = remember(addedContacts, searchQuery) {
        if (searchQuery.isBlank()) addedContacts
        else addedContacts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.handle.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header + Live Search
        Surface(
            color = colors.glassCard.copy(alpha = if (colors.isDark) 0.86f else 0.96f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contacts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.meshEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.30f))
                    ) {
                        Text(
                            text = "${addedContacts.size} Peers",
                            style = LinkuppMonoSmall,
                            color = colors.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchQueryChange(it)
                    },
                    placeholder = {
                        Text(
                            text = "Search users by username or email...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent
                            )
                        } else if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    onSearchQueryChange("")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.accent.copy(alpha = 0.45f),
                        focusedContainerColor = colors.background.copy(alpha = 0.82f),
                        unfocusedContainerColor = colors.background.copy(alpha = 0.82f),
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contacts_search_input")
                )

                // Live Firestore User Search Results
                if (searchQuery.isNotBlank()) {
                    if (!isSearching && searchResults.isEmpty()) {
                        Text(
                            text = "No users found matching \"${searchQuery.trim()}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    } else {
                        searchResults.take(5).forEach { candidate ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.glassCard,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(colors.primaryContainer.copy(alpha = 0.65f), CircleShape)
                                                .border(1.dp, colors.accent.copy(alpha = 0.35f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = candidate.initials,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.accent
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = candidate.username,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = candidate.email,
                                                style = LinkuppMonoSmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    when (candidate.relationStatus) {
                                        ContactRelationStatus.NONE -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onSendRequest(candidate) }
                                                    .testTag("add_contact_${candidate.uid}")
                                            ) {
                                                Text(
                                                    text = "Add",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        ContactRelationStatus.REQUEST_SENT -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.surfaceHigh,
                                                border = BorderStroke(1.dp, colors.borderSubtle)
                                            ) {
                                                Text(
                                                    text = "Requested",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        ContactRelationStatus.REQUEST_RECEIVED -> {
                                            val matchingReq = incomingRequests.firstOrNull { it.fromUserId == candidate.uid }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.meshEmerald.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable(enabled = matchingReq != null) {
                                                        matchingReq?.let(onAcceptRequest)
                                                    }
                                            ) {
                                                Text(
                                                    text = "Allow",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        ContactRelationStatus.ADDED -> {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.meshEmerald.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = "Added",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.meshEmerald,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Body
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (incomingRequests.isNotEmpty()) {
                item(key = "pending_requests_header", contentType = "header") {
                    Text(
                        text = "Pending Requests (${incomingRequests.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(
                    items = incomingRequests,
                    key = { it.requestId },
                    contentType = { "incoming_request" }
                ) { req ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.glassCard.copy(alpha = if (colors.isDark) 0.85f else 1f),
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LinkuppAvatar(
                                    imageUrl = null,
                                    initials = req.initials,
                                    contentDescription = req.fromUsername,
                                    size = 42.dp
                                )
                                Column {
                                    Text(
                                        text = req.fromUsername,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = req.fromEmail.ifBlank { "Wants to connect securely" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.meshEmerald.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onAcceptRequest(req) }
                                        .testTag("allow_contact_${req.requestId}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Allow",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onTertiaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.error.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onDeclineRequest(req.requestId) }
                                        .testTag("decline_contact_${req.requestId}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Decline",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "all_contacts_header", contentType = "header") {
                Text(
                    text = "All Contacts",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (filteredAdded.isEmpty()) {
                item(key = "empty_contacts", contentType = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                "No contacts yet. Search by username or email above to connect."
                            } else {
                                "No matching contacts"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            items(
                items = filteredAdded,
                key = { it.id },
                contentType = { "contact" }
            ) { contact ->
                val dotColor = when (contact.statusKind) {
                    "online" -> colors.meshEmerald
                    "away" -> colors.accent
                    else -> null
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.glassCard.copy(alpha = if (colors.isDark) 0.72f else 1f),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LinkuppAvatar(
                                imageUrl = contact.avatarUrl,
                                initials = contact.initials,
                                contentDescription = contact.name,
                                size = 44.dp,
                                statusColor = dotColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = contact.handle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceHigh,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenChat(contact) }
                                    .testTag("open_chat_${contact.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Chat with ${contact.name}",
                                        tint = colors.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceHigh,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onCallContact(contact) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = "Call ${contact.name}",
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
