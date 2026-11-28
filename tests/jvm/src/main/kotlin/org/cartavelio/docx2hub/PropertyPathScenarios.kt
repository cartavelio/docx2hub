package org.cartavelio.docx2hub

/** Literal expected suffixes preserve caller spelling, including authored XPath names. */
object PropertyPathScenarios {
    private const val RAW = "file:/evidence/current%20α%20+%20%25%20%23%20&%20'/original.docx.tmp/"
    private const val ENCODED = "file:/evidence/current%20%CE%B1%20+%20%25%20%23%20&%20'/original.docx.tmp/"
    private const val SUFFIX = "word/document.xml?xpath=/w:document[1]/c:α[1]"
    private const val NOTE = "word/footnotes.xml?xpath=/w:footnotes[1]/w:footnote[2]"

    data class Example(
        val name: String,
        val base: String?,
        val source: String,
        val expected: String,
    )

    val examples =
        listOf(
            Example("literal-main", RAW, RAW + SUFFIX, SUFFIX),
            Example("encoded-note", RAW, ENCODED + NOTE, NOTE),
            Example("encoded-main-unicode-xpath", RAW, ENCODED + SUFFIX, SUFFIX),
            Example("ascii-reserved", RAW.replace("α", "a"), RAW.replace("α", "a") + SUFFIX, SUFFIX),
            Example("encoded-caller", ENCODED, ENCODED + SUFFIX, SUFFIX),
            Example("nonmatching", RAW, "file:/different/$SUFFIX", ""),
            Example("empty-base", "", SUFFIX, SUFFIX),
            Example("missing-base", null, SUFFIX, SUFFIX),
            Example("empty-source", RAW, "", ""),
            Example("exact-base", RAW, ENCODED, ""),
            // Existing substring-after semantics also find encoded bases inside a value.
            Example("embedded-encoded-base", RAW, "prefix:$ENCODED$SUFFIX", SUFFIX),
            Example("embedded-raw-base", RAW, "prefix:$RAW$SUFFIX", ""),
        )

    fun verify(
        case: SaxonCase,
        example: Example,
    ) {
        val baseAttribute = example.base?.let { "xml:base=\"${Xml.escape(it)}\"" }.orEmpty()
        val input =
            case.input(
                "source.xml",
                """
                <w:root xmlns:w="${Xml.WORD}" $baseAttribute>
                  <w:p srcpath="${Xml.escape(example.source)}"/>
                </w:root>
                """.trimIndent(),
            )
        val stylesheet =
            case.wrapper(
                """
                <xsl:template match="/">
                  <result><xsl:apply-templates select="w:root/w:p/@srcpath" mode="d:add-props"/></result>
                </xsl:template>
                """.trimIndent(),
            )
        val (output) = case.execute(Transform(stylesheet, input))
        val result = Xml.parse(output).documentElement
        check(result.hasAttribute("srcpath")) { "Missing srcpath: ${example.name}" }
        check(result.getAttribute("srcpath") == example.expected) { "${example.name}: ${Xml.attributes(result)}" }
    }
}
