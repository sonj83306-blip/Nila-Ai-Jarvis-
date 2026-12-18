package com.nila.jarvis.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nila.jarvis.NilaApplication
import com.nila.jarvis.core.model.AssistantPhase
import com.nila.jarvis.core.model.BleConnectionState
import com.nila.jarvis.core.model.ChatMessage
import com.nila.jarvis.core.model.DetectedSpeechStyle
import com.nila.jarvis.core.model.GadgetDevice
import com.nila.jarvis.core.model.GadgetTelemetry
import com.nila.jarvis.core.model.MessageRole
import com.nila.jarvis.core.model.PendingBleCommand
import com.nila.jarvis.core.model.VoiceLanguage
import com.nila.jarvis.voice.LanguageDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NilaUiState(
    val selectedLanguage: VoiceLanguage = VoiceLanguage.AUTO_TANGLISH,
    val phase: AssistantPhase = AssistantPhase.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val ttsEnabled: Boolean = true,
    val errorBanner: String? = null,
    val bleState: BleConnectionState = BleConnectionState.DISCONNECTED,
    val bleDevices: List<GadgetDevice> = emptyList(),
    val gadgetTelemetry: GadgetTelemetry = GadgetTelemetry(),
    val bleLogs: List<String> = emptyList(),
    val pendingBleCommands: List<PendingBleCommand> = emptyList()
)

class NilaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NilaApplication
    private val voiceEngine = app.voiceEngine
    private val geminiService = app.geminiService
    private val bleManager = app.bleManager

    private val _selectedLanguage = MutableStateFlow(VoiceLanguage.AUTO_TANGLISH)
    private val _isThinking = MutableStateFlow(false)
    private val _ttsEnabled = MutableStateFlow(true)
    private val _errorBanner = MutableStateFlow<String?>(null)
    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                role = MessageRole.ASSISTANT,
                text = "Vanakkam! NILA online. Tamil, Tanglish, or English—sollunga, smart gadgets ready-ah irukku.",
                detectedStyle = DetectedSpeechStyle.TANGLISH
            )
        )
    )

    private data class CoreHudInput(
        val language: VoiceLanguage,
        val thinking: Boolean,
        val ttsOn: Boolean,
        val error: String?,
        val messages: List<ChatMessage>
    )

    private data class VoiceHudInput(
        val listening: Boolean,
        val speaking: Boolean,
        val partial: String,
        val rms: Float
    )

    private data class BleHudInput(
        val state: BleConnectionState,
        val devices: List<GadgetDevice>,
        val telemetry: GadgetTelemetry,
        val logs: List<String>,
        val pendingCommands: List<PendingBleCommand>
    )

    private val coreFlow = combine(
        _selectedLanguage,
        _isThinking,
        _ttsEnabled,
        _errorBanner,
        _messages,
        ::CoreHudInput
    )

    private val voiceFlow = combine(
        voiceEngine.isListening,
        voiceEngine.isSpeaking,
        voiceEngine.partialTranscript,
        voiceEngine.rmsDb,
        ::VoiceHudInput
    )

    private val bleFlow = combine(
        bleManager.connectionState,
        bleManager.discoveredDevices,
        bleManager.telemetry,
        bleManager.bleLogs,
        bleManager.pendingCommands,
        ::BleHudInput
    )

    val uiState: StateFlow<NilaUiState> = combine(
        coreFlow,
        voiceFlow,
        bleFlow
    ) { core, voice, ble ->
        val phase = when {
            core.error != null -> AssistantPhase.ERROR
            voice.listening -> AssistantPhase.LISTENING
            core.thinking -> AssistantPhase.THINKING
            voice.speaking -> AssistantPhase.SPEAKING
            else -> AssistantPhase.IDLE
        }

        NilaUiState(
            selectedLanguage = core.language,
            phase = phase,
            messages = core.messages,
            partialTranscript = voice.partial,
            rmsDb = voice.rms,
            ttsEnabled = core.ttsOn,
            errorBanner = core.error,
            bleState = ble.state,
            bleDevices = ble.devices,
            gadgetTelemetry = ble.telemetry,
            bleLogs = ble.logs,
            pendingBleCommands = ble.pendingCommands
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NilaUiState()
    )

    fun selectLanguage(language: VoiceLanguage) {
        _selectedLanguage.value = language
    }

    fun toggleTts() {
        val next = !_ttsEnabled.value
        _ttsEnabled.value = next
        if (!next) {
            voiceEngine.stopSpeaking()
        }
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun toggleVoiceCapture() {
        _errorBanner.value = null
        if (voiceEngine.isListening.value) {
            voiceEngine.stopListening()
            return
        }

        val currentLang = _selectedLanguage.value
        voiceEngine.startListening(
            language = currentLang,
            onResult = { transcript ->
                submitPrompt(transcript)
            },
            onError = { errMsg ->
                _errorBanner.value = errMsg
            }
        )
    }

    fun submitPrompt(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isThinking.value) return

        _errorBanner.value = null
        val languageMode = _selectedLanguage.value
        val detectedStyle = LanguageDetector.detectStyle(trimmed, languageMode)

        _messages.update {
            it + ChatMessage(
                role = MessageRole.USER,
                text = trimmed,
                detectedStyle = detectedStyle
            )
        }

        viewModelScope.launch {
            _isThinking.value = true
            try {
                val aiResult = geminiService.sendPrompt(
                    userMessage = trimmed,
                    detectedStyle = detectedStyle,
                    preferredMode = languageMode
                )
                val replyStyle = LanguageDetector.detectStyle(aiResult.replyText, languageMode)
                _messages.update {
                    it + ChatMessage(
                        role = MessageRole.ASSISTANT,
                        text = aiResult.replyText,
                        detectedStyle = replyStyle,
                        executedCommands = aiResult.executedCommands
                    )
                }
                if (_ttsEnabled.value) {
                    voiceEngine.speak(aiResult.replyText, languageMode)
                }
            } catch (e: Exception) {
                val err = e.localizedMessage ?: "Gemini Firebase AI connection failed."
                _errorBanner.value = err
                _messages.update {
                    it + ChatMessage(
                        role = MessageRole.SYSTEM,
                        text = "Core error: $err"
                    )
                }
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun startBleScan() = bleManager.startScan()
    fun stopBleScan() = bleManager.stopScan()
    fun connectBleDevice(address: String) = bleManager.connect(address)
    fun disconnectBleDevice() = bleManager.disconnect()
    fun setGadgetPower(on: Boolean) { bleManager.setPower(on) }
    fun setGadgetBrightness(level: Int) { bleManager.setBrightness(level) }
    fun setGadgetFanSpeed(speed: Int) { bleManager.setFanSpeed(speed) }
    fun setGadgetRgbMode(mode: String) { bleManager.setRgbMode(mode) }
    fun confirmBleCommand(commandId: String) { bleManager.confirmCommand(commandId) }
    fun confirmAllBleCommands() { bleManager.confirmAllPendingCommands() }
    fun cancelBleCommand(commandId: String) { bleManager.cancelCommand(commandId) }
    fun cancelAllBleCommands() { bleManager.cancelAllPendingCommands() }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.cancelListening()
    }
}
