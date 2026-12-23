package com.languesy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.data.AppLanguage
import com.languesy.app.data.AssetPackLoader
import com.languesy.app.data.WordGloss
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.FsrsStateEntity
import com.languesy.app.domain.fsrs.FsrsRating
import com.languesy.app.domain.fsrs.FsrsScheduler
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.IconBadge
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay

enum class ReviewMode {
    DUE,
    DIFFICULT,
    SPEED
}

private fun iconForCategory(category: String): ImageVector = when (category) {
    "schedule" -> Icons.Rounded.Schedule
    "work" -> Icons.Rounded.WorkOutline
    "memory" -> Icons.Rounded.Psychology
    "social" -> Icons.Rounded.ChatBubbleOutline
    "warning" -> Icons.Rounded.WarningAmber
    "feeling" -> Icons.Rounded.FavoriteBorder
    "drill" -> Icons.Rounded.GraphicEq
    else -> Icons.Rounded.AutoAwesome
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
    mode: ReviewMode,
    cards: List<ChunkCardEntity>,
    fsrsStates: Map<String, FsrsStateEntity>,
    glossMap: Map<String, String>,
    uiLanguage: AppLanguage,
    l1Language: String,
    audioManager: LanguesyAudioManager,
    onRequestMicPermission: () -> Boolean,
    onToggleDifficult: (cardId: String, newValue: Boolean) -> Unit,
    onSaveCardVoiceNote: (cardId: String, filePath: String, durationMs: Long) -> Unit,
    onRateCard: (card: ChunkCardEntity, state: FsrsStateEntity, rating: FsrsRating) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val isRecording by audioManager.isRecording.collectAsState()

    var currentIndex by remember(mode, cards.size) { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var lastVoicePath by remember { mutableStateOf<String?>(null) }
    var speedSeconds by remember { mutableIntStateOf(12) }

    val card = cards.getOrNull(currentIndex)
    val state = remember(card?.id, fsrsStates) {
        if (card != null) {
            fsrsStates[card.id] ?: FsrsStateEntity(cardId = card.id)
        } else null
    }
    val intervals = remember(state) {
        if (state != null) FsrsScheduler.previewIntervals(state, System.currentTimeMillis()) else emptyMap()
    }

    val showPersianGloss = uiLanguage == AppLanguage.PERSIAN ||
        l1Language.contains("Persian", ignoreCase = true) ||
        l1Language.contains("Farsi", ignoreCase = true) ||
        l1Language.contains("Kurdish", ignoreCase = true)

    // Resolve word-by-word breakdown: curated JSON first, then offline en_fa_gloss.json fallback
    val wordBreakdown: List<WordGloss> = remember(card?.id, glossMap, showPersianGloss) {
        if (card == null || !showPersianGloss) return@remember emptyList()
        val parsed = AssetPackLoader.parseWordByWord(card.wordByWordJson)
        if (parsed.isNotEmpty()) {
            parsed
        } else if (glossMap.isNotEmpty()) {
            val tokens = Regex("[A-Za-z]+(?:'[A-Za-z]+)?").findAll(card.phrase).map { it.value }.toList()
            tokens.mapNotNull { tok ->
                val meaning = glossMap[tok.lowercase()]
                if (!meaning.isNullOrBlank()) WordGloss(tok, meaning) else null
            }
        } else {
            emptyList()
        }
    }

    LaunchedEffect(card?.id, mode, revealed) {
        if (mode == ReviewMode.SPEED && card != null && !revealed) {
            speedSeconds = 12
            while (speedSeconds > 0 && !revealed) {
                delay(1000L)
                speedSeconds -= 1
            }
            if (speedSeconds == 0) {
                revealed = true
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopRecording()
            audioManager.stopSpeaking()
        }
    }

    val titleText = when (mode) {
        ReviewMode.DUE -> strings.fsrsReview
        ReviewMode.DIFFICULT -> strings.difficultChunks
        ReviewMode.SPEED -> strings.speedReview
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = titleText,
                subtitle = if (cards.isNotEmpty()) "${(currentIndex + 1).coerceAtMost(cards.size)} / ${cards.size}" else null,
                onBack = onBack,
                trailing = {
                    if (card != null) {
                        IconButton(onClick = { onToggleDifficult(card.id, !card.isDifficult) }) {
                            Icon(
                                imageVector = if (card.isDifficult) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Toggle difficult",
                                tint = if (card.isDifficult) colors.accentBrass else colors.textMuted
                            )
                        }
                    }
                }
            )

            if (card == null || state == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.noCardsDue,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentBrass,
                                    contentColor = colors.backgroundBottom
                                )
                            ) {
                                Text(strings.backHome, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                return@Column
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // FRONT: Clean theme/situation cue + visual icon + stress rhythm
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    borderColor = colors.accentBrass.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconBadge(
                            icon = iconForCategory(card.iconCategory),
                            tint = colors.accentTeal,
                            size = 44.dp
                        )
                        if (mode == ReviewMode.SPEED && !revealed) {
                            Text(
                                text = "${speedSeconds}s",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accentBrass,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = card.contextSituation.ifBlank { card.lessonTitle },
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${strings.stressRhythm}: ${card.stressPattern}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBrass
                    )
                }

                if (!revealed) {
                    Button(
                        onClick = { revealed = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBrass,
                            contentColor = colors.backgroundBottom
                        )
                    ) {
                        Text(strings.showAnswer, fontWeight = FontWeight.Bold)
                    }
                } else {
                    // CLEAN BACK: Phrase → Real 2-line Dialogue → Word-by-Word → Literal Translation → Audio
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = colors.accentTeal.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = card.phrase,
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.accentBrass,
                            fontWeight = FontWeight.Bold
                        )

                        // Show Example Dialogue ONLY when it is a real dialogue (never raw source metadata)
                        if (card.exampleDialogue.isNotBlank() && !card.exampleDialogue.startsWith("Source:")) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.exampleDialogue,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentTeal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.exampleDialogue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        }

                        // Word-by-Word Translation Chips (replaces phonetic tips & filler completely)
                        if (wordBreakdown.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = strings.wordByWordTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentBrass,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                wordBreakdown.forEach { entry ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.backgroundBottom.copy(alpha = 0.45f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = entry.word,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = " → ",
                                                fontSize = 12.sp,
                                                color = colors.accentBrass
                                            )
                                            Text(
                                                text = entry.meaning,
                                                fontSize = 13.sp,
                                                color = colors.accentTeal
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Literal Sentence Translation (word-order rendering so learner sees English structure)
                        if (showPersianGloss && card.literalTranslation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.literalTranslationTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentTeal,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentTeal.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = card.literalTranslation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Audio & Card-Back Recording Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { audioManager.speak(card.phrase) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentTeal)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.listenTts, color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isRecording) {
                                        val saved = audioManager.stopRecording()
                                        if (saved != null) {
                                            lastVoicePath = saved.first
                                            onSaveCardVoiceNote(card.id, saved.first, saved.second)
                                        }
                                    } else if (onRequestMicPermission()) {
                                        audioManager.startRecording("card_${card.id}")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isRecording) colors.ratingAgain else colors.accentBrass
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isRecording) strings.stopRecording else strings.recordVoice,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        if (lastVoicePath != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { lastVoicePath?.let { audioManager.playLocalFile(it) } },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.accentBrass)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.playMyVoice, color = colors.textPrimary)
                            }
                        }
                    }

                    // 4 FSRS 6.0 Rating Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ratingColors = mapOf(
                            FsrsRating.AGAIN to colors.ratingAgain,
                            FsrsRating.HARD to colors.ratingHard,
                            FsrsRating.GOOD to colors.ratingGood,
                            FsrsRating.EASY to colors.ratingEasy
                        )
                        FsrsRating.entries.forEach { rating ->
                            val btnColor = ratingColors[rating] ?: colors.accentTeal
                            Button(
                                onClick = {
                                    onRateCard(card, state, rating)
                                    revealed = false
                                    lastVoicePath = null
                                    if (currentIndex + 1 < cards.size) {
                                        currentIndex += 1
                                    } else {
                                        currentIndex = cards.size
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor.copy(alpha = 0.22f),
                                    contentColor = btnColor
                                )
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (uiLanguage == AppLanguage.PERSIAN) rating.labelFa else rating.labelEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = intervals[rating] ?: "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
