package com.thinkar.sample

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.thinkar.kit.ConnectedGlass
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassLinkState
import com.thinkar.kit.GlassState

/** The connected glass: what it is, its link and battery, and each feature it has. */
@Composable
fun GlassScreen(glass: ConnectedGlass, state: GlassState, open: (Screen) -> Unit) {
    val client = GlassClient.shared
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    val has = glass.capabilities
    val usable = state.link.isUsable

    FormScreen(
        title = "ThinkARKit Sample",
        onBack = null,
        actions = {
            IconButton(onClick = { open(Screen.Log) }) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Log") }
        },
    ) {
        Section("Glass") {
            ValueRow("Name", glass.name)
            ValueRow("Model", glass.model.rawValue)
            ValueRow("Firmware", glass.firmwareVersion)
            ValueRow("Battery", state.battery?.let { if (it.isCharging) "${it.percent}% (charging)" else "${it.percent}%" } ?: "—")
            LinkStateLabel(state)
        }
        Section("Features") {
            if (glass.isSupported) {
                features(has).forEach { screen -> ActionRow(screen.title, enabled = usable) { open(screen) } }
            } else {
                NoteRow("This release supports AI Ultra glasses.")
            }
        }
        Section {
            if (state.link == GlassLinkState.IDLE || state.link == GlassLinkState.NEEDS_ATTENTION) {
                ActionRow("Reconnect", enabled = !call.isRunning) { scope.send(call) { client.reconnect() } }
            }
            ActionRow("Disconnect", enabled = !call.isRunning, destructive = true) { scope.send(call) { client.disconnect() } }
        }
        CallErrorRow(call)
    }
}

/** The feature screens this glass has, by what its capabilities say. */
private fun features(has: Set<GlassCapability>): List<Screen> = buildList {
    add(Screen.Settings)
    if (GlassCapability.CANVAS in has) add(Screen.Canvas)
    if (GlassCapability.DISPLAY_IMAGE in has) add(Screen.Display)
    if (GlassCapability.PHOTO in has) add(Screen.Photo)
    if (GlassCapability.LIVE_STREAM in has) add(Screen.LiveStream)
    if (GlassCapability.PHOTO_TRANSLATION in has) add(Screen.PhotoTranslation)
}
