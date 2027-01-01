package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.rensjaspers.kijkkast.domain.Lineup
import org.jellyfin.sdk.api.client.exception.ApiClientException

class LineupService(private val repository: ChannelRepository, private val work: SessionWork) {
    private val mutableHasSaveFailed = MutableStateFlow(false)
    val hasSaveFailed: StateFlow<Boolean> = mutableHasSaveFailed.asStateFlow()

    fun change(change: (Lineup) -> Lineup) {
        repository.changeLineup(change)
        work.launch(::save)
    }

    fun restoreDefaults() {
        repository.restoreDefaultLineup()
        work.launch(::save)
    }

    fun clear() {
        repository.clear()
        mutableHasSaveFailed.value = false
    }

    suspend fun save() {
        try {
            repository.saveLineup()
            mutableHasSaveFailed.value = false
        } catch (_: ApiClientException) {
            mutableHasSaveFailed.value = true
        }
    }
}
