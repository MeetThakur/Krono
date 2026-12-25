package com.meet11.krono.presentation.common

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.meet11.krono.core.designsystem.JudgeTile
import com.meet11.krono.core.designsystem.KButton
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.TextGutter
import com.meet11.krono.core.designsystem.addToCalendar
import com.meet11.krono.core.designsystem.openUrl
import com.meet11.krono.core.designsystem.rememberHaptics
import com.meet11.krono.core.designsystem.shareContest
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.util.formatCountdownShort
import com.meet11.krono.core.util.formatDuration
import com.meet11.krono.core.util.rememberNow
import com.meet11.krono.core.util.rememberTimeFormatter
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Overlap
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.domain.model.contestTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KronoSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Krono.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
        contentColor = c.ink,
        shape = KronoShape.sheet,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 18.dp).size(width = 40.dp, height = 5.dp).background(c.inkFaint.copy(alpha = 0.45f), CircleShape))
        }
    ) {
        // The sheet's window picks its status icons from the phone's theme, not the app's. The scrim behind
        // them is always dark, so they're always light.
        val view = LocalView.current
        LaunchedEffect(view) {
            (view.parent as? DialogWindowProvider)?.window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = false
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TextGutter)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            content = content
        )
    }
}

/** Picks a judge and a handle. Errors stay in the sheet, next to what caused them. */
@Composable
fun AddHandleSheet(
    title: String,
    /** Whose handle the field asks for: "Your" or "Their". */
    hint: String,
    confirmLabel: String,
    isLoading: Boolean,
    error: String?,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Platform, String) -> Unit,
    initialPlatform: Platform = Platform.CODEFORCES
) {
    val c = Krono.colors
    var platform by rememberSaveable { mutableStateOf(initialPlatform) }
    var handle by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        if (handle.isNotBlank() && !isLoading) {
            keyboard?.hide()
            onConfirm(platform, handle.trim())
        }
    }
    KronoSheet(onDismiss) {
        SheetTitle(title)
        Spacer(Modifier.height(18.dp))
        PlatformPicker(Platform.trackable, setOf(platform), enabled = !isLoading) { platform = it; onEdit() }
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            value = handle,
            onValueChange = { v -> handle = v.filterNot { it.isWhitespace() }.removePrefix("@").take(40); onEdit() },
            singleLine = true,
            enabled = !isLoading,
            textStyle = KronoType.title.copy(color = c.ink),
            cursorBrush = SolidColor(c.ink),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "${platform.displayName} handle"
                if (error != null) error(error)
            },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(KronoShape.control)
                        .background(c.well)
                        .border(1.5.dp, if (error != null) c.bad else Color.Transparent, KronoShape.control)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (handle.isEmpty()) Text("$hint ${platform.displayName} handle", style = KronoType.body, color = c.inkFaint)
                    inner()
                }
            }
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, style = KronoType.meta, color = c.bad, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Spacer(Modifier.height(16.dp))
        KButton(confirmLabel, onClick = submit, enabled = handle.isNotBlank(), loading = isLoading, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = KronoType.heading, color = Krono.colors.ink, modifier = Modifier.semantics { heading() })
}

