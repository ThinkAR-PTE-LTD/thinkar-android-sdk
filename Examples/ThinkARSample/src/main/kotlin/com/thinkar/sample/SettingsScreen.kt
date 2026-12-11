package com.thinkar.sample

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassEyes
import com.thinkar.kit.GlassSetting
import com.thinkar.kit.GlassSettings

/**
 * Every setting this glass has. Each control shows the glass's own value (`state.settings`),
 * sends a change with one `set` call, and is shown only when `capabilities` says the glass has
 * it. A control follows once the glass reports the new value.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val client = GlassClient.shared
    val state = glassState()
    val scope = rememberCallScope()
    val call = rememberCallStatus()
    var newName by remember { mutableStateOf("") }
    // The name the last rename gave the glass, shown once it succeeds.
    var renamedTo by remember { mutableStateOf<String?>(null) }
    val send: (GlassSetting) -> Unit = { setting -> scope.send(call) { client.set(setting) } }

    LaunchedEffect(Unit) { call.run { client.refresh() } }

    FormScreen("Settings", onBack) {
        val settings = state.settings
        val glass = state.glass
        if (settings == null || glass == null) {
            Section { NoteRow("Reading the glass…"); CircularProgressIndicator() }
        } else {
            val has = glass.capabilities
            DisplaySection(settings, has, send)
            SoundSection(settings, send)
            NotificationSection(settings, has, send)
            PowerSection(settings, has, send)
            if (GlassCapability.RENAME in has) {
                Section("Name") {
                    TextRow(glass.name, newName, { newName = it })
                    ActionRow("Rename glasses", enabled = newName.isNotBlank()) {
                        val name = newName.trim()
                        renamedTo = null
                        scope.send(call) {
                            client.set(GlassSetting.Name(name))
                            newName = ""
                            renamedTo = name
                        }
                    }
                    renamedTo?.let { NoteRow("Renamed to $it.", Theme.good) }
                }
            }
        }
        CallErrorRow(call)
    }
}

@Composable
private fun DisplaySection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    Section("Display") {
        val auto = GlassCapability.AUTO_BRIGHTNESS in has && settings.isAutoBrightness
        LevelSlider("Brightness", settings.brightness, enabled = !auto) { send(GlassSetting.Brightness(it)) }
        if (GlassCapability.AUTO_BRIGHTNESS in has) {
            SwitchRow("Automatic brightness", settings.isAutoBrightness) { send(GlassSetting.AutoBrightness(it)) }
        }
        if (GlassCapability.MONOCULAR in has) {
            ChoiceRow(
                "Show on",
                listOf(GlassEyes.BOTH to "Both eyes", GlassEyes.LEFT to "Left eye", GlassEyes.RIGHT to "Right eye"),
                settings.eyes,
            ) { send(GlassSetting.Eyes(it)) }
        }
        if (GlassCapability.SCREEN_OFF_TIMEOUT in has) {
            val current = settings.screenOffTimeoutSeconds
            ChoiceRow("Screen off after", ScreenTimeout.choices(current).map { it to ScreenTimeout.label(it) }, current) {
                send(GlassSetting.ScreenOffTimeout(it))
            }
            NoteRow("A dark screen wakes with raise to wake, a tap on the glass, or the power button. A change from the phone doesn't wake it.")
        }
    }
}

@Composable
private fun SoundSection(settings: GlassSettings, send: (GlassSetting) -> Unit) {
    Section("Sound") {
        LevelSlider("Volume", settings.volume) { send(GlassSetting.Volume(it)) }
    }
}

/**
 * The relays hear nothing until the user allows notification access, which Android asks for
 * only on its own Settings screen. So while a relay is on without it, a row sends them there.
 * Read again each time the screen comes back, since the user may have changed it there.
 */
@Composable
private fun NotificationSection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    if (GlassCapability.NOTIFICATION_RELAY !in has) return
    val client = GlassClient.shared
    var hasAccess by remember { mutableStateOf(client.hasNotificationAccess()) }
    LifecycleResumeEffect(Unit) {
        hasAccess = client.hasNotificationAccess()
        onPauseOrDispose {}
    }
    Section("Notifications") {
        SwitchRow("SMS notifications", settings.smsRelay, detail = "Mirror text messages to the glasses") {
            send(GlassSetting.SmsRelay(it))
        }
        SwitchRow("App notifications", settings.appNotificationRelay, detail = "Show app alerts from your phone on the glasses") {
            send(GlassSetting.AppNotificationRelay(it))
        }
        if ((settings.smsRelay || settings.appNotificationRelay) && !hasAccess) {
            ActionRow("Allow notification access") { client.openNotificationAccessSettings() }
        }
    }
}

/** One on/off setting, named by the capability that shows it. */
private class PowerSwitch(
    val capability: GlassCapability,
    val title: String,
    val isOn: Boolean,
    val detail: String? = null,
    val change: (Boolean) -> GlassSetting,
)

@Composable
private fun PowerSection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    val switches = listOf(
        PowerSwitch(GlassCapability.RAISE_TO_WAKE, "Raise to wake", settings.raiseToWake) { GlassSetting.RaiseToWake(it) },
        PowerSwitch(GlassCapability.HEAD_DOWN_SLEEP, "Sleep when looking down", settings.headDownSleep) { GlassSetting.HeadDownSleep(it) },
        PowerSwitch(
            GlassCapability.BRIGHTEN_ON_WEAR,
            "Screen on when worn",
            settings.brightenOnWear,
            detail = "Turns the display on when you put the glasses on, and off when you take them off. When this is off, the display stays on until the screen-off time.",
        ) { GlassSetting.BrightenOnWear(it) },
        PowerSwitch(GlassCapability.SMART_PLAY, "Pause audio when taken off", settings.smartPlay) { GlassSetting.SmartPlay(it) },
    ).filter { it.capability in has }
    if (switches.isEmpty()) return
    Section("Power and wear") {
        switches.forEach { row -> SwitchRow(row.title, row.isOn, detail = row.detail) { send(row.change(it)) } }
    }
}

/** The screen-off choices, in seconds; 0 keeps the screen on. */
object ScreenTimeout {
    private val standard = listOf(10, 30, 60, 180, 0)

    /** The standard choices, plus the glass's own value when it is another. */
    fun choices(current: Int): List<Int> = if (current in standard) standard else listOf(current) + standard

    fun label(seconds: Int): String = when {
        seconds == 0 -> "Never"
        seconds < 60 -> "$seconds seconds"
        seconds == 60 -> "1 minute"
        seconds % 60 == 0 -> "${seconds / 60} minutes"
        else -> "$seconds seconds"
    }
}
