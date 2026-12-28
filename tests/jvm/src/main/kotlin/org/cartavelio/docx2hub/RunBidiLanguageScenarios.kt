package org.cartavelio.docx2hub

import org.w3c.dom.Document
import java.nio.file.Path
import kotlin.io.path.writeText

/** Original synthetic run-level bidi language fixtures, dedicated to the public domain under CC0-1.0. */
object RunBidiLanguageScenarios {
    private const val CSS = "http://www.w3.org/1996/css"
    private const val XML = "http://www.w3.org/XML/1998/namespace"
    private const val VML = "urn:schemas-microsoft-com:vml"

    data class RunExpectation(
        val text: String,
        val expectedLang: String,
        val expectedDirection: String? = null,
    )

    data class Case(
        val name: String,
        val stylesXml: String,
        val bodyXml: String,
        val expectedHubDirection: String,
        val expectedRuleLangs: Map<String, String> = emptyMap(),
        val expectedPhrases: List<RunExpectation>,
        val expectedUnwrappedTexts: List<String> = emptyList(),
    )

    val cases =
        listOf(
            Case(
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
            Case(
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
            Case(
                name = "paragraph-style-and-basedon-rtl-inheritance",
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
                      <w:style w:type="paragraph" w:styleId="RtlParaOwn">
                        <w:name w:val="RTL Para Own"/>
                        <w:rPr><w:rtl/></w:rPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="RtlParaChild">
                        <w:name w:val="RTL Para Child"/>
                        <w:basedOn w:val="RtlParaOwn"/>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="RtlParaChildOff">
                        <w:name w:val="RTL Para Child Off"/>
                        <w:basedOn w:val="RtlParaOwn"/>
                        <w:rPr><w:rtl w:val="0"/></w:rPr>
                      </w:style>
                      <w:style w:type="character" w:styleId="LtrCharOverride">
                        <w:name w:val="LTR Char Override"/>
                        <w:rPr><w:rtl w:val="0"/></w:rPr>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:pPr><w:pStyle w:val="RtlParaOwn"/></w:pPr>
                      <w:r><w:rPr><w:lang w:bidi="ar-SA"/></w:rPr><w:t>own-para-style-rtl</w:t></w:r>
                      <w:r><w:rPr><w:rtl w:val="0"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>own-para-direct-false</w:t></w:r>
                      <w:r><w:rPr><w:rStyle w:val="LtrCharOverride"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>char-overrides-para</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:pStyle w:val="RtlParaChild"/></w:pPr>
                      <w:r><w:rPr><w:lang w:bidi="ar-SA"/></w:rPr><w:t>basedon-para-rtl</w:t></w:r>
                      <w:r><w:rPr><w:rtl w:val="false"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>basedon-direct-false</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:pStyle w:val="RtlParaChildOff"/></w:pPr>
                      <w:r><w:rPr><w:i/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>basedon-overridden-off</w:t></w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "own-para-style-rtl", expectedLang = "ar"),
                        RunExpectation(text = "own-para-direct-false", expectedLang = "", expectedDirection = "ltr"),
                        RunExpectation(text = "char-overrides-para", expectedLang = ""),
                        RunExpectation(text = "basedon-para-rtl", expectedLang = "ar"),
                        RunExpectation(text = "basedon-direct-false", expectedLang = "", expectedDirection = "ltr"),
                        RunExpectation(text = "basedon-overridden-off", expectedLang = ""),
                    ),
            ),
            Case(
                name = "default-paragraph-style-rtl",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                        <w:pPrDefault><w:pPr/></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                        <w:rPr><w:rtl/></w:rPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="StandalonePara">
                        <w:name w:val="Standalone Para"/>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:rPr><w:lang w:bidi="ar-SA"/></w:rPr><w:t>default-para-rtl</w:t></w:r>
                      <w:r><w:rPr><w:rtl w:val="0"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>default-para-direct-false</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:pStyle w:val="StandalonePara"/></w:pPr>
                      <w:r><w:rPr><w:i/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>standalone-ignores-default</w:t></w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "default-para-rtl", expectedLang = "ar"),
                        RunExpectation(
                            text = "default-para-direct-false",
                            expectedLang = "",
                            expectedDirection = "ltr",
                        ),
                        RunExpectation(text = "standalone-ignores-default", expectedLang = ""),
                    ),
            ),
            Case(
                name = "doc-defaults-rpr-rtl",
                stylesXml =
                    """
                    <w:styles xmlns:w="${Xml.WORD}">
                      <w:docDefaults>
                        <w:rPrDefault><w:rPr><w:rtl/><w:lang w:val="en-US" w:bidi="he-IL"/></w:rPr></w:rPrDefault>
                        <w:pPrDefault><w:pPr/></w:pPrDefault>
                      </w:docDefaults>
                      <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                        <w:name w:val="Normal"/>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="ParaLtrOff">
                        <w:name w:val="Para LTR Off"/>
                        <w:rPr><w:rtl w:val="0"/></w:rPr>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:rPr><w:lang w:bidi="ar-SA"/></w:rPr><w:t>doc-default-rtl</w:t></w:r>
                      <w:r><w:rPr><w:rtl w:val="0"/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>doc-default-direct-false</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:pStyle w:val="ParaLtrOff"/></w:pPr>
                      <w:r><w:rPr><w:i/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>para-style-overrides-doc-default</w:t></w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "doc-default-rtl", expectedLang = "ar"),
                        RunExpectation(
                            text = "doc-default-direct-false",
                            expectedLang = "",
                            expectedDirection = "ltr",
                        ),
                        RunExpectation(text = "para-style-overrides-doc-default", expectedLang = ""),
                    ),
            ),
            Case(
                name = "textbox-nearest-para-scoping",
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
                      <w:style w:type="paragraph" w:styleId="RtlParaOwn">
                        <w:name w:val="RTL Para Own"/>
                        <w:rPr><w:rtl/></w:rPr>
                      </w:style>
                      <w:style w:type="paragraph" w:styleId="LtrBoxStyle">
                        <w:name w:val="LTR Box Style"/>
                      </w:style>
                    </w:styles>
                    """.trimIndent(),
                bodyXml =
                    """
                    <w:p>
                      <w:r><w:t>Main document English body text to keep the document language English.</w:t></w:r>
                    </w:p>
                    <w:p>
                      <w:pPr><w:pStyle w:val="RtlParaOwn"/></w:pPr>
                      <w:r>
                        <w:rPr><w:rtl/></w:rPr>
                        <w:pict>
                          <v:shape xmlns:v="$VML">
                            <v:textbox>
                              <w:txbxContent>
                                <w:p>
                                  <w:pPr>
                                    <w:pStyle w:val="LtrBoxStyle"/>
                                    <w:rPr><w:lang w:bidi="ar-SA"/></w:rPr>
                                  </w:pPr>
                                  <w:r><w:rPr><w:i/><w:lang w:bidi="ar-SA"/></w:rPr><w:t>box-latin</w:t></w:r>
                                </w:p>
                                <w:p>
                                  <w:pPr><w:pStyle w:val="RtlParaOwn"/></w:pPr>
                                  <w:r><w:rPr><w:lang w:bidi="ar-SA"/></w:rPr><w:t>box-rtl-inherited</w:t></w:r>
                                </w:p>
                              </w:txbxContent>
                            </v:textbox>
                          </v:shape>
                        </w:pict>
                      </w:r>
                    </w:p>
                    """.trimIndent(),
                expectedHubDirection = "",
                expectedPhrases =
                    listOf(
                        RunExpectation(text = "box-latin", expectedLang = ""),
                        RunExpectation(text = "box-rtl-inherited", expectedLang = "ar"),
                    ),
            ),
        )

    fun verify(
        case: SaxonCase,
        scenario: Case,
    ) {
        val doc = runPipeline(case, scenario.stylesXml, scenario.bodyXml)
        val hub = doc.documentElement
        val hubDir = hub.getAttributeNS(CSS, "direction")
        check(hubDir == scenario.expectedHubDirection) {
            "${scenario.name}: expected hub css:direction='${scenario.expectedHubDirection}', got '$hubDir'"
        }
        val elements = Xml.elements(doc)
        verifyRuleLangs(scenario, elements)
        verifyPhrases(scenario, elements, hub.textContent)
    }

    fun verifyTextboxParagraphMarkNotRun(case: SaxonCase) {
        val input =
            case.input(
                "textbox-ppr-rpr.xml",
                """
                <w:root xmlns:w="${Xml.WORD}" xmlns:v="$VML">
                  <w:styles>
                    <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                      <w:name w:val="Normal"/>
                    </w:style>
                  </w:styles>
                  <w:document>
                    <w:body>
                      <w:p>
                        <w:r>
                          <w:rPr><w:rtl w:val="0"/></w:rPr>
                          <w:pict>
                            <v:shape>
                              <v:textbox>
                                <w:txbxContent>
                                  <w:p>
                                    <w:pPr>
                                      <w:rPr><w:lang w:bidi="ar-SA"/></w:rPr>
                                    </w:pPr>
                                  </w:p>
                                </w:txbxContent>
                              </v:textbox>
                            </v:shape>
                          </w:pict>
                        </w:r>
                      </w:p>
                    </w:body>
                  </w:document>
                </w:root>
                """.trimIndent(),
            )
        val wrapper =
            case.wrapper(
                """
                <xsl:template match="/">
                  <probe>
                    <xsl:apply-templates select="//w:txbxContent/w:p/w:pPr/w:rPr/w:lang" mode="d:add-props"/>
                  </probe>
                </xsl:template>
                """.trimIndent(),
            )
        val (output, _) = case.execute(Transform(wrapper, input))
        val doc = Xml.parse(output)
        val attrs = Xml.elements(doc).filter { it.namespaceURI == Xml.IMPORTER && it.localName == "attribute" }
        val rtlLang = attrs.singleOrNull { it.getAttribute("name") == "docx2hub:rtl-lang" }?.textContent
        check(rtlLang == "ar") {
            "Paragraph mark w:pPr/w:rPr/w:lang inside textbox should not be gated as a run; got attrs=" +
                attrs.map { "${it.getAttribute("name")}=${it.textContent}" }
        }
    }

    private fun verifyRuleLangs(
        scenario: Case,
        elements: List<org.w3c.dom.Element>,
    ) {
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
    }

    private fun verifyPhrases(
        scenario: Case,
        elements: List<org.w3c.dom.Element>,
        hubText: String,
    ) {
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
            check(unwrapped in hubText) {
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

    private fun writePackage(
        root: Path,
        stylesXml: String,
        bodyXml: String,
    ): Path {
        val input = Fixtures.packageDocument(root)
        root.resolve("word/styles.xml").writeText(stylesXml)
        input.writeText(
            "<w:document xmlns:w=\"${Xml.WORD}\" xmlns:v=\"$VML\"><w:body>$bodyXml</w:body></w:document>",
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
