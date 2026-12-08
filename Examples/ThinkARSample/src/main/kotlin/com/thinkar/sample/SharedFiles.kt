package com.thinkar.sample

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * A link another app can read [file] through, from the file provider in AndroidManifest.xml
 * (authority `${applicationId}.files`; the folders it may share are in res/xml/shared_files.xml).
 */
fun sharedFileUri(context: Context, file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
