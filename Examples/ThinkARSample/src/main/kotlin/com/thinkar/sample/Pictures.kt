package com.thinkar.sample

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

/** A picture as large as the screens show one. */
@Composable
fun PictureRow(bitmap: Bitmap, description: String) {
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = Theme.Size.photoMaxHeight)
            .clip(RoundedCornerShape(Theme.cornerRadius)),
    )
}

/**
 * Reads a picture off the main thread, upright: ImageDecoder applies the photo's own
 * orientation, so a portrait shot does not arrive on its side. Software memory, so ThinkARKit
 * can read its pixels.
 */
suspend fun decodePicture(source: ImageDecoder.Source): Bitmap = withContext(Dispatchers.IO) {
    ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
}

suspend fun decodePicture(context: Context, uri: Uri): Bitmap =
    decodePicture(ImageDecoder.createSource(context.contentResolver, uri))

suspend fun decodePicture(file: File): Bitmap = decodePicture(ImageDecoder.createSource(file))

suspend fun decodePicture(bytes: ByteArray): Bitmap = decodePicture(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
