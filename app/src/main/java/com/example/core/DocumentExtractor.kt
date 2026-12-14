package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

data class ExtractedDocument(
    val filename: String,
    val mediaType: String,
    val content: String,
    val sizeBytes: Long
)

object DocumentExtractor {
    const val MAX_DOCUMENT_BYTES = 1_048_576
    const val MAX_STORED_CHARS = 60_000

    private val ALLOWED_EXTENSIONS = setOf("txt", "md", "csv", "json", "pdf", "docx", "xlsx")

    suspend fun extractFromUri(context: Context, uri: Uri): Result<ExtractedDocument> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val filename = resolveFileName(context, uri)
                val ext = filename.substringAfterLast('.', "").lowercase()
                if (ext !in ALLOWED_EXTENSIONS) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Supported files: TXT, MD, CSV, JSON, PDF, DOCX, and XLSX.")
                    )
                }

                val rawBytes = resolver.openInputStream(uri)?.use { input ->
                    val buffer = input.readNBytes(MAX_DOCUMENT_BYTES + 1)
                    if (buffer.size > MAX_DOCUMENT_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("File exceeds the 1 MiB upload limit.")
                        )
                    }
                    buffer
                } ?: return@withContext Result.failure(
                    IllegalStateException("Unable to read selected file.")
                )

                val mediaType = resolver.getType(uri) ?: guessMediaType(ext)
                val extracted = when (ext) {
                    "txt", "md" -> rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
                    "csv" -> parseCsv(rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF"))
                    "json" -> parseJson(rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF"))
                    "docx" -> extractDocx(rawBytes)
                    "xlsx" -> extractXlsx(rawBytes)
                    "pdf" -> extractPdfTextFallback(rawBytes, filename)
                    else -> ""
                }.trim()

                if (extracted.isBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("No readable text was found in $filename.")
                    )
                }

                Result.success(
                    ExtractedDocument(
                        filename = filename.take(200),
                        mediaType = mediaType.take(120),
                        content = extracted.take(MAX_STORED_CHARS),
                        sizeBytes = rawBytes.size.toLong().coerceAtLeast(1L)
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)?.trim()
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "document.txt"
    }

    private fun guessMediaType(ext: String): String = when (ext) {
        "txt" -> "text/plain"
        "md" -> "text/markdown"
        "csv" -> "text/csv"
        "json" -> "application/json"
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        else -> "application/octet-stream"
    }

    private fun parseCsv(text: String): String =
        text.lines().filter { it.isNotBlank() }.joinToString("\n") { line ->
            line.split(',').joinToString(" | ") { it.trim().trim('"') }
        }

    private fun parseJson(text: String): String {
        val parsed = JSONTokener(text).nextValue()
        return when (parsed) {
            is JSONObject -> parsed.toString(2)
            is JSONArray -> parsed.toString(2)
            else -> text
        }
    }

    private fun extractDocx(bytes: ByteArray): String {
        val builder = StringBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xml = zip.readBytes().toString(Charsets.UTF_8)
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(StringReader(xml))
                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        if (eventType == XmlPullParser.START_TAG && parser.name == "w:p") {
                            if (builder.isNotEmpty()) builder.append('\n')
                        } else if (eventType == XmlPullParser.TEXT) {
                            builder.append(parser.text)
                        }
                        eventType = parser.next()
                    }
                    break
                }
                entry = zip.nextEntry
            }
        }
        return builder.toString()
    }

    private fun extractXlsx(bytes: ByteArray): String {
        val sharedStrings = mutableListOf<String>()
        val sheets = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "xl/sharedStrings.xml") {
                    sharedStrings.addAll(parseSharedStrings(zip.readBytes().toString(Charsets.UTF_8)))
                } else if (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                    sheets[name] = zip.readBytes().toString(Charsets.UTF_8)
                }
                entry = zip.nextEntry
            }
        }
        val out = StringBuilder()
        sheets.entries.sortedBy { it.key }.forEach { (sheetName, xml) ->
            out.append("WORKSHEET: ").append(sheetName.substringAfterLast('/')).append('\n')
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            var cellType = ""
            val rowValues = mutableListOf<String>()
            var currentTag = ""
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name
                        if (currentTag == "row") rowValues.clear()
                        if (currentTag == "c") cellType = parser.getAttributeValue(null, "t") ?: ""
                    }
                    XmlPullParser.TEXT -> {
                        if (currentTag == "v" || currentTag == "t") {
                            val rawVal = parser.text
                            val value = if (cellType == "s") {
                                rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: rawVal
                            } else rawVal
                            rowValues.add(value)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "row" && rowValues.isNotEmpty()) {
                            out.append(rowValues.joinToString(" | ")).append('\n')
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }
        return out.toString()
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val strings = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var eventType = parser.eventType
        var current = StringBuilder()
        var insideSi = false
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> if (parser.name == "si") {
                    insideSi = true
                    current = StringBuilder()
                }
                XmlPullParser.TEXT -> if (insideSi) current.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "si") {
                    strings.add(current.toString())
                    insideSi = false
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun extractPdfTextFallback(bytes: ByteArray, filename: String): String {
        val rawText = bytes.toString(Charsets.ISO_8859_1)
        val regex = Regex("\\(([^()]{2,200})\\)\\s*Tj")
        val extracted = regex.findAll(rawText)
            .map { it.groupValues[1].replace("\\n", "\n").replace("\\(", "(").replace("\\)", ")") }
            .joinToString(" ")
            .trim()
        return if (extracted.length >= 20) {
            extracted
        } else {
            "PDF Document: $filename (${bytes.size} bytes). Note: Compressed or scanned PDF streams may contain limited plain-text strings; ask NOVA to analyze available metadata or paste key sections."
        }
    }
}
