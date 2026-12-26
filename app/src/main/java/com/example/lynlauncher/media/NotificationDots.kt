package com.example.lynlauncher.media

import android.app.Notification
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App packages that have at least one clearable notification right now.
 * Kept in memory only; nothing from notifications is stored or sent anywhere.
 */
object NotificationDots {
    private val lock = Any()
    private val keys = HashMap<String, MutableSet<String>>()
    private val _packages = MutableStateFlow<Set<String>>(emptySet())
    val packages: StateFlow<Set<String>> = _packages.asStateFlow()

    /** Rebuilds the list from the active notifications, for example after a reconnect. */
    fun sync(active: Array<StatusBarNotification>?, selfPackage: String) {
        synchronized(lock) {
            keys.clear()
            active?.forEach { sbn ->
                if (!isClearable(sbn, selfPackage)) return@forEach
                val key = sbn.key ?: return@forEach
                keys.getOrPut(sbn.packageName) { HashSet() }.add(key)
            }
            publish()
        }
    }

    fun onPosted(sbn: StatusBarNotification?, selfPackage: String) {
        if (sbn == null) return
        synchronized(lock) {
            val key = sbn.key ?: return
            val set = keys.getOrPut(sbn.packageName) { HashSet() }
            if (isClearable(sbn, selfPackage)) {
                set.add(key)
            } else {
                set.remove(key)
                if (set.isEmpty()) keys.remove(sbn.packageName)
            }
            publish()
        }
    }

    fun onRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        synchronized(lock) {
            val key = sbn.key ?: return
            val set = keys[sbn.packageName] ?: return
            set.remove(key)
            if (set.isEmpty()) keys.remove(sbn.packageName)
            publish()
        }
    }

    fun clear() {
        synchronized(lock) {
            keys.clear()
            publish()
        }
    }

    /** Ongoing, pinned, group summary and LYN's own notifications do not mark an app. */
    private fun isClearable(sbn: StatusBarNotification, selfPackage: String): Boolean {
        if (sbn.packageName == selfPackage) return false
        if (sbn.isOngoing) return false
        val flags = sbn.notification?.flags ?: 0
        if (flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
        if (flags and Notification.FLAG_NO_CLEAR != 0) return false
        return true
    }

    private fun publish() {
        val next = keys.keys.toSet()
        if (_packages.value != next) _packages.value = next
    }
}
