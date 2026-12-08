package com.thinkar.sample

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.thinkar.kit.ThinkARLogLevel
import java.io.File
import java.time.format.DateTimeFormatter

/** What ThinkARKit logged this run, newest first, to read on the phone or share as a text file. */
@Composable
fun LogScreen(book: LogBook, onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Log") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = book::clear, enabled = book.lines.isNotEmpty()) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear")
                    }
                    IconButton(onClick = { share(context, book.text) }, enabled = book.lines.isNotEmpty()) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                },
            )
        },
    ) { padding ->
        if (book.lines.isEmpty()) {
            Column(Modifier.padding(padding).padding(Theme.Spacing.large)) {
                Text("No log lines yet", style = MaterialTheme.typography.titleMedium)
                Text("Connect a glass or use a feature; ThinkARKit's lines show here.")
            }
        }
        SelectionContainer {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Theme.Spacing.large,
                    end = Theme.Spacing.large,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                ),
            ) {
                items(book.lines.asReversed(), key = { it.id }) { line ->
                    LogLineRow(line)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun LogLineRow(line: LogLine) {
    Column(Modifier.padding(vertical = Theme.Spacing.small), verticalArrangement = Arrangement.spacedBy(Theme.Spacing.small)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Theme.Spacing.medium)) {
            Text(
                line.level.name,
                style = Theme.logFont,
                fontWeight = FontWeight.SemiBold,
                color = when (line.level) {
                    ThinkARLogLevel.ERROR -> Theme.error
                    ThinkARLogLevel.WARNING -> Theme.busy
                    ThinkARLogLevel.DEBUG -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(line.time.format(SECONDS), style = Theme.logFont, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(line.message, style = Theme.logFont)
    }
}

/** The log as a `.txt` file for the share sheet. */
private fun share(context: android.content.Context, text: String) {
    val folder = File(context.cacheDir, "log").apply { mkdirs() }
    val file = File(folder, "thinkar-log-${System.currentTimeMillis() / 1000}.txt").apply { writeText(text) }
    val uri = sharedFileUri(context, file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "ThinkAR log"))
}

private val SECONDS: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
