package com.languesy.app.alarm

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ChimeGenerator {
    private const val SAMPLE_RATE = 44100

    /**
     * Synthesizes a clean warm brass-like two-note chime offline using AudioTrack,
     * with a graceful ToneGenerator fallback if AudioTrack fails on a device.
     */
    suspend fun playTransitionChime(isWakeUp: Boolean = false) = withContext(Dispatchers.IO) {
        try {
            val notes = if (isWakeUp) {
                listOf(523.25 to 0.35, 659.25 to 0.35, 783.99 to 0.65) // C5 -> E5 -> G5
            } else {
                listOf(587.33 to 0.32, 880.00 to 0.55) // D5 -> A5
            }
            val totalSamples = notes.sumOf { (_, dur) -> (dur * SAMPLE_RATE).toInt() }
            val pcm = ShortArray(totalSamples)
            var offset = 0
            for ((freq, dur) in notes) {
                val count = (dur * SAMPLE_RATE).toInt()
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = if (i < 400) i / 400.0 else exp(-3.2 * t / dur)
                    val fundamental = sin(2.0 * PI * freq * t)
                    val harmonic = 0.25 * sin(2.0 * PI * (freq * 2.0) * t)
                    val sample = ((fundamental + harmonic) * 0.55 * env * Short.MAX_VALUE).toInt()
                    pcm[offset + i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                offset += count
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((totalSamples * 1000L / SAMPLE_RATE) + 120L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_ALARM, 85)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                Thread.sleep(500L)
                tone.release()
            } catch (_: Exception) {
                // Silent fallback if audio device is unavailable
            }
        }
    }
}
