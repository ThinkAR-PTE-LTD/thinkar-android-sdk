package com.thinkar.sample

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thinkar.kit.DiscoveredGlass
import com.thinkar.kit.GlassClient
import com.thinkar.kit.GlassState
import com.thinkar.kit.StoredGlass

/** Scan for glasses nearby and connect to one, or reconnect to a saved one. */
@Composable
fun ConnectScreen(state: GlassState, open: (Screen) -> Unit) {
    val client = GlassClient.shared
    val scope = rememberCallScope()
    var isScanning by remember { mutableStateOf(false) }
    var nearby by remember { mutableStateOf<List<DiscoveredGlass>>(emptyList()) }
    var saved by remember { mutableStateOf<List<StoredGlass>>(emptyList()) }
    // The scan, and the connect or saved-list read: separate, so a tap on a glass gets
    // through while the scan runs.
    val scan = rememberCallStatus()
    val call = rememberCallStatus()
    val askBluetooth = rememberPermissionGate(bluetoothPermissions, required = bluetoothPermissions.take(2))

    fun connect(glassId: String) {
        isScanning = false
        askBluetooth { scope.send(call) { client.connect(glassId) } }
    }

    // The scan runs while this effect does: toggling isScanning, or leaving the screen,
    // cancels it and the scan stops.
    LaunchedEffect(isScanning) {
        if (!isScanning) return@LaunchedEffect
        scan.run { client.scan().collect { nearby = it } }
        isScanning = false
    }
    LaunchedEffect(Unit) { call.run { saved = client.storedGlasses() } }

    FormScreen(
        title = "ThinkARKit Sample",
        onBack = null,
        actions = {
            IconButton(onClick = { open(Screen.Log) }) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Log") }
        },
    ) {
        Section {
            LinkStateLabel(state)
            if (!state.isBluetoothOn) NoteRow("Turn Bluetooth on to find your glasses.")
            ActionRow(if (isScanning) "Stop scanning" else "Scan for glasses") {
                if (isScanning) isScanning = false else askBluetooth { granted -> isScanning = granted }
            }
        }
        Section("Nearby") {
            if (nearby.isEmpty()) NoteRow(if (isScanning) "Looking…" else "Scan to find glasses.")
            nearby.forEach { found ->
                ActionRow("${found.name ?: found.id}   ${found.rssi} dBm", enabled = found.isConnectable && !call.isRunning) {
                    connect(found.id)
                }
            }
        }
        if (saved.isNotEmpty()) {
            Section("Saved on this phone") {
                saved.forEach { stored -> ActionRow(stored.name, enabled = !call.isRunning) { connect(stored.id) } }
            }
        }
        CallErrorRow(scan)
        CallErrorRow(call)
    }
}
