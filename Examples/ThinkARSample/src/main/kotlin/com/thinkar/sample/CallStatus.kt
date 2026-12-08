package com.thinkar.sample

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassState
import com.thinkar.kit.ThinkARException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Runs glass calls for a screen and keeps what went wrong, so every screen handles errors the
 * same way.
 */
class CallStatus {
    var isRunning by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    suspend fun run(call: suspend () -> Unit) {
        isRunning = true
        error = null
        try {
            call()
        } catch (cancelled: CancellationException) {
            // The screen went away or the user stopped it: nothing to show.
            throw cancelled
        } catch (failure: Exception) {
            error = describe(failure)
        } finally {
            isRunning = false
        }
    }

    companion object {
        /** ThinkARKit's own sentence, with its code for support. */
        fun describe(error: Throwable): String = when (error) {
            is ThinkARException -> "${error.message} (${error.code.code})"
            else -> error.message ?: error.toString()
        }
    }
}

@Composable
fun rememberCallStatus(): CallStatus = remember { CallStatus() }

/** The app's scope for button calls ([SampleApp.calls]): leaving a screen does not cancel them. */
@Composable
fun rememberCallScope(): CoroutineScope = (LocalContext.current.applicationContext as SampleApp).calls

/** Starts [call] in this scope through [status]. */
fun CoroutineScope.send(status: CallStatus, call: suspend () -> Unit): Job =
    launch { status.run(call) }

/** The glass state, followed while the screen shows. */
@Composable
fun glassState(): GlassState = GlassClient.shared.state.collectAsStateWithLifecycle().value
