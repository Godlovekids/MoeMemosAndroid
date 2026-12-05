package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import me.mudkip.moememos.util.buildMemoReferenceToken
import me.mudkip.moememos.util.findCustomTagMatches
import me.mudkip.moememos.util.findMemoReferenceMatches
import me.mudkip.moememos.util.shouldTriggerAt

internal data class EditorMarkdownStyle(
    val syntaxColor: Color,
    val listMarkerColor: Color,
)

private val INLINE_CODE_REGEX = Regex("""`[^`\n]+`""")
private val INLINE_BOLD_REGEX = Regex("""\*\*(?=\S)(.+?)(?<=\S)\*\*""")
private val INLINE_STRIKE_REGEX = Regex("""~~(?=\S)(.+?)(?<=\S)~~""")
private val INLINE_ITALIC_REGEX = Regex("""(?<!\*)\*(?!\*|\s)([^*\n]+?)(?<!\s)\*(?!\*)""")

private data class ReferenceSegment(
    val origStart: Int,
    val origEnd: Int,
    val transStart: Int,
    val transEnd: Int,
    val isToken: Boolean,
)

/**
 * Displays raw `[MEMO](moememos://memo/<id>)` tokens in the editor as compact highlighted
 * `@snippet…` chips, highlights `#tag` tokens, and optionally renders lightweight 1:1 WYSIWYG
 * Markdown previews (bullet dots, list markers, headings, bold/italic/strikethrough with dimmed
 * syntax markers) while preserving a strictly monotonic [OffsetMapping].
 */
internal class MemoReferenceVisualTransformation(
    private val resolveLabel: (memoId: String) -> String,
    private val highlightColor: Color,
    private val tagHighlightColor: Color? = null,
    private val markdownStyle: EditorMarkdownStyle? = null,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val matches = findMemoReferenceMatches(raw)
        val fencedRanges = if (markdownStyle != null) computeFencedCodeRanges(raw) else emptyList()

        if (matches.isEmpty()) {
            if (tagHighlightColor == null && markdownStyle == null) {
                return TransformedText(text, OffsetMapping.Identity)
            }
            if (markdownStyle == null) {
                val tagMatches = findCustomTagMatches(raw).toList()
                if (tagMatches.isEmpty()) {
                    return TransformedText(text, OffsetMapping.Identity)
                }
            }
            val styled = buildAnnotatedString {
                appendPlainSegment(
                    segment = raw,
                    rawSegStart = 0,
                    fullRaw = raw,
                    tagColor = tagHighlightColor,
                    markdownStyle = markdownStyle,
                    fencedRanges = fencedRanges,
                )
            }
            return TransformedText(styled, OffsetMapping.Identity)
        }

        val segments = ArrayList<ReferenceSegment>(matches.size * 2 + 1)
        var origCursor = 0
        var transCursor = 0

        val transformed = buildAnnotatedString {
            for (match in matches) {
                if (match.start > origCursor) {
                    val plain = raw.substring(origCursor, match.start)
                    appendPlainSegment(
                        segment = plain,
                        rawSegStart = origCursor,
                        fullRaw = raw,
                        tagColor = tagHighlightColor,
                        markdownStyle = markdownStyle,
                        fencedRanges = fencedRanges,
                    )
                    segments.add(
                        ReferenceSegment(
                            origStart = origCursor,
                            origEnd = match.start,
                            transStart = transCursor,
                            transEnd = transCursor + plain.length,
                            isToken = false,
                        )
                    )
                    transCursor += plain.length
                }
                val label = resolveLabel(match.memoId)
                withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Medium)) {
                    append(label)
                }
                segments.add(
                    ReferenceSegment(
                        origStart = match.start,
                        origEnd = match.endExclusive,
                        transStart = transCursor,
                        transEnd = transCursor + label.length,
                        isToken = true,
                    )
                )
                transCursor += label.length
                origCursor = match.endExclusive
            }
            if (origCursor < raw.length) {
                val tail = raw.substring(origCursor)
                appendPlainSegment(
                    segment = tail,
                    rawSegStart = origCursor,
                    fullRaw = raw,
                    tagColor = tagHighlightColor,
                    markdownStyle = markdownStyle,
                    fencedRanges = fencedRanges,
                )
                segments.add(
                    ReferenceSegment(
                        origStart = origCursor,
                        origEnd = raw.length,
                        transStart = transCursor,
                        transEnd = transCursor + tail.length,
                        isToken = false,
                    )
                )
                transCursor += tail.length
            }
        }

        val origLength = raw.length
        val transLength = transformed.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                if (offset >= origLength) return transLength
                for (seg in segments) {
                    if (offset < seg.origStart) break
                    if (offset <= seg.origEnd) {
                        return if (!seg.isToken) {
                            seg.transStart + (offset - seg.origStart)
                        } else if (offset == seg.origStart) {
                            seg.transStart
                        } else {
                            seg.transEnd
                        }
                    }
                }
                return transLength
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                if (offset >= transLength) return origLength
                for (seg in segments) {
                    if (offset < seg.transStart) break
                    if (offset <= seg.transEnd) {
                        return if (!seg.isToken) {
                            seg.origStart + (offset - seg.transStart)
                        } else if (offset == seg.transStart) {
                            seg.origStart
                        } else if (offset == seg.transEnd) {
                            seg.origEnd
                        } else {
                            val half = (seg.transEnd - seg.transStart) / 2
                            if (offset - seg.transStart < half) seg.origStart else seg.origEnd
                        }
                    }
                }
                return origLength
            }
        }

        return TransformedText(transformed, offsetMapping)
    }
}

