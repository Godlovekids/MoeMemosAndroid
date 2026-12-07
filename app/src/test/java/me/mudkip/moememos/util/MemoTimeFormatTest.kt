package me.mudkip.moememos.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class MemoTimeFormatTest {
    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val today: LocalDate = LocalDate.of(2026, 12, 5)

    private fun instantOf(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime.of(year, month, day, hour, minute, 45).atZone(zone).toInstant()

    @Test
    fun formatsTodayWithoutSeconds() {
        val result = formatMemoSmartTime(
            instant = instantOf(2026, 12, 5, 9, 5),
            todayPattern = "今天 %1\$s",
            yesterdayPattern = "昨天 %1\$s",
            zoneId = zone,
            today = today,
        )
        assertEquals("今天 09:05", result)
    }

    @Test
    fun formatsYesterdayWithoutSeconds() {
        val result = formatMemoSmartTime(
            instant = instantOf(2026, 12, 4, 21, 15),
            todayPattern = "Today %1\$s",
            yesterdayPattern = "Yesterday %1\$s",
            zoneId = zone,
            today = today,
        )
        assertEquals("Yesterday 21:15", result)
    }

    @Test
    fun formatsSameYearWithMonthDayAndTime() {
        val result = formatMemoSmartTime(
            instant = instantOf(2026, 3, 18, 18, 40),
            todayPattern = "今天 %1\$s",
            yesterdayPattern = "昨天 %1\$s",
            zoneId = zone,
            today = today,
        )
        assertEquals("03-18 18:40", result)
    }

    @Test
    fun formatsPreviousYearWithFullDateAndTime() {
        val result = formatMemoSmartTime(
            instant = instantOf(2025, 11, 8, 7, 30),
            todayPattern = "今天 %1\$s",
            yesterdayPattern = "昨天 %1\$s",
            zoneId = zone,
            today = today,
        )
        assertEquals("2025-11-08 07:30", result)
    }

    @Test
    fun formatsFutureSameYearDateWithoutTodayLabel() {
        val result = formatMemoSmartTime(
            instant = instantOf(2026, 12, 6, 10, 0),
            todayPattern = "今天 %1\$s",
            yesterdayPattern = "昨天 %1\$s",
            zoneId = zone,
            today = today,
        )
        assertEquals("12-06 10:00", result)
    }

    @Test
    fun formatsFullTimeWithoutSeconds() {
        assertEquals(
            "2026-12-05 13:40",
            formatMemoFullTime(instantOf(2026, 12, 5, 13, 40), zone)
        )
    }
}
