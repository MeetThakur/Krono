package com.meet11.krono.presentation.person

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meet11.krono.core.designsystem.Avatar
import com.meet11.krono.core.designsystem.ButtonTone
import com.meet11.krono.core.designsystem.CappedTextScale
import com.meet11.krono.core.designsystem.Curve
import com.meet11.krono.core.designsystem.EmptyNote
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.KBoxSlice
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.designsystem.Meter
import com.meet11.krono.core.designsystem.RatingCurve
import com.meet11.krono.core.designsystem.SectionTitle
import com.meet11.krono.core.designsystem.StatusBarScrim
import com.meet11.krono.core.designsystem.TextGutter
import com.meet11.krono.core.designsystem.changeColor
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.openUrl
import com.meet11.krono.core.designsystem.signed
import com.meet11.krono.core.designsystem.softShadow
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.util.rememberTimeFormatter
import com.meet11.krono.domain.model.Duel
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.Tiers
import com.meet11.krono.domain.model.changeAt
import com.meet11.krono.presentation.common.ShareCardSheet
import com.meet11.krono.presentation.home.ProfileCard
import com.meet11.krono.presentation.home.ProfileCardFace
import com.meet11.krono.widget.addWidget
import com.meet11.krono.widget.canAddWidgets

private const val PREVIEW = 5

