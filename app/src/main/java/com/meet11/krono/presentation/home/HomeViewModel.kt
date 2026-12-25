package com.meet11.krono.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meet11.krono.data.preferences.PreferencesManager
import com.meet11.krono.domain.model.Overlap
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.findOverlaps
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import com.meet11.krono.core.ui.UiMessage
import com.meet11.krono.core.ui.tickerFlow
import com.meet11.krono.core.util.toUserMessage
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.DailyGoal
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Potd
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.repository.ContestRepository
import com.meet11.krono.domain.repository.ProfileRepository
import com.meet11.krono.domain.repository.StreakRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A connected profile with whatever history is cached for it; null while none has been fetched yet. */
data class ProfileCard(val profile: Profile, val history: List<RatingPoint>?)

/** Lets an empty schedule say why it's empty: still asking, couldn't ask, or genuinely nothing on. */
enum class SyncState { RUNNING, OK, FAILED }

data class HomeUiState(
    val isLoaded: Boolean = false,
    val profiles: List<ProfileCard> = emptyList(),
    val practice: DailyGoal = DailyGoal(0, 0, 2, 0, false, 0f),
    val live: List<Contest> = emptyList(),
    val next: Contest? = null,
    val upcoming: List<Contest> = emptyList(),
    val overlaps: Map<String, Overlap> = emptyMap(),
    val leadMinutes: Int = 15,
    val potd: Potd? = null,
    val isPotdLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val sync: SyncState = SyncState.RUNNING
) {
    /** What the top of the screen is about: a running contest beats the next one. */
    val hero: Contest? get() = live.firstOrNull() ?: next
}

private data class Transient(
    val potd: Potd? = null,
    val potdLoading: Boolean = true,
    val refreshing: Boolean = false,
    val sync: SyncState = SyncState.RUNNING
)

private data class Schedule(val live: List<Contest>, val next: Contest?, val upcoming: List<Contest>, val overlaps: Map<String, Overlap>)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val streakRepository: StreakRepository,
    private val contestRepository: ContestRepository,
    preferences: PreferencesManager
) : ViewModel() {

    private val transient = MutableStateFlow(Transient())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val _isAddingProfile = MutableStateFlow(false)
    val isAddingProfile: StateFlow<Boolean> = _isAddingProfile.asStateFlow()

    private val _addError = MutableStateFlow<String?>(null)
    val addError: StateFlow<String?> = _addError.asStateFlow()

    private val schedule = combine(contestRepository.getContests(), tickerFlow()) { contests, now ->
        val active = contests.filter { !it.isFinishedAt(now) }.sortedBy { it.startTime }
        // Week-long marathons are always "live"; the soonest to finish is the one that needs attention.
        val live = active.filter { it.isLiveAt(now) }.sortedBy { it.effectiveEndTime }
        val upcoming = active.filter { it.isUpcomingAt(now) }
        val rest = if (live.isEmpty()) upcoming.drop(1) else upcoming
        Schedule(live, upcoming.firstOrNull(), rest.take(3), findOverlaps(active))
    }.distinctUntilChanged()

    private val cards = profileRepository.getProfiles().flatMapLatest { profiles ->
        if (profiles.isEmpty()) flowOf(emptyList())
        else combine(profiles.map { p -> profileRepository.observeHistory(p.platform, p.username).map { ProfileCard(p, it) } }) { it.toList() }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        cards,
        streakRepository.getDailyGoal(),
        schedule,
        transient,
        preferences.reminderLeadMinutes
    ) { profiles, practice, s, t, lead ->
        HomeUiState(
            isLoaded = true,
            profiles = profiles,
            practice = practice,
            live = s.live,
            next = s.next,
            upcoming = s.upcoming,
            overlaps = s.overlaps,
            leadMinutes = lead,
            potd = t.potd,
            isPotdLoading = t.potdLoading,
            isRefreshing = t.refreshing,
            sync = t.sync
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private var refreshJob: Job? = null

    private var refreshedAt = 0L

    /** Home came on screen: load, or reload if the app sat in the background or a new problem of the day is out. */
    fun onShown() {
        val now = System.currentTimeMillis()
        // The problem of the day changes at midnight UTC.
        if (now - refreshedAt > STALE_MS || now / DAY_MS != refreshedAt / DAY_MS) refresh(userInitiated = false)
    }

    /** Pull-to-refresh and first load. Background loads stay quiet. */
    fun refresh(userInitiated: Boolean = true) {
        if (refreshJob?.isActive == true) {
            transient.update { it.copy(refreshing = it.refreshing || userInitiated) }
            return
        }
        refreshedAt = System.currentTimeMillis()
        refreshJob = viewModelScope.launch {
            transient.update { it.copy(refreshing = userInitiated, sync = SyncState.RUNNING) }
            val profilesJob = async {
                if (userInitiated || profileRepository.needsRefresh(STALE_MS)) profileRepository.refreshProfiles() else Result.success(Unit)
            }
            val contestsJob = async { contestRepository.syncContests() }
            val potdJob = async { fetchPotd() }

            val contests = contestsJob.await()
            if (contests.isFailure) refreshedAt = 0L // Offline: try again as soon as they come back.
            transient.update { it.copy(sync = if (contests.isSuccess) SyncState.OK else SyncState.FAILED) }
            val profiles = profilesJob.await()
            potdJob.await()
            transient.update { it.copy(refreshing = false) }

            val failure = contests.exceptionOrNull() ?: profiles.exceptionOrNull()
            if (failure != null && userInitiated) {
                messageChannel.send(UiMessage(failure.toUserMessage("Couldn't refresh. Showing saved data.")))
            }
        }
    }

    private suspend fun fetchPotd() {
        transient.update { it.copy(potdLoading = true) }
        val potd = profileRepository.getLeetCodePotd().getOrNull()
        transient.update { it.copy(potd = potd ?: it.potd, potdLoading = false) }
    }

    fun recordManualSolve() {
        val day = java.time.LocalDate.now().toString()
        viewModelScope.launch {
            streakRepository.recordManualSolve(day)
            messageChannel.send(UiMessage("Solve logged", actionLabel = "Undo", onAction = { undoSolve(day) }))
        }
    }

    private fun undoSolve(day: String) {
        viewModelScope.launch { streakRepository.undoManualSolve(day) }
    }

    fun setDailyGoalTarget(target: Int) {
        viewModelScope.launch { streakRepository.setDailyGoalTarget(target) }
    }

    fun addProfile(platform: Platform, handle: String, onSuccess: () -> Unit) {
        if (_isAddingProfile.value) return
        viewModelScope.launch {
            _isAddingProfile.value = true
            _addError.value = null
            profileRepository.addProfile(platform, handle)
                .onSuccess {
                    onSuccess()
                    messageChannel.send(UiMessage("${it.username} added"))
                }
                .onFailure { _addError.value = it.toUserMessage("Couldn't add that profile. Try again.") }
            _isAddingProfile.value = false
        }
    }

    fun clearAddError() { _addError.value = null }

    fun toggleReminder(contest: Contest) {
        viewModelScope.launch {
            val enable = !contest.reminderSet
            val ok = contestRepository.setReminder(contest.id, enable)
            when {
                !ok -> messageChannel.send(UiMessage("Starts too soon for a reminder"))
            }
        }
    }

    private companion object {
        const val STALE_MS = 30 * 60 * 1000L
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}

