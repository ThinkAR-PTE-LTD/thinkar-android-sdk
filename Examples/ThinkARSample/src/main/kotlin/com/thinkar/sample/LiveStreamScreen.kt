package com.thinkar.sample

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassLinkState
import com.thinkar.kit.GlassLiveStreamStatus
import com.thinkar.kit.GlassLiveStreamView
import com.thinkar.kit.GlassWifiNetwork
import kotlin.time.Duration
import kotlinx.coroutines.launch

/** Live video from the glass camera over Wi-Fi. The network is kept in memory only, as a partner's app would decide per user. */
@Composable
fun LiveStreamScreen(onBack: () -> Unit) {
    val live = GlassClient.shared.liveStream
    val status by live.status.collectAsStateWithLifecycle()
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var networkName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var line by remember { mutableStateOf("") }
    var glassMayStart by remember { mutableStateOf(false) }
    // The network check: its own status, so its answer shows apart from the stream's calls.
    val check = rememberCallStatus()
    var canJoin by remember { mutableStateOf<String?>(null) }
    val network = GlassWifiNetwork(networkName, password)
    val idle = !call.isRunning

    // Shows the switch moved at once, and back if the call fails.
    fun setGlassStart(allow: Boolean, on: GlassWifiNetwork?) {
        glassMayStart = allow
        scope.send(call) {
            try {
                live.setNetworkForGlassStart(on)
            } catch (error: Exception) {
                glassMayStart = !allow
                throw error
            }
        }
    }

    // A changed network is not the one the glass was given: take it back.
    fun changeNetwork(change: () -> Unit) {
        change()
        if (glassMayStart) setGlassStart(false, null)
    }

    FormScreen("Live stream", onBack) {
        Section("Wi-Fi", footer = "The glass needs a 2.4 GHz network, and this phone must be on the same one.") {
            TextRow("Network name", networkName, { changeNetwork { networkName = it; canJoin = null } })
            TextRow("Password", password, { changeNetwork { password = it; canJoin = null } }, secret = true)
            ActionRow("Check the glass can join", enabled = idle && !check.isRunning && networkName.isNotEmpty() && !status.isActive) {
                canJoin = null
                scope.send(check) {
                    live.checkNetwork(network)
                    canJoin = network.name
                }
            }
            if (check.isRunning) NoteRow("Checking… this takes up to 30 seconds.")
            canJoin?.let { NoteRow("The glass can join $it.", Theme.good) }
            CallErrorRow(check)
        }
        Section {
            AndroidView(
                factory = ::GlassLiveStreamView,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(Theme.Size.VIDEO_ASPECT)
                    .clip(RoundedCornerShape(Theme.cornerRadius)),
            )
            if (status.isActive) {
                ActionRow("Stop", enabled = idle, destructive = true) { scope.send(call) { live.stop() } }
            } else {
                ActionRow("Start", enabled = idle && networkName.isNotEmpty()) { scope.send(call) { live.start(network) } }
            }
        }
        Section("Status") {
            ValueRow("Phase", label(status.phase))
            if (status.phase == GlassLiveStreamStatus.Phase.STREAMING) {
                ValueRow("Frames a second", "${status.framesPerSecond}")
                ValueRow("Size", "${status.width} × ${status.height}")
                ValueRow("Streamed", minutesSeconds(status.streamed))
            }
            status.errorMessage?.let { NoteRow(it, Theme.error) }
            val last = status.lastStream
            if (last != null && !status.isActive) {
                ValueRow("Last stream", "${minutesSeconds(last.streamed)}, ended by ${last.endedBy.name.lowercase()}")
            }
        }
        Section(footer = "The glass shows text only while it streams.") {
            TextRow("A line for the glass", line, { line = it })
            ActionRow("Show on the glass", enabled = idle && line.isNotEmpty() && status.phase == GlassLiveStreamStatus.Phase.STREAMING) {
                scope.send(call) { live.show(line) }
            }
        }
        Section(
            footer = "Then the wearer opens Livestream on the glass, and it joins this network. Livestream must be on the glass menu (below). A stream keeps running when you leave this screen.",
        ) {
            SwitchRow("Wearer can start from the glass", glassMayStart, enabled = idle && (networkName.isNotEmpty() || glassMayStart)) { allow ->
                setGlassStart(allow, if (allow) network else null)
            }
        }
        CallErrorRow(call)
        GlassMenuSection()
    }
}

