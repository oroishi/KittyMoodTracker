package com.example.kittymoodtracker.util

import android.media.MediaPlayer
import android.net.Uri
import java.io.File

/**
 * Простой обёрточный плеер над MediaPlayer для воспроизведения одного аудиофайла.
 */
class AudioPlayer {
    private var player: MediaPlayer? = null
    private var _isPlaying: Boolean = false
    val isPlaying: Boolean get() = _isPlaying

    /** Воспроизводит файл по file:// URI-строке. Если уже играет — пауза, если на паузе — продолжает. */
    fun togglePlayback(uriStr: String, onCompletion: () -> Unit) {
        val existing = player
        if (existing != null && _isPlaying) {
            existing.pause()
            _isPlaying = false
            return
        }
        if (existing != null && !_isPlaying) {
            existing.start()
            _isPlaying = true
            return
        }
        // Новый файл
        val file = runCatching {
            val path = Uri.parse(uriStr).path ?: uriStr
            File(path).takeIf { it.exists() }
        }.getOrNull() ?: return

        val mp = MediaPlayer()
        mp.setDataSource(file.absolutePath)
        mp.prepare()
        mp.setOnCompletionListener {
            _isPlaying = false
            onCompletion()
        }
        mp.start()
        _isPlaying = true
        player = mp
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        _isPlaying = false
    }

    fun release() {
        stop()
    }
}
