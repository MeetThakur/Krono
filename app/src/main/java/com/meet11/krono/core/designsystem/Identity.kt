package com.meet11.krono.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.JudgeColors
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.domain.model.Platform

val Platform.mark: ImageVector?
    get() = when (this) {
        Platform.CODEFORCES -> KronoIcons.Codeforces
        Platform.LEETCODE -> KronoIcons.LeetCode
        Platform.CODECHEF -> KronoIcons.CodeChef
        Platform.ATCODER -> KronoIcons.AtCoder
        else -> null
    }

@Composable
fun PlatformMark(platform: Platform, modifier: Modifier = Modifier, size: Dp = 20.dp, tint: Color = Krono.colors.ink, described: Boolean = false) {
    val mark = platform.mark
    if (mark != null) {
        Icon(mark, contentDescription = platform.displayName.takeIf { described }, tint = tint, modifier = modifier.size(size))
    } else {
        Box(modifier.size(size), contentAlignment = Alignment.Center) {
            Text(platform.shortCode, style = KronoType.small, color = tint, maxLines = 1)
        }
    }
}

/** The judge's logo on a tile of its own colour. This is how contests are told apart everywhere in the app. */
@Composable
fun JudgeTile(platform: Platform, modifier: Modifier = Modifier, size: Dp = 40.dp, faded: Boolean = false, described: Boolean = true) {
    val judge = Krono.colors.judge(platform)
    Box(
        modifier.size(size).graphicsLayer { alpha = if (faded) 0.55f else 1f }.clip(RoundedCornerShape(size * 0.35f)).background(judge.brush),
        contentAlignment = Alignment.Center
    ) { PlatformMark(platform, size = size * 0.48f, tint = judge.on, described = described) }
}

/** The same tile as it appears on the judge's own card. */
@Composable
fun JudgeChip(platform: Platform, modifier: Modifier = Modifier, on: JudgeColors = Krono.colors.judge(platform)) {
    Box(modifier.size(40.dp).clip(KronoShape.chip).background(on.chip), contentAlignment = Alignment.Center) {
        PlatformMark(platform, size = 20.dp, tint = on.on)
    }
}

/** The person's photo over the judge's tile, so a missing or slow photo never leaves a hole. */
@Composable
fun Avatar(url: String?, platform: Platform, modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).clearAndSetSemantics { }) {
        JudgeChip(platform)
        val real = url?.takeUnless { it.isBlank() || it.contains("no-title") || it.contains("no-avatar") }
        if (real != null) {
            AsyncImage(
                model = if (real.startsWith("//")) "https:$real" else real,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(KronoShape.chip)
            )
        }
    }
}

fun signed(change: Int): String = when {
    change > 0 -> "+$change"
    change < 0 -> "\u2212${-change}"
    else -> "0"
}

@Composable
fun changeColor(change: Int): Color = when {
    change > 0 -> Krono.colors.good
    change < 0 -> Krono.colors.bad
    else -> Krono.colors.inkSoft
}