/**
 * The glass hides its Livestream app and its camera from its menu until the phone puts them
 * there. Each has its own switch: `liveStream.showOnGlassMenu` changes the menu at once, and
 * `camera.showOnGlassMenu` restarts the glass.
 */
@Composable
private fun GlassMenuSection() {
    val client = GlassClient.shared
    Section("On the glass menu", footer = "The glass keeps these. Changing the camera restarts the glass; it reconnects by itself.") {
        MenuSwitch("Livestream", load = { client.liveStream.isOnGlassMenu() }, save = { client.liveStream.showOnGlassMenu(it) })
        MenuSwitch("Camera", restarts = true, load = { client.camera.isOnGlassMenu() }, save = { client.camera.showOnGlassMenu(it) })
    }
}

/** One menu switch: read when the glass links, and shown as the glass last said, or as written once it took the change. */
@Composable
private fun MenuSwitch(
    title: String,
    restarts: Boolean = false,
    load: suspend () -> Boolean,
    save: suspend (Boolean) -> Unit,
) {
    val link = glassState().link
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    // What the glass holds; null until it has answered.
    var shown by remember { mutableStateOf<Boolean?>(null) }
    var askToChange by remember { mutableStateOf<Boolean?>(null) }

    suspend fun read() = call.run { shown = load() }

    // Read again each time the glass links, as after a restart.
    LaunchedEffect(link) {
        if (link == GlassLinkState.LINKED) read()
    }

    // The glass took the change once the call returns, so it shows at once; a restart reads it
    // again when the glass links. A failed change shows "Try again", since the glass may have
    // restarted before it answered.
    fun change(to: Boolean) {
        scope.send(call) {
            try {
                save(to)
                shown = to
            } catch (error: Exception) {
                shown = null
                throw error
            }
        }
    }

    val value = shown
    when {
        value != null -> SwitchRow(title, value, enabled = !call.isRunning) { if (restarts) askToChange = it else change(it) }
        call.isRunning -> ValueRow(title, "Reading…")
        else -> ActionRow("Try again: $title") { scope.launch { read() } }
    }
    CallErrorRow(call)

    askToChange?.let { to ->
        AlertDialog(
            onDismissRequest = { askToChange = null },
            title = { Text(if (to) "Put the ${title.lowercase()} on the glass menu?" else "Take the ${title.lowercase()} off the glass menu?") },
            text = { Text("The glass restarts to change its menu.") },
            confirmButton = {
                TextButton(onClick = {
                    askToChange = null
                    change(to)
                }) { Text("Restart the glass") }
            },
            dismissButton = { TextButton(onClick = { askToChange = null }) { Text("Cancel") } },
        )
    }
}

private fun label(phase: GlassLiveStreamStatus.Phase): String = when (phase) {
    GlassLiveStreamStatus.Phase.IDLE -> "Not streaming"
    GlassLiveStreamStatus.Phase.JOINING_NETWORK -> "Glass joining Wi-Fi…"
    GlassLiveStreamStatus.Phase.CONNECTING -> "Connecting…"
    GlassLiveStreamStatus.Phase.STARTING_CAMERA -> "Starting the camera…"
    GlassLiveStreamStatus.Phase.STREAMING -> "Streaming"
    GlassLiveStreamStatus.Phase.RECOVERING -> "Reconnecting…"
    GlassLiveStreamStatus.Phase.STOPPING -> "Stopping…"
    GlassLiveStreamStatus.Phase.FAILED -> "Failed"
}

/** A length as minutes and seconds, such as 2:05. */
fun minutesSeconds(duration: Duration): String {
    val seconds = duration.inWholeSeconds
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
