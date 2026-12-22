package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "highlighted_chunks",
    indices = [Index(value = ["importedTextId"]), Index(value = ["packId"])]
)
data class HighlightedChunkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val importedTextId: Long,
    val packId: String,
    val chunkText: String,
    val startIndex: Int,
    val endIndex: Int,
    val linkedCardId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
