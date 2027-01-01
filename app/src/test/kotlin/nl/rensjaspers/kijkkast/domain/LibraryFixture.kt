package nl.rensjaspers.kijkkast.domain

class LibraryFixture {
    private val items = mutableListOf<MediaItem>()

    fun addFolder(id: String, parentId: String?): LibraryFixture {
        items += MediaItem(id, parentId, id, id.lowercase(), isFolder = true)
        return this
    }

    fun addVideos(parentId: String?, vararg names: String, runtimeMs: Long = 600_000): LibraryFixture {
        items += names.map { MediaItem(it, parentId, it, padNumbers(it), isFolder = false, runtimeMs = runtimeMs) }
        return this
    }

    fun build(): Library = Library(items)

    private fun padNumbers(name: String): String = Regex("[0-9]+").replace(name.lowercase()) { it.value.padStart(10, '0') }
}
