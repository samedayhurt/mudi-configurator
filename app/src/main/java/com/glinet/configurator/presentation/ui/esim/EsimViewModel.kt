package com.glinet.configurator.presentation.ui.esim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glinet.configurator.core.router.EsimAction
import com.glinet.configurator.core.router.EsimCard
import com.glinet.configurator.core.router.RouterScript
import com.glinet.configurator.presentation.ui.components.LineType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class EsimState(
    val card: EsimCard? = null,
    val code: String = "",
    val confirmation: String = "",
    /** The last download failed because of the server's certificate. */
    val offerUnverified: Boolean = false,
    val acceptUnverified: Boolean = false,
    val busy: Boolean = false,
    /** What the router reports about the current or last action. */
    val messages: List<Pair<String, LineType>> = emptyList()
)

/** Manages the eSIM card in the router's SIM slot. */
@HiltViewModel
class EsimViewModel @Inject constructor(private val script: RouterScript) : ViewModel() {

    private val _uiState = MutableStateFlow(EsimState())
    val uiState: StateFlow<EsimState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun setCode(code: String) = _uiState.update { it.copy(code = code) }
    fun setConfirmation(code: String) = _uiState.update { it.copy(confirmation = code) }
    fun setAcceptUnverified(accept: Boolean) = _uiState.update { it.copy(acceptUnverified = accept) }

    fun refresh() = run(null)

    fun add() = with(_uiState.value) { run(EsimAction.Add(code, confirmation, offerUnverified && acceptUnverified)) }

    fun sync() = with(_uiState.value) { run(EsimAction.Sync(offerUnverified && acceptUnverified)) }

    /** Performs [action], if any, and then reads the card again. */
    fun run(action: EsimAction?) {
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true, messages = emptyList()) }
        viewModelScope.launch {
            try {
                if (action != null) {
                    withContext(Dispatchers.IO) { script.esim(action, ::report) }
                    if (action is EsimAction.Add) {
                        _uiState.update {
                            it.copy(code = "", confirmation = "", offerUnverified = false, acceptUnverified = false)
                        }
                    }
                }
            } catch (e: Exception) {
                failed(e)
            }
            try {
                // Also after a failure, as part of the change may have been made.
                val card = withContext(Dispatchers.IO) { script.readEsimCard(::reportProblem) }
                _uiState.update { it.copy(card = card) }
            } catch (e: Exception) {
                _uiState.update { it.copy(card = null) }
                failed(e)
            }
            _uiState.update { it.copy(busy = false) }
        }
    }

    private fun reportProblem(line: String) {
        if (line.startsWith("[fail] ")) report(line)
    }

    private fun report(line: String) {
        val (text, type) = RouterScript.classify(line)
        // Leave out the package manager's chatter and lines meant for programs.
        if (type == LineType.OUTPUT || type == LineType.COMMAND) return
        _uiState.update {
            // Progress counts up in place.
            val earlier = if (text.startsWith(PROGRESS)) it.messages.filterNot { (old, _) -> old.startsWith(PROGRESS) } else it.messages
            it.copy(
                messages = (earlier + (text.substringBefore(UNVERIFIED_HINT) to type)).distinct(),
                offerUnverified = it.offerUnverified || UNVERIFIED_HINT in text
            )
        }
    }

    /** The script has normally said what went wrong already; a lost connection has not. */
    private fun failed(e: Exception) = _uiState.update {
        if (it.messages.any { (_, type) -> type == LineType.ERROR }) it
        else it.copy(messages = it.messages + ((e.message ?: "Lost the connection to the router") to LineType.ERROR))
    }

    private companion object {
        const val PROGRESS = "Installing: "

        /** How the script's message goes on for people who use it from a computer. */
        const val UNVERIFIED_HINT = ". ESIM_UNVERIFIED=1"
    }
}
