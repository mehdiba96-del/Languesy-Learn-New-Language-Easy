package com.languesy.app.playback

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Offline audio manager handling Android TextToSpeech (including multi-paragraph wake-up scripts),
 * local MediaRecorder voice notes, and AndroidX Media3 ExoPlayer playback.
 */
class LanguesyAudioManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recorder: MediaRecorder? = null
    private var exoPlayer: ExoPlayer? = null
    private var currentRecordingFile: File? = null
    private var recordingStartMs: Long = 0L

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(0.94f)
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            }
        }
    }

    fun speak(text: String, rate: Float = 0.94f) {
        if (!ttsReady) return
        tts?.setSpeechRate(rate)
        val id = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /**
     * Queues a long multi-paragraph wake-up script safely in sentence/chunk slices so Android TTS
     * never truncates past getMaxSpeechInputLength() during 5-min or 10-min intervals.
     */
    fun speakLongScript(script: String, rate: Float = 0.91f) {
        if (!ttsReady) return
        tts?.stop()
        tts?.setSpeechRate(rate)
        val maxLen = 1800
        val paragraphs = script.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        var first = true
        for (para in paragraphs) {
            var remaining = para
            while (remaining.isNotEmpty()) {
                val slice = if (remaining.length <= maxLen) {
                    remaining.also { remaining = "" }
                } else {
                    val cut = remaining.lastIndexOf('.', maxLen).takeIf { it > 200 } ?: maxLen
                    val head = remaining.substring(0, cut + 1).trim()
                    remaining = remaining.substring(cut + 1).trim()
                    head
                }
                val mode = if (first) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                tts?.speak(slice, mode, null, UUID.randomUUID().toString())
                if (mode == TextToSpeech.QUEUE_FLUSH) first = false
                tts?.playSilentUtterance(450L, TextToSpeech.QUEUE_ADD, UUID.randomUUID().toString())
            }
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun startRecording(prefix: String): File? {
        stopRecording()
        return try {
            val dir = File(appContext.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.m4a")
            val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = newRecorder
            currentRecordingFile = file
            recordingStartMs = System.currentTimeMillis()
            _isRecording.value = true
            file
        } catch (_: Exception) {
            _isRecording.value = false
            currentRecordingFile = null
            null
        }
    }

    fun stopRecording(): Pair<String, Long>? {
        val rec = recorder ?: return null
        val file = currentRecordingFile
        val duration = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
        return try {
            rec.stop()
            rec.release()
            recorder = null
            currentRecordingFile = null
            _isRecording.value = false
            if (file != null && file.exists()) {
                file.absolutePath to duration
            } else {
                null
            }
        } catch (_: Exception) {
            try {
                rec.release()
            } catch (_: Exception) {
                // Safe ignore
            }
            recorder = null
            currentRecordingFile = null
            _isRecording.value = false
            null
        }
    }

    fun playLocalFile(filePath: String) {
        val file = File(filePath)
        if (!file.exists()) return
        try {
            val player = exoPlayer ?: ExoPlayer.Builder(appContext).build().also {
                exoPlayer = it
            }
            player.setMediaItem(MediaItem.fromUri(file.toURI().toString()))
            player.prepare()
            player.playWhenReady = true
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun stopPlayback() {
        exoPlayer?.stop()
    }

    fun release() {
        stopSpeaking()
        stopRecording()
        tts?.shutdown()
        tts = null
        exoPlayer?.release()
        exoPlayer = null
    }
}
