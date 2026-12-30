package org.cartavelio.docx2hub

import org.w3c.dom.Element

data class PhantomExample(
    val name: String,
    val properties: String,
    val wrappers: List<Pair<String, Map<String, String>>>,
)

/** Original synthetic Word formulas, dedicated to the public domain under CC0-1.0. */
object PhantomScenarios {
    private const val MATHML = "http://www.w3.org/1998/Math/MathML"
    private const val OMML = "http://schemas.openxmlformats.org/officeDocument/2006/math"
    private const val HIDE = "<m:show m:val=\"off\"/>"
    private const val ZERO =
        "<m:zeroWid m:val=\"on\"/><m:zeroAsc m:val=\"on\"/><m:zeroDesc m:val=\"on\"/>"
    private val zeroSize = mapOf("width" to "0", "height" to "0", "depth" to "0")

    val examples =
        listOf(
            PhantomExample("hidden", HIDE, listOf("mphantom" to emptyMap())),
            PhantomExample("shown", "", listOf("mpadded" to emptyMap())),
            PhantomExample("shown-zero-size", ZERO, listOf("mpadded" to zeroSize)),
            PhantomExample("hidden-zero-size", HIDE + ZERO, listOf("mphantom" to emptyMap(), "mpadded" to zeroSize)),
        )

    fun verify(
        case: SaxonCase,
        example: PhantomExample,
    ) {
        val input =
            case.input(
                "phantom.xml",
                "<m:oMath xmlns:m=\"$OMML\"><m:r><m:t>a</m:t></m:r><m:phant><m:phantPr>${example.properties}" +
                    "</m:phantPr><m:e><m:r><m:t>x</m:t></m:r></m:e></m:phant><m:r><m:t>b</m:t></m:r></m:oMath>",
            )
        val (output, _) = case.execute(Transform(case.main, input, "wml-to-dbk"))
        val math = Xml.elements(Xml.parse(output)).single { it.localName == "math" }
        val nodes = math.getElementsByTagName("*")
        val elements = (0 until nodes.length).map { nodes.item(it) as Element }
        val outside = elements.filter { it.namespaceURI != MATHML }
        check(outside.isEmpty()) { "Outside the MathML namespace: ${outside.map { it.nodeName }}" }
        val expected = listOf("mi") + example.wrappers.map { it.first } + listOf("mrow", "mi", "mi")
        check(elements.map { it.localName } == expected) { "Unexpected structure: ${elements.map { it.nodeName }}" }
        val phantom = elements.drop(1).take(example.wrappers.size)
        check(phantom.map(Xml::attributes) == example.wrappers.map { it.second }) { "Changed padding attributes" }
        check(phantom.first().textContent == "x" && math.textContent == "axb") { "Changed formula text" }
    }
}
