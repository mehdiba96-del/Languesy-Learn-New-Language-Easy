package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.TimerScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerScheduleDao {
    @Query("SELECT * FROM timer_schedules WHERE id = 1 LIMIT 1")
    fun observeMain(): Flow<TimerScheduleEntity?>

    @Query("SELECT * FROM timer_schedules WHERE id = 1 LIMIT 1")
    suspend fun getMain(): TimerScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: TimerScheduleEntity)
}
