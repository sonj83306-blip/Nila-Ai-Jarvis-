package com.nila.jarvis

import android.app.Application
import com.google.firebase.FirebaseApp
import com.nila.jarvis.ai.NilaGeminiService
import com.nila.jarvis.ble.SmartGadgetBleManager
import com.nila.jarvis.voice.NilaVoiceEngine

class NilaApplication : Application() {

    lateinit var bleManager: SmartGadgetBleManager
        private set

    lateinit var voiceEngine: NilaVoiceEngine
        private set

    lateinit var geminiService: NilaGeminiService
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)

        bleManager = SmartGadgetBleManager(applicationContext)
        voiceEngine = NilaVoiceEngine(applicationContext)
        geminiService = NilaGeminiService(bleManager)
    }
}
