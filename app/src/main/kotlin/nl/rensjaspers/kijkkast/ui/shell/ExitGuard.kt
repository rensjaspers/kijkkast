package nl.rensjaspers.kijkkast.ui.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExitGuard(private val scope: CoroutineScope, private val state: MutableStateFlow<ShellState>, private val closeApp: () -> Unit) {
    private var hint: Job? = null

    fun leaveApp() {
        if (state.value.isExitHintVisible) {
            closeApp()
            return
        }
        showHint(true)
        hint?.cancel()
        hint = scope.launch {
            delay(EXIT_HINT_MS)
            showHint(false)
        }
    }

    private fun showHint(isVisible: Boolean) = state.update { it.copy(isExitHintVisible = isVisible) }

    private companion object {
        const val EXIT_HINT_MS = 3_000L
    }
}
