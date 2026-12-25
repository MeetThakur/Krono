package com.meet11.krono.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.meet11.krono.core.designsystem.JudgeTile
import com.meet11.krono.core.designsystem.KBox
import com.meet11.krono.core.designsystem.ScreenHeader
import com.meet11.krono.core.designsystem.content
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoTheme
import com.meet11.krono.core.theme.KronoType
import com.meet11.krono.data.preferences.PreferencesManager
import com.meet11.krono.data.preferences.ThemeMode
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.repository.ProfileRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Picks whose card a widget shows. Skipped when there's nothing to choose between. */
@AndroidEntryPoint
class CardWidgetSetup : ComponentActivity() {
    @Inject lateinit var profiles: ProfileRepository
    @Inject lateinit var preferences: PreferencesManager
    @Inject lateinit var updater: WidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        // Backing out means the widget isn't added.
        setResult(RESULT_CANCELED, result)
        val ours = AppWidgetManager.getInstance(this)?.getAppWidgetInfo(id)?.provider == ComponentName(this, CardWidget::class.java)
        if (!ours) return finish()

        fun done(profile: Profile?) {
            lifecycleScope.launch {
                if (profile != null) updater.choose(id, profile.id)
                updater.update()
                updater.watch()
                setResult(RESULT_OK, result)
                finish()
            }
        }
        lifecycleScope.launch {
            val list = profiles.getProfiles().first()
            if (list.size < 2) return@launch done(list.firstOrNull())
            val mode = preferences.themeSettings.first().mode
            setContent {
                val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
                val all by profiles.getProfiles().collectAsStateWithLifecycle(list)
                KronoTheme(darkTheme = dark) {
                    val c = Krono.colors
                    Column(
                        Modifier.fillMaxSize().background(c.background).systemBarsPadding().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ScreenHeader("Whose card?")
                        KBox(Modifier.content().padding(top = 8.dp, bottom = 28.dp)) {
                            all.forEach { p ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { done(p) }.heightIn(min = 66.dp).padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    JudgeTile(p.platform, described = false)
                                    Spacer(Modifier.width(13.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(p.username, style = KronoType.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(p.platform.displayName, style = KronoType.meta, color = c.inkSoft)
                                    }
                                    if ((p.rating ?: 0) > 0) Text(p.rating.toString(), style = KronoType.rating, color = c.ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
