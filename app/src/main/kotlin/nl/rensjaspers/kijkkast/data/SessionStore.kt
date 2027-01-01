package nl.rensjaspers.kijkkast.data

import android.content.SharedPreferences
import androidx.core.content.edit

data class Session(val serverUrl: String, val accessToken: String, val userId: String, val userName: String)

class SessionStore(private val preferences: SharedPreferences) {
    fun load(): Session? {
        val serverUrl = preferences.getString(SERVER_URL, null) ?: return null
        val accessToken = preferences.getString(ACCESS_TOKEN, null) ?: return null
        val userId = preferences.getString(USER_ID, null) ?: return null
        return Session(serverUrl, accessToken, userId, preferences.getString(USER_NAME, null).orEmpty())
    }

    fun save(session: Session) = preferences.edit {
        putString(SERVER_URL, session.serverUrl)
        putString(ACCESS_TOKEN, session.accessToken)
        putString(USER_ID, session.userId)
        putString(USER_NAME, session.userName)
    }

    fun clear() = preferences.edit {
        remove(ACCESS_TOKEN)
        remove(USER_ID)
        remove(USER_NAME)
    }

    fun loadServerUrl(): String? = preferences.getString(SERVER_URL, null)

    private companion object {
        const val SERVER_URL = "serverUrl"
        const val ACCESS_TOKEN = "accessToken"
        const val USER_ID = "userId"
        const val USER_NAME = "userName"
    }
}
