package com.thinkar.sample

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassPhotoTranslationEvent
import com.thinkar.kit.GlassTranslatedLine

/**
 * Photo translation: the wearer opens the glass's Photo Translation window and takes a photo; the
 * app answers it with lines the glass shows. This sample has no translator, so it answers every
 * photo with one placeholder line, to show the round trip.
 */
@Composable
fun PhotoTranslationScreen(onBack: () -> Unit) {
    val translation = GlassClient.shared.photoTranslation
    val call = rememberCallStatus()
    // Null until the glass says: the events replay nothing, so a window opened before this screen
    // is not known yet.
    var isWindowOpen by remember { mutableStateOf<Boolean?>(null) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }

    // Follows the window while the screen is open, and answers each photo.
    LaunchedEffect(translation) {
        translation.events.collect { event ->
            when (event) {
                GlassPhotoTranslationEvent.WindowOpened -> isWindowOpen = true
                GlassPhotoTranslationEvent.WindowClosed -> isWindowOpen = false
                is GlassPhotoTranslationEvent.PhotoReceived -> call.run {
                    photo = decodePicture(event.photo.jpeg)
                    // Send the photo to your own server here, and send back the lines it reads
                    // and translates. This placeholder stands in.
                    val lines = listOf(GlassTranslatedLine("Sample text", "Translated by your server"))
                    translation.send(lines, event.photo.shotId)
                }
            }
        }
    }

    FormScreen("Photo translation", onBack) {
        Section(footer = "Open Photo Translation on the glass and take a photo. The glass shows the answer below it.") {
            ValueRow(
                "Window",
                when (isWindowOpen) {
                    true -> "Open"
                    false -> "Closed"
                    null -> "Not known yet"
                },
            )
        }
        photo?.let { Section("Last photo") { PictureRow(it, "The last photo to translate") } }
        CallErrorRow(call)
    }
}
