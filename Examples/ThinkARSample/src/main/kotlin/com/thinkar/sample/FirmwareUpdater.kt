package com.thinkar.sample

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thinkar.kit.FirmwareUpdate
import com.thinkar.kit.FirmwareUpdateProgress
import com.thinkar.kit.GlassClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** One firmware update for the whole app, so leaving the screen and coming back still shows it and can still cancel it. */
class FirmwareUpdater(private val scope: CoroutineScope) {
    var progress by mutableStateOf<FirmwareUpdateProgress?>(null)
        private set
    var outcome by mutableStateOf<String?>(null)
        private set
    val status = CallStatus()
    private var run by mutableStateOf<Job?>(null)
    val isRunning: Boolean get() = run != null

    /** Updates from [file]; [targetVersion] is the version it installs, when known. */
    fun start(file: File, targetVersion: String?, client: GlassClient) {
        if (run != null) return
        outcome = null
        progress = null
        run = scope.launch {
            status.run {
                // A real app passes the size and SHA-256 your server published for the
                // release; FirmwareUpdate.of reads them from the file itself.
                val release = withContext(Dispatchers.IO) { FirmwareUpdate.of(file) }
                val update = FirmwareUpdate(file, release.expectedSha256, release.expectedSize, targetVersion)
                client.updateFirmware(update) { step -> scope.launch { progress = step } }
                outcome = "The glass is updated."
            }
        }.also { job -> job.invokeOnCompletion { run = null } }
    }

    fun cancel() {
        run?.cancel()
    }
}
