package com.thinkar.sample

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinkar.kit.GlassAlbumCopyProgress
import com.thinkar.kit.GlassAlbumCopyResult
import com.thinkar.kit.GlassCamera
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassLinkState
import com.thinkar.kit.GlassWifiNetwork
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

/**
 * Take a photo with the glass camera; on a glass with the camera capability, record videos and
 * save photos on the glass; and on one with the album capability, copy those to this phone.
 */
@Composable
fun PhotoScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    val capabilities = glassState().glass?.capabilities.orEmpty()
    val hasCamera = GlassCapability.CAMERA in capabilities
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
        if (GlassCapability.ALBUM in capabilities) AlbumSections()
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
    // What the Camera menu switch below shows; null until the glass has answered.
    var cameraOnMenu by remember { mutableStateOf<Boolean?>(null) }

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
        // With the Camera app off the menu, the glass would open Photo Translation instead.
        ActionRow("Save a photo on the glass", enabled = !call.isRunning && cameraOnMenu != false) {
            scope.send(call) { camera.savePhoto() }
        }
        if (cameraOnMenu == false) NoteRow("Turn on \"Camera on the glass menu\" to save photos on the glass.")
    }
    CallErrorRow(call)
    Section(footer = "The wearer takes photos and videos from the glass's Camera app. The glass restarts when this changes.") {
        MenuSwitch(
            "Camera on the glass menu",
            load = { camera.isOnGlassMenu() },
            save = { camera.showOnGlassMenu(it) },
            onShownChange = { cameraOnMenu = it },
        )
    }
}

/**
 * The photos and videos the glass saved, copied to this phone over Wi-Fi. The glass deletes each
 * file it sends, so the copies in the app's files/Glass album are the only ones. The network is
 * kept in memory only.
 */
@Composable
private fun AlbumSections() {
    val album = GlassClient.shared.album
    val folder = File(LocalContext.current.filesDir, "Glass album")
    // ThinkARKit keeps the counts up to date, after a copy too, and clears them when the glass goes.
    val counts by album.countUpdates.collectAsStateWithLifecycle(initialValue = null)
    // Leaving the screen stops the copy.
    val scope = rememberCoroutineScope()
    val call = rememberCallStatus()
    var networkName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf<GlassAlbumCopyProgress?>(null) }
    var copied by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<GlassAlbumCopyResult?>(null) }
    var copying by remember { mutableStateOf<Job?>(null) }

    Section("On the glass") {
        val now = counts
        if (now == null) {
            NoteRow("Waiting for the glass…")
        } else {
            ValueRow("Photos", "${now.photos}")
            ValueRow("Videos", "${now.videos}")
        }
    }
    Section(
        "Copy to this phone",
        footer = "The glass joins this 2.4 GHz network, and this phone must be on the same one. " +
            "The glass deletes each file once it has sent it; the copies go to files/Glass album.",
    ) {
        TextRow("Network name", networkName, { networkName = it })
        TextRow("Password", password, { password = it }, secret = true)
        val job = copying
        if (job != null) {
            val step = progress
            if (step == null) NoteRow("Starting…") else ValueRow(label(step.phase), "${step.done} of ${step.total}")
            ValueRow("Copied", "$copied")
            ActionRow("Stop", destructive = true) { job.cancel() }
        } else {
            ActionRow("Copy to this phone", enabled = networkName.isNotEmpty()) {
                val network = GlassWifiNetwork(networkName, password)
                progress = null
                copied = 0
                result = null
                copying = scope.send(call) {
                    // The callbacks arrive on the main thread.
                    result = album.copyToPhone(folder, network, onCopied = { copied += 1 }, progress = { progress = it })
                }.apply { invokeOnCompletion { copying = null } }
            }
        }
        val last = result
        if (last != null && job == null) NoteRow(summary(last), if (last.stop == null) Theme.good else Theme.busy)
        CallErrorRow(call)
    }
}

private fun label(phase: GlassAlbumCopyProgress.Phase): String = when (phase) {
    GlassAlbumCopyProgress.Phase.CONNECTING -> "Glass joining Wi-Fi…"
    GlassAlbumCopyProgress.Phase.LISTING -> "Listing the files…"
    GlassAlbumCopyProgress.Phase.COPYING -> "Copying…"
    GlassAlbumCopyProgress.Phase.CONVERTING -> "Converting a video…"
}

private fun summary(result: GlassAlbumCopyResult): String = buildString {
    append("Copied ${result.files.size} of ${result.total}.")
    if (result.failed > 0) append(" ${result.failed} failed.")
    result.stop?.let { append(" Stopped: ${it.name.lowercase()}.") }
}
