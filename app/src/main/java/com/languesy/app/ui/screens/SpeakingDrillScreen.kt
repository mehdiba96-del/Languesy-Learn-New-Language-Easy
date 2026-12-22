package com.languesy.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.alarm.ChimeGenerator
import com.languesy.app.data.entity.SpeakingTopicEntity
import com.languesy.app.data.entity.VoiceAnalysisEntity
import com.languesy.app.data.entity.VoiceNoteEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.FluencyAnalysisSummary
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DrillMode {
    ONE_MIN,
    FIVE_MIN,
    TEN_MIN,
    ALTERNATING
}

private fun drillMinutesForStep(mode: DrillMode, stepIndex: Int): Int = when (mode) {
    DrillMode.ONE_MIN -> 1
    DrillMode.FIVE_MIN -> 5
    DrillMode.TEN_MIN -> 10
    DrillMode.ALTERNATING -> when {
        stepIndex <= 0 -> 1
        stepIndex % 2 == 1 -> 5
        else -> 10
    }
}

@Composable
fun SpeakingDrillScreen(
    topics: List<SpeakingTopicEntity>,
    recordings: List<VoiceNoteEntity>,
    analyses: Map<Long, VoiceAnalysisEntity>,
    defaultRecordAudio: Boolean,
    audioManager: LanguesyAudioManager,
    onRequestMicPermission: () -> Boolean,
    onRecordingSaved: (filePath: String, durationMs: Long, sessionId: String) -> Unit,
    onAnalyzeRecording: (VoiceNoteEntity) -> Unit,
    onMinutesLogged: (minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    var selectedMode by remember { mutableStateOf(DrillMode.FIVE_MIN) }
    var isRunning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var secondsRemaining by remember { mutableIntStateOf(5 * 60) }
    var topicIndex by remember { mutableIntStateOf(0) }
    var recordEnabled by remember { mutableStateOf(defaultRecordAudio) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var activeSessionId by remember { mutableStateOf("") }
    var analyzingId by remember { mutableStateOf<Long?>(null) }

    val totalPhaseSeconds = drillMinutesForStep(selectedMode, stepIndex) * 60
    val progress = if (totalPhaseSeconds > 0) {
        secondsRemaining.toFloat() / totalPhaseSeconds.toFloat()
    } else 0f
    val currentTopic = topics.getOrNull(topicIndex % topics.size.coerceAtLeast(1))

    fun finishDrill() {
        val elapsedMin = if (sessionStartMs > 0L) {
            ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
        } else 0
        if (elapsedMin > 0) onMinutesLogged(elapsedMin)
        val saved = audioManager.stopRecording()
        if (saved != null) {
            onRecordingSaved(saved.first, saved.second, activeSessionId)
        }
        isRunning = false
        isPaused = false
        stepIndex = 0
        secondsRemaining = drillMinutesForStep(selectedMode, 0) * 60
        sessionStartMs = 0L
    }

    LaunchedEffect(analyses) {
        if (analyzingId != null && analyses.containsKey(analyzingId)) {
            analyzingId = null
        }
    }

    LaunchedEffect(selectedMode, isRunning) {
        if (!isRunning) {
            stepIndex = 0
            secondsRemaining = drillMinutesForStep(selectedMode, 0) * 60
        }
    }

    LaunchedEffect(isRunning, isPaused, stepIndex, selectedMode) {
        if (!isRunning || isPaused) return@LaunchedEffect
        while (isRunning && !isPaused && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        }
        if (isRunning && !isPaused && secondsRemaining <= 0) {
            ChimeGenerator.playTransitionChime(isWakeUp = false)
            if (selectedMode == DrillMode.ALTERNATING) {
                val next = stepIndex + 1
                stepIndex = next
                secondsRemaining = drillMinutesForStep(selectedMode, next) * 60
            } else {
                finishDrill()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRunning) audioManager.stopRecording()
            audioManager.stopPlayback()
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.speakingDrill,
                subtitle = strings.speakingDrillSub,
                onBack = {
                    if (isRunning) finishDrill()
                    onBack()
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "mode_selector", contentType = "modes") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            DrillMode.ONE_MIN to strings.mode1Min,
                            DrillMode.FIVE_MIN to strings.mode5Min,
                            DrillMode.TEN_MIN to strings.mode10Min,
                            DrillMode.ALTERNATING to strings.modeAlternating
                        )
                        modes.forEach { (mode, label) ->
                            AccentChip(
                                label = label,
                                selected = selectedMode == mode,
                                accent = if (mode == DrillMode.ALTERNATING) colors.accentTeal else colors.accentBrass,
                                onClick = { if (!isRunning) selectedMode = mode }
                            )
                        }
                    }
                }

                item(key = "timer_card", contentType = "hero") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        borderColor = if (isRunning) colors.accentTeal.copy(alpha = 0.5f) else colors.glassBorder
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(190.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(176.dp)) {
                                    drawArc(
                                        color = colors.glassBorder,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = colors.accentTeal,
                                        startAngle = -90f,
                                        sweepAngle = 360f * progress,
                                        useCenter = false,
                                        style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format("%02d:%02d", secondsRemaining / 60, secondsRemaining % 60),
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (selectedMode == DrillMode.ALTERNATING && isRunning) {
                                            "Round #${stepIndex + 1}"
                                        } else {
                                            "${drillMinutesForStep(selectedMode, stepIndex)} min"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = if (recordEnabled) colors.ratingAgain else colors.textMuted
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.recordAudio, color = colors.textPrimary)
                                }
                                Switch(
                                    checked = recordEnabled,
                                    onCheckedChange = { checked ->
                                        if (!checked || onRequestMicPermission()) {
                                            recordEnabled = checked
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBrass)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (!isRunning) {
                                Button(
                                    onClick = {
                                        activeSessionId = "drill_${System.currentTimeMillis()}"
                                        sessionStartMs = System.currentTimeMillis()
                                        stepIndex = 0
                                        secondsRemaining = drillMinutesForStep(selectedMode, 0) * 60
                                        isPaused = false
                                        isRunning = true
                                        scope.launch { ChimeGenerator.playTransitionChime(isWakeUp = false) }
                                        if (recordEnabled && onRequestMicPermission()) {
                                            audioManager.startRecording(activeSessionId)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentTeal,
                                        contentColor = colors.backgroundBottom
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Speaking", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { isPaused = !isPaused },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                            contentDescription = null,
                                            tint = colors.accentBrass
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isPaused) strings.resume else strings.pause, color = colors.textPrimary)
                                    }
                                    Button(
                                        onClick = { finishDrill() },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.ratingAgain,
                                            contentColor = colors.textPrimary
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.stop, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (currentTopic != null) {
                    item(key = "topic_card", contentType = "topic") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${currentTopic.category} • ${currentTopic.level}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentBrass
                                )
                                TextButton(
                                    onClick = {
                                        if (topics.isNotEmpty()) {
                                            topicIndex = (topicIndex + 1) % topics.size
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentTeal)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.shuffleTopic, color = colors.accentTeal)
                                }
                            }
                            Text(
                                text = currentTopic.promptText,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                item(key = "history_header", contentType = "header") {
                    Text(
                        text = strings.recordingsHistory,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                }

                if (recordings.isEmpty()) {
                    item(key = "history_empty", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.noRecordingsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(
                        items = recordings,
                        key = { it.id },
                        contentType = { "recording" }
                    ) { rec ->
                        val analysis = analyses[rec.id]
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dateFmt.format(Date(rec.createdAt)),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${(rec.durationMs / 1000L).coerceAtLeast(1L)}s",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBrass
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (analysis == null) {
                                        TextButton(
                                            onClick = {
                                                analyzingId = rec.id
                                                onAnalyzeRecording(rec)
                                            }
                                        ) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.accentBrass)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (analyzingId == rec.id) strings.analyzing else strings.analyzeFluency,
                                                color = colors.accentBrass
                                            )
                                        }
                                    }
                                    IconButton(onClick = { audioManager.playLocalFile(rec.filePath) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.accentTeal)
                                    }
                                }
                            }
                            if (analysis != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FluencyAnalysisSummary(analysis = analysis)
                            }
                        }
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}
