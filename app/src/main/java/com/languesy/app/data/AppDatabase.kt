package com.languesy.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.languesy.app.data.dao.ChunkCardDao
import com.languesy.app.data.dao.FsrsStateDao
import com.languesy.app.data.dao.LanguagePackDao
import com.languesy.app.data.dao.MistakeLogDao
import com.languesy.app.data.dao.SpeakingTopicDao
import com.languesy.app.data.dao.TimerScheduleDao
import com.languesy.app.data.dao.VoiceNoteDao
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.FsrsStateEntity
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.data.entity.MistakeLogEntity
import com.languesy.app.data.entity.SpeakingTopicEntity
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.data.entity.VoiceNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        LanguagePackEntity::class,
        ChunkCardEntity::class,
        FsrsStateEntity::class,
        VoiceNoteEntity::class,
        SpeakingTopicEntity::class,
        MistakeLogEntity::class,
        TimerScheduleEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun languagePackDao(): LanguagePackDao
    abstract fun chunkCardDao(): ChunkCardDao
    abstract fun fsrsStateDao(): FsrsStateDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun speakingTopicDao(): SpeakingTopicDao
    abstract fun mistakeLogDao(): MistakeLogDao
    abstract fun timerScheduleDao(): TimerScheduleDao

    /**
     * Seeds metadata + 2,000 English chunks from assets/packs/en_chunks_2000.json
     * inside a batched Room transaction on Dispatchers.IO.
     * Preserves any existing user recordings or FSRS progress.
     */
    suspend fun ensureSeeded(context: Context) = withContext(Dispatchers.IO) {
        if (languagePackDao().count() == 0) {
            languagePackDao().insertAll(SeedData.packs)
        }
        val activePack = "pack-en-core"
        if (chunkCardDao().countByPack(activePack) < 2000) {
            val cards = try {
                AssetPackLoader.loadEnglishChunks2000(context)
            } catch (_: Exception) {
                SeedData.englishChunks
            }
            val now = System.currentTimeMillis()
            val states = cards.map { card ->
                FsrsStateEntity(
                    cardId = card.id,
                    stability = 0.0,
                    difficulty = 5.0,
                    elapsedDays = 0,
                    scheduledDays = 0,
                    reps = 0,
                    lapses = 0,
                    state = 0,
                    dueTimestamp = now,
                    lastReview = null
                )
            }
            withTransaction {
                chunkCardDao().insertIgnore(cards)
                // Insert default FSRS states only where missing
                val existingIds = fsrsStateDao().getAllIds().toHashSet()
                val missingStates = states.filter { it.cardId !in existingIds }
                if (missingStates.isNotEmpty()) {
                    fsrsStateDao().insertAll(missingStates)
                }
            }
        }
        if (speakingTopicDao().countByPack(activePack) == 0) {
            speakingTopicDao().insertAll(SeedData.englishSpeakingTopics)
        }
        if (timerScheduleDao().getMain() == null) {
            timerScheduleDao().upsert(TimerScheduleEntity(id = 1, hour = 7, minute = 0, enabled = false))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN lessonNumber INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN lessonTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN category TEXT NOT NULL DEFAULT 'Everyday Conversation'")
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN level TEXT NOT NULL DEFAULT 'A1'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chunk_cards_packId_lessonNumber ON chunk_cards(packId, lessonNumber)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "languesy_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
