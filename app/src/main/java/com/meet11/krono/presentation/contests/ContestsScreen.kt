package com.meet11.krono.presentation.contests

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meet11.krono.core.designsystem.ButtonTone
import com.meet11.krono.core.designsystem.EmptyNote
import com.meet11.krono.core.designsystem.Gutter
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.designsystem.MaxContentWidth
import com.meet11.krono.core.designsystem.ScreenHeader
import com.meet11.krono.core.designsystem.Segments
import com.meet11.krono.core.designsystem.Skeleton
import com.meet11.krono.core.designsystem.TextGutter
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.ui.CollectMessages
import com.meet11.krono.core.ui.rememberNotificationGate
import com.meet11.krono.core.util.KronoTimeFormatter
import com.meet11.krono.core.util.formatCountdownShort
import com.meet11.krono.core.util.formatDuration
import com.meet11.krono.core.util.rememberNow
import com.meet11.krono.core.util.rememberTimeFormatter
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.presentation.common.ContestRow
import com.meet11.krono.presentation.common.ContestSheet
import com.meet11.krono.presentation.common.KronoSheet
import com.meet11.krono.presentation.common.PlatformPicker
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Title and day strip sit above the first group. */
private const val HEADER_ITEMS = 2
private const val STRIP = "days"

/** One heading and its box. Contests running now come first, as a group of their own. */
private data class Group(val date: LocalDate, val live: Boolean, val contests: List<Contest>)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContestsScreen(viewModel: ContestsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)

    val c = Krono.colors
    val fmt = rememberTimeFormatter()
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    val gate = rememberNotificationGate(onBlocked = { openId = null })
    val toggle: (Contest) -> Unit = { contest -> gate(!contest.reminderSet) { viewModel.toggleReminder(contest) } }

    val groups = remember(state) {
        listOfNotNull(Group(state.today, true, state.live).takeIf { !state.showPast && state.live.isNotEmpty() }) + state.days.map { Group(it.date, false, it.contests) }
    }
    val list = rememberLazyListState()
    // The strip follows the list: whichever day is at the top is the one you're looking at.
    val visibleDay by remember(groups) {
        derivedStateOf {
            val shown = list.layoutInfo.visibleItemsInfo
            val strip = shown.firstOrNull { it.key == STRIP }?.let { it.offset + it.size } ?: 0
            val top = shown.firstOrNull { it.index >= HEADER_ITEMS && it.offset + it.size > strip }
            groups.getOrNull((top?.index ?: 0) - HEADER_ITEMS)?.date ?: groups.firstOrNull()?.date
        }
    }
    LaunchedEffect(state.showPast, state.filter) { list.scrollToItem(0) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { haptics.tap(); viewModel.refresh() },
        modifier = modifier.fillMaxSize().statusBarsPadding()
    ) {
        LazyColumn(
            Modifier.fillMaxSize(), state = list,
            contentPadding = PaddingValues(bottom = LocalBottomSpace.current + 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "title") {
                val filtered = state.filter.isNotEmpty() || state.showPast
                ScreenHeader(if (state.showPast) "Past contests" else "Contests") {
                    Box {
                        KIconButton(KronoIcons.Filter, if (filtered) "Filter, on" else "Filter", onClick = { showFilter = true })
                        if (filtered) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(9.dp).background(c.bad, CircleShape))
                    }
                }
            }
            stickyHeader(key = STRIP) {
                if (!state.showPast) DayStrip(
                    today = state.today,
                    busy = remember(state.upcoming, state.live) {
                        (state.live.map { state.today to it.platform } + state.upcoming.flatMap { d -> d.contests.map { d.date to it.platform } })
                            .groupBy({ it.first }, { it.second })
                    },
                    current = visibleDay,
                    onSelect = { day ->
                        val index = groups.indexOfFirst { it.date >= day }
                        // The strip stays put on top of the list, so stop short of it by its own height.
                        val strip = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == STRIP }?.size ?: 0
                        if (index >= 0) scope.launch { list.animateScrollToItem(index + HEADER_ITEMS, -strip) }
                    }
                )
            }

            when {
                !state.isLoaded -> items(4, key = { "skeleton$it" }) {
                    Skeleton(Modifier.content().padding(start = Gutter, end = Gutter, top = 18.dp).height(76.dp))
                }
                groups.isEmpty() -> item(key = "empty") {
                    EmptyNote(
                        title = when {
                            state.showPast -> "Nothing in the last two weeks"
                            state.filter.isEmpty() -> "Nothing scheduled"
                            else -> "Nothing scheduled on ${state.filter.names("or")}"
                        },
                        message = if (state.filter.isEmpty()) "Pull down to check again. Judges usually announce contests a week or two ahead."
                        else "Other judges may still have contests.",
                        modifier = Modifier.content().padding(top = 18.dp),
                        action = if (state.filter.isEmpty()) null else {
                            { KButton("Show all judges", viewModel::clearFilter, tone = ButtonTone.Quiet) }
                        }
                    )
                }
                else -> itemsIndexed(groups, key = { _, g -> "${g.date}${g.live}" }) { i, group ->
                    Column(Modifier.content().animateItem()) {
                        val upNext = !state.showPast && !group.live && (i == 0 || groups[i - 1].live)
                        DayHeading(group, state.today, fmt, startsIn = group.contests.first().startTime.takeIf { upNext })
                        KBox(padding = PaddingValues(vertical = 4.dp)) {
                            group.contests.forEach { contest ->
                                key(contest.id) {
                                    ContestRow(
                                        contest = contest,
                                        time = if (group.live) endsIn(contest) else "${fmt.time(contest.startTime)}, ${formatDuration(contest.durationMillis)}",
                                        timeColor = if (group.live) c.good else c.inkSoft,
                                        overlap = state.overlaps[contest.id].takeIf { !state.showPast },
                                        onClick = { openId = contest.id },
                                        onToggleReminder = if (group.live || state.showPast) null else ({ toggle(contest) }),
                                        faded = state.showPast
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilter) FilterSheet(state.showPast, state.filter, viewModel::showPast, viewModel::toggleFilter, onDismiss = { showFilter = false })
    openId?.let(state::find)?.let { contest ->
        ContestSheet(contest, state.overlaps[contest.id], state.leadMinutes, onToggleReminder = { toggle(contest) }, onDismiss = { openId = null })
    }
}

private fun Set<Platform>.names(last: String): String = map { it.displayName }.let {
    if (it.size < 2) it.joinToString() else it.dropLast(1).joinToString() + " $last ${it.last()}"
}

@Composable
private fun endsIn(contest: Contest): String {
    val now by rememberNow(1_000L)
    return "Ends in ${formatCountdownShort(contest.effectiveEndTime - now)}"
}

@Composable
private fun DayHeading(group: Group, today: LocalDate, fmt: KronoTimeFormatter, startsIn: Long?) {
    val c = Krono.colors
    val near = when (group.date) { today -> "Today"; today.plusDays(1) -> "Tomorrow"; today.minusDays(1) -> "Yesterday"; else -> null }
    Row(Modifier.fillMaxWidth().padding(start = TextGutter, end = TextGutter, top = 17.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (group.live) "Live now" else near ?: fmt.fullDay(group.date), style = KronoType.day, color = c.ink, modifier = Modifier.weight(1f).semantics { heading() })
        if (startsIn != null) {
            val now by rememberNow(30_000L)
            Text("in ${formatCountdownShort(startsIn - now)}", style = KronoType.meta, color = c.inkSoft)
        }
    }
}

/** The weeks ahead. Each dot is a judge with a contest that day, in its colour, so free evenings show too. */
@Composable
private fun DayStrip(today: LocalDate, busy: Map<LocalDate, List<Platform>>, current: LocalDate?, onSelect: (LocalDate) -> Unit) {
    val c = Krono.colors
    val fmt = rememberTimeFormatter()
    val haptics = rememberHaptics()
    val days = remember(today, busy) {
        val last = maxOf(today.plusDays(20), minOf(busy.keys.maxOrNull() ?: today, today.plusDays(60)))
        generateSequence(today) { it.plusDays(1) }.takeWhile { it <= last }.toList()
    }
    val row = rememberLazyListState()
    LaunchedEffect(current) {
        val i = days.indexOf(current)
        if (i >= 0 && row.layoutInfo.visibleItemsInfo.none { it.index == i && it.offset >= 0 && it.offset + it.size <= row.layoutInfo.viewportEndOffset }) {
            row.animateScrollToItem((i - 1).coerceAtLeast(0))
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().background(c.background), contentAlignment = Alignment.TopCenter) {
        val cell = ((maxWidth.coerceAtMost(MaxContentWidth) - 28.dp) / 7).coerceIn(48.dp, 64.dp)
        LazyRow(state = row, contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.content().padding(top = 6.dp, bottom = 8.dp)) {
            itemsIndexed(days, key = { _, d -> d.toEpochDay() }) { _, day ->
                val judges = busy[day].orEmpty().distinct()
                val on = day == current
                val bg by animateColorAsState(if (on) c.ink else c.ink.copy(alpha = 0f), label = "day")
                Column(
                    Modifier
                        .width(cell)
                        .clip(KronoShape.control)
                        .background(bg)
                        .clickable(enabled = judges.isNotEmpty()) { haptics.tick(); onSelect(day) }
                        .padding(vertical = 9.dp)
                        .clearAndSetSemantics {
                            val n = busy[day].orEmpty().size
                            contentDescription = "${fmt.fullDay(day)}, " + if (n == 0) "no contests" else if (n == 1) "1 contest" else "$n contests"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(fmt.weekdayShort(day), style = KronoType.small, maxLines = 1, color = if (on) c.background else c.inkSoft)
                    Text(day.dayOfMonth.toString(), style = KronoType.rating, color = if (on) c.background else if (judges.isEmpty()) c.inkFaint else c.ink)
                    Row(Modifier.height(8.dp).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        judges.take(4).forEach { Box(Modifier.size(6.dp).background(c.judge(it).let { j -> if (on) j.top else j.bottom }, CircleShape)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSheet(showPast: Boolean, filter: Set<Platform>, onShowPast: (Boolean) -> Unit, onToggle: (Platform) -> Unit, onDismiss: () -> Unit) {
    val c = Krono.colors
    KronoSheet(onDismiss) {
        Text("Show", style = KronoType.heading, color = c.ink, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(16.dp))
        Segments(listOf(false, true), showPast, onShowPast, label = { if (it) "Past" else "Upcoming" }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        PlatformPicker(Platform.contestSources, filter, multiple = true, onSelect = onToggle)
        Spacer(Modifier.height(12.dp))
        Text(if (filter.isEmpty()) "Every judge is showing. Tap one to see only that one." else "Only ${filter.names("and")}.", style = KronoType.meta, color = c.inkSoft)
        Spacer(Modifier.height(20.dp))
        KButton("Done", onDismiss, Modifier.fillMaxWidth())
    }
}
