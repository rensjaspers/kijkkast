package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.json.Json
import nl.rensjaspers.kijkkast.domain.Lineup

class LineupRules(private val readDefaultLineup: () -> String) : PreferenceRules<Lineup> {
    override fun createDefault(): Lineup = Json.decodeFromString(readDefaultLineup())

    override fun repair(stored: Lineup): Lineup = stored.repair()

    override fun merge(local: Lineup, base: Lineup, remote: Lineup): Lineup {
        if (local == base) {
            return remote
        }
        return local
    }
}
