package me.mudkip.moememos.util

import me.mudkip.moememos.data.local.entity.MemoEntity
import me.mudkip.moememos.data.model.MemoVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class MemoStatisticsTest {
    private val zone = ZoneOffset.UTC

    private fun memo(id: String, content: String, date: LocalDate, deleted: Boolean = false): MemoEntity {
        return MemoEntity(
            identifier = id,
            accountKey = "local",
            content = content,
            date = date.atTime(10, 0).toInstant(zone),
            visibility = MemoVisibility.PRIVATE,
            pinned = false,
            isDeleted = deleted,
        )
    }

    @Test
    fun countMemoWords_stripsReferencesAndWhitespace() {
        val text = "今天 心情\n很好 ${buildMemoReferenceToken("12345678-aaaa-bbbb-cccc-1234567890ab")}"
        assertEquals(6, countMemoWords(text))
    }

    @Test
    fun formatCompactCount_formatsBelowAndAboveThousand() {
        assertEquals("0", formatCompactCount(0))
        assertEquals("999", formatCompactCount(999))
        assertEquals("1K", formatCompactCount(1000))
        assertEquals("24.1K", formatCompactCount(24120))
    }

    @Test
    fun buildMemoStatistics_aggregatesMonthlyAndYearlyAccurately() {
        val today = LocalDate.of(2026, 12, 4)
        val memos = listOf(
            memo("1", "十二月第一条", LocalDate.of(2026, 12, 4)),
            memo("2", "十二月第二条 ${buildMemoReferenceToken("1")}", LocalDate.of(2026, 12, 4)),
            memo("3", "十一月记录", LocalDate.of(2026, 11, 16)),
            memo("4", "去年记录", LocalDate.of(2025, 8, 2)),
            memo("5", "已删除不计入", LocalDate.of(2026, 12, 1), deleted = true),
        )

        val summary = buildMemoStatistics(memos, zoneId = zone, today = today)
        assertEquals(4, summary.totalMemos)
        assertEquals(3, summary.totalActiveDays)

        val dec = summary.monthlyStats.first { it.yearMonth == YearMonth.of(2026, 12) }
        assertEquals(2, dec.memoCount)
        assertEquals(12, dec.wordCount)
        assertEquals(1, dec.activeDays)
        assertEquals(2, dec.days[4]?.memoCount)

        val year2026 = summary.yearlyStats.first { it.year == 2026 }
        assertEquals(3, year2026.totalMemos)
        assertEquals(2, year2026.totalActiveDays)
        assertEquals(2, year2026.monthlyMemos[11]) // Dec
        assertEquals(1, year2026.monthlyMemos[10]) // Nov
        assertEquals(1, year2026.monthlyActiveDays[11])

        val year2025 = summary.yearlyStats.first { it.year == 2025 }
        assertEquals(1, year2025.totalMemos)
        assertEquals(1, year2025.monthlyMemos[7]) // Aug
        assertTrue(summary.yearlyStats.map { it.year } == listOf(2026, 2025))
    }
}
