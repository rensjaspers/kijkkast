package nl.rensjaspers.kijkkast.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class DateConverterTest {
    private val converter = DateConverter()

    @Test
    fun `a date that could not be read counts as absent`() {
        listOf(null, LocalDateTime.MIN, LocalDateTime.MAX).forEach { assertEquals(0L, converter.convertToMillis(it)) }
        assertEquals(1_000L, converter.convertToMillis(LocalDateTime.of(1970, 1, 1, 0, 0, 1)))
    }
}
