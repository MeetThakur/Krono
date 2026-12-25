package com.meet11.krono.presentation.home

import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.meet11.krono.core.designsystem.ButtonTone
import com.meet11.krono.core.designsystem.CappedTextScale
import com.meet11.krono.core.designsystem.Curve
import com.meet11.krono.core.designsystem.Gutter
import com.meet11.krono.core.designsystem.JudgeChip
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.MaxContentWidth
import com.meet11.krono.core.designsystem.RatingCurve
import com.meet11.krono.core.designsystem.Skeleton
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.pressable
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.designsystem.rememberReduceMotion
import com.meet11.krono.core.designsystem.signed
import com.meet11.krono.core.designsystem.softShadow
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.JudgeColors
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Tiers
import com.meet11.krono.domain.model.lastChange
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** How far each waiting card shows past the one in front, and how much smaller it is. */
private val Peek = 26.dp
private const val Shrink = 0.1f

/** Room inside the pager for shadows and for the corner a tilting card lifts. */
private val Above = 10.dp
private val Below = 46.dp

private val CardHeight = 376.dp

/** Grows with the user's text size, so nothing on a card is cut off. */
@Composable
private fun cardHeight(): Dp = CardHeight + 170.dp * (LocalDensity.current.fontScale.coerceIn(1f, 1.3f) - 1f)

/**
 * The connected profiles as a deck you swipe through. The front card slides off and tilts away to the left while
 * the next one grows into its place; the ones after it wait behind, showing an edge.
 */
@Composable
internal fun ProfileCarousel(cards: List<ProfileCard>, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val pager = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()

    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.drop(1).collect { haptics.tick() } }
    // Bring a newly connected profile to the front instead of leaving it at the back of the deck.
    var known by rememberSaveable { mutableIntStateOf(cards.size) }
    LaunchedEffect(cards.size) {
        if (cards.size > known) pager.animateScrollToPage(cards.lastIndex)
        known = cards.size
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val page = maxWidth.coerceAtMost(MaxContentWidth)
            val start = (maxWidth - page) / 2 + Gutter
            val room = when (cards.size) { 1 -> 0.dp; 2 -> Peek; else -> 46.dp }
            val width = (page - Gutter * 2 - room).coerceAtMost(if (cards.size == 1) MaxContentWidth else 420.dp)
            HorizontalPager(
                state = pager,
                pageSize = PageSize.Fixed(width),
                contentPadding = PaddingValues(start = start, end = maxWidth - start - width, top = Above, bottom = Below),
                beyondViewportPageCount = 3,
                key = { cards[it].profile.id }
            ) { i ->
                val card = cards[i]
                val front = i == pager.currentPage
                fun away() = (i - pager.currentPage) - pager.currentPageOffsetFraction
                ProfileCardFace(
                    card = card,
                    contentAlpha = { (1f - away() * 1.4f).coerceIn(0f, 1f) },
                    onClick = { if (front) onOpen(card.profile.id) else scope.launch { pager.animateScrollToPage(i) } },
                    modifier = Modifier
                        .zIndex(-i.toFloat())
                        .graphicsLayer {
                            val r = away()
                            // The pager has already moved this card by r pages; replace that with the deck's own motion.
                            val laidOut = r * width.toPx()
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                            if (r < 0f) {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                translationX = r * (start + width + 26.dp).toPx() - laidOut
                                rotationZ = if (reduceMotion) 0f else r * 8f
                                alpha = if (r <= -1f) 0f else 1f
                            } else {
                                val depth = r.coerceAtMost(3f)
                                transformOrigin = TransformOrigin(1f, 0.5f)
                                translationX = depth * Peek.toPx() - laidOut
                                scaleX = 1f - Shrink * depth
                                scaleY = scaleX
                                alpha = (3f - r).coerceIn(0f, 1f)
                            }
                        }
                        // Only the front card has anything to read; the pager itself offers next and previous.
                        .then(if (front) Modifier else Modifier.clearAndSetSemantics { })
                )
            }
        }
        if (cards.size > 1) Dots(cards.size, pager.currentPage, Modifier.offset(y = (-26).dp))
    }
}

@Composable
private fun Dots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val c = Krono.colors
    Row(
        modifier.height(8.dp).clearAndSetSemantics { contentDescription = "Profile ${current + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 22.dp else 7.dp, label = "dot")
            val color by animateColorAsState(if (i == current) c.ink else c.inkFaint.copy(alpha = 0.45f), label = "dotColor")
            Box(Modifier.width(width).height(7.dp).clip(CircleShape).background(color))
        }
    }
}

