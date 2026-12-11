package com.example.ui.screens.updates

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.LinkuppMedia
import com.example.data.local.StatusUpdateEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import com.example.ui.theme.MeshEmerald
import com.example.ui.theme.OfficialGold

@Composable
fun UpdatesScreen(
    statuses: List<StatusUpdateEntity>,
    onOpenStory: (String) -> Unit,
    onCreateStatus: (caption: String, textCardBody: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    var showCreateModal by remember { mutableStateOf(false) }
    var isTextStatusMode by remember { mutableStateOf(false) }
    var newStatusText by remember { mutableStateOf("") }

    val myStatus = remember(statuses) { statuses.firstOrNull { it.isMine } }
    val officialStatus = remember(statuses) { statuses.firstOrNull { it.isOfficial } }
    val recentStatuses = remember(statuses) { statuses.filter { !it.isMine && !it.isOfficial } }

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
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Updates",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                isTextStatusMode = false
                                showCreateModal = true
                            }
                            .testTag("new_status_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New Status",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceHigh,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                isTextStatusMode = true
                                showCreateModal = true
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Status options",
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Single-column feed
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // My Status Hero Card
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenStory(myStatus?.id ?: "story_mine") },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box {
                                LinkuppAvatar(
                                    imageUrl = myStatus?.avatarUrl,
                                    initials = myStatus?.initials ?: "ME",
                                    contentDescription = "My Status",
                                    size = 52.dp,
                                    ringBrush = Brush.linearGradient(listOf(CyanHighlight, MeshEmerald))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp)
                                        .background(colors.primary, CircleShape)
                                        .border(2.dp, colors.background, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoCamera,
                                        contentDescription = "Update status",
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "My Status",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "${myStatus?.viewCount ?: 24} views • ${myStatus?.timeAgo ?: "18m ago"}",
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
                                shape = RoundedCornerShape(999.dp),
                                color = colors.background.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        isTextStatusMode = false
                                        showCreateModal = true
                                    }
                            ) {
                                Text(
                                    text = "Photo / Video",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.background.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        isTextStatusMode = true
                                        showCreateModal = true
                                    }
                            ) {
                                Text(
                                    text = "Text / Draw",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Official Status Card
            if (officialStatus != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PINNED OFFICIAL",
                            style = LinkuppMonoSmall,
                            color = colors.officialGold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.officialGold.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.officialGold.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenStory(officialStatus.id) }
                                .testTag("pinned_official_story")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                Brush.linearGradient(listOf(OfficialGold, CyanHighlight)),
                                                CircleShape
                                            )
                                            .padding(2.dp)
                                            .background(colors.background, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = "Linkupp Official",
                                            tint = colors.officialGold,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = officialStatus.authorName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = colors.officialGold.copy(alpha = 0.22f),
                                                border = BorderStroke(1.dp, colors.officialGold.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = "Official",
                                                    style = LinkuppMonoSmall,
                                                    color = colors.officialGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Mesh Relay v2.4 Live • ${officialStatus.timeAgo}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (!officialStatus.imageUrl.isNullOrBlank()) {
                                    SubcomposeAsyncImage(
                                        model = officialStatus.imageUrl,
                                        contentDescription = "Official status preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, colors.officialGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Updates 2-Column Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RECENT UPDATES",
                        style = LinkuppMonoSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        recentStatuses.take(2).forEachIndexed { idx, story ->
                            RecentStoryCard(
                                story = story,
                                highlight = idx == 0,
                                onClick = { onOpenStory(story.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateModal) {
        AlertDialog(
            onDismissRequest = { showCreateModal = false },
            containerColor = colors.glassCard,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isTextStatusMode) "New Text Status" else "Post Photo Status",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newStatusText,
                        onValueChange = { newStatusText = it },
                        placeholder = {
                            Text(
                                text = "Share an encrypted update with peers...",
                                color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val content = newStatusText.ifBlank { "Sector 4 signal clear — E2EE active" }
                        onCreateStatus(
                            content,
                            if (isTextStatusMode) content else null
                        )
                        newStatusText = ""
                        showCreateModal = false
                    }
                ) {
                    Text("Publish", color = colors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateModal = false }) {
                    Text("Cancel", color = colors.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun RecentStoryCard(
    story: StatusUpdateEntity,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.glassCard.copy(alpha = if (highlight) 0.86f else 0.68f),
        border = BorderStroke(
            1.dp,
            if (highlight) colors.accent.copy(alpha = 0.35f) else colors.borderSubtle
        ),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
            ) {
                if (!story.imageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = story.imageUrl,
                        contentDescription = story.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(colors.primaryContainer, colors.background)
                                )
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = story.textCardBody ?: story.caption,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                LinkuppAvatar(
                    imageUrl = story.avatarUrl,
                    initials = story.initials,
                    contentDescription = story.authorName,
                    size = 32.dp,
                    ringBrush = if (highlight) {
                        Brush.linearGradient(listOf(ElectricBlue, CyanHighlight))
                    } else null,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = story.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = story.timeAgo,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlight) colors.accent else colors.onSurfaceVariant
                )
            }
        }
    }
}
