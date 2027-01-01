package nl.rensjaspers.kijkkast.ui.shell

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.ChannelOverviewRepository
import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.data.LineupService
import org.jellyfin.sdk.api.client.exception.ApiClientException

class LibraryLoader(
    private val library: LibraryRepository,
    private val channels: ChannelRepository,
    private val lineups: LineupService,
    private val overviews: ChannelOverviewRepository,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<ShellState>,
    private val showLoaded: () -> Unit,
) {
    private var loading: Job? = null
    private var loadedAt = 0L

    fun refresh() {
        loading?.cancel()
        state.update { it.copy(isLoading = true, hasLoadFailed = false) }
        loading = scope.launch {
            val isLoaded = load()
            state.update { it.copy(isLoading = false, hasLoadFailed = !isLoaded && overviews.overview.value == null) }
            if (isLoaded) {
                showLoaded()
            }
        }
    }

    fun refreshIfOld() {
        val isLoaded = library.library.value != null
        if (isLoaded && SystemClock.elapsedRealtime() - loadedAt > MAX_AGE_MS) {
            refresh()
        }
    }

    fun clear() {
        loading?.cancel()
        library.clear()
        lineups.clear()
    }

    private suspend fun load(): Boolean {
        return try {
            loadTogether()
            overviews.awaitCurrent()
            loadedAt = SystemClock.elapsedRealtime()
            true
        } catch (_: ApiClientException) {
            false
        }
    }

    private suspend fun loadTogether() = coroutineScope {
        launch { loadChannels() }
        library.refresh()
    }

    private suspend fun loadChannels() {
        channels.refresh()
        lineups.save()
        channels.saveSchedule()
    }

    private companion object {
        const val MAX_AGE_MS = 300_000L
    }
}
