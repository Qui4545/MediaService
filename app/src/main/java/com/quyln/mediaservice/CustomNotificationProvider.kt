package com.quyln.mediaservice

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.quyln.mediaservice.MediaService.Companion.ACTION_BACK
import com.quyln.mediaservice.MediaService.Companion.ACTION_NEXT
import com.quyln.mediaservice.MediaService.Companion.ACTION_PAUSE
import com.quyln.mediaservice.MediaService.Companion.ACTION_PLAY
import com.quyln.mediaservice.MediaService.Companion.CHANNEL_ID

@UnstableApi
class CustomNotificationProvider(private val context: Context) : MediaNotification.Provider {

    private val handler = Handler(Looper.getMainLooper())

    private var currentSession: MediaSession? = null
    private var currentCallback: MediaNotification.Provider.Callback? = null

    private val progressRunnable = object : Runnable {
        override fun run() {
            val session = currentSession ?: return
            val callback = currentCallback ?: return

            if (session.player.isPlaying) {
                callback.onNotificationChanged(buildNotification(session))
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        currentSession = mediaSession
        currentCallback = onNotificationChangedCallback

        handler.removeCallbacks(progressRunnable)

        val notification = buildNotification(mediaSession)

        if (mediaSession.player.isPlaying) {
            handler.postDelayed(progressRunnable, 500)
        }

        return notification
    }

    private fun buildNotification(mediaSession: MediaSession): MediaNotification {
        val player = mediaSession.player
        val isPlaying = player.isPlaying

        val remoteViews = RemoteViews(context.packageName, R.layout.item_notifi)

        val duration = player.duration
        val currentPosition = player.currentPosition
        val progressPercent =
            if (duration > 0 && duration != C.TIME_UNSET) ((currentPosition * 100) / duration).toInt()
            else 0
        remoteViews.setInt(R.id.progress, "setMax", 100)
        remoteViews.setInt(R.id.progress, "setProgress", progressPercent)

        player.currentMediaItem?.let { item ->
            remoteViews.setTextViewText(R.id.tv_title, item.mediaMetadata.title)
        }

        remoteViews.setImageViewResource(
            R.id.play,
            if (isPlaying) R.drawable.pause else R.drawable.play
        )

        remoteViews.setOnClickPendingIntent(
            R.id.play,
            servicePendingIntent(0, if (isPlaying) ACTION_PAUSE else ACTION_PLAY)
        )
        remoteViews.setOnClickPendingIntent(R.id.next, servicePendingIntent(1, ACTION_NEXT))
        remoteViews.setOnClickPendingIntent(R.id.back, servicePendingIntent(2, ACTION_BACK))

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.music)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remoteViews)
            .setOngoing(isPlaying)
            .build()

        return MediaNotification(NOTIFICATION_ID, notification)
    }

    private fun servicePendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, MediaService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean = false

    companion object {
        private const val NOTIFICATION_ID = 123
    }
}
