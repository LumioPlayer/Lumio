package org.lumio.core.common.util

import java.util.Locale
import java.util.concurrent.TimeUnit

object TimeFormatter {
    fun formatDuration(durationMs: Long): String {
        if (durationMs < 0) return "00:00"
        val hours = TimeUnit.MILLISECONDS.toHours(durationMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(durationMs) % 60

        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun formatRemainingTime(durationMs: Long, positionMs: Long): String {
        val remaining = (durationMs - positionMs).coerceAtLeast(0L)
        val hours = TimeUnit.MILLISECONDS.toHours(remaining)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remaining) % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m remaining"
            minutes > 0 -> "${minutes}m remaining"
            else -> "< 1m remaining"
        }
    }
}
