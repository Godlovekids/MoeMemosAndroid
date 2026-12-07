package me.mudkip.moememos.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import me.mudkip.moememos.data.model.ShareImageDisplayMode
import me.mudkip.moememos.ui.component.MemoImageGridPlan
import me.mudkip.moememos.ui.component.computeMemoImageGridPlan
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class ShareCardParsedContent(
    val bodyText: String,
    val tags: List<String>,
    val charCount: Int,
)

data class ShareCardDateInfo(
    val year: String,
    val month: String,
    val day: String,
    val time: String,
    val weekday: String,
    val monthEn: String,
    val lunarLabel: String?,
)

private val headingLineRegex = Regex("""^(#{1,6})\s+(.+)$""")
private val checkboxLineRegex = Regex("""^(\s*)[-*+]\s+\[([ xX])]\s+(.*)$""")
private val bulletLineRegex = Regex("""^(\s*)[-*+]\s+(.*)$""")
private val quoteLineRegex = Regex("""^>\s?(.*)$""")
private val horizontalRuleRegex = Regex("""^\s*([-*_])\1{2,}\s*$""")
private val inlineMarkdownRegex = Regex(
    """(!\[([^]]*)]\([^)]+\))|(\[([^]]+)]\([^)]+\))|(`([^`]+)`)|(\*\*(.+?)\*\*)|(__(.+?)__)|(~~(.+?)~~)|(\*([^*]+)\*)"""
)

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

private val chineseMonths = arrayOf(
    "正月", "二月", "三月", "四月", "五月", "六月",
    "七月", "八月", "九月", "十月", "冬月", "腊月",
)

private val chineseDays = arrayOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
)

/**
 * Extracts valid custom `#tags` in order of appearance, skipping code blocks, links, and escaped hashes.
 */
fun extractOrderedCustomTags(markdownText: String): List<String> {
    if (!markdownText.contains('#')) return emptyList()
    val parsedTree = parseMarkdown(markdownText)
    val ordered = LinkedHashSet<String>()
    findCustomTagMatches(markdownText).forEach { result ->
        val node = parsedTree.findNodeAtPosition(result.range.first)
        if (node != null && isCustomTagSupportedNode(node)) {
            ordered.add(getCustomTagName(result))
        }
    }
    return ordered.toList()
}

/**
 * Prepares memo text for share-card rendering:
 * - Preserves unique custom tags in order of appearance.
 * - Drops standalone tag-only lines (outside fenced code blocks) so they are rendered cleanly
 *   as template tag chips instead of duplicated in the body.
 * - Keeps inline tags inside sentences intact (stripping only the `#` when [showTags] is false).
 */
fun parseShareCardContent(
    resolvedContent: String,
    showTags: Boolean,
): ShareCardParsedContent {
    val tags = extractOrderedCustomTags(resolvedContent)
    val tagSet = tags.toHashSet()
    val cleanedLines = ArrayList<String>()
    var inCodeFence = false

    val lines = resolvedContent.replace("\r\n", "\n").split('\n')
    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
            inCodeFence = !inCodeFence
            cleanedLines.add(line)
            continue
        }
        if (inCodeFence || tagSet.isEmpty() || !line.contains('#')) {
            cleanedLines.add(line)
            continue
        }
        val matches = findCustomTagMatches(line)
            .filter { getCustomTagName(it) in tagSet }
            .toList()
        if (matches.isEmpty()) {
            cleanedLines.add(line)
            continue
        }
        val withoutTags = removeRanges(line, matches.map { it.range }).trim()
        if (withoutTags.isEmpty()) {
            // Standalone tag-only line: lifted into the card's dedicated tag chip row.
            continue
        }
        val processedLine = if (showTags) {
            line
        } else {
            stripHashPrefixes(line, matches)
        }
        cleanedLines.add(processedLine)
    }

    val bodyText = collapseEdgeBlankLines(cleanedLines)
    val charCount = countMemoWords(resolvedContent)
    return ShareCardParsedContent(
        bodyText = bodyText,
        tags = tags,
        charCount = charCount,
    )
}

/**
 * Resolves the adaptive image grid plan for the share card according to user configuration.
 */
