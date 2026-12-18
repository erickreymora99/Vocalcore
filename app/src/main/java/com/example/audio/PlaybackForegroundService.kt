package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object PlaybackBridge {
    const val SOURCE_APP = "app"
    const val SOURCE_WIDGET = "widget"

    @Volatile
    var onStopRequested: (() -> Unit)? = null

    @Volatile
    var onWidgetStopRequested: (() -> Unit)? = null

    @Volatile
    var activeSource: String? = null

    fun requestStopAll() {
        onStopRequested?.invoke()
        onWidgetStopRequested?.invoke()
    }
}

/**
 * Foreground MediaSession service allowing VocalCor exercises & routines to continue
 * playing cleanly in the background with a lock-screen media notification.
 */
class PlaybackForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "vocalcor_playback_channel"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_START_OR_UPDATE = "com.example.action.PLAYBACK_UPDATE"
        private const val ACTION_STOP = "com.example.action.PLAYBACK_STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_SOURCE = "extra_source"

        fun startOrUpdate(
            context: Context,
            title: String,
            subtitle: String,
            source: String = PlaybackBridge.SOURCE_APP
        ) {
            PlaybackBridge.activeSource = source
            val intent = Intent(context, PlaybackForegroundService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_SOURCE, source)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Throwable) {
                if (PlaybackBridge.activeSource == source) {
                    PlaybackBridge.activeSource = null
                }
            }
        }

        fun stop(context: Context, source: String = PlaybackBridge.SOURCE_APP) {
            val current = PlaybackBridge.activeSource
            if (current != null && current != source) return
            PlaybackBridge.activeSource = null
            val intent = Intent(context, PlaybackForegroundService::class.java)
            try {
                context.stopService(intent)
            } catch (_: Throwable) {
            }
        }
    }

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        mediaSession = MediaSession(this, "VocalCorSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onStop() {
                    PlaybackBridge.requestStopAll()
                }

                override fun onPause() {
                    PlaybackBridge.requestStopAll()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            PlaybackBridge.activeSource = null
            PlaybackBridge.requestStopAll()
            stopSelf()
            return START_NOT_STICKY
        }

        PlaybackBridge.activeSource = intent?.getStringExtra(EXTRA_SOURCE) ?: PlaybackBridge.SOURCE_APP
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "Ensayo vocal en curso"

        updateSessionMetadata(title, subtitle)
        val notification = buildNotification(title, subtitle)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Throwable) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            mediaSession?.isActive = false
            mediaSession?.release()
        } catch (_: Throwable) {
        }
        mediaSession = null
        PlaybackBridge.activeSource = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Reproducción vocal",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Mantiene activos los ejercicios vocales cuando sales de la pantalla"
                    setShowBadge(false)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun updateSessionMetadata(title: String, subtitle: String) {
        val session = mediaSession ?: return
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .build()
        )
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE)
                .setState(PlaybackState.STATE_PLAYING, 0L, 1.0f)
                .build()
        )
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PlaybackForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val stopAction = Notification.Action.Builder(
            android.R.drawable.ic_media_pause,
            "Parar",
            stopPending
        ).build()

        builder
            .setSmallIcon(R.drawable.ic_stat_vocalcor)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openPending)
            .setOngoing(true)
            .addAction(stopAction)

        mediaSession?.let { session ->
            builder.style = Notification.MediaStyle()
                .setMediaSession(session.sessionToken)
                .setShowActionsInCompactView(0)
        }

        return builder.build()
    }
}
