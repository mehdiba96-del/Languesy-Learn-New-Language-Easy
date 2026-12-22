package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "transcript_entries",
    indices = [Index(value = ["packId"]), Index(value = ["voiceNoteId"])]
)
data class TranscriptEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packId: String,
    val title: String,
    val originalText: String,
    val voiceNoteId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
