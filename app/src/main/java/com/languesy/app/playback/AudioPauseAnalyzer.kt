package com.languesy.app.playback

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.languesy.app.data.entity.VoiceAnalysisEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteOrder
import kotlin.math.sqrt

data class TimelineSegment(
    val isSpeech: Boolean,
    val durationMs: Long
)

/**
 * 100% offline local pause & fluency analyzer using MediaExtractor + MediaCodec PCM decoding.
 * Computes speaking duration, silent pauses (>= 800ms), long pauses (>= 1500ms),
 * average speaking burst duration, and a compact segment timeline for Canvas rendering.
 */
object AudioPauseAnalyzer {
    private const val WINDOW_MS = 100L
    private const val PAUSE_THRESHOLD_MS = 800L
    private const val LONG_PAUSE_THRESHOLD_MS = 1500L
    private const val MIN_SPEECH_MS = 150L
    private const val MAX_TIMELINE_SEGMENTS = 80

    suspend fun analyze(
        voiceNoteId: Long,
        filePath: String,
        fallbackDurationMs: Long
    ): VoiceAnalysisEntity = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            return@withContext fallbackAnalysis(voiceNoteId, fallbackDurationMs)
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return@withContext fallbackAnalysis(voiceNoteId, fallbackDurationMs)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext fallbackAnalysis(voiceNoteId, fallbackDurationMs)
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1
            val samplesPerWindow = ((sampleRate * WINDOW_MS) / 1000L).toInt().coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var isInputDone = false
            var isOutputDone = false

            val windowRmsList = ArrayList<Double>()
            var accSumSq = 0.0
            var accCount = 0

            while (!isOutputDone) {
                if (!isInputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                isInputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    if (info.size > 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null) {
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val shortBuf = outBuf.asShortBuffer()
                            var i = 0
                            while (i < shortBuf.remaining()) {
                                val sample = shortBuf.get(i).toDouble() / 32768.0
                                accSumSq += sample * sample
                                accCount += 1
                                if (accCount >= samplesPerWindow) {
                                    windowRmsList.add(sqrt(accSumSq / accCount))
                                    accSumSq = 0.0
                                    accCount = 0
                                }
                                i += channelCount
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isOutputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    // Drain finished safely
                    if (windowRmsList.isNotEmpty()) break
                }
            }

            if (accCount > 0) {
                windowRmsList.add(sqrt(accSumSq / accCount))
            }

            if (windowRmsList.isEmpty()) {
                return@withContext fallbackAnalysis(voiceNoteId, fallbackDurationMs)
            }

            // Dynamic RMS threshold calibrated between noise floor (20th percentile) and peak (95th percentile)
            val sortedRms = windowRmsList.sorted()
            val noiseFloor = sortedRms[(sortedRms.size * 0.20).toInt().coerceIn(0, sortedRms.lastIndex)]
            val peakRef = sortedRms[(sortedRms.size * 0.95).toInt().coerceIn(0, sortedRms.lastIndex)]
            val threshold = (noiseFloor + (peakRef - noiseFloor) * 0.22).coerceAtLeast(0.012)

            val rawSegments = ArrayList<TimelineSegment>()
            var curIsSpeech = windowRmsList[0] >= threshold
            var curMs = WINDOW_MS
            for (i in 1 until windowRmsList.size) {
                val isSpeech = windowRmsList[i] >= threshold
                if (isSpeech == curIsSpeech) {
                    curMs += WINDOW_MS
                } else {
                    rawSegments.add(TimelineSegment(curIsSpeech, curMs))
                    curIsSpeech = isSpeech
                    curMs = WINDOW_MS
                }
            }
            rawSegments.add(TimelineSegment(curIsSpeech, curMs))

            val totalMs = (windowRmsList.size * WINDOW_MS).coerceAtLeast(fallbackDurationMs)
            val speechMs = rawSegments.filter { it.isSpeech && it.durationMs >= MIN_SPEECH_MS }.sumOf { it.durationMs }
            val pauseMs = (totalMs - speechMs).coerceAtLeast(0L)
            val pauseCount = rawSegments.count { !it.isSpeech && it.durationMs >= PAUSE_THRESHOLD_MS }
            val longPauseCount = rawSegments.count { !it.isSpeech && it.durationMs >= LONG_PAUSE_THRESHOLD_MS }
            val speechBursts = rawSegments.filter { it.isSpeech && it.durationMs >= MIN_SPEECH_MS }
            val avgBurstMs = if (speechBursts.isNotEmpty()) {
                speechBursts.sumOf { it.durationMs } / speechBursts.size
            } else 0L

            val compactSegments = compressSegments(rawSegments, MAX_TIMELINE_SEGMENTS)
            val jsonArr = JSONArray()
            for (seg in compactSegments) {
                jsonArr.put(
                    JSONObject()
                        .put("s", if (seg.isSpeech) 1 else 0)
                        .put("d", seg.durationMs)
                )
            }

            VoiceAnalysisEntity(
                voiceNoteId = voiceNoteId,
                totalMs = totalMs,
                speechMs = speechMs,
                pauseMs = pauseMs,
                pauseCount = pauseCount,
                longPauseCount = longPauseCount,
                avgBurstMs = avgBurstMs,
                segmentsJson = jsonArr.toString(),
                analyzedAt = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            fallbackAnalysis(voiceNoteId, fallbackDurationMs)
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
                // Safe ignore
            }
            try {
                extractor.release()
            } catch (_: Exception) {
                // Safe ignore
            }
        }
    }

    private fun compressSegments(raw: List<TimelineSegment>, maxCount: Int): List<TimelineSegment> {
        if (raw.size <= maxCount) return raw
        val ratio = (raw.size.toFloat() / maxCount.toFloat())
        val out = ArrayList<TimelineSegment>(maxCount)
        var i = 0
        while (i < maxCount) {
            val start = (i * ratio).toInt().coerceIn(0, raw.lastIndex)
            val end = ((i + 1) * ratio).toInt().coerceIn(start + 1, raw.size)
            val slice = raw.subList(start, end)
            val dur = slice.sumOf { it.durationMs }
            val speechDur = slice.filter { it.isSpeech }.sumOf { it.durationMs }
            out.add(TimelineSegment(isSpeech = speechDur * 2 >= dur, durationMs = dur.coerceAtLeast(1L)))
            i += 1
        }
        return out
    }

    fun parseSegments(segmentsJson: String): List<TimelineSegment> {
        return try {
            val arr = JSONArray(segmentsJson)
            val out = ArrayList<TimelineSegment>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                out.add(TimelineSegment(isSpeech = obj.optInt("s", 0) == 1, durationMs = obj.optLong("d", 100L)))
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fallbackAnalysis(voiceNoteId: Long, durationMs: Long): VoiceAnalysisEntity {
        val safeTotal = durationMs.coerceAtLeast(1000L)
        val estSpeech = (safeTotal * 0.72).toLong()
        val estPause = safeTotal - estSpeech
        val json = """[{"s":1,"d":$estSpeech},{"s":0,"d":$estPause}]"""
        return VoiceAnalysisEntity(
            voiceNoteId = voiceNoteId,
            totalMs = safeTotal,
            speechMs = estSpeech,
            pauseMs = estPause,
            pauseCount = 0,
            longPauseCount = 0,
            avgBurstMs = estSpeech,
            segmentsJson = json,
            analyzedAt = System.currentTimeMillis()
        )
    }
}
