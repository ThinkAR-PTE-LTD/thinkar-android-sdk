package com.thinkar.sample

import android.graphics.Bitmap
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassClient

/** Save what the glass is showing and see it on the phone. */
@Composable
fun ScreenCaptureScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    var received by remember { mutableFloatStateOf(0f) }

    FormScreen("Screen capture", onBack) {
        Section {
            ActionRow(if (call.isRunning) "Capturing…" else "Capture the glass screen", enabled = !call.isRunning) {
                received = 0f
                scope.send(call) {
                    val screenshot = client.captureScreen { got, total -> if (total > 0) received = got.toFloat() / total }
                    shot = decodePicture(screenshot.file)
                }
            }
            if (call.isRunning) LinearProgressIndicator(progress = { received })
        }
        shot?.let { Section("Glass screen") { PictureRow(it, "What the glass showed") } }
        CallErrorRow(call)
    }
}
