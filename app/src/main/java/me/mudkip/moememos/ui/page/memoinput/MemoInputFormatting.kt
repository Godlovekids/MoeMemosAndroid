package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal const val LIST_INDENT_STEP = 4
internal const val LIST_INDENT_UNIT = "    "
internal const val MAX_LIST_INDENT_LEVEL = 6

private val ORDERED_LINE_PREFIX_REGEX = Regex("""^(\d{1,6})([.)]) """)
private val TODO_PREFIXES = listOf("- [ ] ", "- [x] ", "- [X] ")
private val BULLET_PREFIXES = listOf("- ", "* ")
private val HEADING_PREFIXES = listOf("### ", "## ", "# ")

internal enum class MarkdownFormat(
    val label: String,
    val prefix: String,
    val suffix: String = "",
    val isLinePrefix: Boolean = false
) {
    H1("H1", "# ", isLinePrefix = true),
    H2("H2", "## ", isLinePrefix = true),
    H3("H3", "### ", isLinePrefix = true),
    BOLD("B", "**", "**"),
    ITALIC("I", "*", "*"),
    STRIKETHROUGH("S", "~~", "~~"),
    BULLET("•", "- ", isLinePrefix = true),
    NUMBERED("1.", "1. ", isLinePrefix = true)
}

internal enum class ActiveListKind {
    BULLET,
    ORDERED,
    TODO,
}

internal data class CurrentListState(
    val activeKind: ActiveListKind? = null,
    val canIndent: Boolean = false,
    val canOutdent: Boolean = false,
)

internal sealed interface LinePrefixKind {
    data class Bullet(val marker: String) : LinePrefixKind
    data class Ordered(val number: Int, val delimiter: Char, val marker: String) : LinePrefixKind
    data class Todo(val checked: Boolean, val marker: String) : LinePrefixKind
    data class Heading(val level: Int, val marker: String) : LinePrefixKind
    data object Plain : LinePrefixKind
}

internal data class ParsedLine(
    val indent: String,
    val indentWidth: Int,
    val kind: LinePrefixKind,
    val content: String,
) {
    val markerLength: Int
        get() = when (kind) {
            is LinePrefixKind.Bullet -> kind.marker.length
            is LinePrefixKind.Ordered -> kind.marker.length
            is LinePrefixKind.Todo -> kind.marker.length
            is LinePrefixKind.Heading -> kind.marker.length
            LinePrefixKind.Plain -> 0
        }

    val prefixLength: Int get() = indent.length + markerLength

    val listKind: ActiveListKind?
        get() = when (kind) {
            is LinePrefixKind.Bullet -> ActiveListKind.BULLET
            is LinePrefixKind.Ordered -> ActiveListKind.ORDERED
            is LinePrefixKind.Todo -> ActiveListKind.TODO
            else -> null
        }

    val isList: Boolean get() = listKind != null
}

