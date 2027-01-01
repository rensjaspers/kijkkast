package nl.rensjaspers.kijkkast.ui.search

import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterPadTest {
    @Test
    fun `types the selected letter in every column`() {
        val pad = press(LetterPad(), RemoteKey.RIGHT, RemoteKey.RIGHT, RemoteKey.RIGHT, RemoteKey.RIGHT, RemoteKey.RIGHT, RemoteKey.OK)
        assertEquals("f", pad.text)
        assertTrue(pad.isAtRightEdge)
    }

    @Test
    fun `reaches the erase key below the letters`() {
        val bottomLetter = LetterPad(text = "kat", row = LetterPad.ROWS.lastIndex, column = 3)
        assertEquals("ka", press(bottomLetter, RemoteKey.DOWN, RemoteKey.OK).text)
    }

    @Test
    fun `digits on the remote are typed directly`() {
        assertEquals("7", LetterPad().handle(RemotePress(RemoteKey.DIGIT, digit = 7)).text)
    }

    @Test
    fun `the save key does not change the name`() {
        val pad = LetterPad(text = "kat", row = LetterPad.ROWS.size, column = 2, actions = LetterPad.NAME_ACTIONS)
        assertEquals(PadAction.SAVE, pad.action)
        assertEquals("kat", press(pad, RemoteKey.OK).text)
    }

    private fun press(start: LetterPad, vararg keys: RemoteKey) = keys.fold(start) { pad, key -> pad.handle(RemotePress(key)) }
}
