package me.mudkip.moememos.util

import androidx.compose.ui.graphics.Color
import me.mudkip.moememos.data.model.ShareImageDisplayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

class ShareCardFormatterTest {

    @Test
    fun extractOrderedCustomTags_preservesOrderAndSkipsCodeAndLinks() {
        val md = """
            第一句 #生活 和 #心情 再来 #生活
            `#notATag` [link](https://example.com/#frag) \#escaped
            ```
            #codeBlockTag
            ```
            #读书/摘录
        """.trimIndent()
        assertEquals(listOf("生活", "心情", "读书/摘录"), extractOrderedCustomTags(md))
    }

    @Test
    fun parseShareCardContent_stripsStandaloneTagLinesAndKeepsInlineTags() {
        val text = """
            今天去吃了 #火锅 很开心

            #生活 #美食
        """.trimIndent()

        val withTags = parseShareCardContent(text, showTags = true)
        assertEquals("今天去吃了 #火锅 很开心", withTags.bodyText)
        assertEquals(listOf("火锅", "生活", "美食"), withTags.tags)

        val withoutTags = parseShareCardContent(text, showTags = false)
        assertEquals("今天去吃了 火锅 很开心", withoutTags.bodyText)
        assertEquals(listOf("火锅", "生活", "美食"), withoutTags.tags)
    }

    @Test
    fun parseShareCardContent_preservesHashLineInsideCodeFence() {
        val text = """
            示例：
            ```bash
            #comment
            ```
            #tag
        """.trimIndent()

        val parsed = parseShareCardContent(text, showTags = true)
        assertTrue(parsed.bodyText.contains("#comment"))
        assertFalse(parsed.bodyText.contains("#tag"))
        assertEquals(listOf("tag"), parsed.tags)
    }

    @Test
    fun computeShareImageGridPlan_respectsDisplayModes() {
        val all = computeShareImageGridPlan(12, ShareImageDisplayMode.ALL)
        assertEquals(12, all.visibleCount)
        assertEquals(0, all.overflowCount)
        assertEquals(3, all.columns)

        val upTo6 = computeShareImageGridPlan(10, ShareImageDisplayMode.UP_TO_6)
        assertEquals(6, upTo6.visibleCount)
        assertEquals(4, upTo6.overflowCount)

        val upTo9 = computeShareImageGridPlan(10, ShareImageDisplayMode.UP_TO_9)
        assertEquals(9, upTo9.visibleCount)
        assertEquals(1, upTo9.overflowCount)

        val none = computeShareImageGridPlan(5, ShareImageDisplayMode.NONE)
        assertEquals(0, none.visibleCount)
        assertEquals(0, none.overflowCount)
    }

    @Test
    fun buildShareCardAnnotatedBody_formatsMarkdownCleanly() {
        val md = """
            # 标题
            - [ ] 待办
            - [x] 已完成
            - 列表项
            > 引用内容
            **粗体** 和 `code` 以及 [链接](https://example.com)
        """.trimIndent()

        val result = buildShareCardAnnotatedBody(
            bodyText = md,
            accentColor = Color.Green,
            codeBgColor = Color.LightGray,
            mutedColor = Color.Gray,
        )
        val plain = result.text
        assertTrue(plain.contains("标题"))
        assertFalse(plain.contains("# 标题"))
        assertTrue(plain.contains("☐ 待办"))
        assertTrue(plain.contains("☑ 已完成"))
        assertTrue(plain.contains("• 列表项"))
        assertTrue(plain.contains("▎ 引用内容"))
        assertTrue(plain.contains("粗体"))
        assertTrue(plain.contains("链接"))
        assertFalse(plain.contains("https://example.com"))
    }

    @Test
    fun formatShareCardDate_returnsZeroPaddedFields() {
        val instant = Instant.parse("2026-11-05T08:09:00Z")
        val info = formatShareCardDate(instant, zoneId = ZoneOffset.UTC, locale = Locale.US)
        assertEquals("2026", info.year)
        assertEquals("11", info.month)
        assertEquals("05", info.day)
        assertEquals("08:09", info.time)
        assertEquals("NOV", info.monthEn)
        assertEquals(null, info.lunarLabel)
    }
}
