package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "imported_texts",
    indices = [Index(value = ["packId"])]
)
data class ImportedTextEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packId: String,
    val title: String,
    val bodyText: String,
    val sourceNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
