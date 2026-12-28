package org.cartavelio.docx2hub

import org.w3c.dom.Document
import java.nio.file.Path
import kotlin.io.path.writeText

/** Original synthetic bidirectional paragraph fixtures, dedicated to the public domain under CC0-1.0. */
object BidiDirectionScenarios {
    private const val CSS = "http://www.w3.org/1996/css"
    private const val XML = "http://www.w3.org/XML/1998/namespace"

    data class Case(
        val name: String,
        val stylesXml: String,
        val bodyXml: String,
        val expectedHubDirection: String,
        val expectedRuleDirections: Map<String, String>,
        val expectedParaDirections: Map<String, String>,
    )

    val cases =
        listOf(
            Case(
                name = "default-style-rtl",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                        <w:pPrDefault><w:pPr/></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="a">
                        <w:name w:val="Normal"/>
                        <w:pPr><w:bidi/></w:pPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="BasedOnNormal">
                        <w:name w:val="Based On Normal"/>
                        <w:basedOn w:val="a"/>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="ChildLtr">
                        <w:name w:val="Child LTR"/>
                        <w:basedOn w:val="a"/>
                        <w:pPr><w:bidi w:val="0"/></w:pPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="ChildOffLtr">
                        <w:name w:val="Child Off LTR"/>
                        <w:basedOn w:val="a"/>
                        <w:pPr><w:bidi w:val="off"/></w:pPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="StandaloneLtr">
                        <w:name w:val="Standalone LTR"/>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p><w:r><w:t>plain-rtl</w:t></w:r></w:p>
                    <w:p><w:pPr><w:bidi w:val="0"/></w:pPr><w:r><w:t>override-ltr</w:t></w:r></w:p>
                    <w:p><w:pPr><w:bidi w:val="off"/></w:pPr><w:r><w:t>override-off-ltr</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="BasedOnNormal"/></w:pPr><w:r><w:t>child-rtl</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="ChildLtr"/></w:pPr><w:r><w:t>child-ltr</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="ChildOffLtr"/></w:pPr><w:r><w:t>child-off-ltr</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="StandaloneLtr"/></w:pPr><w:r><w:t>standalone-ltr</w:t></w:r></w:p>
                    """.trimIndent(),
                expectedHubDirection = "rtl",
                expectedRuleDirections =
                    mapOf(
                        "BasedOnNormal" to "rtl",
                        "ChildLtr" to "ltr",
                        "ChildOffLtr" to "ltr",
                        "StandaloneLtr" to "ltr",
                    ),
                expectedParaDirections =
                    mapOf(
                        "plain-rtl" to "",
                        "override-ltr" to "ltr",
                        "override-off-ltr" to "ltr",
                        "child-rtl" to "",
                        "child-ltr" to "",
                        "child-off-ltr" to "",
                        "standalone-ltr" to "",
                    ),
            ),
            Case(
                name = "doc-defaults-rtl",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:pPrDefault><w:pPr><w:bidi/></w:pPr></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="Standalone">
                        <w:name w:val="Standalone"/>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p><w:r><w:t>plain-default</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="Standalone"/></w:pPr><w:r><w:t>standalone</w:t></w:r></w:p>
                    <w:p><w:pPr><w:bidi w:val="0"/></w:pPr><w:r><w:t>explicit-ltr</w:t></w:r></w:p>
                    """.trimIndent(),
                expectedHubDirection = "rtl",
                expectedRuleDirections = mapOf("Standalone" to ""),
                expectedParaDirections =
                    mapOf(
                        "plain-default" to "",
                        "standalone" to "",
                        "explicit-ltr" to "ltr",
                    ),
            ),
            Case(
                name = "doc-defaults-rtl-normal-ltr",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:pPrDefault><w:pPr><w:bidi/></w:pPr></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                        <w:pPr><w:bidi w:val="off"/></w:pPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="Standalone">
                        <w:name w:val="Standalone"/>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p><w:r><w:t>plain-ltr</w:t></w:r></w:p>
                    <w:p><w:pPr><w:pStyle w:val="Standalone"/></w:pPr><w:r><w:t>standalone-rtl</w:t></w:r></w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedRuleDirections = mapOf("Standalone" to "rtl"),
                expectedParaDirections =
                    mapOf(
                        "plain-ltr" to "",
                        "standalone-rtl" to "",
                    ),
            ),
            Case(
                name = "ltr-normal-with-inline-rtl",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                        <w:pPr><w:bidi w:val="off"/></w:pPr>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:pPr><w:bidi w:val="0"/></w:pPr>
                      <w:r><w:rPr><w:lang w:val="en-US"/></w:rPr><w:t xml:space="preserve">Lead text </w:t></w:r>
                      <w:r><w:rPr><w:rtl w:val="true"/><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr><w:t>שלום</w:t></w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedRuleDirections = emptyMap(),
                expectedParaDirections = mapOf("Lead text שלום" to "ltr"),
            ),
        )

