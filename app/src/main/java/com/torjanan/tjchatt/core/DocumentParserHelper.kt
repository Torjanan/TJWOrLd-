package com.torjanan.tjchatt.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.NodeList

/**
 * Represents a user-selected document ready for grounded Gemini analysis via Firebase AI Logic.
 */
data class UploadedDocFile(
    val uriString: String,
    val fileName: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val inlineBytes: ByteArray,
    val sendMimeType: String,
    val previewNote: String
) {
    val formattedSize: String
        get() = DocumentParserHelper.formatFileSize(sizeBytes)
}

/**
 * Zero-permission SAF document reader & safe Office OpenXML (.docx, .xlsx, .pptx) text extractor.
 * PDFs are passed as native `application/pdf` inline bytes; Office ZIP-XML documents are extracted
 * on-device into structured UTF-8 text bytes (`text/plain`) so Firebase AI Logic analyzes all
 * four formats reliably without third-party dependencies or broad storage permissions.
 */
object DocumentParserHelper {
    const val MAX_RAW_FILE_BYTES = 12L * 1024L * 1024L // inline payload cap incl. base64 inflation
    private const val MAX_EXTRACTED_TEXT_BYTES = 420_000
    private val SLIDE_INDEX_REGEX = Regex("ppt/slides/slide(\\d+)\\.xml$")
    private val SHEET_INDEX_REGEX = Regex("xl/worksheets/sheet(\\d+)\\.xml$")
    private val HEADER_FOOTER_REGEX = Regex("word/(?:header|footer)\\d*\\.xml$")

