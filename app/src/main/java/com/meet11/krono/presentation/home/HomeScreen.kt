package com.meet11.krono.presentation.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meet11.krono.core.designsystem.EmptyNote
import com.meet11.krono.core.designsystem.Gutter
import com.meet11.krono.core.designsystem.JudgeTile
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.designsystem.Meter
import com.meet11.krono.core.designsystem.PracticeGrid
import com.meet11.krono.core.designsystem.ScreenHeader
import com.meet11.krono.core.designsystem.SectionTitle
import com.meet11.krono.core.designsystem.Skeleton
import com.meet11.krono.core.designsystem.StatusBarScrim
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.openUrl
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.ui.CollectMessages
import com.meet11.krono.core.ui.rememberNotificationGate
import com.meet11.krono.core.util.formatCountdownShort
import com.meet11.krono.core.util.rememberNow
import com.meet11.krono.core.util.rememberTimeFormatter
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.DailyGoal
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Potd
import com.meet11.krono.domain.model.currentStreak
import com.meet11.krono.presentation.common.AddHandleSheet
import com.meet11.krono.presentation.common.ContestRow
import com.meet11.krono.presentation.common.ContestSheet
import com.meet11.krono.presentation.common.GoalSheet
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
    onOpenContests: () -> Unit,
    onOpenPerson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isAdding by viewModel.isAddingProfile.collectAsStateWithLifecycle()
    val addError by viewModel.addError.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    LifecycleStartEffect(viewModel) { viewModel.onShown(); onStopOrDispose { } }

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showGoal by rememberSaveable { mutableStateOf(false) }
    var openContestId by rememberSaveable { mutableStateOf<String?>(null) }

    val gate = rememberNotificationGate(onBlocked = { openContestId = null })
    val toggle: (Contest) -> Unit = { contest -> gate(!contest.reminderSet) { viewModel.toggleReminder(contest) } }
    val haptics = rememberHaptics()

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { haptics.tap(); viewModel.refresh() },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LocalBottomSpace.current + 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "header") {
                ScreenHeader(rememberTimeFormatter().weekday(LocalDate.now()), Modifier.statusBarsPadding()) {
                    if (state.profiles.isNotEmpty()) KIconButton(KronoIcons.Plus, "Add a profile", { showAdd = true })
                    KIconButton(KronoIcons.Settings, "Settings", onOpenSettings)
                }
            }

            item(key = "profiles") {
                when {
                    !state.isLoaded -> CarouselSkeleton()
                    state.profiles.isEmpty() -> FirstCard(onAdd = { showAdd = true })
                    else -> ProfileCarousel(state.profiles, onOpenPerson)
                }
            }

            item(key = "next") {
                Column(Modifier.content()) {
                    SectionTitle("Up next", action = "All", actionLabel = "See all contests", onAction = onOpenContests)
                    UpNext(state, onOpen = { openContestId = it.id }, onToggleReminder = toggle)
                }
            }

            item(key = "practice") {
                if (state.isLoaded) Practice(state.practice, viewModel::recordManualSolve, onChangeGoal = { showGoal = true }, Modifier.content().padding(top = 18.dp))
            }

            val potd = state.potd
            if (potd != null || state.isPotdLoading) item(key = "potd") {
                Column(Modifier.content().padding(top = 18.dp)) {
                    SectionTitle("Problem of the day")
                    DailyProblem(potd)
                }
            }
        }
    }

    StatusBarScrim()

    if (showAdd) {
        AddHandleSheet(
            title = "Add a profile",
            hint = "Your",
            confirmLabel = "Add",
            isLoading = isAdding,
            error = addError,
            onEdit = viewModel::clearAddError,
            onDismiss = { showAdd = false; viewModel.clearAddError() },
            onConfirm = { platform, handle -> viewModel.addProfile(platform, handle) { showAdd = false } }
        )
    }
    if (showGoal) {
        GoalSheet(
            currentTarget = state.practice.targetProblems,
            onDismiss = { showGoal = false },
            onSelect = { viewModel.setDailyGoalTarget(it); showGoal = false }
        )
    }
    val open = openContestId?.let { id -> (state.live + listOfNotNull(state.next) + state.upcoming).firstOrNull { it.id == id } }
    if (open != null) {
        ContestSheet(open, state.overlaps[open.id], state.leadMinutes, onToggleReminder = { toggle(open) }, onDismiss = { openContestId = null })
    }
}

