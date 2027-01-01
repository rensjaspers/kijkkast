package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.jellyfin.sdk.Jellyfin
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.extensions.authenticationApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.model.api.AuthenticateUserByName
import org.jellyfin.sdk.model.api.AuthenticationResult
import org.jellyfin.sdk.model.api.QuickConnectDto
import java.util.UUID

data class QuickConnectTicket(val serverUrl: String, val code: String, val secret: String)

class JellyfinConnection(
    private val jellyfin: Jellyfin,
    private val sessionStore: SessionStore,
    private val applicationScope: CoroutineScope,
) {
    val api: ApiClient = SessionApiClient(jellyfin.createApi(), ::endRejectedSession)
    private val answers = AnswerGuard()
    private val mutableSession = MutableStateFlow(sessionStore.load())
    val session: StateFlow<Session?> = mutableSession.asStateFlow()

    init {
        session.value?.let { api.update(it.serverUrl, it.accessToken) }
    }

    val userId: UUID get() = UUID.fromString(session.value?.userId ?: throw ApiClientException("No active session"))

    suspend fun logIn(serverUrl: String, userName: String, password: String) = answers.read {
        connect(serverUrl)
        val result by api.authenticationApi.authenticateUserByName(AuthenticateUserByName(userName, password))
        startSession(serverUrl, result)
    }

    suspend fun requestQuickConnect(serverUrl: String): QuickConnectTicket = answers.read {
        connect(serverUrl)
        val result by api.authenticationApi.initiateQuickConnect()
        QuickConnectTicket(serverUrl, result.code, result.secret)
    }

    suspend fun finishQuickConnect(ticket: QuickConnectTicket): Boolean = answers.read {
        val state by api.authenticationApi.getQuickConnectState(ticket.secret)
        if (!state.authenticated) {
            return@read false
        }
        val result by api.authenticationApi.authenticateWithQuickConnect(QuickConnectDto(ticket.secret))
        startSession(ticket.serverUrl, result)
        true
    }

    fun logOut() {
        session.value?.let(::revokeToken)
        endSession()
    }

    private fun endRejectedSession(token: String) {
        if (session.value?.accessToken == token) {
            endSession()
        }
    }

    private fun endSession() {
        sessionStore.clear()
        api.update(api.baseUrl, null)
        mutableSession.value = null
    }

    private fun revokeToken(ended: Session) {
        val client = SessionApiClient(jellyfin.createApi(ended.serverUrl, ended.accessToken)) {}
        applicationScope.launch {
            try {
                client.sessionApi.reportSessionEnded()
            } catch (_: ApiClientException) {
                return@launch
            }
        }
    }

    private fun connect(serverUrl: String) = api.update(serverUrl, null)

    private fun startSession(serverUrl: String, result: AuthenticationResult) {
        val user = result.user ?: throw InvalidContentException("No user in the login answer")
        val accessToken = result.accessToken ?: throw InvalidContentException("No token in the login answer")
        val session = Session(serverUrl, accessToken, user.id.toString(), user.name.orEmpty())
        api.update(session.serverUrl, session.accessToken)
        sessionStore.save(session)
        mutableSession.value = session
    }
}
