package nl.rensjaspers.kijkkast.ui.search

import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress

enum class PadAction { SPACE, ERASE, CLEAR, SAVE }

data class LetterPad(val text: String = "", val row: Int = 0, val column: Int = 0, val actions: List<PadAction> = SEARCH_ACTIONS) {
    val isAtRightEdge: Boolean get() = column == lastColumn
    val isAtTop: Boolean get() = row == 0
    val isOnActions: Boolean get() = row == ROWS.size
    val action: PadAction? get() = actions.getOrNull(column).takeIf { isOnActions }
    private val lastColumn: Int get() = findLastColumn(row)

    fun handle(press: RemotePress): LetterPad = when (press.key) {
        RemoteKey.LEFT -> copy(column = (column - 1).coerceAtLeast(0))
        RemoteKey.RIGHT -> copy(column = (column + 1).coerceAtMost(lastColumn))
        RemoteKey.UP -> moveToRow(row - 1)
        RemoteKey.DOWN -> moveToRow(row + 1)
        RemoteKey.OK -> typeSelected()
        RemoteKey.DIGIT -> copy(text = text + press.digit)
        else -> this
    }

    private fun typeSelected(): LetterPad = when (action) {
        PadAction.SPACE -> copy(text = "$text ")
        PadAction.ERASE -> copy(text = text.dropLast(1))
        PadAction.CLEAR -> copy(text = "")
        PadAction.SAVE -> this
        null -> copy(text = text + ROWS[row][column])
    }

    private fun moveToRow(target: Int): LetterPad {
        val next = target.coerceIn(0, ROWS.size)
        return when {
            next == row -> this
            next == ROWS.size -> copy(row = next, column = column / KEYS_PER_ACTION)
            isOnActions -> copy(row = next, column = column * KEYS_PER_ACTION)
            else -> copy(row = next)
        }
    }

    private fun findLastColumn(row: Int): Int {
        if (row == ROWS.size) {
            return actions.lastIndex
        }
        return ROWS[row].lastIndex
    }

    companion object {
        val ROWS = listOf("abcdef", "ghijkl", "mnopqr", "stuvwx", "yz0123", "456789")
        val SEARCH_ACTIONS = listOf(PadAction.SPACE, PadAction.ERASE, PadAction.CLEAR)
        val NAME_ACTIONS = listOf(PadAction.SPACE, PadAction.ERASE, PadAction.SAVE)
        private const val KEYS_PER_ACTION = 2
    }
}
