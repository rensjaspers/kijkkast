package nl.rensjaspers.kijkkast.ui.login

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.JellyfinConnection
import nl.rensjaspers.kijkkast.data.QuickConnectTicket
import nl.rensjaspers.kijkkast.data.ServerUrlParser
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException

enum class LoginError { SERVER_UNREACHABLE, WRONG_PASSWORD, CODE_EXPIRED, INVALID_ADDRESS }

data class LoginState(val serverUrl: String, val code: String? = null, val isBusy: Boolean = false, val error: LoginError? = null)

class LoginPresenter(private val scope: CoroutineScope, private val connection: JellyfinConnection, initialServerUrl: String) {
    private val urls = ServerUrlParser()
    private val mutableState = MutableStateFlow(LoginState(initialServerUrl))
    private val isVisible = MutableStateFlow(true)
    private var attempt: Job? = null
    val state: StateFlow<LoginState> = mutableState.asStateFlow()

    init {
        if (initialServerUrl.isNotEmpty()) {
            requestCode(initialServerUrl)
        }
    }

    fun pause() {
        isVisible.value = false
    }

    fun resume() {
        isVisible.value = true
    }

    fun requestCode(serverUrl: String) = startAttempt(serverUrl) { url ->
        val ticket = connection.requestQuickConnect(url)
        mutableState.update { it.copy(code = ticket.code, isBusy = false) }
        awaitApproval(ticket)
    }

    fun logIn(serverUrl: String, userName: String, password: String) = startAttempt(serverUrl) { url ->
        connection.logIn(url, userName, password)
    }

    private fun startAttempt(serverUrl: String, connect: suspend (String) -> Unit) {
        attempt?.cancel()
        val url = urls.parse(serverUrl)
        if (url == null) {
            mutableState.value = LoginState(serverUrl, error = LoginError.INVALID_ADDRESS)
            return
        }
        mutableState.value = LoginState(url, isBusy = true)
        attempt = scope.launch { connectSafely { connect(url) } }
    }

    private suspend fun connectSafely(connect: suspend () -> Unit) {
        try {
            connect()
        } catch (error: ApiClientException) {
            mutableState.update { it.copy(isBusy = false, error = findError(error, it)) }
        }
    }

    private suspend fun awaitApproval(ticket: QuickConnectTicket) {
        while (!connection.finishQuickConnect(ticket)) {
            delay(POLL_INTERVAL_MS)
            isVisible.first { it }
        }
    }

    private fun findError(error: ApiClientException, state: LoginState): LoginError = when {
        error !is InvalidStatusException -> LoginError.SERVER_UNREACHABLE
        state.code != null -> LoginError.CODE_EXPIRED
        else -> LoginError.WRONG_PASSWORD
    }

    private companion object {
        const val POLL_INTERVAL_MS = 2_000L
    }
}
