package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "fsrs_states")
data class FsrsStateEntity(
    @PrimaryKey val cardId: String,
    val stability: Double = 0.0,
    val difficulty: Double = 5.0,
    val elapsedDays: Int = 0,
    val scheduledDays: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val state: Int = 0, // 0=New, 1=Learning, 2=Review, 3=Relearning
    val dueTimestamp: Long = 0L,
    val lastReview: Long? = null
)
