package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "language_packs")
data class LanguagePackEntity(
    @PrimaryKey val packId: String,
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean,
    val isActive: Boolean,
    val isAvailable: Boolean,
    val version: String,
    val description: String
)
