package com.languesy.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.HighlightedChunkEntity
import com.languesy.app.data.entity.ImportedTextEntity
import com.languesy.app.ui.components.GlassCard
import com.languesy.app.ui.components.GlassTopBar
import com.languesy.app.ui.components.LanguesyBackground
import com.languesy.app.ui.theme.LocalLangStrings
import com.languesy.app.ui.theme.LocalLanguesyColors

@Composable
fun ContentImportScreen(
    importedTexts: List<ImportedTextEntity>,
    highlights: List<HighlightedChunkEntity>,
    existingPackCards: List<ChunkCardEntity>,
    onImportText: (title: String, body: String, sourceNote: String) -> Unit,
    onAddHighlight: (importedTextId: Long, phrase: String, startIndex: Int, endIndex: Int) -> Unit,
    onSaveHighlightAsFsrsCard: (highlight: HighlightedChunkEntity, contextLine: String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalLanguesyColors.current
    val strings = LocalLangStrings.current
    val context = LocalContext.current

    var showPasteDialog by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var activeTextId by remember(importedTexts) {
        mutableStateOf(importedTexts.firstOrNull()?.id)
    }
    var showAddHighlightDialog by remember { mutableStateOf(false) }
    var draftChunk by remember { mutableStateOf("") }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?.trim()
                    .orEmpty()
                if (content.isNotEmpty()) {
                    val fileTitle = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported File"
                    onImportText(fileTitle, content, "SAF .txt")
                }
            } catch (_: Exception) {
                // Safe ignore if file cannot be read
            }
        }
    }

    val activeText = importedTexts.firstOrNull { it.id == activeTextId } ?: importedTexts.firstOrNull()
    val textHighlights = remember(activeText?.id, highlights) {
        if (activeText == null) emptyList() else highlights.filter { it.importedTextId == activeText.id }
    }

    // Auto-match existing pack phrases inside the active imported text
    val autoMatchedPhrases = remember(activeText?.bodyText, existingPackCards) {
        if (activeText == null) emptyList()
        else {
            val lower = activeText.bodyText.lowercase()
            existingPackCards
                .asSequence()
                .map { it.phrase }
                .filter { it.length >= 6 && lower.contains(it.lowercase()) }
                .distinct()
                .take(25)
                .toList()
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
                item(key = "import_actions", contentType = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showPasteDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentBrass,
                                contentColor = colors.backgroundBottom
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.pasteText, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { openDocLauncher.launch(arrayOf("text/plain", "text/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = colors.accentTeal)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.importTxt, color = colors.textPrimary)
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                importedTexts.take(4).forEach { doc ->
                                    val selected = activeText?.id == doc.id
                                    OutlinedButton(
                                        onClick = { activeTextId = doc.id },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = doc.title.take(14),
                                            color = if (selected) colors.accentBrass else colors.textSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeText != null) {
                        item(key = "active_doc", contentType = "hero") {
                            val annotatedBody = remember(activeText.bodyText, textHighlights, autoMatchedPhrases) {
                                buildAnnotatedString {
                                    append(activeText.bodyText)
                                    val lower = activeText.bodyText.lowercase()
                                    // Soft teal highlight for auto-matched pack phrases
                                    for (phrase in autoMatchedPhrases) {
                                        val idx = lower.indexOf(phrase.lowercase())
                                        if (idx >= 0) {
                                            addStyle(
                                                style = SpanStyle(
                                                    background = colors.accentTeal.copy(alpha = 0.22f),
                                                    color = colors.textPrimary
                                                ),
                                                start = idx,
                                                end = (idx + phrase.length).coerceAtMost(activeText.bodyText.length)
                                            )
                                        }
                                    }
                                    // Warm brass/amber highlight for user-highlighted chunks
                                    for (hl in textHighlights) {
                                        val start = hl.startIndex.coerceIn(0, activeText.bodyText.length)
                                        val end = hl.endIndex.coerceIn(start, activeText.bodyText.length)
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
                                elevated = true,
                                borderColor = colors.accentBrass.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeText.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.accentBrass,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { showAddHighlightDialog = true }) {
                                        Text("+ ${strings.highlightChunk}", color = colors.accentTeal)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = annotatedBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                                if (autoMatchedPhrases.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "${strings.autoMatchedLabel}: ${autoMatchedPhrases.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accentTeal
                                    )
                                }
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = hl.chunkText,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.accentBrass
                                            )
                                        }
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
                                                        tint = colors.accentTeal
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
                                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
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
