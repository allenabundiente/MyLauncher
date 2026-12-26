package com.example.lynlauncher.media

import android.app.Notification
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Reads the active media session and keeps the large image of each app's latest notification.
 * Some music apps show the song cover only as a notification image.
 * Nothing from notifications is stored, saved or sent anywhere.
 */
class LynNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            activeNotifications?.forEach { sbn -> cacheIcon(sbn) }
            NotificationDots.sync(activeNotifications, applicationContext.packageName)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationDots.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let { cacheIcon(it) }
        NotificationDots.onPosted(sbn, applicationContext.packageName)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        NotificationDots.onRemoved(sbn)
    }

    private fun cacheIcon(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg == applicationContext.packageName) return
        val extras = sbn.notification?.extras ?: return
        @Suppress("DEPRECATION")
        val icon = extras.get(Notification.EXTRA_LARGE_ICON_BIG) as? Bitmap
            ?: extras.get(Notification.EXTRA_LARGE_ICON) as? Bitmap
            ?: extras.get(Notification.EXTRA_PICTURE) as? Bitmap
            ?: return
        put(pkg, shrink(icon))
        onIconUpdated?.invoke()
    }

    companion object {
        private const val MAX_ICON_PX = 512
        private val icons = LinkedHashMap<String, Bitmap>()

        /** Called when a notification image changes, so the media page can refresh the cover. */
        @Volatile
        var onIconUpdated: (() -> Unit)? = null

        private fun shrink(bitmap: Bitmap): Bitmap {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 0 || h <= 0) return bitmap
            val max = maxOf(w, h)
            if (max <= MAX_ICON_PX) return bitmap
            val scale = MAX_ICON_PX.toFloat() / max
            return runCatching {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                    true,
                )
            }.getOrDefault(bitmap)
        }

        private fun put(packageName: String, bitmap: Bitmap) {
            synchronized(icons) { icons[packageName] = bitmap }
        }

        /** Last large notification image seen for [packageName], or null. */
        fun iconFor(packageName: String): Bitmap? = synchronized(icons) { icons[packageName] }

        /** Drops the cached image for a package. */
        fun clear(packageName: String) {
            synchronized(icons) { icons.remove(packageName) }
        }
    }
}