/** The blank card: gradient, a lit top edge and a glow underneath in the judge's colour. */
@Composable
private fun CardSurface(judge: JudgeColors, modifier: Modifier = Modifier, label: String? = null, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val edge = remember { Brush.verticalGradient(0f to Color.White.copy(alpha = 0.4f), 0.14f to Color.White.copy(alpha = 0f)) }
    Box(
        modifier
            .height(cardHeight())
            .softShadow(judge.shadow.copy(alpha = if (Krono.colors.isDark) 0.42f else 0.55f), KronoShape.CardCorner, y = 26.dp, blur = 40.dp, spread = 18.dp)
            .softShadow(judge.shadow.copy(alpha = 0.18f), KronoShape.CardCorner, y = 3.dp, blur = 8.dp, spread = 0.dp)
            .then(if (onClick != null) Modifier.pressable(KronoShape.card, label = label, onClick = onClick) else Modifier.clip(KronoShape.card))
            .background(judge.brush)
            .border(1.2.dp, edge, KronoShape.card),
        content = content
    )
}

@Composable
internal fun ProfileCardFace(card: ProfileCard, modifier: Modifier = Modifier, contentAlpha: () -> Float = { 1f }, onClick: (() -> Unit)? = null) {
    val p = card.profile
    val judge = Krono.colors.judge(p.platform)
    val rated = (p.rating ?: 0) > 0
    val next = Tiers.next(p.platform, p.rating)
    val tier = Tiers.of(p.platform, p.rating)?.name ?: p.rank
    val change = card.history?.lastChange

    CardSurface(judge, modifier.fillMaxWidth(), label = "Open profile", onClick = onClick) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha() }) {
            card.history?.takeIf { it.isNotEmpty() }?.let { history ->
                val recent = remember(history, judge) { listOf(Curve(history.takeLast(20), judge.on)) }
                RatingCurve(recent, Modifier.align(Alignment.BottomStart).fillMaxWidth().height(136.dp))
            }
            CappedTextScale {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        JudgeChip(p.platform)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(p.platform.displayName, style = KronoType.title, color = judge.on, maxLines = 1)
                            Text(p.username, style = KronoType.meta, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (rated && change != null) Text(
                            signed(change), style = KronoType.label, color = judge.on,
                            modifier = Modifier.clip(CircleShape).background(judge.chip).padding(horizontal = 11.dp, vertical = 5.dp)
                                .semantics { contentDescription = "${signed(change)} in the last contest" }
                        )
                    }
                    Text(
                        (if (rated) p.rating else p.problemsSolved).toString(), style = KronoType.ratingCard, color = judge.on, maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(start = 18.dp, top = 22.dp)
                    )
                    Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp)) {
                        Text(
                            if (!rated) "Problems solved" else tier ?: "Rated",
                            style = KronoType.tier, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            when {
                                !rated -> "Your first rated contest starts the graph"
                                next != null -> "${next.min - p.rating!!} to ${next.name}"
                                else -> "${p.problemsSolved} solved"
                            },
                            style = KronoType.meta, color = judge.on, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** The deck before there's anything in it: one card that says what will be here, with the other judges waiting behind. */
@Composable
internal fun FirstCard(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val c = Krono.colors
    Box(modifier.content().padding(start = Gutter, end = Gutter, top = Above, bottom = 26.dp)) {
        listOf(Platform.CODECHEF to 2, Platform.LEETCODE to 1).forEach { (platform, depth) ->
            CardSurface(
                c.judge(platform),
                Modifier.fillMaxWidth().padding(end = 46.dp).graphicsLayer {
                    transformOrigin = TransformOrigin(1f, 0.5f)
                    translationX = depth * Peek.toPx() * 0.88f
                    scaleX = 1f - Shrink * depth
                    scaleY = scaleX
                }
            ) { }
        }
        val judge = c.judge(Platform.CODEFORCES)
        CardSurface(judge, Modifier.fillMaxWidth().padding(end = 46.dp)) {
            CappedTextScale {
                Column(Modifier.fillMaxSize().padding(24.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Platform.trackable.forEach { JudgeChip(it, on = judge) } }
                    Spacer(Modifier.weight(1f))
                    Text("Your ratings,\none swipe apart", style = KronoType.screenTitle, color = judge.on, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(8.dp))
                    Text("Add your handle on any judge and its rating, tier and graph get a card here.", style = KronoType.body, color = judge.on)
                    Spacer(Modifier.height(20.dp))
                    KButton("Add a profile", onClick = onAdd, tone = ButtonTone.OnCard, icon = KronoIcons.Plus)
                }
            }
        }
    }
}

@Composable
internal fun CarouselSkeleton(modifier: Modifier = Modifier) {
    Skeleton(modifier.content().padding(start = Gutter, end = Gutter, top = Above, bottom = 34.dp).height(cardHeight()), KronoShape.card)
}
