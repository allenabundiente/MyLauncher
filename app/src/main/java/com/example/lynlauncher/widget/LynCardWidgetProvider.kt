package com.example.lynlauncher.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Home Card widget provider. Each widget shows one saved LYN HOME card.
 * A one-minute tick keeps clock date, battery, memory, uptime and card edits current.
 * The tick stops when no Home Card widget is placed. The widget reads local data only.
 */
class LynCardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        appWidgetIds.forEach { id -> updateWidget(app, id) }
        if (appWidgetIds.isNotEmpty()) scheduleTick(app)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val app = context.applicationContext
        appWidgetIds.forEach { id -> LynCardWidgets.removeKey(app, id) }
        if (widgetIds(app).isEmpty()) cancelTick(app)
    }

    override fun onDisabled(context: Context) {
        cancelTick(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_TICK) {
            val app = context.applicationContext
            val ids = widgetIds(app)
            if (ids.isEmpty()) {
                cancelTick(app)
                return
            }
            ids.forEach { id -> updateWidget(app, id) }
            scheduleTick(app)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TICK = "com.example.lynlauncher.widget.CARD_TICK"
        private const val TICK_REQUEST = 0x4C59
        private const val TICK_MS = 60_000L

        private fun component(context: Context): ComponentName =
            ComponentName(context, LynCardWidgetProvider::class.java)

        fun widgetIds(context: Context): IntArray = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetIds(component(context))
        }.getOrDefault(IntArray(0))

        /** Redraws one widget from saved LYN data. */
        fun refreshWidget(context: Context, widgetId: Int) {
            updateWidget(context.applicationContext, widgetId)
        }

        private fun updateWidget(context: Context, widgetId: Int) {
            val views = runCatching {
                LynCardWidgets.render(context, LynCardWidgets.storedKey(context, widgetId), widgetId)
            }.getOrElse {
                runCatching { LynCardWidgets.errorViews(context, widgetId) }.getOrNull()
            } ?: return
            runCatching { AppWidgetManager.getInstance(context).updateAppWidget(widgetId, views) }
        }

        /** Schedules the next one-minute refresh. Does nothing when no Home Card widget exists. */
        fun scheduleTick(context: Context) {
            if (widgetIds(context).isEmpty()) return
            val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, LynCardWidgetProvider::class.java).setAction(ACTION_TICK)
            val pending = runCatching {
                android.app.PendingIntent.getBroadcast(
                    context,
                    TICK_REQUEST,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            }.getOrNull() ?: return
            runCatching {
                manager.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + TICK_MS, pending)
            }
        }

        fun cancelTick(context: Context) {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, LynCardWidgetProvider::class.java).setAction(ACTION_TICK)
            val pending = runCatching {
                android.app.PendingIntent.getBroadcast(
                    context,
                    TICK_REQUEST,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            }.getOrNull() ?: return
            runCatching { manager.cancel(pending) }
        }
    }
}
