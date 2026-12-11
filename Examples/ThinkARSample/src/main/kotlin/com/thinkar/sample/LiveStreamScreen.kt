package com.thinkar.sample

import android.Manifest
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassLiveStream
import com.thinkar.kit.GlassLiveStreamAudio
import com.thinkar.kit.GlassLiveStreamStatus
import com.thinkar.kit.GlassLiveStreamView
import com.thinkar.kit.GlassWifiNetwork
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.TimeSource

/** Live video from the glass camera over Wi-Fi. The network is kept in memory only, as a partner's app would decide per user. */
@Composable
fun LiveStreamScreen(onBack: () -> Unit) {
    val live = GlassClient.shared.liveStream
    val status by live.status.collectAsStateWithLifecycle()
    val scope = rememberCallScope()
    // Start, stop and the glass-start switch.
    val call = rememberCallStatus()
    // Show on the glass: its own status, so a stream or switch call never blocks it.
    val showing = rememberCallStatus()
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
        Section(
            footer = "The glass shows the stream only on its Livestream page. To have it show there, turn on \"Wearer can start from the glass\" and start from the glass.",
        ) {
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
        if (status.phase == GlassLiveStreamStatus.Phase.STREAMING) StreamOutSection(live)
        Section(footer = "The glass shows text only while it streams, on its Livestream page.") {
            TextRow("A line for the glass", line, { line = it })
            val streaming = status.phase == GlassLiveStreamStatus.Phase.STREAMING
            ActionRow("Show on the glass", enabled = !showing.isRunning && line.isNotEmpty() && streaming) {
                scope.send(showing) { live.show(line) }
            }
            CallErrorRow(showing)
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
 * What the app gets from `liveStream.frames` and `liveStream.audio`: H.264 frames and PCM audio,
 * ready to send on to your own server. Shown only while the glass streams, so each stream starts
 * its readout afresh.
 */
@Composable
private fun StreamOutSection(live: GlassLiveStream) {
    var framesPerSecond by remember { mutableIntStateOf(0) }
    var kilobitsPerSecond by remember { mutableIntStateOf(0) }
    var readsAudio by remember { mutableStateOf(false) }
    var audioLevel by remember { mutableIntStateOf(0) }
    val audio = rememberCallStatus()
    // The audio is the wearer's voice: ThinkARKit needs the microphone grant first.
    val askForMicrophone = rememberPermissionGate(listOf(Manifest.permission.RECORD_AUDIO))

    LaunchedEffect(live) {
        var started = TimeSource.Monotonic.markNow()
        var frames = 0
        var bytes = 0L
        live.frames.collect { frame ->
            // Send frames and audio to your own server here: an RTMP or WebRTC library takes
            // H.264 like this as it is. Start a new connection at a keyframe (frame.isKeyframe).
            frames += 1
            bytes += frame.data.size
            val seconds = started.elapsedNow().inWholeMilliseconds / 1000.0
            if (seconds < 1) return@collect
            framesPerSecond = (frames / seconds).roundToInt()
            kilobitsPerSecond = (bytes * 8 / 1000 / seconds).toInt()
            started = TimeSource.Monotonic.markNow()
            frames = 0
            bytes = 0
        }
    }
    LaunchedEffect(readsAudio) {
        if (readsAudio) audio.run { live.audio.collect { audioLevel = peakPercent(it.pcm) } }
    }

    Section("For your server", footer = "What your app gets to send on. ThinkARKit sends nothing anywhere itself.") {
        ValueRow("Frames a second", "$framesPerSecond")
        ValueRow("Video", "H.264, $kilobitsPerSecond kbit/s")
        SwitchRow("Read the audio", readsAudio) { read ->
            if (read) askForMicrophone { granted -> readsAudio = granted } else readsAudio = false
        }
        if (readsAudio) {
            ValueRow(
                "Audio",
                "${GlassLiveStreamAudio.SAMPLE_RATE} Hz, ${GlassLiveStreamAudio.CHANNEL_COUNT} channel, 16-bit",
            )
            ValueRow("Audio level", "$audioLevel%")
        }
        CallErrorRow(audio)
    }
}

/** The loudest sample in a chunk of signed 16-bit little-endian PCM, as a percentage. */
private fun peakPercent(pcm: ByteArray): Int {
    var peak = 0
    for (index in 0 until pcm.size - 1 step 2) {
        val sample = (pcm[index].toInt() and 0xFF) or (pcm[index + 1].toInt() shl 8)
        peak = maxOf(peak, abs(sample.toShort().toInt()))
    }
    return minOf(100, peak * 100 / Short.MAX_VALUE)
}

/**
 * The glass hides its Livestream app from its menu until the phone puts it there.
 * `liveStream.showOnGlassMenu` changes the menu at once.
 */
@Composable
private fun GlassMenuSection() {
    val client = GlassClient.shared
    Section("On the glass menu", footer = "The glass keeps this.") {
        MenuSwitch("Livestream", load = { client.liveStream.isOnGlassMenu() }, save = { client.liveStream.showOnGlassMenu(it) })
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
