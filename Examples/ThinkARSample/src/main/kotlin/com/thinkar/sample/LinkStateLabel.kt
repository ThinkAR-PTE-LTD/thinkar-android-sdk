package com.thinkar.sample

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thinkar.kit.GlassLinkState
import com.thinkar.kit.GlassState

/** The link state as the wearer reads it. ThinkARKit decides the state; the app only names it. */
@Composable
fun LinkStateLabel(state: GlassState) {
    val title = when (state.link) {
        GlassLinkState.IDLE -> "Not connected"
        GlassLinkState.CONNECTING -> "Connecting…"
        GlassLinkState.LINKED -> "Connected"
        GlassLinkState.RETRYING -> state.nextRetryInSeconds?.let { "Reconnecting in ${it.toInt()} s" } ?: "Reconnecting…"
        GlassLinkState.NEEDS_ATTENTION -> "Still reconnecting"
    }
    val (icon, colour) = when (state.link) {
        GlassLinkState.LINKED -> Icons.Default.CheckCircle to Theme.good
        GlassLinkState.IDLE -> Icons.Outlined.Info to MaterialTheme.colorScheme.onSurfaceVariant
        else -> Icons.Default.Refresh to Theme.busy
    }
    Row(Modifier.padding(vertical = Theme.Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colour)
        Text(title, color = colour, modifier = Modifier.padding(start = Theme.Spacing.medium))
    }
}
