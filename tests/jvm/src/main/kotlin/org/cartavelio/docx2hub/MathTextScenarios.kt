package org.cartavelio.docx2hub

import org.w3c.dom.Element
import javax.xml.XMLConstants

/** Original synthetic MathML fixtures, dedicated to the public domain under CC0-1.0. */
object MathTextScenarios {
    private const val MATHML = "http://www.w3.org/1998/Math/MathML"
    private val variants = listOf("normal", "bold", "italic", "", null)
    private val texts = listOf(" Delta λ ", "Delta λ", "  ", "", " - – — ")

    fun verify(
        case: SaxonCase,
        mode: String,
    ) {
        val examples = variants.flatMap { variant -> texts.map { text -> variant to text } } + ("normal" to " Delta λ ")
        val markup =
            examples
                .mapIndexed { index, (variant, text) ->
                    val attribute = variant?.let { " mathvariant=\"$it\"" }.orEmpty()
                    val content =
                        if (index == examples.lastIndex) {
                            "<mml:mi mathvariant=\"normal\" role=\"synthetic\" xml:lang=\"en\"> Delta</mml:mi>" +
                                "<mml:mi mathvariant=\"normal\"> λ </mml:mi>"
                        } else {
                            "<mml:mtext$attribute role=\"synthetic\" xml:lang=\"en\">$text</mml:mtext>"
                        }
                    "<mml:mstyle mathvariant=\"bold\" id=\"case-$index\">$content</mml:mstyle>"
                }.joinToString("")
        val input = case.input("math.xml", "<mml:math xmlns:mml=\"$MATHML\">$markup</mml:math>")
        val (output, _) =
            case.execute(
                Transform(
                    case.wrapper(
                        "<xsl:template match=\"/\"><xsl:apply-templates mode=\"d:join-runs\"/></xsl:template>",
                    ),
                    input,
                    options = listOf("mml-space-handling=$mode"),
                ),
            )
        val elements = Xml.elements(Xml.parse(output))
        val scopes = elements.filter { it.namespaceURI == MATHML && it.localName == "mstyle" }
        check(scopes.size == examples.size)
        scopes.zip(examples).forEachIndexed { index, (scope, example) ->
            check(Xml.attributes(scope) == mapOf("mathvariant" to "bold", "id" to "case-$index"))
            verifyText(scope, example.first, example.second, mode)
        }
    }

    private fun verifyText(
        scope: Element,
        variant: String?,
        text: String,
        mode: String,
    ) {
        val children = (0 until scope.childNodes.length).map { scope.childNodes.item(it) }
        check(children.all { it is Element && it.namespaceURI == MATHML })
        val tokens = children.filterIsInstance<Element>()
        check(tokens.map { it.localName } == expectedNames(text, mode)) { "Unexpected structure for '$text' in $mode" }
        for (token in tokens) {
            if (token.localName == "mspace") {
                val width = if (text.isBlank()) "0.5em" else "0.25em"
                check(Xml.attributes(token) == mapOf("width" to width))
                check(token.textContent.isEmpty())
            } else {
                val attributes = mutableMapOf("role" to "synthetic", "xml:lang" to "en")
                variant?.let { attributes["mathvariant"] = it }
                if (mode == "xml-space" && text.startsWith(" ")) attributes["xml:space"] = "preserve"
                check(Xml.attributes(token) == attributes) {
                    "Lost attributes under bold scope: expected $attributes, got ${Xml.attributes(token)}"
                }
                val expectedText =
                    when (mode) {
                        "mspace" -> text.trim()
                        "figure-space" -> text.replace(' ', '\u2007')
                        else -> text
                    }
                check(token.textContent == expectedText) { "Changed text for $mode" }
                check(token.getAttributeNS(XMLConstants.XML_NS_URI, "lang") == "en")
            }
        }
    }

    private fun expectedNames(
        text: String,
        mode: String,
    ): List<String> =
        if (mode == "mspace") {
            buildList {
                if (text.startsWith(" ")) add("mspace")
                if (text.isNotBlank()) add("mtext")
                if (text.isNotBlank() && text.endsWith(" ")) add("mspace")
            }
        } else {
            listOf("mtext")
        }
}
