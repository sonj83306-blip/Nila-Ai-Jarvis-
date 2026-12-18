package com.nila.jarvis.ble

import com.nila.jarvis.core.model.GadgetTelemetry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

object SmartGadgetBleProtocol {

    // Primary NILA Smart Gadget GATT Service (Compatible with ESP32 / nRF52 firmware)
    val NILA_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
    val COMMAND_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
    val TELEMETRY_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private val json = Json { ignoreUnknownKeys = true }

    fun encodePowerCommand(on: Boolean): ByteArray {
        val state = if (on) 1 else 0
        return """{"cmd":"POWER","val":$state}""".toByteArray(Charsets.UTF_8)
    }

    fun encodeBrightnessCommand(level: Int): ByteArray {
        val clamped = level.coerceIn(0, 100)
        return """{"cmd":"BRIGHTNESS","val":$clamped}""".toByteArray(Charsets.UTF_8)
    }

    fun encodeFanSpeedCommand(speed: Int): ByteArray {
        val clamped = speed.coerceIn(0, 5)
        return """{"cmd":"FAN","val":$clamped}""".toByteArray(Charsets.UTF_8)
    }

    fun encodeRgbModeCommand(mode: String): ByteArray {
        val sanitized = mode.uppercase().replace(Regex("[^A-Z0-9_]"), "")
        return """{"cmd":"RGB","val":"$sanitized"}""".toByteArray(Charsets.UTF_8)
    }

    fun encodeStatusQuery(): ByteArray {
        return """{"cmd":"STATUS"}""".toByteArray(Charsets.UTF_8)
    }

    fun decodeTelemetry(payload: ByteArray, current: GadgetTelemetry): GadgetTelemetry {
        val raw = payload.toString(Charsets.UTF_8).trim()
        if (raw.isEmpty()) return current

        return runCatching {
            val obj = json.decodeFromString<JsonObject>(raw)
            current.copy(
                powerOn = obj["power"]?.jsonPrimitive?.booleanOrNull ?: current.powerOn,
                brightness = obj["brightness"]?.jsonPrimitive?.intOrNull ?: current.brightness,
                fanSpeed = obj["fan"]?.jsonPrimitive?.intOrNull ?: current.fanSpeed,
                rgbMode = obj["rgb"]?.jsonPrimitive?.content ?: current.rgbMode,
                batteryPercent = obj["bat"]?.jsonPrimitive?.intOrNull ?: current.batteryPercent,
                temperatureCelsius = obj["temp"]?.jsonPrimitive?.floatOrNull ?: current.temperatureCelsius,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }.getOrElse {
            current.copy(lastUpdatedMillis = System.currentTimeMillis())
        }
    }
}