    data class RunExpectation(
        val text: String,
        val expectedLang: String,
        val expectedDirection: String? = null,
    )

    data class RunLanguageCase(
        val name: String,
        val stylesXml: String,
        val bodyXml: String,
        val expectedHubDirection: String,
        val expectedRuleLangs: Map<String, String> = emptyMap(),
        val expectedPhrases: List<RunExpectation>,
        val expectedUnwrappedTexts: List<String> = emptyList(),
    )

    val runLanguageCases =
        listOf(
            RunLanguageCase(
                name = "rtl-default-latin-and-rtl-runs",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                        <w:pPrDefault><w:pPr/></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                        <w:pPr><w:bidi/></w:pPr>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:rPr><w:rtl/></w:rPr><w:t xml:space="preserve">שלום </w:t></w:r>
                      <w:r><w:rPr><w:lang w:eastAsia="en-US" w:bidi="ar-SA"/></w:rPr><w:t>bare-latin</w:t></w:r>
                      <w:r><w:rPr><w:i/><w:lang w:eastAsia="en-US" w:bidi="ar-SA"/></w:rPr><w:t>italic-latin</w:t></w:r>
                      <w:r><w:rPr><w:rtl/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>مرحبا</w:t></w:r>
                    </w:p>
                    <w:p><w:r><w:rPr><w:rtl w:val="0"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>ltr-zero</w:t></w:r></w:p>
                    <w:p><w:r><w:rPr><w:rtl w:val="false"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>ltr-false</w:t></w:r></w:p>
                    <w:p><w:r><w:rPr><w:rtl w:val="off"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>ltr-off</w:t></w:r></w:p>
                    <w:p><w:r><w:rPr><w:rtl w:val="off"/><w:lang w:val="fr-FR" w:bidi="ar-SA"/></w:rPr><w:t>french-off</w:t></w:r></w:p>
                    """.trimIndent(),
                expectedHubDirection = "rtl",
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "italic-latin", expectedLang = ""),
                        RunExpectation(text = "مرحبا", expectedLang = "ar", expectedDirection = "rtl"),
                        RunExpectation(text = "ltr-zero", expectedLang = "", expectedDirection = "ltr"),
                        RunExpectation(text = "ltr-false", expectedLang = "", expectedDirection = "ltr"),
                        RunExpectation(text = "ltr-off", expectedLang = "", expectedDirection = "ltr"),
                        RunExpectation(text = "french-off", expectedLang = "fr", expectedDirection = "ltr"),
                    ),
                expectedUnwrappedTexts = listOf("bare-latin"),
            ),
            RunLanguageCase(
                name = "rtl-paragraph-and-character-style-scoping",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                        <w:pPrDefault><w:pPr/></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="RtlNote">
                        <w:name w:val="RTL Note"/>
                        <w:basedOn w:val="Normal"/>
                        <w:pPr><w:bidi/></w:pPr>
                        <w:rPr><w:lang w:bidi="he-IL"/></w:rPr>
                      </w:style>
                      <w:style w:type="character" w:styleId="RtlSpan">
                        <w:name w:val="RTL Span"/>
                        <w:rPr><w:rtl/></w:rPr>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:pPr><w:pStyle w:val="RtlNote"/></w:pPr>
                      <w:r><w:t>rtl-note-para</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:bidi/></w:pPr>
                      <w:r><w:rPr><w:i/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>latin-in-rtl-para</w:t></w:r>
                      <w:r><w:rPr><w:rtl/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>عربي</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:r><w:rPr><w:rStyle w:val="RtlSpan"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>styled-rtl</w:t></w:r>
                      <w:r><w:rPr><w:rStyle w:val="RtlSpan"/><w:rtl w:val="0"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>styled-rtl-off</w:t></w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedRuleLangs = mapOf("RtlNote" to "he"),
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "latin-in-rtl-para", expectedLang = ""),
                        RunExpectation(text = "عربي", expectedLang = "ar"),
                        RunExpectation(text = "styled-rtl", expectedLang = "ar"),
                        RunExpectation(text = "styled-rtl-off", expectedLang = "", expectedDirection = "ltr"),
                    ),
            ),
        )

    fun verify(
        case: SaxonCase,
        scenario: Case,
    ) {
        val doc = runPipeline(case, scenario.stylesXml, scenario.bodyXml)
        verifyDocument(doc, scenario)
    }

    fun verifyRunLanguage(
        case: SaxonCase,
        scenario: RunLanguageCase,
    ) {
        val doc = runPipeline(case, scenario.stylesXml, scenario.bodyXml)
        val hub = doc.documentElement
        val hubDir = hub.getAttributeNS(CSS, "direction")
        check(hubDir == scenario.expectedHubDirection) {
            "${scenario.name}: expected hub css:direction='${scenario.expectedHubDirection}', got '$hubDir'"
        }
        val elements = Xml.elements(doc)
        val rules =
            elements
                .filter { it.namespaceURI == CSS && it.localName == "rule" }
                .associateBy { it.getAttribute("name") }
        for ((ruleName, expectedLang) in scenario.expectedRuleLangs) {
            val rule = requireNotNull(rules[ruleName]) { "${scenario.name}: missing css:rule '$ruleName'" }
            val actual = rule.getAttributeNS(XML, "lang")
            check(actual == expectedLang) {
                "${scenario.name}: rule '$ruleName' expected xml:lang='$expectedLang', got '$actual'"
            }
        }
        val phrases = elements.filter { it.namespaceURI == Xml.DOCBOOK && it.localName == "phrase" }
        for (expected in scenario.expectedPhrases) {
            val phrase =
                requireNotNull(phrases.singleOrNull { it.textContent == expected.text }) {
                    "${scenario.name}: missing phrase '${expected.text}'"
                }
            val actualLang = phrase.getAttributeNS(XML, "lang")
            check(actualLang == expected.expectedLang) {
                "${scenario.name}: phrase '${expected.text}' expected xml:lang='${expected.expectedLang}', " +
                    "got '$actualLang'"
            }
            expected.expectedDirection?.let { expectedDir ->
                val actualDir = phrase.getAttributeNS(CSS, "direction")
                check(actualDir == expectedDir) {
                    "${scenario.name}: phrase '${expected.text}' expected css:direction='$expectedDir', " +
                        "got '$actualDir'"
                }
            }
        }
        for (unwrapped in scenario.expectedUnwrappedTexts) {
            val wrapped = phrases.filter { unwrapped in it.textContent }
            check(wrapped.isEmpty()) {
                "${scenario.name}: text '$unwrapped' should not be wrapped in phrase, found " +
                    wrapped.map { it.getAttributeNS(XML, "lang") }
            }
            check(unwrapped in hub.textContent) {
                "${scenario.name}: unwrapped text '$unwrapped' missing from document"
            }
        }
    }

    private fun runPipeline(
        case: SaxonCase,
        stylesXml: String,
        bodyXml: String,
    ): Document {
        val input = writePackage(case.directory.resolve("package"), stylesXml, bodyXml)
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
        return Xml.parse(output)
    }

    private fun verifyDocument(
        doc: Document,
        scenario: Case,
    ) {
        val hub = doc.documentElement
        val hubDir = hub.getAttributeNS(CSS, "direction")
        check(hubDir == scenario.expectedHubDirection) {
            "${scenario.name}: expected hub css:direction='${scenario.expectedHubDirection}', got '$hubDir'"
        }
        val elements = Xml.elements(doc)
        val rules =
            elements
                .filter { it.namespaceURI == CSS && it.localName == "rule" }
                .associateBy { it.getAttribute("name") }
        for ((ruleName, expectedDir) in scenario.expectedRuleDirections) {
            val rule = requireNotNull(rules[ruleName]) { "${scenario.name}: missing css:rule '$ruleName'" }
            val actual = rule.getAttributeNS(CSS, "direction")
            check(actual == expectedDir) {
                "${scenario.name}: rule '$ruleName' expected css:direction='$expectedDir', got '$actual'"
            }
        }
        val paras = elements.filter { it.namespaceURI == Xml.DOCBOOK && it.localName == "para" }
        for ((text, expectedDir) in scenario.expectedParaDirections) {
            val para = paras.single { it.textContent == text }
            val actual = para.getAttributeNS(CSS, "direction")
            check(actual == expectedDir) {
                "${scenario.name}: para '$text' expected css:direction='$expectedDir', got '$actual'"
            }
        }
        if (scenario.name == "ltr-normal-with-inline-rtl") {
            val inline =
                elements.single {
                    it.namespaceURI == Xml.DOCBOOK && it.localName == "phrase" && it.textContent == "שלום"
                }
            check(inline.getAttributeNS(CSS, "direction") == "rtl") { "Inline RTL run lost css:direction='rtl'" }
            check(inline.getAttributeNS(XML, "lang") == "he") { "Inline RTL run lost xml:lang='he'" }
        }
    }

    private fun writePackage(
        root: Path,
        stylesXml: String,
        bodyXml: String,
    ): Path {
        val input = Fixtures.packageDocument(root)
        root.resolve("word/styles.xml").writeText(stylesXml)
        input.writeText("<w:document xmlns:w=\"${Xml.WORD}\"><w:body>$bodyXml</w:body></w:document>")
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
