package com.example.ui.screens.mesh

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.EmergencyShare
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Sos
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.LinkuppMedia
import com.example.data.local.MeshPeerEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MeshSubTab(val label: String) {
    RADAR("Radar & Peers"),
    BT_EXTENDER("BT Extender"),
    SOUND_CHIRP("Sound Chirp"),
    DIRECT_P2P("Direct P2P"),
    LORA("LoRa"),
    SOS_BEACON("SOS Beacon")
}

@Composable
fun OffGridMeshScreen(
    isMeshEnabled: Boolean,
    isSosActive: Boolean,
    sosNote: String,
    peers: List<MeshPeerEntity>,
    onToggleMesh: (Boolean) -> Unit,
    onToggleSos: (Boolean, String) -> Unit,
    onAddPeerAsContact: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    var selectedTab by remember { mutableStateOf(MeshSubTab.RADAR) }
    var selectedPeerId by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Persistent Mobile Mesh Header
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Off-Grid Mesh",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.tertiaryContainer,
                            border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (isMeshEnabled) colors.meshEmerald else colors.onSurfaceVariant,
                                            CircleShape
                                        )
                                )
                                Text(
                                    text = "ZERO-INTERNET",
                                    style = LinkuppMonoSmall,
                                    color = colors.onTertiaryContainer
                                )
                            }
                        }
                    }

                    Switch(
                        checked = isMeshEnabled,
                        onCheckedChange = onToggleMesh,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.background,
                            checkedTrackColor = colors.meshEmerald,
                            uncheckedThumbColor = colors.onSurfaceVariant,
                            uncheckedTrackColor = colors.surfaceHigh
                        ),
                        modifier = Modifier.testTag("mesh_enable_switch")
                    )
                }

                if (selectedTab != MeshSubTab.SOS_BEACON) {
                    // 4 Compact Telemetry Cards (2x2)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryCard(
                                label = "Mesh Nodes",
                                value = if (isMeshEnabled) "${peers.size} Nearby" else "Paused",
                                valueColor = colors.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryCard(
                                label = "Acoustic FSK",
                                value = if (isMeshEnabled) "Always-On" else "Standby",
                                valueColor = colors.accent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TelemetryCard(
                                label = "Outbox",
                                value = "2 Queued",
                                valueColor = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryCard(
                                label = "Local E2EE",
                                value = "Zero Cloud",
                                valueColor = colors.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 6 Scrollable Sub-Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MeshSubTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        val isSos = tab == MeshSubTab.SOS_BEACON
                        val bg = when {
                            active && isSos -> colors.sosRedDeep.copy(alpha = 0.45f)
                            active -> colors.tertiaryContainer
                            else -> colors.background.copy(alpha = 0.65f)
                        }
                        val border = when {
                            isSos -> colors.sosRed.copy(alpha = if (active) 0.7f else 0.35f)
                            active -> colors.meshEmerald.copy(alpha = 0.55f)
                            else -> colors.borderSubtle
                        }
                        val textColor = when {
                            isSos && active -> colors.onSurface
                            isSos -> colors.sosRed
                            active -> colors.onTertiaryContainer
                            else -> colors.onSurfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedTab = tab }
                                .testTag("mesh_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (statusBanner != null) {
            Surface(
                color = colors.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusBanner!!,
                    style = LinkuppMonoSmall,
                    color = colors.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        when (selectedTab) {
            MeshSubTab.RADAR -> {
                RadarAndPeersContent(
                    isMeshEnabled = isMeshEnabled,
                    peers = peers,
                    selectedPeerId = selectedPeerId,
                    onSelectPeer = { selectedPeerId = it },
                    onRescan = {
                        scope.launch {
                            statusBanner = "Scanning BLE, LAN Direct & Acoustic FSK channels..."
                            delay(1200L)
                            statusBanner = "3 off-grid peers verified • Zero internet required"
                            delay(2500L)
                            statusBanner = null
                        }
                    },
                    onAddContact = {
                        val target = peers.firstOrNull { it.id == selectedPeerId } ?: peers.firstOrNull()
                        if (target != null) {
                            onAddPeerAsContact(target.id)
                            scope.launch {
                                statusBanner = "${target.name} added to local E2EE contacts"
                                delay(2200L)
                                statusBanner = null
                            }
                        }
                    }
                )
            }
            MeshSubTab.SOS_BEACON -> {
                SosBeaconContent(
                    isSosActive = isSosActive,
                    initialNote = sosNote,
                    peerCount = peers.size,
                    onBroadcastSos = onToggleSos
                )
            }
            else -> {
                TransportDetailContent(
                    tab = selectedTab,
                    isMeshEnabled = isMeshEnabled,
                    onTestSignal = { msg ->
                        scope.launch {
                            statusBanner = msg
                            delay(2200L)
                            statusBanner = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TelemetryCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.background.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = LinkuppMonoSmall,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RadarAndPeersContent(
    isMeshEnabled: Boolean,
    peers: List<MeshPeerEntity>,
    selectedPeerId: String?,
    onSelectPeer: (String) -> Unit,
    onRescan: () -> Unit,
    onAddContact: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val transition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Radar Dome
        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .size(216.dp)
                            .clip(CircleShape)
                            .background(colors.background.copy(alpha = 0.85f), CircleShape)
                            .border(1.dp, colors.meshEmerald.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val radiusPx = constraints.maxWidth / 2f

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = colors.meshEmerald.copy(alpha = 0.25f),
                                radius = size.minDimension * 0.42f,
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawCircle(
                                color = colors.meshEmerald.copy(alpha = 0.20f),
                                radius = size.minDimension * 0.27f,
                                style = Stroke(width = 1.dp.toPx())
                            )
                            if (isMeshEnabled) {
                                rotate(degrees = sweepAngle) {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            0.0f to colors.meshEmerald.copy(alpha = 0.32f),
                                            0.18f to Color.Transparent,
                                            1.0f to Color.Transparent
                                        )
                                    )
                                }
                            }
                        }

                        // Center ME Node
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LinkuppAvatar(
                                imageUrl = null,
                                initials = "ME",
                                contentDescription = "My Mesh Node",
                                size = 40.dp,
                                modifier = Modifier.border(2.dp, colors.meshEmerald, CircleShape)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.background.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "ME",
                                    style = LinkuppMonoSmall,
                                    color = colors.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Peer Pins
                        peers.forEach { peer ->
                            val rad = Math.toRadians(peer.angleDegrees.toDouble())
                            val dist = radiusPx * peer.distanceFraction
                            val dx = (cos(rad) * dist).roundToInt()
                            val dy = (sin(rad) * dist).roundToInt()
                            val pinColor = if (peer.isDirectLan) colors.accent else colors.meshEmerald
                            val isSelected = selectedPeerId == peer.id

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.background.copy(alpha = 0.92f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = pinColor.copy(alpha = if (isSelected) 0.9f else 0.5f)
                                ),
                                modifier = Modifier
                                    .offset { IntOffset(dx, dy) }
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSelectPeer(peer.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(pinColor, CircleShape)
                                    )
                                    Text(
                                        text = peer.initials,
                                        style = LinkuppMonoSmall,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Discovered Peers Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discovered Peers",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.glassCard,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRescan)
                            .testTag("mesh_rescan_button")
                    ) {
                        Text(
                            text = "Rescan",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.tertiaryContainer,
                        border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddContact)
                    ) {
                        Text(
                            text = "+ Add Contact",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Peer Cards
        items(peers, key = { it.id }) { peer ->
            val isSelected = selectedPeerId == peer.id
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.glassCard.copy(alpha = 0.86f),
                border = BorderStroke(
                    1.dp,
                    if (isSelected) colors.meshEmerald.copy(alpha = 0.6f) else colors.borderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectPeer(peer.id) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinkuppAvatar(
                            imageUrl = peer.avatarUrl,
                            initials = peer.initials,
                            contentDescription = peer.name,
                            size = 42.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = peer.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (peer.isDirectLan) colors.primaryContainer.copy(alpha = 0.65f) else colors.tertiaryContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (peer.isDirectLan) colors.accent.copy(alpha = 0.4f) else colors.meshEmerald.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = peer.transportLabel,
                                    style = LinkuppMonoSmall,
                                    color = if (peer.isDirectLan) colors.accent else colors.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = peer.signalMetric,
                        style = LinkuppMonoSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SosBeaconContent(
    isSosActive: Boolean,
    initialNote: String,
    peerCount: Int,
    onBroadcastSos: (Boolean, String) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val clipboard = LocalClipboardManager.current
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var copiedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(
            cornerRadius = 20.dp,
            borderColor = colors.sosRed.copy(alpha = 0.65f),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmergencyShare,
                            contentDescription = null,
                            tint = colors.sosRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "SOS Emergency Beacon",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSosActive) colors.sosRed else colors.surfaceHigh
                    ) {
                        Text(
                            text = if (isSosActive) "BEACON ACTIVE" else "STANDBY",
                            style = LinkuppMonoSmall,
                            color = if (isSosActive) Color.Black else colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.sosRedDeep.copy(alpha = 0.32f),
                    border = BorderStroke(1.dp, colors.sosRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(colors.sosRed, CircleShape)
                        )
                        Text(
                            text = if (isSosActive) {
                                "Acoustic + BLE + local Wi-Fi distress pulses transmitting every 4s"
                            } else {
                                "Beacon paused. Tap Broadcast below to emit multi-transport distress pulses."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Optional Distress Note",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.sosRed.copy(alpha = 0.45f),
                            focusedContainerColor = colors.background.copy(alpha = 0.82f),
                            unfocusedContainerColor = colors.background.copy(alpha = 0.82f),
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.sosRedDeep,
                    border = BorderStroke(1.dp, colors.sosRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onBroadcastSos(!isSosActive, note) }
                        .testTag("sos_broadcast_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sos,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isSosActive) "Pause SOS Beacon" else "Broadcast Emergency SOS Beacon",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.background.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString("SOS-LK-8F2A-4401 | $note"))
                            copiedNotice = true
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (copiedNotice) "Beacon Code Copied ✓" else "Copy Beacon Code",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }

        GlassCard(
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Beacon Payload ID",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "SOS-LK-8F2A-4401",
                        style = LinkuppMonoSmall,
                        color = colors.onTertiaryContainer
                    )
                }
                Text(
                    text = "$peerCount Peers Listening",
                    style = LinkuppMonoSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TransportDetailContent(
    tab: MeshSubTab,
    isMeshEnabled: Boolean,
    onTestSignal: (String) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val (icon, title, detail, metric, actionLabel) = when (tab) {
        MeshSubTab.BT_EXTENDER -> TransportMeta(
            Icons.Outlined.Bluetooth,
            "Bluetooth LE Mesh Extender",
            "Multi-hop GATT relay extends range up to 180m across nearby Android and iOS devices.",
            "TX Power: +4 dBm • Hop TTL: 4",
            "Ping BLE Relay"
        )
        MeshSubTab.SOUND_CHIRP -> TransportMeta(
            Icons.Outlined.GraphicEq,
            "Acoustic FSK Sound Chirp",
            "Encodes short E2EE key handshakes and distress payloads over 18.2–19.6 kHz ultrasonic audio.",
            "Carrier: 18.4 kHz • FEC: Reed-Solomon",
            "Emit Test Chirp"
        )
        MeshSubTab.DIRECT_P2P -> TransportMeta(
            Icons.Outlined.WifiTethering,
            "Wi-Fi Direct / LAN P2P",
            "High-bandwidth local peer sync for voice notes and spatial attachments without internet.",
            "Subnet: 192.168.49.x • Latency: 4ms",
            "Sync Local Queue"
        )
        else -> TransportMeta(
            Icons.Outlined.Sensors,
            "LoRa 915 MHz Bridge",
            "Sub-GHz long-range packet bridge for Sector 4 ridge repeaters (up to 6.4 km line-of-sight).",
            "Freq: 915.0 MHz • SF9 / BW 125",
            "Send Telemetry Beacon"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(colors.tertiaryContainer, CircleShape)
                            .border(1.dp, colors.meshEmerald.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.meshEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = if (isMeshEnabled) "ACTIVE TRANSPORT" else "MESH STANDBY",
                            style = LinkuppMonoSmall,
                            color = if (isMeshEnabled) colors.onTertiaryContainer else colors.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.background.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = metric,
                        style = LinkuppMonoSmall,
                        color = colors.accent,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.tertiaryContainer,
                    border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTestSignal("$title packet verified across 3 nearby nodes") }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

private data class TransportMeta(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val detail: String,
    val metric: String,
    val actionLabel: String
)
