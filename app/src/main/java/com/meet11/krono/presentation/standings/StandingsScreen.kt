package com.meet11.krono.presentation.standings

import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meet11.krono.core.designsystem.ButtonTone
import com.meet11.krono.core.designsystem.CappedTextScale
import com.meet11.krono.core.designsystem.Curve
import com.meet11.krono.core.designsystem.Gutter
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.designsystem.PlatformMark
import com.meet11.krono.core.designsystem.RatingCurve
import com.meet11.krono.core.designsystem.ScreenHeader
import com.meet11.krono.core.designsystem.Skeleton
import com.meet11.krono.core.designsystem.StatusBarScrim
import com.meet11.krono.core.designsystem.TextGutter
import com.meet11.krono.core.designsystem.at
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.designsystem.softShadow
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.JudgeColors
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.ui.CollectMessages
import com.meet11.krono.core.util.rememberTimeFormatter
import com.meet11.krono.domain.model.Duel
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.Tiers
import com.meet11.krono.presentation.common.AddHandleSheet
import com.meet11.krono.presentation.common.ShareCardSheet
import kotlin.math.abs
import com.meet11.krono.presentation.navigation.Tab
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandingsScreen(viewModel: StandingsViewModel, onOpenPerson: (String) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
    val addError by viewModel.addError.collectAsStateWithLifecycle()
    CollectMessages(viewModel.messages)
    LifecycleStartEffect(viewModel) { viewModel.onShown(); onStopOrDispose { } }

    val haptics = rememberHaptics()
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }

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
            val me = state.me
            val opponent = state.opponent
            item(key = "header") {
                ScreenHeader("Standings", Modifier.statusBarsPadding()) {
                    if (me != null && opponent != null) KIconButton(KronoIcons.Share, "Share this comparison", onClick = { sharing = true })
                    KIconButton(KronoIcons.UserPlus, "Add a rival", onClick = { showAdd = true })
                }
            }
            item(key = "judges") { JudgeTabs(state.platform, viewModel::selectPlatform) }
            item(key = "versus") {
                if (!state.isLoaded) Skeleton(Modifier.content().padding(horizontal = Gutter).height(330.dp), KronoShape.card)
                else VersusCard(state, onAdd = { showAdd = true })
            }
            val duel = state.duel
            if (duel != null && opponent != null && duel.shared.isNotEmpty()) item(key = "duel") {
                DuelRow(duel, opponent, onClick = { onOpenPerson(opponent.routeId) }, Modifier.content().padding(top = 18.dp))
            }
            if (state.people.isNotEmpty()) item(key = "table") {
                KBox(Modifier.content().padding(top = 18.dp)) {
                    state.people.forEachIndexed { index, person ->
                        key(person.routeId) {
                            PersonRow(
                                place = index + 1,
                                person = person,
                                gap = if (!person.isMe && person.isRated && me?.isRated == true) person.rating!! - me.rating!! else null,
                                compared = !person.isMe && person.id == opponent?.id && state.rivals.size > 1,
                                onClick = {
                                    // First tap compares; tapping whoever is already compared (or yourself) opens the profile.
                                    if (person.isMe || person.id == opponent?.id) onOpenPerson(person.routeId)
                                    else { haptics.tick(); viewModel.selectRival(person) }
                                }
                            )
                        }
                    }
                }
            }
            if (state.isLoaded && me == null && state.people.isNotEmpty()) item(key = "no-me") {
                Text(
                    "Add your own ${state.platform.displayName} profile on Home to see yourself here.",
                    style = KronoType.body, color = Krono.colors.inkSoft, modifier = Modifier.content().padding(horizontal = TextGutter, vertical = 16.dp)
                )
            }
        }
    }

    StatusBarScrim()

    val me = state.me
    val opponent = state.opponent
    if (sharing && me != null && opponent != null) ShareCardSheet(
        name = "krono-${state.platform.id}-${me.username}-${opponent.username}",
        text = "${me.username} and ${opponent.username} on ${state.platform.displayName}",
        onDismiss = { sharing = false }
    ) { VersusCard(state, onAdd = { }, forShare = true) }

    if (showAdd) AddHandleSheet(
        title = "Add a rival",
        hint = "Their",
        confirmLabel = "Add",
        isLoading = isAdding,
        error = addError,
        initialPlatform = state.platform,
        onEdit = viewModel::clearAddError,
        onDismiss = { showAdd = false; viewModel.clearAddError() },
        onConfirm = { p, h -> viewModel.addRival(p, h) { showAdd = false } }
    )
}

