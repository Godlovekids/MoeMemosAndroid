package me.mudkip.moememos.util

import me.mudkip.moememos.data.local.entity.MemoEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

data class DayStat(
    val date: LocalDate,
    val memoCount: Int,
    val wordCount: Int,
)

data class MonthStat(
    val yearMonth: YearMonth,
    val memoCount: Int,
    val wordCount: Int,
    val activeDays: Int,
    val days: Map<Int, DayStat>,
)

data class YearStat(
    val year: Int,
    val totalMemos: Int,
    val totalWords: Int,
    val totalActiveDays: Int,
    val monthlyMemos: List<Int>,
    val monthlyWords: List<Int>,
    val monthlyActiveDays: List<Int>,
)

data class MemoStatisticsSummary(
    val totalMemos: Int = 0,
    val totalActiveDays: Int = 0,
    val dailyCounts: Map<LocalDate, Int> = emptyMap(),
    val monthlyStats: List<MonthStat> = emptyList(),
    val yearlyStats: List<YearStat> = emptyList(),
)

/**
 * Counts non-whitespace Unicode code points after stripping memo reference links.
 */
fun countMemoWords(content: String): Int {
    val cleaned = stripMemoReferences(content)
    var count = 0
    var index = 0
    while (index < cleaned.length) {
        val cp = cleaned.codePointAt(index)
        if (!Character.isWhitespace(cp)) {
            count++
        }
        index += Character.charCount(cp)
    }
    return count
}

/**
 * Formats large counts concisely, e.g. `24100` -> `24.1K`, `860` -> `860`.
 */
fun formatCompactCount(count: Int): String {
    if (count < 1000) return count.toString()
    val value = count / 1000.0
    val formatted = String.format(Locale.US, "%.1f", value)
    return "${formatted.removeSuffix(".0")}K"
}

/**
 * Computes a clean top tick value for a 3-tick (0 / mid / max) bar chart axis.
 */
fun niceChartMax(rawMax: Int): Int {
    if (rawMax <= 0) return 2
    if (rawMax <= 2) return 2
    val even = if (rawMax % 2 == 0) rawMax else rawMax + 1
    return when {
        even <= 12 -> even
        even <= 20 -> ((even + 1) / 2) * 2
        even <= 100 -> ((even + 9) / 10) * 10
        even <= 1000 -> ((even + 99) / 100) * 100
        else -> ((even + 999) / 1000) * 1000
    }
}

fun buildMemoStatistics(
    memos: List<MemoEntity>,
    zoneId: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zoneId),
): MemoStatisticsSummary {
    val validMemos = memos.filterNot { it.isDeleted }
    val dayMemoCounts = HashMap<LocalDate, Int>()
    val dayWordCounts = HashMap<LocalDate, Int>()

    for (memo in validMemos) {
        val localDate = memo.date.atZone(zoneId).toLocalDate()
        dayMemoCounts[localDate] = (dayMemoCounts[localDate] ?: 0) + 1
        dayWordCounts[localDate] = (dayWordCounts[localDate] ?: 0) + countMemoWords(memo.content)
    }

    val dayStatsByDate = dayMemoCounts.mapValues { (date, count) ->
        DayStat(date = date, memoCount = count, wordCount = dayWordCounts[date] ?: 0)
    }

    val currentMonth = YearMonth.from(today)
    val earliestDate = dayStatsByDate.keys.minOrNull()
    val earliestMonth = earliestDate?.let { YearMonth.from(it) } ?: currentMonth
    val minMonth = minOf(earliestMonth, currentMonth.minusMonths(2))
        .coerceAtLeast(currentMonth.minusMonths(119))

    val monthlyStats = ArrayList<MonthStat>()
    var cursorMonth = currentMonth
    while (!cursorMonth.isBefore(minMonth)) {
        val monthDays = HashMap<Int, DayStat>()
        var memoCount = 0
        var wordCount = 0
        for (dayOfMonth in 1..cursorMonth.lengthOfMonth()) {
            val d = cursorMonth.atDay(dayOfMonth)
            val stat = dayStatsByDate[d]
            if (stat != null) {
                monthDays[dayOfMonth] = stat
                memoCount += stat.memoCount
                wordCount += stat.wordCount
            }
        }
        monthlyStats.add(
            MonthStat(
                yearMonth = cursorMonth,
                memoCount = memoCount,
                wordCount = wordCount,
                activeDays = monthDays.size,
                days = monthDays,
            )
        )
        cursorMonth = cursorMonth.minusMonths(1)
    }

    val currentYear = today.year
    val earliestYear = (earliestDate?.year ?: currentYear).coerceIn(currentYear - 10, currentYear)
    val yearlyStats = ArrayList<YearStat>()
    for (year in currentYear downTo earliestYear) {
        val mMemos = IntArray(12)
        val mWords = IntArray(12)
        val mDays = IntArray(12)
        var yMemos = 0
        var yWords = 0
        var yDays = 0
        for ((date, stat) in dayStatsByDate) {
            if (date.year != year) continue
            val mIdx = date.monthValue - 1
            mMemos[mIdx] += stat.memoCount
            mWords[mIdx] += stat.wordCount
            mDays[mIdx] += 1
            yMemos += stat.memoCount
            yWords += stat.wordCount
            yDays += 1
        }
        yearlyStats.add(
            YearStat(
                year = year,
                totalMemos = yMemos,
                totalWords = yWords,
                totalActiveDays = yDays,
                monthlyMemos = mMemos.toList(),
                monthlyWords = mWords.toList(),
                monthlyActiveDays = mDays.toList(),
            )
        )
    }

    return MemoStatisticsSummary(
        totalMemos = validMemos.size,
        totalActiveDays = dayStatsByDate.size,
        dailyCounts = dayMemoCounts,
        monthlyStats = monthlyStats,
        yearlyStats = yearlyStats,
    )
}
