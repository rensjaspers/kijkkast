package nl.rensjaspers.kijkkast.ui.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import nl.rensjaspers.kijkkast.AppContainer
import nl.rensjaspers.kijkkast.domain.ChannelScheduler
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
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
        val overview = container.overviews.overview.value?.takeIf { container.library.library.value != null } ?: return null
        val guide = ChannelGuide(container.channels, overview, ChannelScheduler(container.random))
        val scope = createScope()
        return TvPresenter(scope, guide, createChannelPlayback(scope, guide), container.lineups, navigator)
    }

    private fun createQueuePlayback(scope: CoroutineScope, queue: PlaybackQueue): QueuePlayback = QueuePlayback(
        container.context,
        container.players,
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
        container.players,
        scope,
        container.playbackGateway,
        container.schedules,
        guide,
        container.settings,
    )

    private fun createScope() = CoroutineScope(parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext.job))
}
