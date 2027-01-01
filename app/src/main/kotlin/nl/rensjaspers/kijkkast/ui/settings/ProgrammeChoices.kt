package nl.rensjaspers.kijkkast.ui.settings

import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.ProgrammeGuide

class ProgrammeChoices {
    private var orderedChannelId: String? = null
    private var includedOnOpening: Set<String> = emptySet()

    fun list(channel: Channel?, guide: ProgrammeGuide?): List<ProgrammeChoice> {
        if (channel == null || guide == null) {
            return emptyList()
        }
        return keepOrder(channel, guide.programmes.map { ProgrammeChoice(it, guide.includes(channel, it)) })
    }

    private fun keepOrder(channel: Channel, choices: List<ProgrammeChoice>): List<ProgrammeChoice> {
        if (orderedChannelId != channel.id) {
            orderedChannelId = channel.id
            includedOnOpening = choices.filter { it.isIncluded }.map { it.programme.path }.toSet()
        }
        return choices.sortedByDescending { it.programme.path in includedOnOpening }
    }
}
