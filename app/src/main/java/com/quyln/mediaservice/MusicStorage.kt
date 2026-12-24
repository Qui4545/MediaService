package com.quyln.mediaservice

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import java.io.File
import java.io.FileOutputStream
import java.io.FilenameFilter
object MusicStorage {

    private const val DIR_NAME = "music"
    private const val TMP_SUFFIX = ".tmp"

    fun getMusicDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun loadSongs(context: Context): List<MediaItem> {
        val files = getMusicDir(context)
            .listFiles(FilenameFilter { _, name -> !name.endsWith(TMP_SUFFIX) })
            ?: return emptyList()
        return files
            .sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.name })
            .map { toMediaItem(it) }
    }

    fun toMediaItem(file: File): MediaItem {
        val uri = Uri.fromFile(file)
        return MediaItem.Builder()
            .setMediaId(file.name)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(stripExtension(file.name))
                    .build()
            )
            // MediaController gửi item sang service chỉ còn requestMetadata.mediaUri
            .setRequestMetadata(
                MediaItem.RequestMetadata.Builder()
                    .setMediaUri(uri)
                    .build()
            )
            .build()
    }

    fun importSong(context: Context, source: Uri): File? {
        val resolver = context.contentResolver

        var displayName: String? = null
        var size = -1L
        try {
            resolver.query(source, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameCol = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeCol = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameCol >= 0) displayName = c.getString(nameCol)
                    if (sizeCol >= 0 && !c.isNull(sizeCol)) size = c.getLong(sizeCol)
                }
            }
        } catch (e: Exception) {
        }

        var name = displayName?.takeIf { it.isNotBlank() }
            ?: "song_${System.currentTimeMillis()}.mp3"
        name = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")

        val dir = getMusicDir(context)
        var dest = File(dir, name)
        if (dest.exists()) {
            if (size > 0 && dest.length() == size) return dest
            dest = uniqueFile(dir, name)
        }

        val tmp = File(dir, dest.name + TMP_SUFFIX)
        try {
            val input = resolver.openInputStream(source) ?: return null
            input.use { ins ->
                FileOutputStream(tmp).use { out -> ins.copyTo(out) }
            }
        } catch (e: Exception) {
            tmp.delete()
            return null
        }
        if (!tmp.renameTo(dest)) {
            tmp.delete()
            return null
        }
        return dest
    }

    private fun uniqueFile(dir: File, name: String): File {
        val base = stripExtension(name)
        val ext = name.substring(base.length)
        var i = 1
        var f: File
        do {
            f = File(dir, "$base (${i++})$ext")
        } while (f.exists())
        return f
    }

    private fun stripExtension(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot) else name
    }
}
