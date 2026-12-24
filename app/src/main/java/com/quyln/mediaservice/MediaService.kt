package com.quyln.mediaservice

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class MediaService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val exoPlayer = ExoPlayer.Builder(this).build()
        player = exoPlayer

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setCallback(object : MediaSession.Callback {

                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>
                ): ListenableFuture<MutableList<MediaItem>> {
                    val resolved = mediaItems.map { item ->
                        val uri = item.requestMetadata.mediaUri
                        if (item.localConfiguration == null && uri != null) {
                            item.buildUpon().setUri(uri).build()
                        } else {
                            item
                        }
                    }.toMutableList()
                    return Futures.immediateFuture(resolved)
                }
            })
            .build()

        exoPlayer.repeatMode = Player.REPEAT_MODE_ALL

        setMediaNotificationProvider(CustomNotificationProvider(this))

        val playlist = mutableListOf<MediaItem>()

        playlist.add(createMediaItem(this, R.raw.lofi_118973))
        playlist.add(createMediaItem(this, R.raw.lofi_123636))

        playlist.addAll(MusicStorage.loadSongs(this))
        exoPlayer.setMediaItems(playlist)
        exoPlayer.prepare()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Phát nhạc",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Kênh điều khiển trình phát nhạc"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val exoPlayer = player
        if (exoPlayer != null) {
            when (intent?.action) {
                ACTION_PLAY -> exoPlayer.play()
                ACTION_PAUSE -> exoPlayer.pause()
                ACTION_NEXT -> if (exoPlayer.hasNextMediaItem()) exoPlayer.seekToNextMediaItem()
                ACTION_BACK -> if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
            }
        }
        return START_STICKY
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        player?.let {
            it.pause()
            it.stop()
        }
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "MUSIC_CHANNEL_ID"

        const val ACTION_PLAY = "ACTION_PLAY"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_NEXT = "ACTION_NEXT"
        const val ACTION_BACK = "ACTION_BACK"

        @JvmStatic
        fun createMediaItem(context: Context, resId: Int): MediaItem {
            val rawUri = Uri.parse("android.resource://${context.packageName}/$resId")
            val name = context.resources.getResourceEntryName(resId)
            return MediaItem.Builder()
                .setMediaId("raw:$name")
                .setUri(rawUri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
                .build()
        }
    }
}
