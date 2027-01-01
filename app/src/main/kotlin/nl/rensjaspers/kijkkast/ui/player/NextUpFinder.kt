package nl.rensjaspers.kijkkast.ui.player

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.domain.RepeatMode

class NextUpFinder {
    private var askedQueue: PlaybackQueue? = null
    private var askedAutoplay = false
    private var found: MediaItem? = null

    fun find(queue: PlaybackQueue, isAutoplayOn: Boolean): MediaItem? {
        if (queue !== askedQueue || isAutoplayOn != askedAutoplay) {
            askedQueue = queue
            askedAutoplay = isAutoplayOn
            found = findNext(queue, isAutoplayOn)
        }
        return found
    }

    private fun findNext(queue: PlaybackQueue, isAutoplayOn: Boolean): MediaItem? {
        if (queue.repeat == RepeatMode.ONE) {
            return null
        }
        return queue.continueAfterEnd(isAutoplayOn)?.current
    }
}
