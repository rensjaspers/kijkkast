package nl.rensjaspers.kijkkast.data

import java.time.LocalDateTime
import java.time.ZoneOffset

class DateConverter {
    fun convertToMillis(date: LocalDateTime?): Long {
        if (date == null || date.year !in READABLE_YEARS) {
            return 0
        }
        return date.toInstant(ZoneOffset.UTC).toEpochMilli()
    }

    private companion object {
        val READABLE_YEARS = 1..9999
    }
}
