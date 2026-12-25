package com.meet11.krono.presentation.common

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.meet11.krono.core.designsystem.JudgeTile
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.Overlap

/** One contest in a box: whose it is, what, when, and a bell. The rest lives in its sheet. */
@Composable
fun ContestRow(
    contest: Contest,
    time: String,
    overlap: Overlap?,
    onClick: () -> Unit,
    onToggleReminder: (() -> Unit)?,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
    timeColor: Color = Krono.colors.inkSoft
) {
    val c = Krono.colors
    Row(
        modifier.fillMaxWidth().clickable(onClickLabel = "Show details", onClick = onClick).heightIn(min = 66.dp).padding(start = 18.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        JudgeTile(contest.platform, faded = faded)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)) {
            Text(contest.name, style = KronoType.title, color = if (faded) c.inkSoft else c.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(time, style = KronoType.meta, color = timeColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (overlap != null) Text("Overlaps ${overlap.with.name}", style = KronoType.meta, color = c.warn, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onToggleReminder != null) KIconButton(
            icon = if (contest.reminderSet) KronoIcons.BellOn else KronoIcons.Bell,
            description = if (contest.reminderSet) "Turn off reminder for ${contest.name}" else "Remind me about ${contest.name}",
            onClick = onToggleReminder,
            tint = if (contest.reminderSet) c.ink else c.inkSoft,
            size = 24.dp
        )
    }
}
