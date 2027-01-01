package nl.rensjaspers.kijkkast.playback

import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.domain.Airing
import nl.rensjaspers.kijkkast.domain.ChannelScheduler
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import nl.rensjaspers.kijkkast.domain.Programme
import nl.rensjaspers.kijkkast.domain.ProgrammeGuide
import nl.rensjaspers.kijkkast.domain.TvSchedule

data class NowAiring(
    val channel: OnAirChannel,
    val programme: Programme? = null,
    val episode: MediaItem? = null,
    val positionMs: Long = 0,
    val next: Programme? = null,
)

data class AiringPlan(val schedule: TvSchedule, val now: NowAiring)

class ChannelGuide(
    private val repository: ChannelRepository,
    private val programmeGuide: ProgrammeGuide,
    private val scheduler: ChannelScheduler,
) {
    val lastChannelId: String? get() = repository.data.value?.schedule?.lastChannelId

    fun listOnAir(): List<OnAirChannel> = repository.data.value?.lineup?.let(programmeGuide::listOnAir).orEmpty()

    fun planTuneIn(channel: OnAirChannel): AiringPlan = plan(channel, scheduler::tuneIn)

    fun planNext(channel: OnAirChannel): AiringPlan = plan(channel, scheduler::advance)

    fun commit(plan: AiringPlan) = repository.changeSchedule { plan.schedule }

    fun finish(channel: OnAirChannel) = repository.changeSchedule { scheduler.finish(it, channel.channel.id) }

    fun savePosition(channel: OnAirChannel, positionMs: Long) {
        repository.changeSchedule { scheduler.savePosition(it, channel.channel.id, positionMs) }
    }

    private fun plan(channel: OnAirChannel, move: (TvSchedule, String, List<Programme>) -> TvSchedule): AiringPlan {
        val current = repository.data.value?.schedule ?: TvSchedule()
        val planned = move(current, channel.channel.id, channel.programmes)
        return AiringPlan(planned, describe(channel, planned.airings.getValue(channel.channel.id)))
    }

    private fun describe(channel: OnAirChannel, airing: Airing): NowAiring {
        val programme = channel.programmes.find { it.path == airing.programmePath }
        val episode = programme?.episodes?.find { it.id == airing.videoId }
        return NowAiring(channel, programme, episode, airing.positionMs, channel.programmes.find { it.path == airing.nextProgrammePath })
    }
}
