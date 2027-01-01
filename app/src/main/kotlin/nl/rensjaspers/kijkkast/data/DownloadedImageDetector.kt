package nl.rensjaspers.kijkkast.data

import org.jellyfin.sdk.model.api.BaseItemKind

class DownloadedImageDetector {
    fun isDownloaded(kind: BaseItemKind, providers: Set<String>, aspectRatio: Double?): Boolean {
        val isMatchedOnline = providers.any { it.lowercase() !in OWN_SOURCES }
        return isMatchedOnline && (kind in SERIES_KINDS || isPoster(aspectRatio))
    }

    private fun isPoster(aspectRatio: Double?): Boolean = aspectRatio == null || aspectRatio < 1

    private companion object {
        val OWN_SOURCES = setOf("youtube")
        val SERIES_KINDS = setOf(BaseItemKind.SERIES, BaseItemKind.SEASON, BaseItemKind.EPISODE)
    }
}
