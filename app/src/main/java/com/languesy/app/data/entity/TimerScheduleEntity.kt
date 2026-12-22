package com.languesy.app.data.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "timer_schedules")
data class TimerScheduleEntity(
    @PrimaryKey val id: Int = 1,
    val hour: Int = 7,
    val minute: Int = 0,
    val enabled: Boolean = false,
    val daysMask: Int = 0b1111111, // Bitmask Sun..Sat
    val recordAudio: Boolean = false
)
