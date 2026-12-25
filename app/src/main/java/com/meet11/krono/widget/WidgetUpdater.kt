package com.meet11.krono.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.meet11.krono.MainActivity
import com.meet11.krono.R
import com.meet11.krono.core.theme.DarkColors
import com.meet11.krono.core.theme.LightColors
import com.meet11.krono.core.util.KronoTimeFormatter
import com.meet11.krono.data.preferences.PreferencesManager
import com.meet11.krono.data.preferences.ThemeMode
import com.meet11.krono.domain.model.Contest
import com.meet11.krono.domain.model.DailyGoal
import com.meet11.krono.domain.model.Profile
import com.meet11.krono.domain.model.RatingPoint
import com.meet11.krono.domain.model.Tiers
import com.meet11.krono.domain.repository.ContestRepository
import com.meet11.krono.domain.repository.ProfileRepository
import com.meet11.krono.domain.repository.StreakRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Everything the widgets show, from the same stored data as the app. */
internal data class WidgetData(
    val profiles: List<Pair<Profile, List<RatingPoint>?>>,
    val contests: List<Contest>,
    val practice: DailyGoal,
    val theme: ThemeMode
)

/** Keeps the home screen widgets in step with the app. Costs nothing while no widget is placed. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profiles: ProfileRepository,
    contests: ContestRepository,
    streak: StreakRepository,
    preferences: PreferencesManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val manager: AppWidgetManager? get() = AppWidgetManager.getInstance(context)
    private val choices = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val drawing = Mutex()
    private var watching: Job? = null

    private val data: Flow<WidgetData> = combine(
        profiles.getProfiles().flatMapLatest { list ->
            if (list.isEmpty()) flowOf(emptyList())
            else combine(list.map { p -> profiles.observeHistory(p.platform, p.username).map { p to it } }) { it.toList() }
        },
        contests.getContests(),
        streak.getDailyGoal(),
        preferences.themeSettings
    ) { people, schedule, practice, theme -> WidgetData(people, schedule, practice, theme.mode) }

    fun anyPlaced(): Boolean = ids(CardWidget::class.java).isNotEmpty() || ids(ContestsWidget::class.java).isNotEmpty()

    private fun ids(widget: Class<*>): IntArray = manager?.getAppWidgetIds(ComponentName(context, widget)) ?: IntArray(0)

    /** Redraws whenever something shown changes, for as long as the app is running. */
    @Synchronized
    fun watch() {
        if (watching?.isActive == true || !anyPlaced()) return
        watching = scope.launch { data.distinctUntilChanged().debounce(700).collect { draw(it) } }
    }

    suspend fun update() {
        if (anyPlaced()) draw(data.first())
    }

    /** Home screen widgets only see new ratings if someone fetches them while the app is closed. */
    suspend fun refreshRatings() {
        if (ids(CardWidget::class.java).isNotEmpty() && profiles.needsRefresh(RATINGS_MAX_AGE_MS)) profiles.refreshProfiles()
    }

    fun choose(widgetId: Int, profileId: String) = choices.edit().putString("card_$widgetId", profileId).apply()

    fun chosen(widgetId: Int): String? = choices.getString("card_$widgetId", null)

    fun forget(widgetIds: IntArray) = choices.edit().apply { widgetIds.forEach { remove("card_$it") } }.apply()

    private suspend fun draw(data: WidgetData) = drawing.withLock {
        val manager = manager ?: return@withLock
        try {
            ids(CardWidget::class.java).forEach { id ->
                // A removed profile's widget falls back to whoever is first on Home.
                val shown = data.profiles.firstOrNull { it.first.id == chosen(id) } ?: data.profiles.firstOrNull()
                manager.updateAppWidget(id, views(manager.getAppWidgetOptions(id), describe(shown?.first), open(shown?.first?.id ?: HOME, id)) { w, h ->
                    WidgetArt(context, w, h).run { if (shown == null) blankCard() else card(shown.first, shown.second) }
                })
            }
            val contestIds = ids(ContestsWidget::class.java)
            if (contestIds.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val fmt = KronoTimeFormatter(context)
                val dark = when (data.theme) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                }
                val rows = widgetContests(data.contests, now).map {
                    val live = it.isLiveAt(now)
                    WidgetContest(
                        it.platform, it.name,
                        if (live) "Live until ${fmt.time(it.effectiveEndTime)}" else fmt.dayAndTime(it.startTime), live, it.reminderSet && !live
                    )
                }
                val spoken = "Up next. " + rows.take(3).joinToString(". ") { "${it.name}, ${it.time}" }.ifEmpty { "Nothing scheduled" }
                contestIds.forEach { id ->
                    manager.updateAppWidget(id, views(manager.getAppWidgetOptions(id), spoken, open(CONTESTS, id)) { w, h ->
                        WidgetArt(context, w, h).contests(rows, data.practice, if (dark) DarkColors else LightColors)
                    })
                }
                scheduleNext(nextChange(data.contests, now))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A launcher that rejects an update must not take the app down with it; the next change tries again.
        }
    }

    private fun describe(profile: Profile?): String = when {
        profile == null -> "Krono. Tap to add a profile."
        (profile.rating ?: 0) > 0 -> listOfNotNull("${profile.username} on ${profile.platform.displayName}", "rating ${profile.rating}", Tiers.of(profile.platform, profile.rating)?.name).joinToString()
        else -> "${profile.username} on ${profile.platform.displayName}, ${profile.problemsSolved} problems solved"
    }

    /** One picture per size the launcher may show, so turning the phone or resizing never stretches it. */
    private fun views(options: Bundle, spoken: String, tap: PendingIntent, draw: (Float, Float) -> Bitmap): RemoteViews {
        fun at(w: Float, h: Float) = RemoteViews(context.packageName, R.layout.widget).apply {
            setImageViewBitmap(R.id.widget_picture, draw(w, h))
            setContentDescription(R.id.widget_picture, spoken)
            setOnClickPendingIntent(R.id.widget_picture, tap)
        }
        if (Build.VERSION.SDK_INT >= 31) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().filter { it.width > 0 && it.height > 0 }
            if (sizes.isNotEmpty()) return RemoteViews(sizes.distinct().take(4).associateWith { at(it.width, it.height) })
        }
        fun size(key: String) = options.getInt(key).toFloat().takeIf { it > 0 } ?: FALLBACK
        val portrait = at(size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), size(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
        val landscape = at(size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH), size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        return RemoteViews(landscape, portrait)
    }

    private fun open(target: String, widgetId: Int): PendingIntent = PendingIntent.getActivity(
        context, widgetId,
        Intent(context, MainActivity::class.java)
            .setData(Uri.Builder().scheme("krono-widget").authority(target.hashCode().toString()).appendPath(widgetId.toString()).build())
            .putExtra(EXTRA_OPEN, target)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Redraws when a contest starts or ends and when the day turns, without waking a sleeping phone for it. */
    private fun scheduleNext(at: Long) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val redraw = PendingIntent.getBroadcast(
            context, 0, Intent(context, ContestsWidget::class.java).setAction(ACTION_REDRAW),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarms.setWindow(AlarmManager.RTC, at, 10 * 60_000L, redraw) }
    }

    companion object {
        const val ACTION_REDRAW = "com.meet11.krono.widget.REDRAW"
        const val EXTRA_OPEN = "com.meet11.krono.widget.OPEN"
        /** Values of [EXTRA_OPEN]; anything else is a profile id. */
        const val HOME = "home"
        const val CONTESTS = "contests"
        private const val FALLBACK = 170f
        private const val RATINGS_MAX_AGE_MS = 3 * 60 * 60 * 1000L
    }
}

/** What's running or coming up, soonest first. */
internal fun widgetContests(contests: List<Contest>, now: Long): List<Contest> {
    val open = contests.filter { !it.isFinishedAt(now) }
    // Week-long events would sit at the top for days, so what's running goes by when it ends, after a day at most.
    val (live, upcoming) = open.partition { it.isLiveAt(now) }
    val (soon, long) = live.sortedBy { it.effectiveEndTime }.partition { it.durationMillis <= 24 * 60 * 60 * 1000L }
    return (soon + upcoming.sortedBy { it.startTime } + long).take(8)
}

/** The next moment what the widget says stops being true. */
internal fun nextChange(contests: List<Contest>, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    val midnight = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return contests.flatMap { listOf(it.startTime, it.effectiveEndTime + 1) }.filter { it > now }.minOrNull()?.coerceAtMost(midnight) ?: midnight
}
