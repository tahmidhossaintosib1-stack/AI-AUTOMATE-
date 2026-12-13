package com.example.core

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SoundCue {
    CLICK,
    SUCCESS,
    ERROR,
    NOTIFICATION
}

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var volume: Float = 0.65f

    fun play(cue: SoundCue) {
        if (!enabled || volume <= 0.02f) return
        val scaledVol = (volume * 100f).toInt().coerceIn(5, 100)
        scope.launch {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, scaledVol)
                when (cue) {
                    SoundCue.CLICK -> {
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
                        delay(50)
                    }
                    SoundCue.SUCCESS -> {
                        toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 120)
                        delay(150)
                    }
                    SoundCue.ERROR -> {
                        toneGen.startTone(ToneGenerator.TONE_PROP_NACK, 180)
                        delay(200)
                    }
                    SoundCue.NOTIFICATION -> {
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                        delay(140)
                    }
                }
            } catch (e: Exception) {
                Log.w("SoundEffects", "Audio cue skipped: ${e.message}")
            } finally {
                try {
                    toneGen?.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}
