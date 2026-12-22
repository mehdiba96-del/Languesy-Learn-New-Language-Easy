package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "chunk_cards",
    indices = [Index(value = ["packId"])]
)
data class ChunkCardEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val phrase: String,
    val contextSituation: String,
    val stressPattern: String,
    val consonantClusterTip: String,
    val exampleDialogue: String,
    val iconCategory: String,
    val difficulty: Int = 2,
    val isDifficult: Boolean = false,
    val completedAt: Long? = null
)
