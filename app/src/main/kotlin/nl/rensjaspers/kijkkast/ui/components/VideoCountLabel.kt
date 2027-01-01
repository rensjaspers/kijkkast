package nl.rensjaspers.kijkkast.ui.components

object VideoCountLabel {
    fun describe(count: Int): String {
        if (count == 1) {
            return "1 video"
        }
        return "$count video's"
    }
}
