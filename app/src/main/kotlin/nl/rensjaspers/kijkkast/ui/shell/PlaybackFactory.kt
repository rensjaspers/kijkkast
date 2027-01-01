package nl.rensjaspers.kijkkast.ui.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import nl.rensjaspers.kijkkast.AppContainer
import nl.rensjaspers.kijkkast.domain.ChannelScheduler
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.domain.ProgrammeGuide
import nl.rensjaspers.kijkkast.playback.ChannelGuide
import nl.rensjaspers.kijkkast.playback.ChannelPlayback
import nl.rensjaspers.kijkkast.playback.QueuePlayback
import nl.rensjaspers.kijkkast.ui.player.PlayerPresenter
import nl.rensjaspers.kijkkast.ui.tv.TvPresenter

class PlaybackFactory(private val container: AppContainer, private val parentScope: CoroutineScope, private val navigator: Navigator) {
    fun createPlayer(queue: PlaybackQueue): PlayerPresenter {
        val scope = createScope()
        return PlayerPresenter(scope, createQueuePlayback(scope, queue), container.settings, navigator)
    }

    fun createTv(): TvPresenter? {
        val lineup = container.channels.data.value?.lineup ?: return null
        val library = container.library.library.value ?: return null
        val guide = ChannelGuide(container.channels, ProgrammeGuide(library, lineup.groups), ChannelScheduler(container.random))
        val scope = createScope()
        return TvPresenter(scope, guide, createChannelPlayback(scope, guide), container.lineups, navigator)
    }

    private fun createQueuePlayback(scope: CoroutineScope, queue: PlaybackQueue): QueuePlayback = QueuePlayback(
        container.context,
        scope,
        container.playbackGateway,
        container.reporter,
        container.settings,
        container.random,
        queue,
        navigator::closePlayback,
    )

    private fun createChannelPlayback(scope: CoroutineScope, guide: ChannelGuide): ChannelPlayback = ChannelPlayback(
        container.context,
        scope,
        container.sessionWork,
        container.playbackGateway,
        container.channels,
        guide,
        container.settings,
    )

    private fun createScope() = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext.job))
}
