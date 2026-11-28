package org.cartavelio.docx2hub

import org.w3c.dom.Element
import java.nio.file.Path

object NoteReferenceScenarios {
    fun references(case: SaxonCase) = verify(case, simple = false)

    fun simpleReferences(case: SaxonCase) = verify(case, simple = true)

    private fun pipeline(case: SaxonCase): Path {
        val modes =
            listOf(
                "insert-xpath",
                "d:resolve-tblBorders",
                "d:add-props",
                "d:props2atts",
                "d:remove-redundant-run-atts",
                "d:join-instrText-runs",
                "d:field-functions",
                "wml-to-dbk",
                "d:join-runs",
            )
        // Execute the actual importer stages in their XProc order, without replacing any handlers.
        val stages =
            modes.mapIndexed { index, mode ->
                val source = if (index == 0) "." else "\$stage${index - 1}"
                "<xsl:variable name=\"stage$index\"><xsl:document>" +
                    "<xsl:apply-templates select=\"$source\" mode=\"$mode\"/>" +
                    "</xsl:document></xsl:variable>" +
                    "<xsl:result-document href=\"stage-$index.xml\"><xsl:sequence select=\"\$stage$index\"/>" +
                    "</xsl:result-document>"
            }
        return case.wrapper(
            "<xsl:template match=\"/\">${stages.joinToString("")}" +
                "<xsl:sequence select=\"\$stage${modes.lastIndex}\"/></xsl:template>",
        )
    }

    private fun verify(
        case: SaxonCase,
        simple: Boolean,
    ) {
        val input = NoteReferenceFixtures.packageDocument(case.directory.resolve("package"), simple)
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
        check("FODC0002" !in log) { "Importer fixture must resolve its normal input collection: $log" }
        val elements = Xml.elements(Xml.parse(output))
        val paras = elements.filter { it.localName == "para" }
        for (example in NoteReferenceFixtures.examples) {
            if (simple && case.version.baseline && example.instruction.startsWith("NOTEREF")) {
                val para = paras.single { it.textContent.startsWith("${example.name}: ") }
                check(para.textContent == "${example.name}: ${example.text}")
                check(para.getElementsByTagNameNS(Xml.DOCBOOK, "link").length == 0)
                continue
            }
            val link = link(paras, example.name)
            check(link.textContent == example.text) { "${example.name}: authored field text changed" }
            check(link.getAttribute("linkend") == example.target) { "${example.name}: wrong target" }
            val expectedRole =
                if (case.version.baseline && example.role.endsWith("Reference")) "" else example.role
            check(link.getAttribute("role") == expectedRole) {
                "${example.name}: expected role '$expectedRole', got '${link.getAttribute("role")}'"
            }
        }
        for (text in listOf("1", "IV", "see note 1")) {
            val link = link(paras, "literal-$text")
            check(link.textContent == text && !link.hasAttribute("role")) { "Literal hyperlink changed" }
        }
        val notes = elements.filter { it.localName == "footnote" }
        check(notes.count { it.textContent.contains("Synthetic footnote body.") } == 1)
        check(notes.count { it.textContent.contains("Synthetic endnote body.") } == 1)
    }

    private fun link(
        paras: List<Element>,
        name: String,
    ): Element {
        val para = paras.single { it.textContent.startsWith("$name: ") }
        val links = para.getElementsByTagNameNS(Xml.DOCBOOK, "link")
        check(links.length == 1) { "$name: expected exactly one link" }
        return links.item(0) as Element
    }
}
