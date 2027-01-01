package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress

data class PinPrompt(
    val title: String,
    val expected: String?,
    val entered: String = "",
    val digit: Int = 1,
    val isWrong: Boolean = false,
    val acceptPin: (String) -> Unit,
) {
    val isComplete: Boolean get() = entered.length == LENGTH
    val isAccepted: Boolean get() = isComplete && (expected == null || expected == entered)

    fun handle(press: RemotePress): PinPrompt = when (press.key) {
        RemoteKey.LEFT -> copy(digit = (digit - 1).mod(DIGITS))
        RemoteKey.RIGHT -> copy(digit = (digit + 1).mod(DIGITS))
        RemoteKey.OK -> enter(digit)
        RemoteKey.DIGIT -> enter(press.digit)
        else -> this
    }

    private fun enter(value: Int): PinPrompt {
        val next = copy(entered = entered + value, isWrong = false)
        if (next.isComplete && !next.isAccepted) {
            return copy(entered = "", isWrong = true)
        }
        return next
    }

    companion object {
        const val LENGTH = 4
        const val DIGITS = 10
    }
}
