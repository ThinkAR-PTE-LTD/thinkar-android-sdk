package com.thinkar.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassControlAction
import com.thinkar.kit.GlassGesture

/** Use the glass's touch bar and button from the phone, and see the wearer's own gestures where the glass reports them (V1). */
@Composable
fun GlassControlsScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    val has = glassState().glass?.capabilities.orEmpty()
    val takesControls = GlassCapability.GLASS_CONTROLS in has
    val hearsGestures = GlassCapability.GLASS_GESTURES in has
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var gestures by remember { mutableStateOf<List<GlassGesture>>(emptyList()) }

    LaunchedEffect(hearsGestures) {
        if (!hearsGestures) return@LaunchedEffect
        client.gestures.collect { gestures = (listOf(it) + gestures).take(Theme.Count.GESTURES_KEPT) }
    }

    @Composable
    fun control(action: GlassControlAction, title: String) =
        ActionRow(title, enabled = !call.isRunning) { scope.send(call) { client.perform(action) } }

    FormScreen("Glass controls", onBack) {
        if (takesControls) {
            Section("Touch bar") {
                control(GlassControlAction.SWIPE_FORWARD, "Swipe forward")
                control(GlassControlAction.SWIPE_BACKWARD, "Swipe back")
                control(GlassControlAction.TAP_ONCE, "Tap")
                control(GlassControlAction.TAP_TWICE, "Double tap")
                control(GlassControlAction.LONG_PRESS, "Long press")
            }
            Section("Button", footer = "The glass acts as if the wearer did it.") {
                control(GlassControlAction.BUTTON_PRESS_ONCE, "Press")
                control(GlassControlAction.BUTTON_PRESS_TWICE, "Press twice")
            }
            CallErrorRow(call)
        }
        if (hearsGestures) {
            Section("Wearer's gestures", footer = "Sent from the glass's navigation screens only: on the AI screen a tap turns the mic on or off and is not reported. Newest first.") {
                if (gestures.isEmpty()) NoteRow("None yet")
                gestures.forEach { ValueRow(it.kind.name.lowercase().replaceFirstChar(Char::uppercase), it.screen) }
            }
        }
    }
}