/** The judge you're on is spelled out; the others wait as marks. */
@Composable
private fun JudgeTabs(selected: Platform, onSelect: (Platform) -> Unit) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    Row(
        Modifier.content().padding(start = Gutter, end = Gutter, top = 4.dp, bottom = 14.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Platform.trackable.forEach { p ->
            val on = p == selected
            val bg by animateColorAsState(if (on) c.ink else c.surface, label = "judge")
            val fg = if (on) c.background else c.ink
            Row(
                Modifier
                    .then(if (on) Modifier.weight(1f) else Modifier.width(58.dp))
                    .height(48.dp)
                    .clip(KronoShape.control)
                    .background(bg)
                    .selectable(on, role = Role.Tab) { if (!on) { haptics.tick(); onSelect(p) } }
                    .semantics { contentDescription = p.displayName },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformMark(p, size = 20.dp, tint = fg)
                if (on) {
                    Spacer(Modifier.width(9.dp))
                    Text(p.displayName, style = KronoType.button, color = fg, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
                }
            }
        }
    }
}

/**
 * You against one rival on this judge's card: both ratings, the gap, and both graphs on one calendar.
 * [forShare] names you, since "you" would be whoever opens the picture, and adds the head-to-head record.
 */
@Composable
private fun VersusCard(state: StandingsUiState, onAdd: () -> Unit, forShare: Boolean = false) {
    val judge = Krono.colors.judge(state.platform)
    val me = state.me
    val opponent = state.opponent
    var scrub by remember(state.platform, opponent?.id) { mutableStateOf<Long?>(null) }
    val curves = remember(me?.history, opponent?.history, judge) { curves(me?.history.orEmpty(), opponent?.history.orEmpty(), judge) }

    Column(
        Modifier
            .content()
            .padding(horizontal = Gutter)
            .softShadow(judge.shadow.copy(alpha = if (Krono.colors.isDark) 0.35f else 0.5f), KronoShape.CardCorner, y = 24.dp, blur = 38.dp, spread = 18.dp)
            .clip(KronoShape.card)
            .background(judge.brush)
    ) {
        CappedTextScale {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 22.dp)) {
                if (state.people.isEmpty()) {
                    Text("Nobody to chase yet", style = KronoType.screenTitle, color = judge.on)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Add someone you want to beat on ${state.platform.displayName}. You\u2019ll see both graphs together and who finished ahead in every contest you shared.",
                        style = KronoType.body, color = judge.on
                    )
                } else {
                    Row {
                        (me ?: opponent)?.let { Side(it, judge.on, scrub, Alignment.Start, Modifier.weight(1f), named = forShare) }
                        if (me != null && opponent != null) Side(opponent, judge.rival, scrub, Alignment.End, Modifier.weight(1f))
                    }
                    Text(caption(me, opponent, scrub, named = forShare), style = KronoType.label, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    val duel = state.duel
                    if (forShare && duel != null && me != null && opponent != null && duel.shared.isNotEmpty()) Text(
                        when {
                            duel.wins > duel.losses -> "${me.username} finished ahead ${duel.wins} to ${duel.losses}"
                            duel.wins < duel.losses -> "${opponent.username} finished ahead ${duel.losses} to ${duel.wins}"
                            else -> "Even at ${duel.wins} contests each"
                        },
                        style = KronoType.meta, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.rivals.isEmpty()) KButton("Add a rival", onAdd, Modifier.padding(top = 18.dp, bottom = if (curves.isEmpty()) 24.dp else 0.dp), ButtonTone.OnCard, KronoIcons.Plus)
            }
        }
        if (curves.isNotEmpty()) RatingCurve(
            curves,
            Modifier.fillMaxWidth().padding(top = 10.dp).height(188.dp),
            endInset = 32.dp,
            stroke = 3.6.dp,
            description = "Rating history of " + listOfNotNull(me?.username, opponent?.username).joinToString(" and "),
            onScrub = if (forShare) null else ({ scrub = it })
        ) else Spacer(Modifier.height(if (state.rivals.isEmpty()) 0.dp else 24.dp))
    }
}

