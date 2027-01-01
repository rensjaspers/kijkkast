package nl.rensjaspers.kijkkast.ui.tv

import nl.rensjaspers.kijkkast.domain.OnAirChannel

data class ChannelNumberEntry(val digits: String = "") {
    fun add(digit: Int): ChannelNumberEntry = copy(digits = (digits + digit).trimStart('0'))

    fun find(channels: List<OnAirChannel>): OnAirChannel? = channels.find { it.number.toString() == digits }

    fun isComplete(channels: List<OnAirChannel>): Boolean = channels.none { channel ->
        val number = channel.number.toString()
        number.length > digits.length && number.startsWith(digits)
    }
}
