package com.meet11.krono.presentation.contests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meet11.krono.core.ui.UiMessage
import com.meet11.krono.core.ui.tickerFlow
import com.meet11.krono.core.util.toUserMessage
import com.meet11.krono.data.preferences.PreferencesManager
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Overlap
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.findOverlaps
import com.meet11.krono.domain.repository.ContestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Contests that start on the same local date. */
data class AgendaDay(val date: LocalDate, val contests: List<Contest>)

data class ContestsUiState(
    val isLoaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val showPast: Boolean = false,
    /** Empty means every judge. */
    val filter: Set<Platform> = emptySet(),
    val live: List<Contest> = emptyList(),
    val upcoming: List<AgendaDay> = emptyList(),
    val past: List<AgendaDay> = emptyList(),
    val overlaps: Map<String, Overlap> = emptyMap(),
    val leadMinutes: Int = 15,
    val isRefreshing: Boolean = false
) {
    val days: List<AgendaDay> get() = if (showPast) past else upcoming
    fun find(id: String): Contest? =
        live.firstOrNull { it.id == id } ?: (upcoming + past).firstNotNullOfOrNull { d -> d.contests.firstOrNull { it.id == id } }
}

private data class Controls(val filter: Set<Platform> = emptySet(), val showPast: Boolean = false, val refreshing: Boolean = false)

@HiltViewModel
class ContestsViewModel @Inject constructor(
    private val contestRepository: ContestRepository,
    preferences: PreferencesManager
) : ViewModel() {

    private val controls = MutableStateFlow(Controls())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val uiState: StateFlow<ContestsUiState> = combine(
        contestRepository.getContests(),
        controls,
        tickerFlow(),
        preferences.reminderLeadMinutes
    ) { contests, ctl, now, lead ->
        val zone = ZoneId.systemDefault()
        val shown = contests.filter { ctl.filter.isEmpty() || it.platform in ctl.filter }
        fun List<Contest>.byDay() = groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
            .map { (date, list) -> AgendaDay(date, list) }

        ContestsUiState(
            isLoaded = true,
            today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate(),
            showPast = ctl.showPast,
            filter = ctl.filter,
            live = shown.filter { it.isLiveAt(now) }.sortedBy { it.effectiveEndTime },
            upcoming = shown.filter { it.isUpcomingAt(now) }.sortedBy { it.startTime }.byDay(),
            past = shown.filter { it.isFinishedAt(now) }.sortedByDescending { it.startTime }.byDay(),
            // Clashes are judged against every contest, even ones the filter hides.
            overlaps = findOverlaps(contests.filter { !it.isFinishedAt(now) }),
            leadMinutes = lead,
            isRefreshing = ctl.refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContestsUiState())

    fun toggleFilter(platform: Platform) = controls.update {
        val next = if (platform in it.filter) it.filter - platform else it.filter + platform
        it.copy(filter = if (next.size == Platform.contestSources.size) emptySet() else next)
    }

    fun clearFilter() = controls.update { it.copy(filter = emptySet()) }

    fun showPast(past: Boolean) = controls.update { it.copy(showPast = past) }

    fun refresh() {
        if (controls.value.refreshing) return
        viewModelScope.launch {
            controls.update { it.copy(refreshing = true) }
            val result = contestRepository.syncContests()
            controls.update { it.copy(refreshing = false) }
            result.onFailure { messageChannel.send(UiMessage(it.toUserMessage("Couldn't refresh contests."))) }
        }
    }

    fun toggleReminder(contest: Contest) {
        viewModelScope.launch {
            if (!contestRepository.setReminder(contest.id, !contest.reminderSet)) {
                messageChannel.send(UiMessage("Starts too soon for a reminder"))
            }
        }
    }
}
