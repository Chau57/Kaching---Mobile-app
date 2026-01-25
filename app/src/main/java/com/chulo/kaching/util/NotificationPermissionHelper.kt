package com.chulo.kaching.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Helper class for managing Notification Listener permission.
 */
object NotificationPermissionHelper {

    /**
     * Check if Notification Listener permission is granted.
     */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        val packageName = context.packageName
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        return enabledListeners?.contains(packageName) == true
    }

    /**
     * Open system settings to enable Notification Listener.
     */
    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * Get the component name for our Notification Listener Service.
     */
    fun getNotificationListenerComponent(context: Context): ComponentName {
        return ComponentName(
            context.packageName,
            "com.chulo.kaching.services.KachingNotificationService"
        )
    }

    /**
     * Check if notifications are enabled for the app.
     */
    fun areNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

