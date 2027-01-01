package nl.rensjaspers.kijkkast

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import nl.rensjaspers.kijkkast.data.ChannelOverviewRepository
import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.data.FrameFiles
import nl.rensjaspers.kijkkast.data.ImageCaches
import nl.rensjaspers.kijkkast.data.JellyfinConnection
import nl.rensjaspers.kijkkast.data.LeftPlaybackStore
import nl.rensjaspers.kijkkast.data.LibraryGateway
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.data.LineupService
import nl.rensjaspers.kijkkast.data.PlaybackGateway
import nl.rensjaspers.kijkkast.data.PlaybackInfoReader
import nl.rensjaspers.kijkkast.data.PreferencesGateway
import nl.rensjaspers.kijkkast.data.ScheduleSaver
import nl.rensjaspers.kijkkast.data.SessionStore
import nl.rensjaspers.kijkkast.data.SessionWork
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.data.VideoFrameReader
import nl.rensjaspers.kijkkast.playback.DeviceProfileFactory
import nl.rensjaspers.kijkkast.playback.PlayerPool
import nl.rensjaspers.kijkkast.playback.ProgressReporter
import nl.rensjaspers.kijkkast.playback.QueueFactory
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import java.io.File
import kotlin.random.Random

class AppContainer(val context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val random: Random = Random.Default
    private val preferences = context.getSharedPreferences("kijkkast", Context.MODE_PRIVATE)
    val sessionStore = SessionStore(preferences)
    val leftPlayback = LeftPlaybackStore(context.getSharedPreferences("left_playback", Context.MODE_PRIVATE))
    val settings = SettingsStore(preferences)
    val connection = JellyfinConnection(createClient(), sessionStore, applicationScope)
    val sessionWork = SessionWork(applicationScope)
    val libraryGateway = LibraryGateway(connection)
    val videoFrames = VideoFrameReader(FrameFiles(File(context.cacheDir, "frames")), connection)
    val imageCaches = ImageCaches(context, videoFrames)
    val library = LibraryRepository(libraryGateway)
    val queues = QueueFactory(library, random)
    val players = PlayerPool(context)
    val playbackGateway = PlaybackGateway(connection, PlaybackInfoReader(connection), DeviceProfileFactory()::create)
    val channels = ChannelRepository(PreferencesGateway(connection), ::readDefaultLineup)
    val overviews = ChannelOverviewRepository(library, channels, applicationScope)
    val schedules = ScheduleSaver(channels, sessionWork)
    val lineups = LineupService(channels, sessionWork)
    val reporter = ProgressReporter(sessionWork, playbackGateway, library)

    private fun createClient() = createJellyfin {
        context = this@AppContainer.context
        clientInfo = ClientInfo("Kijkkast", BuildConfig.VERSION_NAME)
    }

    private fun readDefaultLineup(): String = context.assets.open("default_lineup.json").bufferedReader().use { it.readText() }
}
