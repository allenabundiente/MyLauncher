package com.example.rigellauncher.media

import android.service.notification.NotificationListenerService

/**
 * Empty listener service. Its only job is to let the launcher read the active media session.
 * The launcher has no INTERNET permission and keeps nothing from notifications.
 */
class RigelNotificationListener : NotificationListenerService()
