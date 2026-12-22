package com.languesy.app.data

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode(val id: String) {
    SMOKED_GLASS("smoked_glass"),
    CLASSIC_WARM("classic_warm");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: SMOKED_GLASS
    }
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    PERSIAN("fa", "فارسی", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var hasSeenIntro: Boolean
        get() = prefs.getBoolean(KEY_HAS_SEEN_INTRO, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_SEEN_INTRO, value).apply()

    var hasCompletedOnboarding: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var uiLanguage: AppLanguage
        get() = AppLanguage.fromCode(prefs.getString(KEY_UI_LANG, AppLanguage.ENGLISH.code))
        set(value) = prefs.edit().putString(KEY_UI_LANG, value.code).apply()

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromId(prefs.getString(KEY_THEME, AppThemeMode.SMOKED_GLASS.id))
        set(value) = prefs.edit().putString(KEY_THEME, value.id).apply()

    var l1Language: String
        get() = prefs.getString(KEY_L1, "Kurdish") ?: "Kurdish"
        set(value) = prefs.edit().putString(KEY_L1, value).apply()

    var l2Language: String
        get() = prefs.getString(KEY_L2, "Persian") ?: "Persian"
        set(value) = prefs.edit().putString(KEY_L2, value).apply()

    var activePackId: String
        get() = prefs.getString(KEY_ACTIVE_PACK, "pack-en-core") ?: "pack-en-core"
        set(value) = prefs.edit().putString(KEY_ACTIVE_PACK, value).apply()

    var morningRecordDefault: Boolean
        get() = prefs.getBoolean(KEY_MORNING_RECORD, false)
        set(value) = prefs.edit().putBoolean(KEY_MORNING_RECORD, value).apply()

    var dailyLearnMinutes: Int
        get() = prefs.getInt(KEY_LEARN_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_LEARN_MIN, value.coerceIn(0, 10)).apply()

    var dailyPracticeMinutes: Int
        get() = prefs.getInt(KEY_PRACTICE_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_PRACTICE_MIN, value.coerceIn(0, 15)).apply()

    var dailyApplyMinutes: Int
        get() = prefs.getInt(KEY_APPLY_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_APPLY_MIN, value.coerceIn(0, 10)).apply()

    var lastLoopDateKey: String
        get() = prefs.getString(KEY_LOOP_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LOOP_DATE, value).apply()

    /**
     * Only lessons started by the user feed into FSRS Due Review (defaults to Lesson 1 = 10 cards).
     */
    var startedLessons: Set<Int>
        get() {
            val raw = prefs.getStringSet(KEY_STARTED_LESSONS, null)
            if (raw.isNullOrEmpty()) return setOf(1)
            val parsed = raw.mapNotNull { it.toIntOrNull() }.toSet()
            return if (parsed.isEmpty()) setOf(1) else parsed
        }
        set(value) {
            val safe = if (value.isEmpty()) setOf(1) else value
            prefs.edit().putStringSet(KEY_STARTED_LESSONS, safe.map { it.toString() }.toSet()).apply()
        }

    fun markLessonStarted(lessonNumber: Int): Set<Int> {
        val updated = startedLessons + lessonNumber
        startedLessons = updated
        return updated
    }

    fun resetDailyLoopIfNewDay(todayKey: String) {
        if (lastLoopDateKey != todayKey) {
            prefs.edit()
                .putString(KEY_LOOP_DATE, todayKey)
                .putInt(KEY_LEARN_MIN, 0)
                .putInt(KEY_PRACTICE_MIN, 0)
                .putInt(KEY_APPLY_MIN, 0)
                .apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "languesy_prefs"
        private const val KEY_HAS_SEEN_INTRO = "has_seen_intro"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_UI_LANG = "ui_language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_L1 = "l1_language"
        private const val KEY_L2 = "l2_language"
        private const val KEY_ACTIVE_PACK = "active_pack_id"
        private const val KEY_MORNING_RECORD = "morning_record_default"
        private const val KEY_LEARN_MIN = "daily_learn_minutes"
        private const val KEY_PRACTICE_MIN = "daily_practice_minutes"
        private const val KEY_APPLY_MIN = "daily_apply_minutes"
        private const val KEY_LOOP_DATE = "last_loop_date_key"
        private const val KEY_STARTED_LESSONS = "started_lessons"
    }
}