internal fun computeShareImageGridPlan(
    totalImages: Int,
    mode: ShareImageDisplayMode,
): MemoImageGridPlan {
    if (totalImages <= 0 || mode == ShareImageDisplayMode.NONE) {
        return MemoImageGridPlan(visibleCount = 0, overflowCount = 0, columns = 1, aspectRatio = 1f)
    }
    return when (mode) {
        ShareImageDisplayMode.ALL -> computeMemoImageGridPlan(totalImages = totalImages, previewMode = false)
        ShareImageDisplayMode.UP_TO_6 -> computeMemoImageGridPlan(
            totalImages = totalImages,
            previewMode = true,
            maxPreviewImages = 6,
        )
        ShareImageDisplayMode.UP_TO_9 -> computeMemoImageGridPlan(
            totalImages = totalImages,
            previewMode = true,
            maxPreviewImages = 9,
        )
        ShareImageDisplayMode.NONE -> MemoImageGridPlan(0, 0, 1, 1f)
    }
}

/**
 * Converts common Markdown syntax to an [AnnotatedString] styled to harmonize with any share template palette.
 */
fun buildShareCardAnnotatedBody(
    bodyText: String,
    accentColor: Color,
    codeBgColor: Color,
    mutedColor: Color,
): AnnotatedString = buildAnnotatedString {
    val lines = bodyText.replace("\r\n", "\n").split('\n')
    var inCodeFence = false
    var wroteAny = false

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
            inCodeFence = !inCodeFence
            continue
        }
        if (wroteAny) {
            append('\n')
        }
        wroteAny = true

        if (inCodeFence) {
            withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 0.88.em,
                    background = codeBgColor,
                )
            ) {
                append(rawLine.ifEmpty { " " })
            }
            continue
        }

        if (horizontalRuleRegex.matches(rawLine)) {
            withStyle(SpanStyle(color = mutedColor)) {
                append("──────────")
            }
            continue
        }

        val headingMatch = headingLineRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val scale = when (level) {
                1 -> 1.20.em
                2 -> 1.12.em
                else -> 1.05.em
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = scale)) {
                appendInlineMarkdown(headingMatch.groupValues[2], accentColor, codeBgColor)
            }
            continue
        }

        val checkboxMatch = checkboxLineRegex.matchEntire(rawLine)
        if (checkboxMatch != null) {
            val indent = checkboxMatch.groupValues[1]
            val checked = checkboxMatch.groupValues[2].equals("x", ignoreCase = true)
            val content = checkboxMatch.groupValues[3]
            append(indent)
            withStyle(SpanStyle(color = if (checked) accentColor else mutedColor)) {
                append(if (checked) "☑ " else "☐ ")
            }
            if (checked) {
                withStyle(SpanStyle(color = mutedColor, textDecoration = TextDecoration.LineThrough)) {
                    appendInlineMarkdown(content, accentColor, codeBgColor)
                }
            } else {
                appendInlineMarkdown(content, accentColor, codeBgColor)
            }
            continue
        }

        val bulletMatch = bulletLineRegex.matchEntire(rawLine)
        if (bulletMatch != null) {
            append(bulletMatch.groupValues[1])
            withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                append("• ")
            }
            appendInlineMarkdown(bulletMatch.groupValues[2], accentColor, codeBgColor)
            continue
        }

        val quoteMatch = quoteLineRegex.matchEntire(trimmed)
        if (quoteMatch != null) {
            withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                append("▎ ")
            }
            withStyle(SpanStyle(color = mutedColor)) {
                appendInlineMarkdown(quoteMatch.groupValues[1], accentColor, codeBgColor)
            }
            continue
        }

        appendInlineMarkdown(rawLine, accentColor, codeBgColor)
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    line: String,
    accentColor: Color,
    codeBgColor: Color,
) {
    var cursor = 0
    for (match in inlineMarkdownRegex.findAll(line)) {
        if (match.range.first > cursor) {
            append(line.substring(cursor, match.range.first))
        }
        when {
            match.groups[1] != null -> {
                val alt = match.groupValues[2].trim()
                if (alt.isNotEmpty()) {
                    withStyle(SpanStyle(color = accentColor)) {
                        append("[$alt]")
                    }
                }
            }
            match.groups[3] != null -> {
                withStyle(SpanStyle(color = accentColor)) {
                    append(match.groupValues[4])
                }
            }
            match.groups[5] != null -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 0.90.em,
                        background = codeBgColor,
                    )
                ) {
                    append(" ${match.groupValues[6]} ")
                }
            }
            match.groups[7] != null -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(match.groupValues[8])
                }
            }
            match.groups[9] != null -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(match.groupValues[10])
                }
            }
            match.groups[11] != null -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    append(match.groupValues[12])
                }
            }
            match.groups[13] != null -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(match.groupValues[14])
                }
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < line.length) {
        append(line.substring(cursor))
    }
}

