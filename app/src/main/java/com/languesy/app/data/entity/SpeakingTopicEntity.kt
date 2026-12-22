package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "speaking_topics",
    indices = [Index(value = ["packId"])]
)
data class SpeakingTopicEntity(
    @PrimaryKey val id: String,
    val packId: String,
    val promptText: String,
    val level: String,
    val category: String
)
