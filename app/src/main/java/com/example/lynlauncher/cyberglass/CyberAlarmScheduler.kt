package com.example.lynlauncher.cyberglass

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lynlauncher.MainActivity
import com.example.lynlauncher.R
import com.example.lynlauncher.plugin.DesktopWidget
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Real system alarm support for Cyber Glass alarm widgets.
 * Each alarm that is on is scheduled with the Android alarm service for its next time, then again
 * every day. When it fires, a high-importance notification with the alarm sound rings, with STOP
 * and SNOOZE actions. The plan is saved so a boot or clock change can arm the alarms again.
 * Exact alarms need the special alarm access on Android 12 and newer; without it LYN uses the
 * inexact alarm call, so the ring can be a few minutes late. Posting the notification needs the
 * notification permission on Android 13 and newer; the widget ring stays as an in-app fallback.
 * A full-screen alarm over the lock screen is not used.
 */
object CyberAlarmScheduler {
    const val ACTION_RING = "com.example.lynlauncher.cyberglass.ALARM_RING"
    const val ACTION_DISMISS = "com.example.lynlauncher.cyberglass.ALARM_DISMISS"
    const val ACTION_SNOOZE = "com.example.lynlauncher.cyberglass.ALARM_SNOOZE"
    const val EXTRA_ID = "widget_id"
    const val EXTRA_TIME = "alarm_time"
    const val CHANNEL_ID = "lyn_cyber_alarm"

    private const val PREFS = "lyn_prefs"
    private const val KEY_PLAN = "cyber_alarm_plan"
    private const val SNOOZE_MINUTES = 5
    private const val SNOOZE_OFFSET = 101

    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { manager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    /** Next time "HH:MM" occurs, today or tomorrow. */
    private fun nextTrigger(time: String, from: Calendar = Calendar.getInstance()): Long {
        val clean = CyberWidgets.cleanAlarm(time)
        val hour = clean.substring(0, 2).toIntOrNull() ?: 7
        val minute = clean.substring(3, 5).toIntOrNull() ?: 0
        val next = (from.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= from.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }

    /** Reschedules every alarm widget and cancels alarms and notes of removed or off widgets. */
    fun sync(context: Context, widgets: List<DesktopWidget>) {
        val app = context.applicationContext
        val manager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val previous = readPlan(app)
        val active = widgets.filter { it.type == CyberWidgets.CG_ALARM && it.alarmOn }
        val activeIds = active.map { it.id }.toSet()
        previous.keys.filter { it !in activeIds }.forEach { id ->
            cancel(app, manager, id)
            dismiss(app, id)
        }
        val plan = JSONArray()
        val exact = canScheduleExact(app)
        active.forEach { widget ->
            val time = CyberWidgets.cleanAlarm(widget.alarm)
            if (manager != null) schedule(app, manager, widget.id, time, nextTrigger(time), exact)
            plan.put(JSONObject().put("id", widget.id).put("time", time))
        }
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PLAN, plan.toString()).apply()
    }

    /** Arms the saved plan again after a reboot, app update or clock change. */
    fun restore(context: Context) {
        val app = context.applicationContext
        val manager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val exact = canScheduleExact(app)
        readPlan(app).forEach { (id, time) ->
            schedule(app, manager, id, time, nextTrigger(time), exact)
        }
    }

    /** Called by the receiver when an alarm fires: arm the next day and show the ring note. */
    fun onRing(context: Context, id: String, time: String) {
        val app = context.applicationContext
        val clean = CyberWidgets.cleanAlarm(time)
        val manager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (manager != null) schedule(app, manager, id, clean, nextTrigger(clean), canScheduleExact(app))
        notifyAlarm(app, id, clean)
    }

    /** Stops the note and rings once more after five minutes. */
    fun onSnooze(context: Context, id: String, time: String) {
        val app = context.applicationContext
        val clean = CyberWidgets.cleanAlarm(time)
        dismiss(app, id)
        val manager = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val trigger = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        schedule(app, manager, id, clean, trigger, canScheduleExact(app), requestOffset = SNOOZE_OFFSET)
    }

    fun dismiss(context: Context, id: String) {
        runCatching { NotificationManagerCompat.from(context.applicationContext).cancel(notificationId(id)) }
    }

    private fun notificationId(id: String): Int = 41000 + (id.hashCode() and 0x0BFF)

    private fun schedule(
        context: Context,
        manager: AlarmManager,
        id: String,
        time: String,
        triggerAt: Long,
        exact: Boolean,
        requestOffset: Int = 0,
    ) {
        val pending = pendingIntent(context, id, time, ACTION_RING, requestOffset)
        runCatching {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    private fun cancel(context: Context, manager: AlarmManager?, id: String) {
        if (manager == null) return
        listOf(0, SNOOZE_OFFSET).forEach { offset ->
            val pending = pendingIntent(context, id, "", ACTION_RING, offset)
            runCatching { manager.cancel(pending) }
        }
    }

    private fun pendingIntent(
        context: Context,
        id: String,
        time: String,
        action: String,
        requestOffset: Int = 0,
    ): PendingIntent {
        val intent = Intent(context, CyberAlarmReceiver::class.java)
            .setAction(action)
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_TIME, time)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, id.hashCode() + requestOffset, intent, flags)
    }

    private fun notifyAlarm(context: Context, id: String, time: String) {
        if (!canPostNotifications(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(manager)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(
            context,
            id.hashCode() + 17,
            Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            ),
            flags,
        )
        val stop = PendingIntent.getBroadcast(
            context,
            id.hashCode() + 31,
            Intent(context, CyberAlarmReceiver::class.java).setAction(ACTION_DISMISS).putExtra(EXTRA_ID, id),
            flags,
        )
        val snooze = pendingIntent(context, id, time, ACTION_SNOOZE, 47)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("CYBER ALARM · $time")
            .setContentText("LYN CYBER GLASS ALARM")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_launcher_foreground, "SNOOZE $SNOOZE_MINUTES MIN", snooze)
            .addAction(R.drawable.ic_launcher_foreground, "STOP", stop)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId(id), notification) }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < 26) return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Cyber Glass alarm",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Cyber Glass desktop alarm"
            enableVibration(true)
            setSound(
                sound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
        }
        manager.createNotificationChannel(channel)
    }

    private fun readPlan(context: Context): Map<String, String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PLAN, null)
            ?: return emptyMap()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (i in 0 until minOf(arr.length(), 64)) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isEmpty() || id.length > 48) continue
            map[id] = CyberWidgets.cleanAlarm(obj.optString("time", null))
        }
        return map
    }
}

/** Receives ring, stop and snooze actions for Cyber Glass alarms. */
class CyberAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val id = intent.getStringExtra(CyberAlarmScheduler.EXTRA_ID)?.trim().orEmpty()
        if (id.isEmpty() || id.length > 48) return
        val time = intent.getStringExtra(CyberAlarmScheduler.EXTRA_TIME).orEmpty()
        when (action) {
            CyberAlarmScheduler.ACTION_RING -> CyberAlarmScheduler.onRing(context, id, time)
            CyberAlarmScheduler.ACTION_DISMISS -> CyberAlarmScheduler.dismiss(context, id)
            CyberAlarmScheduler.ACTION_SNOOZE -> CyberAlarmScheduler.onSnooze(context, id, time)
        }
    }
}

/** Re-arms saved Cyber Glass alarms after a reboot, an app update or a clock or time zone change. */
class CyberAlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        CyberAlarmScheduler.restore(context)
    }
}
