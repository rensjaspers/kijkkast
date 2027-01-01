package nl.rensjaspers.kijkkast.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession

interface SkipActions {
    fun skipToNext()
    fun skipToPrevious()
}

@OptIn(UnstableApi::class)
class SystemMediaControls(context: Context, player: Player, actions: SkipActions) {
    private val session = MediaSession.Builder(context, SkippingPlayer(player, actions)).build()

    fun release() = session.release()

    private class SkippingPlayer(player: Player, private val actions: SkipActions) : ForwardingPlayer(player) {
        override fun getAvailableCommands(): Player.Commands {
            return super.getAvailableCommands().buildUpon().addAll(SKIP_COMMANDS).build()
        }

        override fun isCommandAvailable(command: Int): Boolean = SKIP_COMMANDS.contains(command) || super.isCommandAvailable(command)

        override fun seekToNext() = actions.skipToNext()

        override fun seekToNextMediaItem() = actions.skipToNext()

        override fun seekToPrevious() = actions.skipToPrevious()

        override fun seekToPreviousMediaItem() = actions.skipToPrevious()
    }

    private companion object {
        val SKIP_COMMANDS: Player.Commands = Player.Commands.Builder()
            .addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .addAll(Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .build()
    }
}