internal fun parseMarkdownLine(line: String): ParsedLine {
    var indentEnd = 0
    var indentWidth = 0
    while (indentEnd < line.length) {
        when (line[indentEnd]) {
            ' ' -> {
                indentWidth += 1
                indentEnd += 1
            }
            '\t' -> {
                indentWidth += LIST_INDENT_STEP
                indentEnd += 1
            }
            else -> break
        }
    }
    val indent = line.substring(0, indentEnd)
    val rest = line.substring(indentEnd)

    TODO_PREFIXES.firstOrNull { rest.startsWith(it) }?.let { marker ->
        val checked = marker[3] == 'x' || marker[3] == 'X'
        return ParsedLine(
            indent = indent,
            indentWidth = indentWidth,
            kind = LinePrefixKind.Todo(checked = checked, marker = marker),
            content = rest.substring(marker.length),
        )
    }

    BULLET_PREFIXES.firstOrNull { rest.startsWith(it) }?.let { marker ->
        return ParsedLine(
            indent = indent,
            indentWidth = indentWidth,
            kind = LinePrefixKind.Bullet(marker = marker),
            content = rest.substring(marker.length),
        )
    }

    ORDERED_LINE_PREFIX_REGEX.find(rest)?.let { match ->
        val number = match.groupValues[1].toIntOrNull()
        if (number != null) {
            val delimiter = match.groupValues[2][0]
            val marker = match.value
            return ParsedLine(
                indent = indent,
                indentWidth = indentWidth,
                kind = LinePrefixKind.Ordered(number = number, delimiter = delimiter, marker = marker),
                content = rest.substring(marker.length),
            )
        }
    }

    if (indentWidth < LIST_INDENT_STEP) {
        HEADING_PREFIXES.firstOrNull { rest.startsWith(it) }?.let { marker ->
            return ParsedLine(
                indent = indent,
                indentWidth = indentWidth,
                kind = LinePrefixKind.Heading(level = marker.length - 1, marker = marker),
                content = rest.substring(marker.length),
            )
        }
    }

    return ParsedLine(
        indent = indent,
        indentWidth = indentWidth,
        kind = LinePrefixKind.Plain,
        content = rest,
    )
}

internal fun inspectCurrentListLine(text: TextFieldValue): CurrentListState {
    val safeCursor = text.selection.min.coerceIn(0, text.text.length)
    val lineStart = text.text.lastIndexOf('\n', startIndex = (safeCursor - 1).coerceAtLeast(0))
        .let { if (safeCursor == 0 || it == -1) 0 else it + 1 }
    val lineEnd = text.text.indexOf('\n', startIndex = lineStart).let { if (it == -1) text.text.length else it }
    val parsed = parseMarkdownLine(text.text.substring(lineStart, lineEnd))
    if (!parsed.isList) return CurrentListState()
    return CurrentListState(
        activeKind = parsed.listKind,
        canIndent = parsed.indentWidth < MAX_LIST_INDENT_LEVEL * LIST_INDENT_STEP,
        canOutdent = parsed.indent.isNotEmpty(),
    )
}

internal fun isSingleEnterInsertion(oldValue: TextFieldValue, newValue: TextFieldValue): Boolean {
    if (oldValue.text == newValue.text || !newValue.selection.collapsed) return false
    val cursor = newValue.selection.start
    if (cursor <= 0 || cursor > newValue.text.length || newValue.text[cursor - 1] != '\n') return false
    val start = oldValue.selection.min.coerceIn(0, oldValue.text.length)
    val end = oldValue.selection.max.coerceIn(start, oldValue.text.length)
    if (cursor != start + 1) return false
    return newValue.text == oldValue.text.replaceRange(start, end, "\n")
}

internal fun toggleTodoItemInText(text: TextFieldValue): TextFieldValue {
    val lines = text.text.split('\n').toMutableList()
    val (lineIdx, colStart) = offsetToLineCol(lines, text.selection.min)
    val (_, colEnd) = offsetToLineCol(lines, text.selection.max)
    val sameLine = offsetToLineCol(lines, text.selection.max).first == lineIdx
    val parsed = parseMarkdownLine(lines[lineIdx])

    val wasOrdered = parsed.kind is LinePrefixKind.Ordered
    val newMarker = when (val kind = parsed.kind) {
        is LinePrefixKind.Todo -> if (kind.checked) "- [ ] " else "- [x] "
        else -> "- [ ] "
    }
    val newPrefix = parsed.indent + newMarker
    lines[lineIdx] = newPrefix + parsed.content
    val delta = newPrefix.length - parsed.prefixLength

    if (wasOrdered) {
        renumberOrderedFollowing(lines, lineIdx + 1, parsed.indentWidth, startNumber = 1)
    }

    val newText = lines.joinToString("\n")
    val newStart = lineColToOffset(lines, lineIdx, (colStart + delta).coerceIn(0, lines[lineIdx].length))
    val newEnd = if (sameLine) {
        lineColToOffset(lines, lineIdx, (colEnd + delta).coerceIn(0, lines[lineIdx].length))
    } else {
        (text.selection.max + delta).coerceIn(0, newText.length)
    }
    return text.copy(
        text = newText,
        selection = TextRange(newStart, newEnd),
        composition = null,
    )
}

