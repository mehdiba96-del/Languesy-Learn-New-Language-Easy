package com.languesy.app.data

import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.data.entity.SpeakingTopicEntity

object SeedData {

    val packs = listOf(
        LanguagePackEntity(
            packId = "pack-en-core",
            code = "en",
            displayName = "English",
            nativeName = "English (Core Pack #1)",
            isRtl = false,
            isActive = true,
            isAvailable = true,
            version = "1.0.0",
            description = "25 everyday spoken chunks + 15 morning speaking topics focused on stress-timed rhythm and final consonant clusters."
        ),
        LanguagePackEntity(
            packId = "pack-de-stub",
            code = "de",
            displayName = "German",
            nativeName = "Deutsch",
            isRtl = false,
            isActive = false,
            isAvailable = false,
            version = "0.1.0",
            description = "Planned expandable pack — plug-in ready architecture."
        ),
        LanguagePackEntity(
            packId = "pack-es-stub",
            code = "es",
            displayName = "Spanish",
            nativeName = "Español",
            isRtl = false,
            isActive = false,
            isAvailable = false,
            version = "0.1.0",
            description = "Planned expandable pack — plug-in ready architecture."
        ),
        LanguagePackEntity(
            packId = "pack-fr-stub",
            code = "fr",
            displayName = "French",
            nativeName = "Français",
            isRtl = false,
            isActive = false,
            isAvailable = false,
            version = "0.1.0",
            description = "Planned expandable pack — plug-in ready architecture."
        ),
        LanguagePackEntity(
            packId = "pack-tr-stub",
            code = "tr",
            displayName = "Turkish",
            nativeName = "Türkçe",
            isRtl = false,
            isActive = false,
            isAvailable = false,
            version = "0.1.0",
            description = "Planned expandable pack — plug-in ready architecture."
        )
    )

