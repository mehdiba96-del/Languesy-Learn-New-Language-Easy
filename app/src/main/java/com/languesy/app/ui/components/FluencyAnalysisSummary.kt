package com.languesy.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.entity.VoiceAnalysisEntity
import com.languesy.app.playback.AudioPauseAnalyzer
import com.languesy.app.ui.theme.LocalLanguesyColors

/**
 * Renders cached offline pause/fluency metrics plus a sleek Canvas speech-vs-pause timeline bar.
 */
@Composable
fun FluencyAnalysisSummary(
    analysis: VoiceAnalysisEntity,
    modifier: Modifier = Modifier
) {
    val colors = LocalLanguesyColors.current
    val segments = remember(analysis.segmentsJson) {
        AudioPauseAnalyzer.parseSegments(analysis.segmentsJson)
    }
    val pauseRatio = if (analysis.totalMs > 0L) {
        ((analysis.pauseMs * 100L) / analysis.totalMs).toInt()
    } else 0
    val avgBurstSec = String.format("%.1fs", analysis.avgBurstMs / 1000.0)

    Column(modifier = modifier.fillMaxWidth()) {
        // Timeline Canvas Bar
        if (segments.isNotEmpty()) {
            val totalSegMs = segments.sumOf { it.durationMs }.coerceAtLeast(1L)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.glassBorder)
            ) {
                var x = 0f
                for (seg in segments) {
                    val w = (seg.durationMs.toFloat() / totalSegMs.toFloat()) * size.width
                    drawRoundRect(
                        color = if (seg.isSpeech) colors.accentTeal else colors.ratingAgain.copy(alpha = 0.55f),
                        topLeft = Offset(x, 0f),
                        size = Size(w.coerceAtLeast(1f), size.height),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    x += w
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Compact Metric Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetricPill("Pause $pauseRatio%", colors.ratingHard)
            MetricPill("≥0.8s: ${analysis.pauseCount}", colors.accentBrass)
            MetricPill("≥1.5s: ${analysis.longPauseCount}", colors.ratingAgain)
            MetricPill("Burst $avgBurstSec", colors.accentTeal)
        }
    }
}

@Composable
private fun MetricPill(
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}
