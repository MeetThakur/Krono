package com.meet11.krono.presentation.standings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meet11.krono.core.ui.UiMessage
import com.meet11.krono.core.util.toUserMessage
import com.meet11.krono.domain.model.Duel
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.Rival
import com.meet11.krono.domain.repository.ProfileRepository
import com.meet11.krono.domain.repository.RivalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One person in the standings, you or a rival. */
data class Person(
    val id: String,
    val platform: Platform,
    val username: String,
    val avatar: String?,
    val rating: Int?,
    val problemsSolved: Int,
    val isMe: Boolean,
    val history: List<RatingPoint> = emptyList()
) {
    val isRated: Boolean get() = (rating ?: 0) > 0
}

fun Profile.toPerson() = Person(id, platform, username, avatar, rating, problemsSolved, isMe = true)
fun Rival.toPerson() = Person(id, platform, username, avatar, rating, problemsSolved, isMe = false)

/** Route key. Your profile and a rival can share a database id when you track yourself. */
val Person.routeId: String get() = if (isMe) id else "rival:$id"

data class StandingsUiState(
    val isLoaded: Boolean = false,
    val platform: Platform = Platform.CODEFORCES,
    /** Rated first by rating, then unrated by problems solved. */
    val people: List<Person> = emptyList(),
    val me: Person? = null,
    val opponent: Person? = null,
    val duel: Duel? = null,
    val isRefreshing: Boolean = false
) {
    val rivals: List<Person> get() = people.filter { !it.isMe }
}

private data class Selection(val platform: Platform? = null, val rivalId: String? = null, val refreshing: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StandingsViewModel @Inject constructor(
    private val rivalRepository: RivalRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val selection = MutableStateFlow(Selection())
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()
    private val _addError = MutableStateFlow<String?>(null)
    val addError: StateFlow<String?> = _addError.asStateFlow()

    private val everyone = combine(profileRepository.getProfiles(), rivalRepository.getRivals()) { profiles, rivals ->
        profiles.map { it.toPerson() } + rivals.map { it.toPerson() }
    }.flatMapLatest { people ->
        if (people.isEmpty()) flowOf(emptyList())
        else combine(people.map { p -> profileRepository.observeHistory(p.platform, p.username).map { p.copy(history = it.orEmpty()) } }) { it.toList() }
    }

    val uiState: StateFlow<StandingsUiState> = combine(everyone, selection) { all, sel ->
        // Open on a judge the user actually has people on.
        val platform = sel.platform
            ?: all.firstOrNull { !it.isMe }?.platform
            ?: all.firstOrNull()?.platform
            ?: Platform.CODEFORCES
        val people = all.filter { it.platform == platform }
            // Two of your own accounts on one judge would both claim to be "you"; the first in your order is.
            .let { list -> list.filter { !it.isMe } + listOfNotNull(list.firstOrNull { it.isMe }) }
            .sortedWith(compareByDescending<Person> { it.isRated }.thenByDescending { if (it.isRated) it.rating else it.problemsSolved })
        val me = people.firstOrNull { it.isMe }
        val rivals = people.filter { !it.isMe }
        // The most useful comparison by default is the person just ahead of you.
        val opponent = rivals.firstOrNull { it.id == sel.rivalId }
            ?: rivals.lastOrNull { (it.rating ?: 0) >= (me?.rating ?: 0) }
            ?: rivals.firstOrNull()
        StandingsUiState(
            isLoaded = true,
            platform = platform,
            people = people,
            me = me,
            opponent = opponent,
            duel = if (me != null && opponent != null) Duel.between(me.history, opponent.history) else null,
            isRefreshing = sel.refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StandingsUiState())

    private var checkedAt = 0L

    /** Standings came on screen. Rivals only ever refreshed on a manual pull before, so they quietly went stale. */
    fun onShown() {
        val now = System.currentTimeMillis()
        if (now - checkedAt < RECHECK_MS) return
        checkedAt = now
        viewModelScope.launch { if (rivalRepository.needsRefresh(STALE_MS)) rivalRepository.refreshRivals() }
    }

    fun selectPlatform(platform: Platform) { selection.value = selection.value.copy(platform = platform, rivalId = null) }

    fun selectRival(person: Person) { if (!person.isMe) selection.value = selection.value.copy(platform = person.platform, rivalId = person.id) }

    fun refresh() {
        if (selection.value.refreshing) return
        viewModelScope.launch {
            selection.value = selection.value.copy(refreshing = true)
            val rivals = async { rivalRepository.refreshRivals() }
            val profiles = async { profileRepository.refreshProfiles() }
            val failure = rivals.await().exceptionOrNull() ?: profiles.await().exceptionOrNull()
            selection.value = selection.value.copy(refreshing = false)
            if (failure != null) messageChannel.send(UiMessage(failure.toUserMessage("Couldn't refresh standings. Showing saved data.")))
        }
    }

    fun addRival(platform: Platform, handle: String, onSuccess: () -> Unit) {
        if (_isAdding.value) return
        viewModelScope.launch {
            _isAdding.value = true
            _addError.value = null
            rivalRepository.addRival(platform, handle)
                .onSuccess {
                    selection.value = selection.value.copy(platform = platform, rivalId = it.id)
                    onSuccess()
                }
                .onFailure { _addError.value = it.toUserMessage("Couldn't add that rival. Try again.") }
            _isAdding.value = false
        }
    }

    fun clearAddError() { _addError.value = null }

    private companion object {
        const val STALE_MS = 60 * 60 * 1000L
        const val RECHECK_MS = 10 * 60 * 1000L
    }
}
