package nl.rensjaspers.kijkkast.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.rensjaspers.kijkkast.domain.LeftPlayback

class LeftPlaybackStore(private val preferences: SharedPreferences) {
    private val json = Json { ignoreUnknownKeys = true }

    fun save(left: LeftPlayback) = preferences.edit { putString(LEFT, json.encodeToString(left)) }

    fun take(): LeftPlayback? {
        val stored = preferences.getString(LEFT, null) ?: return null
        clear()
        return decode(stored)?.takeIf { it.isRecent(System.currentTimeMillis()) }
    }

    fun clear() = preferences.edit { remove(LEFT) }

    private fun decode(stored: String): LeftPlayback? {
        return try {
            json.decodeFromString<LeftPlayback>(stored)
        } catch (_: SerializationException) {
            null
        }
    }

    private companion object {
        const val LEFT = "left"
    }
}
