package com.torjanan.tjchatt

import com.torjanan.tjchatt.core.DocumentParserHelper
import com.torjanan.tjchatt.data.repository.AiAssistantRepository
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DocumentParserUnitTest {

    @Test
    fun resolveSupportedDocExtension_recognizesPdfDocxXlsxPptx() {
        assertEquals("pdf", DocumentParserHelper.resolveSupportedDocExtension("Quarterly_Report.PDF", ""))
        assertEquals(
            "docx",
            DocumentParserHelper.resolveSupportedDocExtension(
                "document",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )
        assertEquals(
            "xlsx",
            DocumentParserHelper.resolveSupportedDocExtension("Budget.xlsx", "")
        )
        assertEquals(
            "pptx",
            DocumentParserHelper.resolveSupportedDocExtension("PitchDeck.pptx", "")
        )
        assertNull(DocumentParserHelper.resolveSupportedDocExtension("archive.zip", "application/zip"))
    }

    @Test
    fun parseDocxBytes_extractsParagraphsAndTablesCleanly() {
        val docXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>TJ CHATT Roadmap</w:t></w:r></w:p>
                <w:p><w:r><w:t>Launch Live AI voice &amp; document intelligence.</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()
        val zip = buildZipBytes(mapOf("word/document.xml" to docXml))
        val extracted = DocumentParserHelper.parseDocxBytes(zip)
        assertTrue(extracted.contains("TJ CHATT Roadmap"))
        assertTrue(extracted.contains("Launch Live AI voice & document intelligence."))

        val uploaded = DocumentParserHelper.prepareUploadedDoc(
            uriString = "content://docs/1",
            fileName = "Roadmap.docx",
            mimeType = "",
            extension = "docx",
            rawBytes = zip
        )
        assertEquals("text/plain", uploaded.sendMimeType)
        assertTrue(String(uploaded.inlineBytes, StandardCharsets.UTF_8).contains("TJ CHATT Roadmap"))
    }

    @Test
    fun parseXlsxBytes_resolvesSharedStringsAndNumericCells() {
        val workbookXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheets><sheet name="Revenue" sheetId="1" r:id="rId1" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"/></sheets>
            </workbook>
        """.trimIndent()
        val sharedXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="2" uniqueCount="2">
              <si><t>Region</t></si>
              <si><t>North America</t></si>
            </sst>
        """.trimIndent()
        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="inlineStr"><is><t>Sales</t></is></c></row>
                <row r="2"><c r="A2" t="s"><v>1</v></c><c r="B2"><v>42500</v></c></row>
              </sheetData>
            </worksheet>
        """.trimIndent()

        val zip = buildZipBytes(
            mapOf(
                "xl/workbook.xml" to workbookXml,
                "xl/sharedStrings.xml" to sharedXml,
                "xl/worksheets/sheet1.xml" to sheetXml
            )
        )
        val extracted = DocumentParserHelper.parseXlsxBytes(zip)
        assertTrue(extracted.contains("=== Revenue ==="))
        assertTrue(extracted.contains("A1=Region | B1=Sales"))
        assertTrue(extracted.contains("A2=North America | B2=42500"))
    }

    @Test
    fun parsePptxBytes_ordersSlidesNumerically() {
        val slide1 = """<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Intro Slide</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>"""
        val slide2 = """<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Growth Metrics</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>"""
        val slide10 = """<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Closing Summary</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>"""

        val zip = buildZipBytes(
            mapOf(
                "ppt/slides/slide10.xml" to slide10,
                "ppt/slides/slide2.xml" to slide2,
                "ppt/slides/slide1.xml" to slide1
            )
        )
        val extracted = DocumentParserHelper.parsePptxBytes(zip)
        val idx1 = extracted.indexOf("--- Slide 1 ---")
        val idx2 = extracted.indexOf("--- Slide 2 ---")
        val idx10 = extracted.indexOf("--- Slide 10 ---")
        assertTrue(idx1 in 0 until idx2)
        assertTrue(idx2 < idx10)
        assertTrue(extracted.contains("Growth Metrics"))
        assertTrue(extracted.contains("Closing Summary"))
    }

    @Test
    fun parseExtractedDocDataJson_parsesStructuredSchemaFields() {
        val json = """
            {
              "documentTitle": "Q4 Launch Plan",
              "documentType": "Report",
              "executiveSummary": "Covers Live AI launch milestones.",
              "keyPoints": ["Real-time voice shipped", "Docs analyzer live"],
              "entitiesAndMetrics": [{"label": "Target Date", "value": "December 2026"}],
              "actionItems": ["Verify production APK"]
            }
        """.trimIndent()
        val parsed = AiAssistantRepository.parseExtractedDocDataJson(json)
        assertEquals("Q4 Launch Plan", parsed.documentTitle)
        assertEquals("Report", parsed.documentType)
        assertEquals(2, parsed.keyPoints.size)
        assertEquals("Target Date", parsed.entitiesAndMetrics.first().label)
        assertEquals("December 2026", parsed.entitiesAndMetrics.first().value)
        assertEquals(listOf("Verify production APK"), parsed.actionItems)
    }

    private fun buildZipBytes(entries: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, xml) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(xml.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    @Test
    fun nakliDocx_hazaronEntries_foranError() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            repeat(2100) { i ->
                zip.putNextEntry(ZipEntry("junk/$i.txt"))
                zip.write("x".toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            DocumentParserHelper.parseDocxBytes(out.toByteArray())
        }
    }
}
