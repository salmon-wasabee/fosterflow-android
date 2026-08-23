package org.dogathon.fosterflow.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.dogathon.fosterflow.MainActivity
import org.dogathon.fosterflow.R

/** Local, privacy-conscious message notifications for the offline demo. */
object FosterFlowNotifications {
    const val CHANNEL_ID = "fosterflow_messages"
    const val EXTRA_CONVERSATION_ID = "fosterflow.extra.CONVERSATION_ID"

    /** Idempotent; safe to call from Application.onCreate or before posting. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Foster messages",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Care updates exchanged between foster homes and the shelter team"
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Reports whether a notification can be posted without starting a permission flow.
     * Android 13 permission requests intentionally belong to the Activity/ViewModel integration.
     */
    fun canPostNotifications(context: Context): Boolean {
        return hasPostPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            context.getSystemService(NotificationManager::class.java)
                .getNotificationChannel(CHANNEL_ID)
                ?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun hasPostPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    fun openNotificationSettings(context: Context) {
        val channelBlocked = context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(CHANNEL_ID)
            ?.importance == NotificationManager.IMPORTANCE_NONE
        context.startActivity(
            Intent(
                if (channelBlocked) {
                    Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                } else {
                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                },
            ).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                if (channelBlocked) putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    /**
     * Posts a generic notification with no foster name, pet name, medical detail, or message body.
     * Returns false when notifications are disabled or Android 13 permission has not been granted.
     */
    fun postNewMessage(
        context: Context,
        conversationId: String,
    ): Boolean {
        createChannel(context)
        // Keep the permission check in this method as well as the convenience helper so Android
        // lint and future callers can verify that notify() is guarded at the call site.
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("New FosterFlow message")
            .setContentText("Open FosterFlow to view the conversation.")
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(conversationId.hashCode(), notification)
        return true
    }
}
