package com.languesy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.alarm.ChimeGenerator
import com.languesy.app.data.entity.TranscriptCorrectionLineEntity
import com.languesy.app.data.entity.TranscriptEntryEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ERROR_TAGS = listOf("Grammar", "Word Choice", "Chunk", "Pronunciation", "Rhythm")

private val QUICK_PROMPTS = listOf(
    "Describe your morning routine from waking up until lunch.",
    "Explain a movie or show you enjoyed recently and why.",
    "Talk about a small problem you solved this week.",
    "Compare living in a quiet town versus a big city.",
    "Describe your ideal relaxing weekend from start to finish.",
    "Explain how to cook your favorite simple meal."
)

private data class SplitPreset(
    val label: String,
    val prepareSec: Int,
    val speakSec: Int,
    val reviewSec: Int
)

private val SPLIT_PRESETS = listOf(
    SplitPreset("1m / 3m / 2m", 60, 180, 120),
    SplitPreset("30s / 2m / 1m", 30, 120, 60)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranscriptCorrectionScreen(
    entries: List<TranscriptEntryEntity>,
    activeEntryLines: List<TranscriptCorrectionLineEntity>,
    selectedEntryId: Long?,
    audioManager: LanguesyAudioManager,
    onRequestMicPermission: () -> Boolean,
    onRecordingSaved: (filePath: String, durationMs: Long, sessionId: String) -> Unit,
    onSelectEntry: (Long) -> Unit,
    onCreateTranscript: (title: String, rawText: String) -> Unit,
    onUpdateLine: (TranscriptCorrectionLineEntity) -> Unit,
    onToggleLogMistake: (TranscriptCorrectionLineEntity) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val scope = rememberCoroutineScope()
    val isRecording by audioManager.isRecording.collectAsState()

    // Split / Exchange Timer state
    var presetIndex by remember { mutableIntStateOf(0) }
    val preset = SPLIT_PRESETS[presetIndex]
    var phase by remember { mutableIntStateOf(0) } // 0=Prepare, 1=Speak, 2=Review
    var timerRunning by remember { mutableStateOf(false) }
    var secondsLeft by remember(presetIndex) { mutableIntStateOf(preset.prepareSec) }
    var promptIndex by remember { mutableIntStateOf(0) }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }

    var showNewDialog by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftRaw by remember { mutableStateOf("") }
    var editingLine by remember { mutableStateOf<TranscriptCorrectionLineEntity?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopRecording()
        }
    }

    fun durationForPhase(p: Int): Int = when (p) {
        0 -> preset.prepareSec
        1 -> preset.speakSec
        else -> preset.reviewSec
    }

    val phaseLabel = when (phase) {
        0 -> strings.phasePrepare
        1 -> strings.phaseSpeak
        else -> strings.phaseReview
    }

    LaunchedEffect(timerRunning, phase, presetIndex) {
        if (!timerRunning) return@LaunchedEffect
        while (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (timerRunning && secondsLeft <= 0) {
            ChimeGenerator.playTransitionChime(isWakeUp = false)
            if (phase < 2) {
                val next = phase + 1
                phase = next
                secondsLeft = durationForPhase(next)
            } else {
                timerRunning = false
                phase = 0
                secondsLeft = durationForPhase(0)
            }
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.transcriptTitle,
                subtitle = strings.transcriptSub,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Split/Exchange Timer card with clear purpose, active prompt & direct voice recording
                item(key = "split_timer", contentType = "hero") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        borderColor = if (timerRunning || isRecording) colors.accentBrass.copy(alpha = 0.55f) else colors.glassBorder
                    ) {
                        Text(
                            text = strings.splitTimerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.splitTimerPurpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        // Active speaking prompt box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentTeal.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.activePromptLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentTeal,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = QUICK_PROMPTS[promptIndex],
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { promptIndex = (promptIndex + 1) % QUICK_PROMPTS.size }
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = strings.shuffleTopic,
                                        tint = colors.accentTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SPLIT_PRESETS.forEachIndexed { idx, p ->
                                AccentChip(
                                    label = p.label,
                                    selected = presetIndex == idx,
                                    onClick = {
                                        if (!timerRunning) {
                                            presetIndex = idx
                                            phase = 0
                                            secondsLeft = p.prepareSec
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = phaseLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (phase == 1) colors.accentTeal else colors.accentBrass,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format("%02d:%02d", secondsLeft / 60, secondsLeft % 60),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Direct 1-tap Audio Record / Stop inside Split Timer
                                OutlinedButton(
                                    onClick = {
                                        if (isRecording) {
                                            val saved = audioManager.stopRecording()
                                            if (saved != null) {
                                                lastSavedPath = saved.first
                                                onRecordingSaved(saved.first, saved.second, "split_${System.currentTimeMillis()}")
                                            }
                                        } else if (onRequestMicPermission()) {
                                            audioManager.startRecording("split_${System.currentTimeMillis()}")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = strings.recordAudio,
                                        tint = if (isRecording) colors.ratingAgain else colors.accentBrass
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (!timerRunning) {
                                            scope.launch { ChimeGenerator.playTransitionChime(isWakeUp = false) }
                                        }
                                        timerRunning = !timerRunning
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentBrass,
                                        contentColor = colors.backgroundBottom
                                    )
                                ) {
                                    Icon(
                                        if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        timerRunning = false
                                        if (isRecording) {
                                            val saved = audioManager.stopRecording()
                                            if (saved != null) {
                                                lastSavedPath = saved.first
                                                onRecordingSaved(saved.first, saved.second, "split_${System.currentTimeMillis()}")
                                            }
                                        }
                                        phase = 0
                                        secondsLeft = preset.prepareSec
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = colors.ratingAgain)
                                }
                            }
                        }

                        lastSavedPath?.let { path ->
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { audioManager.playLocalFile(path) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.accentTeal)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.playMyVoice, color = colors.textPrimary)
                            }
                        }
                    }
                }

                // New Transcript button + switcher
                item(key = "transcript_actions", contentType = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.correctionLinesHeader,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textSecondary
                        )
                        Button(
                            onClick = { showNewDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentTeal,
                                contentColor = colors.backgroundBottom
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.newTranscript, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (entries.isNotEmpty()) {
                    item(key = "entry_chips", contentType = "chips") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entries.take(6).forEach { entry ->
                                AccentChip(
                                    label = entry.title.take(18),
                                    selected = selectedEntryId == entry.id,
                                    accent = colors.accentBrass,
                                    onClick = { onSelectEntry(entry.id) }
                                )
                            }
                        }
                    }
                }

                if (activeEntryLines.isEmpty()) {
                    item(key = "empty_lines", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.transcriptEmptyHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(
                        items = activeEntryLines,
                        key = { it.id },
                        contentType = { "line_card" }
                    ) { line ->
                        val hasCorrection = line.correctedLine.isNotBlank() && line.correctedLine != line.originalLine
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { editingLine = line }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${line.lineIndex + 1} • ${line.errorTag}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentBrass
                                )
                                TextButton(onClick = { onToggleLogMistake(line) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = if (line.loggedToMistakes) colors.ratingAgain else colors.textMuted
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (line.loggedToMistakes) strings.loggedToMistakes else strings.logToMistakes,
                                        color = if (line.loggedToMistakes) colors.ratingAgain else colors.textSecondary
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (hasCorrection) colors.ratingAgain.copy(alpha = 0.16f)
                                        else colors.backgroundBottom.copy(alpha = 0.35f)
                                    )
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = line.originalLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }

                            if (hasCorrection) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accentTeal.copy(alpha = 0.18f))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = line.correctedLine,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.accentTeal,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (line.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = line.note,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }

                item(key = "spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text(strings.newTranscript) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftRaw,
                        onValueChange = { draftRaw = it },
                        label = { Text("Self-talk lines (one per line)") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftRaw.isNotBlank()) {
                            onCreateTranscript(
                                draftTitle.ifBlank { "Speaking Transcript" },
                                draftRaw.trim()
                            )
                            draftTitle = ""
                            draftRaw = ""
                            showNewDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Cancel") }
            }
        )
    }

    editingLine?.let { target ->
        var corrText by remember(target.id) { mutableStateOf(target.correctedLine.ifBlank { target.originalLine }) }
        var tag by remember(target.id) { mutableStateOf(target.errorTag) }
        var note by remember(target.id) { mutableStateOf(target.note) }

        AlertDialog(
            onDismissRequest = { editingLine = null },
            title = { Text("Edit Line #${target.lineIndex + 1}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.originalLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.ratingAgain
                    )
                    OutlinedTextField(
                        value = corrText,
                        onValueChange = { corrText = it },
                        label = { Text("Corrected version") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ERROR_TAGS.forEach { option ->
                            AccentChip(
                                label = option,
                                selected = tag == option,
                                onClick = { tag = option }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Short note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateLine(
                            target.copy(
                                correctedLine = corrText.trim(),
                                errorTag = tag,
                                note = note.trim()
                            )
                        )
                        editingLine = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingLine = null }) { Text("Cancel") }
            }
        )
    }
}
