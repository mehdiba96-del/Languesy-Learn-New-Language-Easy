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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.languesy.app.data.WakeUpScript
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.IconBadge
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.components.WheelTimePicker
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact alternating passive-listening wake-up loop:
 * index 0 -> 1 min spoken English audio
 * index 1 -> 5 min spoken English audio
 * index 2 -> 10 min spoken English audio
 * index 3 -> 5 min ... (repeats 5 <-> 10 continuously until stopped)
 */
private fun wakeIntervalMinutes(index: Int): Int {
    return when {
        index <= 0 -> 1
        index % 2 == 1 -> 5
        else -> 10
    }
}

private fun pickScriptForMinutes(
    scripts: List<WakeUpScript>,
    minutes: Int,
    phaseIndex: Int
): WakeUpScript? {
    if (scripts.isEmpty()) return null
    val matching = scripts.filter { it.durationMinutes == minutes }
    val pool = if (matching.isNotEmpty()) matching else scripts
    return pool[phaseIndex % pool.size]
}

@Composable
fun MorningTimerScreen(
    wakeUpScripts: List<WakeUpScript>,
    schedule: TimerScheduleEntity,
    audioManager: LanguesyAudioManager,
    onSaveSchedule: (hour: Int, minute: Int, enabled: Boolean) -> Unit,
    onMinutesLogged: (minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val scope = rememberCoroutineScope()

    var isRunning by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secondsRemaining by remember { mutableIntStateOf(wakeIntervalMinutes(0) * 60) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }

    var alarmHour by remember(schedule.hour) { mutableIntStateOf(schedule.hour) }
    var alarmMinute by remember(schedule.minute) { mutableIntStateOf(schedule.minute) }
    var alarmEnabled by remember(schedule.enabled) { mutableStateOf(schedule.enabled) }

    val currentMinutes = wakeIntervalMinutes(phaseIndex)
    val totalPhaseSeconds = currentMinutes * 60
    val currentScript = remember(wakeUpScripts, currentMinutes, phaseIndex) {
        pickScriptForMinutes(wakeUpScripts, currentMinutes, phaseIndex)
    }

    val progress = if (totalPhaseSeconds > 0) {
        secondsRemaining.toFloat() / totalPhaseSeconds.toFloat()
    } else 0f

    val phaseLabel = when {
        !isRunning -> strings.phaseReady
        phaseIndex == 0 -> strings.phaseWarmup
        phaseIndex % 2 == 1 -> strings.phaseFocus
        else -> strings.phaseDeep
    }

    fun startPhaseAudio(idx: Int) {
        val mins = wakeIntervalMinutes(idx)
        val script = pickScriptForMinutes(wakeUpScripts, mins, idx)
        if (script != null) {
            audioManager.speakLongScript(script.script, rate = 0.91f)
        }
    }

    fun stopAndFinish() {
        val elapsedMin = if (sessionStartMs > 0L) {
            ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
        } else 0
        if (elapsedMin > 0) {
            onMinutesLogged(elapsedMin)
        }
        audioManager.stopSpeaking()
        isRunning = false
        isPaused = false
        phaseIndex = 0
        secondsRemaining = wakeIntervalMinutes(0) * 60
        sessionStartMs = 0L
    }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopSpeaking()
        }
    }

    LaunchedEffect(isRunning, isPaused, phaseIndex) {
        if (!isRunning || isPaused) return@LaunchedEffect
        while (isRunning && !isPaused && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining -= 1
        }
        if (isRunning && !isPaused && secondsRemaining <= 0) {
            audioManager.stopSpeaking()
            ChimeGenerator.playTransitionChime(isWakeUp = false)
            val nextIdx = phaseIndex + 1
            phaseIndex = nextIdx
            secondsRemaining = wakeIntervalMinutes(nextIdx) * 60
            startPhaseAudio(nextIdx)
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.morningTimer,
                subtitle = strings.passiveWakeSubtitle,
                onBack = {
                    if (isRunning) stopAndFinish()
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
                // Big passive-listening countdown ring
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
                            color = if (phaseIndex % 2 == 0) colors.accentBrass else colors.accentTeal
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
                                    text = if (isRunning) "Round #${phaseIndex + 1}" else "1m → 5m ↔ 10m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (currentScript != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconBadge(
                                    icon = Icons.Rounded.Headphones,
                                    tint = colors.accentTeal,
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.nowPlaying} • ${currentScript.category}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBrass
                                    )
                                    Text(
                                        text = currentScript.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!isRunning) {
                            Button(
                                onClick = {
                                    sessionStartMs = System.currentTimeMillis()
                                    phaseIndex = 0
                                    secondsRemaining = wakeIntervalMinutes(0) * 60
                                    isPaused = false
                                    isRunning = true
                                    scope.launch {
                                        ChimeGenerator.playTransitionChime(isWakeUp = true)
                                        startPhaseAudio(0)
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
                                    onClick = {
                                        if (isPaused) {
                                            isPaused = false
                                            startPhaseAudio(phaseIndex)
                                        } else {
                                            isPaused = true
                                            audioManager.stopSpeaking()
                                        }
                                    },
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
                                        audioManager.stopSpeaking()
                                        scope.launch {
                                            ChimeGenerator.playTransitionChime(isWakeUp = false)
                                            val nextIdx = phaseIndex + 1
                                            phaseIndex = nextIdx
                                            secondsRemaining = wakeIntervalMinutes(nextIdx) * 60
                                            startPhaseAudio(nextIdx)
                                        }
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
                                onClick = { stopAndFinish() },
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

                // Daily Wake-Up Alarm Schedule Card with Wheel Time Picker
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

                    Spacer(modifier = Modifier.height(14.dp))

                    WheelTimePicker(
                        hour = alarmHour,
                        minute = alarmMinute,
                        hourLabel = strings.hourLabel,
                        minuteLabel = strings.minuteLabel,
                        onHourChange = { alarmHour = it },
                        onMinuteChange = { alarmMinute = it }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveSchedule(alarmHour, alarmMinute, alarmEnabled) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentTeal,
                            contentColor = colors.backgroundBottom
                        )
                    ) {
                        Text(
                            text = "${strings.saveAlarm} (${if (alarmEnabled) String.format("%02d:%02d", alarmHour, alarmMinute) else strings.alarmDisabled})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
