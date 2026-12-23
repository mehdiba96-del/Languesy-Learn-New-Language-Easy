package com.languesy.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.languesy.app.alarm.AlarmReceiver
import com.languesy.app.alarm.MorningAlarmScheduler
import com.languesy.app.data.AppDatabase
import com.languesy.app.data.AssetPackLoader
import com.languesy.app.data.PrefsManager
import com.languesy.app.data.WakeUpScript
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.FsrsStateEntity
import com.languesy.app.data.entity.HighlightedChunkEntity
import com.languesy.app.data.entity.ImportedTextEntity
import com.languesy.app.data.entity.MistakeLogEntity
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.data.entity.TranscriptCorrectionLineEntity
import com.languesy.app.data.entity.TranscriptEntryEntity
import com.languesy.app.data.entity.VoiceNoteEntity
import com.languesy.app.data.entity.VoiceNoteType
import com.languesy.app.domain.fsrs.FsrsScheduler
import com.languesy.app.playback.AudioPauseAnalyzer
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.screens.BootIntroScreen
import com.languesy.app.ui.screens.ContentImportScreen
import com.languesy.app.ui.screens.HomeScreen
import com.languesy.app.ui.screens.LessonsScreen
import com.languesy.app.ui.screens.MorningTimerScreen
import com.languesy.app.ui.screens.OnboardingScreen
import com.languesy.app.ui.screens.ReviewMode
import com.languesy.app.ui.screens.ReviewScreen
import com.languesy.app.ui.screens.SettingsScreen
import com.languesy.app.ui.screens.ShadowingScreen
import com.languesy.app.ui.screens.SpeakingDrillScreen
import com.languesy.app.ui.screens.TranscriptCorrectionScreen
import com.languesy.app.ui.theme.LanguesyTheme
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.stringsFor
import com.languesy.app.widget.LanguesyWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface LanguesyRoute {
    data object BootIntro : LanguesyRoute
    data object Onboarding : LanguesyRoute
    data object Home : LanguesyRoute
    data object MorningTimer : LanguesyRoute
    data object SpeakingDrill : LanguesyRoute
    data object Lessons : LanguesyRoute
    data object ContentImport : LanguesyRoute
    data object TranscriptCorrection : LanguesyRoute
    data class Review(val mode: ReviewMode, val lessonNumber: Int? = null) : LanguesyRoute
    data class Shadowing(val startOnPlaylist: Boolean) : LanguesyRoute
    data object Settings : LanguesyRoute
}

