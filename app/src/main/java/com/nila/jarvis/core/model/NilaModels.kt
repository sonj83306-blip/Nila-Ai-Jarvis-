package com.nila.jarvis.core.model

import java.util.UUID

enum class VoiceLanguage(
    val displayLabel: String,
    val shortBadge: String,
    val speechRecognizerLocale: String,
    val hintDescription: String
) {
    AUTO_TANGLISH(
        displayLabel = "Tanglish / Auto",
        shortBadge = "AUTO",
        speechRecognizerLocale = "en-IN",
        hintDescription = "Mixed Tamil + English (en-IN)"
    ),
    TAMIL(
        displayLabel = "தமிழ்",
        shortBadge = "TA",
        speechRecognizerLocale = "ta-IN",
        hintDescription = "Pure Tamil script recognition (ta-IN)"
    ),
    ENGLISH(
        displayLabel = "English",
        shortBadge = "EN",
        speechRecognizerLocale = "en-US",
        hintDescription = "Standard English (en-US)"
    )
}

enum class DetectedSpeechStyle {
    TAMIL,
    TANGLISH,
    ENGLISH
}

enum class AssistantPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String,
    val detectedStyle: DetectedSpeechStyle = DetectedSpeechStyle.ENGLISH,
    val timestampMillis: Long = System.currentTimeMillis(),
    val executedCommands: List<String> = emptyList()
)

data class GadgetDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isNilaCompatible: Boolean
)

enum class BleConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    BLUETOOTH_OFF,
    PERMISSION_REQUIRED
}

data class GadgetTelemetry(
    val deviceName: String = "No Gadget Linked",
    val powerOn: Boolean = false,
    val brightness: Int = 80,
    val fanSpeed: Int = 0,
    val rgbMode: String = "CYAN_ARC",
    val batteryPercent: Int? = null,
    val temperatureCelsius: Float? = null,
    val lastUpdatedMillis: Long = 0L
)

data class PendingBleCommand(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val summary: String,
    val payloadJson: String,
    val targetDeviceName: String,
    val isGattConnected: Boolean,
    val applyTelemetryPreview: (GadgetTelemetry) -> GadgetTelemetry
)
