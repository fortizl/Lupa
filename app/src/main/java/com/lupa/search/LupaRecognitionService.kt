package com.lupa.search

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/** Stub necesario para que Android permita elegir la app como asistente. */
class LupaRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }
    override fun onCancel(listener: Callback?) {}
    override fun onStopListening(listener: Callback?) {}
}
