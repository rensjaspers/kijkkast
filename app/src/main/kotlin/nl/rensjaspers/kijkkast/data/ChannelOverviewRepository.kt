package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import nl.rensjaspers.kijkkast.domain.ChannelOverview
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.Lineup

class ChannelOverviewRepository(private val library: LibraryRepository, private val channels: ChannelRepository, scope: CoroutineScope) {
    private val lineups: Flow<Lineup?> = channels.data.map { it?.lineup }.distinctUntilChanged()
    val overview: StateFlow<ChannelOverview?> = combine(library.library, lineups, ::Pair)
        .runningFold(null, ::advance)
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun awaitCurrent() {
        overview.first { it?.library === library.library.value && it?.lineup == channels.data.value?.lineup }
    }

    private fun advance(previous: ChannelOverview?, parts: Pair<Library?, Lineup?>): ChannelOverview? {
        val library = parts.first ?: return null
        val lineup = parts.second ?: return null
        return previous?.update(library, lineup) ?: ChannelOverview.create(library, lineup)
    }
}
