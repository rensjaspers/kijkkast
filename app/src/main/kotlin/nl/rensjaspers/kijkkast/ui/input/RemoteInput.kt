package nl.rensjaspers.kijkkast.ui.input

import android.view.KeyEvent

class RemoteInput(private val onPress: (RemotePress) -> Unit) {
    private var isHoldHandled = false
    private var isOkDown = false
    private var lastRepeatAt = 0L

    fun handle(event: KeyEvent): Boolean {
        if (event.keyCode in OK_KEYS) {
            handleOk(event)
            return true
        }
        val key = findKey(event.keyCode) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && isDue(event, key)) {
            onPress(RemotePress(key, measureHold(event), event.keyCode - KeyEvent.KEYCODE_0))
        }
        return true
    }

    private fun handleOk(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_DOWN) {
            handleOkDown(event)
            return
        }
        if (isOkDown && !isHoldHandled && !event.isCanceled) {
            onPress(RemotePress(RemoteKey.OK))
        }
        isOkDown = false
    }

    private fun handleOkDown(event: KeyEvent) {
        if (event.repeatCount == 0) {
            isOkDown = true
            isHoldHandled = false
        }
        val isHeld = event.isLongPress || measureHold(event) >= HOLD_MS
        if (isOkDown && isHeld && !isHoldHandled) {
            isHoldHandled = true
            onPress(RemotePress(RemoteKey.HOLD_OK))
        }
    }

    private fun isDue(event: KeyEvent, key: RemoteKey): Boolean {
        if (event.repeatCount > 0 && (key !in REPEATING_KEYS || event.eventTime - lastRepeatAt < findInterval(event))) {
            return false
        }
        lastRepeatAt = event.eventTime
        return true
    }

    private fun findInterval(event: KeyEvent): Long {
        if (measureHold(event) < FAST_AFTER_MS) {
            return SLOW_INTERVAL_MS
        }
        return FAST_INTERVAL_MS
    }

    private fun measureHold(event: KeyEvent): Long {
        if (event.repeatCount == 0) {
            return 0
        }
        return event.eventTime - event.downTime
    }

    private fun findKey(keyCode: Int): RemoteKey? {
        if (keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) {
            return RemoteKey.DIGIT
        }
        return KEYS[keyCode]
    }

    private companion object {
        const val HOLD_MS = 600L
        const val FAST_AFTER_MS = 1_500L
        const val SLOW_INTERVAL_MS = 120L
        const val FAST_INTERVAL_MS = 45L
        val OK_KEYS = setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A)
        val REPEATING_KEYS = setOf(RemoteKey.UP, RemoteKey.DOWN, RemoteKey.LEFT, RemoteKey.RIGHT, RemoteKey.REWIND, RemoteKey.FORWARD)
        val KEYS = mapOf(
            KeyEvent.KEYCODE_DPAD_UP to RemoteKey.UP,
            KeyEvent.KEYCODE_DPAD_DOWN to RemoteKey.DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT to RemoteKey.LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT to RemoteKey.RIGHT,
            KeyEvent.KEYCODE_MENU to RemoteKey.HOLD_OK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to RemoteKey.PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY to RemoteKey.PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PAUSE to RemoteKey.PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_NEXT to RemoteKey.NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS to RemoteKey.PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND to RemoteKey.REWIND,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD to RemoteKey.FORWARD,
            KeyEvent.KEYCODE_CHANNEL_UP to RemoteKey.CHANNEL_UP,
            KeyEvent.KEYCODE_CHANNEL_DOWN to RemoteKey.CHANNEL_DOWN,
        )
    }
}
