package nl.rensjaspers.kijkkast.domain

class ChannelOverview(val library: Library, val guide: ProgrammeGuide, val lineup: Lineup, private val onAir: List<OnAirChannel>) {
    fun listOnAir(current: Lineup): List<OnAirChannel> {
        if (current == lineup) {
            return onAir
        }
        return guide.listOnAir(current)
    }

    fun update(changedLibrary: Library, changedLineup: Lineup): ChannelOverview {
        if (changedLibrary.structure !== library.structure || changedLineup.groups != lineup.groups) {
            return create(changedLibrary, changedLineup)
        }
        return ChannelOverview(changedLibrary, guide, changedLineup, listOnAir(changedLineup))
    }

    companion object {
        fun create(library: Library, lineup: Lineup): ChannelOverview {
            val guide = ProgrammeGuide(library, lineup.groups)
            return ChannelOverview(library, guide, lineup, guide.listOnAir(lineup))
        }
    }
}
