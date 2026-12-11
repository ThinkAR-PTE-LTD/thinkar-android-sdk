package com.thinkar.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassLinkState
import kotlinx.coroutines.launch

/**
 * One menu switch: read when the glass links, and shown as the glass last said, or as written once
 * it took the change. [onShownChange] is told what it shows each time that changes: null while
 * unknown.
 */
@Composable
fun MenuSwitch(
    title: String,
    load: suspend () -> Boolean,
    save: suspend (Boolean) -> Unit,
    onShownChange: (Boolean?) -> Unit = {},
) {
    val link = glassState().link
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    // What the glass holds; null until it has answered.
    var shown by remember { mutableStateOf<Boolean?>(null) }

    suspend fun read() = call.run { shown = load() }

    // Read again each time the glass links, as after a restart.
    LaunchedEffect(link) {
        if (link == GlassLinkState.LINKED) read()
    }

    // The glass took the change once the call returns, so it shows at once. A failed change
    // shows "Try again", since the glass may not have answered.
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

    LaunchedEffect(shown) { onShownChange(shown) }

    val value = shown
    when {
        value != null -> SwitchRow(title, value, enabled = !call.isRunning) { change(it) }
        call.isRunning -> ValueRow(title, "Reading…")
        else -> ActionRow("Try again: $title") { scope.launch { read() } }
    }
    CallErrorRow(call)
}
