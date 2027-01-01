package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.Job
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

    private suspend fun saveRequested() {
        while (isRequested) {
            isRequested = false
            saveSafely()
        }
    }

    private suspend fun saveSafely() {
        try {
            repository.saveSchedule()
        } catch (_: ApiClientException) {
            return
        }
    }
}