private const val RECENT = 24

/**
 * Both histories over the same stretch of time: your recent contests, but never from before the later of the two
 * began, so neither graph is squeezed into a corner by the other.
 */
private fun curves(mine: List<RatingPoint>, theirs: List<RatingPoint>, judge: JudgeColors): List<Curve> {
    if (mine.isEmpty() || theirs.isEmpty()) return listOfNotNull(mine.ifEmpty { theirs }.takeIf { it.isNotEmpty() }?.let { Curve(it.takeLast(RECENT), judge.on) })
    val start = maxOf(mine.takeLast(RECENT).first().timestamp, theirs.first().timestamp)
    val a = mine.filter { it.timestamp >= start }
    val b = theirs.filter { it.timestamp >= start }
    return if (a.size < 3 || b.size < 3) listOf(Curve(mine, judge.on), Curve(theirs, judge.rival)) else listOf(Curve(a, judge.on), Curve(b, judge.rival))
}

@Composable
private fun caption(me: Person?, opponent: Person?, scrub: Long?, named: Boolean): String {
    val fmt = rememberTimeFormatter()
    val contest = scrub?.let { t -> (me?.history?.takeIf { it.isNotEmpty() } ?: opponent?.history)?.at(t) }
    val gap = if (me?.isRated == true && opponent?.isRated == true) me.rating!! - opponent.rating!! else null
    return when {
        contest != null -> listOfNotNull(fmt.dayMonthYear(contest.timestamp), contest.contestName).joinToString(", ")
        gap == null -> if (opponent == null) "Add a rival to see who\u2019s ahead" else ""
        named && gap != 0 -> "${(if (gap > 0) me else opponent)!!.username} leads by ${abs(gap)}"
        gap > 0 -> "You lead by $gap"
        gap < 0 -> "${-gap} to catch ${opponent!!.username}"
        else -> "Dead level"
    }
}

@Composable
private fun Side(person: Person, color: Color, scrub: Long?, align: Alignment.Horizontal, modifier: Modifier = Modifier, named: Boolean = false) {
    val shown = if (scrub != null) person.history.at(scrub)?.rating else person.rating?.takeIf { it > 0 }
    Column(modifier, horizontalAlignment = align) {
        Text(if (person.isMe && !named) "You" else person.username, style = KronoType.label, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(shown?.toString() ?: "\u2013", style = KronoType.ratingVersus, color = color, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun DuelRow(duel: Duel, rival: Person, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Krono.colors
    KBox(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = "See every shared contest", onClick = onClick).heightIn(min = 62.dp).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        duel.wins > duel.losses -> "You lead ${duel.wins} to ${duel.losses}"
                        duel.wins < duel.losses -> "${rival.username} leads ${duel.losses} to ${duel.wins}"
                        else -> "Even at ${duel.wins} each"
                    },
                    style = KronoType.title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(if (duel.shared.size == 1) "Who finished ahead in 1 shared contest" else "Who finished ahead in ${duel.shared.size} shared contests", style = KronoType.meta, color = c.inkSoft)
            }
            Icon(KronoIcons.ChevronRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PersonRow(place: Int, person: Person, gap: Int?, compared: Boolean, onClick: () -> Unit) {
    val c = Krono.colors
    Row(
        Modifier.fillMaxWidth().background(if (compared) c.well else Color.Transparent).clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(place.toString(), style = KronoType.title, color = c.inkSoft, modifier = Modifier.widthIn(min = 33.dp))
        Column(Modifier.weight(1f)) {
            Text(if (person.isMe) "You" else person.username, style = KronoType.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    person.isMe -> Tiers.of(person.platform, person.rating)?.name ?: person.username
                    gap == null -> if (person.isRated) "${person.problemsSolved} solved" else "Not rated yet"
                    gap > 0 -> "$gap ahead of you"
                    gap < 0 -> "${-gap} behind you"
                    else -> "Level with you"
                },
                style = KronoType.meta, color = c.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(if (person.isRated) person.rating.toString() else "\u2013", style = KronoType.rating, color = c.ink, modifier = Modifier.padding(start = 10.dp))
    }
}
