package nl.rensjaspers.kijkkast.ui.input

enum class RemoteKey {
    UP, DOWN, LEFT, RIGHT, OK, HOLD_OK, BACK, PLAY_PAUSE, NEXT, PREVIOUS, REWIND, FORWARD, CHANNEL_UP, CHANNEL_DOWN, DIGIT,
}

data class RemotePress(val key: RemoteKey, val heldMs: Long = 0, val digit: Int = 0) {
    val isRepeat: Boolean get() = heldMs > 0
}
