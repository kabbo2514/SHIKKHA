package com.nctb.learn.feature.social

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Records one voice message into the app cache and hands back the bytes.
 *
 * Recording starts only from a tap, stops on a tap or a cancel, and the
 * temporary file is always deleted. A failure never crashes the app; the
 * caller gets null and shows a message.
 */
class VoiceRecorder(private val context: Context) {

    data class Clip(val bytes: ByteArray, val seconds: Int)

    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    val isRecording: Boolean get() = recorder != null

    fun start(): Boolean {
        if (recorder != null) return true
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) return false
        val out = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(64_000)
            r.setOutputFile(out.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = out
            startedAt = System.currentTimeMillis()
            true
        }.getOrElse {
            runCatching { recorder?.release() }
            recorder = null
            out.delete()
            false
        }
    }

    /** Seconds recorded so far, for the live timer. */
    fun seconds(): Int =
        if (recorder == null) 0
        else ((System.currentTimeMillis() - startedAt) / 1000L).toInt().coerceIn(0, 300)

    fun stop(): Clip? {
        val r = recorder ?: return null
        recorder = null
        val seconds = seconds(startedAt).coerceAtLeast(1)
        val stopped = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        val out = file ?: return null
        file = null
        if (!stopped) {
            out.delete()
            return null
        }
        val bytes = runCatching { out.readBytes() }.getOrNull()
        out.delete()
        return bytes?.takeIf { it.isNotEmpty() }?.let { Clip(it, seconds) }
    }

    fun cancel() {
        recorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        recorder = null
        file?.delete()
        file = null
    }

    private fun seconds(from: Long): Int =
        ((System.currentTimeMillis() - from) / 1000L).toInt().coerceIn(1, 300)
}