internal fun handleEnterInText(text: TextFieldValue): TextFieldValue? {
    val start = text.selection.min.coerceIn(0, text.text.length)
    val end = text.selection.max.coerceIn(start, text.text.length)
    val baseText = if (start != end) text.text.replaceRange(start, end, "") else text.text
    val lines = baseText.split('\n').toMutableList()
    val (lineIdx, col) = offsetToLineCol(lines, start)
    val parsed = parseMarkdownLine(lines[lineIdx])
    if (!parsed.isList) return null

    // Cursor before or inside list prefix -> keep default newline behavior
    if (col < parsed.prefixLength) return null

    // Empty list item: outdent one level if indented, otherwise exit list
    if (parsed.content.isEmpty()) {
        if (parsed.indent.isNotEmpty()) {
            return outdentListLine(TextFieldValue(baseText, TextRange(start)))
        }
        val wasOrdered = parsed.kind is LinePrefixKind.Ordered
        lines[lineIdx] = ""
        if (wasOrdered) {
            renumberOrderedFollowing(lines, lineIdx + 1, parsed.indentWidth, startNumber = 1)
        }
        val newText = lines.joinToString("\n")
        val newCursor = lineColToOffset(lines, lineIdx, 0)
        return text.copy(
            text = newText,
            selection = TextRange(newCursor),
            composition = null,
        )
    }

    val beforeContent = lines[lineIdx].substring(parsed.prefixLength, col)
    val afterContent = lines[lineIdx].substring(col)
    lines[lineIdx] = lines[lineIdx].substring(0, parsed.prefixLength) + beforeContent

    val nextMarker = when (val kind = parsed.kind) {
        is LinePrefixKind.Bullet -> kind.marker
        is LinePrefixKind.Todo -> "- [ ] "
        is LinePrefixKind.Ordered -> "${kind.number + 1}${kind.delimiter} "
        else -> return null
    }
    val newLinePrefix = parsed.indent + nextMarker
    lines.add(lineIdx + 1, newLinePrefix + afterContent)

    if (parsed.kind is LinePrefixKind.Ordered) {
        renumberOrderedFollowing(
            lines = lines,
            startIndex = lineIdx + 2,
            targetIndentWidth = parsed.indentWidth,
            startNumber = parsed.kind.number + 2,
        )
    }

    val newText = lines.joinToString("\n")
    val newCursor = lineColToOffset(lines, lineIdx + 1, newLinePrefix.length)
    return text.copy(
        text = newText,
        selection = TextRange(newCursor),
        composition = null,
    )
}

internal fun handleListBackspace(oldValue: TextFieldValue, newValue: TextFieldValue): TextFieldValue? {
    if (!oldValue.selection.collapsed || !newValue.selection.collapsed) return null
    if (newValue.text.length != oldValue.text.length - 1) return null
    val deletedIndex = newValue.selection.start
    if (deletedIndex < 0 || deletedIndex >= oldValue.text.length) return null
    if (oldValue.selection.start != deletedIndex + 1) return null
    if (oldValue.text.removeRange(deletedIndex, deletedIndex + 1) != newValue.text) return null

    val lines = oldValue.text.split('\n').toMutableList()
    val (lineIdx, oldCol) = offsetToLineCol(lines, oldValue.selection.start)
    val parsed = parseMarkdownLine(lines[lineIdx])
    if (!parsed.isList || oldCol != parsed.prefixLength) return null

    if (parsed.indent.isNotEmpty()) {
        return outdentListLine(oldValue)
    }

    val wasOrdered = parsed.kind is LinePrefixKind.Ordered
    lines[lineIdx] = parsed.content
    if (wasOrdered) {
        renumberOrderedFollowing(lines, lineIdx + 1, parsed.indentWidth, startNumber = 1)
    }
    val rebuilt = lines.joinToString("\n")
    val newCursor = lineColToOffset(lines, lineIdx, 0)
    return oldValue.copy(
        text = rebuilt,
        selection = TextRange(newCursor),
        composition = null,
    )
}

