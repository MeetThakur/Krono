package com.meet11.krono.presentation.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meet11.krono.BuildConfig
import com.meet11.krono.core.designsystem.JudgeTile
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.KIconButton
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.designsystem.SectionTitle
import com.meet11.krono.core.designsystem.Segments
import com.meet11.krono.core.designsystem.TextGutter
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.designsystem.openUrl
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.core.ui.openAppNotificationSettings
import com.meet11.krono.core.ui.rememberNotificationGate
import com.meet11.krono.data.preferences.ThemeMode
import com.meet11.krono.domain.model.Platform
import com.meet11.krono.presentation.common.SwitchRow
import com.meet11.krono.widget.addWidget
import com.meet11.krono.widget.canAddWidgets
import com.meet11.krono.worker.reminderNotificationsAllowed
import androidx.compose.ui.graphics.vector.ImageVector

private const val REPO = "https://github.com/MeetThakur/Krono"

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Krono.colors
    val context = LocalContext.current
    val gate = rememberNotificationGate()

    // Re-read system permission state whenever the user comes back from system settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }
    val notificationsOn = remember(resumeTick) { notificationsAllowed(context) }
    val exactOn = remember(resumeTick) { exactAlarmsAllowed(context) }

    Column(modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp).heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            KIconButton(KronoIcons.Back, "Back", onBack)
            Spacer(Modifier.width(4.dp))
            Text("Settings", style = KronoType.screenTitle, color = c.ink, modifier = Modifier.semantics { heading() })
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = LocalBottomSpace.current + 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SectionTitle("Appearance")
            KBox(Modifier.content(), PaddingValues(14.dp)) {
                Segments(
                    options = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM),
                    selected = state.themeSettings.mode,
                    onSelect = viewModel::setThemeMode,
                    label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionTitle("Reminders", Modifier.padding(top = 18.dp))
            KBox(Modifier.content(), PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)) {
                Text("How long before a contest", style = KronoType.title, color = c.ink)
                Spacer(Modifier.height(12.dp))
                Segments(
                    options = listOf(5, 15, 30, 60),
                    selected = state.reminderLeadMinutes,
                    onSelect = viewModel::setReminderLeadMinutes,
                    label = { if (it == 60) "1 hour" else "$it min" },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!notificationsOn) Problem("Notifications are off, so no reminder can reach you.", "Turn on") { openAppNotificationSettings(context) }
                if (!exactOn) Problem("Reminders can be up to 10 minutes off.", "Allow exact timing") { openExactAlarmSettings(context) }
            }

            SectionTitle("Always remind me", Modifier.padding(top = 18.dp))
            KBox(Modifier.content()) {
                Platform.contestSources.forEach { p ->
                    SwitchRow(
                        title = p.displayName,
                        detail = null,
                        checked = p in state.autoRemind,
                        onChange = { on -> gate(on) { viewModel.setAutoRemind(p, on) } },
                        leading = { JudgeTile(p, described = false) },
                        inset = 18.dp
                    )
                }
            }
            Text("Every new contest on these judges gets a reminder.", style = KronoType.meta, color = c.inkSoft, modifier = Modifier.content().padding(start = TextGutter, end = TextGutter, top = 10.dp))

            if (remember(context) { canAddWidgets(context) }) {
                SectionTitle("Home screen", Modifier.padding(top = 18.dp))
                KBox(Modifier.content()) {
                    Link("Add the Up next widget", KronoIcons.Plus) { addWidget(context, null) }
                }
                Text("To put a profile card there, open the profile and tap the three dots.", style = KronoType.meta, color = c.inkSoft, modifier = Modifier.content().padding(start = TextGutter, end = TextGutter, top = 10.dp))
            }

            SectionTitle("About", Modifier.padding(top = 18.dp))
            KBox(Modifier.content()) {
                Link("Source code") { openUrl(context, REPO) }
                Link("Privacy") { openUrl(context, "$REPO/blob/master/PRIVACY.md") }
                Link("Licences and notices") { openUrl(context, "$REPO/blob/master/THIRD_PARTY_NOTICES.md") }
            }
            Text("Krono ${BuildConfig.VERSION_NAME}", style = KronoType.meta, color = c.inkFaint, modifier = Modifier.content().padding(horizontal = TextGutter, vertical = 14.dp))
        }
    }
}

/** Shown only when something is actually wrong, with the fix attached. */
@Composable
private fun Problem(text: String, fix: String, onFix: () -> Unit) {
    val c = Krono.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(onClickLabel = fix, onClick = onFix).padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(KronoIcons.Warning, contentDescription = null, tint = c.warn, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = KronoType.meta, color = c.ink, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(fix, style = KronoType.label, color = c.ink)
    }
}

@Composable
private fun Link(title: String, icon: ImageVector = KronoIcons.OpenExternal, onClick: () -> Unit) {
    val c = Krono.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = KronoType.title, color = c.ink, modifier = Modifier.weight(1f))
        Icon(icon, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(20.dp))
    }
}

private fun notificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return false
    return reminderNotificationsAllowed(context)
}

private fun exactAlarmsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