    val englishChunks = listOf(
        ChunkCardEntity(
            id = "en_01",
            packId = "pack-en-core",
            phrase = "I'm running a bit behind",
            contextSituation = "You texted a friend you'd arrive at 6:00, and traffic just slowed down.",
            stressPattern = "i'm RUN-ning a bit be-HIND",
            consonantClusterTip = "Link 'running a' smoothly; keep the final /d/ in 'behind' light without adding a vowel.",
            exampleDialogue = "A: Are you close?\nB: Sorry, I'm running a bit behind—give me ten minutes.",
            iconCategory = "schedule",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_02",
            packId = "pack-en-core",
            phrase = "Let me get back to you on that",
            contextSituation = "Someone asks a question during a meeting and you need to check a detail first.",
            stressPattern = "LET me get BACK to you on THAT",
            consonantClusterTip = "Compress 'let me' into 'lem-me' naturally; release the /t/ in 'that' crisply.",
            exampleDialogue = "A: Can we move the deadline to Friday?\nB: Let me get back to you on that by noon.",
            iconCategory = "work",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_03",
            packId = "pack-en-core",
            phrase = "That rings a bell",
            contextSituation = "A name or place sounds familiar, though you can't recall every detail yet.",
            stressPattern = "that RINGS a BELL",
            consonantClusterTip = "Hold the /ŋz/ cluster in 'rings' cleanly into the soft 'a'.",
            exampleDialogue = "A: Do you remember Maya from the workshop?\nB: Oh yeah, that rings a bell.",
            iconCategory = "memory",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_04",
            packId = "pack-en-core",
            phrase = "I'll take it from here",
            contextSituation = "A coworker has finished the hard setup and you're stepping in to wrap it up.",
            stressPattern = "i'll TAKE it from HERE",
            consonantClusterTip = "Keep dark /l/ short in 'I'll' and glide 'take it' together as 'tai-kit'.",
            exampleDialogue = "A: The files are all uploaded.\nB: Awesome, I'll take it from here.",
            iconCategory = "work",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_05",
            packId = "pack-en-core",
            phrase = "It slipped my mind",
            contextSituation = "You genuinely forgot to bring the book you promised to lend someone.",
            stressPattern = "it SLIPPED my MIND",
            consonantClusterTip = "Drill the '-pt' cluster in 'slipped' (/slɪpt/) without inserting a vowel before /t/.",
            exampleDialogue = "A: Did you send that link?\nB: Ah, it completely slipped my mind!",
            iconCategory = "memory",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_06",
            packId = "pack-en-core",
            phrase = "I'm down for whatever",
            contextSituation = "Friends are debating where to eat and you're genuinely flexible.",
            stressPattern = "i'm DOWN for what-EV-er",
            consonantClusterTip = "Flap the 't' in 'whatever' softly and reduce 'for' to /fər/.",
            exampleDialogue = "A: Thai or pizza tonight?\nB: I'm down for whatever.",
            iconCategory = "social",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_07",
            packId = "pack-en-core",
            phrase = "Just a heads-up",
            contextSituation = "You're warning someone politely before a small schedule change happens.",
            stressPattern = "JUST a HEADS-up",
            consonantClusterTip = "Link the '-dz' cluster in 'heads' straight into 'up' as 'head-zup'.",
            exampleDialogue = "A: Just a heads-up, the elevator's out of service today.\nB: Good to know, thanks!",
            iconCategory = "warning",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_08",
            packId = "pack-en-core",
            phrase = "It's worth a shot",
            contextSituation = "You're not sure a plan will work, yet trying costs very little.",
            stressPattern = "it's WORTH a SHOT",
            consonantClusterTip = "Keep the voiceless /θ/ in 'worth' clean right into the unstressed 'a'.",
            exampleDialogue = "A: Should we ask if they have a window seat?\nB: Sure, it's worth a shot.",
            iconCategory = "mindset",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_09",
            packId = "pack-en-core",
            phrase = "Let's call it a day",
            contextSituation = "You and your team have worked hard for hours and it's time to stop.",
            stressPattern = "let's CALL it a DAY",
            consonantClusterTip = "Pronounce the '-ts' cluster in 'let's' crisply with no extra syllable.",
            exampleDialogue = "A: My eyes are tired.\nB: Yeah, let's call it a day and finish tomorrow.",
            iconCategory = "work",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_10",
            packId = "pack-en-core",
            phrase = "I didn't quite catch that",
            contextSituation = "Someone spoke fast in a noisy cafe and you want them to repeat it politely.",
            stressPattern = "i didn't QUITE catch THAT",
            consonantClusterTip = "Keep 'catch' short and sharp before the stressed 'that'.",
            exampleDialogue = "A: The gate changed to B14.\nB: Sorry, I didn't quite catch that—B14?",
            iconCategory = "social",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_11",
            packId = "pack-en-core",
            phrase = "Out of curiosity",
            contextSituation = "You want to ask a friendly follow-up question without sounding intrusive.",
            stressPattern = "out of cu-ri-OS-i-ty",
            consonantClusterTip = "Soften 'out of' to 'ou-tuv' so the rhythm lands cleanly on OS.",
            exampleDialogue = "A: Out of curiosity, how did you learn to bake sourdough?\nB: Lots of trial and error!",
            iconCategory = "social",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_12",
            packId = "pack-en-core",
            phrase = "Fair enough",
            contextSituation = "Someone gives a reasonable argument and you accept their point smoothly.",
            stressPattern = "FAIR e-NOUGH",
            consonantClusterTip = "Finish 'enough' with a firm /f/ sound—no trailing vowel.",
            exampleDialogue = "A: I'd rather leave early to beat the rush.\nB: Fair enough, let's pack up.",
            iconCategory = "mindset",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_13",
            packId = "pack-en-core",
            phrase = "That makes total sense",
            contextSituation = "An explanation finally clicks and clarifies something that seemed confusing.",
            stressPattern = "that MAKES TO-tal SENSE",
            consonantClusterTip = "Keep '-ks' in 'makes' and '-ns' in 'sense' crisp and distinct.",
            exampleDialogue = "A: We cached the results so the screen loads instantly.\nB: Oh, that makes total sense.",
            iconCategory = "mindset",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_14",
            packId = "pack-en-core",
            phrase = "I'll keep you posted",
            contextSituation = "You promise to share updates as soon as you hear back about something.",
            stressPattern = "i'll KEEP you POST-ed",
            consonantClusterTip = "Release the /st/ cluster in 'posted' cleanly: /ˈpoʊstɪd/.",
            exampleDialogue = "A: Let me know when the package arrives.\nB: Will do, I'll keep you posted.",
            iconCategory = "schedule",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_15",
            packId = "pack-en-core",
            phrase = "It's been a long day",
            contextSituation = "You finally sit down on the couch after back-to-back tasks.",
            stressPattern = "it's BEEN a LONG day",
            consonantClusterTip = "Shorten 'been' to /bɪn/ and glide directly into 'a'.",
            exampleDialogue = "A: Want to go out for dessert?\nB: Honestly, it's been a long day—maybe tomorrow.",
            iconCategory = "feeling",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_16",
            packId = "pack-en-core",
            phrase = "She asks for too much",
            contextSituation = "A client keeps adding extra requests outside the original plan.",
            stressPattern = "she ASKS for too MUCH",
            consonantClusterTip = "Classic '-sks' final cluster drill: /æsks/. Say 'ask' then add a quick /s/.",
            exampleDialogue = "A: Another revision?\nB: Yeah, sometimes she asks for too much at the last minute.",
            iconCategory = "drill",
            difficulty = 3
        ),
        ChunkCardEntity(
            id = "en_17",
            packId = "pack-en-core",
            phrase = "It lasts just a few minutes",
            contextSituation = "Reassuring someone that a quick procedure or update won't take long.",
            stressPattern = "it LASTS just a FEW MIN-utes",
            consonantClusterTip = "Double cluster drill: '-sts' in 'lasts' (/læsts/) and '-ts' in 'minutes'.",
            exampleDialogue = "A: How long is the warm-up?\nB: It lasts just a few minutes.",
            iconCategory = "drill",
            difficulty = 3
        ),
        ChunkCardEntity(
            id = "en_18",
            packId = "pack-en-core",
            phrase = "I'm on the same page",
            contextSituation = "Confirming you and a teammate share the exact same understanding.",
            stressPattern = "i'm on the SAME PAGE",
            consonantClusterTip = "Reduce 'on the' quickly so 'same page' carries the musical beat.",
            exampleDialogue = "A: So we ship MVP first, then polish.\nB: Yep, I'm on the same page.",
            iconCategory = "work",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_19",
            packId = "pack-en-core",
            phrase = "Let's play it by ear",
            contextSituation = "Weather is uncertain, so you decide not to lock a rigid plan yet.",
            stressPattern = "let's PLAY it by EAR",
            consonantClusterTip = "Link 'play it' smoothly into 'by ear' without breaking airflow.",
            exampleDialogue = "A: Hike or museum this Saturday?\nB: Let's check the rain and play it by ear.",
            iconCategory = "schedule",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_20",
            packId = "pack-en-core",
            phrase = "Take your time",
            contextSituation = "Someone is rushing to explain or find their wallet at the counter.",
            stressPattern = "TAKE your TIME",
            consonantClusterTip = "Reduce 'your' to /jər/ so the beat bounces cleanly between TAKE and TIME.",
            exampleDialogue = "A: Sorry, my card is buried in my bag.\nB: No rush—take your time.",
            iconCategory = "social",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_21",
            packId = "pack-en-core",
            phrase = "That came out of nowhere",
            contextSituation = "Something surprising happened without any hint or warning.",
            stressPattern = "that CAME out of NO-where",
            consonantClusterTip = "Keep 'came out' connected as 'cai-mout' and punch 'NO-where'.",
            exampleDialogue = "A: Did you hear they moved offices?\nB: Seriously? That came out of nowhere.",
            iconCategory = "feeling",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_22",
            packId = "pack-en-core",
            phrase = "I'm glad you brought that up",
            contextSituation = "Someone raises an important point nobody else had noticed yet.",
            stressPattern = "i'm GLAD you BROUGHT that UP",
            consonantClusterTip = "Stop the /t/ softly in 'brought' before moving right into 'that'.",
            exampleDialogue = "A: What about offline mode?\nB: I'm glad you brought that up—it's top priority.",
            iconCategory = "work",
            difficulty = 2
        ),
        ChunkCardEntity(
            id = "en_23",
            packId = "pack-en-core",
            phrase = "It slipped through the cracks",
            contextSituation = "A small task went unnoticed in a busy week.",
            stressPattern = "it SLIPPED through the CRACKS",
            consonantClusterTip = "Practice '-pt' in 'slipped' and '-ks' in 'cracks' back-to-back.",
            exampleDialogue = "A: Did we renew the domain?\nB: Looks like it slipped through the cracks—doing it now.",
            iconCategory = "drill",
            difficulty = 3
        ),
        ChunkCardEntity(
            id = "en_24",
            packId = "pack-en-core",
            phrase = "Don't sweat it",
            contextSituation = "A friend apologizes over a tiny mistake that doesn't matter at all.",
            stressPattern = "don't SWEAT it",
            consonantClusterTip = "Drop the final /t/ in 'don't' into a soft stop before 'sweat'.",
            exampleDialogue = "A: I accidentally grabbed your pen!\nB: Honestly, don't sweat it.",
            iconCategory = "social",
            difficulty = 1
        ),
        ChunkCardEntity(
            id = "en_25",
            packId = "pack-en-core",
            phrase = "I'll figure something out",
            contextSituation = "A plan falls apart, and you stay calm while finding an alternative.",
            stressPattern = "i'll FIG-ure SOME-thing OUT",
            consonantClusterTip = "Keep 'figure' two crisp syllables and finish 'out' with a clean /t/.",
            exampleDialogue = "A: The early train is sold out.\nB: No worries, I'll figure something out.",
            iconCategory = "mindset",
            difficulty = 2
        )
    )

