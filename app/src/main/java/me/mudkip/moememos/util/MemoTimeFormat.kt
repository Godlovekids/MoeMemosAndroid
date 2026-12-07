package me.mudkip.moememos.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeOnlyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val SameYearDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")
private val FullDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

fun formatMemoSmartTime(
    instant: Instant,
    todayPattern: String,
    yesterdayPattern: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zoneId),
): String {
    val target = instant.atZone(zoneId)
    val targetDate = target.toLocalDate()
    val timeText = TimeOnlyFormatter.format(target)
    return when {
        targetDate == today -> String.format(Locale.getDefault(), todayPattern, timeText)
        targetDate == today.minusDays(1) -> String.format(Locale.getDefault(), yesterdayPattern, timeText)
        targetDate.year == today.year -> SameYearDateTimeFormatter.format(target)
        else -> FullDateTimeFormatter.format(target)
    }
}

fun formatMemoFullTime(
    instant: Instant,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String = FullDateTimeFormatter.format(instant.atZone(zoneId))
