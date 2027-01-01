package nl.rensjaspers.kijkkast.data

import org.jellyfin.sdk.api.client.extensions.displayPreferenceApi
import org.jellyfin.sdk.model.api.DisplayPreferencesDto

class PreferencesGateway(private val connection: JellyfinConnection) : PreferencesStorage {
    private val answers = AnswerGuard()

    override suspend fun load(): Map<String, String?> = loadPreferences().customPrefs

    override suspend fun update(change: (Map<String, String?>) -> Map<String, String>): Boolean {
        val current = loadPreferences()
        val values = change(current.customPrefs)
        if (current.customPrefs.entries.containsAll(values.entries)) {
            return false
        }
        val changed = current.copy(customPrefs = current.customPrefs + values)
        connection.api.displayPreferenceApi.updateDisplayPreferences(PREFERENCES_ID, connection.userId, CLIENT, changed)
        return true
    }

    private suspend fun loadPreferences(): DisplayPreferencesDto = answers.read {
        val preferences by connection.api.displayPreferenceApi.getDisplayPreferences(PREFERENCES_ID, connection.userId, CLIENT)
        preferences
    }

    private companion object {
        const val PREFERENCES_ID = "kijkkast"
        const val CLIENT = "kijkkast"
    }
}