internal fun indentListLine(text: TextFieldValue): TextFieldValue {
    val lines = text.text.split('\n').toMutableList()
    val (lineIdx, col) = offsetToLineCol(lines, text.selection.min)
    val parsed = parseMarkdownLine(lines[lineIdx])
    if (!parsed.isList || parsed.indentWidth >= MAX_LIST_INDENT_LEVEL * LIST_INDENT_STEP) {
        return text
    }

    val oldIndentWidth = parsed.indentWidth
    val newIndent = parsed.indent + LIST_INDENT_UNIT
    val newIndentWidth = oldIndentWidth + LIST_INDENT_STEP

    val newMarker = when (val kind = parsed.kind) {
        is LinePrefixKind.Ordered -> {
            val prevNum = findPreviousOrderedNumber(lines, lineIdx, newIndentWidth)
            val nextNum = (prevNum ?: 0) + 1
            "$nextNum${kind.delimiter} "
        }
        is LinePrefixKind.Bullet -> kind.marker
        is LinePrefixKind.Todo -> kind.marker
        else -> return text
    }

    val newPrefix = newIndent + newMarker
    lines[lineIdx] = newPrefix + parsed.content
    val delta = newPrefix.length - parsed.prefixLength

    if (parsed.kind is LinePrefixKind.Ordered) {
        val prevOld = findPreviousOrderedNumber(lines, lineIdx, oldIndentWidth)
        renumberOrderedFollowing(lines, lineIdx + 1, oldIndentWidth, startNumber = (prevOld ?: 0) + 1)
        val curNewNum = (parseMarkdownLine(lines[lineIdx]).kind as? LinePrefixKind.Ordered)?.number ?: 1
        renumberOrderedFollowing(lines, lineIdx + 1, newIndentWidth, startNumber = curNewNum + 1)
    }

    val newText = lines.joinToString("\n")
    val newCol = (col + delta).coerceIn(newPrefix.length.coerceAtMost(lines[lineIdx].length), lines[lineIdx].length)
    val newCursor = lineColToOffset(lines, lineIdx, if (col < parsed.prefixLength) newPrefix.length else newCol)
    return text.copy(
        text = newText,
        selection = TextRange(newCursor),
        composition = null,
    )
}

internal fun outdentListLine(text: TextFieldValue): TextFieldValue {
    val lines = text.text.split('\n').toMutableList()
    val (lineIdx, col) = offsetToLineCol(lines, text.selection.min)
    val parsed = parseMarkdownLine(lines[lineIdx])
    if (!parsed.isList || parsed.indent.isEmpty()) {
        return text
    }

    val oldIndentWidth = parsed.indentWidth
    val newIndent = removeOneIndentLevel(parsed.indent)
    val newIndentWidth = computeIndentWidth(newIndent)

    val newMarker = when (val kind = parsed.kind) {
        is LinePrefixKind.Ordered -> {
            val prevNum = findPreviousOrderedNumber(lines, lineIdx, newIndentWidth)
            val nextNum = (prevNum ?: 0) + 1
            "$nextNum${kind.delimiter} "
        }
        is LinePrefixKind.Bullet -> kind.marker
        is LinePrefixKind.Todo -> kind.marker
        else -> return text
    }

    val newPrefix = newIndent + newMarker
    lines[lineIdx] = newPrefix + parsed.content
    val delta = newPrefix.length - parsed.prefixLength

    if (parsed.kind is LinePrefixKind.Ordered) {
        renumberOrderedFollowing(lines, lineIdx + 1, oldIndentWidth, startNumber = 1)
        val curNewNum = (parseMarkdownLine(lines[lineIdx]).kind as? LinePrefixKind.Ordered)?.number ?: 1
        renumberOrderedFollowing(lines, lineIdx + 1, newIndentWidth, startNumber = curNewNum + 1)
    }

    val newText = lines.joinToString("\n")
    val adjustedCol = if (col <= parsed.prefixLength) {
        newPrefix.length
    } else {
        (col + delta).coerceIn(0, lines[lineIdx].length)
    }
    val newCursor = lineColToOffset(lines, lineIdx, adjustedCol)
    return text.copy(
        text = newText,
        selection = TextRange(newCursor),
        composition = null,
    )
}

