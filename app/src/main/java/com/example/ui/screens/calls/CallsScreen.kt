package com.example.ui.screens.calls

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AddIcCall
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LinkuppMedia
import com.example.data.local.CallRecordEntity
import com.example.data.local.ContactEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors

private enum class CallFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    DIALED("Dialed")
}

@Composable
fun CallsScreen(
    callRecords: List<CallRecordEntity>,
    contacts: List<ContactEntity>,
    onStartCall: (contactId: String, name: String, initials: String, avatarUrl: String?, isVideo: Boolean, isIncoming: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CallFilter.ALL) }
    var showMenu by remember { mutableStateOf(false) }

    val filteredCalls = remember(callRecords, searchQuery, selectedFilter) {
        callRecords.filter { record ->
            val matchesFilter = when (selectedFilter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> record.direction == "missed"
                CallFilter.DIALED -> record.direction == "outgoing"
            }
            val matchesQuery = searchQuery.isBlank() ||
                record.contactName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val quickPickerContact = remember(contacts) {
        contacts.firstOrNull { it.isAdded } ?: contacts.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header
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
                        text = "Calls",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(colors.primaryContainer, colors.primary)),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable(enabled = quickPickerContact != null) {
                                    quickPickerContact?.let { contact ->
                                        onStartCall(
                                            contact.id,
                                            contact.name,
                                            contact.initials,
                                            contact.avatarUrl,
                                            true,
                                            false
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("new_call_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddIcCall,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "New Call",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPrimary
                                )
                            }
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Call options",
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = colors.glassCard
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Simulate Incoming Video Call", color = colors.onSurface) },
                                    enabled = quickPickerContact != null,
                                    onClick = {
                                        showMenu = false
                                        quickPickerContact?.let { contact ->
                                            onStartCall(
                                                contact.id,
                                                contact.name,
                                                contact.initials,
                                                contact.avatarUrl,
                                                true,
                                                true
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search call history...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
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
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedContainerColor = colors.background.copy(alpha = 0.72f),
                        unfocusedContainerColor = colors.background.copy(alpha = 0.72f),
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Filter chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CallFilter.entries.forEach { filter ->
                        val active = selectedFilter == filter
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) colors.primaryContainer.copy(alpha = 0.70f) else colors.background.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accent.copy(alpha = 0.40f) else colors.borderSubtle
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedFilter = filter }
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Call Log + Start a Call Quick Picker
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredCalls, key = { it.id }) { call ->
                val isMissed = call.direction == "missed"
                val isVideo = call.callType == "video"
                val subtitleLabel = buildString {
                    append(if (isMissed) "Missed " else "Outgoing ")
                    append(if (isVideo) "Video" else "Voice")
                    append(" • ")
                    append(call.timeLabel)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMissed) colors.error.copy(alpha = 0.12f) else colors.glassCard.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (isMissed) colors.error.copy(alpha = 0.28f) else colors.borderSubtle
                    ),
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
                                imageUrl = call.avatarUrl,
                                initials = call.initials,
                                contentDescription = call.contactName,
                                size = 44.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = call.contactName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceHigh,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onStartCall(
                                        call.contactId,
                                        call.contactName,
                                        call.initials,
                                        call.avatarUrl,
                                        isVideo,
                                        false
                                    )
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Outlined.Videocam else Icons.Outlined.Call,
                                    contentDescription = if (isVideo) "Video call" else "Voice call",
                                    tint = if (isVideo) colors.accent else colors.meshEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Start a Call Quick Picker card
            if (quickPickerContact != null) {
                item {
                    GlassCard(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Start a Call",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "E2EE 🔒",
                                    style = LinkuppMonoSmall,
                                    color = colors.onTertiaryContainer
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = quickPickerContact.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.meshEmerald.copy(alpha = 0.16f),
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onStartCall(
                                                        quickPickerContact.id,
                                                        quickPickerContact.name,
                                                        quickPickerContact.initials,
                                                        quickPickerContact.avatarUrl,
                                                        false,
                                                        false
                                                    )
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Call,
                                                    contentDescription = "Voice call ${quickPickerContact.name}",
                                                    tint = colors.meshEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onStartCall(
                                                        quickPickerContact.id,
                                                        quickPickerContact.name,
                                                        quickPickerContact.initials,
                                                        quickPickerContact.avatarUrl,
                                                        true,
                                                        false
                                                    )
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Videocam,
                                                    contentDescription = "Video call ${quickPickerContact.name}",
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(16.dp)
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
    }
}
