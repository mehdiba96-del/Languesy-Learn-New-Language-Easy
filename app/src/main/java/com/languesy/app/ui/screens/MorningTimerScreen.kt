package com.languesy.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.alarm.ChimeGenerator
import com.languesy.app.data.entity.SpeakingTopicEntity
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Computes exact phase duration for the signature alternating speaking loop:
 * index 0 -> 1 min (warm-up)
 * index 1 -> 5 min (focused)
 * index 2 -> 10 min (deep flow)
 * index 3 -> 5 min
 * index 4 -> 10 min ... (repeats 5 <-> 10 indefinitely until stopped)
 */
private fun intervalMinutesForIndex(index: Int): Int {
    return when {
        index <= 0 -> 1
        index % 2 == 1 -> 5
        else -> 10
    }
}

@Composable
fun MorningTimerScreen(
    topics: List<SpeakingTopicEntity>,
    schedule: TimerScheduleEntity,
    defaultRecordAudio: Boolean,
    audioManager: LanguesyAudioManager,
    onRequestMicPermission: () -> Boolean,
    onSaveSchedule: (hour: Int, minute: Int, enabled: Boolean, recordAudio: Boolean) -> Unit,
    onSessionRecordingSaved: (filePath: String, durationMs: Long, sessionId: String) -> Unit,
    onMinutesLogged: (minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val scope = rememberCoroutineScope()

    var isRunning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secondsRemaining by remember { mutableIntStateOf(intervalMinutesForIndex(0) * 60) }
    var topicIndex by remember { mutableIntStateOf(0) }
    var recordEnabled by remember { mutableStateOf(defaultRecordAudio) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var activeSessionId by remember { mutableStateOf("") }

    var alarmHour by remember(schedule.hour) { mutableIntStateOf(schedule.hour) }
    var alarmMinute by remember(schedule.minute) { mutableIntStateOf(schedule.minute) }
    var alarmEnabled by remember(schedule.enabled) { mutableStateOf(schedule.enabled) }

    val totalPhaseSeconds = intervalMinutesForIndex(phaseIndex) * 60
    val currentTopic = topics.getOrNull(topicIndex % (topics.size.coerceAtLeast(1)))
    val progress = if (totalPhaseSeconds > 0) {
        secondsRemaining.toFloat() / totalPhaseSeconds.toFloat()
    } else 0f

    val phaseLabel = when {
        !isRunning -> strings.phaseReady
        phaseIndex == 0 -> strings.phaseWarmup
        phaseIndex % 2 == 1 -> strings.phaseFocus
        else -> strings.phaseDeep
    }

    fun finishAndStop() {
        val elapsedMin = if (sessionStartMs > 0L) {
            ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
        } else 0
        if (elapsedMin > 0) {
            onMinutesLogged(elapsedMin)
        }
        val recorded = audioManager.stopRecording()
        if (recorded != null) {
            onSessionRecordingSaved(recorded.first, recorded.second, activeSessionId)
        }
        isRunning = false
        isPaused = false
        phaseIndex = 0
        secondsRemaining = intervalMinutesForIndex(0) * 60
        sessionStartMs = 0L
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRunning) {
                audioManager.stopRecording()
            }
        }
    }

    LaunchedEffect(isRunning, isPaused, phaseIndex) {
        if (!isRunning || isPaused) return@LaunchedEffect
        while (isRunning && !isPaused && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        }
        if (isRunning && !isPaused && secondsRemaining <= 0) {
            ChimeGenerator.playTransitionChime(isWakeUp = false)
            val nextIdx = phaseIndex + 1
            phaseIndex = nextIdx
            secondsRemaining = intervalMinutesForIndex(nextIdx) * 60
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.morningTimer,
                subtitle = "Ring → 1m → Ring → 5m ↔ 10m",
                onBack = {
                    if (isRunning) finishAndStop()
                    onBack()
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Big circular timer
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    borderColor = if (isRunning) colors.accentBrass.copy(alpha = 0.55f) else colors.glassBorder
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (phaseIndex == 0 && isRunning) colors.accentBrass else colors.accentTeal
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(196.dp)) {
                                drawArc(
                                    color = colors.glassBorder,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (phaseIndex % 2 == 0) colors.accentBrass else colors.accentTeal,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val mins = secondsRemaining / 60
                                val secs = secondsRemaining % 60
                                Text(
                                    text = String.format("%02d:%02d", mins, secs),
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isRunning) "Round #${phaseIndex + 1}" else "Loop ready",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Record Audio Toggle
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
                                Text(
                                    text = strings.recordAudio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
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

                        // Controls
                        if (!isRunning) {
                            Button(
                                onClick = {
                                    activeSessionId = "morning_${System.currentTimeMillis()}"
                                    sessionStartMs = System.currentTimeMillis()
                                    phaseIndex = 0
                                    secondsRemaining = intervalMinutesForIndex(0) * 60
                                    isPaused = false
                                    isRunning = true
                                    scope.launch { ChimeGenerator.playTransitionChime(isWakeUp = true) }
                                    if (recordEnabled && onRequestMicPermission()) {
                                        audioManager.startRecording(activeSessionId)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentBrass,
                                    contentColor = colors.backgroundBottom
                                )
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.startNow, fontWeight = FontWeight.Bold)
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
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { ChimeGenerator.playTransitionChime(isWakeUp = false) }
                                        val nextIdx = phaseIndex + 1
                                        phaseIndex = nextIdx
                                        secondsRemaining = intervalMinutesForIndex(nextIdx) * 60
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = colors.accentTeal
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.skipPhase, color = colors.textPrimary)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { finishAndStop() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.ratingAgain,
                                    contentColor = colors.textPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.stop, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Speaking Topic Prompt Card
                if (currentTopic != null) {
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
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.accentTeal
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.shuffleTopic, color = colors.accentTeal)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentTopic.promptText,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Start
                        )
                    }
                }

                // Daily Alarm Schedule Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = colors.accentBrass)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.dailyAlarmTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Switch(
                            checked = alarmEnabled,
                            onCheckedChange = { alarmEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBrass)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStepper(
                            label = "Hour",
                            value = String.format("%02d", alarmHour),
                            onDec = { alarmHour = (alarmHour + 23) % 24 },
                            onInc = { alarmHour = (alarmHour + 1) % 24 }
                        )
                        Text(":", fontSize = 28.sp, color = colors.accentBrass, fontWeight = FontWeight.Bold)
                        TimeStepper(
                            label = "Min",
                            value = String.format("%02d", alarmMinute),
                            onDec = { alarmMinute = (alarmMinute + 55) % 60 },
                            onInc = { alarmMinute = (alarmMinute + 5) % 60 }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onSaveSchedule(alarmHour, alarmMinute, alarmEnabled, recordEnabled) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentTeal,
                            contentColor = colors.backgroundBottom
                        )
                    ) {
                        Text(
                            text = "${strings.saveAlarm} (${if (alarmEnabled) strings.alarmEnabled else strings.alarmDisabled})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDec) { Text("−", fontSize = 22.sp, color = colors.accentBrass) }
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            TextButton(onClick = onInc) { Text("+", fontSize = 22.sp, color = colors.accentBrass) }
        }
    }
}
