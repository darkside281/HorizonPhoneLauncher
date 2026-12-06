package com.clearhome.launcher.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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

data class ActiveMediaState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: ImageBitmap?,
    val packageName: String,
)

private data class ReplyTarget(
    val pendingIntent: PendingIntent,
    val remoteInput: RemoteInput,
)

/**
 * Local-only notification & media session listener that:
 * - Counts active notifications per (packageName|userSerial) for badges
 * - Provides embedded notification previews + native Android direct-reply support
 * - Tracks active MediaSession playback for the auto-hiding Minimal List Media Card
 */
class ClearHomeNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var trackedController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishMediaState(trackedController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishMediaState(trackedController)
        }

        override fun onSessionDestroyed() {
            refreshMediaSessions()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachPrimaryController(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceRef = WeakReference(this)
        _isConnected.value = true
        refreshNotifications()
        startMediaTracking()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        stopMediaTracking()
        serviceRef = null
        _isConnected.value = false
        _badgeCounts.value = emptyMap()
        _embeddedNotifications.value = emptyMap()
        _activeMedia.value = null
        replyTargets.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun startMediaTracking() {
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = mgr
            val comp = ComponentName(this, ClearHomeNotificationListener::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, comp)
            attachPrimaryController(mgr.getActiveSessions(comp))
        }
    }

    private fun stopMediaTracking() {
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        runCatching { trackedController?.unregisterCallback(controllerCallback) }
        trackedController = null
        activeControllerRef = null
    }

    private fun refreshMediaSessions() {
        runCatching {
            val mgr = mediaSessionManager ?: return
            val comp = ComponentName(this, ClearHomeNotificationListener::class.java)
            attachPrimaryController(mgr.getActiveSessions(comp))
        }
    }

    private fun attachPrimaryController(controllers: List<MediaController>) {
        val chosen = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull {
                val st = it.playbackState?.state
                st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
            }

        if (trackedController?.sessionToken != chosen?.sessionToken) {
            runCatching { trackedController?.unregisterCallback(controllerCallback) }
            trackedController = chosen
            activeControllerRef = chosen?.let { WeakReference(it) }
            if (chosen != null) {
                runCatching { chosen.registerCallback(controllerCallback) }
            }
        } else {
            activeControllerRef = chosen?.let { WeakReference(it) }
        }
        publishMediaState(chosen)
    }

    private fun publishMediaState(controller: MediaController?) {
        if (controller == null) {
            _activeMedia.value = null
            return
        }
        val state = controller.playbackState?.state
        val isActive = state == PlaybackState.STATE_PLAYING ||
            state == PlaybackState.STATE_PAUSED ||
            state == PlaybackState.STATE_BUFFERING
        if (!isActive) {
            _activeMedia.value = null
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) {
            _activeMedia.value = null
            return
        }
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val artBmp = runCatching {
            (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap()
        }.getOrNull()

        _activeMedia.value = ActiveMediaState(
            title = title.trim(),
            artist = artist.trim(),
            isPlaying = state == PlaybackState.STATE_PLAYING,
            artwork = artBmp,
            packageName = controller.packageName.orEmpty(),
        )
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
        @Volatile private var activeControllerRef: WeakReference<MediaController>? = null
        private val replyTargets = ConcurrentHashMap<String, ReplyTarget>()

        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

        private val _embeddedNotifications = MutableStateFlow<Map<String, List<EmbeddedNotificationItem>>>(emptyMap())
        val embeddedNotifications: StateFlow<Map<String, List<EmbeddedNotificationItem>>> = _embeddedNotifications.asStateFlow()

        private val _activeMedia = MutableStateFlow<ActiveMediaState?>(null)
        val activeMedia: StateFlow<ActiveMediaState?> = _activeMedia.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun mediaPlayPause() {
            val ctrl = activeControllerRef?.get() ?: return
            runCatching {
                if (ctrl.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    ctrl.transportControls.pause()
                } else {
                    ctrl.transportControls.play()
                }
            }
        }

        fun mediaSkipNext() {
            runCatching { activeControllerRef?.get()?.transportControls?.skipToNext() }
        }

        fun mediaSkipPrevious() {
            runCatching { activeControllerRef?.get()?.transportControls?.skipToPrevious() }
        }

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
