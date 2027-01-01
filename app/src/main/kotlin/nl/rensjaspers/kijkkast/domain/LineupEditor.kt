package nl.rensjaspers.kijkkast.domain

class LineupEditor {
    fun toggleProgramme(lineup: Lineup, channelId: String, guide: ProgrammeGuide, programme: Programme): Lineup {
        return updateChannel(lineup, channelId) { channel ->
            if (guide.includes(channel, programme)) {
                exclude(channel, programme)
            } else {
                include(channel, programme)
            }
        }
    }

    fun toggleEnabled(lineup: Lineup, channelId: String): Lineup = updateChannel(lineup, channelId) { it.copy(isEnabled = !it.isEnabled) }

    fun rename(lineup: Lineup, channelId: String, name: String): Lineup = updateChannel(lineup, channelId) { it.copy(name = name) }

    fun remove(lineup: Lineup, channelId: String): Lineup = lineup.copy(channels = lineup.channels.filter { it.id != channelId })

    fun add(lineup: Lineup, id: String, name: String): Lineup = lineup.copy(channels = lineup.channels + Channel(id, name, emptyList()))

    fun excludeProgramme(lineup: Lineup, channelId: String, programme: Programme): Lineup {
        return updateChannel(lineup, channelId) { exclude(it, programme) }
    }

    private fun exclude(channel: Channel, programme: Programme): Channel {
        return channel.copy(
            sources = channel.sources - programme.path,
            excluded = (channel.excluded + programme.path).distinct(),
            chosen = channel.chosen - programme.path,
        )
    }

    private fun include(channel: Channel, programme: Programme): Channel {
        return channel.copy(
            sources = (channel.sources + programme.path).distinct(),
            excluded = channel.excluded - programme.path,
            chosen = (channel.chosen + programme.path).distinct(),
        )
    }

    private fun updateChannel(lineup: Lineup, channelId: String, change: (Channel) -> Channel): Lineup {
        return lineup.copy(channels = lineup.channels.map { channel ->
            if (channel.id == channelId) {
                change(channel)
            } else {
                channel
            }
        })
    }
}
