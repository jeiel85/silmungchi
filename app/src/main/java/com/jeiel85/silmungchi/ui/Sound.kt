package com.jeiel85.silmungchi.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** Soft plucks on a pentatonic scale, made here instead of shipped as files. */
class Sound(context: Context) {
    var on = true
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val notes: List<Int> = try {
        SCALE.mapIndexed { i, semis -> pool.load(wav(File(context.cacheDir, "note-v1-$i.wav"), 220 * 2.0.pow(semis / 12.0)).path, 1) }
    } catch (e: IOException) { Log.w("Silmungchi", "no sound: the notes could not be written", e); emptyList() }

    fun play(note: Int, volume: Float = .5f) { if (on) notes.getOrNull(note.coerceIn(0, SCALE.lastIndex))?.let { pool.play(it, volume, volume, 1, 0, 1f) } }
    fun release() = pool.release()

    private fun wav(file: File, hz: Double): File {
        val n = RATE * 9 / 10
        DataOutputStream(file.outputStream().buffered()).use { o ->
            fun le(v: Int, bytes: Int) = repeat(bytes) { o.write(v shr (8 * it)) }
            o.writeBytes("RIFF"); le(36 + n * 2, 4); o.writeBytes("WAVEfmt "); le(16, 4); le(1, 2); le(1, 2); le(RATE, 4); le(RATE * 2, 4); le(2, 2); le(16, 2); o.writeBytes("data"); le(n * 2, 4)
            for (i in 0 until n) {
                val t = i / RATE.toDouble(); val w = 2 * PI * hz * t
                val v = (sin(w) * exp(-4.5 * t) + .35 * sin(2 * w) * exp(-8 * t) + .12 * sin(4 * w) * exp(-16 * t)) * (t / .006).coerceAtMost(1.0) * ((n - i) / 2000.0).coerceAtMost(1.0)
                le((v * 19000).toInt(), 2)
            }
        }
        return file
    }

    companion object { private const val RATE = 22050; val SCALE = listOf(0, 3, 5, 7, 10, 12, 15, 17, 19, 22, 24, 27) }
}
