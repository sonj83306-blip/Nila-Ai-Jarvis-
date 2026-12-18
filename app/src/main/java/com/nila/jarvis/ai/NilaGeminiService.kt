package com.nila.jarvis.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.nila.jarvis.ble.SmartGadgetBleManager
import com.nila.jarvis.core.model.DetectedSpeechStyle
import com.nila.jarvis.core.model.VoiceLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class NilaAiResponse(
    val replyText: String,
    val executedCommands: List<String>
)

class NilaGeminiService(
    private val bleManager: SmartGadgetBleManager
) {
    private val controlGadgetTool = FunctionDeclaration(
        name = "control_smart_gadget",
        description = "Controls the connected NILA BLE smart gadget (power, light brightness, fan speed, or RGB arc mode).",
        parameters = mapOf(
            "target" to Schema.enumeration(
                values = listOf("POWER", "BRIGHTNESS", "FAN", "RGB"),
                description = "Subsystem on the BLE smart gadget to adjust."
            ),
            "action" to Schema.string(
                description = "Action such as ON, OFF, SET, INCREASE, or DECREASE."
            ),
            "value" to Schema.integer(
                description = "Optional numeric value: brightness (0-100) or fan speed (0-5).",
                nullable = true
            ),
            "rgbMode" to Schema.string(
                description = "Optional RGB mode preset: CYAN_ARC, AMBER_REACTOR, CRIMSON_ALERT, NEON_EMERALD.",
                nullable = true
            )
        )
    )

    private val getTelemetryTool = FunctionDeclaration(
        name = "get_gadget_telemetry",
        description = "Reads the current BLE connection state, power, brightness, fan speed, battery, and temperature.",
        parameters = emptyMap()
    )

    private val scanBleTool = FunctionDeclaration(
        name = "scan_ble_gadgets",
        description = "Starts scanning for nearby NILA or ESP32 BLE smart gadgets.",
        parameters = emptyMap()
    )

    private val systemPrompt = content {
        text(
            """
            You are NILA (Neural Intelligent Local Assistant), a futuristic JARVIS-inspired personal AI assistant running natively on Android.

            LANGUAGE & PERSONA RULES:
            1. You fluently understand and reply in Tamil (தமிழ்), Tanglish (Tamil words in English script like "Light on pannu", "Epdi irukka"), and English.
            2. Match the user's language style naturally:
               - If the user speaks Tamil script, reply in warm, crisp natural Tamil.
               - If the user speaks Tanglish, reply in natural friendly Tanglish (like a smart Tamil tech companion).
               - If the user speaks English, reply in sharp, composed JARVIS-style English.
            3. Keep spoken responses concise (1 to 3 sentences), natural for Text-to-Speech, without markdown bullets or asterisks.
            4. Whenever the user asks to turn gadgets/lights/fans on or off, adjust brightness/fan speed, change RGB glow, scan Bluetooth gadgets, or check device status, ALWAYS invoke the provided BLE function tools before answering.
            """.trimIndent()
        )
    }

    private val generativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-2.5-flash",
            systemInstruction = systemPrompt,
            tools = listOf(
                Tool.functionDeclarations(
                    listOf(controlGadgetTool, getTelemetryTool, scanBleTool)
                )
            )
        )
    }

    private var chatSession: Chat? = null

    private fun getOrCreateChat(): Chat {
        return chatSession ?: generativeModel.startChat().also { chatSession = it }
    }

    fun resetConversation() {
        chatSession = generativeModel.startChat()
    }

    suspend fun sendPrompt(
        userMessage: String,
        detectedStyle: DetectedSpeechStyle,
        preferredMode: VoiceLanguage
    ): NilaAiResponse = withContext(Dispatchers.IO) {
        val chat = getOrCreateChat()
        val executedCommands = mutableListOf<String>()

        val contextualPrompt = "[LanguageContext: detected=${detectedStyle.name}, mode=${preferredMode.name}] $userMessage"
        var response = chat.sendMessage(content(role = "user") { text(contextualPrompt) })

        var toolIterations = 0
        while (response.functionCalls.isNotEmpty() && toolIterations < 4) {
            toolIterations++
            val responseParts = response.functionCalls.map { call ->
                val resultJson = executeToolCall(call.name, call.args, executedCommands)
                FunctionResponsePart(
                    name = call.name,
                    response = resultJson,
                    id = call.id
                )
            }

            response = chat.sendMessage(
                content(role = "function") {
                    responseParts.forEach { part(it) }
                }
            )
        }

        val finalReply = response.text?.trim().orEmpty().ifEmpty {
            "Command processed, boss."
        }

        NilaAiResponse(
            replyText = finalReply,
            executedCommands = executedCommands
        )
    }

    private fun executeToolCall(
        name: String,
        args: Map<String, kotlinx.serialization.json.JsonElement>,
        executedCommands: MutableList<String>
    ): JsonObject {
        return when (name) {
            "control_smart_gadget" -> {
                val target = args["target"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "POWER"
                val action = args["action"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "ON"
                val numValue = args["value"]?.jsonPrimitive?.intOrNull
                val rgbMode = args["rgbMode"]?.jsonPrimitive?.contentOrNull
                val current = bleManager.telemetry.value

                when (target) {
                    "POWER" -> {
                        val on = action != "OFF"
                        val txSent = bleManager.setPower(on)
                        executedCommands += "POWER: ${if (on) "ON" else "OFF"}"
                        buildJsonObject {
                            put("status", "ok")
                            put("powerOn", on)
                            put("bleTransmitted", txSent)
                        }
                    }
                    "BRIGHTNESS" -> {
                        val level = when {
                            numValue != null -> numValue
                            action == "INCREASE" -> (current.brightness + 20).coerceAtMost(100)
                            action == "DECREASE" -> (current.brightness - 20).coerceAtLeast(10)
                            action == "OFF" -> 0
                            else -> 80
                        }
                        val txSent = bleManager.setBrightness(level)
                        executedCommands += "BRIGHTNESS: $level%"
                        buildJsonObject {
                            put("status", "ok")
                            put("brightness", level)
                            put("bleTransmitted", txSent)
                        }
                    }
                    "FAN" -> {
                        val speed = when {
                            numValue != null -> numValue
                            action == "OFF" -> 0
                            action == "INCREASE" -> (current.fanSpeed + 1).coerceAtMost(5)
                            action == "DECREASE" -> (current.fanSpeed - 1).coerceAtLeast(0)
                            else -> 3
                        }
                        val txSent = bleManager.setFanSpeed(speed)
                        executedCommands += "FAN SPEED: $speed/5"
                        buildJsonObject {
                            put("status", "ok")
                            put("fanSpeed", speed)
                            put("bleTransmitted", txSent)
                        }
                    }
                    "RGB" -> {
                        val mode = rgbMode ?: "CYAN_ARC"
                        val txSent = bleManager.setRgbMode(mode)
                        executedCommands += "RGB: $mode"
                        buildJsonObject {
                            put("status", "ok")
                            put("rgbMode", mode)
                            put("bleTransmitted", txSent)
                        }
                    }
                    else -> buildJsonObject {
                        put("status", "error")
                        put("message", "Unknown target $target")
                    }
                }
            }

            "get_gadget_telemetry" -> {
                bleManager.requestTelemetrySync()
                val t = bleManager.telemetry.value
                val link = bleManager.connectionState.value.name
                executedCommands += "TELEMETRY: $link"
                buildJsonObject {
                    put("connectionState", link)
                    put("deviceName", t.deviceName)
                    put("powerOn", t.powerOn)
                    put("brightness", t.brightness)
                    put("fanSpeed", t.fanSpeed)
                    put("rgbMode", t.rgbMode)
                    t.batteryPercent?.let { put("batteryPercent", it) }
                    t.temperatureCelsius?.let { put("temperatureCelsius", it) }
                }
            }

            "scan_ble_gadgets" -> {
                val started = bleManager.startScan()
                executedCommands += "BLE SCAN: ${if (started) "STARTED" else "NEEDS_PERMISSION_OR_BT"}"
                buildJsonObject {
                    put("scanStarted", started)
                    put("connectionState", bleManager.connectionState.value.name)
                }
            }

            else -> buildJsonObject {
                put("error", "Unsupported function $name")
            }
        }
    }
}
