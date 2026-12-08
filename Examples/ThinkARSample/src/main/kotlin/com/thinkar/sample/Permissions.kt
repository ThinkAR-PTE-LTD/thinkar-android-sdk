package com.thinkar.sample

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * What the Bluetooth link needs asked at run time (GUIDE.md in this repository): scan and
 * connect on Android 12 and newer, location before that. The notification permission rides
 * along on 13 and newer, so ThinkARKit's "connected" notification shows.
 */
val bluetoothPermissions: List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_SCAN)
        add(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}

/**
 * Asks for [permissions] when needed, then runs the action given to the returned function.
 * The action gets whether every permission in [required] was granted. ThinkARKit checks the
 * permissions itself; asking for them is the app's job.
 */
@Composable
fun rememberPermissionGate(permissions: List<String>, required: List<String> = permissions): ((Boolean) -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        val granted = required.all { answers[it] == true || isGranted(context, it) }
        pending?.invoke(granted)
        pending = null
    }
    return { action ->
        if (permissions.all { isGranted(context, it) }) {
            action(true)
        } else {
            pending = action
            launcher.launch(permissions.toTypedArray())
        }
    }
}

private fun isGranted(context: android.content.Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
