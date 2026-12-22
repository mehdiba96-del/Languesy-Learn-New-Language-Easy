package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class VoiceNoteType {
    CARD_BACK,
    MORNING_TIMER,
    SPEAKING_DRILL
}

@Immutable
@Entity(
    tableName = "voice_notes",
    indices = [Index(value = ["cardId"]), Index(value = ["sessionId"])]
)
data class VoiceNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cardId: String? = null,
    val sessionId: String? = null,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long,
    val type: String = VoiceNoteType.CARD_BACK.name
)
