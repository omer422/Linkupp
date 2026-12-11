package com.example.ui.screens.chats

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalChatFontScale
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val OutgoingBubbleShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 6.dp,
    bottomEnd = 20.dp,
    bottomStart = 20.dp
)

private val IncomingBubbleShape = RoundedCornerShape(
    topStart = 6.dp,
    topEnd = 20.dp,
    bottomEnd = 20.dp,
    bottomStart = 20.dp
)

private val QuickSmartReplies = listOf("Lock 915 MHz", "Verify keys", "Copy that ✓")

@Composable
fun ActiveChatScreen(
    conversation: ConversationEntity,
    messages: List<ChatMessageEntity>,
    sendingMessageIds: Set<Long> = emptySet(),
    onBack: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onSendText: (String) -> Unit,
    onSendVoiceNote: (String) -> Unit,
    onReactMessage: (ChatMessageEntity, String) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val fontScale = LocalChatFontScale.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)

    var composerText by remember { mutableStateOf("") }
    var isVoiceRecordingBar by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(14) }
    var playingVoiceMessageId by remember { mutableStateOf<Long?>(null) }
    var showAiSummaryDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    LaunchedEffect(isVoiceRecordingBar) {
        if (isVoiceRecordingBar) {
            while (true) {
                delay(1000L)
                recordSeconds = (recordSeconds + 1) % 60
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
        // Topbar
        Surface(
            color = colors.glassCard.copy(alpha = if (colors.isDark) 0.88f else 0.96f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to chats",
                            tint = colors.onSurface
                        )
                    }
                    LinkuppAvatar(
                        imageUrl = conversation.avatarUrl,
                        initials = conversation.initials,
                        contentDescription = conversation.title,
                        size = 36.dp,
                        statusColor = if (conversation.isOnline) colors.meshEmerald else null
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = conversation.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (conversation.isVerified) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = conversation.statusSubtitle,
                            style = LinkuppMonoSmall,
                            color = colors.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onStartVoiceCall,
                        modifier = Modifier.testTag("chat_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = "Voice Call",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAiSummaryDialog = true }
                            .testTag("ai_summary_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "AI Summary",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = colors.glassCard
                        ) {
                            DropdownMenuItem(
                                text = { Text("Video Call", color = colors.onSurface) },
                                onClick = {
                                    showMoreMenu = false
                                    onStartVideoCall()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("AI Thread Summary", color = colors.onSurface) },
                                onClick = {
                                    showMoreMenu = false
                                    showAiSummaryDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isVoiceRecordingBar) "Switch to Text Input" else "Record Voice Note",
                                        color = colors.onSurface
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    isVoiceRecordingBar = !isVoiceRecordingBar
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sticky Pinned Message Bar
        if (!conversation.pinnedMessage.isNullOrBlank()) {
            Surface(
                color = colors.surfaceHigh.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = "Pinned",
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = conversation.pinnedMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.background.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                scope.launch { listState.animateScrollToItem(0) }
                            }
                    ) {
                        Text(
                            text = "Jump",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Message Thread
            LazyColumn(
                state = listState,
                reverseLayout = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id },
                    contentType = { msg ->
                        when {
                            msg.isVoiceNote -> "voice_note"
                            msg.isOutgoing -> "outgoing_text"
                            else -> "incoming_text"
                        }
                    }
                ) { msg ->
                    MessageBubbleItem(
                        message = msg,
                        fontScale = fontScale,
                        isSending = msg.id in sendingMessageIds,
                        isPlaying = playingVoiceMessageId == msg.id,
                        onTogglePlayVoice = {
                            playingVoiceMessageId = if (playingVoiceMessageId == msg.id) null else msg.id
                        },
                        onTapReaction = { emoji -> onReactMessage(msg, emoji) }
                    )
                }
            }

            // Footer: AI Smart Replies + Voice Recording Bar or Text Input
            Surface(
                color = colors.glassCard.copy(alpha = if (colors.isDark) 0.92f else 0.98f),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                // AI Smart Replies
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "AI Smart Replies",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    QuickSmartReplies.forEach { reply ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surfaceHigh.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSendText(reply) }
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (isVoiceRecordingBar) {
                    ActiveVoiceRecordingBar(
                        seconds = recordSeconds,
                        onCancelToText = { isVoiceRecordingBar = false },
                        onSendVoiceNote = {
                            val formatted = "0:%02d".format(recordSeconds.coerceAtLeast(1))
                            onSendVoiceNote(formatted)
                            recordSeconds = 0
                            isVoiceRecordingBar = false
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = composerText,
                            onValueChange = { composerText = it },
                            placeholder = {
                                Text(
                                    text = "Message ${conversation.title}...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedContainerColor = colors.background.copy(alpha = 0.85f),
                                unfocusedContainerColor = colors.background.copy(alpha = 0.85f),
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )

                        if (composerText.isBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        recordSeconds = 1
                                        isVoiceRecordingBar = true
                                    }
                                    .testTag("start_voice_record_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Record voice note",
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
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
                                        onSendText(composerText)
                                        composerText = ""
                                    }
                                    .testTag("send_message_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showAiSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showAiSummaryDialog = false },
            containerColor = colors.glassCard,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent
                    )
                    Text("AI Thread Summary", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• North roof mesh node is active and verified (${conversation.pinnedMessage ?: "E2EE"}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "• Signal latency measured under 12ms across 3 mesh hops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "• Relay 2 battery reserve reported at 94% via voice note transcription.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Messages processed locally in your E2EE session (${messages.size} messages).",
                        style = LinkuppMonoSmall,
                        color = colors.onTertiaryContainer
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAiSummaryDialog = false }) {
                    Text("Done", color = colors.accent)
                }
            }
        )
    }
}

@Composable
private fun MessageBubbleItem(
    message: ChatMessageEntity,
    fontScale: Float,
    isSending: Boolean,
    isPlaying: Boolean,
    onTogglePlayVoice: () -> Unit,
    onTapReaction: (String) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val baseBodyStyle = MaterialTheme.typography.bodyMedium
    val bodyStyle = remember(fontScale, baseBodyStyle) {
        baseBodyStyle.copy(
            fontSize = (14f * fontScale).sp,
            lineHeight = (20f * fontScale).sp
        )
    }
    val outgoingBrush = remember(colors.primaryContainer, colors.primary) {
        Brush.horizontalGradient(listOf(colors.primaryContainer, colors.primary))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (message.isOutgoing) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(
                        brush = outgoingBrush,
                        shape = OutgoingBubbleShape
                    )
                    .border(1.dp, colors.accent.copy(alpha = 0.30f), OutgoingBubbleShape)
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (message.isVoiceNote) {
                        VoiceNoteContent(
                            duration = message.voiceDuration ?: "0:14",
                            transcription = message.voiceTranscription,
                            isPlaying = isPlaying,
                            isOutgoing = true,
                            onTogglePlay = onTogglePlayVoice
                        )
                    } else {
                        Text(
                            text = message.body,
                            style = bodyStyle,
                            color = colors.onPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isSending) "Sending..." else message.timestampLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimary.copy(alpha = 0.82f)
                        )
                        Icon(
                            imageVector = if (isSending) Icons.Outlined.Schedule else Icons.Filled.DoneAll,
                            contentDescription = if (isSending) "Sending" else "Encrypted and sent",
                            tint = if (isSending) colors.onPrimary.copy(alpha = 0.72f) else colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = IncomingBubbleShape,
                color = colors.glassCard.copy(alpha = if (colors.isDark) 0.85f else 1f),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message.isVoiceNote) {
                        VoiceNoteContent(
                            duration = message.voiceDuration ?: "0:18",
                            transcription = message.voiceTranscription,
                            isPlaying = isPlaying,
                            isOutgoing = false,
                            onTogglePlay = onTogglePlayVoice
                        )
                    } else {
                        Text(
                            text = message.body,
                            style = bodyStyle,
                            color = colors.onSurface
                        )
                        if (!message.translatedBody.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.background.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = message.translationLabel ?: "Translated to English",
                                        style = LinkuppMonoSmall,
                                        color = colors.accent
                                    )
                                    Text(
                                        text = message.translatedBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = message.timestampLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            if (message.reactionsEncoded.isNotBlank()) {
                val reactionPairs = remember(message.reactionsEncoded) {
                    message.reactionsEncoded.split(",").mapNotNull { part ->
                        val kv = part.split(":")
                        if (kv.size == 2) kv[0] to (kv[1].toIntOrNull() ?: 1) else null
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reactionPairs.forEach { (emoji, count) ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.surfaceHigh,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onTapReaction(emoji) }
                        ) {
                            Text(
                                text = "$emoji $count",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteContent(
    duration: String,
    transcription: String?,
    isPlaying: Boolean,
    isOutgoing: Boolean,
    onTogglePlay: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val heights = remember { listOf(12, 20, 16, 24, 12, 20, 16, 12) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isOutgoing) colors.onPrimary.copy(alpha = 0.2f) else colors.primary, CircleShape)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                heights.forEachIndexed { idx, h ->
                    val highlighted = isPlaying || idx < 4
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(h.dp)
                            .background(
                                color = if (highlighted) {
                                    if (isOutgoing) colors.onPrimary else colors.accent
                                } else {
                                    colors.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                shape = RoundedCornerShape(999.dp)
                            )
                    )
                }
            }

            Text(
                text = duration,
                style = LinkuppMonoSmall,
                color = if (isOutgoing) colors.onPrimary else colors.onSurfaceVariant
            )
        }

        if (!transcription.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.background.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "AI Transcription",
                        style = LinkuppMonoSmall,
                        color = colors.accent
                    )
                    Text(
                        text = transcription,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveVoiceRecordingBar(
    seconds: Int,
    onCancelToText: () -> Unit,
    onSendVoiceNote: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val transition = rememberInfiniteTransition(label = "voice_bars")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulse"
    )
    val barHeights = remember { listOf(8, 16, 24, 12, 20, 16, 24, 12, 20, 8) }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.background.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onCancelToText,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("cancel_recording_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Cancel recording and switch to keyboard",
                    tint = colors.error,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onCancelToText,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = "Type message",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colors.error.copy(alpha = pulse), CircleShape)
                )
                Text(
                    text = "00:%02d".format(seconds),
                    style = LinkuppMonoSmall,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    barHeights.forEachIndexed { idx, h ->
                        val factor = if (idx % 2 == 0) pulse else (1.45f - pulse)
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((h * factor).coerceIn(6f, 24f).dp)
                                .background(colors.accent, RoundedCornerShape(999.dp))
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(colors.primaryContainer, colors.primary)),
                        CircleShape
                    )
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onSendVoiceNote)
                    .testTag("send_voice_note_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send voice note",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
