package com.example.ui.screens.updates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.local.StatusUpdateEntity
import com.example.data.local.StoryActivityEntity
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay

private enum class ActivityTab {
    VIEWS, REPLIES, REACTIONS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    stories: List<StatusUpdateEntity>,
    initialStoryId: String,
    activities: List<StoryActivityEntity>,
    onSelectStory: (String) -> Unit,
    onReact: (storyId: String, emoji: String) -> Unit,
    onReply: (storyId: String, reply: String) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val initialIdx = remember(stories, initialStoryId) {
        stories.indexOfFirst { it.id == initialStoryId }.coerceAtLeast(0)
    }
    var currentIndex by remember { mutableIntStateOf(initialIdx) }
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0.66f) }
    var replyText by remember { mutableStateOf("") }
    var showInsightsSheet by remember { mutableStateOf(false) }
    val floatingReactions = remember { mutableStateListOf("🔥", "❤️") }

    val story = stories.getOrNull(currentIndex) ?: return

    LaunchedEffect(story.id) {
        onSelectStory(story.id)
    }

    LaunchedEffect(currentIndex, isPaused, showInsightsSheet) {
        if (!isPaused && !showInsightsSheet) {
            while (progress < 1f) {
                delay(120L)
                progress += 0.02f
            }
            if (currentIndex < stories.lastIndex) {
                currentIndex++
                progress = 0f
            } else {
                progress = 0f
            }
        }
    }

    val quickEmojis = remember {
        listOf("❤️", "👍", "😂", "😮", "😢", "🔥", "👏", "🎉", "💯", "🚀")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Full-bleed dark media stage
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
                        Brush.verticalGradient(
                            listOf(colors.primaryContainer, colors.background)
                        )
                    )
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = story.textCardBody ?: story.caption,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xCC060B17),
                        0.45f to Color(0x33060B17),
                        1f to Color(0xE6060B17)
                    )
                )
        )

        // Left/Right tap navigation zones
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable {
                        if (currentIndex > 0) {
                            currentIndex--
                            progress = 0f
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable {
                        if (currentIndex < stories.lastIndex) {
                            currentIndex++
                            progress = 0f
                        } else {
                            onClose()
                        }
                    }
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Progress Bars + Author + Controls
            Surface(
                color = Color(0xCC060B17),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Multi-segment story progress bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stories.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                val fraction = when {
                                    idx < currentIndex -> 1f
                                    idx == currentIndex -> progress.coerceIn(0f, 1f)
                                    else -> 0f
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction)
                                        .background(
                                            if (idx == currentIndex) colors.accent else Color.White,
                                            RoundedCornerShape(999.dp)
                                        )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (story.isOfficial) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(Color(0xE6060B17), CircleShape)
                                        .border(1.dp, colors.officialGold.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = "Official",
                                        tint = colors.officialGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                LinkuppAvatar(
                                    imageUrl = story.avatarUrl,
                                    initials = story.initials,
                                    contentDescription = story.authorName,
                                    size = 36.dp
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = story.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (story.isOfficial) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0xF2060B17),
                                            border = BorderStroke(1.dp, colors.officialGold.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "Official",
                                                style = LinkuppMonoSmall,
                                                color = colors.officialGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = story.timeAgo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            StoryHeaderIconButton(
                                icon = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) "Resume story" else "Pause story",
                                onClick = { isPaused = !isPaused }
                            )
                            StoryHeaderIconButton(
                                icon = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                                onClick = { isMuted = !isMuted }
                            )
                            StoryHeaderIconButton(
                                icon = Icons.Filled.Close,
                                contentDescription = "Close story",
                                onClick = onClose,
                                modifier = Modifier.testTag("close_story_button")
                            )
                        }
                    }
                }
            }

            // Middle Chevrons + Floating Reactions + Caption Pill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x66060B17),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Previous",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0x66060B17),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Next",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(end = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        floatingReactions.takeLast(3).forEach { emoji ->
                            Text(text = emoji, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.glassCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = story.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC060B17),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showInsightsSheet = true }
                            .testTag("view_story_activity_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "View Activity (${story.viewCount})",
                                style = LinkuppMonoSmall,
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            // Viewer Mode Footer: 10 Quick-Reaction Emoji Chips + Reply Pill
            Surface(
                color = Color(0xCC060B17),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickEmojis.forEach { emoji ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.surfaceHigh.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        floatingReactions.add(emoji)
                                        onReact(story.id, emoji)
                                    }
                            ) {
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = {
                                Text(
                                    text = "Reply to status...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                focusedContainerColor = colors.glassCard.copy(alpha = 0.85f),
                                unfocusedContainerColor = colors.glassCard.copy(alpha = 0.85f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(listOf(colors.primaryContainer, colors.primary)),
                                    CircleShape
                                )
                                .border(1.dp, colors.accent.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    if (replyText.isNotBlank()) {
                                        onReply(story.id, replyText)
                                        replyText = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send reply",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInsightsSheet) {
        StoryActivityBottomSheet(
            story = story,
            activities = activities,
            onDismiss = { showInsightsSheet = false }
        )
    }
}

@Composable
private fun StoryHeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0x99060B17),
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryActivityBottomSheet(
    story: StatusUpdateEntity,
    activities: List<StoryActivityEntity>,
    onDismiss: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf(ActivityTab.VIEWS) }

    val filteredActivities = remember(activities, selectedTab) {
        when (selectedTab) {
            ActivityTab.VIEWS -> activities
            ActivityTab.REPLIES -> activities.filter { it.kind == "reply" }
            ActivityTab.REACTIONS -> activities.filter { it.kind == "reaction" }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassCard,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Handle + Close
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 40.dp, height = 4.dp)
                        .background(colors.onSurface.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                )
                Surface(
                    shape = CircleShape,
                    color = colors.background.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Back to story",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3 Segmented Tabs
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.background.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    InsightTabPill(
                        label = "Views (${story.viewCount})",
                        selected = selectedTab == ActivityTab.VIEWS,
                        onClick = { selectedTab = ActivityTab.VIEWS },
                        modifier = Modifier.weight(1f)
                    )
                    InsightTabPill(
                        label = "Replies (${story.replyCount})",
                        selected = selectedTab == ActivityTab.REPLIES,
                        onClick = { selectedTab = ActivityTab.REPLIES },
                        modifier = Modifier.weight(1f)
                    )
                    InsightTabPill(
                        label = "Reactions (${story.reactionCount})",
                        selected = selectedTab == ActivityTab.REACTIONS,
                        onClick = { selectedTab = ActivityTab.REACTIONS },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Chronological Activity Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredActivities.forEach { act ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.background.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    LinkuppAvatar(
                                        imageUrl = act.avatarUrl,
                                        initials = act.initials,
                                        contentDescription = act.actorName,
                                        size = 40.dp
                                    )
                                    Column {
                                        Text(
                                            text = act.actorName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = act.timeAgo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }

                                when (act.kind) {
                                    "reaction" -> {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.surfaceHigh,
                                            border = BorderStroke(1.dp, colors.borderSubtle)
                                        ) {
                                            Text(
                                                text = act.reactionEmoji ?: "🔥",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    "reply" -> {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.primaryContainer.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Reply",
                                                style = LinkuppMonoSmall,
                                                color = colors.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "Viewed",
                                            style = LinkuppMonoSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (!act.replyText.isNullOrBlank()) {
                                Text(
                                    text = act.replyText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 52.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer.copy(alpha = 0.72f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, colors.accent.copy(alpha = 0.38f)) else null,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accent else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}
