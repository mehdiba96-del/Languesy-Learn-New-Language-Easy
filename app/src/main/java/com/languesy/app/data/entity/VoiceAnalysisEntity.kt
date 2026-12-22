package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "voice_analyses")
data class VoiceAnalysisEntity(
    @PrimaryKey val voiceNoteId: Long,
    val totalMs: Long,
    val speechMs: Long,
    val pauseMs: Long,
    val pauseCount: Int,
    val longPauseCount: Int,
    val avgBurstMs: Long,
    val segmentsJson: String, // JSON array of {"s":0|1,"d":durationMs}
    val analyzedAt: Long = System.currentTimeMillis()
)
