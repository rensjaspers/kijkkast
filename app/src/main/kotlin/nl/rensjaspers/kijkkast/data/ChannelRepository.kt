package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.TvSchedule

data class ChannelData(val lineup: Lineup, val schedule: TvSchedule)

interface PreferencesStorage {
    suspend fun load(): Map<String, String?>
    suspend fun save(values: Map<String, String>)
}

class ChannelRepository(private val storage: PreferencesStorage, private val readDefaultLineup: () -> String) {
    private val lineup = StoredPreference("lineup", Lineup.serializer(), ::createDefaultLineup, Lineup::repair)
    private val schedule = StoredPreference("schedule", TvSchedule.serializer(), ::TvSchedule, TvSchedule::repair)
    private val requests = Mutex()
    private val mutableData = MutableStateFlow<ChannelData?>(null)
    val data: StateFlow<ChannelData?> = mutableData.asStateFlow()

    suspend fun refresh() = requests.withLock {
        val lineupRevision = lineup.revision
        val scheduleRevision = schedule.revision
        val stored = storage.load()
        lineup.accept(stored, lineupRevision)
        schedule.accept(stored, scheduleRevision)
        publish()
    }

    fun changeLineup(change: (Lineup) -> Lineup) {
        lineup.change(change)
        publish()
    }

    fun changeSchedule(change: (TvSchedule) -> TvSchedule) {
        schedule.change(change)
        publish()
    }

    fun restoreDefaultLineup() = changeLineup { createDefaultLineup() }

    suspend fun saveLineup() = save(lineup)

    suspend fun saveSchedule() = save(schedule)

    fun clear() {
        lineup.clear()
        schedule.clear()
        publish()
    }

    private suspend fun save(preference: StoredPreference<*>) = requests.withLock {
        if (preference.hasUnsavedChanges) {
            val revision = preference.revision
            storage.save(preference.encode())
            preference.confirmSaved(revision)
        }
    }

    private fun publish() {
        mutableData.value = combineParts()
    }

    private fun combineParts(): ChannelData? {
        return ChannelData(lineup.value ?: return null, schedule.value ?: return null)
    }

    private fun createDefaultLineup(): Lineup = Json.decodeFromString(readDefaultLineup())
}