    val SUPPORTED_PICKER_MIME_TYPES = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    )

    fun loadFromUri(context: Context, uri: Uri): UploadedDocFile {
        val resolver = context.contentResolver
        var displayName = ""
        var reportedSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx).orEmpty()
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

        if (displayName.isBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "document" } ?: "document"
        }

        val mimeType = resolver.getType(uri).orEmpty().lowercase(Locale.US)
        val extension = resolveSupportedDocExtension(displayName, mimeType)
            ?: throw IllegalArgumentException(
                "Unsupported file format. Please choose a PDF (.pdf), Word (.docx), Excel (.xlsx), or PowerPoint (.pptx) file."
            )

        if (reportedSize > MAX_RAW_FILE_BYTES) {
            throw IllegalArgumentException(
                "File is too large (${formatFileSize(reportedSize)}). Please choose a document under 18 MB."
            )
        }

        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            readBoundedBytes(stream, MAX_RAW_FILE_BYTES)
        } ?: throw IllegalStateException("Unable to open the selected file. Please try selecting it again.")

        if (rawBytes.isEmpty()) {
            throw IllegalArgumentException("The selected file is empty.")
        }

        return prepareUploadedDoc(
            uriString = uri.toString(),
            fileName = displayName,
            mimeType = mimeType,
            extension = extension,
            rawBytes = rawBytes
        )
    }

    internal fun prepareUploadedDoc(
        uriString: String,
        fileName: String,
        mimeType: String,
        extension: String,
        rawBytes: ByteArray
    ): UploadedDocFile {
        val (inlineBytes, sendMimeType, previewNote) = when (extension) {
            "pdf" -> Triple(
                rawBytes,
                "application/pdf",
                "PDF loaded natively for full visual & text analysis"
            )
            "docx" -> {
                val text = parseDocxBytes(rawBytes)
                val bytes = capUtf8Bytes(text)
                Triple(
                    bytes,
                    "text/plain",
                    "Word document text extracted (${text.lineSequence().count()} lines)"
                )
            }
            "xlsx" -> {
                val text = parseXlsxBytes(rawBytes)
                val bytes = capUtf8Bytes(text)
                Triple(
                    bytes,
                    "text/plain",
                    "Spreadsheet rows extracted (${text.lineSequence().count()} lines)"
                )
            }
            "pptx" -> {
                val text = parsePptxBytes(rawBytes)
                val bytes = capUtf8Bytes(text)
                Triple(
                    bytes,
                    "text/plain",
                    "PowerPoint slides extracted (${text.lineSequence().count()} lines)"
                )
            }
            else -> throw IllegalArgumentException("Unsupported format: .$extension")
        }

        return UploadedDocFile(
            uriString = uriString,
            fileName = fileName,
            mimeType = mimeType.ifBlank { defaultMimeForExtension(extension) },
            extension = extension,
            sizeBytes = rawBytes.size.toLong(),
            inlineBytes = inlineBytes,
            sendMimeType = sendMimeType,
            previewNote = previewNote
        )
    }

    fun resolveSupportedDocExtension(fileName: String, mimeType: String): String? {
        val lowerName = fileName.lowercase(Locale.US).trim()
        return when {
            lowerName.endsWith(".pdf") || mimeType == "application/pdf" -> "pdf"
            lowerName.endsWith(".docx") ||
                mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            lowerName.endsWith(".xlsx") ||
                mimeType == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
            lowerName.endsWith(".pptx") ||
                mimeType == "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "pptx"
            else -> null
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun parseDocxBytes(rawBytes: ByteArray): String {
        val entries = unzipXmlEntries(rawBytes) { name ->
            name == "word/document.xml" || HEADER_FOOTER_REGEX.matches(name)
        }
        val sb = StringBuilder()
        entries["word/document.xml"]?.let { docBytes ->
            extractDocxXmlText(docBytes, sb)
        }
        entries.keys
            .filter { it != "word/document.xml" }
            .sorted()
            .forEach { entryName ->
                entries[entryName]?.let { extraBytes ->
                    val section = StringBuilder()
                    extractDocxXmlText(extraBytes, section)
                    if (section.isNotBlank()) {
                        sb.append('\n').append("--- ").append(entryName.substringAfterLast('/')).append(" ---\n")
                        sb.append(section)
                    }
                }
            }
        val result = sb.toString().trim()
        if (result.isBlank()) {
            throw IllegalArgumentException("Could not find readable text inside this Word (.docx) file.")
        }
        return result
    }

    fun parseXlsxBytes(rawBytes: ByteArray): String {
        val entries = unzipXmlEntries(rawBytes) { name ->
            name == "xl/sharedStrings.xml" ||
                name == "xl/workbook.xml" ||
                SHEET_INDEX_REGEX.matches(name)
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetNames = entries["xl/workbook.xml"]?.let { parseWorkbookSheetNames(it) } ?: emptyList()

        val sheetEntries = entries.entries
            .mapNotNull { (name, bytes) ->
                val match = SHEET_INDEX_REGEX.find(name) ?: return@mapNotNull null
                val index = match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
                index to bytes
            }
            .sortedBy { it.first }

        if (sheetEntries.isEmpty()) {
            throw IllegalArgumentException("Could not find worksheet data inside this Excel (.xlsx) file.")
        }

        val sb = StringBuilder()
        sheetEntries.forEach { (sheetNum, bytes) ->
            val label = sheetNames.getOrNull(sheetNum - 1)?.takeIf { it.isNotBlank() } ?: "Sheet $sheetNum"
            sb.append("=== ").append(label).append(" ===\n")
            extractSheetRows(bytes, sharedStrings, sb)
            sb.append('\n')
        }
        val result = sb.toString().trim()
        if (result.isBlank()) {
            throw IllegalArgumentException("The selected Excel (.xlsx) workbook has no readable cell values.")
        }
        return result
    }

    fun parsePptxBytes(rawBytes: ByteArray): String {
        val entries = unzipXmlEntries(rawBytes) { name ->
            SLIDE_INDEX_REGEX.matches(name)
        }
        val slides = entries.entries
            .mapNotNull { (name, bytes) ->
                val match = SLIDE_INDEX_REGEX.find(name) ?: return@mapNotNull null
                val index = match.groupValues[1].toIntOrNull() ?: Int.MAX_VALUE
                index to bytes
            }
            .sortedBy { it.first }

        if (slides.isEmpty()) {
            throw IllegalArgumentException("Could not find slides inside this PowerPoint (.pptx) presentation.")
        }

        val sb = StringBuilder()
        slides.forEach { (slideNumber, bytes) ->
            val slideText = extractPptxSlideText(bytes)
            if (slideText.isNotBlank()) {
                sb.append("--- Slide ").append(slideNumber).append(" ---\n")
                sb.append(slideText).append("\n\n")
            }
        }
        val result = sb.toString().trim()
        if (result.isBlank()) {
            throw IllegalArgumentException("Could not find readable text inside this PowerPoint (.pptx) file.")
        }
        return result
    }

    private fun defaultMimeForExtension(ext: String): String = when (ext) {
        "pdf" -> "application/pdf"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        else -> "application/octet-stream"
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("File exceeds maximum 18 MB analysis limit.")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun capUtf8Bytes(text: String): ByteArray {
        val full = text.toByteArray(StandardCharsets.UTF_8)
        if (full.size <= MAX_EXTRACTED_TEXT_BYTES) return full
        val trimmed = text.take(MAX_EXTRACTED_TEXT_BYTES / 2) +
            "\n\n[Note: Document truncated cleanly at extracted text limit.]"
        return trimmed.toByteArray(StandardCharsets.UTF_8)
    }

    private fun unzipXmlEntries(
        rawBytes: ByteArray,
        predicate: (String) -> Boolean
    ): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        // Zip-bomb lock: entries ki tadaad aur kul khula size dono cap,
        // warna 50 slides x 6MB memory phula kar crash kar sakta tha.
        var totalUnzipped = 0L
        var totalEntries = 0
        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                // Nakli document lock: ghair-matching entries bhi gino,
                // warna lakhon chhoti entries CPU/battery kha jati theen.
                totalEntries++
                if (totalEntries > 2000) {
                    throw IllegalArgumentException(
                        "Ye file asal document nahi lagti (bohat zyada hisse hain)."
                    )
                }
                if (result.size >= 100 || totalUnzipped > 30L * 1024L * 1024L) break
                if (!entry.isDirectory && predicate(entry.name)) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(4096)
                    var entryBytes = 0L
                    while (true) {
                        val r = zis.read(buf)
                        if (r <= 0) break
                        entryBytes += r
                        totalUnzipped += r
                        if (entryBytes > 6L * 1024L * 1024L) break
                        if (totalUnzipped > 30L * 1024L * 1024L) break
                        out.write(buf, 0, r)
                    }
                    result[entry.name] = out.toByteArray()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result
    }

    private fun parseXmlDocument(xmlBytes: ByteArray): org.w3c.dom.Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            isExpandEntityReferences = false
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
    }

    private fun extractDocxXmlText(xmlBytes: ByteArray, sb: StringBuilder) {
        val doc = parseXmlDocument(xmlBytes)
        val paragraphs = doc.getElementsByTagNameNS("*", "p")
        for (i in 0 until paragraphs.length) {
            val pNode = paragraphs.item(i) as? Element ?: continue
            val line = buildString {
                collectDocxParagraphText(pNode, this)
            }.trim()
            if (line.isNotEmpty()) {
                sb.append(line).append('\n')
            }
        }
    }

    private fun collectDocxParagraphText(node: Node, out: StringBuilder) {
        val children: NodeList = node.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            val local = child.localName ?: child.nodeName.substringAfter(':')
            when (local) {
                "t" -> out.append(child.textContent.orEmpty())
                "tab" -> out.append('\t')
                "br", "cr" -> out.append('\n')
                else -> if (child.hasChildNodes()) collectDocxParagraphText(child, out)
            }
        }
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = parseXmlDocument(xmlBytes)
        val sis = doc.getElementsByTagNameNS("*", "si")
        val list = ArrayList<String>(sis.length)
        for (i in 0 until sis.length) {
            val si = sis.item(i)
            val textParts = (si as? Element)?.getElementsByTagNameNS("*", "t")
            val combined = buildString {
                if (textParts != null) {
                    for (j in 0 until textParts.length) {
                        append(textParts.item(j).textContent.orEmpty())
                    }
                }
            }
            list.add(combined)
        }
        return list
    }

    private fun parseWorkbookSheetNames(xmlBytes: ByteArray): List<String> {
        val doc = parseXmlDocument(xmlBytes)
        val sheets = doc.getElementsByTagNameNS("*", "sheet")
        val names = ArrayList<String>(sheets.length)
        for (i in 0 until sheets.length) {
            val el = sheets.item(i) as? Element ?: continue
            names.add(el.getAttribute("name"))
        }
        return names
    }

    private fun extractSheetRows(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        sb: StringBuilder
    ) {
        val doc = parseXmlDocument(xmlBytes)
        val rows = doc.getElementsByTagNameNS("*", "row")
        for (i in 0 until rows.length) {
            val rowEl = rows.item(i) as? Element ?: continue
            val cells = rowEl.getElementsByTagNameNS("*", "c")
            val values = ArrayList<String>(cells.length)
            for (c in 0 until cells.length) {
                val cellEl = cells.item(c) as? Element ?: continue
                val cellType = cellEl.getAttribute("t")
                val ref = cellEl.getAttribute("r")
                val cellValue = when (cellType) {
                    "s" -> {
                        val rawIdx = firstChildText(cellEl, "v").trim().toIntOrNull()
                        if (rawIdx != null && rawIdx in sharedStrings.indices) sharedStrings[rawIdx] else ""
                    }
                    "inlineStr" -> {
                        val ts = cellEl.getElementsByTagNameNS("*", "t")
                        buildString {
                            for (k in 0 until ts.length) append(ts.item(k).textContent.orEmpty())
                        }
                    }
                    else -> firstChildText(cellEl, "v")
                }.trim()
                if (cellValue.isNotEmpty()) {
                    values.add(if (ref.isNotBlank()) "$ref=$cellValue" else cellValue)
                }
            }
            if (values.isNotEmpty()) {
                val rowNum = rowEl.getAttribute("r").ifBlank { "${i + 1}" }
                sb.append("Row ").append(rowNum).append(": ")
                    .append(values.joinToString(" | ")).append('\n')
            }
        }
    }

    private fun firstChildText(parent: Element, localName: String): String {
        val nodes = parent.getElementsByTagNameNS("*", localName)
        return if (nodes.length > 0) nodes.item(0).textContent.orEmpty() else ""
    }

    private fun extractPptxSlideText(xmlBytes: ByteArray): String {
        val doc = parseXmlDocument(xmlBytes)
        val paragraphs = doc.getElementsByTagNameNS("*", "p")
        val lines = ArrayList<String>()
        for (i in 0 until paragraphs.length) {
            val pEl = paragraphs.item(i) as? Element ?: continue
            val texts = pEl.getElementsByTagNameNS("*", "t")
            val line = buildString {
                for (j in 0 until texts.length) {
                    append(texts.item(j).textContent.orEmpty())
                }
            }.trim()
            if (line.isNotEmpty()) {
                lines.add(line)
            }
        }
        return lines.joinToString("\n")
    }
}
