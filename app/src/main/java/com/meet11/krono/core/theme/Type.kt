package com.meet11.krono.core.theme

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.meet11.krono.R
import kotlinx.coroutines.flow.map

/** Bricolage Grotesque, drawn for the size it's shown at: sturdier when small, tighter and sharper when large. */
@OptIn(ExperimentalTextApi::class)
private fun bricolage(opticalSize: Float, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(
            R.font.bricolage_grotesque, FontWeight(w),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(w), FontVariation.width(100f), FontVariation.Setting("opsz", opticalSize)
            )
        )
    }
)

private val Text = bricolage(15f, 450, 550, 650, 700)
private val Title = bricolage(24f, 750)
private val Display = bricolage(84f, 760)

private fun text(size: Float, line: Float, weight: Int, tracking: Float = 0f) = TextStyle(
    fontFamily = Text, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.em
)

private fun title(size: Float, line: Float, tracking: Float) = TextStyle(
    fontFamily = Title, fontWeight = FontWeight(750), fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.em
)

/** Big numbers sit in a box their own height, so spacing around them is what the layout says it is. */
private fun display(size: Float, tracking: Float) = TextStyle(
    fontFamily = Display, fontWeight = FontWeight(760), fontSize = size.sp, lineHeight = (size * 0.9f).sp, letterSpacing = tracking.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)

object KronoType {
    val screenTitle = title(28f, 34f, -0.03f)
    val heading = title(24f, 29f, -0.028f)
    val section = title(19f, 24f, -0.022f)
    val day = title(17f, 22f, -0.02f)
    val tier = title(19f, 23f, -0.02f)

    val button = text(16f, 20f, 700)
    val title = text(16.5f, 20f, 700, -0.015f)
    val body = text(15.5f, 22f, 450)
    val label = text(15f, 20f, 650)
    val meta = text(14f, 18.5f, 550)
    val small = text(12.5f, 16f, 650)

    val ratingProfile = display(92f, -0.038f)
    val ratingCard = display(84f, -0.038f)
    val ratingVersus = display(54f, -0.036f)
    val stat = title(23f, 26f, -0.035f)
    val rating = title(19f, 24f, -0.03f)
}

/** Material components (menus, snackbars, dialogs) read these. */
val KronoTypography = Typography(
    titleLarge = KronoType.title,
    titleMedium = KronoType.title,
    bodyLarge = KronoType.body,
    bodyMedium = KronoType.body,
    bodySmall = KronoType.meta,
    labelLarge = KronoType.label,
    labelMedium = KronoType.small,
    labelSmall = KronoType.small,
    headlineSmall = KronoType.heading
)
