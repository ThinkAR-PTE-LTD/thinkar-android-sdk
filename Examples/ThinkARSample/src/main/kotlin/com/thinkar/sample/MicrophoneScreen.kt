package com.thinkar.sample

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.thinkar.kit.GlassClient
import kotlin.math.min
import kotlin.math.sqrt

/** Listen through the glass microphone and show how loud it is. */
@Composable
fun MicrophoneScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    var isListening by remember { mutableStateOf(false) }
    var level by remember { mutableDoubleStateOf(0.0) }
    var denied by remember { mutableStateOf(false) }
    val call = rememberCallStatus()
    // ThinkARKit checks the permission; asking for it is the app's.
    val askMicrophone = rememberPermissionGate(listOf(Manifest.permission.RECORD_AUDIO))

    // The microphone runs while this effect does, and stops when the button or leaving the
    // screen cancels it.
    LaunchedEffect(isListening) {
        level = 0.0
        if (!isListening) return@LaunchedEffect
        call.run { client.microphone().collect { level = AudioLevel.of(it) } }
        isListening = false
    }

    FormScreen("Microphone", onBack) {
        Section(footer = "ThinkARKit turns the glass microphone on while you listen. 16 kHz mono PCM: hand the frames to your own speech or AI service.") {
            ActionRow(if (isListening) "Stop listening" else "Listen") {
                if (isListening) {
                    isListening = false
                } else {
                    askMicrophone { granted ->
                        denied = !granted
                        isListening = granted
                    }
                }
            }
            LevelMeter(level)
        }
        CallErrorRow(call)
        if (denied) NoteRow("Allow the microphone in Settings to listen through the glasses.", Theme.error)
    }
}

/** A bar from 0 (silence) to 1 (full scale). */
@Composable
fun LevelMeter(level: Double) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(Theme.Size.meterHeight)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = "Microphone level ${(level * 100).toInt()} percent" },
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(level.toFloat())
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** How loud a frame of 16-bit little-endian PCM is, 0–1 (its RMS). */
object AudioLevel {
    fun of(frame: ByteArray): Double {
        val count = frame.size / 2
        if (count == 0) return 0.0
        var sumOfSquares = 0.0
        for (index in 0 until count) {
            val low = frame[index * 2].toInt() and 0xFF
            val sample = ((frame[index * 2 + 1].toInt() shl 8) or low).toShort().toDouble()
            sumOfSquares += sample * sample
        }
        return min(1.0, sqrt(sumOfSquares / count) / Short.MAX_VALUE)
    }
}
