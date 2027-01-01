package nl.rensjaspers.kijkkast.domain

import kotlin.math.abs

class EpisodeList {
    fun removeDuplicates(programmeName: String, episodes: List<MediaItem>): List<MediaItem> {
        val kept = mutableMapOf<Place, MutableList<Title>>()
        return episodes.filter { keepIfNew(it.parentId, parseTitle(programmeName, it), kept) }
    }

    private fun keepIfNew(folderId: String?, title: Title, kept: MutableMap<Place, MutableList<Title>>): Boolean {
        val sameTitles = kept.getOrPut(Place(folderId, title.text)) { mutableListOf() }
        if (title.text.isNotEmpty() && sameTitles.any { isSameEpisode(it, title) }) {
            return false
        }
        return sameTitles.add(title)
    }

    private fun isSameEpisode(first: Title, second: Title): Boolean {
        val hasConflictingNumbers = first.numbers.isNotEmpty() && second.numbers.isNotEmpty() && first.numbers != second.numbers
        return !hasConflictingNumbers && abs(first.runtimeMs - second.runtimeMs) <= RUNTIME_TOLERANCE_MS
    }

    private fun parseTitle(programmeName: String, episode: MediaItem): Title {
        val name = episode.name.lowercase().replace(programmeName.lowercase(), " ")
        val numbers = NUMBER.findAll(name).map { it.value.toBigInteger().toString() }.toList()
        val text = name.replace(NUMBER, " ").replace(EPISODE_WORDS, " ").replace(SEPARATORS, " ").trim()
        return Title(text, numbers, episode.runtimeMs)
    }

    private data class Place(val folderId: String?, val title: String)

    private data class Title(val text: String, val numbers: List<String>, val runtimeMs: Long)

    private companion object {
        const val RUNTIME_TOLERANCE_MS = 60_000L
        val NUMBER = Regex("[0-9]+")
        val EPISODE_WORDS = Regex("\\b(aflevering|afl|uitzending|episode)\\b")
        val SEPARATORS = Regex("[^\\p{L}]+")
    }
}
