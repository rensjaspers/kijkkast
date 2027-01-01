package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.WatchState

class LibraryRepository(private val gateway: LibraryGateway) {
    private val mutableLibrary = MutableStateFlow<Library?>(null)
    private val updates = Mutex()
    val library: StateFlow<Library?> = mutableLibrary.asStateFlow()

    suspend fun refresh() = updates.withLock {
        mutableLibrary.value = withContext(Dispatchers.Default) { createLibrary(gateway.loadItems()) }
    }

    suspend fun refreshWatchState(id: String) = saveWatchState(id, gateway.loadWatchState(id))

    private suspend fun saveWatchState(id: String, watch: WatchState) = updates.withLock {
        val current = mutableLibrary.value?.takeIf { it.find(id)?.watch != watch } ?: return@withLock
        mutableLibrary.compareAndSet(current, withContext(Dispatchers.Default) { current.copyWithWatchState(id, watch) })
    }

    private fun createLibrary(items: List<MediaItem>): Library {
        return mutableLibrary.value?.takeIf { it.hasSameItems(items) } ?: Library(items)
    }

    fun clear() {
        mutableLibrary.value = null
    }
}
