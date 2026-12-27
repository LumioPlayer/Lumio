package org.lumio.core.logging

import android.os.Build
import android.util.Log
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface LumioLogger {
    fun v(tag: String, message: String, throwable: Throwable? = null)
    fun d(tag: String, message: String, throwable: Throwable? = null)
    fun i(tag: String, message: String, throwable: Throwable? = null)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

enum class LogLevel(val letter: String) {
    VERBOSE("V"),
    DEBUG("D"),
    INFO("I"),
    WARN("W"),
    ERROR("E"),
}

data class LogEntry(
    val timestampMs: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val throwableStackTrace: String? = null,
)

class DiagnosticLogBuffer(
    val capacity: Int = 2000,
    private val deviceInfoProvider: () -> Map<String, String> = { defaultDeviceInfo() },
) {
    private val buffer = arrayOfNulls<LogEntry>(capacity)
    private var head = 0
    private var size = 0
    private val lock = Any()

    fun append(level: LogLevel, tag: String, message: String, throwable: Throwable? = null) {
        val stackTrace = throwable?.let { t ->
            val sw = StringWriter()
            t.printStackTrace(PrintWriter(sw))
            sw.toString()
        }
        val entry = LogEntry(
            timestampMs = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message,
            throwableStackTrace = stackTrace,
        )
        synchronized(lock) {
            val insertIndex = (head + size) % capacity
            if (size < capacity) {
                buffer[insertIndex] = entry
                size++
            } else {
                buffer[head] = entry
                head = (head + 1) % capacity
            }
        }
    }

    fun getEntries(): List<LogEntry> {
        synchronized(lock) {
            val result = ArrayList<LogEntry>(size)
            for (i in 0 until size) {
                val index = (head + i) % capacity
                buffer[index]?.let { result.add(it) }
            }
            return result
        }
    }

    fun clear() {
        synchronized(lock) {
            for (i in 0 until capacity) {
                buffer[i] = null
            }
            head = 0
            size = 0
        }
    }

    fun dumpLogs(): String {
        val entries = getEntries()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        val sb = StringBuilder()

        val info = deviceInfoProvider()
        sb.appendLine("=== LUMIO DIAGNOSTIC LOG DUMP ===")
        sb.appendLine("Timestamp: ${dateFormat.format(Date())}")
        sb.appendLine("Manufacturer: ${info["MANUFACTURER"]}")
        sb.appendLine("Model: ${info["MODEL"]}")
        sb.appendLine("Device: ${info["DEVICE"]}")
        sb.appendLine("Android Release: ${info["RELEASE"]}")
        sb.appendLine("SDK_INT: ${info["SDK_INT"]}")
        sb.appendLine("Hardware: ${info["HARDWARE"]}")
        sb.appendLine("Board: ${info["BOARD"]}")
        sb.appendLine("Entries count: ${entries.size}")
        sb.appendLine("=================================")

        for (entry in entries) {
            sb.append(dateFormat.format(Date(entry.timestampMs)))
            sb.append(" [")
            sb.append(entry.level.letter)
            sb.append("/")
            sb.append(entry.tag)
            sb.append("] ")
            sb.append(entry.message)
            sb.append("\n")
            if (entry.throwableStackTrace != null) {
                sb.append(entry.throwableStackTrace)
                if (!entry.throwableStackTrace.endsWith("\n")) {
                    sb.append("\n")
                }
            }
        }
        return sb.toString()
    }

    companion object {
        fun defaultDeviceInfo(): Map<String, String> {
            return try {
                mapOf(
                    "MANUFACTURER" to Build.MANUFACTURER.orEmpty(),
                    "MODEL" to Build.MODEL.orEmpty(),
                    "DEVICE" to Build.DEVICE.orEmpty(),
                    "RELEASE" to Build.VERSION.RELEASE.orEmpty(),
                    "SDK_INT" to Build.VERSION.SDK_INT.toString(),
                    "HARDWARE" to Build.HARDWARE.orEmpty(),
                    "BOARD" to Build.BOARD.orEmpty(),
                )
            } catch (_: Throwable) {
                mapOf(
                    "MANUFACTURER" to "Unknown",
                    "MODEL" to "Unknown",
                    "DEVICE" to "Unknown",
                    "RELEASE" to "Unknown",
                    "SDK_INT" to "0",
                    "HARDWARE" to "Unknown",
                    "BOARD" to "Unknown",
                )
            }
        }
    }
}

object LumioLog : LumioLogger {
    private var isDebug: Boolean = true
    private val buffer = DiagnosticLogBuffer()

    fun setDebug(debug: Boolean) {
        isDebug = debug
    }

    override fun v(tag: String, message: String, throwable: Throwable?) {
        buffer.append(LogLevel.VERBOSE, tag, message, throwable)
        if (isDebug) {
            try { Log.v(tag, message, throwable) } catch (_: Throwable) {}
        }
    }

    override fun d(tag: String, message: String, throwable: Throwable?) {
        buffer.append(LogLevel.DEBUG, tag, message, throwable)
        if (isDebug) {
            try { Log.d(tag, message, throwable) } catch (_: Throwable) {}
        }
    }

    override fun i(tag: String, message: String, throwable: Throwable?) {
        buffer.append(LogLevel.INFO, tag, message, throwable)
        try { Log.i(tag, message, throwable) } catch (_: Throwable) {}
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        buffer.append(LogLevel.WARN, tag, message, throwable)
        try { Log.w(tag, message, throwable) } catch (_: Throwable) {}
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        buffer.append(LogLevel.ERROR, tag, message, throwable)
        try { Log.e(tag, message, throwable) } catch (_: Throwable) {}
    }

    fun dumpLogs(): String = buffer.dumpLogs()

    fun clearLogs() = buffer.clear()
}
