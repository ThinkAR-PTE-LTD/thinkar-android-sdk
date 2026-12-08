package com.thinkar.sample

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.thinkar.kit.GlassAlbumCopyProgress
import com.thinkar.kit.GlassAlbumCopyResult
import com.thinkar.kit.GlassAlbumCopyStop
import com.thinkar.kit.GlassAlbumCounts
import com.thinkar.kit.GlassAlbumFile
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassWifiNetwork
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

/**
 * Photos and videos copied from the glass to this phone. The glass deletes each file it sends,
 * so the copies in the app's "Glass album" folder are the only ones. The network is kept in
 * memory only.
 */
@Composable
fun AlbumScreen(onBack: () -> Unit) {
    val album = GlassClient.shared.album
    val context = LocalContext.current
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var networkName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    // ThinkARKit keeps the counts up to date, after a copy too, and clears them when the glass goes.
    val counts by produceState<GlassAlbumCounts?>(null) { album.countUpdates.collect { value = it } }
    var progress by remember { mutableStateOf<GlassAlbumCopyProgress?>(null) }
    var lastResult by remember { mutableStateOf<GlassAlbumCopyResult?>(null) }
    var files by remember { mutableStateOf<List<GlassAlbumFile>>(emptyList()) }
    var copying by remember { mutableStateOf<Job?>(null) }
    var opened by remember { mutableStateOf<GlassAlbumFile?>(null) }
    val isCopying = copying != null

    DisposableEffect(Unit) { onDispose { copying?.cancel() } }

    FormScreen("Album", onBack) {
        Section("Wi-Fi", footer = "The glass needs a 2.4 GHz network, and this phone must be on the same one.") {
            TextRow("Network name", networkName, { networkName = it })
            TextRow("Password", password, { password = it }, secret = true)
        }
        Section("On the glass") {
            val held = counts
            if (held != null) {
                ValueRow("Photos", "${held.photos}")
                ValueRow("Videos", "${held.videos}")
            } else {
                NoteRow("Waiting for the glass…")
            }
        }
        Section(footer = "The glass deletes each file once it has sent it.") {
            if (isCopying) {
                CopyProgressRow(progress)
                ActionRow("Stop", destructive = true) { copying?.cancel() }
            } else {
                ActionRow("Copy to this phone", enabled = networkName.isNotEmpty() && !call.isRunning) {
                    progress = null
                    lastResult = null
                    copying = scope.launch {
                        call.run {
                            // The callbacks arrive on the main thread. Stop cancels this job, and the
                            // copy still returns what it copied.
                            lastResult = album.copyToPhone(
                                File(context.filesDir, ALBUM_FOLDER),
                                GlassWifiNetwork(networkName, password),
                                onCopied = { files = files + it },
                                progress = { progress = it },
                            )
                        }
                    }.also { job -> job.invokeOnCompletion { copying = null } }
                }
            }
            val result = lastResult
            if (result != null && !isCopying) NoteRow(summary(result), if (result.stop == null) Theme.good else Theme.busy)
        }
        if (files.isNotEmpty()) {
            Section("On this phone") { AlbumGrid(files) { opened = it } }
        }
        CallErrorRow(call)
    }

    opened?.let { file -> AlbumFileDialog(file) { opened = null } }
}

/** Which file of how many, and how far through it. */
@Composable
private fun CopyProgressRow(progress: GlassAlbumCopyProgress?) {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small)) {
        val step = progress?.let { minOf(it.done + 1, it.total) }
        Text(
            when (progress?.phase) {
                null -> "Starting…"
                GlassAlbumCopyProgress.Phase.CONNECTING -> "Glass joining Wi-Fi…"
                GlassAlbumCopyProgress.Phase.LISTING -> "Listing the files…"
                GlassAlbumCopyProgress.Phase.COPYING -> "Copying $step of ${progress.total}"
                GlassAlbumCopyProgress.Phase.CONVERTING -> "Converting video $step of ${progress.total}"
            },
        )
        if (progress?.phase == GlassAlbumCopyProgress.Phase.COPYING && progress.fileSize > 0) {
            LinearProgressIndicator(progress = { progress.fileBytes.toFloat() / progress.fileSize })
        } else {
            LinearProgressIndicator()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumGrid(files: List<GlassAlbumFile>, onOpen: (GlassAlbumFile) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Theme.Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small),
        modifier = Modifier.padding(vertical = Theme.Spacing.small),
    ) {
        files.forEach { file -> AlbumTile(file) { onOpen(file) } }
    }
}

