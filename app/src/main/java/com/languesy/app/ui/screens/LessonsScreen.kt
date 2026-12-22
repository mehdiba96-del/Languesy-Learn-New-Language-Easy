package com.languesy.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.ui.components.AccentChip
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors

@Immutable
data class LessonSummary(
    val lessonNumber: Int,
    val title: String,
    val category: String,
    val level: String,
    val totalCards: Int,
    val reviewedCards: Int,
    val isStarted: Boolean
)

@Composable
fun LessonsScreen(
    allCards: List<ChunkCardEntity>,
    startedLessons: Set<Int>,
    onOpenLesson: (lessonNumber: Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current

    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedLevel by remember { mutableStateOf("ALL") }

    val summaries = remember(allCards, startedLessons) {
        allCards.groupBy { it.lessonNumber }
            .toSortedMap()
            .map { (num, cards) ->
                val first = cards.first()
                LessonSummary(
                    lessonNumber = num,
                    title = first.lessonTitle.ifBlank { "${strings.lessonLabel} $num" },
                    category = first.category,
                    level = first.level,
                    totalCards = cards.size,
                    reviewedCards = cards.count { it.completedAt != null },
                    isStarted = num in startedLessons
                )
            }
    }

    val categories = remember(summaries) {
        listOf("ALL") + summaries.map { it.category }.distinct()
    }
    val levels = listOf("ALL", "A1", "A2", "B1", "B2", "C1")

    val filtered = remember(summaries, selectedCategory, selectedLevel) {
        summaries.filter { s ->
            (selectedCategory == "ALL" || s.category == selectedCategory) &&
                (selectedLevel == "ALL" || s.level == selectedLevel)
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.lessonsTitle,
                subtitle = strings.lessonsSub,
                onBack = onBack
            )

            // Level filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(levels, key = { "lvl_$it" }) { lvl ->
                    AccentChip(
                        label = if (lvl == "ALL") strings.allLevels else lvl,
                        selected = selectedLevel == lvl,
                        accent = colors.accentTeal,
                        onClick = { selectedLevel = lvl }
                    )
                }
            }

            // Category filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { "cat_$it" }) { cat ->
                    AccentChip(
                        label = if (cat == "ALL") strings.allCategories else cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = filtered,
                    key = { it.lessonNumber },
                    contentType = { "lesson_row" }
                ) { lesson ->
                    val progress = if (lesson.totalCards > 0) {
                        lesson.reviewedCards.toFloat() / lesson.totalCards.toFloat()
                    } else 0f
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (lesson.isStarted) colors.accentBrass.copy(alpha = 0.45f) else colors.glassBorder,
                        onClick = { onOpenLesson(lesson.lessonNumber) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.lessonLabel} ${lesson.lessonNumber} • ${lesson.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentBrass,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accentTeal.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = strings.tenMinBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentTeal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (progress >= 1f) colors.ratingEasy else colors.accentBrass,
                            trackColor = colors.glassBorder
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${lesson.reviewedCards}/${lesson.totalCards} ${strings.reviewedLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}
