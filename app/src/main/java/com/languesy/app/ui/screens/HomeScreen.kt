package com.languesy.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.IconBadge
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors

@Immutable
private data class QuickTileItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val badge: String? = null,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    dueCount: Int,
    startedLessonsCount: Int,
    difficultCount: Int,
    completedCount: Int,
    learnMinutes: Int,
    practiceMinutes: Int,
    applyMinutes: Int,
    onOpenMorningTimer: () -> Unit,
    onOpenSpeakingDrill: () -> Unit,
    onOpenLessons: () -> Unit,
    onOpenContentImport: () -> Unit,
    onOpenTranscript: () -> Unit,
    onOpenReviewDue: () -> Unit,
    onOpenDifficult: () -> Unit,
    onOpenSpeedReview: () -> Unit,
    onOpenShadowing: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val totalMinutes = (learnMinutes + practiceMinutes + applyMinutes).coerceAtMost(35)
    val progress = totalMinutes / 35f

    val tiles = listOf(
        QuickTileItem(
            id = "morning_timer",
            title = strings.morningTimer,
            subtitle = strings.morningTimerSub,
            icon = Icons.Rounded.Alarm,
            tint = colors.accentBrass,
            onClick = onOpenMorningTimer
        ),
        QuickTileItem(
            id = "speaking_drill",
            title = strings.speakingDrill,
            subtitle = strings.speakingDrillSub,
            icon = Icons.Rounded.Mic,
            tint = colors.accentTeal,
            onClick = onOpenSpeakingDrill
        ),
        QuickTileItem(
            id = "lessons",
            title = strings.lessonsTitle,
            subtitle = strings.lessonsSub,
            icon = Icons.Rounded.MenuBook,
            tint = colors.accentBrass,
            badge = "$startedLessonsCount/200",
            onClick = onOpenLessons
        ),
        QuickTileItem(
            id = "content_import",
            title = strings.contentImport,
            subtitle = strings.contentImportSub,
            icon = Icons.Rounded.Description,
            tint = colors.accentTeal,
            onClick = onOpenContentImport
        ),
        QuickTileItem(
            id = "transcript",
            title = strings.transcriptTitle,
            subtitle = strings.transcriptSub,
            icon = Icons.Rounded.EditNote,
            tint = colors.ratingHard,
            onClick = onOpenTranscript
        ),
        QuickTileItem(
            id = "fsrs_review",
            title = strings.fsrsReview,
            subtitle = strings.fsrsReviewSub,
            icon = Icons.Rounded.Psychology,
            tint = colors.accentTeal,
            badge = if (dueCount > 0) "$dueCount ${strings.dueLabel}" else null,
            onClick = onOpenReviewDue
        ),
        QuickTileItem(
            id = "difficult",
            title = strings.difficultChunks,
            subtitle = strings.difficultChunksSub,
            icon = Icons.Rounded.Star,
            tint = colors.ratingHard,
            badge = if (difficultCount > 0) "$difficultCount" else null,
            onClick = onOpenDifficult
        ),
        QuickTileItem(
            id = "speed",
            title = strings.speedReview,
            subtitle = strings.speedReviewSub,
            icon = Icons.Rounded.Bolt,
            tint = colors.accentBrass,
            onClick = onOpenSpeedReview
        ),
        QuickTileItem(
            id = "shadowing",
            title = strings.shadowingTitle,
            subtitle = strings.shadowingSub,
            icon = Icons.Rounded.Headphones,
            tint = colors.accentTeal,
            onClick = onOpenShadowing
        ),
        QuickTileItem(
            id = "playlist",
            title = strings.completedPlaylist,
            subtitle = strings.completedPlaylistSub,
            icon = Icons.Rounded.PlaylistPlay,
            tint = colors.ratingEasy,
            badge = if (completedCount > 0) "$completedCount" else null,
            onClick = onOpenPlaylist
        )
    )

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.appName,
                subtitle = strings.tagline,
                trailing = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settings,
                            tint = colors.textPrimary
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "daily_ring", contentType = "hero") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        borderColor = colors.accentBrass.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(86.dp)) {
                                    drawArc(
                                        color = colors.glassBorder,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = colors.accentBrass,
                                        startAngle = -90f,
                                        sweepAngle = 360f * progress,
                                        useCenter = false,
                                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$totalMinutes/35",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = strings.dailyLoopMinutesSuffix,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.dailyLoopTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                LoopStepRow(strings.stepLearn, "$learnMinutes/10", strings.stepLearnDesc, colors.accentBrass)
                                LoopStepRow(strings.stepPractice, "$practiceMinutes/15", strings.stepPracticeDesc, colors.accentTeal)
                                LoopStepRow(strings.stepApply, "$applyMinutes/10", strings.stepApplyDesc, colors.ratingEasy)
                            }
                        }
                    }
                }

                item(key = "section_modes", contentType = "header") {
                    Text(
                        text = strings.quickActions,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary
                    )
                }

                items(
                    items = tiles,
                    key = { it.id },
                    contentType = { "tile" }
                ) { tile ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = tile.onClick
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge(icon = tile.icon, tint = tile.tint, size = 44.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            if (tile.badge != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tile.tint.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = tile.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tile.tint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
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

@Composable
private fun LoopStepRow(
    title: String,
    ratio: String,
    desc: String,
    color: Color
) {
    val colors = LocalLanguesyColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
        }
        Text(
            text = ratio,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}
