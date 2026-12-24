package com.quyln.mediaservice

import android.annotation.SuppressLint
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.common.util.concurrent.ListenableFuture
import com.quyln.mediaservice.databinding.ActivityMainBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val progressManager = MusicProgressManager()
    private val pendingItems = mutableListOf<MediaItem>()
    private val songList = mutableListOf<MediaItem>()
    private lateinit var adapter: MusicAdapter

    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val pickAudioLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (!uris.isNullOrEmpty()) {
                importSongs(uris)
            }
        }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            binding.itemNotifi.play.setImageResource(
                if (isPlaying) R.drawable.pause else R.drawable.play
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateCurrentSongInfo(mediaController)
            binding.itemNotifi.progress.progress = 0
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        progressManager.onProgressUpdate = { progressPercent, _, _ ->
            binding.itemNotifi.progress.progress = progressPercent
        }

        adapter = MusicAdapter(songList) { position ->
            mediaController?.let {
                it.seekTo(position, 0L)
                it.prepare()
                it.play()
            }
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        binding.btnAddMusic.setOnClickListener {
            pickAudioLauncher.launch(arrayOf("audio/*"))
        }
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, MediaService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                progressManager.mediaController = controller
                progressManager.startTracking()
                refreshSongList(controller)
                if (pendingItems.isNotEmpty()) {
                    pendingItems.forEach { addToPlaylist(it) }
                    pendingItems.clear()
                }
                updateCurrentSongInfo(controller)
                binding.itemNotifi.play.setImageResource(
                    if (controller.isPlaying) R.drawable.pause else R.drawable.play
                )
                setupButtons()
                controller.addListener(playerListener)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun refreshSongList(controller: MediaController) {
        songList.clear()
        for (i in 0 until controller.mediaItemCount) {
            songList.add(controller.getMediaItemAt(i))
        }
        adapter.notifyDataSetChanged()
    }
    private fun importSongs(uris: List<Uri>) {
        val appContext = applicationContext
        ioExecutor.execute {
            val imported = uris.mapNotNull { uri ->
                MusicStorage.importSong(appContext, uri)?.let { MusicStorage.toMediaItem(it) }
            }
            runOnUiThread {
                if (mediaController != null) {
                    imported.forEach { addToPlaylist(it) }
                } else {
                    pendingItems.addAll(imported)
                }
                Toast.makeText(
                    this,
                    "Đã thêm ${imported.size}/${uris.size} bài",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    private fun addToPlaylist(item: MediaItem) {
        val controller = mediaController ?: return
        if (songList.any { it.mediaId == item.mediaId }) return

        controller.addMediaItem(item)
        songList.add(item)
        adapter.notifyItemInserted(songList.size - 1)
    }

    private fun updateCurrentSongInfo(controller: MediaController?) {
        val title = controller?.currentMediaItem?.mediaMetadata?.title ?: return
        binding.itemNotifi.tvTitle.text = title
    }

    private fun setupButtons() {
        binding.itemNotifi.play.setOnClickListener {
            mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
        }
        binding.itemNotifi.next.setOnClickListener {
            mediaController?.takeIf { it.hasNextMediaItem() }?.seekToNextMediaItem()
        }
        binding.itemNotifi.back.setOnClickListener {
            mediaController?.takeIf { it.hasPreviousMediaItem() }?.seekToPreviousMediaItem()
        }
    }

    override fun onStop() {
        super.onStop()
        progressManager.stopTracking()
        progressManager.mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    override fun onDestroy() {
        progressManager.stopTracking()
        ioExecutor.shutdown()
        super.onDestroy()
    }
}
