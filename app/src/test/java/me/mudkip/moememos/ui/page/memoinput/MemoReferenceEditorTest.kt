package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import me.mudkip.moememos.util.buildMemoReferenceToken
import org.junit.Assert.assertEquals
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
}