fun formatShareCardDate(
    instant: Instant,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): ShareCardDateInfo {
    val zoned = instant.atZone(zoneId)
    val year = String.format(Locale.US, "%04d", zoned.year)
    val month = String.format(Locale.US, "%02d", zoned.monthValue)
    val day = String.format(Locale.US, "%02d", zoned.dayOfMonth)
    val time = timeFormatter.format(zoned)
    val weekday = zoned.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val monthEn = zoned.month.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(Locale.US)
    val lunar = if (locale.language.equals("zh", ignoreCase = true)) {
        formatChineseLunarDate(instant.toEpochMilli(), zoneId.id)
    } else {
        null
    }
    return ShareCardDateInfo(
        year = year,
        month = month,
        day = day,
        time = time,
        weekday = weekday,
        monthEn = monthEn,
        lunarLabel = lunar,
    )
}

internal fun formatChineseLunarDate(epochMillis: Long, timeZoneId: String): String? {
    return runCatching {
        val calendar = android.icu.util.ChineseCalendar()
        calendar.timeZone = android.icu.util.TimeZone.getTimeZone(timeZoneId)
        calendar.timeInMillis = epochMillis
        val monthIndex = calendar.get(android.icu.util.Calendar.MONTH)
        val dayIndex = calendar.get(android.icu.util.Calendar.DAY_OF_MONTH) - 1
        val isLeap = calendar.get(android.icu.util.ChineseCalendar.IS_LEAP_MONTH) == 1
        if (monthIndex !in chineseMonths.indices || dayIndex !in chineseDays.indices) {
            return@runCatching null
        }
        val leapPrefix = if (isLeap) "闰" else ""
        "农历$leapPrefix${chineseMonths[monthIndex]}${chineseDays[dayIndex]}"
    }.getOrNull()
}

private fun removeRanges(text: String, ranges: List<IntRange>): String {
    val sb = StringBuilder(text.length)
    var cursor = 0
    for (range in ranges) {
        if (range.first > cursor) {
            sb.append(text, cursor, range.first)
        }
        cursor = (range.last + 1).coerceAtLeast(cursor)
    }
    if (cursor < text.length) {
        sb.append(text, cursor, text.length)
    }
    return sb.toString()
}

private fun stripHashPrefixes(line: String, matches: List<MatchResult>): String {
    val sb = StringBuilder(line.length)
    var cursor = 0
    for (match in matches) {
        if (match.range.first > cursor) {
            sb.append(line, cursor, match.range.first)
        }
        sb.append(getCustomTagName(match))
        cursor = match.range.last + 1
    }
    if (cursor < line.length) {
        sb.append(line, cursor, line.length)
    }
    return sb.toString()
}

private fun collapseEdgeBlankLines(lines: List<String>): String {
    var start = 0
    while (start < lines.size && lines[start].isBlank()) start++
    var end = lines.lastIndex
    while (end >= start && lines[end].isBlank()) end--
    if (start > end) return ""
    val result = ArrayList<String>(end - start + 1)
    var consecutiveBlanks = 0
    for (i in start..end) {
        val line = lines[i]
        if (line.isBlank()) {
            consecutiveBlanks++
            if (consecutiveBlanks <= 2) {
                result.add("")
            }
        } else {
            consecutiveBlanks = 0
            result.add(line)
        }
    }
    return result.joinToString("\n")
}
