package nl.rensjaspers.kijkkast.data

import org.jellyfin.sdk.api.client.extensions.displayPreferenceApi
import org.jellyfin.sdk.model.api.DisplayPreferencesDto

class PreferencesGateway(private val connection: JellyfinConnection) : PreferencesStorage {
    private val answers = AnswerGuard()

    override suspend fun load(): Map<String, String?> = loadPreferences().customPrefs

    override suspend fun update(change: (Map<String, String?>) -> Map<String, String>) {
        val current = loadPreferences()
        val changed = current.copy(customPrefs = current.customPrefs + change(current.customPrefs))
        connection.api.displayPreferenceApi.updateDisplayPreferences(PREFERENCES_ID, connection.userId, CLIENT, changed)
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
