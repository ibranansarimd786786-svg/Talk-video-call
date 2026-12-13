package com.example.ui.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

@Composable
fun rememberCallVoiceState(
    connected: Boolean,
    speakerEnabled: Boolean,
    micEnabled: Boolean,
    latestSpeech: String?
): Boolean {
    val context = LocalContext.current
    var isPartnerSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var lastSpokenText by remember { mutableStateOf<String?>(null) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                try {
                    val hiLocale = Locale.Builder().setLanguage("hi").setRegion("IN").build()
                    val langResult = instance?.setLanguage(hiLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        instance?.language = Locale.getDefault()
                    }
                    instance?.setPitch(1.08f)
                    instance?.setSpeechRate(0.96f)
                    instance?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            isPartnerSpeaking = true
                        }

                        override fun onDone(utteranceId: String?) {
                            isPartnerSpeaking = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isPartnerSpeaking = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            isPartnerSpeaking = false
                        }
                    })
                    ttsReady = true
                } catch (e: Exception) {
                    Log.w("CallAudio", "TTS setup skipped: ${e.message}")
                }
            }
        }
        instance
    }

    DisposableEffect(audioManager, tts) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
        } catch (e: Exception) {
            Log.w("CallAudio", "Audio mode failed: ${e.message}")
        }
        onDispose {
            try {
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
            try {
                audioManager?.isMicrophoneMute = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    audioManager?.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    audioManager?.isSpeakerphoneOn = false
                }
                audioManager?.mode = AudioManager.MODE_NORMAL
            } catch (e: Exception) {
                Log.w("CallAudio", "Audio restore failed: ${e.message}")
            }
        }
    }

    LaunchedEffect(speakerEnabled, micEnabled, audioManager) {
        try {
            audioManager?.isMicrophoneMute = !micEnabled
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager?.availableCommunicationDevices.orEmpty()
                if (speakerEnabled) {
                    val speaker = devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                    if (speaker != null) {
                        audioManager?.setCommunicationDevice(speaker)
                    }
                } else {
                    val earpiece = devices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    }
                    if (earpiece != null) {
                        audioManager?.setCommunicationDevice(earpiece)
                    } else {
                        audioManager?.clearCommunicationDevice()
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = speakerEnabled
            }
        } catch (e: Exception) {
            Log.w("CallAudio", "Audio routing update skipped: ${e.message}")
        }
        if (!speakerEnabled) {
            try {
                tts.stop()
            } catch (_: Exception) {
            }
            isPartnerSpeaking = false
        }
    }

    // Play soft connecting ringback tone until call connects
    LaunchedEffect(connected) {
        if (!connected) {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 60)
                while (!connected) {
                    toneGen.startTone(ToneGenerator.TONE_SUP_RINGTONE, 600)
                    delay(1200L)
                }
            } catch (e: Exception) {
                Log.w("CallAudio", "Ringtone skipped: ${e.message}")
            } finally {
                try {
                    toneGen?.stopTone()
                    toneGen?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    // Speak partner Hindi voice greeting & replies when connected & audio is enabled
    LaunchedEffect(ttsReady, connected, speakerEnabled, latestSpeech) {
        val text = latestSpeech
        if (ttsReady && connected && speakerEnabled && !text.isNullOrBlank() && text != lastSpokenText) {
            lastSpokenText = text
            try {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
            } catch (e: Exception) {
                Log.w("CallAudio", "TTS speak skipped: ${e.message}")
            }
        }
    }

    return isPartnerSpeaking
}
