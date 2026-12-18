package com.nila.jarvis.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nila.jarvis.core.model.AssistantPhase
import com.nila.jarvis.core.model.BleConnectionState
import com.nila.jarvis.core.model.ChatMessage
import com.nila.jarvis.core.model.MessageRole
import com.nila.jarvis.core.model.VoiceLanguage
import com.nila.jarvis.ui.components.BleCommandConfirmationDialog
import com.nila.jarvis.ui.components.BleGadgetPanel
import com.nila.jarvis.ui.components.JarvisArcReactor
import com.nila.jarvis.ui.theme.NilaColors

@Composable
fun NilaHudScreen(
    state: NilaUiState,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onToggleVoice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onToggleTts: () -> Unit,
    onDismissError: () -> Unit,
    onRequestBlePermissionsAndScan: () -> Unit,
    onConnectBle: (String) -> Unit,
    onDisconnectBle: () -> Unit,
    onTogglePower: (Boolean) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onFanSpeedChange: (Int) -> Unit,
    onRgbModeChange: (String) -> Unit,
    onConfirmBleCommand: (String) -> Unit,
    onCancelBleCommand: (String) -> Unit,
    onConfirmAllBleCommands: () -> Unit,
    onCancelAllBleCommands: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showBleSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Light on pannu",
            "நிலா, வணக்கம்! Gadget status sollu",
            "Fan speed 3 podu",
            "Switch reactor to Amber mode",
            "Power off all gadgets"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NilaColors.DeepObsidian,
                        NilaColors.HudSurface,
                        NilaColors.DeepObsidian
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NILA // MK-IV",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = NilaColors.ArcCyan
                    )
                    Text(
                        text = "FIREBASE GEMINI • MULTI-LINGUAL CORE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = NilaColors.TextSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleTts) {
                        Icon(
                            imageVector = if (state.ttsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Toggle Voice Output",
                            tint = if (state.ttsEnabled) NilaColors.ArcCyan else NilaColors.TextSecondary
                        )
                    }

                    Surface(
                        onClick = { showBleSheet = true },
                        color = NilaColors.HudPanel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.bleState == BleConnectionState.CONNECTED) {
                                NilaColors.EmeraldPulse
                            } else {
                                NilaColors.HudBorder
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.bleState == BleConnectionState.CONNECTED) {
                                    Icons.Rounded.BluetoothConnected
                                } else {
                                    Icons.Rounded.Bluetooth
                                },
                                contentDescription = "BLE Gadgets",
                                tint = if (state.bleState == BleConnectionState.CONNECTED) {
                                    NilaColors.EmeraldPulse
                                } else {
                                    NilaColors.ArcCyan
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.bleState == BleConnectionState.CONNECTED) "LINKED" else "BLE HUB",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = NilaColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // Language Mode Selector Strip (Tanglish / Tamil / English)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    val selected = lang == state.selectedLanguage
                    Surface(
                        onClick = { onLanguageSelected(lang) },
                        color = if (selected) NilaColors.ArcCyan.copy(alpha = 0.16f) else NilaColors.HudPanel,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) NilaColors.ArcCyan else NilaColors.HudBorder
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = lang.displayLabel,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) NilaColors.ArcCyan else NilaColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // Arc Reactor Centerpiece + Live Transcript
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                JarvisArcReactor(
                    phase = state.phase,
                    rmsDb = state.rmsDb,
                    onCoreTap = onToggleVoice
                )

                if (state.partialTranscript.isNotBlank()) {
                    Text(
                        text = "\"${state.partialTranscript}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NilaColors.EmeraldPulse,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                } else if (state.errorBanner != null) {
                    Surface(
                        onClick = onDismissError,
                        color = NilaColors.CrimsonAlert.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NilaColors.CrimsonAlert),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.errorBanner,
                            color = NilaColors.CrimsonAlert,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Conversation Log
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    HudMessageCard(message = msg)
                }
            }

            // Quick Tamil / Tanglish / English Command Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { onSendPrompt(prompt) },
                        label = {
                            Text(
                                text = prompt,
                                fontSize = 11.sp,
                                color = NilaColors.TextPrimary
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = NilaColors.HudPanel
                        ),
                        border = BorderStroke(1.dp, NilaColors.HudBorder)
                    )
                }
            }

            // Bottom Command Deck (Input + Mic FAB)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Speak or type Tamil / Tanglish / English...",
                            fontSize = 13.sp,
                            color = NilaColors.TextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NilaColors.ArcCyan,
                        unfocusedBorderColor = NilaColors.HudBorder,
                        focusedContainerColor = NilaColors.HudPanel,
                        unfocusedContainerColor = NilaColors.HudPanel,
                        focusedTextColor = NilaColors.TextPrimary,
                        unfocusedTextColor = NilaColors.TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendPrompt(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    trailingIcon = {
                        if (inputText.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    onSendPrompt(inputText)
                                    inputText = ""
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = NilaColors.ArcCyan
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                FloatingActionButton(
                    onClick = onToggleVoice,
                    shape = CircleShape,
                    containerColor = if (state.phase == AssistantPhase.LISTENING) {
                        NilaColors.CrimsonAlert
                    } else {
                        NilaColors.ArcCyan
                    },
                    contentColor = NilaColors.DeepObsidian
                ) {
                    Icon(
                        imageVector = if (state.phase == AssistantPhase.LISTENING) {
                            Icons.Rounded.Stop
                        } else {
                            Icons.Rounded.Mic
                        },
                        contentDescription = "Voice Input"
                    )
                }
            }
        }
    }

    if (showBleSheet) {
        BleGadgetPanel(
            connectionState = state.bleState,
            discoveredDevices = state.bleDevices,
            telemetry = state.gadgetTelemetry,
            bleLogs = state.bleLogs,
            pendingBleCommands = state.pendingBleCommands,
            onDismiss = { showBleSheet = false },
            onScanClick = onRequestBlePermissionsAndScan,
            onDisconnectClick = onDisconnectBle,
            onConnectDevice = onConnectBle,
            onTogglePower = onTogglePower,
            onBrightnessChange = onBrightnessChange,
            onFanSpeedChange = onFanSpeedChange,
            onRgbModeChange = onRgbModeChange,
            onConfirmBleCommand = onConfirmBleCommand,
            onCancelBleCommand = onCancelBleCommand,
            onConfirmAllBleCommands = onConfirmAllBleCommands,
            onCancelAllBleCommands = onCancelAllBleCommands
        )
    } else if (state.pendingBleCommands.isNotEmpty()) {
        BleCommandConfirmationDialog(
            pendingCommands = state.pendingBleCommands,
            onConfirmSingle = onConfirmBleCommand,
            onCancelSingle = onCancelBleCommand,
            onConfirmAll = onConfirmAllBleCommands,
            onCancelAll = onCancelAllBleCommands
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HudMessageCard(message: ChatMessage) {
    val isUser = message.role == MessageRole.USER
    val borderColor = when (message.role) {
        MessageRole.USER -> NilaColors.ElectricTeal.copy(alpha = 0.65f)
        MessageRole.ASSISTANT -> NilaColors.ArcCyan.copy(alpha = 0.55f)
        MessageRole.SYSTEM -> NilaColors.CrimsonAlert
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) NilaColors.HudPanel else NilaColors.HudSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (message.role) {
                            MessageRole.USER -> "USER // ${message.detectedStyle.name}"
                            MessageRole.ASSISTANT -> "NILA // ${message.detectedStyle.name}"
                            MessageRole.SYSTEM -> "SYSTEM"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = borderColor
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NilaColors.TextPrimary
                )

                if (message.executedCommands.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        message.executedCommands.forEach { cmd ->
                            Surface(
                                color = NilaColors.EmeraldPulse.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NilaColors.EmeraldPulse.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = NilaColors.EmeraldPulse,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = cmd,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = NilaColors.EmeraldPulse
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
