package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.ui.input.RemotePress

interface Navigator {
    fun play(queue: PlaybackQueue, isResuming: Boolean = true)
    fun openFolder(folder: MediaItem)
    fun watchChannel(channelId: String?)
    fun moveToTabs()
    fun openStart()
    fun leaveFolders()
    fun closePlayback()
    fun openChannelSettings()
    fun askPin(proceed: () -> Unit)
}

interface RemoteScreen {
    fun handle(press: RemotePress)
}