/**
 * Ensures memo reference tokens behave atomically in the editor:
 * 1. Deleting or overwriting any part of an existing token removes the entire token.
 * 2. The cursor or selection is never allowed to rest inside a reference token.
 */
internal fun normalizeReferenceEdit(
    oldValue: TextFieldValue,
    newValue: TextFieldValue,
): TextFieldValue {
    val adjusted = if (oldValue.text != newValue.text) {
        expandPartialTokenMutation(oldValue, newValue)
    } else {
        newValue
    }
    return snapSelectionOutsideReferences(oldValue.selection, adjusted)
}

private fun expandPartialTokenMutation(
    oldValue: TextFieldValue,
    newValue: TextFieldValue,
): TextFieldValue {
    val oldText = oldValue.text
    val newText = newValue.text
    val oldMatches = findMemoReferenceMatches(oldText)
    if (oldMatches.isEmpty()) return newValue

    val minLen = minOf(oldText.length, newText.length)
    var prefix = 0
    while (prefix < minLen && oldText[prefix] == newText[prefix]) {
        prefix++
    }
    var suffix = 0
    while (
        suffix < minLen - prefix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) {
        suffix++
    }

    val oldChangeStart = prefix
    val oldChangeEnd = oldText.length - suffix
    val newChangeStart = prefix
    val newChangeEnd = newText.length - suffix
    val inserted = newText.substring(newChangeStart, newChangeEnd)

    // Find tokens affected either by deletion/replacement or by typing directly inside a token.
    val affected = if (oldChangeStart == oldChangeEnd) {
        oldMatches.filter { oldChangeStart > it.start && oldChangeStart < it.endExclusive }
    } else {
        oldMatches.filter { it.start < oldChangeEnd && it.endExclusive > oldChangeStart }
    }
    if (affected.isEmpty()) return newValue

    // If text was inserted strictly inside a token (no old chars deleted), move the insertion after the token.
    if (oldChangeStart == oldChangeEnd && inserted.isNotEmpty()) {
        val token = affected.first()
        val rebuilt = oldText.substring(0, token.endExclusive) + inserted + oldText.substring(token.endExclusive)
        val cursor = token.endExclusive + inserted.length
        return newValue.copy(text = rebuilt, selection = TextRange(cursor))
    }

    val expandedStart = minOf(oldChangeStart, affected.first().start)
    val expandedEnd = maxOf(oldChangeEnd, affected.last().endExclusive)
    val rebuilt = oldText.substring(0, expandedStart) + inserted + oldText.substring(expandedEnd)
    val cursor = expandedStart + inserted.length
    return newValue.copy(text = rebuilt, selection = TextRange(cursor))
}

