package com.meet11.krono.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.meet11.krono.core.theme.Krono
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private val Gap = 3.dp
private val IdealCell = 17.dp

/**
 * The year-in-squares every judge shows on a profile, for all of them together. A full-strength square is a day
 * the goal was met, lighter ones fell short, so the pattern says something about the goal and not just volume.
 */
@Composable
fun PracticeGrid(
    history: Map<LocalDate, Int>,
    goal: Int,
    today: LocalDate,
    selected: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Krono.colors
    val full = c.good
    val haptics = rememberHaptics()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val weeks = ((maxWidth + Gap) / (IdealCell + Gap)).toInt().coerceIn(8, 53)
        val step = (maxWidth + Gap) / weeks
        val cell = step - Gap
        val firstDay = remember(today, weeks) {
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
        }
        val active = remember(history, firstDay) { history.count { it.key >= firstDay && it.value > 0 } }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(cell * 7 + Gap * 6)
                .semantics { contentDescription = "Practised on $active days in the last $weeks weeks" }
                .pointerInput(firstDay, today, selected, step) {
                    detectTapGestures { at ->
                        val px = step.toPx()
                        val day = firstDay.plusDays((at.x / px).toLong() * 7 + (at.y / px).toLong().coerceIn(0, 6))
                        if (!day.isAfter(today)) {
                            haptics.tick()
                            onSelect(day.takeIf { it != selected })
                        }
                    }
                }
        ) {
            val s = cell.toPx()
            val px = step.toPx()
            for (i in 0..ChronoUnit.DAYS.between(firstDay, today).toInt()) {
                val day = firstDay.plusDays(i.toLong())
                val row = i % 7
                val x = (i / 7) * px
                val n = history[day] ?: 0
                val color = when {
                    n <= 0 -> c.well
                    n >= goal -> full
                    n * 2 >= goal -> lerp(c.well, full, 0.62f)
                    else -> lerp(c.well, full, 0.34f)
                }
                val at = Offset(x, row * px)
                val r = CornerRadius(s * 0.28f)
                drawRoundRect(color, at, Size(s, s), r)
                if (day == selected || (selected == null && day == today)) {
                    drawRoundRect(c.ink, at, Size(s, s), r, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}
