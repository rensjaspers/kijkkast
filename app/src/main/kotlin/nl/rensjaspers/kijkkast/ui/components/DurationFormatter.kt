package nl.rensjaspers.kijkkast.ui.components

import java.util.Locale

class DurationFormatter {
    fun formatClock(durationMs: Long): String {
        val seconds = durationMs / 1000
        val hours = seconds / 3600
        if (hours > 0) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", hours, seconds / 60 % 60, seconds % 60)
        }
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
    }

    fun formatLength(durationMs: Long): String {
        val minutes = (durationMs + 30_000) / 60_000
        return when {
            durationMs <= 0 -> ""
            durationMs < 60_000 -> "${durationMs / 1000} sec"
            minutes < 60 -> "$minutes min"
            minutes % 60 == 0L -> "${minutes / 60} u"
            else -> "${minutes / 60} u ${minutes % 60} min"
        }
    }
}