private fun snapSelectionOutsideReferences(
    oldSelection: TextRange,
    value: TextFieldValue,
): TextFieldValue {
    val matches = findMemoReferenceMatches(value.text)
    if (matches.isEmpty()) return value

    val sel = value.selection
    if (sel.collapsed) {
        val cursor = sel.start
        val inside = matches.firstOrNull { cursor > it.start && cursor < it.endExclusive }
            ?: return value
        val snapped = when {
            oldSelection.collapsed && oldSelection.start > cursor -> inside.start
            oldSelection.collapsed && oldSelection.start < cursor -> inside.endExclusive
            cursor - inside.start < inside.endExclusive - cursor -> inside.start
            else -> inside.endExclusive
        }
        return value.copy(selection = TextRange(snapped))
    }

    var start = sel.min
    var end = sel.max
    matches.firstOrNull { start > it.start && start < it.endExclusive }?.let { start = it.start }
    matches.firstOrNull { end > it.start && end < it.endExclusive }?.let { end = it.endExclusive }
    if (start == sel.min && end == sel.max) return value
    val normalized = if (sel.reversed) TextRange(end, start) else TextRange(start, end)
    return value.copy(selection = normalized)
}

/**
 * Detects a single-character `@` or `＠` typed at the cursor when it satisfies [shouldTriggerAt].
 */
internal fun detectAtTrigger(
    oldValue: TextFieldValue,
    newValue: TextFieldValue,
): Int? {
    if (!newValue.selection.collapsed) return null
    if (newValue.text.length != oldValue.text.length + 1) return null
    val cursor = newValue.selection.start
    if (cursor <= 0 || cursor > newValue.text.length) return null
    val atIndex = cursor - 1
    if (oldValue.text != newValue.text.removeRange(atIndex, cursor)) return null
    return if (shouldTriggerAt(newValue.text, atIndex)) atIndex else null
}

/**
 * Inserts a `[MEMO](moememos://memo/<memoId>) ` token either replacing the triggering `@`
 * or replacing the current selection.
 */
internal fun insertMemoReference(
    text: TextFieldValue,
    memoId: String,
    atTriggerIndex: Int?,
): TextFieldValue {
    val insertion = "${buildMemoReferenceToken(memoId)} "
    if (
        atTriggerIndex != null &&
        atTriggerIndex in text.text.indices &&
        (text.text[atTriggerIndex] == '@' || text.text[atTriggerIndex] == '＠')
    ) {
        val updated = text.text.replaceRange(atTriggerIndex, atTriggerIndex + 1, insertion)
        return text.copy(text = updated, selection = TextRange(atTriggerIndex + insertion.length))
    }
    val start = text.selection.min
    val end = text.selection.max
    val updated = text.text.replaceRange(start, end, insertion)
    return text.copy(text = updated, selection = TextRange(start + insertion.length))
}

