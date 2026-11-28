package org.cartavelio.docx2hub

import java.nio.file.Path
import kotlin.io.path.writeText

/** Original synthetic fixture text and markup, dedicated to the public domain under CC0-1.0. */
object NoteReferenceFixtures {
    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/"

    data class Example(
        val name: String,
        val instruction: String,
        val text: String,
        val target: String,
        val role: String = "",
    )

    // Deliberately reversed bookmark names: actual note kind must win over spelling and saved digits.
    val examples =
        listOf(
            Example("foot", "NOTEREF endnotemark \\f \\h", "1", "endnotemark", "FootnoteReference"),
            Example("end", "NOTEREF footnotemark \\f \\h", "1", "footnotemark", "EndnoteReference"),
            Example("repeat-foot", "NOTEREF endnotemark", "VII", "endnotemark", "FootnoteReference"),
            Example("repeat-end", "NOTEREF footnotemark \\h", "7", "footnotemark", "EndnoteReference"),
            Example("quoted", "NOTEREF \"endnotemark\" \\f", "II", "endnotemark", "FootnoteReference"),
            Example("formatted", "NOTEREF footnotemark \\* MERGEFORMAT", "iv", "footnotemark", "EndnoteReference"),
            Example("mixed-result", "NOTEREF endnotemark \\h", "see note 1", "endnotemark", "FootnoteReference"),
            Example("position", "NOTEREF endnotemark \\p \\h", "above", "endnotemark"),
            Example("numeric-position", "NOTEREF footnotemark \\p \\f", "1", "footnotemark"),
            Example("page", "PAGEREF endnotemark \\h", "1", "endnotemark", "page"),
            Example("ref", "REF endnotemark \\h", "1", "endnotemark"),
            Example("numeric-hyperlink", "HYPERLINK \\l endnotemark", "1", "endnotemark"),
            Example("roman-hyperlink", "HYPERLINK \\l footnotemark", "IV", "footnotemark"),
            Example("not-a-note", "NOTEREF FootnoteReference \\f \\h", "1", "FootnoteReference"),
            Example("unresolved", "NOTEREF absent \\f \\h", "1", "absent"),
            Example("multiple-targets", "NOTEREF both \\h", "1", "both"),
            Example("missing-note-body", "NOTEREF orphan \\h", "1", "orphan"),
            Example("empty-range", "NOTEREF empty \\h", "1", "empty"),
        )

    fun packageDocument(
        root: Path,
        simple: Boolean,
    ): Path {
        val input = Fixtures.packageDocument(root)
        val bookmarks =
            bookmark(
                "both",
                10,
                bookmark("endnotemark", 11, "<w:r><w:footnoteReference w:id=\"7\"/></w:r>") +
                    bookmark("footnotemark", 12, "<w:r><w:endnoteReference w:id=\"7\"/></w:r>"),
            ) +
                bookmark("FootnoteReference", 13, run("1")) +
                bookmark("orphan", 14, "<w:r><w:footnoteReference w:id=\"99\"/></w:r>") +
                bookmark("empty", 15, "")
        val paragraphs = examples.joinToString("") { "<w:p>${run("${it.name}: ")}${field(it, simple)}</w:p>" }
        val literalLinks =
            listOf("1", "IV", "see note 1").joinToString("") {
                "<w:p>${run("literal-$it: ")}<w:hyperlink w:anchor=\"endnotemark\">${run(it)}</w:hyperlink></w:p>"
            }
        input.writeText(
            "<w:document xmlns:w=\"${Xml.WORD}\"><w:body><w:p>$bookmarks</w:p>" +
                paragraphs + literalLinks + "</w:body></w:document>",
        )
        for (kind in listOf("footnote", "endnote")) {
            root.resolve("word/${kind}s.xml").writeText(
                "<w:${kind}s xmlns:w=\"${Xml.WORD}\"><w:$kind w:id=\"7\"><w:p>" +
                    "<w:r><w:${kind}Ref/></w:r>${run("Synthetic $kind body.")}</w:p></w:$kind></w:${kind}s>",
            )
        }
        root.resolve("word/_rels/document.xml.rels").writeText(
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                listOf("footnotes", "endnotes").joinToString("") {
                    "<Relationship Id=\"$it\" Type=\"$REL$it\" Target=\"$it.xml\"/>"
                } + "</Relationships>",
        )
        return input
    }

    private fun bookmark(
        name: String,
        id: Int,
        content: String,
    ): String = "<w:bookmarkStart w:id=\"$id\" w:name=\"$name\"/>$content<w:bookmarkEnd w:id=\"$id\"/>"

    private fun run(text: String): String = "<w:r><w:t xml:space=\"preserve\">${Xml.escape(text)}</w:t></w:r>"

    private fun field(
        example: Example,
        simple: Boolean,
    ): String {
        if (simple && example.instruction.startsWith("NOTEREF")) {
            return "<w:fldSimple w:instr=\"${Xml.escape(example.instruction)}\">${run(example.text)}</w:fldSimple>"
        }
        // Split inside the field name and arguments, with separate unstyled saved-result runs.
        val instruction = example.instruction
        val parts = listOf(instruction.take(3), instruction.substring(3, 8), instruction.substring(8))
        return "<w:r><w:fldChar w:fldCharType=\"begin\"/></w:r>" +
            parts.joinToString(
                "",
            ) { "<w:r><w:instrText xml:space=\"preserve\">${Xml.escape(it)}</w:instrText></w:r>" } +
            "<w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>${run(example.text)}" +
            "<w:r><w:fldChar w:fldCharType=\"end\"/></w:r>"
    }
}
