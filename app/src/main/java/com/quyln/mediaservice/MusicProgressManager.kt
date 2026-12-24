package com.quyln.mediaservice

import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.session.MediaController

class MusicProgressManager {

    private val handler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    var mediaController: MediaController? = null

    var onProgressUpdate: ((progressPercent: Int, currentPosition: Long, duration: Long) -> Unit)? = null

    fun startTracking() {
        stopTracking()

        val runnable = object : Runnable {
            override fun run() {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val currentPosition = controller.currentPosition
                    val duration = controller.duration

                    if (duration > 0 && duration != C.TIME_UNSET) {
                        val progressPercent = ((currentPosition * 100) / duration).toInt()
                        onProgressUpdate?.invoke(progressPercent, currentPosition, duration)
                    }
                }
                handler.postDelayed(this, 1000)
            }
        }
        progressRunnable = runnable
        handler.post(runnable)
    }

    fun stopTracking() {
        progressRunnable?.let { handler.removeCallbacks(it) }
        progressRunnable = null
    }
}