private fun AnnotatedString.Builder.appendPlainSegment(
    segment: String,
    rawSegStart: Int,
    fullRaw: String,
    tagColor: Color?,
    markdownStyle: EditorMarkdownStyle?,
    fencedRanges: List<IntRange>,
) {
    if (segment.isEmpty()) return

    if (markdownStyle == null) {
        val base = length
        append(segment)
        if (tagColor != null && segment.contains('#')) {
            for (match in findCustomTagMatches(segment)) {
                addStyle(SpanStyle(color = tagColor), base + match.range.first, base + match.range.last + 1)
            }
        }
        return
    }

    val chars = segment.toCharArray()
    val pendingStyles = ArrayList<Triple<SpanStyle, Int, Int>>()

    var lineRelStart = 0
    while (lineRelStart <= segment.length) {
        val nlIdx = segment.indexOf('\n', startIndex = lineRelStart)
        val lineRelEnd = if (nlIdx == -1) segment.length else nlIdx
        val absStart = rawSegStart + lineRelStart
        val isFenced = fencedRanges.any { absStart in it }
        val isLineStart = absStart == 0 || fullRaw[absStart - 1] == '\n'

        if (!isFenced && lineRelEnd > lineRelStart) {
            val lineSlice = segment.substring(lineRelStart, lineRelEnd)
            var inlineStartInSlice = 0

            if (isLineStart) {
                val parsed = parseMarkdownLine(lineSlice)
                val markerStart = lineRelStart + parsed.indent.length
                when (val kind = parsed.kind) {
                    is LinePrefixKind.Bullet -> {
                        val level = parsed.indentWidth / LIST_INDENT_STEP
                        chars[markerStart] = when {
                            level <= 0 -> '•'
                            level == 1 -> '◦'
                            else -> '▪'
                        }
                        pendingStyles.add(
                            Triple(
                                SpanStyle(color = markdownStyle.listMarkerColor, fontWeight = FontWeight.Bold),
                                markerStart,
                                markerStart + 1,
                            )
                        )
                        pendingStyles.add(
                            Triple(
                                SpanStyle(letterSpacing = 5.sp),
                                markerStart + 1,
                                markerStart + 2,
                            )
                        )
                        inlineStartInSlice = parsed.prefixLength
                    }
                    is LinePrefixKind.Ordered -> {
                        val markerEnd = lineRelStart + parsed.prefixLength
                        pendingStyles.add(
                            Triple(
                                SpanStyle(color = markdownStyle.listMarkerColor, fontWeight = FontWeight.Medium),
                                markerStart,
                                markerEnd - 1,
                            )
                        )
                        pendingStyles.add(
                            Triple(
                                SpanStyle(letterSpacing = 2.sp),
                                markerEnd - 1,
                                markerEnd,
                            )
                        )
                        inlineStartInSlice = parsed.prefixLength
                    }
                    is LinePrefixKind.Todo -> {
                        val markerEnd = lineRelStart + parsed.prefixLength
                        pendingStyles.add(
                            Triple(
                                SpanStyle(color = markdownStyle.listMarkerColor, fontWeight = FontWeight.Medium),
                                markerStart,
                                markerEnd,
                            )
                        )
                        if (kind.checked && markerEnd < lineRelEnd) {
                            pendingStyles.add(
                                Triple(
                                    SpanStyle(
                                        color = markdownStyle.syntaxColor.copy(alpha = 0.65f),
                                        textDecoration = TextDecoration.LineThrough,
                                    ),
                                    markerEnd,
                                    lineRelEnd,
                                )
                            )
                        }
                        inlineStartInSlice = parsed.prefixLength
                    }
                    is LinePrefixKind.Heading -> {
                        val markerEnd = lineRelStart + parsed.prefixLength
                        val headingStyle = when (kind.level) {
                            1 -> SpanStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            2 -> SpanStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            else -> SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        }
                        pendingStyles.add(
                            Triple(
                                SpanStyle(color = markdownStyle.syntaxColor, fontSize = headingStyle.fontSize),
                                markerStart,
                                markerEnd,
                            )
                        )
                        if (markerEnd < lineRelEnd) {
                            pendingStyles.add(Triple(headingStyle, markerEnd, lineRelEnd))
                        }
                        inlineStartInSlice = parsed.prefixLength
                    }
                    LinePrefixKind.Plain -> Unit
                }
            }

            if (inlineStartInSlice < lineSlice.length) {
                val body = lineSlice.substring(inlineStartInSlice)
                val bodyBase = lineRelStart + inlineStartInSlice
                val codeRanges = ArrayList<IntRange>()

                if (body.contains('`')) {
                    for (m in INLINE_CODE_REGEX.findAll(body)) {
                        codeRanges.add(m.range)
                        val s = bodyBase + m.range.first
                        val e = bodyBase + m.range.last + 1
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), s, s + 1))
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), e - 1, e))
                    }
                }

                fun overlapsCode(range: IntRange): Boolean =
                    codeRanges.any { it.first <= range.last && range.first <= it.last }

                if (body.contains("**")) {
                    for (m in INLINE_BOLD_REGEX.findAll(body)) {
                        if (overlapsCode(m.range)) continue
                        val s = bodyBase + m.range.first
                        val e = bodyBase + m.range.last + 1
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), s, s + 2))
                        pendingStyles.add(Triple(SpanStyle(fontWeight = FontWeight.Bold), s + 2, e - 2))
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), e - 2, e))
                    }
                }

                if (body.contains("~~")) {
                    for (m in INLINE_STRIKE_REGEX.findAll(body)) {
                        if (overlapsCode(m.range)) continue
                        val s = bodyBase + m.range.first
                        val e = bodyBase + m.range.last + 1
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), s, s + 2))
                        pendingStyles.add(Triple(SpanStyle(textDecoration = TextDecoration.LineThrough), s + 2, e - 2))
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), e - 2, e))
                    }
                }

                if (body.contains('*')) {
                    for (m in INLINE_ITALIC_REGEX.findAll(body)) {
                        if (overlapsCode(m.range)) continue
                        val s = bodyBase + m.range.first
                        val e = bodyBase + m.range.last + 1
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), s, s + 1))
                        pendingStyles.add(Triple(SpanStyle(fontStyle = FontStyle.Italic), s + 1, e - 1))
                        pendingStyles.add(Triple(SpanStyle(color = markdownStyle.syntaxColor), e - 1, e))
                    }
                }

                if (tagColor != null && body.contains('#')) {
                    for (m in findCustomTagMatches(body)) {
                        if (overlapsCode(m.range)) continue
                        pendingStyles.add(
                            Triple(
                                SpanStyle(color = tagColor),
                                bodyBase + m.range.first,
                                bodyBase + m.range.last + 1,
                            )
                        )
                    }
                }
            }
        }

        if (nlIdx == -1) break
        lineRelStart = nlIdx + 1
    }

    val base = length
    append(String(chars))
    for ((style, start, end) in pendingStyles) {
        if (start < end) {
            addStyle(style, base + start, base + end)
        }
    }
}

