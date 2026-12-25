package com.meet11.krono.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.core.content.res.ResourcesCompat
import com.meet11.krono.R
import com.meet11.krono.core.designsystem.mark
import com.meet11.krono.core.designsystem.signed
import com.meet11.krono.core.designsystem.smooth
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.JudgeColors
import com.meet11.krono.core.theme.KronoColors
import com.meet11.krono.core.theme.LightColors
import com.meet11.krono.domain.model.DailyGoal
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.Tiers
import com.meet11.krono.domain.model.lastChange
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One line of the Up next widget, already put into words. */
internal data class WidgetContest(val platform: Platform, val name: String, val time: String, val live: Boolean, val reminder: Boolean)

/**
 * Draws a widget at one size, in dp. Launchers can't load an app's own fonts or gradients, so the widgets are
 * pictures; that's what lets a card on the home screen look like the card in the app.
 */
internal class WidgetArt(private val context: Context, private val width: Float, private val height: Float) {
    private val density = context.resources.displayMetrics.density
    // The system caps how much bitmap a widget may carry, which a card on a large tablet would run into.
    private val scale = min(density, sqrt(MAX_PIXELS / (width * height)))
    private val textScale = context.resources.configuration.fontScale.coerceIn(0.9f, 1.15f)
    private val bitmap = Bitmap.createBitmap((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap).apply { scale(scale, scale) }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val font = ResourcesCompat.getFont(context, R.font.bricolage_grotesque)
    private val corner = if (Build.VERSION.SDK_INT >= 31) context.resources.getDimension(android.R.dimen.system_app_widget_background_radius) / density else 26f
    private val whole = RectF(0f, 0f, width, height)

    /** The profile's card: logo, rating, tier and graph. */
    fun card(profile: Profile, history: List<RatingPoint>?): Bitmap {
        val judge = LightColors.judge(profile.platform)
        val on = judge.on.toArgb()
        val rated = (profile.rating ?: 0) > 0
        val change = history?.lastChange.takeIf { rated }
        val wide = width >= WIDE
        surface(judge)

        var y = PAD
        if (height >= 105) {
            tile(profile.platform, judge, PAD, y, 32f, raised = true)
            var right = width - PAD
            if (change != null) {
                val pen = pen(13.5f, 650, 15f, on)
                val w = pen.measureText(signed(change)) + 20
                fill.color = judge.chip.toArgb()
                canvas.drawRoundRect(RectF(right - w, y + 3, right, y + 29), 13f, 13f, fill)
                canvas.drawText(signed(change), right - w + 10, y + 16 - pen.middle(), pen)
                right -= w + 8
            }
            if (wide) text(profile.username, PAD + 42, y + 16, right, pen(15f, 700, 15f, on), centred = true)
            y += 32 + 9
        }

        val number = (if (rated) profile.rating!! else profile.problemsSolved).toString()
        val size = min(min((width - 2 * PAD) / (0.6f * number.length.coerceAtLeast(3)), height * 0.33f), 76f)
        val big = pen(size, 760, 84f, on, tracking = -0.038f, scaled = false)
        y += size * 0.7f
        canvas.drawText(number, PAD - size * 0.03f, y, big)

        val tier = Tiers.of(profile.platform, profile.rating)?.name ?: profile.rank ?: "Rated"
        val next = Tiers.next(profile.platform, profile.rating)
        y += 20 * textScale
        val label = if (rated) tier else "Problems solved"
        val pen = pen(15.5f, 750, 24f, on, -0.02f)
        // "International Grandmaster" is long for a small card: a little smaller beats cut short.
        pen.textSize *= ((width - 2 * PAD - 1) / pen.measureText(label)).coerceIn(0.7f, 1f)
        text(label, PAD, y, width - PAD, pen)
        if (rated && next != null && height >= 190) {
            y += 17 * textScale
            text("${next.min - profile.rating!!} to ${next.name}", PAD, y, width - PAD, pen(13f, 550, 15f, on))
        }

        if (!history.isNullOrEmpty() && height - y >= 34) curve(history.takeLast(20), y + 8, on)
        return bitmap
    }

    /** The card before there's a profile to put on it. */
    fun blankCard(): Bitmap {
        val judge = LightColors.judge(Platform.CODEFORCES)
        surface(judge)
        tile(Platform.CODEFORCES, judge, PAD, PAD, 32f, raised = true)
        text("Your rating here", PAD, height - PAD - 20 * textScale, width - PAD, pen(16.5f, 750, 24f, judge.on.toArgb(), -0.02f))
        text("Tap to add a profile", PAD, height - PAD, width - PAD, pen(13f, 550, 15f, judge.on.toArgb()))
        return bitmap
    }

    fun contests(contests: List<WidgetContest>, practice: DailyGoal, c: KronoColors): Bitmap {
        val ink = c.ink.toArgb()
        val soft = c.inkSoft.toArgb()
        fill.color = c.surface.toArgb()
        canvas.drawRoundRect(whole, corner, corner, fill)

        var right = width - PAD
        if (width >= WIDE) {
            val note = if (practice.currentStreak > 0) "${practice.currentStreak} day streak" else "${practice.solvedToday} of ${practice.targetProblems} solved today"
            val pen = pen(13f, 650, 15f, soft)
            right -= pen.measureText(note)
            canvas.drawText(note, right, PAD + 16, pen)
        }
        text("Up next", PAD, PAD + 16, right - 8, pen(17f, 750, 24f, ink, -0.022f))

        val top = PAD + 28
        if (contests.isEmpty()) {
            text("Nothing scheduled yet", PAD, top + 18, width - PAD, pen(14f, 550, 15f, soft))
            return bitmap
        }
        val row = 38f + 8 * textScale
        val room = rows(height, textScale)
        contests.take(room).forEachIndexed { i, contest ->
            val y = top + i * row
            tile(contest.platform, c.judge(contest.platform), PAD, y + 4, 34f)
            var end = width - PAD
            if (contest.reminder) {
                icon(KronoIcons.BellOn, end - 18, y + 12, 18f, ink)
                end -= 26
            }
            text(contest.name, PAD + 45, y + 17, end, pen(15f, 700, 15f, ink, -0.015f))
            text(contest.time, PAD + 45, y + 18 + 15 * textScale, end, pen(13f, 550, 15f, if (contest.live) c.good.toArgb() else soft))
        }
        return bitmap
    }

    private fun surface(judge: JudgeColors) {
        // The same 165 degree drift as the cards in the app.
        val half = (width * 0.259f + height * 0.966f) / 2
        fill.shader = LinearGradient(
            width / 2 - 0.259f * half, height / 2 - 0.966f * half, width / 2 + 0.259f * half, height / 2 + 0.966f * half,
            judge.top.toArgb(), judge.bottom.toArgb(), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(whole, corner, corner, fill)
        fill.shader = null
    }

    private fun curve(history: List<RatingPoint>, top: Float, color: Int) {
        val floor = height - 14
        val low = history.minOf { it.rating }
        val range = (history.maxOf { it.rating } - low).coerceAtLeast(1)
        val plot = width - 24
        val points = history.mapIndexed { i, p ->
            Offset(if (history.size == 1) plot else plot * i / history.lastIndex, floor - (floor - top - 6) * (p.rating - low) / range)
        }
        val end = points.last()
        val line = smooth(points).asAndroidPath()
        val area = Path(line).apply { lineTo(width, end.y); lineTo(width, height); lineTo(0f, height); close() }

        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(whole, corner, corner, Path.Direction.CW) })
        fill.shader = LinearGradient(0f, points.minOf { it.y }, 0f, height, color.alpha(0.26f), color.alpha(0f), Shader.TileMode.CLAMP)
        canvas.drawPath(area, fill)
        fill.shader = null
        canvas.drawPath(line, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        })
        canvas.restore()
        fill.color = color.alpha(0.25f)
        canvas.drawCircle(end.x, end.y, 9f, fill)
        fill.color = color
        canvas.drawCircle(end.x, end.y, 5f, fill)
    }

    /** The judge's logo: raised on its own card, on a tile of its colour anywhere else. */
    private fun tile(platform: Platform, judge: JudgeColors, x: Float, y: Float, size: Float, raised: Boolean = false) {
        val box = RectF(x, y, x + size, y + size)
        fill.color = judge.chip.toArgb()
        fill.shader = if (raised) null else LinearGradient(x, y, x, y + size, judge.top.toArgb(), judge.bottom.toArgb(), Shader.TileMode.CLAMP)
        if (!raised) fill.alpha = 255
        canvas.drawRoundRect(box, size * 0.35f, size * 0.35f, fill)
        fill.shader = null
        platform.mark?.let { icon(it, x + size * 0.25f, y + size * 0.25f, size * 0.5f, judge.on.toArgb()) }
    }

    private fun icon(vector: ImageVector, x: Float, y: Float, size: Float, color: Int) {
        fill.color = color
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(size / vector.viewportWidth, size / vector.viewportHeight)
        vector.root.forEach { if (it is VectorPath) canvas.drawPath(it.pathData.toPath().asAndroidPath(), fill) }
        canvas.restore()
    }

    private fun text(text: String, x: Float, baseline: Float, end: Float, pen: TextPaint, centred: Boolean = false) {
        if (end <= x) return
        val fitted = TextUtils.ellipsize(text, pen, end - x, TextUtils.TruncateAt.END).toString()
        canvas.drawText(fitted, x, if (centred) baseline - pen.middle() else baseline, pen)
    }

    private fun TextPaint.middle() = (ascent() + descent()) / 2

    private fun pen(size: Float, weight: Int, opticalSize: Float, color: Int, tracking: Float = 0f, scaled: Boolean = true) =
        TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            typeface = font
            fontVariationSettings = "'wght' $weight, 'wdth' 100, 'opsz' $opticalSize"
            textSize = if (scaled) size * textScale else size
            letterSpacing = tracking
            this.color = color
        }

    companion object {
        private const val PAD = 16f
        private const val WIDE = 250f
        private const val MAX_PIXELS = 1_300_000f

        /** How many contests fit under the heading. */
        fun rows(height: Float, textScale: Float = 1f): Int = ((height - PAD - 28 - 8) / (38f + 8 * textScale)).toInt().coerceIn(1, 8)

        private fun Int.alpha(a: Float) = (this and 0xFFFFFF) or ((a * 255).roundToInt() shl 24)
    }
}
