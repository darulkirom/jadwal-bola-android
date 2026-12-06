package com.darulkirom.jadwalbola

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class StandingsUi(
    val league: String,
    val name: String,
    val loading: Boolean = true,
    val error: String? = null,
    val groups: List<StandingGroup> = emptyList(),
)

data class UiState(
    val date: LocalDate = LocalDate.now(),
    val loading: Boolean = false,
    val error: String? = null,
    val matches: List<Match> = emptyList(),
    val league: String? = null,
    val query: String = "",
    val favorites: Set<String> = emptySet(),
    val reminders: Set<String> = emptySet(),
    val update: UpdateInfo? = null,
    val updating: Boolean = false,
    val standings: StandingsUi? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app: Application get() = getApplication()
    private val prefs = Prefs(application)

    private val _state = MutableStateFlow(
        UiState(favorites = prefs.favorites, reminders = prefs.reminders)
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
        schedulePeriodicSync()
        checkUpdate()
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

    // ------------------------------------------------------------ Klasemen

    fun openStandings(code: String, name: String) {
        _state.update { it.copy(standings = StandingsUi(code, name)) }
        viewModelScope.launch {
            try {
                val g = BolaApi.standings(code)
                _state.update { st ->
                    val cur = st.standings
                    if (cur != null && cur.league == code) st.copy(standings = cur.copy(loading = false, groups = g)) else st
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { st ->
                    val cur = st.standings
                    if (cur != null && cur.league == code) {
                        st.copy(standings = cur.copy(loading = false, error = "Klasemen belum tersedia untuk liga ini"))
                    } else st
                }
            }
        }
    }

    fun closeStandings() = _state.update { it.copy(standings = null) }

    // ------------------------------------------------------------ Favorit & pengingat

    fun toggleFavorite(team: String) {
        val cur = prefs.favorites.toMutableSet()
        val added = cur.add(team)
        if (!added) cur.remove(team)
        prefs.favorites = cur
        _state.update { it.copy(favorites = cur) }
        if (added) {
            autoSchedule(_state.value.matches)
            WorkManager.getInstance(app).enqueue(
                OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Reminders.netConstraint).build()
            )
        }
    }

    fun toggleReminder(m: Match) {
        val id = m.id.toString()
        val rem = prefs.reminders.toMutableSet()
        val muted = prefs.muted.toMutableSet()
        if (id in rem) {
            Reminders.cancel(app, m.id)
            rem.remove(id)
            muted.add(id)
        } else if (Reminders.schedule(app, m)) {
            rem.add(id)
            muted.remove(id)
        }
        prefs.reminders = rem
        prefs.muted = muted
        _state.update { it.copy(reminders = rem) }
    }

    /** Pasang pengingat otomatis untuk laga tim favorit yang sudah termuat. */
    private fun autoSchedule(list: List<Match>) {
        val fav = prefs.favorites
        if (fav.isEmpty()) return
        val muted = prefs.muted
        val rem = prefs.reminders.toMutableSet()
        var changed = false
        for (m in list) {
            if (m.status != "scheduled") continue
            if (m.home !in fav && m.away !in fav) continue
            val id = m.id.toString()
            if (id in muted || id in rem) continue
            if (Reminders.schedule(app, m)) {
                rem.add(id)
                changed = true
            }
        }
        if (changed) {
            prefs.reminders = rem
            _state.update { it.copy(reminders = rem) }
        }
    }

    private fun schedulePeriodicSync() {
        val req = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(Reminders.netConstraint)
            .build()
        WorkManager.getInstance(app)
            .enqueueUniquePeriodicWork("fav-sync", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    // ------------------------------------------------------------ Update dari GitHub Releases

    private fun checkUpdate() {
        viewModelScope.launch {
            val u = runCatching { Updater.check() }.getOrNull()
            if (u != null) _state.update { it.copy(update = u) }
        }
    }

    fun startUpdate() {
        val s = _state.value
        val u = s.update ?: return
        if (s.updating) return
        _state.update { it.copy(updating = true) }
        if (Updater.begin(app, u)) _state.update { it.copy(updating = false) }
    }

    fun onDownloadComplete(id: Long) {
        if (Updater.finish(app, id)) _state.update { it.copy(updating = false) }
    }

    // ------------------------------------------------------------ Muat jadwal

    private fun load(silent: Boolean = false) {
        job?.cancel()
        val d = _state.value.date
        job = viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            try {
                val list = BolaApi.matches(d)
                _state.update { if (it.date == d) it.copy(matches = list, loading = false, error = null) else it }
                autoSchedule(list)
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
