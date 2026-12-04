package me.mudkip.moememos.util

import me.mudkip.moememos.data.local.entity.MemoEntity
import me.mudkip.moememos.data.model.MemoVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MemoReferenceTest {
    @Test
    fun extractMemoReferenceIds_deduplicatesAndPreservesOrder() {
        val id1 = "11111111-1111-1111-1111-111111111111"
        val id2 = "22222222-2222-2222-2222-222222222222"
        val text = "先看 ${buildMemoReferenceToken(id1)} 再看 ${buildMemoReferenceToken(id2)} 又看 ${buildMemoReferenceToken(id1)}"
        assertEquals(listOf(id1, id2), extractMemoReferenceIds(text))
    }

    @Test
    fun extractMemoReferenceIds_ignoresCodeSpanAndCodeFence() {
        val id1 = "aaa"
        val id2 = "bbb"
        val id3 = "ccc"
        val text = buildString {
            appendLine("正文 ${buildMemoReferenceToken(id1)}")
            appendLine("行内代码 `${buildMemoReferenceToken(id2)}`")
            appendLine("```")
            appendLine(buildMemoReferenceToken(id3))
            appendLine("```")
        }
        assertEquals(listOf(id1), extractMemoReferenceIds(text))
    }

    @Test
    fun parseMemoIdFromUri_parsesValidAndRejectsInvalid() {
        assertEquals("abc-123", parseMemoIdFromUri("moememos://memo/abc-123"))
        assertNull(parseMemoIdFromUri("moememos://memo/"))
        assertNull(parseMemoIdFromUri("moememos://tag/abc"))
        assertNull(parseMemoIdFromUri("https://example.com"))
    }

    @Test
    fun shouldTriggerAt_handlesChineseFullWidthAndEmailGuard() {
        assertTrue(shouldTriggerAt("@", 0))
        assertTrue(shouldTriggerAt("＠", 0))
        assertTrue(shouldTriggerAt("今天想到@", 4))
        assertTrue(shouldTriggerAt("今天想到＠", 4))
        assertTrue(shouldTriggerAt("hello @", 6))
        assertTrue(shouldTriggerAt("第一行\n@", 4))
        assertTrue(shouldTriggerAt("，@", 1))

        assertFalse(shouldTriggerAt("test@", 4))
        assertFalse(shouldTriggerAt("ABC@", 3))
        assertFalse(shouldTriggerAt("user123@", 7))
        assertFalse(shouldTriggerAt("test＠", 4))
        assertFalse(shouldTriggerAt("abc", 1))
    }

    @Test
    fun toFooterPreviewText_stripsLinksOrFallsBackToRefCount() {
        val id1 = "id-1"
        val id2 = "id-2"
        val mixed = "${buildMemoReferenceToken(id1)}\nbbbbbb\nnjjjj ${buildMemoReferenceToken(id2)}"
        assertEquals("bbbbbb njjjj", toFooterPreviewText(mixed) { "[引用了 $it 条笔记]" })

        val onlyRefs = "${buildMemoReferenceToken(id1)} ${buildMemoReferenceToken(id2)}"
        assertEquals("[引用了 2 条笔记]", toFooterPreviewText(onlyRefs) { "[引用了 $it 条笔记]" })
    }

    @Test
    fun toPlainSummary_replacesTokensWithReadableLabelsAndPreservesNewlines() {
        val id1 = "id-1"
        val id2 = "id-2"
        val text = "第一行 ${buildMemoReferenceToken(id1)}\n第二行 ${buildMemoReferenceToken(id2)}"
        val resolved = mapOf(id1 to "原本我以为我已经习惯了一个人了")

        val preserved = toPlainSummary(
            text = text,
            resolveContent = { resolved[it] },
            refPrefix = "引用",
            deletedLabel = "笔记已删除",
            collapseWhitespace = false,
            maxSnippetCodePoints = 6,
        )
        assertEquals("第一行 [引用: 原本我以为我…]\n第二行 [笔记已删除]", preserved)

        val collapsed = toPlainSummary(
            text = text,
            resolveContent = { resolved[it] },
            refPrefix = "引用",
            deletedLabel = "笔记已删除",
            collapseWhitespace = true,
            maxSnippetCodePoints = 6,
        )
        assertEquals("第一行 [引用: 原本我以为我…] 第二行 [笔记已删除]", collapsed)
    }

    @Test
    fun buildEditorReferenceLabel_stripsMarkdownPrefixesAndTruncates() {
        assertEquals(
            "@原本我以为我已经…",
            buildEditorReferenceLabel("# 原本我以为我已经习惯了一个人了", "笔记已删除", "引用", maxCodePoints = 8)
        )
        assertEquals(
            "@笔记已删除",
            buildEditorReferenceLabel(null, "笔记已删除", "引用")
        )
        assertEquals(
            "@引用",
            buildEditorReferenceLabel(buildMemoReferenceToken("other"), "笔记已删除", "引用")
        )
    }

    @Test
    fun buildMemoRelationsIndex_handlesActiveArchivedDeletedAndSelfRef() {
        fun entity(id: String, content: String, epochSec: Long, archived: Boolean = false) = MemoEntity(
            identifier = id,
            accountKey = "local",
            content = content,
            date = Instant.ofEpochSecond(epochSec),
            visibility = MemoVisibility.PRIVATE,
            pinned = false,
            archived = archived,
        )

        val a = entity("A", "卡片A", 100)
        val b = entity("B", "卡片B（归档）", 200, archived = true)
        val c = entity(
            "C",
            "引用 ${buildMemoReferenceToken("A")} 和 ${buildMemoReferenceToken("B")} 再引用 ${buildMemoReferenceToken("A")} 自身 ${buildMemoReferenceToken("C")} 已删 ${buildMemoReferenceToken("DELETED")}",
            300
        )
        val d = entity("D", "也引用 ${buildMemoReferenceToken("A")}", 400)

        val index = buildMemoRelationsIndex(activeMemos = listOf(a, c, d), archivedMemos = listOf(b))

        assertEquals(listOf("A", "B", "DELETED"), index.outgoingIds("C"))
        assertEquals(listOf("D", "C"), index.incomingIds("A"))
        assertEquals(listOf("C"), index.incomingIds("B"))
        assertEquals(b, index.findMemo("B"))
        assertNull(index.findMemo("DELETED"))
    }
}