@Composable
fun PersonScreen(viewModel: PersonViewModel, onBack: () -> Unit, onStatusIcons: (dark: Boolean) -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Krono.colors
    val person = state.person
    val list = rememberLazyListState()
    val pastHeader by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val darkIcons = if (pastHeader || person == null) !c.isDark else c.judge(person.platform).darkText
    LaunchedEffect(darkIcons) { onStatusIcons(darkIcons) }
    // Removed from under us (deleted here, or restored to an id that's gone).
    LaunchedEffect(state.isLoaded, person) { if (state.isLoaded && person == null) onBack() }

    var confirmRemove by remember { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    val history = state.history.orEmpty()

    LazyColumn(
        modifier.fillMaxSize().background(c.background), state = list,
        contentPadding = PaddingValues(bottom = LocalBottomSpace.current + 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (person == null) return@LazyColumn
        item(key = "header") {
            Header(person, history, onBack, onShare = { sharing = true }, onMakeMain = viewModel::makeMain, onRemove = { confirmRemove = true })
        }
        item(key = "facts") {
            val best = history.mapNotNull { it.place }.minOrNull()
            KBox(Modifier.content().padding(top = 16.dp), PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                val stats = listOfNotNull(
                    "Peak" to (person.maxRating?.takeIf { it > 0 }?.toString() ?: "\u2013"),
                    "Contests" to person.totalContests.toString(),
                    "Solved" to person.problemsSolved.toString(),
                    best?.let { "Best place" to it.toString() }
                )
                // Large text gets two to a line rather than labels cut short.
                val perLine = if (LocalDensity.current.fontScale > 1.2f) 2 else stats.size
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    stats.chunked(perLine).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            line.forEach { (label, value) -> Stat(label, value, Modifier.weight(if (label == "Best place") 1.15f else 1f)) }
                            if (line.size < perLine) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        state.duel?.let { duel ->
            item(key = "duel") {
                Column(Modifier.content().padding(top = 18.dp)) {
                    SectionTitle("Against you")
                    DuelBox(duel, person)
                }
            }
        }

        if (history.isNotEmpty()) {
            item(key = "history-title") {
                SectionTitle(
                    "Past contests", Modifier.padding(top = 18.dp),
                    action = if (history.size <= PREVIEW) null else if (showAll) "Show fewer" else "All ${history.size}",
                    onAction = { showAll = !showAll }
                )
            }
            val count = if (showAll) history.size else minOf(PREVIEW, history.size)
            items(count, key = { "contest-$it" }) { i ->
                val at = history.lastIndex - i
                KBoxSlice(first = i == 0, last = i == count - 1, Modifier.content()) { HistoryRow(history[at], history.changeAt(at)) }
            }
        } else item(key = "no-history") {
            EmptyNote(
                title = if (state.history == null) "History not loaded yet" else "No rated contests yet",
                message = when {
                    state.history == null -> "Pull down on ${if (person.isMe) "Home" else "Standings"} to refresh this profile."
                    person.isMe -> "Your first rated contest will start the graph."
                    else -> "Their first rated contest will start the graph."
                },
                modifier = Modifier.content().padding(top = 18.dp)
            )
        }
    }

    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0 } }
    StatusBarScrim(scrolled, if (pastHeader || person == null) c.background else c.judge(person.platform).top)

    if (sharing && person != null) {
        val profile = Profile(person.id, person.platform, person.username, rating = person.rating, rank = person.rank, problemsSolved = person.problemsSolved)
        ShareCardSheet(
            name = "krono-${person.platform.id}-${person.username}",
            text = "${person.username} on ${person.platform.displayName}: " + if ((person.rating ?: 0) > 0) "${person.rating}" else "${person.problemsSolved} solved",
            onDismiss = { sharing = false }
        ) { ProfileCardFace(ProfileCard(profile, state.history), Modifier.padding(horizontal = 20.dp)) }
    }

    if (confirmRemove && person != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = c.surface,
            title = { Text("Remove ${person.username}?", style = KronoType.heading) },
            text = {
                Text(
                    if (person.isMe) "Krono stops tracking this profile and forgets the solves it counted. You can add it again any time."
                    else "They leave your standings. You can add them again any time.",
                    style = KronoType.body, color = c.inkSoft
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmRemove = false; viewModel.remove(onBack) }) { Text("Remove", style = KronoType.label, color = c.bad) }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel", style = KronoType.label, color = c.ink) } }
        )
    }
}

/** The card from Home, opened out to the edges of the screen, with a graph you can run a finger along. */
@Composable
private fun Header(person: PersonDetail, history: List<RatingPoint>, onBack: () -> Unit, onShare: () -> Unit, onMakeMain: () -> Unit, onRemove: () -> Unit) {
    val judge = Krono.colors.judge(person.platform)
    val fmt = rememberTimeFormatter()
    var scrub by remember { mutableStateOf<RatingPoint?>(null) }
    val rated = (person.rating ?: 0) > 0
    val shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .softShadow(judge.shadow.copy(alpha = if (Krono.colors.isDark) 0.35f else 0.5f), 40.dp, y = 22.dp, blur = 38.dp, spread = 20.dp)
            .clip(shape)
            .background(judge.brush)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            KIconButton(KronoIcons.Back, "Back", onBack, tint = judge.on)
            Spacer(Modifier.weight(1f))
            KIconButton(KronoIcons.Share, "Share card", onShare, tint = judge.on)
            Menu(person, judge.on, onMakeMain, onRemove)
        }
        CappedTextScale {
            Column(Modifier.content().padding(horizontal = TextGutter)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(person.avatar, person.platform)
                    Spacer(Modifier.width(13.dp))
                    Column {
                        Text(person.username, style = KronoType.title, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                        Text(person.platform.displayName, style = KronoType.meta, color = judge.on, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(20.dp))
                val shown = scrub?.rating ?: person.rating
                val tier = Tiers.of(person.platform, shown)?.name ?: person.rank.takeIf { scrub == null }
                val next = Tiers.next(person.platform, shown)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        (if (rated) shown else person.problemsSolved).toString(), style = KronoType.ratingProfile, color = judge.on, maxLines = 1, softWrap = false,
                        modifier = Modifier.offset(x = (-3).dp)
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp, bottom = 8.dp), horizontalAlignment = Alignment.End) {
                        Text(if (!rated) "Solved" else tier ?: "Rated", style = KronoType.tier, color = judge.on, textAlign = TextAlign.End, maxLines = 2)
                        if (rated && next != null) Text("${next.min - shown!!} to go", style = KronoType.meta, color = judge.on)
                    }
                }
                // Always one line tall, so running a finger along the graph never shifts it.
                val point = scrub ?: history.lastOrNull()
                val change = point?.let { history.changeAt(history.indexOf(it)) }
                Text(
                    when {
                        point == null -> ""
                        scrub != null -> listOfNotNull(change?.let(::signed), fmt.dayMonthYear(point.timestamp), point.contestName).joinToString(", ")
                        change != null -> "${signed(change)} in ${point.contestName ?: "the last contest"}"
                        else -> "One contest so far"
                    },
                    style = KronoType.meta, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
        if (history.isEmpty()) Spacer(Modifier.height(40.dp))
        else {
            val curve = remember(history, judge) { listOf(Curve(history, judge.on)) }
            RatingCurve(
                curve,
                Modifier.fillMaxWidth().padding(top = 14.dp).height(196.dp),
                endInset = 38.dp,
                stroke = if (history.size > 80) 3.dp else 4.dp,
                description = "Rating history, ${history.size} contests, from ${history.first().rating} to ${history.last().rating}",
                onScrub = { t -> scrub = history.firstOrNull { it.timestamp == t } }
            )
        }
    }
}

@Composable
private fun Menu(person: PersonDetail, tint: Color, onMakeMain: () -> Unit, onRemove: () -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val widgets = remember(context) { canAddWidgets(context) }
    Box {
        KIconButton(KronoIcons.More, "More", { open = true }, tint = tint)
        DropdownMenu(open, onDismissRequest = { open = false }, containerColor = Krono.colors.surface, shape = KronoShape.control) {
            person.platform.profileUrl(person.username)?.let { url ->
                MenuItem("Open on ${person.platform.displayName}", KronoIcons.OpenExternal) { open = false; openUrl(context, url) }
            }
            if (person.isMe && !person.isMain) MenuItem("Show first on Home", KronoIcons.Star) { open = false; onMakeMain() }
            if (person.isMe && widgets) MenuItem("Add to home screen", KronoIcons.Plus) { open = false; addWidget(context, person.id) }
            MenuItem("Remove", KronoIcons.Trash, danger = true) { open = false; onRemove() }
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    val color = if (danger) Krono.colors.bad else Krono.colors.ink
    DropdownMenuItem(
        text = { Text(text, style = KronoType.label, color = color) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = color) },
        onClick = onClick
    )
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Krono.colors
    Column(modifier.semantics(mergeDescendants = true) { }) {
        Text(value, style = KronoType.stat, color = c.ink, maxLines = 1)
        Text(label, style = KronoType.meta, color = c.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Who finished ahead in the contests you both entered, then the contests themselves. */
@Composable
private fun DuelBox(duel: Duel, rival: PersonDetail) {
    val c = Krono.colors
    var all by rememberSaveable { mutableStateOf(false) }
    KBox(padding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        if (duel.shared.isEmpty()) {
            Text("You haven\u2019t been in the same contest yet.", style = KronoType.body, color = c.inkSoft)
            return@KBox
        }
        Row {
            Stat("You", duel.wins.toString(), Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(duel.losses.toString(), style = KronoType.stat, color = c.ink)
                Text(rival.username, style = KronoType.meta, color = c.inkSoft, maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        val decided = (duel.wins + duel.losses).coerceAtLeast(1)
        Meter({ duel.wins.toFloat() / decided }, fill = c.ink)
        Spacer(Modifier.height(14.dp))
        Row {
            Text("Finishing place", style = KronoType.meta, color = c.inkSoft, modifier = Modifier.weight(1f))
            PlaceCell("You", c.inkSoft)
            PlaceCell("Them", c.inkSoft)
        }
        (if (all) duel.shared else duel.shared.take(PREVIEW)).forEach { s ->
            Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.name, style = KronoType.meta, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                PlaceCell(s.myPlace.toString(), if (s.iWon || s.tied) c.ink else c.inkFaint, bold = s.iWon)
                PlaceCell(s.theirPlace.toString(), if (s.iWon) c.inkFaint else c.ink, bold = !s.iWon && !s.tied)
            }
        }
        if (duel.shared.size > PREVIEW && !all) {
            KButton("Show all ${duel.shared.size}", onClick = { all = true }, tone = ButtonTone.Quiet, modifier = Modifier.padding(top = 8.dp).fillMaxWidth())
        }
    }
}

@Composable
private fun PlaceCell(text: String, color: Color, bold: Boolean = false) {
    Text(text, style = if (bold) KronoType.label else KronoType.meta, color = color, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(62.dp))
}

@Composable
private fun HistoryRow(point: RatingPoint, change: Int?) {
    val c = Krono.colors
    val fmt = rememberTimeFormatter()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 18.dp, vertical = 9.dp).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(point.contestName ?: "Contest", style = KronoType.title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(fmt.dayMonthYear(point.timestamp), point.place?.let { "place $it" }).joinToString(", "),
                style = KronoType.meta, color = c.inkSoft
            )
        }
        if (change != null) Text(signed(change), style = KronoType.label, color = changeColor(change), modifier = Modifier.padding(start = 10.dp))
        Text(point.rating.toString(), style = KronoType.rating, color = c.ink, textAlign = TextAlign.End, modifier = Modifier.padding(start = 8.dp).widthIn(min = 50.dp))
    }
}