private fun computeFencedCodeRanges(raw: String): List<IntRange> {
    if (!raw.contains("```") && !raw.contains("~~~")) return emptyList()
    val ranges = ArrayList<IntRange>()
    var inFence = false
    var fenceChar = ' '
    var fenceLen = 0
    var pos = 0
    while (pos <= raw.length) {
        val nl = raw.indexOf('\n', startIndex = pos)
        val end = if (nl == -1) raw.length else nl
        val trimmed = raw.substring(pos, end).trimStart()
        val isBacktick = trimmed.startsWith("```")
        val isTilde = trimmed.startsWith("~~~")
        if (!inFence && (isBacktick || isTilde)) {
            fenceChar = trimmed[0]
            fenceLen = trimmed.takeWhile { it == fenceChar }.length
            inFence = true
            ranges.add(pos..end)
        } else if (inFence) {
            ranges.add(pos..end)
            if (trimmed.startsWith(fenceChar.toString().repeat(fenceLen)) &&
                trimmed.dropWhile { it == fenceChar }.isBlank()
            ) {
                inFence = false
            }
        }
        if (nl == -1) break
        pos = nl + 1
    }
    return ranges
}

internal data class ActiveTagQuery(
    val hashIndex: Int,
    val query: String,
)

/**
 * Returns the active `#query` (or full-width `＃query`) being typed at the collapsed cursor, or
 * null if the cursor is not currently inside a tag input.
 * Allows triggering at line start, after whitespace, CJK text, punctuation, or `)` (e.g. memo
 * reference tokens), while ignoring URLs, escaped `\#`, Markdown headings `##`, and mid-ASCII `#`.
 */
internal fun detectActiveTagInput(value: TextFieldValue): ActiveTagQuery? {
    if (!value.selection.collapsed) return null
    val cursor = value.selection.start
    if (cursor <= 0 || cursor > value.text.length) return null

    for (i in (cursor - 1) downTo 0) {
        val ch = value.text[i]
        if (ch.isWhitespace()) return null
        if (ch == '#' || ch == '＃') {
            return if (isValidTagTriggerBoundary(value.text, i)) {
                ActiveTagQuery(hashIndex = i, query = value.text.substring(i + 1, cursor))
            } else {
                null
            }
        }
    }
    return null
}

private fun isValidTagTriggerBoundary(text: String, hashIndex: Int): Boolean {
    if (hashIndex == 0) return true
    val prev = text[hashIndex - 1]
    if (prev.isWhitespace()) return true
    val isAsciiAlphaNum = prev in 'a'..'z' || prev in 'A'..'Z' || prev in '0'..'9'
    if (isAsciiAlphaNum || prev == '\\' || prev == '/' || prev == '#' || prev == '＃') {
        return false
    }
    var tokenStart = hashIndex - 1
    while (tokenStart > 0 && !text[tokenStart - 1].isWhitespace()) {
        tokenStart--
    }
    val isAfterClosedMarkdownLink =
        prev == ')' && text.lastIndexOf("](", startIndex = hashIndex - 1) >= tokenStart
    if (
        !isAfterClosedMarkdownLink &&
        text.indexOf("://", startIndex = tokenStart).let { it in tokenStart until hashIndex }
    ) {
        return false
    }
    return true
}