/** The next few contests on any judge. The clock only shows up once a contest is close enough to matter. */
@Composable
private fun UpNext(state: HomeUiState, onOpen: (Contest) -> Unit, onToggleReminder: (Contest) -> Unit) {
    val hero = state.hero
    if (hero == null) {
        EmptyNote(
            title = when (state.sync) {
                SyncState.RUNNING -> "Checking the judges"
                SyncState.FAILED -> "You\u2019re offline"
                SyncState.OK -> "Nothing scheduled"
            },
            message = when (state.sync) {
                SyncState.RUNNING -> "Codeforces, LeetCode, CodeChef and AtCoder."
                SyncState.FAILED -> "Krono couldn\u2019t reach any judge. Pull down to try again."
                SyncState.OK -> "No judge has announced a round yet. Pull down to check again."
            }
        )
        return
    }
    val now by rememberNow(1_000L)
    val fmt = rememberTimeFormatter()
    KBox {
        (listOf(hero) + state.upcoming).forEach { contest ->
            key(contest.id) {
                val live = contest.isLiveAt(now)
                val wait = contest.startTime - now
                ContestRow(
                    contest = contest,
                    time = when {
                        live -> "Live, ends in ${formatCountdownShort(contest.effectiveEndTime - now)}"
                        wait < SOON_MS -> "Starts in ${formatCountdownShort(wait)}"
                        else -> fmt.dayAndTime(contest.startTime)
                    },
                    timeColor = if (live) Krono.colors.good else Krono.colors.inkSoft,
                    overlap = state.overlaps[contest.id],
                    onClick = { onOpen(contest) },
                    onToggleReminder = if (live) null else ({ onToggleReminder(contest) })
                )
            }
        }
    }
}

private const val SOON_MS = 60 * 60_000L

@Composable
private fun Practice(practice: DailyGoal, onLog: () -> Unit, onChangeGoal: () -> Unit, modifier: Modifier = Modifier) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    val fmt = rememberTimeFormatter()
    val today = remember(practice) { LocalDate.now() }
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    Column(modifier) {
        SectionTitle("Practice", action = "Goal: ${practice.targetProblems} a day", actionLabel = "Change daily goal", onAction = onChangeGoal)
        KBox(padding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (practice.currentStreak == 1) "1 day streak" else "${practice.currentStreak} day streak",
                        style = KronoType.stat, color = c.ink
                    )
                    Text("Best ${practice.bestStreak}", style = KronoType.meta, color = c.inkSoft)
                }
                KButton("Log a solve", onClick = { selected = null; haptics.confirm(); onLog() })
            }
            Spacer(Modifier.height(18.dp))
            PracticeGrid(practice.history, practice.targetProblems, today, selected, onSelect = { selected = it })
            Spacer(Modifier.height(14.dp))
            val day = selected
            Row {
                Text(
                    when {
                        day != null && day != today -> "${practice.history[day] ?: 0} solved, ${fmt.fullDay(day)}"
                        practice.isCompleted -> "${practice.solvedToday} solved today, goal met"
                        else -> "${practice.solvedToday} of ${practice.targetProblems} today"
                    },
                    style = KronoType.label, color = c.ink, modifier = Modifier.weight(1f)
                )
                if (day == null && practice.countedToday > 0) Text("${practice.countedToday} counted for you", style = KronoType.meta, color = c.inkSoft)
            }
            Spacer(Modifier.height(10.dp))
            val fill by animateFloatAsState(practice.progressRatio, label = "goal")
            Meter({ fill })
        }
    }
}

@Composable
private fun DailyProblem(potd: Potd?) {
    val c = Krono.colors
    val context = LocalContext.current
    if (potd == null) {
        Skeleton(Modifier.fillMaxWidth().padding(horizontal = Gutter).height(76.dp))
        return
    }
    KBox {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "Open problem") { openUrl(context, potd.url) }.heightIn(min = 66.dp).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            JudgeTile(Platform.LEETCODE)
            Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                Text(potd.title, style = KronoType.title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    potd.difficulty.lowercase().replaceFirstChar(Char::uppercase), style = KronoType.meta,
                    color = when (potd.difficulty.lowercase()) { "easy" -> c.good; "hard" -> c.bad; else -> c.warn }
                )
            }
            Icon(KronoIcons.OpenExternal, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(22.dp))
        }
    }
}
