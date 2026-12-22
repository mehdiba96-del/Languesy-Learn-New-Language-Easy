package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "transcript_correction_lines",
    indices = [Index(value = ["entryId"])]
)
data class TranscriptCorrectionLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entryId: Long,
    val lineIndex: Int,
    val originalLine: String,
    val correctedLine: String = "",
    val errorTag: String = "Grammar",
    val note: String = "",
    val loggedToMistakes: Boolean = false
)