internal fun applyMarkdownFormatToText(text: TextFieldValue, format: MarkdownFormat): TextFieldValue {
    if (format.isLinePrefix) {
        val lines = text.text.split('\n').toMutableList()
        val (lineIdx, colStart) = offsetToLineCol(lines, text.selection.min)
        val (endLineIdx, colEnd) = offsetToLineCol(lines, text.selection.max)
        val parsed = parseMarkdownLine(lines[lineIdx])
        val wasOrdered = parsed.kind is LinePrefixKind.Ordered

        val isSameFormat = when (format) {
            MarkdownFormat.BULLET -> parsed.kind is LinePrefixKind.Bullet
            MarkdownFormat.NUMBERED -> parsed.kind is LinePrefixKind.Ordered
            MarkdownFormat.H1 -> (parsed.kind as? LinePrefixKind.Heading)?.level == 1
            MarkdownFormat.H2 -> (parsed.kind as? LinePrefixKind.Heading)?.level == 2
            MarkdownFormat.H3 -> (parsed.kind as? LinePrefixKind.Heading)?.level == 3
            else -> false
        }

        val newPrefix = when {
            isSameFormat -> "" // Removing list/heading also drops leading indent to avoid accidental code blocks
            format == MarkdownFormat.BULLET -> "${parsed.indent}- "
            format == MarkdownFormat.NUMBERED -> {
                val prevNum = findPreviousOrderedNumber(lines, lineIdx, parsed.indentWidth)
                "${parsed.indent}${(prevNum ?: 0) + 1}. "
            }
            else -> format.prefix // Headings sit at column 0
        }

        lines[lineIdx] = newPrefix + parsed.content
        val delta = newPrefix.length - parsed.prefixLength

        if (format == MarkdownFormat.NUMBERED && !isSameFormat) {
            val curNum = (parseMarkdownLine(lines[lineIdx]).kind as? LinePrefixKind.Ordered)?.number ?: 1
            renumberOrderedFollowing(lines, lineIdx + 1, parsed.indentWidth, startNumber = curNum + 1)
        } else if (wasOrdered) {
            renumberOrderedFollowing(lines, lineIdx + 1, parsed.indentWidth, startNumber = 1)
        }

        val newText = lines.joinToString("\n")
        val newStart = lineColToOffset(lines, lineIdx, (colStart + delta).coerceIn(0, lines[lineIdx].length))
        val newEnd = if (endLineIdx == lineIdx) {
            lineColToOffset(lines, lineIdx, (colEnd + delta).coerceIn(0, lines[lineIdx].length))
        } else {
            lineColToOffset(lines, endLineIdx, colEnd.coerceIn(0, lines[endLineIdx].length))
        }
        return text.copy(
            text = newText,
            selection = TextRange(newStart, newEnd),
            composition = null,
        )
    }

    if (text.selection.min != text.selection.max) {
        val selectedText = text.text.substring(text.selection.min, text.selection.max)
        val newText = text.text.substring(0, text.selection.min) +
            format.prefix + selectedText + format.suffix +
            text.text.substring(text.selection.max)
        val newPosition = text.selection.max + format.prefix.length + format.suffix.length
        return text.copy(
            text = newText,
            selection = TextRange(newPosition, newPosition),
            composition = null,
        )
    }

    val newText = text.text.substring(0, text.selection.min) +
        format.prefix + format.suffix +
        text.text.substring(text.selection.min)
    val cursorPosition = text.selection.min + format.prefix.length
    return text.copy(
        text = newText,
        selection = TextRange(cursorPosition, cursorPosition),
        composition = null,
    )
}

