package com.languesy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.IconBadge
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.delay

@Composable
fun ShadowingScreen(
    allCards: List<ChunkCardEntity>,
    completedCards: List<ChunkCardEntity>,
    startOnPlaylist: Boolean,
    audioManager: LanguesyAudioManager,
    onMinutesLogged: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current

    val activePlaylist = if (startOnPlaylist && completedCards.isNotEmpty()) completedCards else allCards
    var isPlaying by remember { mutableStateOf(false) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var pauseGapSeconds by remember { mutableIntStateOf(4) }
    var sessionStartMs by remember { mutableStateOf(0L) }

    val currentCard = activePlaylist.getOrNull(activeIndex % activePlaylist.size.coerceAtLeast(1))

    LaunchedEffect(isPlaying, activeIndex, pauseGapSeconds) {
        if (!isPlaying || activePlaylist.isEmpty()) return@LaunchedEffect
        val item = activePlaylist[activeIndex % activePlaylist.size]
        audioManager.speak(item.phrase, rate = 0.92f)
        // Wait for spoken phrase + timed silent response pause so user can shadow hands-free
        val estimatedSpeakMs = (item.phrase.length * 75L).coerceIn(1800L, 4500L)
        delay(estimatedSpeakMs)
        delay(pauseGapSeconds * 1000L)
        if (isPlaying) {
            activeIndex = (activeIndex + 1) % activePlaylist.size
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopSpeaking()
        }
    }

    fun stopSession() {
        if (sessionStartMs > 0L) {
            val mins = ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
            onMinutesLogged(mins)
        }
        audioManager.stopSpeaking()
        isPlaying = false
        sessionStartMs = 0L
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = if (startOnPlaylist) strings.completedPlaylist else strings.shadowingTitle,
                subtitle = strings.shadowingSub,
                onBack = {
                    if (isPlaying) stopSession()
                    onBack()
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "player_card", contentType = "hero") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        borderColor = if (isPlaying) colors.accentTeal else colors.glassBorder
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = Icons.Rounded.Headphones, tint = colors.accentTeal, size = 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentCard?.phrase ?: strings.noCardsDue,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentCard != null) {
                                    Text(
                                        text = currentCard.stressPattern,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentBrass
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${strings.pauseGapSeconds}: ${pauseGapSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 6, 8).forEach { gap ->
                                AccentChip(
                                    label = "${gap}s",
                                    selected = pauseGapSeconds == gap,
                                    accent = colors.accentTeal,
                                    onClick = { pauseGapSeconds = gap }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (isPlaying) {
                                    stopSession()
                                } else if (activePlaylist.isNotEmpty()) {
                                    sessionStartMs = System.currentTimeMillis()
                                    isPlaying = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) colors.ratingAgain else colors.accentTeal,
                                contentColor = colors.backgroundBottom
                            )
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPlaying) strings.stopShadowing else strings.startShadowing,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item(key = "playlist_header", contentType = "header") {
                    Text(
                        text = strings.completedPlaylist,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                }

                if (completedCards.isEmpty()) {
                    item(key = "empty_playlist", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.completedEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    items(
                        items = completedCards,
                        key = { it.id },
                        contentType = { "playlist_item" }
                    ) { item ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { audioManager.speak(item.phrase) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.phrase,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = item.contextSituation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted
                                    )
                                }
                                IconButton(onClick = { audioManager.speak(item.phrase) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = "Play",
                                        tint = colors.accentBrass
                                    )
                                }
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
}
