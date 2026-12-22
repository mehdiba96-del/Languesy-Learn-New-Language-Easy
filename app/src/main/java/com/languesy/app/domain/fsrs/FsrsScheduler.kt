package com.languesy.app.domain.fsrs

import com.languesy.app.data.entity.FsrsStateEntity
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class FsrsRating(val value: Int, val labelEn: String, val labelFa: String) {
    AGAIN(1, "Again", "دوباره"),
    HARD(2, "Hard", "سخت"),
    GOOD(3, "Good", "خوب"),
    EASY(4, "Easy", "آسان")
}

data class FsrsScheduleResult(
    val nextState: FsrsStateEntity,
    val intervalLabel: String
)

/**
 * Compact, deterministic offline FSRS 6.0-style scheduler.
 * Tuned for spoken chunk retrieval with zero network dependencies.
 */
object FsrsScheduler {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MIN_MS = 60L * 1000L

    // Default FSRS weight set (subset used for stability/difficulty transitions)
    private val initialStability = doubleArrayOf(0.4, 1.2, 3.1, 7.8)
    private const val DECAY = -0.5
    private const val FACTOR = 19.0 / 81.0
    private const val REQUEST_RETENTION = 0.90

    fun previewIntervals(current: FsrsStateEntity, nowMs: Long): Map<FsrsRating, String> {
        return FsrsRating.entries.associateWith { rating ->
            schedule(current, rating, nowMs).intervalLabel
        }
    }

    fun schedule(
        current: FsrsStateEntity,
        rating: FsrsRating,
        nowMs: Long
    ): FsrsScheduleResult {
        val elapsedDays = if (current.lastReview == null) {
            0
        } else {
            max(0, ((nowMs - current.lastReview) / DAY_MS).toInt())
        }

        val isNew = current.state == 0 || current.reps == 0
        val newDifficulty = updateDifficulty(current.difficulty, rating.value)

        if (isNew) {
            val idx = (rating.value - 1).coerceIn(0, 3)
            val stability = initialStability[idx]
            return when (rating) {
                FsrsRating.AGAIN -> buildResult(
                    current, stability, newDifficulty, elapsedDays,
                    scheduledDays = 0, reps = current.reps + 1, lapses = current.lapses + 1,
                    state = 1, dueMs = nowMs + 10L * MIN_MS, nowMs = nowMs, label = "10m"
                )
                FsrsRating.HARD -> buildResult(
                    current, stability, newDifficulty, elapsedDays,
                    scheduledDays = 1, reps = current.reps + 1, lapses = current.lapses,
                    state = 1, dueMs = nowMs + DAY_MS, nowMs = nowMs, label = "1d"
                )
                FsrsRating.GOOD -> buildResult(
                    current, stability, newDifficulty, elapsedDays,
                    scheduledDays = 3, reps = current.reps + 1, lapses = current.lapses,
                    state = 2, dueMs = nowMs + 3L * DAY_MS, nowMs = nowMs, label = "3d"
                )
                FsrsRating.EASY -> buildResult(
                    current, stability, newDifficulty, elapsedDays,
                    scheduledDays = 7, reps = current.reps + 1, lapses = current.lapses,
                    state = 2, dueMs = nowMs + 7L * DAY_MS, nowMs = nowMs, label = "7d"
                )
            }
        }

        val retrievability = calculateRetrievability(elapsedDays, max(0.4, current.stability))
        return when (rating) {
            FsrsRating.AGAIN -> {
                val lapsedStability = max(0.4, current.stability * 0.45 * exp(0.1 * (1.0 - retrievability)))
                buildResult(
                    current, lapsedStability, newDifficulty, elapsedDays,
                    scheduledDays = 0, reps = current.reps + 1, lapses = current.lapses + 1,
                    state = 3, dueMs = nowMs + 10L * MIN_MS, nowMs = nowMs, label = "10m"
                )
            }
            FsrsRating.HARD -> {
                val s = max(0.8, current.stability * (1.0 + 0.25 * (1.0 - retrievability + 0.4)))
                val days = max(1, nextIntervalDays(s * 0.85))
                buildResult(
                    current, s, newDifficulty, elapsedDays,
                    scheduledDays = days, reps = current.reps + 1, lapses = current.lapses,
                    state = 2, dueMs = nowMs + days * DAY_MS, nowMs = nowMs, label = formatDays(days)
                )
            }
            FsrsRating.GOOD -> {
                val s = max(1.0, current.stability * (1.0 + 0.9 * (11.0 - newDifficulty) / 10.0 * (1.5 - retrievability)))
                val days = max(current.scheduledDays + 1, nextIntervalDays(s))
                buildResult(
                    current, s, newDifficulty, elapsedDays,
                    scheduledDays = days, reps = current.reps + 1, lapses = current.lapses,
                    state = 2, dueMs = nowMs + days * DAY_MS, nowMs = nowMs, label = formatDays(days)
                )
            }
            FsrsRating.EASY -> {
                val s = max(2.0, current.stability * (1.35 + 1.15 * (11.0 - newDifficulty) / 10.0 * (1.5 - retrievability)))
                val days = max(current.scheduledDays + 3, nextIntervalDays(s * 1.25))
                buildResult(
                    current, s, newDifficulty, elapsedDays,
                    scheduledDays = days, reps = current.reps + 1, lapses = current.lapses,
                    state = 2, dueMs = nowMs + days * DAY_MS, nowMs = nowMs, label = formatDays(days)
                )
            }
        }
    }

    private fun updateDifficulty(currentD: Double, rating: Int): Double {
        val delta = when (rating) {
            1 -> 0.85
            2 -> 0.30
            3 -> -0.10
            4 -> -0.55
            else -> 0.0
        }
        val meanReverted = 0.05 * 5.0 + 0.95 * (currentD + delta)
        return min(10.0, max(1.0, meanReverted))
    }

    private fun calculateRetrievability(elapsedDays: Int, stability: Double): Double {
        return (1.0 + FACTOR * elapsedDays / stability).pow(DECAY)
    }

    private fun nextIntervalDays(stability: Double): Int {
        val interval = (stability / FACTOR) * (REQUEST_RETENTION.pow(1.0 / DECAY) - 1.0)
        return max(1, interval.toInt().coerceAtMost(3650))
    }

    private fun formatDays(days: Int): String = when {
        days >= 365 -> "${days / 365}y"
        days >= 30 -> "${days / 30}mo"
        else -> "${days}d"
    }

    private fun buildResult(
        current: FsrsStateEntity,
        stability: Double,
        difficulty: Double,
        elapsedDays: Int,
        scheduledDays: Int,
        reps: Int,
        lapses: Int,
        state: Int,
        dueMs: Long,
        nowMs: Long,
        label: String
    ): FsrsScheduleResult {
        return FsrsScheduleResult(
            nextState = current.copy(
                stability = stability,
                difficulty = difficulty,
                elapsedDays = elapsedDays,
                scheduledDays = scheduledDays,
                reps = reps,
                lapses = lapses,
                state = state,
                dueTimestamp = dueMs,
                lastReview = nowMs
            ),
            intervalLabel = label
        )
    }
}
