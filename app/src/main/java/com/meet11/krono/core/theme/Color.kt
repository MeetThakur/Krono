package com.meet11.krono.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import com.meet11.krono.domain.model.Platform

/** One judge's card: a soft vertical gradient, the text on it, the glow under it and a second line colour for a rival. */
@Immutable
data class JudgeColors(val top: Color, val bottom: Color, val on: Color, val shadow: Color, val rival: Color) {
    /** Raised spots on the card: the logo tile and the rating change. */
    val chip: Color get() = Color.White.copy(alpha = if (darkText) 0.45f else 0.18f)
    val darkText: Boolean get() = on != Color.White
    val brush: Brush get() = SoftGradient(top, bottom)
}

/** Top to bottom with a slight drift to the right (165 degrees), at any size. */
private data class SoftGradient(val from: Color, val to: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val half = (size.width * DX + size.height * DY) / 2
        return LinearGradientShader(
            Offset(size.width / 2 - DX * half, size.height / 2 - DY * half),
            Offset(size.width / 2 + DX * half, size.height / 2 + DY * half),
            listOf(from, to)
        )
    }

    private companion object {
        const val DX = 0.259f
        const val DY = 0.966f
    }
}

/**
 * The page is warm paper and ink. Colour belongs to the judges: their cards and their logos. [good], [bad] and
 * [warn] are for rating changes and problems.
 */
@Immutable
data class KronoColors(
    val isDark: Boolean,
    val background: Color,
    /** White boxes, sheets and the navigation bar. */
    val surface: Color,
    /** A dent in a surface: text fields, unselected options, empty squares. */
    val well: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val good: Color,
    val bad: Color,
    val warn: Color
) {
    fun judge(platform: Platform): JudgeColors = when (platform) {
        Platform.CODEFORCES -> Codeforces
        Platform.LEETCODE -> LeetCode
        Platform.CODECHEF -> CodeChef
        Platform.ATCODER -> AtCoder
        else -> Other
    }
}

private val Ink = Color(0xFF17140F)

private val Codeforces = JudgeColors(Color(0xFF4A5BF2), Color(0xFF2F3FD6), Color.White, Color(0xFF2F3FD6), Color(0xFFFFDC7A))
private val LeetCode = JudgeColors(Color(0xFFFFCB45), Color(0xFFFBB417), Ink, Color(0xFFD69200), Color(0xFF2F35C8))
private val CodeChef = JudgeColors(Color(0xFFFF8A5E), Color(0xFFF2683A), Ink, Color(0xFFD65424), Color(0xFF2A2C9E))
private val AtCoder = JudgeColors(Color(0xFF6ADBB0), Color(0xFF3FC395), Ink, Color(0xFF1E966C), Color(0xFF3432BE))
private val Other = JudgeColors(Color(0xFF6B655A), Color(0xFF4C473E), Color.White, Color(0xFF4C473E), Color(0xFFFFDC7A))

val LightColors = KronoColors(
    isDark = false,
    background = Color(0xFFF4F2EE),
    surface = Color(0xFFFFFFFF),
    well = Color(0xFFEFECE6),
    ink = Ink,
    inkSoft = Color(0xFF5D574D),
    inkFaint = Color(0xFF6E675B),
    good = Color(0xFF0E7A48),
    bad = Color(0xFFC0421A),
    warn = Color(0xFF8A4A00)
)

val DarkColors = KronoColors(
    isDark = true,
    background = Color(0xFF131210),
    surface = Color(0xFF211F1B),
    well = Color(0xFF312E28),
    ink = Color(0xFFFBF8F1),
    inkSoft = Color(0xFFB9B2A4),
    inkFaint = Color(0xFFA19A8C),
    good = Color(0xFF5FD39A),
    bad = Color(0xFFFF9A70),
    warn = Color(0xFFFFC069)
)
