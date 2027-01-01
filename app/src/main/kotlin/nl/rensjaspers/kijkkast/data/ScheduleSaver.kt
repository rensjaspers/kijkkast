package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.exception.ApiClientException

class ScheduleSaver(private val repository: ChannelRepository, private val work: SessionWork) {
    private var saving: Job? = null
    private var isRequested = false

    fun save() {
        isRequested = true
        if (saving?.isActive != true) {
            saving = work.launch(::saveRequested)
        }
    }

    suspend fun synchronize() {
        withTimeoutOrNull(SYNCHRONIZE_TIMEOUT_MS) { runSafely(repository::synchronizeSchedule) }
    }

    private suspend fun saveRequested() {
        while (isRequested) {
            isRequested = false
            runSafely(repository::saveSchedule)
        }
    }

    private suspend fun runSafely(request: suspend () -> Unit) {
        try {
            request()
        } catch (_: ApiClientException) {
            return
        }
    }

    private companion object {
        const val SYNCHRONIZE_TIMEOUT_MS = 1_000L
    }
}
