package com.coloros.lite

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotifListener : NotificationListenerService() {
    companion object {
        val activeNotes = mutableListOf<String>()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotes()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotes()
    }

    private fun refreshNotes() {
        try {
            activeNotes.clear()
            activeNotifications?.forEach {
                val title = it.notification.extras.getString("android.title") ?: it.packageName
                val text = it.notification.extras.getCharSequence("android.text")?.toString() ?: ""
                activeNotes.add("$title: $text")
            }
        } catch (_: Exception) {}
    }
}
