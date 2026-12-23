package com.languesy.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.languesy.app.data.dao.ChunkCardDao
import com.languesy.app.data.dao.ContentImportDao
import com.languesy.app.data.dao.FsrsStateDao
import com.languesy.app.data.dao.LanguagePackDao
import com.languesy.app.data.dao.MistakeLogDao
import com.languesy.app.data.dao.SpeakingTopicDao
import com.languesy.app.data.dao.TimerScheduleDao
import com.languesy.app.data.dao.TranscriptDao
import com.languesy.app.data.dao.VoiceAnalysisDao
import com.languesy.app.data.dao.VoiceNoteDao
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.FsrsStateEntity
import com.languesy.app.data.entity.HighlightedChunkEntity
import com.languesy.app.data.entity.ImportedTextEntity
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.data.entity.MistakeLogEntity
import com.languesy.app.data.entity.SpeakingTopicEntity
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.data.entity.TranscriptCorrectionLineEntity
import com.languesy.app.data.entity.TranscriptEntryEntity
import com.languesy.app.data.entity.VoiceAnalysisEntity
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
        TimerScheduleEntity::class,
        ImportedTextEntity::class,
        HighlightedChunkEntity::class,
        TranscriptEntryEntity::class,
        TranscriptCorrectionLineEntity::class,
        VoiceAnalysisEntity::class
    ],
    version = 4,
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
    abstract fun contentImportDao(): ContentImportDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun voiceAnalysisDao(): VoiceAnalysisDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS imported_texts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        packId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        bodyText TEXT NOT NULL,
                        sourceNote TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_imported_texts_packId ON imported_texts(packId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS highlighted_chunks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        importedTextId INTEGER NOT NULL,
                        packId TEXT NOT NULL,
                        chunkText TEXT NOT NULL,
                        startIndex INTEGER NOT NULL,
                        endIndex INTEGER NOT NULL,
                        linkedCardId TEXT,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_highlighted_chunks_importedTextId ON highlighted_chunks(importedTextId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_highlighted_chunks_packId ON highlighted_chunks(packId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transcript_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        packId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        originalText TEXT NOT NULL,
                        voiceNoteId INTEGER,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transcript_entries_packId ON transcript_entries(packId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transcript_entries_voiceNoteId ON transcript_entries(voiceNoteId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transcript_correction_lines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        entryId INTEGER NOT NULL,
                        lineIndex INTEGER NOT NULL,
                        originalLine TEXT NOT NULL,
                        correctedLine TEXT NOT NULL,
                        errorTag TEXT NOT NULL,
                        note TEXT NOT NULL,
                        loggedToMistakes INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transcript_correction_lines_entryId ON transcript_correction_lines(entryId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS voice_analyses (
                        voiceNoteId INTEGER PRIMARY KEY NOT NULL,
                        totalMs INTEGER NOT NULL,
                        speechMs INTEGER NOT NULL,
                        pauseMs INTEGER NOT NULL,
                        pauseCount INTEGER NOT NULL,
                        longPauseCount INTEGER NOT NULL,
                        avgBurstMs INTEGER NOT NULL,
                        segmentsJson TEXT NOT NULL,
                        analyzedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN wordByWordJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN literalTranslation TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE chunk_cards ADD COLUMN sourceRef TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "languesy_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
