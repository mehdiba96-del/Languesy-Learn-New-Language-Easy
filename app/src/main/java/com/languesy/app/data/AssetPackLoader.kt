package com.languesy.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.languesy.app.data.entity.ChunkCardEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class WakeUpScript(
    val id: String,
    val packId: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val script: String
)

@Immutable
data class CoreWordEntry(
    val word: String,
    val lessonNumber: Int,
    val list: String,
    val domain: String,
    val level: String,
    val rank: Int,
    val sfi: Double,
    val sentenceId: String,
    val source: String,
    val example: String
)

@Immutable
data class WordGloss(
    val word: String,
    val meaning: String
)

/**
 * Offline asset loader parsing modular JSON LanguagePack assets with built-in org.json
 * (zero extra dependencies, fast compile time on GitHub Actions).
 *
 * v5.0 loads:
 * - packs/en_chunks_2000.json   (thematic starter lessons with real 2-line dialogues + word-by-word/literal FA + curated Tatoeba corpus)
 * - packs/en_fa_gloss.json      (offline English -> Persian core word gloss dictionary)
 * - packs/en_core_words.json    (prioritized target core words index)
 * - packs/en_wakeup_content.json (20 passive-listening wake-up scripts)
 */
object AssetPackLoader {
    private const val CHUNKS_ASSET = "packs/en_chunks_2000.json"
    private const val CORE_WORDS_ASSET = "packs/en_core_words.json"
    private const val WAKEUP_ASSET = "packs/en_wakeup_content.json"
    private const val EN_FA_GLOSS_ASSET = "packs/en_fa_gloss.json"

    private fun iconCategoryFor(category: String): String = when {
        category.contains("Coffee", ignoreCase = true) || category.contains("Food", ignoreCase = true) -> "social"
        category.contains("Airport", ignoreCase = true) || category.contains("Travel", ignoreCase = true) || category.contains("Directions", ignoreCase = true) -> "schedule"
        category.contains("Work", ignoreCase = true) || category.contains("Career", ignoreCase = true) -> "work"
        category.contains("Study", ignoreCase = true) || category.contains("Science", ignoreCase = true) || category.contains("Academic", ignoreCase = true) -> "memory"
        category.contains("Health", ignoreCase = true) -> "warning"
        category.contains("Feeling", ignoreCase = true) || category.contains("Reaction", ignoreCase = true) -> "feeling"
        category.contains("Tech", ignoreCase = true) || category.contains("Phone", ignoreCase = true) -> "drill"
        else -> "social"
    }

    fun parseWordByWord(json: String): List<WordGloss> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<WordGloss>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val w = obj.optString("w").trim()
                val m = obj.optString("m").trim()
                if (w.isNotEmpty() && m.isNotEmpty()) {
                    list.add(WordGloss(w, m))
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun loadEnFaGloss(context: Context): Map<String, String> = withContext(Dispatchers.IO) {
        try {
            val raw = context.assets.open(EN_FA_GLOSS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val obj = JSONObject(raw)
            val map = HashMap<String, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k.lowercase()] = obj.optString(k, "")
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun loadEnglishChunks2000(context: Context): List<ChunkCardEntity> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(CHUNKS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<ChunkCardEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val cat = obj.optString("category", "Everyday Chat")
            val lvl = obj.optString("level", "A1")
            val wbwArr = obj.optJSONArray("wordByWord")
            val wbwJson = wbwArr?.toString() ?: obj.optString("wordByWordJson", "")
            result.add(
                ChunkCardEntity(
                    id = obj.getString("id"),
                    packId = obj.optString("packId", "pack-en-core"),
                    lessonNumber = obj.optInt("lessonNumber", 1),
                    lessonTitle = obj.optString("lessonTitle", "Lesson"),
                    category = cat,
                    level = lvl,
                    phrase = obj.getString("phrase"),
                    contextSituation = obj.optString("contextSituation", ""),
                    stressPattern = obj.optString("stressPattern", ""),
                    consonantClusterTip = "",
                    exampleDialogue = obj.optString("exampleDialogue", ""),
                    wordByWordJson = wbwJson,
                    literalTranslation = obj.optString("literalTranslation", ""),
                    sourceRef = obj.optString("source", ""),
                    iconCategory = iconCategoryFor(cat),
                    difficulty = when (lvl) {
                        "A1" -> 1
                        "A2" -> 1
                        "B1" -> 2
                        "B2" -> 2
                        else -> 3
                    }
                )
            )
        }
        result
    }

    suspend fun loadCoreWords(context: Context): List<CoreWordEntry> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(CORE_WORDS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<CoreWordEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                CoreWordEntry(
                    word = obj.getString("word"),
                    lessonNumber = obj.optInt("lessonNumber", 1),
                    list = obj.optString("list", "NGSL"),
                    domain = obj.optString("domain", "General"),
                    level = obj.optString("level", "B1"),
                    rank = obj.optInt("rank", 0),
                    sfi = obj.optDouble("sfi", 0.0),
                    sentenceId = obj.optString("sentenceId", ""),
                    source = obj.optString("source", ""),
                    example = obj.optString("example", "")
                )
            )
        }
        result
    }

    suspend fun loadWakeUpScripts(context: Context): List<WakeUpScript> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(WAKEUP_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<WakeUpScript>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                WakeUpScript(
                    id = obj.getString("id"),
                    packId = obj.optString("packId", "pack-en-core"),
                    title = obj.getString("title"),
                    category = obj.optString("category", "Reflection"),
                    durationMinutes = obj.optInt("durationMinutes", 1),
                    script = obj.getString("script")
                )
            )
        }
        result
    }
}
