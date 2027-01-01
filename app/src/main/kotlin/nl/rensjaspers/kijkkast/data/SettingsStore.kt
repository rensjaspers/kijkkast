package nl.rensjaspers.kijkkast.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.rensjaspers.kijkkast.domain.SortOrder

enum class ViewMode { COLUMNS, LIST, TILES }

data class Settings(
    val isAutoplayOn: Boolean = true,
    val viewMode: ViewMode = ViewMode.COLUMNS,
    val sortOrder: SortOrder = SortOrder.IN_ORDER,
    val pin: String? = null,
)

class SettingsStore(private val preferences: SharedPreferences) {
    private val mutableSettings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = mutableSettings.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val changed = change(mutableSettings.value)
        mutableSettings.value = changed
        save(changed)
    }

    private fun load(): Settings = Settings(
        isAutoplayOn = preferences.getBoolean(AUTOPLAY, true),
        viewMode = ViewMode.entries.find { it.name == preferences.getString(VIEW_MODE, null) } ?: ViewMode.COLUMNS,
        sortOrder = SortOrder.entries.find { it.name == preferences.getString(SORT_ORDER, null) } ?: SortOrder.IN_ORDER,
        pin = preferences.getString(PIN, null),
    )

    private fun save(settings: Settings) = preferences.edit {
        putBoolean(AUTOPLAY, settings.isAutoplayOn)
        putString(VIEW_MODE, settings.viewMode.name)
        putString(SORT_ORDER, settings.sortOrder.name)
        putString(PIN, settings.pin)
    }

    private companion object {
        const val AUTOPLAY = "autoplay"
        const val VIEW_MODE = "viewMode"
        const val SORT_ORDER = "sortOrder"
        const val PIN = "pin"
    }
}
