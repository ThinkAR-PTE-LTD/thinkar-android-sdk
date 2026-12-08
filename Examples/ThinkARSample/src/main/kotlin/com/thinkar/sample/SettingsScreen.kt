package com.thinkar.sample

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.GlassCapability
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassEyes
import com.thinkar.kit.GlassScreenLighten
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
            SoundSection(settings, has, send)
            NotificationSection(settings, has, send)
            PowerSection(settings, has, send)
            if (GlassCapability.RENAME in has) {
                Section("Name") {
                    TextRow(glass.name, newName, { newName = it })
                    ActionRow("Rename glasses", enabled = newName.isNotBlank()) { send(GlassSetting.Name(newName.trim())) }
                }
            }
        }
        CallErrorRow(call)
    }
}

@Composable
private fun DisplaySection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    Section(
        "Display",
        footer = "On an Ultra the glass shows the new level while it is on its AI screen, whether you opened it from this app (AI Screen, Open) or on the glass. On any other screen the level changes and nothing is shown.",
    ) {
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
        if (GlassCapability.SCREEN_LIGHTEN in has) {
            ChoiceRow(
                "Light up on wake",
                listOf(GlassScreenLighten.OFF to "Off", GlassScreenLighten.LOW to "Low", GlassScreenLighten.HIGH to "High"),
                settings.screenLighten,
            ) { send(GlassSetting.ScreenLighten(it)) }
        }
        if (GlassCapability.SCREEN_OFF_TIMEOUT in has) {
            val current = settings.screenOffTimeoutSeconds
            ChoiceRow("Screen off after", ScreenTimeout.choices(current).map { it to ScreenTimeout.label(it) }, current) {
                send(GlassSetting.ScreenOffTimeout(it))
            }
        }
        if (GlassCapability.SCREEN_ON in has) {
            SwitchRow("Screen on", settings.isScreenOn) { send(GlassSetting.ScreenOn(it)) }
        }
    }
}

@Composable
private fun SoundSection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    Section("Sound") {
        LevelSlider("Volume", settings.volume) { send(GlassSetting.Volume(it)) }
        val touchSounds = settings.touchSounds
        if (GlassCapability.TOUCH_SOUNDS in has && touchSounds != null) {
            SwitchRow("Touch sounds", touchSounds) { send(GlassSetting.TouchSounds(it)) }
            settings.touchSoundsVolumeLevel?.let { level ->
                StepperRow("Touch sound level $level", level, 0..GlassSettings.TOUCH_SOUNDS_MAX_LEVEL, enabled = touchSounds) {
                    send(GlassSetting.TouchSoundsVolume(it))
                }
            }
        }
    }
}

@Composable
private fun NotificationSection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    val shown = listOf(GlassCapability.DO_NOT_DISTURB, GlassCapability.INCOMING_CALL_RELAY, GlassCapability.NOTIFICATION_RELAY)
    if (shown.none { it in has }) return
    Section("Notifications") {
        if (GlassCapability.DO_NOT_DISTURB in has) {
            SwitchRow("Do not disturb", settings.doNotDisturb) { send(GlassSetting.DoNotDisturb(it)) }
        }
        if (GlassCapability.INCOMING_CALL_RELAY in has) {
            SwitchRow("Incoming calls", settings.incomingCallRelay) { send(GlassSetting.IncomingCallRelay(it)) }
        }
        if (GlassCapability.NOTIFICATION_RELAY in has) {
            SwitchRow("Text messages", settings.smsRelay) { send(GlassSetting.SmsRelay(it)) }
            SwitchRow("App notifications", settings.appNotificationRelay) { send(GlassSetting.AppNotificationRelay(it)) }
        }
    }
}

/** One on/off setting, named by the capability that shows it. */
private class PowerSwitch(val capability: GlassCapability, val title: String, val isOn: Boolean, val change: (Boolean) -> GlassSetting)

@Composable
private fun PowerSection(settings: GlassSettings, has: Set<GlassCapability>, send: (GlassSetting) -> Unit) {
    val switches = listOf(
        PowerSwitch(GlassCapability.SMART_POWER_SAVING, "Smart power saving", settings.smartPowerSaving) { GlassSetting.SmartPowerSaving(it) },
        PowerSwitch(GlassCapability.LOW_BATTERY_MODE, "Low battery mode", settings.lowBatteryMode) { GlassSetting.LowBatteryMode(it) },
        PowerSwitch(GlassCapability.RAISE_TO_WAKE, "Raise to wake", settings.raiseToWake) { GlassSetting.RaiseToWake(it) },
        PowerSwitch(GlassCapability.HEAD_DOWN_SLEEP, "Sleep when looking down", settings.headDownSleep) { GlassSetting.HeadDownSleep(it) },
        PowerSwitch(GlassCapability.BRIGHTEN_ON_WEAR, "Brighten when worn", settings.brightenOnWear) { GlassSetting.BrightenOnWear(it) },
        PowerSwitch(GlassCapability.SMART_PLAY, "Pause audio when taken off", settings.smartPlay) { GlassSetting.SmartPlay(it) },
    ).filter { it.capability in has }
    if (switches.isEmpty()) return
    Section("Power and wear") {
        switches.forEach { row -> SwitchRow(row.title, row.isOn) { send(row.change(it)) } }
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