internal fun replaceSelection(text: TextFieldValue, replacement: String): TextFieldValue {
    val start = text.selection.min
    val end = text.selection.max
    val updated = text.text.replaceRange(start, end, replacement)
    return text.copy(
        text = updated,
        selection = TextRange(start + replacement.length),
        composition = null,
    )
}

internal fun insertHashTag(text: TextFieldValue): TextFieldValue {
    val start = text.selection.min
    val end = text.selection.max
    val needsLeadingSpace = start > 0 && !text.text[start - 1].isWhitespace()
    val insertion = if (needsLeadingSpace) " #" else "#"
    val updated = text.text.replaceRange(start, end, insertion)
    return text.copy(
        text = updated,
        selection = TextRange(start + insertion.length),
        composition = null,
    )
}

private fun findPreviousOrderedNumber(
    lines: List<String>,
    lineIndex: Int,
    targetIndentWidth: Int,
): Int? {
    var i = lineIndex - 1
    while (i >= 0) {
        if (lines[i].isBlank()) return null
        val parsed = parseMarkdownLine(lines[i])
        if (!parsed.isList) return null
        when {
            parsed.indentWidth > targetIndentWidth -> i--
            parsed.indentWidth < targetIndentWidth -> return null
            parsed.kind is LinePrefixKind.Ordered -> return parsed.kind.number
            else -> return null
        }
    }
    return null
}

private fun renumberOrderedFollowing(
    lines: MutableList<String>,
    startIndex: Int,
    targetIndentWidth: Int,
    startNumber: Int,
) {
    var nextNum = startNumber
    var i = startIndex
    while (i < lines.size) {
        if (lines[i].isBlank()) return
        val parsed = parseMarkdownLine(lines[i])
        if (!parsed.isList) return
        when {
            parsed.indentWidth > targetIndentWidth -> i++
            parsed.indentWidth < targetIndentWidth -> return
            parsed.kind is LinePrefixKind.Ordered -> {
                if (parsed.kind.number != nextNum) {
                    lines[i] = "${parsed.indent}$nextNum${parsed.kind.delimiter} ${parsed.content}"
                }
                nextNum++
                i++
            }
            else -> return
        }
    }
}

private fun removeOneIndentLevel(indent: String): String {
    if (indent.isEmpty()) return indent
    if (indent.endsWith('\t')) return indent.dropLast(1)
    var toRemove = 0
    while (toRemove < LIST_INDENT_STEP && toRemove < indent.length && indent[indent.length - 1 - toRemove] == ' ') {
        toRemove++
    }
    return if (toRemove > 0) indent.dropLast(toRemove) else indent.dropLast(1)
}

private fun computeIndentWidth(indent: String): Int {
    var width = 0
    for (ch in indent) {
        width += if (ch == '\t') LIST_INDENT_STEP else 1
    }
    return width
}

private fun offsetToLineCol(lines: List<String>, offset: Int): Pair<Int, Int> {
    var remaining = offset.coerceAtLeast(0)
    for (i in lines.indices) {
        val len = lines[i].length
        if (remaining <= len || i == lines.lastIndex) {
            return i to remaining.coerceIn(0, len)
        }
        remaining -= (len + 1) // +1 for '\n'
    }
    return 0 to 0
}

private fun lineColToOffset(lines: List<String>, lineIndex: Int, col: Int): Int {
    var offset = 0
    val safeLine = lineIndex.coerceIn(0, lines.lastIndex)
    for (i in 0 until safeLine) {
        offset += lines[i].length + 1
    }
    return offset + col.coerceIn(0, lines[safeLine].length)
}
