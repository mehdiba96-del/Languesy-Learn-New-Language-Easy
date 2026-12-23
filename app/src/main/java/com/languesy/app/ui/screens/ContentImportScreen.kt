package com.languesy.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.languesy.app.data.DocumentExtractResult
import com.languesy.app.data.DocumentTextExtractor
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.HighlightedChunkEntity
import com.languesy.app.data.entity.ImportedTextEntity
import com.languesy.app.playback.LanguesyAudioManager
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors
import kotlinx.coroutines.launch
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentImportScreen(
    importedTexts: List<ImportedTextEntity>,
    highlights: List<HighlightedChunkEntity>,
    existingPackCards: List<ChunkCardEntity>,
    coreWordSet: Set<String>,
    audioManager: LanguesyAudioManager,
    onImportText: (title: String, body: String, sourceNote: String) -> Unit,
    onAddHighlight: (importedTextId: Long, phrase: String, startIndex: Int, endIndex: Int) -> Unit,
    onSaveHighlightAsFsrsCard: (highlight: HighlightedChunkEntity, contextLine: String) -> Unit,
    onCreateBatchStudyCards: (phrases: List<String>, contextTitle: String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPasteDialog by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var activeTextId by remember(importedTexts) {
        mutableStateOf(importedTexts.firstOrNull()?.id)
    }
    var showAddHighlightDialog by remember { mutableStateOf(false) }
    var draftChunk by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var isReadingAloud by remember { mutableStateOf(false) }
    var batchCreatedCount by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopSpeaking()
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            importError = null
            batchCreatedCount = null
            isImporting = true
            scope.launch {
                when (val result = DocumentTextExtractor.extract(context, uri)) {
                    is DocumentExtractResult.Success -> {
                        onImportText(result.title, result.text, result.sourceNote)
                    }
                    is DocumentExtractResult.Error -> {
                        importError = result.message
                    }
                }
                isImporting = false
            }
        }
    }

    val activeText = importedTexts.firstOrNull { it.id == activeTextId } ?: importedTexts.firstOrNull()
    val textHighlights = remember(activeText?.id, highlights) {
        if (activeText == null) emptyList() else highlights.filter { it.importedTextId == activeText.id }
    }

    // Document stats: word count, sentence count, estimated spoken reading time (~130 wpm)
    val wordCount = remember(activeText?.bodyText) {
        if (activeText == null) 0
        else Regex("\\S+").findAll(activeText.bodyText).count()
    }
    val estReadMinutes = remember(wordCount) {
        if (wordCount == 0) 0 else max(1, (wordCount + 129) / 130)
    }

    // Auto-match existing pack phrases & core vocabulary inside the active imported text
    val autoMatchedPhrases = remember(activeText?.bodyText, existingPackCards) {
        if (activeText == null) emptyList()
        else {
            val lower = activeText.bodyText.lowercase()
            existingPackCards
                .asSequence()
                .map { it.phrase }
                .filter { it.length >= 6 && lower.contains(it.lowercase()) }
                .distinct()
                .take(16)
                .toList()
        }
    }

    val matchedCoreWords = remember(activeText?.bodyText, coreWordSet) {
        if (activeText == null || coreWordSet.isEmpty()) emptyList()
        else {
            Regex("[A-Za-z]+").findAll(activeText.bodyText.lowercase())
                .map { it.value }
                .filter { it.length >= 4 && it in coreWordSet }
                .distinct()
                .take(18)
                .toList()
        }
    }

    // Extract clean sentences for 1-tap "Create Study Cards" fallback when no highlights exist
    val topSentencesForCards = remember(activeText?.bodyText) {
        if (activeText == null) emptyList()
        else {
            activeText.bodyText
                .split(Regex("(?<=[.!?])\\s+|\\n+"))
                .map { it.trim() }
                .filter { s ->
                    val wc = s.split(Regex("\\s+")).size
                    wc in 4..16 && s.any { it.isLetter() }
                }
                .distinct()
                .take(8)
        }
    }

    LanguesyBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = strings.contentImport,
                subtitle = strings.contentImportSub,
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Crisp 1-line purpose banner
                item(key = "purpose_banner", contentType = "banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentTeal.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accentTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.contentImportBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Import action row: Paste, PDF/DOCX, TXT
                item(key = "import_actions", contentType = "actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                openDocLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "text/plain"
                                    )
                                )
                            },
                            enabled = !isImporting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentBrass,
                                contentColor = colors.backgroundBottom
                            )
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isImporting) "Reading file…" else strings.importDocFile,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPasteDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentBrass)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.pasteText, color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = { openDocLauncher.launch(arrayOf("text/plain", "text/*")) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.accentTeal)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.importTxt, color = colors.textPrimary)
                            }
                        }
                    }
                }

                // Clear error banner (e.g., scanned/image-only PDF)
                importError?.let { err ->
                    item(key = "import_error", contentType = "error") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.ratingAgain.copy(alpha = 0.16f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ratingAgain,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (importedTexts.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.importEmptyHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                } else {
                    if (importedTexts.size > 1) {
                        item(key = "doc_switcher", contentType = "switcher") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                importedTexts.take(4).forEach { doc ->
                                    val selected = activeText?.id == doc.id
                                    OutlinedButton(
                                        onClick = {
                                            activeTextId = doc.id
                                            batchCreatedCount = null
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = doc.title.take(16),
                                            color = if (selected) colors.accentBrass else colors.textSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeText != null) {
                        // Immediate actionable card: stats + Read Aloud TTS + 1-tap Create Study Cards
                        item(key = "active_actions", contentType = "quick_study") {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                elevated = true,
                                borderColor = colors.accentTeal.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = activeText.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accentBrass,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "$wordCount ${strings.wordsLabel}  •  ~$estReadMinutes ${strings.minsReadLabel}  •  ${activeText.sourceNote}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (isReadingAloud) {
                                                audioManager.stopSpeaking()
                                                isReadingAloud = false
                                            } else {
                                                isReadingAloud = true
                                                audioManager.speakLongScript(activeText.bodyText) {
                                                    isReadingAloud = false
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isReadingAloud) colors.ratingAgain else colors.accentTeal,
                                            contentColor = colors.backgroundBottom
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (isReadingAloud) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isReadingAloud) strings.stopReadingBtn else strings.readAloudBtn,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val candidatePhrases = when {
                                                textHighlights.isNotEmpty() -> textHighlights.map { it.chunkText }
                                                autoMatchedPhrases.isNotEmpty() -> autoMatchedPhrases.take(8)
                                                else -> topSentencesForCards
                                            }
                                            if (candidatePhrases.isNotEmpty()) {
                                                onCreateBatchStudyCards(candidatePhrases, activeText.title)
                                                batchCreatedCount = candidatePhrases.size
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentBrass,
                                            contentColor = colors.backgroundBottom
                                        )
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.createCardsBtn, fontWeight = FontWeight.Bold)
                                    }
                                }
                                batchCreatedCount?.let { count ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "✓ $count ${strings.cardsCreatedHint}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentTeal,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Auto-extracted core vocabulary chips
                        if (matchedCoreWords.isNotEmpty()) {
                            item(key = "matched_core_vocab", contentType = "vocab") {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${strings.autoMatchedLabel} (${matchedCoreWords.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentTeal,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        matchedCoreWords.forEach { w ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(colors.accentTeal.copy(alpha = 0.16f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = w,
                                                    fontSize = 12.sp,
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Full highlighted text body
                        item(key = "active_doc", contentType = "hero") {
                            val previewBody = remember(activeText.bodyText) {
                                if (activeText.bodyText.length > 4000) {
                                    activeText.bodyText.take(4000) + "\n…"
                                } else activeText.bodyText
                            }
                            val annotatedBody = remember(previewBody, textHighlights, autoMatchedPhrases) {
                                buildAnnotatedString {
                                    append(previewBody)
                                    val lower = previewBody.lowercase()
                                    for (phrase in autoMatchedPhrases) {
                                        val idx = lower.indexOf(phrase.lowercase())
                                        if (idx >= 0) {
                                            addStyle(
                                                style = SpanStyle(
                                                    background = colors.accentTeal.copy(alpha = 0.22f),
                                                    color = colors.textPrimary
                                                ),
                                                start = idx,
                                                end = (idx + phrase.length).coerceAtMost(previewBody.length)
                                            )
                                        }
                                    }
                                    for (hl in textHighlights) {
                                        val start = hl.startIndex.coerceIn(0, previewBody.length)
                                        val end = hl.endIndex.coerceIn(start, previewBody.length)
                                        if (end > start) {
                                            addStyle(
                                                style = SpanStyle(
                                                    background = colors.accentBrass.copy(alpha = 0.32f),
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                start = start,
                                                end = end
                                            )
                                        }
                                    }
                                }
                            }

                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = colors.accentBrass.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Text Preview",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textSecondary
                                    )
                                    TextButton(onClick = { showAddHighlightDialog = true }) {
                                        Text("+ ${strings.highlightChunk}", color = colors.accentTeal)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = annotatedBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        if (textHighlights.isNotEmpty()) {
                            item(key = "hl_header", contentType = "header") {
                                Text(
                                    text = strings.savedHighlights,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textSecondary
                                )
                            }

                            items(
                                items = textHighlights,
                                key = { it.id },
                                contentType = { "highlight" }
                            ) { hl ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = hl.chunkText,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.accentBrass,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hl.linkedCardId != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.accentTeal.copy(alpha = 0.2f))
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = colors.accentTeal,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        strings.savedAsCard,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.accentTeal
                                                    )
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    val snippet = activeText.bodyText.take(160)
                                                    onSaveHighlightAsFsrsCard(hl, snippet)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.accentTeal,
                                                    contentColor = colors.backgroundBottom
                                                )
                                            ) {
                                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(strings.saveAsFsrsCard, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text(strings.pasteText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        label = { Text("English text / transcript") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftBody.isNotBlank()) {
                            importError = null
                            batchCreatedCount = null
                            onImportText(
                                draftTitle.ifBlank { "Pasted Note" },
                                draftBody.trim(),
                                "Pasted"
                            )
                            draftTitle = ""
                            draftBody = ""
                            showPasteDialog = false
                        }
                    }
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddHighlightDialog && activeText != null) {
        AlertDialog(
            onDismissRequest = { showAddHighlightDialog = false },
            title = { Text(strings.highlightChunk) },
            text = {
                OutlinedTextField(
                    value = draftChunk,
                    onValueChange = { draftChunk = it },
                    label = { Text("Phrase from text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val phrase = draftChunk.trim()
                        if (phrase.isNotEmpty()) {
                            val idx = activeText.bodyText.indexOf(phrase, ignoreCase = true)
                            val start = if (idx >= 0) idx else 0
                            val end = if (idx >= 0) idx + phrase.length else 0
                            onAddHighlight(activeText.id, phrase, start, end)
                            draftChunk = ""
                            showAddHighlightDialog = false
                        }
                    }
                ) { Text("Highlight") }
            },
            dismissButton = {
                TextButton(onClick = { showAddHighlightDialog = false }) { Text("Cancel") }
            }
        )
    }
}
