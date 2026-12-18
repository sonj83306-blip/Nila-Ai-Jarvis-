package com.nila.jarvis

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nila.jarvis.ui.NilaHudScreen
import com.nila.jarvis.ui.NilaViewModel
import com.nila.jarvis.ui.theme.NilaJarvisTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NilaJarvisTheme {
                val context = LocalContext.current
                val viewModel: NilaViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                val audioPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        viewModel.toggleVoiceCapture()
                    }
                }

                val blePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    if (results.values.all { it }) {
                        viewModel.startBleScan()
                    }
                }

                NilaHudScreen(
                    state = uiState,
                    onLanguageSelected = viewModel::selectLanguage,
                    onToggleVoice = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            viewModel.toggleVoiceCapture()
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSendPrompt = viewModel::submitPrompt,
                    onToggleTts = viewModel::toggleTts,
                    onDismissError = viewModel::clearError,
                    onRequestBlePermissionsAndScan = {
                        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            arrayOf(
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_CONNECT
                            )
                        } else {
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                        val allGranted = needed.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) {
                            viewModel.startBleScan()
                        } else {
                            blePermissionLauncher.launch(needed)
                        }
                    },
                    onConnectBle = viewModel::connectBleDevice,
                    onDisconnectBle = viewModel::disconnectBleDevice,
                    onTogglePower = viewModel::setGadgetPower,
                    onBrightnessChange = viewModel::setGadgetBrightness,
                    onFanSpeedChange = viewModel::setGadgetFanSpeed,
                    onRgbModeChange = viewModel::setGadgetRgbMode,
                    onConfirmBleCommand = viewModel::confirmBleCommand,
                    onCancelBleCommand = viewModel::cancelBleCommand,
                    onConfirmAllBleCommands = viewModel::confirmAllBleCommands,
                    onCancelAllBleCommands = viewModel::cancelAllBleCommands
                )
            }
        }
    }
}
