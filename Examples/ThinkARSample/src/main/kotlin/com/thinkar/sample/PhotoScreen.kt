package com.thinkar.sample

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassCamera
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassLinkState
import kotlinx.coroutines.CoroutineScope

/** Take a photo with the glass camera (Ultra-class glasses), and on a glass with the camera capability, record videos and save photos on the glass. */
@Composable
fun PhotoScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    val hasCamera = GlassCapability.CAMERA in glassState().glass?.capabilities.orEmpty()
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var photo by remember { mutableStateOf<Bitmap?>(null) }

    FormScreen("Photo", onBack) {
        Section(footer = "The photo comes back to this phone.") {
            ActionRow(if (call.isRunning) "Taking a photo…" else "Take a photo", enabled = !call.isRunning) {
                scope.send(call) { photo = decodePicture(client.takePhoto()) }
            }
        }
        photo?.let { Section("Last photo") { PictureRow(it, "The last photo from the glass") } }
        CallErrorRow(call)
        if (hasCamera) CameraSections(scope)
    }
}

/** Videos and photos kept on the glass, and the video length. */
@Composable
private fun CameraSections(scope: CoroutineScope) {
    val camera = GlassClient.shared.camera
    val link = glassState().link
    val call = rememberCallStatus()
    // What the glass holds; null until it has answered.
    var videoLength by remember { mutableStateOf<Int?>(null) }

    // Read again each time the glass links, as after a restart.
    LaunchedEffect(link) {
        if (link == GlassLinkState.LINKED) call.run { videoLength = camera.videoLength() }
    }

    Section("Camera", footer = "The glass keeps these. A video stops at its length or when the wearer taps; the phone can't stop it.") {
        val length = videoLength
        if (length == null) {
            ValueRow("Video length", "Reading…")
        } else {
            // Shows the new length at once, and the old one again if the glass refuses it.
            StepperRow("Video length: $length s", length, 5..GlassCamera.LONGEST_VIDEO_SECONDS, step = 5, enabled = !call.isRunning) { new ->
                videoLength = new
                scope.send(call) {
                    try {
                        camera.setVideoLength(new)
                    } catch (error: Exception) {
                        videoLength = length
                        throw error
                    }
                }
            }
        }
        ActionRow("Start video", enabled = !call.isRunning) { scope.send(call) { camera.startVideo() } }
        ActionRow("Save a photo on the glass", enabled = !call.isRunning) { scope.send(call) { camera.savePhoto() } }
    }
    CallErrorRow(call)
}
