package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "mistake_logs",
    indices = [Index(value = ["packId"]), Index(value = ["cardId"])]
)
data class MistakeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packId: String,
    val cardId: String? = null,
    val note: String,
    val createdAt: Long
)