    val englishSpeakingTopics = listOf(
        SpeakingTopicEntity("top_01", "pack-en-core", "Describe the first thirty minutes of your ideal calm morning.", "A2-B1", "Daily Life"),
        SpeakingTopicEntity("top_02", "pack-en-core", "Walk through a small problem you solved recently and what helped you stay patient.", "B1-B2", "Problem Solving"),
        SpeakingTopicEntity("top_03", "pack-en-core", "Explain a favorite meal as if teaching a close friend who has never cooked it.", "A2-B2", "Food & Culture"),
        SpeakingTopicEntity("top_04", "pack-en-core", "What habit gave you the biggest energy boost over the past year?", "B1", "Habits"),
        SpeakingTopicEntity("top_05", "pack-en-core", "Describe your neighborhood early in the morning—sounds, light, and people.", "A2-B1", "Observation"),
        SpeakingTopicEntity("top_06", "pack-en-core", "If you had one completely free afternoon with zero screens, how would you spend it?", "A2-B1", "Lifestyle"),
        SpeakingTopicEntity("top_07", "pack-en-core", "Talk about a skill that felt intimidating at first but became easy with repetition.", "B1-B2", "Growth"),
        SpeakingTopicEntity("top_08", "pack-en-core", "Compare working in silence versus working with background music or cafe noise.", "B1", "Focus"),
        SpeakingTopicEntity("top_09", "pack-en-core", "Share a memorable trip or short walk that surprised you.", "A2-B2", "Travel"),
        SpeakingTopicEntity("top_10", "pack-en-core", "Explain to a newcomer why learning phrases in chunks beats memorizing single words.", "B1-B2", "Learning"),
        SpeakingTopicEntity("top_11", "pack-en-core", "Describe an object on your desk or near your bed and why you keep it.", "A2", "Observation"),
        SpeakingTopicEntity("top_12", "pack-en-core", "What makes a conversation feel effortless and genuinely enjoyable?", "B2", "Communication"),
        SpeakingTopicEntity("top_13", "pack-en-core", "Talk through your three main priorities for today out loud in clear steps.", "A2-B1", "Planning"),
        SpeakingTopicEntity("top_14", "pack-en-core", "Recall a piece of advice you ignored at first and later realized was right.", "B2", "Reflection"),
        SpeakingTopicEntity("top_15", "pack-en-core", "Imagine explaining your current project in plain everyday language to a ten-year-old.", "B1-B2", "Clarity")
    )
}
