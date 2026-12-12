package com.nctb.learn.core.permissions

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * One place for the four phone permissions Shikkha needs.
 *
 * INTERNET and ACCESS_NETWORK_STATE are normal permissions (no dialog).
 * Microphone and notifications are runtime permissions and are asked only
 * from the screen that needs them, never at login or signup.
 */
object AppPermissions {

    fun micGranted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** True only when Android allows Shikkha to post notifications. */
    fun notificationsEnabled(context: Context): Boolean {
        val allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return allowed &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
        return allowed
    }

    /** Android 13 and newer need an explicit runtime request. */
    fun needsNotificationRequest(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Opens this app's page in Android settings. The app cannot change the
     * switches itself; only the student can.
     */
    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Notification channels, so Android 8+ shows them under a clear name. */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            Triple("shikkha_messages", "Messages", "New chat messages and friend requests"),
            Triple("shikkha_exams", "Exams", "Exam reminders and results"),
            Triple("shikkha_news", "Announcements", "Important updates from your school")
        )
        channels.forEach { (id, name, description) ->
            val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = description
            manager.createNotificationChannel(channel)
        }
    }
}
