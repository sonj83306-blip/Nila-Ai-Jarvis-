package com.nila.jarvis.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nila.jarvis.core.model.BleConnectionState
import com.nila.jarvis.core.model.GadgetDevice
import com.nila.jarvis.core.model.GadgetTelemetry
import com.nila.jarvis.core.model.PendingBleCommand
import com.nila.jarvis.ui.theme.NilaColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BleGadgetPanel(
    connectionState: BleConnectionState,
    discoveredDevices: List<GadgetDevice>,
    telemetry: GadgetTelemetry,
    bleLogs: List<String>,
    pendingBleCommands: List<PendingBleCommand>,
    onDismiss: () -> Unit,
    onScanClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onConnectDevice: (String) -> Unit,
    onTogglePower: (Boolean) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onFanSpeedChange: (Int) -> Unit,
    onRgbModeChange: (String) -> Unit,
    onConfirmBleCommand: (String) -> Unit,
    onCancelBleCommand: (String) -> Unit,
    onConfirmAllBleCommands: () -> Unit,
    onCancelAllBleCommands: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stagedBrightness by remember(telemetry.brightness) {
        mutableFloatStateOf(telemetry.brightness.toFloat())
    }
    var stagedFanSpeed by remember(telemetry.fanSpeed) {
        mutableFloatStateOf(telemetry.fanSpeed.toFloat())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NilaColors.HudSurface,
        contentColor = NilaColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (connectionState == BleConnectionState.CONNECTED) {
                            Icons.Rounded.BluetoothConnected
                        } else {
                            Icons.Rounded.Bluetooth
                        },
                        contentDescription = null,
                        tint = NilaColors.ArcCyan
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SMART GADGET BLE LINK",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NilaColors.ArcCyan
                        )
                        Text(
                            text = "${telemetry.deviceName} • ${connectionState.name}",
                            fontSize = 12.sp,
                            color = NilaColors.TextSecondary
                        )
                    }
                }

                if (connectionState == BleConnectionState.CONNECTED) {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        border = BorderStroke(1.dp, NilaColors.CrimsonAlert),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("UNLINK", color = NilaColors.CrimsonAlert, fontSize = 11.sp)
                    }
                } else {
                    Button(
                        onClick = onScanClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NilaColors.ArcCyan,
                            contentColor = NilaColors.DeepObsidian
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (connectionState == BleConnectionState.SCANNING) "SCANNING" else "SCAN BLE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = NilaColors.HudPanel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NilaColors.HudBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (telemetry.powerOn) NilaColors.EmeraldPulse else NilaColors.TextSecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Master Relay Power", fontSize = 14.sp)
                        }
                        Switch(
                            checked = telemetry.powerOn,
                            onCheckedChange = onTogglePower,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NilaColors.DeepObsidian,
                                checkedTrackColor = NilaColors.EmeraldPulse
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = NilaColors.ReactorAmber
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Brightness: ${stagedBrightness.roundToInt()}%", fontSize = 13.sp)
                    }
                    Slider(
                        value = stagedBrightness,
                        onValueChange = { stagedBrightness = it },
                        onValueChangeFinished = { onBrightnessChange(stagedBrightness.roundToInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = NilaColors.ArcCyan,
                            activeTrackColor = NilaColors.ArcCyan
                        )
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Air,
                            contentDescription = null,
                            tint = NilaColors.ElectricTeal
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fan Speed: Level ${stagedFanSpeed.roundToInt()}/5", fontSize = 13.sp)
                    }
                    Slider(
                        value = stagedFanSpeed,
                        onValueChange = { stagedFanSpeed = it },
                        onValueChangeFinished = { onFanSpeedChange(stagedFanSpeed.roundToInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        colors = SliderDefaults.colors(
                            thumbColor = NilaColors.ElectricTeal,
                            activeTrackColor = NilaColors.ElectricTeal
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("CYAN_ARC", "AMBER_REACTOR", "NEON_EMERALD").forEach { mode ->
                            val selected = telemetry.rgbMode == mode
                            OutlinedButton(
                                onClick = { onRgbModeChange(mode) },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NilaColors.ArcCyan else NilaColors.HudBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = mode.substringBefore("_"),
                                    fontSize = 10.sp,
                                    color = if (selected) NilaColors.ArcCyan else NilaColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "NEARBY BLE HARDWARE (${discoveredDevices.size})",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = NilaColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(discoveredDevices, key = { it.address }) { device ->
                    Surface(
                        color = NilaColors.HudPanel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (device.isNilaCompatible) NilaColors.ArcCyan else NilaColors.HudBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = device.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = NilaColors.TextPrimary
                                )
                                Text(
                                    text = "${device.address} • ${device.rssi} dBm",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = NilaColors.TextSecondary
                                )
                            }
                            Button(
                                onClick = { onConnectDevice(device.address) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NilaColors.ElectricTeal,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("LINK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (bleLogs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bleLogs.first(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = NilaColors.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        if (pendingBleCommands.isNotEmpty()) {
            BleCommandConfirmationDialog(
                pendingCommands = pendingBleCommands,
                onConfirmSingle = onConfirmBleCommand,
                onCancelSingle = onCancelBleCommand,
                onConfirmAll = onConfirmAllBleCommands,
                onCancelAll = onCancelAllBleCommands
            )
        }
    }
}
