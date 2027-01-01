package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.json.Json
import nl.rensjaspers.kijkkast.domain.Lineup

class LineupRules(readDefaultLineup: () -> String) : PreferenceRules<Lineup> {
    private val defaultLineup by lazy { Json.decodeFromString<Lineup>(readDefaultLineup()) }

    override fun createDefault(): Lineup = defaultLineup

    override fun repair(stored: Lineup): Lineup = stored.repair()

    override fun merge(local: Lineup, base: Lineup, remote: Lineup): Lineup = local
}
