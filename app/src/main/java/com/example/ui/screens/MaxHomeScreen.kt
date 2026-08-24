package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ChatMessageItem
import com.example.ui.components.LiveVoiceBar
import com.example.ui.components.MaxAiCoreOrb
import com.example.ui.components.QuickActionGrid
import com.example.ui.theme.BossGold
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MaxViewModel

@Composable
fun MaxHomeScreen(
    viewModel: MaxViewModel,
    onNavigateToControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val systemStatus by viewModel.systemStatus.collectAsStateWithLifecycle()
    val bossName by viewModel.bossNickname.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val liveRmsDb by viewModel.liveRmsDb.collectAsStateWithLifecycle()
    val partialSpeech by viewModel.partialSpeech.collectAsStateWithLifecycle()
    val isTtsEnabled by viewModel.isTtsAutoSpeak.collectAsStateWithLifecycle()
    val isWakeWordEnabled by viewModel.isWakeWordEnabled.collectAsStateWithLifecycle()
    val chosenWakeWord by viewModel.chosenWakeWord.collectAsStateWithLifecycle()
    val isWakeMonitoring by viewModel.isWakeWordMonitoring.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.actionEvent) {
        viewModel.actionEvent.collect { eventMsg ->
            snackbarHostState.showSnackbar("⚡ $eventMsg")
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val quickCommands = listOf(
        "🔥 Hotspot ON karo",
        "🔦 Flashlight ON",
        "🔊 Volume 100% karo",
        "💬 WhatsApp kholo",
        "🎉 Party Mode ON",
        "📞 Dialer kholo",
        "🔇 Phone mute karo",
        "📷 Camera open karo",
        "Good morning Max",
        "How are you Max?"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonCyan, ElectricBlue)))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Max AI",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "MAX AI",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    color = TextPrimary
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(BossGold.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                    .border(0.8.dp, BossGold, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "👑 $bossName's AI",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BossGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                        Text(
                            text = if (isListening) "Listening..." else if (isSpeaking) "Speaking..." else "Ready for command",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isListening) NeonCyan else if (isSpeaking) BossGold else StatusSuccess,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateToControlCenter,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SurfaceCard)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Control Center",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SurfaceCard)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Clear Chat",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Hands-Free Wake Word Active Strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isWakeWordEnabled) SurfaceCard.copy(alpha = 0.8f) else SurfaceDark)
                    .border(0.5.dp, if (isWakeWordEnabled) NeonCyan.copy(alpha = 0.3f) else SurfaceCardBorder)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        viewModel.simulateWakeWordTrigger(chosenWakeWord)
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isWakeWordEnabled) NeonCyan else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isWakeWordEnabled) "Hands-Free: Say '$chosenWakeWord'" else "Wake Word is Off",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isWakeWordEnabled) NeonCyan else TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    )
                    if (isWakeWordEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(Tap to Test)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BossGold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Hearing,
                        contentDescription = "Wake Word",
                        tint = if (isWakeWordEnabled) NeonCyan else TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                viewModel.setWakeWordEnabled(!isWakeWordEnabled)
                            }
                    )
                }
            }

            // Main Content Area: Orb + Quick Actions + Chat list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                // Animated Orb Item
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    MaxAiCoreOrb(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        liveRmsDb = liveRmsDb,
                        bossName = bossName,
                        onClick = {
                            if (isListening) viewModel.stopListening() else viewModel.startListening()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Quick Action Grid Tiles
                item {
                    QuickActionGrid(
                        isTorchOn = systemStatus.isTorchOn,
                        volumePercent = systemStatus.musicVolume,
                        onToggleTorch = { viewModel.toggleTorchDirect() },
                        onOpenHotspot = { viewModel.openHotspotDirect() },
                        onOpenWifi = { viewModel.openWifiDirect() },
                        onOpenBluetooth = { viewModel.openBluetoothDirect() },
                        onToggleMute = {
                            if (systemStatus.musicVolume > 0) viewModel.setVolumeDirect(0)
                            else viewModel.setVolumeDirect(80)
                        },
                        onOpenCamera = { viewModel.openCameraDirect() },
                        onOpenDialer = { viewModel.openDialerDirect() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Quick Voice Suggestion Chips
                item {
                    Text(
                        text = "VOICE COMMAND SHORTCUTS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = TextSecondary
                        ),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickCommands.forEach { cmd ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(SurfaceCard)
                                    .border(1.dp, SurfaceCardBorder, RoundedCornerShape(20.dp))
                                    .clickable {
                                        viewModel.handleUserCommand(cmd)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cmd,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Chat History Divider
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(SurfaceCardBorder)
                        )
                        Text(
                            text = "  CONVERSATION & ACTIONS  ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextSecondary,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(SurfaceCardBorder)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Chat Messages
                items(messages, key = { it.id }) { msg ->
                    ChatMessageItem(
                        message = msg,
                        bossName = bossName,
                        onSpeak = { viewModel.speakText(it) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Bottom Voice & Text Input Bar
            LiveVoiceBar(
                isListening = isListening,
                isSpeaking = isSpeaking,
                partialSpeech = partialSpeech,
                isTtsEnabled = isTtsEnabled,
                onToggleTts = { viewModel.setTtsAutoSpeak(!isTtsEnabled) },
                onStartListening = { viewModel.startListening() },
                onStopListening = { viewModel.stopListening() },
                onSendCommand = { viewModel.handleUserCommand(it) },
                bossName = bossName
            )
        }

        // Snackbar Host for Action Feedbacks
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 70.dp)
        )
    }
}