/** A square picture of the file: the photo, or the video's cover with its length. */
@Composable
private fun AlbumTile(file: GlassAlbumFile, onClick: () -> Unit) {
    val context = LocalContext.current
    val picture = rememberPreview(file)
    Box(
        Modifier
            .size(Theme.Size.albumTile)
            .clip(RoundedCornerShape(Theme.cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .semantics { contentDescription = describe(context, file) },
    ) {
        picture?.let {
            Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(Theme.Size.albumTile))
        }
        file.duration?.let {
            Text(
                "▶ ${minutesSeconds(it)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(Theme.Spacing.small)
                    .background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(Theme.cornerRadius))
                    .padding(horizontal = Theme.Spacing.small),
            )
        }
        if (!file.intact || !file.playable) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = Theme.busy, modifier = Modifier.align(Alignment.TopEnd).padding(Theme.Spacing.small))
        }
    }
}

/** The photo itself, or a video's cover; null while it loads or when there is none. */
@Composable
private fun rememberPreview(file: GlassAlbumFile): Bitmap? {
    val source = if (file.kind == GlassAlbumFile.Kind.PHOTO) file.file else file.cover
    return produceState<Bitmap?>(null, source) { value = source?.let { runCatching { decodePicture(it) }.getOrNull() } }.value
}

/** One copied file, large, with what the glass said about it. */
@Composable
private fun AlbumFileDialog(file: GlassAlbumFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val picture = rememberPreview(file)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (file.kind == GlassAlbumFile.Kind.PHOTO) "Photo" else "Video") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small)) {
                picture?.let { PictureRow(it, "The copied file") }
                ValueRow("Taken", DateFormat.getMediumDateFormat(context).format(file.takenAtMs) + " " + DateFormat.getTimeFormat(context).format(file.takenAtMs))
                ValueRow("Size", Formatter.formatShortFileSize(context, file.size))
                if (file.width != null && file.height != null) ValueRow("Picture", "${file.width} × ${file.height}")
                ValueRow("Glass name", file.name)
                if (!file.intact) NoteRow("Not all of it arrived. Kept anyway: the glass has deleted its copy.", Theme.busy)
                if (!file.playable) NoteRow("This video could not be turned into an MP4. The glass's own file is kept.", Theme.busy)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = {
            Row {
                if (file.kind == GlassAlbumFile.Kind.VIDEO && file.playable) {
                    TextButton(onClick = { openFile(context, file, Intent.ACTION_VIEW) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Text("Play")
                    }
                }
                TextButton(onClick = { openFile(context, file, Intent.ACTION_SEND) }) { Text("Share or save") }
            }
        },
    )
}

/** Hands the copied file to another app: a player to view it, or the share sheet to send it. */
private fun openFile(context: Context, file: GlassAlbumFile, action: String) {
    val uri = sharedFileUri(context, file.file)
    val type = if (file.kind == GlassAlbumFile.Kind.PHOTO) "image/*" else "video/*"
    val intent = Intent(action).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (action == Intent.ACTION_SEND) intent.setType(type).putExtra(Intent.EXTRA_STREAM, uri) else intent.setDataAndType(uri, type)
    context.startActivity(Intent.createChooser(intent, null))
}

private fun describe(context: Context, file: GlassAlbumFile): String = buildString {
    append(if (file.kind == GlassAlbumFile.Kind.PHOTO) "Photo" else "Video")
    append(", ").append(DateFormat.getMediumDateFormat(context).format(file.takenAtMs))
    if (!file.intact) append(", not all of it arrived")
    if (!file.playable) append(", cannot be played")
}

private fun summary(result: GlassAlbumCopyResult): String = buildString {
    append("Copied ${result.files.size} of ${result.total}.")
    if (result.failed > 0) append(" ${result.failed} failed.")
    result.stop?.let { append(" Stopped: ${reason(it)}.") }
}

private fun reason(stop: GlassAlbumCopyStop): String = when (stop) {
    GlassAlbumCopyStop.WIFI_REFUSED -> "the glass would not join the network"
    GlassAlbumCopyStop.NO_ADDRESS -> "the glass got no address; check the password and that it is 2.4 GHz"
    GlassAlbumCopyStop.PHONE_WIFI_NOT_TAKEN -> "the glass did not take the phone's Wi-Fi"
    GlassAlbumCopyStop.SOCKET -> "this phone could not reach the glass; is it on the same network?"
    GlassAlbumCopyStop.LINK_LOST -> "the link dropped"
    GlassAlbumCopyStop.STORAGE -> "this phone could not save a file; is it full?"
    GlassAlbumCopyStop.CANCELLED -> "you stopped it"
}

/** The app's folder the copies go to; shared_files.xml lets other apps open them. */
private const val ALBUM_FOLDER = "Glass album"
