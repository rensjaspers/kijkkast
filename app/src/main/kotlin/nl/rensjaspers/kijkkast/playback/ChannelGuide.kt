package nl.rensjaspers.kijkkast.playback

import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.domain.Airing
import nl.rensjaspers.kijkkast.domain.ChannelOverview
import nl.rensjaspers.kijkkast.domain.ChannelScheduler
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import nl.rensjaspers.kijkkast.domain.Programme
import nl.rensjaspers.kijkkast.domain.TvSchedule

data class NowAiring(
    val channel: OnAirChannel,
    val airing: Airing,
    val programme: Programme? = null,
    val episode: MediaItem? = null,
    val positionMs: Long = 0,
    val next: Programme? = null,
)

data class AiringPlan(val base: TvSchedule, val schedule: TvSchedule, val now: NowAiring)

class ChannelGuide(
    private val repository: ChannelRepository,
    private val overview: ChannelOverview,
    private val scheduler: ChannelScheduler,
) {
    val lastChannelId: String? get() = repository.data.value?.schedule?.lastChannelId

    fun listOnAir(): List<OnAirChannel> = repository.data.value?.lineup?.let(overview::listOnAir).orEmpty()

    fun planTuneIn(channel: OnAirChannel): AiringPlan {
        val current = loadSchedule()
        return plan(channel, current, scheduler.tuneIn(current, channel.channel.id, channel.programmes))
    }

    fun planNext(now: NowAiring, unseen: AiringPlan?): AiringPlan {
        val channel = now.channel
        val current = loadSchedule()
        if (unseen == null && hasGoneOnElsewhere(current, now)) {
            return planTuneIn(channel)
        }
        val planned = scheduler.advance(unseen?.schedule ?: current, channel.channel.id, channel.programmes)
        return plan(channel, unseen?.base ?: current, planned)
    }

    fun isUpToDate(plan: AiringPlan): Boolean {
        val channelId = plan.now.channel.channel.id
        val current = loadSchedule()
        return current.cursors == plan.base.cursors && current.airings[channelId] == plan.base.airings[channelId]
    }

    fun commit(plan: AiringPlan) = repository.changeSchedule {
        plan.schedule.rebase(plan.base, it).copy(lastChannelId = plan.now.channel.channel.id)
    }

    fun finish(now: NowAiring) = repository.changeSchedule { scheduler.finish(it, now.channel.channel.id, now.airing) }

    fun savePosition(now: NowAiring, positionMs: Long) {
        repository.changeSchedule { scheduler.savePosition(it, now.channel.channel.id, now.airing, positionMs) }
    }

    private fun hasGoneOnElsewhere(schedule: TvSchedule, now: NowAiring): Boolean {
        val stored = schedule.airings[now.channel.channel.id] ?: return false
        return !stored.hasSameEpisode(now.airing)
    }

    private fun loadSchedule(): TvSchedule = repository.data.value?.schedule ?: TvSchedule()

    private fun plan(channel: OnAirChannel, base: TvSchedule, planned: TvSchedule): AiringPlan {
        return AiringPlan(base, planned, describe(channel, planned.airings.getValue(channel.channel.id)))
    }

    private fun describe(channel: OnAirChannel, airing: Airing): NowAiring {
        val programme = channel.programmes.find { it.path == airing.programmePath }
        val episode = programme?.episodes?.find { it.id == airing.videoId }
        return NowAiring(channel, airing, programme, episode, airing.positionMs, channel.programmes.find { it.path == airing.nextProgrammePath })
    }
}
