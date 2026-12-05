package com.darulkirom.jadwalbola

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class UiState(
    val date: LocalDate = LocalDate.now(),
    val loading: Boolean = false,
    val error: String? = null,
    val matches: List<Match> = emptyList(),
    val league: String? = null,
    val query: String = "",
)

class MainViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
        // Auto-refresh tiap 60 dtk saat melihat hari ini dan ada laga live.
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                val s = _state.value
                if (s.date == LocalDate.now() && s.matches.any { it.isLive }) load(silent = true)
            }
        }
    }

    fun setDate(d: LocalDate) {
        if (d == _state.value.date) return
        _state.update { it.copy(date = d, matches = emptyList(), league = null, error = null) }
        load()
    }

    fun setLeague(code: String?) = _state.update { it.copy(league = code) }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }

    fun refresh() = load()

    private fun load(silent: Boolean = false) {
        job?.cancel()
        val d = _state.value.date
        job = viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            try {
                val list = BolaApi.matches(d)
                _state.update { if (it.date == d) it.copy(matches = list, loading = false, error = null) else it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = if (silent) it.error else (e.message ?: "Gagal memuat jadwal"),
                    )
                }
            }
        }
    }
}
