package com.thinkar.sample

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Duration.Companion.milliseconds

/** Every spacing, size and colour the sample sets, in one place. The rest is Material 3's own styling. */
object Theme {
    object Spacing {
        val small = 4.dp
        val medium = 8.dp
        val large = 16.dp
    }

    object Size {
        val meterHeight = 12.dp
        val photoMaxHeight = 320.dp
        val scriptMinHeight = 140.dp

        /** The glass camera's picture shape. */
        const val VIDEO_ASPECT = 16f / 9f

        /** The smallest side of a copied photo or video in the album grid. */
        val albumTile = 96.dp
    }

    object Count {
        /** The wearer's gestures the controls screen lists. */
        const val GESTURES_KEPT = 20
    }

    object Timing {
        /** Between words when the AI screen demo types a reply out. */
        val typingStep = 250.milliseconds
    }

    /** Log lines: small and fixed-width, so columns line up. */
    val logFont = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    val cornerRadius = 6.dp
    val error = Color(0xFFD32F2F)
    val good = Color(0xFF2E7D32)
    val busy = Color(0xFFEF6C00)
}

/** Material 3 with the phone's own colours where Android has them (12 and newer). */
@Composable
fun SampleTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}
