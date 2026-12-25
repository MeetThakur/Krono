package com.meet11.krono.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetUpdater(): WidgetUpdater
}

internal fun widgetUpdater(context: Context): WidgetUpdater =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).widgetUpdater()

/** Both widgets are drawn by [WidgetUpdater]; these only pass on that the system wants a fresh picture. */
abstract class KronoWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            WidgetUpdater.ACTION_REDRAW, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_LOCALE_CHANGED -> redraw(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = redraw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = redraw(context)

    protected fun redraw(context: Context) {
        val updater = widgetUpdater(context)
        updater.watch()
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                withTimeoutOrNull(8_000) { updater.update() }
            } finally {
                pending.finish()
            }
        }
    }
}

class ContestsWidget : KronoWidget()

class CardWidget : KronoWidget() {

    override fun onReceive(context: Context, intent: Intent) {
        // Placed from inside the app, which already knows whose card it is.
        if (intent.action == ACTION_PLACED) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val profile = intent.getStringExtra(EXTRA_PROFILE)
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID && profile != null) widgetUpdater(context).choose(id, profile)
            redraw(context)
        } else super.onReceive(context, intent)
    }

    override fun onDeleted(context: Context, ids: IntArray) = widgetUpdater(context).forget(ids)

    companion object {
        const val ACTION_PLACED = "com.meet11.krono.widget.PLACED"
        const val EXTRA_PROFILE = "profile"
    }
}

fun canAddWidgets(context: Context): Boolean = AppWidgetManager.getInstance(context)?.isRequestPinAppWidgetSupported == true

/** Asks the launcher to place a profile's card, or the contests when [profileId] is null. */
fun addWidget(context: Context, profileId: String?): Boolean {
    val manager = AppWidgetManager.getInstance(context) ?: return false
    if (profileId == null) return runCatching { manager.requestPinAppWidget(ComponentName(context, ContestsWidget::class.java), null, null) }.getOrDefault(false)
    val placed = PendingIntent.getBroadcast(
        context, profileId.hashCode(),
        Intent(context, CardWidget::class.java).setAction(CardWidget.ACTION_PLACED).putExtra(CardWidget.EXTRA_PROFILE, profileId),
        // The launcher adds the new widget's id to it, so it can't be immutable.
        PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
    )
    return runCatching { manager.requestPinAppWidget(ComponentName(context, CardWidget::class.java), null, placed) }.getOrDefault(false)
}
