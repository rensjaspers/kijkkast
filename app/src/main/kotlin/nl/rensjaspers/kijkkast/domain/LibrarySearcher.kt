package nl.rensjaspers.kijkkast.domain

import java.text.Normalizer

class LibrarySearcher(private val library: Library) {
    val structure: Any get() = library.structure
    private val entries = (library.folders + library.videos).map(::createEntry)

    fun search(query: String, limit: Int = RESULT_LIMIT): List<MediaItem> {
        val words = normalize(query).split(" ").filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            return emptyList()
        }
        return entries.filter { entry -> words.all { it in entry.searchText } }
            .sortedBy { rank(it, words) }
            .take(limit)
            .map { it.item }
    }

    private fun createEntry(item: MediaItem): Entry {
        return Entry(item, normalize(item.name), normalize(library.buildPath(item)))
    }

    private fun rank(entry: Entry, words: List<String>): Int {
        val matchesName = words.all { it in entry.name }
        return when {
            entry.name.startsWith(words.first()) && entry.item.isFolder -> 0
            matchesName && entry.item.isFolder -> 1
            matchesName -> 2
            else -> 3
        }
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .replace(SEPARATORS, " ")
            .trim()
    }

    private data class Entry(val item: MediaItem, val name: String, val searchText: String)

    companion object {
        const val RESULT_LIMIT = 60
        private val DIACRITICS = Regex("\\p{Mn}+")
        private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")
    }
}
