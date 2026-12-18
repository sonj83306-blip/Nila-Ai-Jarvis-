package com.nila.jarvis.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nila.jarvis.core.model.PendingBleCommand
import com.nila.jarvis.ui.theme.NilaColors

@Composable
fun BleCommandConfirmationDialog(
    pendingCommands: List<PendingBleCommand>,
    onConfirmSingle: (String) -> Unit,
    onCancelSingle: (String) -> Unit,
    onConfirmAll: () -> Unit,
    onCancelAll: () -> Unit
) {
    val active = pendingCommands.firstOrNull() ?: return
    val queueCount = pendingCommands.size

    AlertDialog(
        onDismissRequest = { onCancelSingle(active.id) },
        containerColor = NilaColors.HudSurface,
        titleContentColor = NilaColors.ReactorAmber,
        textContentColor = NilaColors.TextPrimary,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = NilaColors.ReactorAmber,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (queueCount > 1) {
                    "CONFIRM BLE COMMAND (1 OF $queueCount)"
                } else {
                    "CONFIRM BLE HARDWARE COMMAND"
                },
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = active.summary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NilaColors.TextPrimary
                )

                Surface(
                    color = NilaColors.HudPanel,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NilaColors.HudBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "TARGET: ${active.targetDeviceName}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = NilaColors.ArcCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "GATT LINK: ${if (active.isGattConnected) "CONNECTED" else "NOT LINKED (SIMULATED)"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (active.isGattConnected) NilaColors.EmeraldPulse else NilaColors.ReactorAmber
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = active.payloadJson,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = NilaColors.TextSecondary
                        )
                    }
                }

                if (queueCount > 1) {
                    Text(
                        text = "${queueCount - 1} additional BLE command(s) queued.",
                        fontSize = 12.sp,
                        color = NilaColors.TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (queueCount > 1) {
                    OutlinedButton(
                        onClick = onConfirmAll,
                        border = BorderStroke(1.dp, NilaColors.ArcCyan),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ALLOW ALL ($queueCount)",
                            fontSize = 11.sp,
                            color = NilaColors.ArcCyan
                        )
                    }
                }
                Button(
                    onClick = { onConfirmSingle(active.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NilaColors.EmeraldPulse,
                        contentColor = NilaColors.DeepObsidian
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "CONFIRM & SEND",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    if (queueCount > 1) onCancelAll() else onCancelSingle(active.id)
                },
                border = BorderStroke(1.dp, NilaColors.CrimsonAlert),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (queueCount > 1) "CANCEL ALL" else "CANCEL",
                    fontSize = 11.sp,
                    color = NilaColors.CrimsonAlert
                )
            }
        }
    )
}
