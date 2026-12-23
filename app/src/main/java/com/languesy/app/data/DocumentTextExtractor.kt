package com.languesy.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.zip.ZipInputStream

sealed class DocumentExtractResult {
    data class Success(
        val title: String,
        val text: String,
        val sourceNote: String
    ) : DocumentExtractResult()

    data class Error(val message: String) : DocumentExtractResult()
}

/**
 * 100% offline document text extractor supporting:
 *  - .txt  (UTF-8 stream)
 *  - .docx (ZipInputStream + XmlPullParser on word/document.xml, zero heavy deps)
 *  - .pdf  (PdfBox-Android 2.0.27.0 on Dispatchers.IO, handles scanned/empty PDFs gracefully)
 */
object DocumentTextExtractor {

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBoxInit(context: Context) {
        if (!pdfBoxInitialized) {
            synchronized(this) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
        }
    }

    suspend fun extract(context: Context, uri: Uri): DocumentExtractResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val lowerName = displayName.lowercase()

        try {
            when {
                lowerName.endsWith(".pdf") || mime == "application/pdf" -> {
                    ensurePdfBoxInit(context)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        extractPdf(stream, displayName)
                    } ?: DocumentExtractResult.Error("Could not open PDF file.")
                }

                lowerName.endsWith(".docx") ||
                    mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        extractDocx(stream, displayName)
                    } ?: DocumentExtractResult.Error("Could not open Word (.docx) file.")
                }

                else -> {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                        if (text.isEmpty()) {
                            DocumentExtractResult.Error("The text file appears to be empty.")
                        } else {
                            DocumentExtractResult.Success(displayName, text, "TXT Import")
                        }
                    } ?: DocumentExtractResult.Error("Could not open text file.")
                }
            }
        } catch (e: Exception) {
            DocumentExtractResult.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Failed to read document. Please try another file."
            )
        }
    }

    private fun extractPdf(stream: InputStream, title: String): DocumentExtractResult {
        var doc: PDDocument? = null
        return try {
            doc = PDDocument.load(stream)
            if (doc.isEncrypted) {
                return DocumentExtractResult.Error("This PDF is password-protected and cannot be imported offline.")
            }
            val stripper = PDFTextStripper()
            val text = stripper.getText(doc)?.trim().orEmpty()
            if (text.replace("\\s+".toRegex(), "").length < 10) {
                DocumentExtractResult.Error(
                    "No selectable text found. This PDF looks scanned or image-only — try a text-based PDF, DOCX, or paste the text."
                )
            } else {
                DocumentExtractResult.Success(title, text, "PDF Import (${doc.numberOfPages}p)")
            }
        } finally {
            try {
                doc?.close()
            } catch (_: Exception) {
                // Ignore close failure
            }
        }
    }

    private fun extractDocx(stream: InputStream, title: String): DocumentExtractResult {
        var foundXml = false
        val out = StringBuilder()

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    foundXml = true
                    val parser = Xml.newPullParser()
                    parser.setInput(zis, "UTF-8")
                    var eventType = parser.eventType
                    var inTextNode = false
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                val local = parser.name?.substringAfter(':') ?: ""
                                if (local == "t") {
                                    inTextNode = true
                                } else if (local == "tab") {
                                    out.append(" ")
                                } else if (local == "br") {
                                    out.append("\n")
                                }
                            }
                            XmlPullParser.TEXT -> {
                                if (inTextNode) {
                                    out.append(parser.text.orEmpty())
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                val local = parser.name?.substringAfter(':') ?: ""
                                if (local == "t") {
                                    inTextNode = false
                                } else if (local == "p" && out.isNotEmpty() && !out.endsWith("\n")) {
                                    out.append("\n")
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                    zis.closeEntry()
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (!foundXml) {
            return DocumentExtractResult.Error("Invalid Word (.docx) file — document.xml not found.")
        }
        val text = out.toString().replace(Regex("\n{3,}"), "\n\n").trim()
        if (text.isEmpty()) {
            return DocumentExtractResult.Error("This Word document contains no readable text.")
        }
        return DocumentExtractResult.Success(title, text, "DOCX Import")
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back to path segment
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Imported Document"
    }
}
