package nl.rensjaspers.kijkkast.ui.start

import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.ProgrammeGuide

class StartRowsBuilder {
    fun build(library: Library, lineup: Lineup?): List<StartRow> {
        val rows = listOf(
            createRow(library, "resume", "Verder kijken", listStarted(library)),
            createRow(library, "folders", "Mijn mappen", library.topLevel),
            createChannelRow(library, lineup),
            createRow(library, "recent-folders", "Laatst bekeken mappen", listRecentFolders(library)),
            createRow(library, "added", "Nieuw toegevoegd", library.videos.sortedByDescending { it.addedAt }.take(ROW_LIMIT)),
        ) + library.topLevel.map { createRow(library, it.id, it.name, library.listChildren(it.id).take(CATEGORY_LIMIT)) }
        return rows.filter { it.tiles.isNotEmpty() }
    }

    private fun createRow(library: Library, id: String, title: String, items: List<MediaItem>): StartRow {
        return StartRow(id, title, items.map { createTile(library, it) })
    }

    private fun createTile(library: Library, item: MediaItem): StartTile {
        val path = library.listAncestors(item.id).joinToString(" › ") { it.name }
        return StartTile.ItemTile(item, library.findArtwork(item), path, library.listVideosUnder(item).size)
    }

    private fun createChannelRow(library: Library, lineup: Lineup?): StartRow {
        val channels = lineup?.let { ProgrammeGuide(library, it.groups).listOnAir(it) }.orEmpty()
        return StartRow("channels", "Tv-zenders", channels.map(StartTile::ChannelTile))
    }

    private fun listStarted(library: Library): List<MediaItem> {
        return library.videos.filter { it.watch.positionMs > 0 }.sortedByDescending { it.watch.lastPlayedAt }.take(ROW_LIMIT)
    }

    private fun listRecentFolders(library: Library): List<MediaItem> {
        return library.videos.filter { it.watch.lastPlayedAt > 0 }
            .sortedByDescending { it.watch.lastPlayedAt }
            .mapNotNull { video -> video.parentId?.let(library::find) }
            .distinctBy { it.id }
            .take(ROW_LIMIT)
    }

    private companion object {
        const val ROW_LIMIT = 20
        const val CATEGORY_LIMIT = 40
    }
}
