package com.thinkar.sample

import android.app.Application
import com.thinkar.kit.ThinkAR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import com.thinkar.kit.ThinkAROptions

/**
 * Configures ThinkARKit once per process, before the first use of `GlassClient.shared`: an
 * activity is made again on every rotation. No ownership check: the SDK then never silently
 * re-pairs a glass that lost its pairing (it fails closed). A real app answers from its own
 * backend.
 */
class SampleApp : Application() {
    /**
     * Where the screens' button calls run: for the life of the app, as the iOS sample's
     * `Task { }` does. A call is not cancelled when its screen goes. A connect, for one, swaps
     * the connect screen for the glass screen while it is still running.
     */
    val calls: CoroutineScope = MainScope()

    /** ThinkARKit's log lines for this run, to read and share on the phone. */
    val log = LogBook()

    /** One firmware update for the whole app, so leaving the screen keeps it. */
    val firmware = FirmwareUpdater(calls)

    override fun onCreate() {
        super.onCreate()
        ThinkAR.configure(this, ThinkAROptions(logger = log.logger()))
    }
}
