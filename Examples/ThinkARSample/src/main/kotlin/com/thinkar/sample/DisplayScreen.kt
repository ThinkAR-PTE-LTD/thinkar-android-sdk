package com.thinkar.sample

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassProductLine
import kotlinx.coroutines.launch

/**
 * Show a photo from the phone on the glass display. A V1 goes back to its menu with a button; an
 * Ultra keeps the picture until the wearer double-taps, and the next one waits until the app is
 * told it closed. ThinkARKit says whether a picture may still show, so this screen reads it
 * rather than keeping its own flag.
 */
@Composable
fun DisplayScreen(onBack: () -> Unit) {
    val display = GlassClient.shared.display
    val productLine = glassState().glass?.productLine
    val context = LocalContext.current
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    // An Ultra picture may still show (ThinkARKit's answer), so the next one waits.
    var waitingForClose by remember { mutableStateOf(false) }
    // The wearer closed the last picture, so the next one shows.
    var ready by remember { mutableStateOf(false) }
    // The SDK says how this glass's picture goes away.
    val closesByWearer = display.closesByWearer
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.send(call) { photo = decodePicture(context, uri) }
    }

    LaunchedEffect(closesByWearer) { if (closesByWearer) waitingForClose = display.pictureMayShow() }

    FormScreen("Picture on glass", onBack) {
        Section {
            ActionRow(if (photo == null) "Choose a photo" else "Choose another photo") {
                pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        photo?.let { picked ->
            Section(
                footer = if (productLine == GlassProductLine.V2) {
                    "ThinkARKit shrinks the photo to fit 640 x 480 in 256 greys. The glass shows it at half brightness, black as see-through. A big photo takes a while."
                } else {
                    "ThinkARKit fits the photo to the display in 16 greys. Black shows as see-through, and a detailed photo takes a few seconds."
                },
            ) {
                PictureRow(picked, "The chosen photo")
                ActionRow(
                    if (call.isRunning) "Sending to the glass…" else "Show on glass",
                    enabled = !call.isRunning && !waitingForClose,
                ) {
                    ready = false
                    scope.send(call) {
                        try {
                            display.show(picked)
                        } finally {
                            // Also after a failure: an unconfirmed picture may still show.
                            if (closesByWearer) waitingForClose = display.pictureMayShow()
                        }
                    }
                }
            }
        }
        if (closesByWearer) {
            if (waitingForClose) {
                Section(
                    "A photo may still be on the glass",
                    footer = "It stays until the wearer double-taps the touch bar. The glass doesn't tell the phone when that happens, so tap above once they have; a photo sent before then would garble the display.",
                ) {
                    ActionRow("The wearer closed it") {
                        scope.launch {
                            display.markClosed()
                            waitingForClose = display.pictureMayShow()
                            ready = !waitingForClose
                        }
                    }
                }
            } else if (ready) {
                Section { NoteRow("Ready: the next photo will show.") }
            }
        } else {
            Section { ActionRow("Back to menu", enabled = !call.isRunning) { scope.send(call) { display.close() } } }
        }
        CallErrorRow(call)
    }
}
