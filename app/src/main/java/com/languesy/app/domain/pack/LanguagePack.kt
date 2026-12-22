package com.languesy.app.domain.pack

import androidx.compose.runtime.Immutable

@Immutable
data class ContrastProfile(
    val l1Name: String,
    val antiTranslationTipEn: String,
    val antiTranslationTipFa: String,
    val rhythmTipEn: String,
    val rhythmTipFa: String,
    val clusterTipEn: String,
    val clusterTipFa: String
)

object LanguagePackCatalog {
    const val ENGLISH_PACK_ID = "pack-en-core"

    val supportedL1Options = listOf(
        "Kurdish",
        "Persian",
        "Arabic",
        "Turkish",
        "Spanish",
        "French",
        "German",
        "Other"
    )

    val optionalL2Options = listOf(
        "None",
        "Persian",
        "Kurdish",
        "Arabic",
        "Turkish",
        "Spanish",
        "French",
        "German"
    )

    fun getContrastProfile(l1: String, l2: String): ContrastProfile {
        val normalizedL1 = l1.lowercase()
        val hasBridge = l2.isNotBlank() && l2 != "None"
        return when {
            normalizedL1.contains("kurd") || normalizedL1.contains("persian") || normalizedL1.contains("farsi") -> ContrastProfile(
                l1Name = l1,
                antiTranslationTipEn = if (hasBridge) {
                    "Bypass the $l1 → $l2 → English chain. Picture the situation directly and trigger the full chunk."
                } else {
                    "Bypass $l1 → English word lookup. Anchor each phrase directly to its real-life scene."
                },
                antiTranslationTipFa = if (hasBridge) {
                    "زنجیره $l1 ← $l2 ← انگلیسی را قطع کنید. مستقیماً موقعیت را تصور کنید و کل چانک را بگویید."
                } else {
                    "ترجمه کلمه‌به‌کلمه از $l1 را متوقف کنید. عبارت را مستقیم به صحنه واقعی وصل کنید."
                },
                rhythmTipEn = "English is stress-timed: hit content words hard and compress small words like 'to', 'of', 'the'.",
                rhythmTipFa = "انگلیسی ریتم تکیه‌بنیان دارد: روی کلمات کلیدی ضربه بزنید و حروف ربط کوتاه را سریع و نرم رد کنید.",
                clusterTipEn = "Watch final clusters (-sks, -sts, -kt, -nd). Release them softly without adding an extra vowel.",
                clusterTipFa = "به خوشه‌های صامت پایانی (-sks, -sts, -kt, -nd) دقت کنید و بدون افزودن مصوت اضافه تلفظشان کنید."
            )
            normalizedL1.contains("arab") -> ContrastProfile(
                l1Name = l1,
                antiTranslationTipEn = "Map scenes straight to English chunks instead of translating internally from Arabic.",
                antiTranslationTipFa = "به‌جای ترجمه ذهنی از عربی، صحنه را مستقیم به چانک انگلیسی متصل کنید.",
                rhythmTipEn = "Reduce unstressed vowels to a neutral schwa /ə/ so phrases flow naturally.",
                rhythmTipFa = "مصوت‌های بی‌تکیه را به شوا /ə/ کوتاه کنید تا جملات روان شوند.",
                clusterTipEn = "Avoid inserting vowels inside clusters like 'str-', '-sks', or '-pts'.",
                clusterTipFa = "بین صامت‌های خوشه‌ای مانند str- و -sks مصوت اضافه قرار ندهید."
            )
            normalizedL1.contains("turk") -> ContrastProfile(
                l1Name = l1,
                antiTranslationTipEn = "Think in full English sentence starters instead of building SOV sentences word-by-word.",
                antiTranslationTipFa = "به‌جای ساخت جمله از انتها به ابتدا، با شروع‌کننده‌های آماده انگلیسی فکر کنید.",
                rhythmTipEn = "Practice linking consonant endings directly into the next word's vowel.",
                rhythmTipFa = "صامت پایانی هر کلمه را مستقیم به مصوت کلمه بعدی وصل کنید.",
                clusterTipEn = "Keep final 'w' and 'th' distinct, and avoid voicing final stops like '-d' vs '-t'.",
                clusterTipFa = "صدای w و th و تفاوت t/d در پایان کلمات را واضح نگه دارید."
            )
            else -> ContrastProfile(
                l1Name = l1,
                antiTranslationTipEn = "Anchor every chunk to a concrete situation cue rather than a native-language gloss.",
                antiTranslationTipFa = "هر چانک را به‌جای معادل بومی، به یک موقعیت واقعی گره بزنید.",
                rhythmTipEn = "Keep strong stress on key nouns/verbs and glide rapidly over function words.",
                rhythmTipFa = "تکیه را روی اسم‌ها و فعل‌های کلیدی بگذارید و کلمات کمکی را سریع رد کنید.",
                clusterTipEn = "Drill tricky consonant endings cleanly at natural speaking speed.",
                clusterTipFa = "پایان‌های صامت‌دار را با سرعت طبیعی مکالمه تمرین کنید."
            )
        }
    }
}
