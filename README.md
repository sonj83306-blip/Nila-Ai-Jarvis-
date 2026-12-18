# NILA AI JARVIS — Native Android Kotlin + Jetpack Compose

Native Android project (`com.nila.jarvis`) featuring:
- **Tamil, Tanglish, and English Voice Assistant** (`SpeechRecognizer` + `TextToSpeech` + `LanguageDetector`)
- **Gemini AI via Firebase AI Logic** (`com.google.firebase:firebase-ai` with `GenerativeBackend.googleAI()` and Gemini Function Calling)
- **Smart Gadget BLE Architecture** (`BluetoothLeScanner` + `BluetoothGatt` JSON-over-GATT protocol)
- **JARVIS Futuristic Compose HUD** (`JarvisArcReactor`, audio-reactive telemetry rings, BLE control sheet)

## Firebase & GitHub Actions Cloud APK Setup
1. Register Android app package `com.nila.jarvis` (and `com.nila.jarvis.debug` for debug builds) in your Firebase Console and enable **Firebase AI Logic (Gemini Developer API)**.
2. Download `google-services.json` and either:
   - Place it at `app/google-services.json`, OR
   - Base64-encode it (`base64 -w 0 google-services.json`) and save it as the GitHub repository secret `GOOGLE_SERVICES_JSON_BASE64`.
3. Push to `main` or trigger **NILA AI JARVIS Android CI** in GitHub Actions to compile the debug APK and download it from workflow artifacts.
