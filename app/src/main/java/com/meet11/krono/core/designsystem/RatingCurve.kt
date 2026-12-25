package com.meet11.krono.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.meet11.krono.domain.model.RatingPoint
import kotlin.math.abs
import kotlin.math.floor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Immutable
data class Curve(val points: List<RatingPoint>, val color: Color)

/** The rating at a moment: whatever the last contest before it left you with. */
fun List<RatingPoint>.at(time: Long): RatingPoint? = lastOrNull { it.timestamp <= time }

/**
 * Rating history along the foot of a card, filled underneath and marked at today. The first curve leads: it gets
 * the fill, and it's the one a finger snaps to.
 *
 * One person's contests are evenly spaced, so a busy month isn't a wall. Two people share a calendar instead.
 * With [onScrub], dragging or tapping reads out a contest; it reports null when the finger lifts.
 */
@Composable
fun RatingCurve(
    curves: List<Curve>,
    modifier: Modifier = Modifier,
    endInset: Dp = 30.dp,
    stroke: Dp = 3.6.dp,
    description: String? = null,
    onScrub: ((Long?) -> Unit)? = null
) {
    val drawable = remember(curves) { curves.filter { it.points.isNotEmpty() } }
    if (drawable.isEmpty()) return
    val haptics = rememberHaptics()
    val report by rememberUpdatedState(onScrub)
    var scrub by remember(drawable) { mutableStateOf<Long?>(null) }
    val frame = remember(drawable) { Frame(drawable) }
    val lead = drawable.first().points

    fun pick(x: Float, plotWidth: Float) {
        val nearest = lead.indices.minBy { abs(frame.fraction(0, it) * plotWidth - x) }.let { lead[it].timestamp }
        if (nearest != scrub) {
            scrub = nearest
            haptics.tick()
            report?.invoke(nearest)
        }
    }
    fun release() { scrub = null; report?.invoke(null) }

    val touch = if (onScrub == null) Modifier else Modifier
        .pointerInput(drawable) {
            // A tap pins a contest so it can be read without covering it; tapping it again lets go.
            detectTapGestures { at ->
                val before = scrub
                pick(at.x, size.width - endInset.toPx())
                if (scrub == before) release()
            }
        }
        .pointerInput(drawable) {
            detectHorizontalDragGestures(
                onDragStart = { pick(it.x, size.width - endInset.toPx()) },
                onDragEnd = ::release,
                onDragCancel = ::release
            ) { change, _ -> change.consume(); pick(change.position.x, size.width - endInset.toPx()) }
        }

    Spacer(
        modifier
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .then(touch)
            .drawWithCache {
                val lines = drawable.indices.map { frame.place(it, size.width - endInset.toPx(), size.height, 14.dp.toPx()) }
                val paths = lines.map(::smooth)
                val end = lines.first().last()
                val area = Path().apply {
                    addPath(paths.first())
                    lineTo(size.width, end.y)
                    lineTo(size.width, size.height)
                    lineTo(if (lead.size == 1) 0f else lines.first().first().x, size.height)
                    close()
                }
                val color = drawable.first().color
                val fill = Brush.verticalGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0f)), startY = lines.first().minOf { it.y })
                val pen = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    drawPath(area, fill)
                    for (i in drawable.indices.reversed()) drawPath(paths[i], drawable[i].color, style = pen)
                    val moment = scrub
                    if (moment != null) {
                        val i = lead.indexOfFirst { it.timestamp == moment }
                        if (i >= 0) lines.first()[i].x.let { x -> drawLine(color.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx()) }
                    }
                    for (i in drawable.indices.reversed()) {
                        val points = drawable[i].points
                        val at = if (moment == null) points.lastIndex else points.indexOfLast { it.timestamp <= moment }
                        val p = lines[i].getOrNull(at) ?: continue
                        if (i == 0) drawCircle(color.copy(alpha = 0.25f), 12.dp.toPx(), p)
                        drawCircle(drawable[i].color, (if (i == 0) 6.5.dp else 6.dp).toPx(), p)
                    }
                }
            }
    )
}

/** Where each contest falls across the plot, shared by every curve on it. */
private class Frame(private val curves: List<Curve>) {
    private val all = curves.flatMap { it.points }
    private val low = all.minOf { it.rating }
    private val range = (all.maxOf { it.rating } - low).coerceAtLeast(1)
    private val start = all.minOf { it.timestamp }
    private val span = (all.maxOf { it.timestamp } - start).coerceAtLeast(1)

    fun fraction(curve: Int, i: Int): Float {
        val points = curves[curve].points
        return when {
            points.size == 1 -> 1f
            curves.size == 1 -> i.toFloat() / points.lastIndex
            else -> ((points[i].timestamp - start).toDouble() / span).toFloat()
        }
    }

    fun place(curve: Int, width: Float, height: Float, top: Float): List<Offset> {
        val floor = height * 0.8f
        return curves[curve].points.mapIndexed { i, p ->
            Offset(width * fraction(curve, i), floor - (floor - top) * (p.rating - low) / range)
        }
    }
}

/** A curve through every point that never overshoots one: a peak in the drawing is always a real rating. */
internal fun smooth(points: List<Offset>): Path = Path().apply {
    val first = points.first()
    // A single contest still reads as a level rather than a stray dot.
    if (points.size == 1) { moveTo(0f, first.y); lineTo(first.x, first.y); return@apply }
    val slope = FloatArray(points.size - 1) { i ->
        val dx = points[i + 1].x - points[i].x
        if (dx <= 0f) 0f else (points[i + 1].y - points[i].y) / dx
    }
    val tangent = FloatArray(points.size) { i ->
        when {
            i == 0 -> slope.first()
            i == points.lastIndex -> slope.last()
            slope[i - 1] * slope[i] <= 0f -> 0f
            else -> 2 * slope[i - 1] * slope[i] / (slope[i - 1] + slope[i])
        }
    }
    moveTo(first.x, first.y)
    for (i in 0 until points.lastIndex) {
        val a = points[i]
        val b = points[i + 1]
        val third = (b.x - a.x) / 3
        cubicTo(a.x + third, a.y + tangent[i] * third, b.x - third, b.y - tangent[i + 1] * third, b.x, b.y)
    }
}
