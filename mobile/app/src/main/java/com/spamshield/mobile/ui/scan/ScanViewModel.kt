package com.spamshield.mobile.ui.scan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spamshield.mobile.data.AppSettings
import com.spamshield.mobile.data.DemoCache
import com.spamshield.mobile.data.JuryUnavailableException
import com.spamshield.mobile.data.JuryResult
import com.spamshield.mobile.data.ScanRepository
import com.spamshield.mobile.data.ScanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val input: String = "",
    val loading: Boolean = false,
    val result: ScanResult? = null,
    val error: String? = null,
)

sealed interface JuryState {
    object Idle : JuryState
    object Loading : JuryState
    data class Done(val result: JuryResult) : JuryState
    data class Failed(val message: String) : JuryState
}

/**
 * Shared by the Scan and Jury screens (and by MainActivity, which feeds it text from the share sheet).
 */
class ScanViewModel(app: Application) : AndroidViewModel(app) {

    val settings = AppSettings(app)
    val repository = ScanRepository(settings, DemoCache(app))

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    private val _jury = MutableStateFlow<JuryState>(JuryState.Idle)
    val jury: StateFlow<JuryState> = _jury.asStateFlow()

    /** Bumped every time text arrives from outside the app so the UI can jump to the Scan tab. */
    private val _sharedTick = MutableStateFlow(0)
    val sharedTick: StateFlow<Int> = _sharedTick.asStateFlow()

    private var scanJob: Job? = null
    private var juryJob: Job? = null

    fun onInputChange(text: String) = _state.update { it.copy(input = text) }

    fun clear() {
        scanJob?.cancel()
        juryJob?.cancel()
        _state.value = ScanUiState()
        _jury.value = JuryState.Idle
    }

    /** Called by MainActivity for ACTION_SEND / ACTION_PROCESS_TEXT. Scans immediately. */
    fun receiveSharedText(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        _state.update { it.copy(input = trimmed) }
        _sharedTick.update { it + 1 }
        scan()
    }

    fun scan() {
        val text = _state.value.input.trim()
        if (text.isEmpty()) {
            _state.update { it.copy(error = "Paste or type a message first.") }
            return
        }
        scanJob?.cancel()
        juryJob?.cancel()
        _jury.value = JuryState.Idle
        _state.update { it.copy(loading = true, error = null, result = null) }
        scanJob = viewModelScope.launch {
            try {
                val result = repository.scan(text)
                _state.update { it.copy(loading = false, result = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = friendlyError(e)) }
            }
        }
    }

    /** Fetches all ten model votes for the message that was just scanned. */
    fun convene() {
        val text = _state.value.result?.text ?: return
        if (_jury.value is JuryState.Loading) return
        _jury.value = JuryState.Loading
        juryJob = viewModelScope.launch {
            _jury.value = try {
                JuryState.Done(repository.jury(text))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                JuryState.Failed(friendlyError(e))
            }
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is JuryUnavailableException -> e.message ?: "The jury is unavailable."
        is java.net.UnknownHostException,
        is java.net.ConnectException,
        is java.net.SocketTimeoutException ->
            "Can't reach the SpamShield server. Check Wi-Fi or the server URL on the About tab."
        else -> e.message ?: "Something went wrong."
    }
}