class MainActivity : ComponentActivity() {
    private lateinit var audioManager: LanguesyAudioManager
    private lateinit var prefs: PrefsManager
    private lateinit var db: AppDatabase
    private var pendingLaunchDest by mutableStateOf<String?>(null)

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        prefs = PrefsManager(this)
        db = AppDatabase.getInstance(this)
        audioManager = LanguesyAudioManager(this)
        pendingLaunchDest = intent?.getStringExtra(AlarmReceiver.EXTRA_LAUNCH_DESTINATION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        prefs.resetDailyLoopIfNewDay(todayKey)

        setContent {
            LanguesyRoot(
                db = db,
                prefs = prefs,
                audioManager = audioManager,
                launchDestination = pendingLaunchDest,
                onConsumeLaunchDestination = { pendingLaunchDest = null },
                onRequestMicPermission = { ensureMicPermission() },
                onSaveAlarm = { hour, minute, enabled ->
                    if (enabled) {
                        MorningAlarmScheduler.scheduleDaily(this, hour, minute)
                    } else {
                        MorningAlarmScheduler.cancel(this)
                    }
                },
                onRefreshWidget = { LanguesyWidgetProvider.refreshAll(this) }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingLaunchDest = intent.getStringExtra(AlarmReceiver.EXTRA_LAUNCH_DESTINATION)
    }

    private fun ensureMicPermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        return granted
    }

    override fun onDestroy() {
        audioManager.release()
        super.onDestroy()
    }
}

@Composable
private fun LanguesyRoot(
    db: AppDatabase,
    prefs: PrefsManager,
    audioManager: LanguesyAudioManager,
    launchDestination: String?,
    onConsumeLaunchDestination: () -> Unit,
    onRequestMicPermission: () -> Boolean,
    onSaveAlarm: (hour: Int, minute: Int, enabled: Boolean) -> Unit,
    onRefreshWidget: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var uiLanguage by remember { mutableStateOf(prefs.uiLanguage) }
    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var l1Language by remember { mutableStateOf(prefs.l1Language) }
    var l2Language by remember { mutableStateOf(prefs.l2Language) }
    var activePackId by remember { mutableStateOf(prefs.activePackId) }
    var morningRecordDefault by remember { mutableStateOf(prefs.morningRecordDefault) }
    var startedLessons by remember { mutableStateOf(prefs.startedLessons) }
    var wakeUpScripts by remember { mutableStateOf<List<WakeUpScript>>(emptyList()) }
    var enFaGlossMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var coreWordSet by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTranscriptEntryId by remember { mutableStateOf<Long?>(null) }

    var learnMinutes by remember { mutableIntStateOf(prefs.dailyLearnMinutes) }
    var practiceMinutes by remember { mutableIntStateOf(prefs.dailyPracticeMinutes) }
    var applyMinutes by remember { mutableIntStateOf(prefs.dailyApplyMinutes) }

    val packs by db.languagePackDao().observeAll().collectAsState(initial = emptyList())
    val allCards by db.chunkCardDao().observeByPack(activePackId).collectAsState(initial = emptyList())
    val difficultCards by db.chunkCardDao().observeDifficultByPack(activePackId).collectAsState(initial = emptyList())
    val completedCards by db.chunkCardDao().observeCompletedByPack(activePackId).collectAsState(initial = emptyList())
    val allStatesList by db.fsrsStateDao().observeAll().collectAsState(initial = emptyList())
    val topics by db.speakingTopicDao().observeByPack(activePackId).collectAsState(initial = emptyList())
    val drillRecordings by db.voiceNoteDao().observeByType(VoiceNoteType.SPEAKING_DRILL.name)
        .collectAsState(initial = emptyList())
    val allAnalysesList by db.voiceAnalysisDao().observeAll().collectAsState(initial = emptyList())
    val importedTexts by db.contentImportDao().observeTexts(activePackId).collectAsState(initial = emptyList())
    val allHighlights by db.contentImportDao().observeAllHighlights(activePackId).collectAsState(initial = emptyList())
    val transcriptEntries by db.transcriptDao().observeEntries(activePackId).collectAsState(initial = emptyList())

    val activeTranscriptId = selectedTranscriptEntryId ?: transcriptEntries.firstOrNull()?.id
    val activeTranscriptLines by remember(activeTranscriptId) {
        if (activeTranscriptId != null) {
            db.transcriptDao().observeLines(activeTranscriptId)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    val scheduleOrNull by db.timerScheduleDao().observeMain().collectAsState(initial = null)
    val schedule = scheduleOrNull ?: TimerScheduleEntity()

    val fsrsStateMap = remember(allStatesList) {
        allStatesList.associateBy { it.cardId }
    }
    val analysesMap = remember(allAnalysesList) {
        allAnalysesList.associateBy { it.voiceNoteId }
    }
    val nowMs = System.currentTimeMillis()
    val dueCards = remember(allCards, fsrsStateMap, startedLessons, nowMs) {
        allCards.filter { card ->
            card.lessonNumber in startedLessons &&
                (fsrsStateMap[card.id]?.let { it.dueTimestamp <= nowMs } ?: true)
        }
    }

    val initialRoute: LanguesyRoute = remember {
        when {
            !prefs.hasSeenIntro -> LanguesyRoute.BootIntro
            !prefs.hasCompletedOnboarding -> LanguesyRoute.Onboarding
            else -> LanguesyRoute.Home
        }
    }
    val backStack = remember { mutableStateListOf<LanguesyRoute>(initialRoute) }
    val currentRoute = backStack.lastOrNull() ?: LanguesyRoute.Home

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            db.ensureSeeded(context)
            wakeUpScripts = try {
                AssetPackLoader.loadWakeUpScripts(context)
            } catch (_: Exception) {
                emptyList()
            }
            enFaGlossMap = AssetPackLoader.loadEnFaGloss(context)
            coreWordSet = try {
                AssetPackLoader.loadCoreWords(context).map { it.word.lowercase() }.toSet()
            } catch (_: Exception) {
                emptySet()
            }
        }
    }

    LaunchedEffect(launchDestination) {
        if (launchDestination == null) return@LaunchedEffect
        val target = when (launchDestination) {
            AlarmReceiver.DEST_MORNING_TIMER -> LanguesyRoute.MorningTimer
            AlarmReceiver.DEST_REVIEW -> LanguesyRoute.Review(ReviewMode.DUE)
            else -> null
        }
        if (target != null) {
            backStack.clear()
            backStack.add(LanguesyRoute.Home)
            backStack.add(target)
        }
        onConsumeLaunchDestination()
    }

    fun navigate(route: LanguesyRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val layoutDirection = if (uiLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(uiLanguage)

    LanguesyTheme(mode = themeMode) {
        CompositionLocalProvider(
            LocalLayoutDirection provides layoutDirection,
            LocalLangStrings provides strings
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                when (val route = currentRoute) {
                    is LanguesyRoute.BootIntro -> BootIntroScreen(
                        onFinished = {
                            prefs.hasSeenIntro = true
                            backStack.clear()
                            backStack.add(
                                if (prefs.hasCompletedOnboarding) LanguesyRoute.Home else LanguesyRoute.Onboarding
                            )
                        }
                    )

                    is LanguesyRoute.Onboarding -> OnboardingScreen(
                        packs = packs,
                        initialLanguage = uiLanguage,
                        initialL1 = l1Language,
                        initialL2 = l2Language,
                        onLanguagePreview = { previewLang -> uiLanguage = previewLang },
                        onComplete = { l1, l2, lang, packId ->
                            l1Language = l1
                            l2Language = l2
                            uiLanguage = lang
                            activePackId = packId
                            prefs.l1Language = l1
                            prefs.l2Language = l2
                            prefs.uiLanguage = lang
                            prefs.activePackId = packId
                            prefs.hasCompletedOnboarding = true
                            scope.launch(Dispatchers.IO) {
                                db.languagePackDao().setActivePack(packId)
                            }
                            backStack.clear()
                            backStack.add(LanguesyRoute.Home)
                        }
                    )

                    is LanguesyRoute.Home -> HomeScreen(
                        dueCount = dueCards.size,
                        startedLessonsCount = startedLessons.size,
                        difficultCount = difficultCards.size,
                        completedCount = completedCards.size,
                        learnMinutes = learnMinutes,
                        practiceMinutes = practiceMinutes,
                        applyMinutes = applyMinutes,
                        onOpenMorningTimer = { navigate(LanguesyRoute.MorningTimer) },
                        onOpenSpeakingDrill = { navigate(LanguesyRoute.SpeakingDrill) },
                        onOpenLessons = { navigate(LanguesyRoute.Lessons) },
                        onOpenContentImport = { navigate(LanguesyRoute.ContentImport) },
                        onOpenTranscript = { navigate(LanguesyRoute.TranscriptCorrection) },
                        onOpenReviewDue = { navigate(LanguesyRoute.Review(ReviewMode.DUE)) },
                        onOpenDifficult = { navigate(LanguesyRoute.Review(ReviewMode.DIFFICULT)) },
                        onOpenSpeedReview = { navigate(LanguesyRoute.Review(ReviewMode.SPEED)) },
                        onOpenShadowing = { navigate(LanguesyRoute.Shadowing(startOnPlaylist = false)) },
                        onOpenPlaylist = { navigate(LanguesyRoute.Shadowing(startOnPlaylist = true)) },
                        onOpenSettings = { navigate(LanguesyRoute.Settings) }
                    )

                    is LanguesyRoute.MorningTimer -> MorningTimerScreen(
                        wakeUpScripts = wakeUpScripts,
                        schedule = schedule,
                        audioManager = audioManager,
                        onSaveSchedule = { hour, minute, enabled ->
                            scope.launch(Dispatchers.IO) {
                                db.timerScheduleDao().upsert(
                                    TimerScheduleEntity(
                                        id = 1,
                                        hour = hour,
                                        minute = minute,
                                        enabled = enabled,
                                        recordAudio = false
                                    )
                                )
                            }
                            onSaveAlarm(hour, minute, enabled)
                        },
                        onMinutesLogged = { mins ->
                            val updated = (applyMinutes + mins).coerceAtMost(10)
                            applyMinutes = updated
                            prefs.dailyApplyMinutes = updated
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.SpeakingDrill -> SpeakingDrillScreen(
                        topics = topics,
                        recordings = drillRecordings,
                        analyses = analysesMap,
                        defaultRecordAudio = morningRecordDefault,
                        audioManager = audioManager,
                        onRequestMicPermission = onRequestMicPermission,
                        onRecordingSaved = { filePath, durationMs, sessionId ->
                            scope.launch(Dispatchers.IO) {
                                db.voiceNoteDao().insert(
                                    VoiceNoteEntity(
                                        sessionId = sessionId,
                                        filePath = filePath,
                                        durationMs = durationMs,
                                        createdAt = System.currentTimeMillis(),
                                        type = VoiceNoteType.SPEAKING_DRILL.name
                                    )
                                )
                            }
                        },
                        onAnalyzeRecording = { rec ->
                            scope.launch(Dispatchers.IO) {
                                val analysis = AudioPauseAnalyzer.analyze(
                                    voiceNoteId = rec.id,
                                    filePath = rec.filePath,
                                    fallbackDurationMs = rec.durationMs
                                )
                                db.voiceAnalysisDao().upsert(analysis)
                            }
                        },
                        onMinutesLogged = { mins ->
                            val updated = (practiceMinutes + mins).coerceAtMost(15)
                            practiceMinutes = updated
                            prefs.dailyPracticeMinutes = updated
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.Lessons -> LessonsScreen(
                        allCards = allCards,
                        startedLessons = startedLessons,
                        onOpenLesson = { lessonNum ->
                            startedLessons = prefs.markLessonStarted(lessonNum)
                            onRefreshWidget()
                            navigate(LanguesyRoute.Review(ReviewMode.DUE, lessonNumber = lessonNum))
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.ContentImport -> ContentImportScreen(
                        importedTexts = importedTexts,
                        highlights = allHighlights,
                        existingPackCards = allCards,
                        coreWordSet = coreWordSet,
                        audioManager = audioManager,
                        onImportText = { title, body, sourceNote ->
                            scope.launch(Dispatchers.IO) {
                                db.contentImportDao().insertText(
                                    ImportedTextEntity(
                                        packId = activePackId,
                                        title = title,
                                        bodyText = body,
                                        sourceNote = sourceNote
                                    )
                                )
                            }
                        },
                        onAddHighlight = { textId, phrase, startIdx, endIdx ->
                            scope.launch(Dispatchers.IO) {
                                db.contentImportDao().insertHighlight(
                                    HighlightedChunkEntity(
                                        importedTextId = textId,
                                        packId = activePackId,
                                        chunkText = phrase,
                                        startIndex = startIdx,
                                        endIndex = endIdx
                                    )
                                )
                            }
                        },
                        onSaveHighlightAsFsrsCard = { hl, contextSnippet ->
                            scope.launch(Dispatchers.IO) {
                                val cardId = "imp_${System.currentTimeMillis()}"
                                val now = System.currentTimeMillis()
                                val card = ChunkCardEntity(
                                    id = cardId,
                                    packId = activePackId,
                                    lessonNumber = 1,
                                    lessonTitle = "Imported Highlights",
                                    category = "Imported",
                                    level = "B1",
                                    phrase = hl.chunkText,
                                    contextSituation = contextSnippet,
                                    stressPattern = hl.chunkText.uppercase(),
                                    consonantClusterTip = "",
                                    exampleDialogue = "",
                                    iconCategory = "social",
                                    difficulty = 2
                                )
                                db.chunkCardDao().insertAll(listOf(card))
                                db.fsrsStateDao().upsert(
                                    FsrsStateEntity(cardId = cardId, dueTimestamp = now)
                                )
                                db.contentImportDao().linkCard(hl.id, cardId)
                                onRefreshWidget()
                            }
                        },
                        onCreateBatchStudyCards = { phrases, contextTitle ->
                            scope.launch(Dispatchers.IO) {
                                val now = System.currentTimeMillis()
                                val newCards = phrases.mapIndexed { idx, p ->
                                    ChunkCardEntity(
                                        id = "imp_${now}_$idx",
                                        packId = activePackId,
                                        lessonNumber = 1,
                                        lessonTitle = "Imported: ${contextTitle.take(24)}",
                                        category = "Imported",
                                        level = "B1",
                                        phrase = p.trim(),
                                        contextSituation = contextTitle.take(80),
                                        stressPattern = p.trim().uppercase(),
                                        consonantClusterTip = "",
                                        exampleDialogue = "",
                                        iconCategory = "social",
                                        difficulty = 2
                                    )
                                }
                                db.chunkCardDao().insertAll(newCards)
                                db.fsrsStateDao().insertAll(
                                    newCards.map { FsrsStateEntity(cardId = it.id, dueTimestamp = now) }
                                )
                                onRefreshWidget()
                            }
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.TranscriptCorrection -> TranscriptCorrectionScreen(
                        entries = transcriptEntries,
                        activeEntryLines = activeTranscriptLines,
                        selectedEntryId = activeTranscriptId,
                        audioManager = audioManager,
                        onRequestMicPermission = onRequestMicPermission,
                        onRecordingSaved = { filePath, durationMs, sessionId ->
                            scope.launch(Dispatchers.IO) {
                                db.voiceNoteDao().insert(
                                    VoiceNoteEntity(
                                        sessionId = sessionId,
                                        filePath = filePath,
                                        durationMs = durationMs,
                                        createdAt = System.currentTimeMillis(),
                                        type = VoiceNoteType.SPEAKING_DRILL.name
                                    )
                                )
                            }
                        },
                        onSelectEntry = { id -> selectedTranscriptEntryId = id },
                        onCreateTranscript = { title, rawText ->
                            scope.launch(Dispatchers.IO) {
                                val entryId = db.transcriptDao().insertEntry(
                                    TranscriptEntryEntity(
                                        packId = activePackId,
                                        title = title,
                                        originalText = rawText
                                    )
                                )
                                val lines = rawText.lines()
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .mapIndexed { idx, line ->
                                        TranscriptCorrectionLineEntity(
                                            entryId = entryId,
                                            lineIndex = idx,
                                            originalLine = line
                                        )
                                    }
                                if (lines.isNotEmpty()) {
                                    db.transcriptDao().insertLines(lines)
                                }
                                withContext(Dispatchers.Main) {
                                    selectedTranscriptEntryId = entryId
                                }
                            }
                        },
                        onUpdateLine = { updated ->
                            scope.launch(Dispatchers.IO) {
                                db.transcriptDao().updateLine(updated)
                            }
                        },
                        onToggleLogMistake = { line ->
                            scope.launch(Dispatchers.IO) {
                                val nextLogged = !line.loggedToMistakes
                                db.transcriptDao().updateLine(line.copy(loggedToMistakes = nextLogged))
                                if (nextLogged) {
                                    val desc = "[${line.errorTag}] ${line.originalLine} → ${line.correctedLine.ifBlank { line.originalLine }}"
                                    db.mistakeLogDao().insert(
                                        MistakeLogEntity(
                                            packId = activePackId,
                                            note = desc,
                                            createdAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.Review -> {
                        val cardsForMode = when {
                            route.lessonNumber != null -> allCards.filter { it.lessonNumber == route.lessonNumber }
                            route.mode == ReviewMode.DUE -> dueCards
                            route.mode == ReviewMode.DIFFICULT -> difficultCards
                            else -> allCards.filter { it.lessonNumber in startedLessons }
                        }
                        ReviewScreen(
                            mode = route.mode,
                            cards = cardsForMode,
                            fsrsStates = fsrsStateMap,
                            glossMap = enFaGlossMap,
                            uiLanguage = uiLanguage,
                            l1Language = l1Language,
                            audioManager = audioManager,
                            onRequestMicPermission = onRequestMicPermission,
                            onToggleDifficult = { cardId, newValue ->
                                scope.launch(Dispatchers.IO) {
                                    db.chunkCardDao().setDifficult(cardId, newValue)
                                }
                            },
                            onSaveCardVoiceNote = { cardId, filePath, durationMs ->
                                scope.launch(Dispatchers.IO) {
                                    db.voiceNoteDao().insert(
                                        VoiceNoteEntity(
                                            cardId = cardId,
                                            filePath = filePath,
                                            durationMs = durationMs,
                                            createdAt = System.currentTimeMillis(),
                                            type = VoiceNoteType.CARD_BACK.name
                                        )
                                    )
                                }
                            },
                            onRateCard = { card, state, rating ->
                                val now = System.currentTimeMillis()
                                val result = FsrsScheduler.schedule(state, rating, now)
                                val updatedLearn = (learnMinutes + 1).coerceAtMost(10)
                                learnMinutes = updatedLearn
                                prefs.dailyLearnMinutes = updatedLearn
                                scope.launch(Dispatchers.IO) {
                                    db.fsrsStateDao().upsert(result.nextState)
                                    db.chunkCardDao().markCompleted(card.id, now)
                                    onRefreshWidget()
                                }
                            },
                            onBack = { popBack() }
                        )
                    }

                    is LanguesyRoute.Shadowing -> ShadowingScreen(
                        allCards = allCards.filter { it.lessonNumber in startedLessons }.ifEmpty { allCards.take(10) },
                        completedCards = completedCards,
                        startOnPlaylist = route.startOnPlaylist,
                        audioManager = audioManager,
                        onMinutesLogged = { mins ->
                            val updated = (practiceMinutes + mins).coerceAtMost(15)
                            practiceMinutes = updated
                            prefs.dailyPracticeMinutes = updated
                        },
                        onBack = { popBack() }
                    )

                    is LanguesyRoute.Settings -> SettingsScreen(
                        uiLanguage = uiLanguage,
                        themeMode = themeMode,
                        l1Language = l1Language,
                        l2Language = l2Language,
                        activePackId = activePackId,
                        packs = packs,
                        morningRecordDefault = morningRecordDefault,
                        onLanguageChange = { lang ->
                            uiLanguage = lang
                            prefs.uiLanguage = lang
                        },
                        onThemeChange = { mode ->
                            themeMode = mode
                            prefs.themeMode = mode
                        },
                        onL1Change = { l1 ->
                            l1Language = l1
                            prefs.l1Language = l1
                        },
                        onL2Change = { l2 ->
                            l2Language = l2
                            prefs.l2Language = l2
                        },
                        onPackChange = { packId ->
                            activePackId = packId
                            prefs.activePackId = packId
                            scope.launch(Dispatchers.IO) {
                                db.languagePackDao().setActivePack(packId)
                                onRefreshWidget()
                            }
                        },
                        onMorningRecordChange = { checked ->
                            morningRecordDefault = checked
                            prefs.morningRecordDefault = checked
                        },
                        onBack = { popBack() }
                    )
                }
            }
        }
    }
}
