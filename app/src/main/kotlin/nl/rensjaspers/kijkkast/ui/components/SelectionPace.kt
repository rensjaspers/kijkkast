package nl.rensjaspers.kijkkast.ui.components

import android.os.SystemClock

class SelectionPace {
    private var lastChangeAt: Long? = null

    fun isRapid(now: Long = SystemClock.uptimeMillis()): Boolean {
        val previous = lastChangeAt
        lastChangeAt = now
        return previous != null && now - previous < RAPID_MS
    }

    private companion object {
        const val RAPID_MS = 250L
    }
}
