package com.clearhome.launcher.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

data class EmbeddedNotificationItem(
    val key: String,
    val badgeKey: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val hasReply: Boolean,
    val replyLabel: String,
)

private data class ReplyTarget(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
)

/**
 * Local-only notification listener that counts active notifications per (packageName|userSerial)
 * and provides embedded notification previews + native Android direct-reply support for Minimal List Home.
 */
class ClearHomeNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceRef = WeakReference(this)
        _isConnected.value = true
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        serviceRef = null
        _isConnected.value = false
        _badgeCounts.value = emptyMap()
        _embeddedNotifications.value = emptyMap()
        replyTargets.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        val userManager = getSystemService(Context.USER_SERVICE) as? UserManager ?: return
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = mutableMapOf<String, Int>()
        val previewsByApp = mutableMapOf<String, MutableList<EmbeddedNotificationItem>>()
        val freshReplies = mutableMapOf<String, ReplyTarget>()

        for (sbn in active) {
            if (sbn.isOngoing) continue
            val pkg = sbn.packageName ?: continue
            val serial = userManager.getSerialNumberForUser(sbn.user)
            val badgeKey = "$pkg|$serial"
            counts[badgeKey] = (counts[badgeKey] ?: 0) + 1

            val notif = sbn.notification ?: continue
            if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue

            val extras = notif.extras ?: continue
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
            val text = (extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString().orEmpty().trim()
            if (title.isBlank() && text.isBlank()) continue

            // Detect native Android RemoteInput (direct reply) action if present
            var replyTarget: ReplyTarget? = null
            var replyLabel = "Reply"
            notif.actions?.forEach { action ->
                val ri = action.remoteInputs?.firstOrNull()
                if (ri != null && action.actionIntent != null && replyTarget == null) {
                    replyTarget = ReplyTarget(action.actionIntent, ri)
                    replyLabel = ri.label?.toString()?.takeIf { it.isNotBlank() } ?: "Reply"
                }
            }
            if (replyTarget != null) {
                freshReplies[sbn.key] = replyTarget
            }

            val list = previewsByApp.getOrPut(badgeKey) { mutableListOf() }
            list.add(
                EmbeddedNotificationItem(
                    key = sbn.key,
                    badgeKey = badgeKey,
                    title = title,
                    text = text,
                    postTime = sbn.postTime,
                    hasReply = replyTarget != null,
                    replyLabel = replyLabel,
                ),
            )
        }

        replyTargets.clear()
        replyTargets.putAll(freshReplies)
        _badgeCounts.value = counts
        _embeddedNotifications.value = previewsByApp.mapValues { (_, list) ->
            list.sortedByDescending { it.postTime }.take(2)
        }
    }

    companion object {
        @Volatile private var serviceRef: WeakReference<ClearHomeNotificationListener>? = null
        private val replyTargets = ConcurrentHashMap<String, ReplyTarget>()

        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

        private val _embeddedNotifications = MutableStateFlow<Map<String, List<EmbeddedNotificationItem>>>(emptyMap())
        val embeddedNotifications: StateFlow<Map<String, List<EmbeddedNotificationItem>>> = _embeddedNotifications.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun sendDirectReply(context: Context, notificationKey: String, replyText: String): Boolean {
            val trimmed = replyText.trim()
            if (trimmed.isEmpty()) return false
            val target = replyTargets[notificationKey] ?: return false
            return runCatching {
                val fillIn = Intent()
                val bundle = Bundle().apply {
                    putCharSequence(target.remoteInput.resultKey, trimmed)
                }
                RemoteInput.addResultsToIntent(arrayOf(target.remoteInput), fillIn, bundle)
                target.pendingIntent.send(context, 0, fillIn)
                true
            }.getOrDefault(false)
        }

        fun dismissNotification(notificationKey: String) {
            runCatching { serviceRef?.get()?.cancelNotification(notificationKey) }
        }

        fun isPermissionGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val expected = ComponentName(context, ClearHomeNotificationListener::class.java).flattenToString()
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}
