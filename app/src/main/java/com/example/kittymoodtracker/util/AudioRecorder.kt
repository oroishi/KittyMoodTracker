package com.example.kittymoodtracker.util

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.kittymoodtracker.data.local.account.AccountFiles
import java.io.File

/**
 * Записывает аудио в каталог текущего аккаунта (files.audioDir()), а не в общий
 * filesDir/audio. После смены аккаунта новый AudioRecorder создаётся с новым
 * AccountFiles — старые записи остаются изолированы в каталоге прошлого аккаунта.
 */
class AudioRecorder(
    private val context: Context,
    private val files: AccountFiles
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    fun start(): File {
        val file = File(files.audioDir(), "rec_${System.currentTimeMillis()}.m4a")
        outputFile = file
        recorder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            MediaRecorder(context) else MediaRecorder()).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        return file
    }

    fun amplitude(): Int = try {
        recorder?.maxAmplitude ?: 0
    } catch (_: Throwable) { 0 }

    fun stop(): File? {
        return try {
            recorder?.apply {
                stop()
                release()
            }
            outputFile
        } catch (_: Throwable) {
            try { recorder?.release() } catch (_: Throwable) {}
            outputFile
        } finally {
            recorder = null
        }
    }

    fun cancel() {
        try { recorder?.stop() } catch (_: Throwable) {}
        try { recorder?.release() } catch (_: Throwable) {}
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}
