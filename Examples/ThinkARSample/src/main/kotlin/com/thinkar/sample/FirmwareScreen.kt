package com.thinkar.sample

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.thinkar.kit.GlassClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Put a firmware file from the phone on the glass. ThinkARKit downloads nothing: your app gets
 * the file (from your own server, here from the phone's files) and hands it over.
 */
@Composable
fun FirmwareScreen(updater: FirmwareUpdater, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var file by remember { mutableStateOf<File?>(null) }
    var targetVersion by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.send(call) { file = copyIn(context, uri) }
    }

    FormScreen("Firmware", onBack) {
        Section(
            footer = "With a version, the update ends once the glass runs it. Without one, once the glass is back from its restart. The glass needs enough battery, or to be charging.",
        ) {
            ActionRow(file?.name ?: "Choose a firmware file", enabled = !updater.isRunning) { pick.launch(arrayOf("*/*")) }
            TextRow("Version it installs (optional)", targetVersion, { targetVersion = it })
        }
        Section {
            if (updater.isRunning) {
                ActionRow("Cancel", destructive = true) { updater.cancel() }
            } else {
                ActionRow("Update the glass", enabled = file != null) {
                    file?.let { updater.start(it, targetVersion.trim().ifEmpty { null }, GlassClient.shared) }
                }
            }
            updater.progress?.let { step ->
                ValueRow("Step", step.phase)
                step.fraction?.let { LinearProgressIndicator(progress = { it.toFloat() }) }
            }
            updater.outcome?.let { NoteRow(it) }
        }
        CallErrorRow(updater.status)
        CallErrorRow(call)
    }
}

/** A picked file is lent to the app; keep a copy for the update. */
private suspend fun copyIn(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "firmware.bin"
    val copy = File(context.cacheDir, File(name).name)
    context.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use(input::copyTo) }
        ?: error("The file could not be read.")
    copy
}
