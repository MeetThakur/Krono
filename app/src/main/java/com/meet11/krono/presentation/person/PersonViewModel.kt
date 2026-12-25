package com.meet11.krono.presentation.person

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meet11.krono.domain.model.Duel
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.repository.ProfileRepository
import com.meet11.krono.domain.repository.RivalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PersonUiState(
    val isLoaded: Boolean = false,
    /** null after loading means they were removed. */
    val person: PersonDetail? = null,
    val history: List<RatingPoint>? = null,
    /** Your record against them; only for rivals on a judge you're also on. */
    val duel: Duel? = null
)

data class PersonDetail(
    val id: String,
    val platform: Platform,
    val username: String,
    val displayName: String?,
    val avatar: String?,
    val rating: Int?,
    val maxRating: Int?,
    val rank: String?,
    val problemsSolved: Int,
    val totalContests: Int,
    val isMe: Boolean,
    val isMain: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PersonViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val profiles: ProfileRepository,
    private val rivals: RivalRepository
) : ViewModel() {

    private val routeId: String = checkNotNull(savedState[ARG_ID])
    private val isRival = routeId.startsWith(RIVAL_PREFIX)
    private val id = routeId.removePrefix(RIVAL_PREFIX)

    val uiState: StateFlow<PersonUiState> = combine(profiles.getProfiles(), rivals.getRivals()) { mine, theirs ->
        val detail = if (isRival) {
            theirs.firstOrNull { it.id == id }?.let {
                PersonDetail(it.id, it.platform, it.username, it.displayName, it.avatar, it.rating, it.maxRating, it.rank, it.problemsSolved, it.totalContests, isMe = false, isMain = false)
            }
        } else {
            mine.firstOrNull { it.id == id }?.let {
                PersonDetail(it.id, it.platform, it.username, it.displayName, it.avatar, it.rating, it.maxRating, it.rank, it.problemsSolved, it.totalContests, isMe = true, isMain = mine.first().id == it.id)
            }
        }
        detail to (if (isRival) mine.firstOrNull { it.platform == detail?.platform } else null)
    }.flatMapLatest { (detail, me) ->
        if (detail == null) return@flatMapLatest flowOf(PersonUiState(isLoaded = true))
        combine(
            profiles.observeHistory(detail.platform, detail.username),
            if (me != null) profiles.observeHistory(me.platform, me.username) else flowOf(null)
        ) { theirs, mine ->
            PersonUiState(
                isLoaded = true,
                person = detail,
                history = theirs,
                duel = if (mine != null && theirs != null) Duel.between(mine, theirs).takeIf { it.shared.isNotEmpty() } else null
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonUiState())

    fun makeMain() { viewModelScope.launch { profiles.makeMain(id) } }

    fun remove(onDone: () -> Unit) {
        viewModelScope.launch {
            if (isRival) rivals.deleteRival(id) else profiles.deleteProfile(id)
            onDone()
        }
    }

    companion object {
        const val ARG_ID = "id"
        const val RIVAL_PREFIX = "rival:"
    }
}
