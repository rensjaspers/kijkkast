package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.data.LeftPlaybackStore
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.domain.LeftPlayback
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.ui.player.PlayerPresenter
import nl.rensjaspers.kijkkast.ui.tv.TvPresenter

class PlaybackResumer(
    private val store: LeftPlaybackStore,
    private val library: LibraryRepository,
    private val openPlayer: (PlaybackQueue) -> PlayerPresenter,
    private val openTv: () -> TvPresenter?,
) {
    fun remember(shown: ShellState) {
        shown.player?.let { rememberVideo(it) }
        shown.tv?.let { store.save(LeftPlayback.Tv(System.currentTimeMillis(), it.playback.now.value?.channel?.channel?.id)) }
    }

    fun resume(shown: ShellState) {
        val left = store.take()
        if (shown.player != null || shown.tv != null) {
            return
        }
        open(left)
    }

    fun forget() = store.clear()

    private fun open(left: LeftPlayback?) {
        when (left) {
            is LeftPlayback.Video -> resumeVideo(left)
            is LeftPlayback.Tv -> openTv()?.startPaused(left.channelId)
            null -> Unit
        }
    }

    private fun rememberVideo(player: PlayerPresenter) {
        val queue = player.playback.queue.value.createSnapshot()
        store.save(LeftPlayback.Video(System.currentTimeMillis(), queue, player.playback.positionMs))
    }

    private fun resumeVideo(left: LeftPlayback.Video) {
        val queue = library.library.value?.let { PlaybackQueue.restore(left.queue, it) } ?: return
        openPlayer(queue).startPaused(left.positionMs)
    }
}