/** The judges side by side in their own colours. One can be on, or several with [multiple]. */
@Composable
fun PlatformPicker(options: List<Platform>, selected: Set<Platform>, enabled: Boolean = true, multiple: Boolean = false, onSelect: (Platform) -> Unit) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = if (multiple) Modifier else Modifier.selectableGroup()) {
        options.forEach { p ->
            val on = p in selected
            val pick = { haptics.tick(); onSelect(p) }
            Column(
                Modifier
                    .weight(1f)
                    .clip(KronoShape.control)
                    .background(c.well)
                    .border(2.dp, if (on) c.ink else Color.Transparent, KronoShape.control)
                    .then(
                        if (multiple) Modifier.toggleable(on, enabled = enabled, role = Role.Checkbox) { pick() }
                        else Modifier.selectable(on, enabled = enabled, role = Role.RadioButton, onClick = pick)
                    )
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                JudgeTile(p, described = false)
                Spacer(Modifier.height(7.dp))
                Text(p.displayName, style = KronoType.small, color = c.ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun GoalSheet(currentTarget: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    val c = Krono.colors
    var value by rememberSaveable { mutableIntStateOf(currentTarget.coerceIn(1, 99)) }
    KronoSheet(onDismiss) {
        SheetTitle("Daily goal")
        Spacer(Modifier.height(4.dp))
        Text("Problems you want to solve each day.", style = KronoType.body, color = c.inkSoft)
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            KIconButton(KronoIcons.Minus, "One fewer", onClick = { value-- }, enabled = value > 1, background = c.well, tint = if (value > 1) c.ink else c.inkFaint)
            Text(
                value.toString(),
                style = KronoType.ratingCard,
                color = c.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(148.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
            KIconButton(KronoIcons.Plus, "One more", onClick = { value++ }, enabled = value < 99, background = c.well)
        }
        Spacer(Modifier.height(20.dp))
        KButton(if (value == currentTarget) "Keep $value a day" else "Set to $value a day", onClick = { onSelect(value) }, modifier = Modifier.fillMaxWidth())
    }
}

/** Everything about one contest, and every action on it, so list rows can stay quiet. */
@Composable
fun ContestSheet(
    contest: Contest,
    overlap: Overlap?,
    leadMinutes: Int,
    onToggleReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = Krono.colors
    val context = LocalContext.current
    val fmt = rememberTimeFormatter()
    val now by rememberNow(1_000L)
    val live = contest.isLiveAt(now)
    val finished = contest.isFinishedAt(now)

    KronoSheet(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            JudgeTile(contest.platform, described = false)
            Spacer(Modifier.width(12.dp))
            Text(contest.platform.displayName, style = KronoType.title, color = c.ink)
        }
        Spacer(Modifier.height(14.dp))
        val title = remember(contest.name) { contestTitle(contest.name) }
        Text(title.main, style = KronoType.screenTitle, color = c.ink, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
        if (title.note != null) {
            Spacer(Modifier.height(4.dp))
            Text(title.note, style = KronoType.title, color = c.inkSoft)
        }
        Spacer(Modifier.height(18.dp))

        Fact("When", "${fmt.relativeDay(contest.startTime)}, ${fmt.timeRange(contest.startTime, contest.effectiveEndTime)}")
        Fact("Length", formatDuration(contest.durationMillis))
        Fact(
            when { live -> "Ends in"; finished -> "Ended"; else -> "Starts in" },
            when {
                live -> formatCountdownShort(contest.effectiveEndTime - now)
                finished -> fmt.dayAndTime(contest.effectiveEndTime)
                else -> formatCountdownShort(contest.startTime - now)
            }
        )
        if (overlap != null && !finished) {
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Top) {
                Icon(KronoIcons.Warning, contentDescription = null, tint = c.warn, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Overlaps ${overlap.with.name} by ${formatDuration(overlap.millis)}.",
                    style = KronoType.body, color = c.warn
                )
            }
        }

        if (!live && !finished) {
            Spacer(Modifier.height(14.dp))
            val tooLate = !contest.reminderSet && contest.startTime - now <= leadMinutes * 60_000L
            SwitchRow(
                title = "Remind me",
                detail = if (tooLate) "Starts too soon for a reminder" else "${leadText(leadMinutes)} before it starts",
                checked = contest.reminderSet,
                enabled = !tooLate,
                onChange = { onToggleReminder() }
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton(
                when { live -> "Enter contest"; else -> "Open on ${contest.platform.displayName}" },
                onClick = { openUrl(context, contest.url) },
                enabled = !contest.url.isNullOrBlank(),
                modifier = Modifier.weight(1f)
            )
            if (!finished) KIconButton(KronoIcons.CalendarPlus, "Add to calendar", onClick = { addToCalendar(context, contest) }, background = c.well)
            KIconButton(KronoIcons.Share, "Share", onClick = { shareContest(context, contest, fmt.dayAndTime(contest.startTime)) }, background = c.well)
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    val c = Krono.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = KronoType.body, color = c.inkSoft, modifier = Modifier.width(92.dp))
        Text(value, style = KronoType.title, color = c.ink, modifier = Modifier.weight(1f))
    }
}

@Composable
fun SwitchRow(title: String, detail: String?, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, inset: Dp = 0.dp, leading: (@Composable () -> Unit)? = null) {
    val c = Krono.colors
    val haptics = rememberHaptics()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { haptics.tap(); onChange(!checked) }
            .padding(horizontal = inset, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = KronoType.title, color = if (enabled) c.ink else c.inkFaint)
            if (detail != null) Text(detail, style = KronoType.meta, color = c.inkSoft)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.ink,
                checkedThumbColor = c.background,
                checkedBorderColor = c.ink,
                uncheckedTrackColor = c.well,
                uncheckedThumbColor = c.inkFaint,
                uncheckedBorderColor = c.inkFaint
            )
        )
    }
}

fun leadText(minutes: Int): String = if (minutes == 60) "1 hour" else "$minutes minutes"
