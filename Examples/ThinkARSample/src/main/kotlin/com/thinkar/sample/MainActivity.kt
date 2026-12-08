package com.thinkar.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.thinkar.kit.GlassClient

/** Every screen, by its route. */
enum class Screen(val title: String) {
    Settings("Settings"),
    Teleprompter("Teleprompter"),
    Microphone("Microphone"),
    AiScreen("AI screen"),
    GlassControls("Glass controls"),
    Canvas("Canvas"),
    Display("Picture on glass"),
    Photo("Photo"),
    LiveStream("Live stream"),
    Album("Album"),
    ScreenCapture("Screen capture"),
    Firmware("Firmware update"),
    Log("Log"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SampleApp
        setContent {
            SampleTheme { SampleNavigation(app) }
        }
    }
}

/** The glass screen while there is a glass, the connect screen otherwise, and each feature. */
@Composable
private fun SampleNavigation(app: SampleApp) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(navController = nav, startDestination = ROOT) {
        composable(ROOT) { Root(nav) }
        composable(Screen.Log.name) { LogScreen(app.log, back) }
        composable(Screen.Settings.name) { SettingsScreen(back) }
        composable(Screen.Teleprompter.name) { TeleprompterScreen(back) }
        composable(Screen.Microphone.name) { MicrophoneScreen(back) }
        composable(Screen.AiScreen.name) { AiScreenScreen(back) }
        composable(Screen.GlassControls.name) { GlassControlsScreen(back) }
        composable(Screen.Canvas.name) { CanvasScreen(back) }
        composable(Screen.Display.name) { DisplayScreen(back) }
        composable(Screen.Photo.name) { PhotoScreen(back) }
        composable(Screen.LiveStream.name) { LiveStreamScreen(back) }
        composable(Screen.Album.name) { AlbumScreen(back) }
        composable(Screen.ScreenCapture.name) { ScreenCaptureScreen(back) }
        composable(Screen.Firmware.name) { FirmwareScreen(app.firmware, back) }
    }
}

@Composable
private fun Root(nav: NavHostController) {
    val state by GlassClient.shared.state.collectAsStateWithLifecycle()
    val open: (Screen) -> Unit = { nav.navigate(it.name) }
    val connected = state.glass
    if (connected != null) GlassScreen(connected, state, open) else ConnectScreen(state, open)
}

private const val ROOT = "root"
