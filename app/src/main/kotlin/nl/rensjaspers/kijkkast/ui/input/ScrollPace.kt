package nl.rensjaspers.kijkkast.ui.input

class ScrollPace {
    fun findStep(press: RemotePress): Int = when {
        press.heldMs < LONG_LIST_AFTER_MS -> 1
        press.heldMs < HUGE_LIST_AFTER_MS -> 2
        else -> 4
    }

    private companion object {
        const val LONG_LIST_AFTER_MS = 4_000L
        const val HUGE_LIST_AFTER_MS = 7_000L
    }
}
