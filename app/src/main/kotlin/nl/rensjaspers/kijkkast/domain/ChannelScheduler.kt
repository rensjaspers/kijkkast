package nl.rensjaspers.kijkkast.domain

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class TvSchedule(
    val cursors: Map<String, EpisodeCursor> = emptyMap(),
    val airings: Map<String, Airing> = emptyMap(),
    val history: Map<String, List<String>> = emptyMap(),
    val lastChannelId: String? = null,
) {
    fun rebase(base: TvSchedule, onto: TvSchedule): TvSchedule = copy(
        cursors = onto.cursors + cursors.filter { (path, cursor) -> isNewer(cursor, base.cursors[path], onto.cursors[path]) },
        airings = onto.airings,
        history = onto.history + history.filter { (channelId, paths) -> paths != base.history[channelId] },
        lastChannelId = lastChannelId.takeIf { it != base.lastChannelId } ?: onto.lastChannelId,
    ).keepOwnAirings(this, base)

    fun isLatestEpisode(airing: Airing): Boolean {
        val cursor = cursors[airing.programmePath]
        return cursor?.videoId == airing.videoId && cursor.airingNumber == airing.airingNumber
    }

    private fun keepOwnAirings(own: TvSchedule, base: TvSchedule): TvSchedule {
        return copy(airings = airings + own.airings.filter { (channelId, airing) -> isAhead(airing, base.airings[channelId], airings[channelId]) })
    }

    private fun isAhead(changed: Airing, base: Airing?, stored: Airing?): Boolean {
        if (stored != null && stored.isFurtherThan(changed)) {
            return false
        }
        if (stored == null || stored.hasSameEpisode(base)) {
            return changed != base
        }
        return !changed.hasSameEpisode(base) && isLatestEpisode(changed)
    }

    private fun isNewer(changed: EpisodeCursor, base: EpisodeCursor?, stored: EpisodeCursor?): Boolean {
        return changed != base && (stored == base || stored == null || changed.airingNumber > stored.airingNumber)
    }

    fun repair(): TvSchedule = copy(
        cursors = cursors.mapValues { (_, cursor) -> cursor.copy(index = cursor.index.coerceAtLeast(0)) },
        airings = airings.mapValues { (_, airing) -> airing.copy(positionMs = airing.positionMs.coerceAtLeast(0)) },
    )
}

@Serializable
data class EpisodeCursor(val videoId: String, val index: Int, val airingNumber: Int = 0)

@Serializable
data class Airing(
    val programmePath: String,
    val videoId: String,
    val positionMs: Long = 0,
    val nextProgrammePath: String,
    val airingNumber: Int = 0,
    val isFinished: Boolean = false,
) {
    fun isFurtherThan(other: Airing): Boolean {
        return hasSameEpisode(other) && (isFinished || (!other.isFinished && positionMs > other.positionMs))
    }

    fun hasSameEpisode(other: Airing?): Boolean {
        return other != null && programmePath == other.programmePath && videoId == other.videoId && airingNumber == other.airingNumber
    }
}

class ChannelScheduler(private val random: Random) {
    fun tuneIn(schedule: TvSchedule, channelId: String, programmes: List<Programme>): TvSchedule {
        val airing = schedule.airings[channelId]
        val tuned = schedule.copy(lastChannelId = channelId)
        if (airing != null && canContinue(schedule, airing, programmes)) {
            return tuned.copy(airings = tuned.airings + (channelId to keepNextAvailable(tuned, channelId, airing, programmes)))
        }
        return advance(tuned, channelId, programmes)
    }

    fun advance(schedule: TvSchedule, channelId: String, programmes: List<Programme>): TvSchedule {
        if (programmes.isEmpty()) {
            return schedule.copy(airings = schedule.airings - channelId)
        }
        val history = schedule.history[channelId].orEmpty()
        val programme = findPlanned(schedule.airings[channelId], history, programmes) ?: chooseProgramme(history, programmes)
        return air(schedule, channelId, programme, programmes)
    }

    fun savePosition(schedule: TvSchedule, channelId: String, airing: Airing, positionMs: Long): TvSchedule {
        return changeAiring(schedule, channelId, airing) { it.copy(positionMs = positionMs) }
    }

    fun finish(schedule: TvSchedule, channelId: String, airing: Airing): TvSchedule {
        return changeAiring(schedule, channelId, airing) { it.copy(isFinished = true) }
    }

    private fun changeAiring(schedule: TvSchedule, channelId: String, airing: Airing, change: (Airing) -> Airing): TvSchedule {
        val current = schedule.airings[channelId]?.takeIf(airing::hasSameEpisode) ?: return schedule
        return schedule.copy(airings = schedule.airings + (channelId to change(current)))
    }

    private fun canContinue(schedule: TvSchedule, airing: Airing, programmes: List<Programme>): Boolean {
        return !airing.isFinished && schedule.isLatestEpisode(airing) && isAvailable(airing, programmes)
    }

    private fun air(schedule: TvSchedule, channelId: String, programme: Programme, programmes: List<Programme>): TvSchedule {
        val cursor = findNextEpisode(programme, schedule.cursors[programme.path])
        val history = (schedule.history[channelId].orEmpty() - programme.path + programme.path).takeLast(programmes.size)
        val next = chooseProgramme(history, programmes)
        val airing = Airing(programme.path, cursor.videoId, nextProgrammePath = next.path, airingNumber = cursor.airingNumber)
        return schedule.copy(
            cursors = schedule.cursors + (programme.path to cursor),
            airings = schedule.airings + (channelId to airing),
            history = schedule.history + (channelId to history),
        )
    }

    private fun findNextEpisode(programme: Programme, cursor: EpisodeCursor?): EpisodeCursor {
        val all = programme.allEpisodes
        val start = (findLastAiredIndex(programme, cursor) + 1) % all.size
        val available = programme.episodes.map { it.id }.toSet()
        val next = (all.drop(start) + all.take(start)).first { it.id in available }
        return EpisodeCursor(next.id, all.indexOf(next), (cursor?.airingNumber ?: 0) + 1)
    }

    private fun findLastAiredIndex(programme: Programme, cursor: EpisodeCursor?): Int {
        if (cursor == null) {
            return -1
        }
        val index = programme.allEpisodes.indexOfFirst { it.id == cursor.videoId }
        if (index >= 0) {
            return index
        }
        return cursor.index - 1
    }

    private fun chooseProgramme(history: List<String>, programmes: List<Programme>): Programme {
        return excludeRecent(history, programmes).random(random)
    }

    private fun keepNextAvailable(schedule: TvSchedule, channelId: String, airing: Airing, programmes: List<Programme>): Airing {
        val history = schedule.history[channelId].orEmpty()
        val next = findPlanned(airing, history, programmes) ?: chooseProgramme(history, programmes)
        return airing.copy(nextProgrammePath = next.path)
    }

    private fun findPlanned(airing: Airing?, history: List<String>, programmes: List<Programme>): Programme? {
        return excludeRecent(history, programmes).find { it.path == airing?.nextProgrammePath }
    }

    private fun excludeRecent(history: List<String>, programmes: List<Programme>): List<Programme> {
        val recent = history.takeLast(programmes.size / 2).toSet()
        return programmes.filter { it.path !in recent }
    }

    private fun isAvailable(airing: Airing, programmes: List<Programme>): Boolean {
        return programmes.any { programme ->
            programme.path == airing.programmePath && programme.episodes.any { it.id == airing.videoId }
        }
    }
}
