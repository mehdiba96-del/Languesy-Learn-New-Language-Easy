package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "chunk_cards",
    indices = [
        Index(value = ["packId"]),
        Index(value = ["packId", "lessonNumber"])
    ]
)
data class ChunkCardEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val lessonNumber: Int = 1,
    val lessonTitle: String = "",
    val category: String = "Everyday Conversation",
    val level: String = "A1",
    val phrase: String,
    val contextSituation: String,
    val stressPattern: String,
    val consonantClusterTip: String = "",
    val exampleDialogue: String,
    val wordByWordJson: String = "",
    val literalTranslation: String = "",
    val sourceRef: String = "",
    val iconCategory: String = "social",
    val difficulty: Int = 2,
    val isDifficult: Boolean = false,
    val completedAt: Long? = null
)
