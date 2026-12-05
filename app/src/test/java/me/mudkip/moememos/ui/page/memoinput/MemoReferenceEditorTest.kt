package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import me.mudkip.moememos.util.buildMemoReferenceToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoReferenceEditorTest {
    @Test
    fun visualTransformation_offsetMappingIsStrictlyMonotonicAndInBounds() {
        val id1 = "11111111-1111-1111-1111-111111111111"
        val id2 = "22222222-2222-2222-2222-222222222222"
        val raw = "前缀 ${buildMemoReferenceToken(id1)} 中间 ${buildMemoReferenceToken(id2)} 后缀"
        val vt = MemoReferenceVisualTransformation(
            resolveLabel = { id -> if (id == id1) "@原本我以为…" else "@不要去抵抗…" },
            highlightColor = Color.Blue,
        )

        val result = vt.filter(AnnotatedString(raw))
        assertEquals("前缀 @原本我以为… 中间 @不要去抵抗… 后缀", result.text.text)

        val mapping = result.offsetMapping
        var prevTrans = -1
        for (orig in 0..raw.length) {
            val trans = mapping.originalToTransformed(orig)
            assertTrue("orig=$orig -> trans=$trans out of bounds", trans in 0..result.text.length)
            assertTrue("originalToTransformed not monotonic at $orig ($prevTrans > $trans)", trans >= prevTrans)
            prevTrans = trans
        }
        assertEquals(0, mapping.originalToTransformed(0))
        assertEquals(result.text.length, mapping.originalToTransformed(raw.length))

        var prevOrig = -1
        for (trans in 0..result.text.length) {
            val orig = mapping.transformedToOriginal(trans)
            assertTrue("trans=$trans -> orig=$orig out of bounds", orig in 0..raw.length)
            assertTrue("transformedToOriginal not monotonic at $trans ($prevOrig > $orig)", orig >= prevOrig)
            prevOrig = orig
        }
        assertEquals(0, mapping.transformedToOriginal(0))
        assertEquals(raw.length, mapping.transformedToOriginal(result.text.length))
    }

    @Test
    fun normalizeReferenceEdit_backspaceOnTokenDeletesWholeToken() {
        val token = buildMemoReferenceToken("abc-123")
        val oldText = "前言 $token 后文"
        val tokenEnd = "前言 ".length + token.length
        val oldValue = TextFieldValue(oldText, TextRange(tokenEnd))
        // Simulate deleting the trailing ')' of the token
        val afterBackspace = TextFieldValue(
            oldText.removeRange(tokenEnd - 1, tokenEnd),
            TextRange(tokenEnd - 1)
        )

        val normalized = normalizeReferenceEdit(oldValue, afterBackspace)
        assertEquals("前言  后文", normalized.text)
        assertEquals(TextRange("前言 ".length), normalized.selection)
    }

    @Test
    fun normalizeReferenceEdit_cursorInsideTokenSnapsOutside() {
        val token = buildMemoReferenceToken("abc-123")
        val text = "前言 $token 后文"
        val tokenStart = "前言 ".length
        val tokenEnd = tokenStart + token.length

        // Moving left from right edge into token snaps to start
        val movedLeft = normalizeReferenceEdit(
            TextFieldValue(text, TextRange(tokenEnd)),
            TextFieldValue(text, TextRange(tokenEnd - 2)),
        )
        assertEquals(TextRange(tokenStart), movedLeft.selection)

        // Moving right from left edge into token snaps to end
        val movedRight = normalizeReferenceEdit(
            TextFieldValue(text, TextRange(tokenStart)),
            TextFieldValue(text, TextRange(tokenStart + 2)),
        )
        assertEquals(TextRange(tokenEnd), movedRight.selection)
    }

    @Test
    fun detectAtTrigger_and_insertMemoReference_workEndToEnd() {
        val before = TextFieldValue("今天想到", TextRange(4))
        val afterChineseAt = TextFieldValue("今天想到@", TextRange(5))
        assertEquals(4, detectAtTrigger(before, afterChineseAt))

        val afterFullWidthAt = TextFieldValue("今天想到＠", TextRange(5))
        assertEquals(4, detectAtTrigger(before, afterFullWidthAt))

        val emailBefore = TextFieldValue("test", TextRange(4))
        val emailAfter = TextFieldValue("test@", TextRange(5))
        assertNull(detectAtTrigger(emailBefore, emailAfter))

        val inserted = insertMemoReference(afterChineseAt, "memo-1", atTriggerIndex = 4)
        val expectedToken = "${buildMemoReferenceToken("memo-1")} "
        assertEquals("今天想到$expectedToken", inserted.text)
        assertEquals(TextRange(4 + expectedToken.length), inserted.selection)
    }

    @Test
    fun detectActiveTagInput_handlesBoundariesAndIgnoresUrlsOrFinishedTags() {
        assertEquals(ActiveTagQuery(0, ""), detectActiveTagInput(TextFieldValue("#", TextRange(1))))
        assertEquals(ActiveTagQuery(3, "主动"), detectActiveTagInput(TextFieldValue("你好 #主动", TextRange(6))))
        assertEquals(ActiveTagQuery(4, "读书/系统"), detectActiveTagInput(TextFieldValue("第一行\n#读书/系统", TextRange(10))))
        // CJK, punctuation, full-width hash, and directly after a memo reference token
        assertEquals(ActiveTagQuery(2, ""), detectActiveTagInput(TextFieldValue("今天#", TextRange(3))))
        assertEquals(ActiveTagQuery(2, "主"), detectActiveTagInput(TextFieldValue("今天#主", TextRange(4))))
        assertEquals(ActiveTagQuery(2, "读书"), detectActiveTagInput(TextFieldValue("今天＃读书", TextRange(5))))
        assertEquals(ActiveTagQuery(3, ""), detectActiveTagInput(TextFieldValue("很好，#", TextRange(4))))
        val token = buildMemoReferenceToken("memo-1")
        assertEquals(
            ActiveTagQuery(token.length, ""),
            detectActiveTagInput(TextFieldValue("$token#", TextRange(token.length + 1))),
        )

        // After space, tag input finished
        assertNull(detectActiveTagInput(TextFieldValue("#主动 ", TextRange(4))))
        // URL anchor, mid-ASCII word, escaped hash, path, or Markdown heading should not trigger
        assertNull(detectActiveTagInput(TextFieldValue("http://a.com#sec", TextRange(16))))
        assertNull(detectActiveTagInput(TextFieldValue("https://a.com/路径#锚点", TextRange(19))))
        assertNull(detectActiveTagInput(TextFieldValue("C#", TextRange(2))))
        assertNull(detectActiveTagInput(TextFieldValue("\\#tag", TextRange(5))))
        assertNull(detectActiveTagInput(TextFieldValue("a/b/#c", TextRange(6))))
        assertNull(detectActiveTagInput(TextFieldValue("##", TextRange(2))))
        assertNull(detectActiveTagInput(TextFieldValue("##标题", TextRange(4))))
        // Non-collapsed selection should not trigger
        assertNull(detectActiveTagInput(TextFieldValue("#主动", TextRange(0, 3))))
    }

    @Test
    fun insertHashTag_and_applyTagSuggestion_addSpacingAndClearComposition() {
        val emptyInserted = insertHashTag(TextFieldValue("", TextRange(0)))
        assertEquals("#", emptyInserted.text)
        assertEquals(TextRange(1), emptyInserted.selection)
        assertNull(emptyInserted.composition)

        val afterSpace = insertHashTag(TextFieldValue("你好 ", TextRange(3)))
        assertEquals("你好 #", afterSpace.text)
        assertEquals(TextRange(4), afterSpace.selection)

        val afterChineseWithComposition = insertHashTag(
            TextFieldValue("今天", TextRange(2), composition = TextRange(0, 2))
        )
        assertEquals("今天 #", afterChineseWithComposition.text)
        assertEquals(TextRange(4), afterChineseWithComposition.selection)
        assertNull(afterChineseWithComposition.composition)
        assertEquals(ActiveTagQuery(3, ""), detectActiveTagInput(afterChineseWithComposition))

        // Full-width hash replaced with ASCII '#tag ' and composition cleared
        val fullWidth = TextFieldValue("今天＃主", TextRange(4), composition = TextRange(3, 4))
        val active = detectActiveTagInput(fullWidth)!!
        val applied = applyTagSuggestion(fullWidth, active, "主动")
        assertEquals("今天#主动 ", applied.text)
        assertEquals(TextRange(6), applied.selection)
        assertNull(applied.composition)
    }

    @Test
    fun filterAndApplyTagSuggestion_replacesActiveQueryAndAdvancesCursor() {
        val tags = listOf("读书/系统之美", "主动", "打破预期", "原则/主动思考")
        assertEquals(tags, filterTagSuggestions(tags, ""))
        assertEquals(listOf("主动", "原则/主动思考"), filterTagSuggestions(tags, "主动"))
        assertEquals(listOf("hyyyyuu"), filterTagSuggestions(listOf("hyyyyuu"), ""))

        val current = TextFieldValue("记录 #主 后续", TextRange(5))
        val active = detectActiveTagInput(current)!!
        val applied = applyTagSuggestion(current, active, "主动")
        assertEquals("记录 #主动  后续", applied.text)
        assertEquals(TextRange(7), applied.selection)
        assertNull(applied.composition)
    }

    @Test
    fun resolveTransformedOffset_and_popupPlacement_handleAboveFlipAndClamp() {
        val raw = "${buildMemoReferenceToken("id-1")} #测试"
        val vt = MemoReferenceVisualTransformation(
            resolveLabel = { "@摘要" },
            highlightColor = Color.Blue,
            tagHighlightColor = Color.Cyan,
        )
        val rawHashIndex = raw.indexOf('#')
        val transformedHashIndex = resolveTransformedOffset(raw, rawHashIndex, vt)
        assertEquals("@摘要 ".length, transformedHashIndex)

        // Full-height editor with cursor near bottom -> placed above cursor
        val bottomConstraint = computeTagPopupConstraint(
            containerWidth = 1000,
            anchorTop = 900,
            anchorBottom = 960,
            viewportTop = 0,
            viewportBottom = 1000,
            horizontalMargin = 40,
            topMargin = 20,
            gap = 24,
            minWidth = 500,
            maxWidth = 850,
            maxHeight = 600,
            minAboveHeight = 160,
        )
        assertTrue(bottomConstraint.placeAbove)
        assertEquals(800, bottomConstraint.popupWidth)
        assertEquals(600, bottomConstraint.maxPopupHeight)
        val (xBottom, yBottom) = computeTagPopupPosition(
            containerWidth = 1000,
            containerHeight = 1200,
            anchorX = 60,
            constraint = bottomConstraint,
            measuredWidth = 800,
            measuredHeight = 400,
            horizontalMargin = 40,
            topMargin = 20,
            gap = 24,
        )
        assertEquals(60, xBottom)
        assertEquals(900 - 24 - 400, yBottom)

        // Cursor on top row with insufficient space above -> flips below cursor
        val topConstraint = computeTagPopupConstraint(
            containerWidth = 1000,
            anchorTop = 30,
            anchorBottom = 90,
            viewportTop = 0,
            viewportBottom = 1000,
            horizontalMargin = 40,
            topMargin = 20,
            gap = 24,
            minWidth = 500,
            maxWidth = 850,
            maxHeight = 600,
            minAboveHeight = 160,
        )
        assertFalse(topConstraint.placeAbove)
        val (xClampedRight, yBelow) = computeTagPopupPosition(
            containerWidth = 1000,
            containerHeight = 1200,
            anchorX = 700,
            constraint = topConstraint,
            measuredWidth = 800,
            measuredHeight = 140,
            horizontalMargin = 40,
            topMargin = 20,
            gap = 24,
        )
        assertEquals(1000 - 800 - 40, xClampedRight)
        assertEquals(90 + 24, yBelow)
    }

    @Test
    fun visualTransformation_highlightsTagsAloneAndBesideReferences() {
        val tagColor = Color(0xFF5B86E5)
        val refColor = Color(0xFF4A78D6)
        val vt = MemoReferenceVisualTransformation(
            resolveLabel = { "@摘要" },
            highlightColor = refColor,
            tagHighlightColor = tagColor,
        )

        // Plain text with bare '#' and '#接接接'
        val plainOnly = vt.filter(AnnotatedString("#接接接 正文 #"))
        assertEquals("#接接接 正文 #", plainOnly.text.text)
        assertEquals(1, plainOnly.text.spanStyles.size)
        val span = plainOnly.text.spanStyles.single()
        assertEquals(0, span.start)
        assertEquals(4, span.end)
        assertEquals(tagColor, span.item.color)

        // Mixed reference + tag maintains strictly monotonic offset mapping
        val raw = "#开头 ${buildMemoReferenceToken("id-1")} #结尾"
        val mixed = vt.filter(AnnotatedString(raw))
        assertEquals("#开头 @摘要 #结尾", mixed.text.text)
        assertEquals(3, mixed.text.spanStyles.size)

        val mapping = mixed.offsetMapping
        var prevTrans = -1
        for (orig in 0..raw.length) {
            val trans = mapping.originalToTransformed(orig)
            assertTrue(trans in 0..mixed.text.length && trans >= prevTrans)
            prevTrans = trans
        }
        var prevOrig = -1
        for (trans in 0..mixed.text.length) {
            val orig = mapping.transformedToOriginal(trans)
            assertTrue(orig in 0..raw.length && orig >= prevOrig)
            prevOrig = orig
        }
    }
}
