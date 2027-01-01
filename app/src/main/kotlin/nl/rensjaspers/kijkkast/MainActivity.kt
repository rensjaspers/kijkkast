package nl.rensjaspers.kijkkast

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.ui.shell.ShellEvent
import nl.rensjaspers.kijkkast.ui.shell.ShellScreen
import nl.rensjaspers.kijkkast.ui.shell.ShellViewModel
import nl.rensjaspers.kijkkast.ui.theme.KijkkastTheme

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as KijkkastApplication).container }
    private val viewModel: ShellViewModel by viewModels {
        viewModelFactory { initializer { ShellViewModel(container, isVoiceAvailable()) } }
    }
    private val voiceInput = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        spoken?.let(viewModel.search::fillIn)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.events.collect(::handleEvent) } }
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            KijkkastTheme { ShellScreen(viewModel, settings) }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.handleForeground()
    }

    override fun onStop() {
        viewModel.handleBackground()
        super.onStop()
    }

    private fun handleEvent(event: ShellEvent) {
        when (event) {
            ShellEvent.START_VOICE_INPUT -> startVoiceInput()
            ShellEvent.CLOSE_APP -> finish()
        }
    }

    private fun startVoiceInput() {
        try {
            voiceInput.launch(createVoiceIntent())
        } catch (_: ActivityNotFoundException) {
            Log.w("Kijkkast", "Voice input is no longer available")
        }
    }

    private fun isVoiceAvailable(): Boolean = createVoiceIntent().resolveActivity(packageManager) != null

    private fun createVoiceIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "nl-NL")
}
