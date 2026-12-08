package com.thinkar.sample

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassProductLine
import com.thinkar.kit.TeleprompterEvent
import com.thinkar.kit.TeleprompterMode
import com.thinkar.kit.TeleprompterPageDirection
import com.thinkar.kit.TeleprompterPageRun
import com.thinkar.kit.TeleprompterPageState
import com.thinkar.kit.TeleprompterScript
import com.thinkar.kit.TeleprompterSpeed

/**
 * Send a script to the teleprompter. On an Ultra the wearer opens it on the glass; on a V1
 * glass the app runs the session and ThinkARKit turns the pages the wearer taps for, or on their
 * own at the chosen speed.
 */
@Composable
fun TeleprompterScreen(onBack: () -> Unit) {
    val teleprompter = GlassClient.shared.teleprompter
    val productLine = glassState().glass?.productLine
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var text by remember { mutableStateOf("Hello from ThinkARKit.\nThis script is shown on your glasses.") }
    var mode by remember { mutableStateOf(TeleprompterMode.MANUAL) }
    var speed by remember { mutableStateOf(TeleprompterSpeed.MEDIUM) }
    var pages by remember { mutableStateOf<TeleprompterPageRun?>(null) }
    var pageState by remember { mutableStateOf<TeleprompterPageState>(TeleprompterPageState.Ended) }
    var lastEvent by remember { mutableStateOf("None yet") }

    /** Stops the running page session, if there is one. */
    suspend fun stopPages() {
        val running = pages ?: return
        pages = null
        pageState = TeleprompterPageState.Ended
        running.stop()
    }

    LaunchedEffect(Unit) { teleprompter.events.collect { lastEvent = describe(it) } }
    LaunchedEffect(pages) { pages?.states?.collect { pageState = it } }

    FormScreen("Teleprompter", onBack) {
        Section("Script") {
            TextRow("Script", text, { text = it }, singleLine = false, modifier = Modifier.heightIn(min = Theme.Size.scriptMinHeight))
            val modes = buildList {
                add(TeleprompterMode.MANUAL to "By the wearer")
                add(TeleprompterMode.AUTOMATIC to "On their own")
                if (productLine == GlassProductLine.V2) add(TeleprompterMode.VOICE to "With the voice")
            }
            ChoiceRow("Pages turn", modes, mode) { mode = it }
            if (mode == TeleprompterMode.AUTOMATIC) {
                val speeds = listOf(TeleprompterSpeed.SLOW to "Slow", TeleprompterSpeed.MEDIUM to "Medium", TeleprompterSpeed.FAST to "Fast")
                ChoiceRow("Speed", speeds, speed) { speed = it }
            }
        }
        Section {
            ActionRow("Send to the glass", enabled = !call.isRunning) {
                scope.send(call) { teleprompter.load(TeleprompterScript(text, mode = mode, speed = speed)) }
            }
            if (productLine == GlassProductLine.V1) {
                ActionRow("Start on the glass", enabled = !call.isRunning) {
                    // A new run stops the last one, so the two never both turn the pages.
                    val autoTurn = speed.takeIf { mode == TeleprompterMode.AUTOMATIC }
                    scope.send(call) { pages = teleprompter.startPages(text, autoTurn = autoTurn) }
                }
                ActionRow("Stop", enabled = !call.isRunning) { scope.send(call) { stopPages() } }
                (pageState as? TeleprompterPageState.Showing)?.let { showing ->
                    ValueRow("Page", "${showing.page + 1} of ${showing.of}")
                    val run = pages
                    ActionRow("Previous page", enabled = !call.isRunning && showing.page > 0) {
                        scope.send(call) { run?.flip(TeleprompterPageDirection.PREVIOUS) }
                    }
                    ActionRow("Next page", enabled = !call.isRunning && showing.page < showing.of - 1) {
                        scope.send(call) { run?.flip(TeleprompterPageDirection.NEXT) }
                    }
                }
                if (mode == TeleprompterMode.AUTOMATIC) {
                    NoteRow("A V1 glass has no page timer, so ThinkARKit turns the pages from this phone while the session runs. Previous and Next send the same page turn.")
                }
            } else {
                NoteRow("Open the teleprompter on the glass to read it.")
            }
        }
        Section("Last event from the glass") { NoteRow(lastEvent) }
        CallErrorRow(call)
    }
}

private fun describe(event: TeleprompterEvent): String = when (event) {
    is TeleprompterEvent.OpenedOnGlass -> "Opened on the glass" + if (event.hasContent) "" else " (nothing to read)"
    TeleprompterEvent.ClosedOnGlass -> "Closed on the glass"
    is TeleprompterEvent.PageFlip -> "Page flip: ${event.direction.rawValue}"
    TeleprompterEvent.Started -> "Started"
    TeleprompterEvent.Stopped -> "Stopped"
    is TeleprompterEvent.Uploaded -> "Uploaded, ${event.rows} rows"
    is TeleprompterEvent.VoiceFollowFailed -> "Voice follow failed: ${event.reason}"
    is TeleprompterEvent.VoiceTranscript -> "Heard: ${event.text}"
}
