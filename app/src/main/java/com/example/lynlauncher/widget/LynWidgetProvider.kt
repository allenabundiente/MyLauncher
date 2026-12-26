package com.example.lynlauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.lynlauncher.MainActivity
import com.example.lynlauncher.R

/**
 * Quick-tab widget for other home screens: HOME, APPS, SEARCH and MEDIA.
 * Each button opens LYN with a lyn:// link. The widget shows no private data.
 */
class LynWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    private companion object {
        private val TARGETS = listOf(
            Triple(R.id.widget_home, "lyn://tab/home", 1),
            Triple(R.id.widget_apps, "lyn://tab/apps", 2),
            Triple(R.id.widget_search, "lyn://search", 3),
            Triple(R.id.widget_media, "lyn://tab/media", 4),
        )

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_lyn_quick)
            TARGETS.forEach { (viewId, link, requestCode) ->
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(link)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                val pending = PendingIntent.getActivity(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(viewId, pending)
            }
            return views
        }
    }
}