internal fun filterTagSuggestions(tags: List<String>, query: String): List<String> {
    if (query.isEmpty()) return tags
    val prefixMatches = ArrayList<String>()
    val otherMatches = ArrayList<String>()
    for (tag in tags) {
        if (!tag.contains(query, ignoreCase = true)) continue
        if (tag.startsWith(query, ignoreCase = true)) {
            prefixMatches.add(tag)
        } else {
            otherMatches.add(tag)
        }
    }
    return prefixMatches + otherMatches
}

internal fun applyTagSuggestion(
    value: TextFieldValue,
    activeTag: ActiveTagQuery,
    selectedTag: String,
): TextFieldValue {
    val cursor = value.selection.start.coerceIn(activeTag.hashIndex, value.text.length)
    val replacement = "#$selectedTag "
    val updated = value.text.replaceRange(activeTag.hashIndex, cursor, replacement)
    return value.copy(
        text = updated,
        selection = TextRange(activeTag.hashIndex + replacement.length),
        composition = null,
    )
}

internal fun resolveTransformedOffset(
    rawText: String,
    rawOffset: Int,
    visualTransformation: VisualTransformation,
): Int {
    val clampedRaw = rawOffset.coerceIn(0, rawText.length)
    val transformed = visualTransformation.filter(AnnotatedString(rawText))
    return transformed.offsetMapping
        .originalToTransformed(clampedRaw)
        .coerceIn(0, transformed.text.length)
}

internal data class TagPopupConstraint(
    val placeAbove: Boolean,
    val popupWidth: Int,
    val maxPopupHeight: Int,
    val clampedAnchorTop: Int,
    val clampedAnchorBottom: Int,
)

internal fun computeTagPopupConstraint(
    containerWidth: Int,
    anchorTop: Int,
    anchorBottom: Int,
    viewportTop: Int,
    viewportBottom: Int,
    horizontalMargin: Int,
    topMargin: Int,
    gap: Int,
    minWidth: Int,
    maxWidth: Int,
    maxHeight: Int,
    minAboveHeight: Int,
): TagPopupConstraint {
    val availableWidth = (containerWidth - horizontalMargin * 2).coerceAtLeast(0)
    val desiredWidth = (containerWidth * 0.80f).toInt()
    val popupWidth = desiredWidth
        .coerceIn(minWidth.coerceAtMost(availableWidth), maxWidth.coerceAtLeast(0))
        .coerceAtMost(availableWidth)

    val safeVpTop = viewportTop.coerceAtMost(viewportBottom)
    val safeVpBottom = viewportBottom.coerceAtLeast(safeVpTop)
    val clampedTop = anchorTop.coerceIn(safeVpTop, safeVpBottom)
    val clampedBottom = anchorBottom.coerceIn(clampedTop, safeVpBottom)

    val availableAbove = (clampedTop - gap - topMargin).coerceAtLeast(0)
    val availableBelow = (safeVpBottom - clampedBottom - gap).coerceAtLeast(0)
    val placeAbove = availableAbove >= minAboveHeight || availableAbove >= availableBelow
    val maxPopupHeight = (if (placeAbove) availableAbove else availableBelow)
        .coerceAtMost(maxHeight)
        .coerceAtLeast(0)

    return TagPopupConstraint(
        placeAbove = placeAbove,
        popupWidth = popupWidth,
        maxPopupHeight = maxPopupHeight,
        clampedAnchorTop = clampedTop,
        clampedAnchorBottom = clampedBottom,
    )
}

internal fun computeTagPopupPosition(
    containerWidth: Int,
    containerHeight: Int,
    anchorX: Int,
    constraint: TagPopupConstraint,
    measuredWidth: Int,
    measuredHeight: Int,
    horizontalMargin: Int,
    topMargin: Int,
    gap: Int,
): Pair<Int, Int> {
    val maxX = (containerWidth - measuredWidth - horizontalMargin).coerceAtLeast(horizontalMargin)
    val x = anchorX.coerceIn(horizontalMargin, maxX)
    val y = if (constraint.placeAbove) {
        (constraint.clampedAnchorTop - gap - measuredHeight).coerceAtLeast(topMargin)
    } else {
        (constraint.clampedAnchorBottom + gap).coerceAtMost((containerHeight - measuredHeight).coerceAtLeast(0))
    }
    return x to y
}
