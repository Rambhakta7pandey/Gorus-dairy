package com.example.util

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AppLanguage

@Composable
fun VoiceMicButton(
    language: AppLanguage,
    contentDescription: String,
    testTag: String = "voice_mic_button",
    onResult: (String) -> Unit,
    onError: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val startRecognition: () -> Unit = remember(language) {
        {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError?.invoke(
                    if (language == AppLanguage.NEPALI) {
                        "यो डिभाइसमा भ्वाइस इनपुट उपलब्ध छैन। कृपया टाइप गर्नुहोस्।"
                    } else {
                        "Voice recognition is not available on this device."
                    }
                )
            } else {
                try {
                    recognizer?.destroy()
                    val sr = SpeechRecognizer.createSpeechRecognizer(context)
                    recognizer = sr
                    sr.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            isListening = true
                        }

                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            isListening = false
                        }

                        override fun onError(error: Int) {
                            isListening = false
                            if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                                onError?.invoke(
                                    if (language == AppLanguage.NEPALI) "भ्वाइस सुन्न सकिएन, फेरि बोल्नुहोस्।"
                                    else "Could not hear clearly. Please speak again."
                                )
                            }
                        }

                        override fun onResults(results: Bundle?) {
                            isListening = false
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull()?.trim().orEmpty()
                            if (text.isNotEmpty()) {
                                onResult(text)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                            if (!partial.isNullOrBlank()) {
                                // Final results commit clean value
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })

                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        val localeTag = if (language == AppLanguage.NEPALI) "ne-NP" else "en-US"
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    }
                    isListening = true
                    sr.startListening(intent)
                } catch (_: Exception) {
                    isListening = false
                    onError?.invoke(
                        if (language == AppLanguage.NEPALI) "माइक सुरु गर्न सकिएन।"
                        else "Unable to start microphone."
                    )
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecognition()
        } else {
            onError?.invoke(
                if (language == AppLanguage.NEPALI) "माइक अनुमति अस्वीकृत गरियो।"
                else "Microphone permission denied."
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    IconButton(
        onClick = {
            if (isListening) {
                try {
                    recognizer?.stopListening()
                } catch (_: Exception) {
                }
                isListening = false
            } else {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    startRecognition()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        },
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
            contentDescription = contentDescription,
            tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }
}
