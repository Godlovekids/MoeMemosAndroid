package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import me.mudkip.moememos.util.buildMemoReferenceToken
import me.mudkip.moememos.util.parseMarkdown
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoInputFormattingTest {

    @Test
    fun orderedList_enterIncrementsAndRenumbersFollowingSiblings() {
        val single = TextFieldValue("1. 第一项", TextRange(6))
        val afterEnter = handleEnterInText(single)
        assertNotNull(afterEnter)
        assertEquals("1. 第一项\n2. ", afterEnter!!.text)
        assertEquals(TextRange(afterEnter.text.length), afterEnter.selection)
        assertNull(afterEnter.composition)

        // Two-digit rollover: 9 -> 10
        val nine = TextFieldValue("9. ninth", TextRange(8))
        val ten = handleEnterInText(nine)!!
        assertEquals("9. ninth\n10. ", ten.text)
        assertEquals(TextRange(ten.text.length), ten.selection)

        // Inserting in the middle shifts subsequent siblings down
        val middle = TextFieldValue("1. a\n2. b\n3. c", TextRange(4))
        val inserted = handleEnterInText(middle)!!
        assertEquals("1. a\n2. \n3. b\n4. c", inserted.text)
        assertEquals(TextRange("1. a\n2. ".length), inserted.selection)

        // Splitting line with selection
        val selected = TextFieldValue("1. abc", TextRange(4, 5))
        assertTrue(isSingleEnterInsertion(selected, TextFieldValue("1. a\nc", TextRange(5))))
        assertFalse(isSingleEnterInsertion(selected, TextFieldValue("1. a\nline2\nc", TextRange(11))))
        val split = handleEnterInText(selected)!!
        assertEquals("1. a\n2. c", split.text)
        assertEquals(TextRange("1. a\n2. ".length), split.selection)
    }

    @Test
    fun orderedList_buttonContinuesPreviousNumberSkippingNestedItemsAndTogglesOff() {
        val raw = "1. 父项\n    - 子项\n新项"
        val withCursorOnNew = TextFieldValue(raw, TextRange(raw.length), composition = TextRange(raw.length - 1, raw.length))
        val toggledOn = applyMarkdownFormatToText(withCursorOnNew, MarkdownFormat.NUMBERED)
        assertEquals("1. 父项\n    - 子项\n2. 新项", toggledOn.text)
        assertEquals(TextRange(toggledOn.text.length), toggledOn.selection)
        assertNull(toggledOn.composition)

        // Pressing ordered again on '2. 新项' removes prefix instead of stacking '1. 2. '
        val toggledOff = applyMarkdownFormatToText(toggledOn, MarkdownFormat.NUMBERED)
        assertEquals("1. 父项\n    - 子项\n新项", toggledOff.text)
        assertEquals(TextRange(toggledOff.text.length), toggledOff.selection)

        // Converting middle bullet into ordered merges and renumbers following list
        val mergeInput = TextFieldValue("1. a\n- b\n1. c", TextRange(8))
        val merged = applyMarkdownFormatToText(mergeInput, MarkdownFormat.NUMBERED)
        assertEquals("1. a\n2. b\n3. c", merged.text)
    }

    @Test
    fun indentAndOutdent_updateLevelsAndRenumberOrderedLists() {
        // Indent middle item '2. b' -> child '    1. b', sibling '3. c' becomes '2. c'
        val base = TextFieldValue("1. a\n2. b\n3. c", TextRange(9))
        val indented = indentListLine(base)
        assertEquals("1. a\n    1. b\n2. c", indented.text)
        assertEquals(TextRange("1. a\n    1. b".length), indented.selection)
        assertEquals(
            CurrentListState(activeKind = ActiveListKind.ORDERED, canIndent = true, canOutdent = true),
            inspectCurrentListLine(indented),
        )

        // Outdent '    1. b' back -> '2. b', '2. c' returns to '3. c'
        val outdented = outdentListLine(indented)
        assertEquals("1. a\n2. b\n3. c", outdented.text)
        assertEquals(TextRange("1. a\n2. b".length), outdented.selection)
        assertEquals(
            CurrentListState(activeKind = ActiveListKind.ORDERED, canIndent = true, canOutdent = false),
            inspectCurrentListLine(outdented),
        )

        // Indent '2. c' below '    1. b' continues child numbering -> '    2. c'
        val joinChild = indentListLine(TextFieldValue("1. a\n    1. b\n2. c", TextRange(16)))
        assertEquals("1. a\n    1. b\n    2. c", joinChild.text)

        // Plain line is ignored so it never turns into a 4-space Markdown code block
        val plain = TextFieldValue("普通文本", TextRange(4))
        assertEquals(plain, indentListLine(plain))
        assertEquals(CurrentListState(), inspectCurrentListLine(plain))

        // Removing an indented bullet also removes leading spaces
        val indentedBullet = TextFieldValue("    - 子项", TextRange(8))
        val removed = applyMarkdownFormatToText(indentedBullet, MarkdownFormat.BULLET)
        assertEquals("子项", removed.text)
        assertEquals(TextRange(2), removed.selection)
    }

    @Test
    fun emptyListEnter_and_smartBackspace_outdentThenExitList() {
        // Empty indented ordered item: Enter outdents first, then exits
        val emptyChild = TextFieldValue("1. a\n    1. ", TextRange(12))
        val afterFirstEnter = handleEnterInText(emptyChild)!!
        assertEquals("1. a\n2. ", afterFirstEnter.text)
        assertEquals(TextRange(afterFirstEnter.text.length), afterFirstEnter.selection)

        val afterSecondEnter = handleEnterInText(afterFirstEnter)!!
        assertEquals("1. a\n", afterSecondEnter.text)
        assertEquals(TextRange(afterSecondEnter.text.length), afterSecondEnter.selection)

        // Smart backspace right after indented bullet prefix -> outdent
        val oldIndented = TextFieldValue("    - 33", TextRange(6))
        val afterDelSpace = TextFieldValue("    -33", TextRange(5))
        val backOutdent = handleListBackspace(oldIndented, afterDelSpace)!!
        assertEquals("- 33", backOutdent.text)
        assertEquals(TextRange(2), backOutdent.selection)

        // Smart backspace right after top-level bullet prefix -> exit list preserving content
        val backExit = handleListBackspace(backOutdent, TextFieldValue("-33", TextRange(1)))!!
        assertEquals("33", backExit.text)
        assertEquals(TextRange(0), backExit.selection)

        // Smart backspace on ordered list renumbers subsequent items
        val oldOrdered = TextFieldValue("1. a\n2. b\n3. c", TextRange(8))
        val delOrdered = TextFieldValue("1. a\n2.b\n3. c", TextRange(7))
        val exitedOrdered = handleListBackspace(oldOrdered, delOrdered)!!
        assertEquals("1. a\nb\n1. c", exitedOrdered.text)
        assertEquals(TextRange(5), exitedOrdered.selection)
    }

    @Test
    fun fourSpaceIndent_parsesAsTrueNestedListsInCommonMarkGfm() {
        val md = """
            1. first
                1. child ordered
                    - grandchild bullet
            10. tenth
                - child under two-digit
        """.trimIndent()
        val root = parseMarkdown(md)
        fun countType(node: ASTNode, target: org.intellij.markdown.IElementType): Int =
            (if (node.type == target) 1 else 0) + node.children.sumOf { countType(it, target) }

        assertEquals(0, countType(root, MarkdownElementTypes.CODE_BLOCK))
        assertTrue("Expected nested ordered lists", countType(root, MarkdownElementTypes.ORDERED_LIST) >= 2)
        assertTrue("Expected nested unordered lists", countType(root, MarkdownElementTypes.UNORDERED_LIST) >= 2)
    }

    @Test
    fun visualTransformation_wysiwygPreviewIsStrictlyOneToOneAndStylesCorrectly() {
        val syntax = Color.Gray
        val marker = Color.DarkGray
        val tagColor = Color.Blue
        val vt = MemoReferenceVisualTransformation(
            resolveLabel = { "@摘要" },
            highlightColor = Color.Magenta,
            tagHighlightColor = tagColor,
            markdownStyle = EditorMarkdownStyle(syntaxColor = syntax, listMarkerColor = marker),
        )

        val md = listOf(
            "# 标题 #标签",
            "- 一级 **粗体** *斜体* ~~删除~~ `**代码**`",
            "    - 二级",
            "        * 三级",
            "1. 有序项",
            "```",
            "- 代码块内不转换",
            "```",
        ).joinToString("\n")

        val transformed = vt.filter(AnnotatedString(md))
        assertEquals(md.length, transformed.text.length)

        val displayLines = transformed.text.text.split('\n')
        assertEquals("# 标题 #标签", displayLines[0])
        assertTrue(displayLines[1].startsWith("• 一级"))
        assertTrue(displayLines[2].startsWith("    ◦ 二级"))
        assertTrue(displayLines[3].startsWith("        ▪ 三级"))
        assertEquals("1. 有序项", displayLines[4])
        assertEquals("- 代码块内不转换", displayLines[6])

        val spans = transformed.text.spanStyles
        assertTrue(spans.any { it.item.fontWeight == FontWeight.Bold && transformed.text.text.substring(it.start, it.end) == "粗体" })
        assertTrue(spans.any { it.item.fontStyle == FontStyle.Italic && transformed.text.text.substring(it.start, it.end) == "斜体" })
        assertTrue(spans.any { it.item.textDecoration == TextDecoration.LineThrough && transformed.text.text.substring(it.start, it.end) == "删除" })
        assertTrue(spans.any { it.item.color == tagColor && transformed.text.text.substring(it.start, it.end) == "#标签" })
        // Bold syntax inside inline code must NOT be styled as bold
        assertFalse(spans.any { it.item.fontWeight == FontWeight.Bold && transformed.text.text.substring(it.start, it.end) == "代码" })

        // Mixed memo reference token inside a bullet item preserves strict monotonic OffsetMapping
        val mixedRaw = "- ${buildMemoReferenceToken("id-1")} **粗体** #tag"
        val mixed = vt.filter(AnnotatedString(mixedRaw))
        assertEquals("• @摘要 **粗体** #tag", mixed.text.text)
        var prevTrans = -1
        for (orig in 0..mixedRaw.length) {
            val t = mixed.offsetMapping.originalToTransformed(orig)
            assertTrue(t in 0..mixed.text.length && t >= prevTrans)
            prevTrans = t
        }
        var prevOrig = -1
        for (t in 0..mixed.text.length) {
            val o = mixed.offsetMapping.transformedToOriginal(t)
            assertTrue(o in 0..mixedRaw.length && o >= prevOrig)
            prevOrig = o
        }
    }
}
