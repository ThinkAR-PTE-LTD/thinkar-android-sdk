package com.thinkar.sample

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import com.thinkar.kit.ThinkARLogLevel
import com.thinkar.kit.ThinkARLogcatLogger
import com.thinkar.kit.ThinkARLogger
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicLong

/** One line ThinkARKit logged. */
data class LogLine(val id: Long, val time: LocalTime, val level: ThinkARLogLevel, val message: String) {
    val text: String get() = "${time.format(TIME)} [${level.name.lowercase()}] $message"

    private companion object {
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
    }
}

/**
 * The SDK's log lines, kept in memory so a tester can read and share them from the phone, with
 * no Android Studio. Newest last; the oldest go once there are [LIMIT] lines.
 */
class LogBook {
    val lines = mutableStateListOf<LogLine>()
    private val main = Handler(Looper.getMainLooper())
    private val nextId = AtomicLong()

    fun clear() = lines.clear()

    /** Every line as text, for sharing. */
    val text: String get() = lines.joinToString("\n") { it.text }

    /**
     * The logger to hand to `ThinkAR.configure`. ThinkARKit calls it from any thread; each line is
     * stamped there, kept on the main thread, and also written to Logcat.
     */
    fun logger(): ThinkARLogger = object : ThinkARLogger {
        private val logcat = ThinkARLogcatLogger(includeDebug = true)
        override val minimumLevel: ThinkARLogLevel = ThinkARLogLevel.DEBUG

        override fun log(level: ThinkARLogLevel, message: String) {
            logcat.log(level, message)
            val line = LogLine(nextId.getAndIncrement(), LocalTime.now(), level, message)
            main.post {
                lines.add(line)
                if (lines.size > LIMIT) lines.removeRange(0, lines.size - LIMIT)
            }
        }
    }

    companion object {
        const val LIMIT = 5000
    }
}
