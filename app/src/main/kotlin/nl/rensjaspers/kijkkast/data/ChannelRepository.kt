package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.TvSchedule

data class ChannelData(val lineup: Lineup, val schedule: TvSchedule)

interface PreferencesStorage {
    suspend fun load(): Map<String, String?>
    suspend fun update(change: (stored: Map<String, String?>) -> Map<String, String>): Boolean
}

class ChannelRepository(private val storage: PreferencesStorage, readDefaultLineup: () -> String) {
    private val lineupRules = LineupRules(readDefaultLineup)
    private val lineup = StoredPreference("lineup", Lineup.serializer(), lineupRules)
    private val schedule = StoredPreference("schedule", TvSchedule.serializer(), ScheduleRules())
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

    fun restoreDefaultLineup() = changeLineup { lineupRules.createDefault() }

    suspend fun saveLineup() = save(lineup)

    suspend fun saveSchedule() = save(schedule)

    suspend fun synchronizeSchedule() {
        if (schedule.hasUnsavedChanges) {
            saveSchedule()
        } else {
            refresh()
        }
    }

    fun clear() {
        lineup.clear()
        schedule.clear()
        publish()
    }

    private suspend fun <T : Any> save(preference: StoredPreference<T>) = requests.withLock {
        val snapshot = preference.captureChanges()
        if (snapshot != null) {
            preference.confirm(writeUntilStored(preference, snapshot))
            publish()
        }
    }

    private suspend fun <T : Any> writeUntilStored(preference: StoredPreference<T>, snapshot: PreferenceSnapshot<T>): PreferenceUpdate<T> {
        lateinit var update: PreferenceUpdate<T>
        var writes = 0
        do {
            val hasWritten = storage.update { stored ->
                update = preference.prepareUpdate(snapshot, stored)
                update.values
            }
            writes++
        } while (hasWritten && writes < MAX_WRITES)
        return update
    }

    private fun publish() {
        mutableData.value = combineParts()
    }

    private fun combineParts(): ChannelData? {
        return ChannelData(lineup.value ?: return null, schedule.value ?: return null)
    }

    private companion object {
        const val MAX_WRITES = 3
    }
}
