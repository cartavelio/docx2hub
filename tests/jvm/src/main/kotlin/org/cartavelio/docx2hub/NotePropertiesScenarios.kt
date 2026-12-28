package org.cartavelio.docx2hub

import org.w3c.dom.Document
import java.nio.file.Path
import kotlin.io.path.writeText

/** Original synthetic footnote/endnote property fixtures, dedicated to the public domain under CC0-1.0. */
object NotePropertiesScenarios {
    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/"

    data class Case(
        val name: String,
        val settingsXml: String,
        val bodyXml: String,
        val footnotesXml: String,
        val endnotesXml: String,
        val expectedFootnoteIds: List<String>,
        val expectedEndnoteIds: List<String>,
        val expectedSettings: Map<String, String>,
    )

    val cases =
        listOf(
            Case(
                name = "default-endnote-lower-roman",
                settingsXml = "<w:settings xmlns:w=\"${Xml.WORD}\"/>",
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:t>Body</w:t></w:r>
                      <w:r><w:footnoteReference w:id="1"/></w:r>
                      <w:r><w:endnoteReference w:id="1"/></w:r>
                      <w:r><w:footnoteReference w:id="2"/></w:r>
                      <w:r><w:endnoteReference w:id="2"/></w:r>
                    </w:p>
                    """.trimIndent(),
                footnotesXml = notePart("footnote", listOf(1 to "First footnote.", 2 to "Second footnote.")),
                endnotesXml = notePart("endnote", listOf(1 to "First endnote.", 2 to "Second endnote.")),
                expectedFootnoteIds = listOf("1", "2"),
                expectedEndnoteIds = listOf("i", "ii"),
                expectedSettings = emptyMap(),
            ),
            Case(
                name = "document-endnote-and-footnote-settings",
                settingsXml =
                    """
                    <w:settings xmlns:w="${Xml.WORD}">
                      <w:footnotePr>
                        <w:pos w:val="beneathText"/>
                        <w:numFmt w:val="lowerLetter"/>
                        <w:numStart w:val="2"/>
                        <w:numRestart w:val="eachSect"/>
                      </w:footnotePr>
                      <w:endnotePr>
                        <w:pos w:val="sectEnd"/>
                        <w:numFmt w:val="upperRoman"/>
                        <w:numStart w:val="3"/>
                        <w:numRestart w:val="continuous"/>
                      </w:endnotePr>
                    </w:settings>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:t>Body</w:t></w:r>
                      <w:r><w:footnoteReference w:id="1"/></w:r>
                      <w:r><w:endnoteReference w:id="1"/></w:r>
                      <w:r><w:endnoteReference w:id="2"/></w:r>
                    </w:p>
                    """.trimIndent(),
                footnotesXml = notePart("footnote", listOf(1 to "Alpha footnote.")),
                endnotesXml = notePart("endnote", listOf(1 to "Roman endnote one.", 2 to "Roman endnote two.")),
                expectedFootnoteIds = listOf("1"),
                expectedEndnoteIds = listOf("III", "IV"),
                expectedSettings =
                    mapOf(
                        "footnote-pos" to "beneathText",
                        "footnote-numFmt" to "lowerLetter",
                        "footnote-numStart" to "2",
                        "footnote-numRestart" to "eachSect",
                        "endnote-pos" to "sectEnd",
                        "endnote-numFmt" to "upperRoman",
                        "endnote-numStart" to "3",
                        "endnote-numRestart" to "continuous",
                    ),
            ),
            Case(
                name = "section-endnote-pr-override",
                settingsXml =
                    """
                    <w:settings xmlns:w="${Xml.WORD}">
                      <w:endnotePr><w:pos w:val="sectEnd"/></w:endnotePr>
                    </w:settings>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:pPr><w:sectPr><w:pgSz w:w="12240" w:h="15840"/></w:sectPr></w:pPr>
                      <w:r><w:t>Sec1</w:t></w:r>
                      <w:r><w:endnoteReference w:id="1"/></w:r>
                      <w:r><w:endnoteReference w:id="2"/></w:r>
                    </w:p>
                    <w:p>
                      <w:r><w:t>Sec2</w:t></w:r>
                      <w:r><w:endnoteReference w:id="3"/></w:r>
                    </w:p>
                    <w:sectPr>
                      <w:pgSz w:w="12240" w:h="15840"/>
                      <w:endnotePr>
                        <w:numFmt w:val="decimal"/>
                        <w:numRestart w:val="eachSect"/>
                      </w:endnotePr>
                    </w:sectPr>
                    """.trimIndent(),
                footnotesXml = notePart("footnote", emptyList()),
                endnotesXml = notePart("endnote", listOf(1 to "Sec1 en1.", 2 to "Sec1 en2.", 3 to "Sec2 en1.")),
                expectedFootnoteIds = emptyList(),
                expectedEndnoteIds = listOf("i", "ii", "1"),
                expectedSettings = mapOf("endnote-pos" to "sectEnd"),
            ),
        )

    fun verify(
        case: SaxonCase,
        scenario: Case,
    ) {
        val input = writePackage(case.directory.resolve("package"), scenario)
        val (output, log) =
            case.execute(
                Transform(
                    pipeline(case),
                    input,
                    options =
                        case.sourceOptions(input) +
                            listOf(
                                "base-dir=${input.parent.toUri()}",
                                "collection-uri=${case.environment.evidence.toUri()}?select=catalog.xml",
                                "debug=no",
                            ),
                ),
            )
        check("FODC0002" !in log) { "Importer fixture failed to load input collection: $log" }
        verifyDocument(Xml.parse(output), scenario)
    }

    private fun verifyDocument(
        doc: Document,
        scenario: Case,
    ) {
        val elements = Xml.elements(doc)
        check(elements.none { it.namespaceURI == Xml.WORD && it.localName == "endnotePr" }) {
            "${scenario.name}: raw w:endnotePr leaked into Hub body"
        }
        val notes = elements.filter { it.namespaceURI == Xml.DOCBOOK && it.localName == "footnote" }
        val fnIds =
            notes
                .filter { it.getAttribute("role") != "endnote" }
                .map { identifier(it) }
        val enIds =
            notes
                .filter { it.getAttribute("role") == "endnote" }
                .map { identifier(it) }
        check(fnIds == scenario.expectedFootnoteIds) {
            "${scenario.name}: expected footnote identifiers ${scenario.expectedFootnoteIds}, got $fnIds"
        }
        check(enIds == scenario.expectedEndnoteIds) {
            "${scenario.name}: expected endnote identifiers ${scenario.expectedEndnoteIds}, got $enIds"
        }
        val settingsSet =
            elements.firstOrNull {
                it.namespaceURI == Xml.DOCBOOK &&
                    it.localName == "keywordset" &&
                    it.getAttribute("role") == "docx2hub:note-settings"
            }
        if (scenario.expectedSettings.isEmpty()) {
            check(settingsSet == null) { "${scenario.name}: unexpected docx2hub:note-settings keywordset" }
        } else {
            val actualSettings =
                requireNotNull(settingsSet) { "${scenario.name}: missing docx2hub:note-settings keywordset" }
                    .let { set ->
                        (0 until set.childNodes.length)
                            .map { set.childNodes.item(it) }
                            .filterIsInstance<org.w3c.dom.Element>()
                            .associate { it.getAttribute("role") to it.textContent }
                    }
            for ((k, v) in scenario.expectedSettings) {
                check(actualSettings[k] == v) {
                    "${scenario.name}: expected note setting $k='$v', got '${actualSettings[k]}' (all=$actualSettings)"
                }
            }
        }
    }

    private fun identifier(note: org.w3c.dom.Element): String {
        val phrases = note.getElementsByTagNameNS(Xml.DOCBOOK, "phrase")
        for (i in 0 until phrases.length) {
            val phrase = phrases.item(i) as org.w3c.dom.Element
            if (phrase.getAttribute("role") == "hub:identifier") return phrase.textContent.trim()
        }
        return ""
    }

    private fun notePart(
        kind: String,
        items: List<Pair<Int, String>>,
    ): String {
        val body =
            items.joinToString("") { (id, text) ->
                "<w:$kind w:id=\"$id\"><w:p><w:r><w:${kind}Ref/></w:r>" +
                    "<w:r><w:t xml:space=\"preserve\"> ${Xml.escape(text)}</w:t></w:r></w:p></w:$kind>"
            }
        return "<w:${kind}s xmlns:w=\"${Xml.WORD}\">$body</w:${kind}s>"
    }

    private fun writePackage(
        root: Path,
        scenario: Case,
    ): Path {
        val input = Fixtures.packageDocument(root)
        root.resolve("word/settings.xml").writeText(scenario.settingsXml)
        input.writeText("<w:document xmlns:w=\"${Xml.WORD}\"><w:body>${scenario.bodyXml}</w:body></w:document>")
        root.resolve("word/footnotes.xml").writeText(scenario.footnotesXml)
        root.resolve("word/endnotes.xml").writeText(scenario.endnotesXml)
        root.resolve("word/_rels/document.xml.rels").writeText(
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                listOf("footnotes", "endnotes").joinToString("") {
                    "<Relationship Id=\"$it\" Type=\"$REL$it\" Target=\"$it.xml\"/>"
                } + "</Relationships>",
        )
        return input
    }

    private fun pipeline(case: SaxonCase): Path {
        val modes =
            listOf(
                "insert-xpath",
                "insert-doc-defaults",
                "d:resolve-tblBorders",
                "d:add-props",
                "d:props2atts",
                "d:remove-redundant-run-atts",
                "d:join-instrText-runs",
                "d:field-functions",
                "wml-to-dbk",
                "d:join-runs",
            )
        val stages =
            modes.mapIndexed { index, mode ->
                val source = if (index == 0) "." else "\$stage${index - 1}"
                "<xsl:variable name=\"stage$index\"><xsl:document>" +
                    "<xsl:apply-templates select=\"$source\" mode=\"$mode\"/>" +
                    "</xsl:document></xsl:variable>"
            }
        return case.wrapper(
            "<xsl:template match=\"/\">${stages.joinToString("")}" +
                "<xsl:sequence select=\"\$stage${modes.lastIndex}\"/></xsl:template>",
        )
    }
}
