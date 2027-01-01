package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinPromptTest {
    @Test
    fun `accepts only the expected pin`() {
        assertTrue(enter(PinPrompt("Pin", "1234") {}, 1, 2, 3, 4).isAccepted)
    }

    @Test
    fun `a wrong pin starts over and says so`() {
        val prompt = enter(PinPrompt("Pin", "1234") {}, 1, 2, 3, 5)
        assertFalse(prompt.isAccepted)
        assertTrue(prompt.isWrong)
        assertEquals("", prompt.entered)
    }

    @Test
    fun `any four digits become a new pin`() {
        assertEquals("0907", enter(PinPrompt("Nieuw", null) {}, 0, 9, 0, 7).entered)
    }

    private fun enter(start: PinPrompt, vararg digits: Int) = digits.fold(start) { prompt, digit ->
        prompt.handle(RemotePress(RemoteKey.DIGIT, digit = digit))
    }
}
