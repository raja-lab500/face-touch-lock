package com.arpit.facetouchlock.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LockNotifItem(
    val key: String,
    val appName: String,
    val title: String,
    val text: String
)

data class LockMediaInfo(
    val title: String,
    val artist: String,
    val isPlaying: Boolean
)

enum class MediaAction { PREV, PLAY_PAUSE, NEXT }

class LockNotificationListener : NotificationListenerService() {

    private var activeController: MediaController? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshNotifications()
        refreshMedia()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
        refreshMedia()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
        refreshMedia()
    }

    private fun refreshMedia() {
        try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = msm.getActiveSessions(ComponentName(this, LockNotificationListener::class.java))
            val controller = sessions.firstOrNull {
                val st = it.playbackState?.state
                st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
            } ?: sessions.firstOrNull()
            activeController = controller
            if (controller == null) {
                _mediaInfo.value = null
                return
            }
            val meta = controller.metadata
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty()
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (title.isEmpty()) {
                _mediaInfo.value = null
            } else {
                _mediaInfo.value = LockMediaInfo(title = title, artist = artist, isPlaying = playing)
            }
        } catch (_: Exception) {
            _mediaInfo.value = null
        }
    }

    private fun performMediaAction(action: MediaAction) {
        val ctrl = activeController ?: return
        try {
            when (action) {
                MediaAction.PREV -> ctrl.transportControls.skipToPrevious()
                MediaAction.NEXT -> ctrl.transportControls.skipToNext()
                MediaAction.PLAY_PAUSE -> {
                    val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
                    if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
                }
            }
            refreshMedia()
        } catch (_: Exception) {
        }
    }

    private fun refreshNotifications() {
        val list = try {
            activeNotifications
                ?.filter { !it.isOngoing && it.packageName != packageName }
                ?.mapNotNull { sbn ->
                    val extras = sbn.notification.extras
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                    val appLabel = try {
                        val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
                        packageManager.getApplicationLabel(ai).toString()
                    } catch (_: Exception) {
                        sbn.packageName.substringAfterLast('.')
                    }
                    LockNotifItem(
                        key = sbn.key,
                        appName = appLabel,
                        title = title.ifEmpty { appLabel },
                        text = text
                    )
                }
                ?.distinctBy { "${it.appName}|${it.title}|${it.text}" }
                ?.take(8)
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        _notifications.value = list
    }

    companion object {
        @Volatile
        private var instance: LockNotificationListener? = null

        private val _notifications = MutableStateFlow<List<LockNotifItem>>(emptyList())
        val notifications: StateFlow<List<LockNotifItem>> = _notifications.asStateFlow()

        private val _mediaInfo = MutableStateFlow<LockMediaInfo?>(null)
        val mediaInfo: StateFlow<LockMediaInfo?> = _mediaInfo.asStateFlow()

        fun sendMediaAction(action: MediaAction) {
            instance?.performMediaAction(action)
        }
    }
}
