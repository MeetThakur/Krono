package com.meet11.krono.core.designsystem

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Color
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.theme.LightColors

/** Horizontal page margin, used by every screen. Loose text sits a little further in, level with what's inside the boxes. */
val Gutter = 20.dp
val TextGutter = 24.dp

/** Lines stay readable on tablets and in landscape instead of stretching edge to edge. */
val MaxContentWidth = 640.dp

fun Modifier.content(): Modifier = widthIn(max = MaxContentWidth).fillMaxWidth()

/** Space a scrolling screen leaves at its end so the last item clears the navigation bar it scrolls under. */
val LocalBottomSpace = staticCompositionLocalOf { 0.dp }

class Haptics(private val view: View) {
    fun tick() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun tap() { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
    fun confirm() {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        )
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

/** True when the user has turned animations off in system settings. */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Oversized numbers stop growing before they outgrow their card; everything else follows the user's text size. */
@Composable
fun CappedTextScale(max: Float = 1.3f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(max)), content = content)
}

/** Clickable that gives slightly under the finger. The scale lives in the draw phase, so content never recomposes. */
@Composable
fun Modifier.pressable(
    shape: Shape,
    enabled: Boolean = true,
    role: Role = Role.Button,
    label: String? = null,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.7f, stiffness = 1200f), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .clickable(interaction, ripple(), enabled = enabled, role = role, onClickLabel = label, onClick = onClick)
}

/** A wide, soft, coloured shadow. The platform's own can't be tinted enough to read as light from the card. */
fun Modifier.softShadow(color: Color, corner: Dp, y: Dp, blur: Dp, spread: Dp): Modifier =
    // Older GPUs' canvases ignore the blur and would draw a hard slab.
    if (Build.VERSION.SDK_INT < 28) this else drawWithCache {
        val paint = Paint().apply {
            this.color = color
            asFrameworkPaint().maskFilter = BlurMaskFilter(blur.toPx() * 0.85f, BlurMaskFilter.Blur.NORMAL)
        }
        val inset = spread.toPx()
        val r = (corner - spread).toPx().coerceAtLeast(1f)
        onDrawBehind {
            drawIntoCanvas { it.drawRoundRect(inset, inset + y.toPx(), size.width - inset, size.height - inset + y.toPx(), r, r, paint) }
        }
    }

private val BoxShadow = Color(0xFF3C280A)

private fun Modifier.boxShadow(dark: Boolean) = if (dark) this else this
    .softShadow(BoxShadow.copy(alpha = 0.16f), KronoShape.BoxCorner, y = 12.dp, blur = 28.dp, spread = 14.dp)
    .softShadow(BoxShadow.copy(alpha = 0.05f), KronoShape.BoxCorner, y = 1.dp, blur = 2.dp, spread = 0.dp)

/** The plain rounded box that lists, facts and settings live in. */
@Composable
fun KBox(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(vertical = 5.dp), content: @Composable ColumnScope.() -> Unit) {
    val c = Krono.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = Gutter).boxShadow(c.isDark).clip(KronoShape.box).background(c.surface).padding(padding),
        content = content
    )
}

/** One row of a [KBox] too long to compose at once. Together the rows look like a single box. */
@Composable
fun KBoxSlice(first: Boolean, last: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Krono.colors
    val top = if (first) KronoShape.BoxCorner else 0.dp
    val bottom = if (last) KronoShape.BoxCorner else 0.dp
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Gutter)
            .then(if (last) Modifier.boxShadow(c.isDark) else Modifier)
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(c.surface)
            .padding(top = if (first) 5.dp else 0.dp, bottom = if (last) 5.dp else 0.dp)
    ) { content() }
}

enum class ButtonTone { Primary, Quiet, OnCard }

@Composable
fun KButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    val (bg, fg) = when (tone) {
        ButtonTone.Primary -> c.ink to c.background
        ButtonTone.Quiet -> c.well to c.ink
        ButtonTone.OnCard -> Color.White to LightColors.ink
    }
    val alpha by animateFloatAsState(if (enabled || loading) 1f else 0.42f, label = "enabled")
    Row(
        modifier
            .graphicsLayer { this.alpha = alpha }
            .heightIn(min = 52.dp)
            .pressable(KronoShape.control, enabled = enabled && !loading) { haptics.tap(); onClick() }
            .background(bg)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = KronoType.button, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** An icon with a 48dp target, bare or on a rounded key. */
@Composable
fun KIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Krono.colors.ink,
    background: Color = Color.Transparent,
    enabled: Boolean = true,
    size: Dp = 26.dp
) {
    val haptics = rememberHaptics()
    val keyed = background != Color.Transparent
    Box(
        modifier
            .size(if (keyed) 52.dp else 48.dp)
            .pressable(if (keyed) KronoShape.control else CircleShape, enabled = enabled) { haptics.tap(); onClick() }
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(size))
    }
}

/** Every tab opens the same way: its name, large, and at most two actions. */
@Composable
fun ScreenHeader(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.content().padding(start = TextGutter, end = 13.dp).heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = KronoType.screenTitle, color = Krono.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

/** A heading over a box, with an optional quiet action on the right. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val c = Krono.colors
    Row(modifier.content().padding(start = TextGutter, end = 14.dp).heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = KronoType.section, color = c.ink, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null) Box(
            Modifier.heightIn(min = 46.dp).widthIn(min = 48.dp).pressable(KronoShape.control, label = actionLabel, onClick = onAction).padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterEnd
        ) { Text(action, style = KronoType.label, color = c.inkSoft) }
    }
}

/** Empty or problem state: says what's missing and offers the way out. */
@Composable
fun EmptyNote(title: String, message: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = Krono.colors
    KBox(modifier, PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
        Text(title, style = KronoType.section, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(message, style = KronoType.body, color = c.inkSoft)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = KronoShape.box) {
    Box(modifier.clip(shape).background(Krono.colors.well))
}

/** Two to four short options, one of them on. */
@Composable
fun <T> Segments(options: List<T>, selected: T, onSelect: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    Row(modifier.clip(KronoShape.control).background(c.well).padding(4.dp).selectableGroup()) {
        options.forEach { option ->
            val on = option == selected
            val bg by animateColorAsState(if (on) c.ink else c.ink.copy(alpha = 0f), label = "segment")
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(KronoShape.chip)
                    .background(bg)
                    .selectable(on, role = Role.RadioButton) { if (!on) { haptics.tick(); onSelect(option) } }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label(option), style = KronoType.label, color = if (on) c.background else c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Keeps scrolled content from running through the clock and battery. */
@Composable
fun StatusBarScrim(visible: Boolean = true, color: Color = Krono.colors.background) {
    if (visible) Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(color))
}

/** How far along something is. */
@Composable
fun Meter(progress: () -> Float, modifier: Modifier = Modifier, fill: Color = Krono.colors.good, track: Color = Krono.colors.well) {
    Spacer(
        modifier.fillMaxWidth().height(10.dp).drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(track, cornerRadius = r)
            val p = progress().coerceIn(0f, 1f)
            if (p > 0f) drawRoundRect(fill, size = Size((size.width * p).coerceAtLeast(size.height), size.height), cornerRadius = r)
        }
    )
}
