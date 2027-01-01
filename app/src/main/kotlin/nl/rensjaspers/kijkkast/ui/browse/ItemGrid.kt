package nl.rensjaspers.kijkkast.ui.browse

data class ItemGrid(val itemCount: Int, val rowSize: Int) {
    private val lastRow: Int get() = (itemCount - 1) / rowSize

    fun isInFirstRow(index: Int): Boolean = index < rowSize

    fun moveRows(index: Int, rows: Int): Int {
        val row = (index / rowSize + rows).coerceIn(0, lastRow)
        if (row == index / rowSize) {
            return index
        }
        return (row * rowSize + index % rowSize).coerceAtMost(itemCount - 1)
    }
}
