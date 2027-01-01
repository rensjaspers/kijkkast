package nl.rensjaspers.kijkkast.domain

import kotlin.random.Random

enum class RepeatMode { OFF, ALL, ONE }

data class PlaybackQueue(
    private val original: List<MediaItem>,
    val order: List<MediaItem>,
    val position: Int,
    val isShuffled: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    private val shuffleSeed: Int = 0,
) {
    val current: MediaItem get() = order[position]
    val hasPrevious: Boolean get() = position > 0

    fun toggleShuffle(random: Random): PlaybackQueue {
        if (isShuffled) {
            return copy(order = original, position = original.indexOf(current), isShuffled = false)
        }
        val shuffled = listOf(current) + (original - current).shuffled(random)
        return copy(order = shuffled, position = 0, isShuffled = true, shuffleSeed = random.nextInt())
    }

    fun cycleRepeat(): PlaybackQueue = copy(repeat = RepeatMode.entries[(repeat.ordinal + 1) % RepeatMode.entries.size])

    fun moveToNext(): PlaybackQueue? = when {
        position < order.lastIndex -> copy(position = position + 1)
        repeat == RepeatMode.ALL -> restart()
        else -> null
    }

    fun moveToPrevious(): PlaybackQueue? {
        if (!hasPrevious) {
            return null
        }
        return copy(position = position - 1)
    }

    fun moveTo(index: Int): PlaybackQueue = copy(position = index.coerceIn(order.indices))

    fun continueAfterEnd(isAutoplayOn: Boolean): PlaybackQueue? {
        if (repeat == RepeatMode.ONE) {
            return this
        }
        return continueAfterFailure(isAutoplayOn)
    }

    fun continueAfterFailure(isAutoplayOn: Boolean): PlaybackQueue? {
        if (repeat == RepeatMode.ALL || isAutoplayOn) {
            return moveToNext()
        }
        return null
    }

    fun createSnapshot(): QueueSnapshot = QueueSnapshot(
        original.map { it.id },
        order.map { it.id },
        current.id,
        isShuffled,
        repeat,
        shuffleSeed,
    )

    private fun restart(): PlaybackQueue {
        if (!isShuffled || order.size < 2) {
            return copy(position = 0)
        }
        val random = Random(shuffleSeed)
        return copy(order = reshuffle(random), position = 0, shuffleSeed = random.nextInt())
    }

    private fun reshuffle(random: Random): List<MediaItem> {
        val reshuffled = original.shuffled(random)
        if (reshuffled.first() == current) {
            return reshuffled.drop(1) + current
        }
        return reshuffled
    }

    companion object {
        fun restore(snapshot: QueueSnapshot, library: Library): PlaybackQueue? {
            val order = snapshot.orderIds.mapNotNull(library::find)
            val position = order.indexOfFirst { it.id == snapshot.currentId }
            if (position < 0) {
                return null
            }
            val original = snapshot.originalIds.mapNotNull(library::find)
            return PlaybackQueue(original, order, position, snapshot.isShuffled, snapshot.repeat, snapshot.shuffleSeed)
        }

        fun create(items: List<MediaItem>, startId: String): PlaybackQueue? {
            val start = items.indexOfFirst { it.id == startId }
            if (start < 0) {
                return null
            }
            return PlaybackQueue(items, items, start)
        }

        fun createShuffled(items: List<MediaItem>, random: Random): PlaybackQueue? {
            if (items.isEmpty()) {
                return null
            }
            return PlaybackQueue(items, items.shuffled(random), 0, isShuffled = true, shuffleSeed = random.nextInt())
        }
    }
}
