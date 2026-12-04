package me.mudkip.moememos.ui.page.memoinput

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import me.mudkip.moememos.util.MemoReferenceMatch
import me.mudkip.moememos.util.buildMemoReferenceToken
import me.mudkip.moememos.util.findMemoReferenceMatches
import me.mudkip.moememos.util.shouldTriggerAt

private data class ReferenceSegment(
    val origStart: Int,
    val origEnd: Int,
    val transStart: Int,
    val transEnd: Int,
    val isToken: Boolean,
)

/**
 * Displays raw `[MEMO](moememos://memo/<id>)` tokens in the editor as compact highlighted
 * `@snippet…` chips while preserving a strictly monotonic [OffsetMapping].
 */
internal class MemoReferenceVisualTransformation(
    private val resolveLabel: (memoId: String) -> String,
    private val highlightColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val matches = findMemoReferenceMatches(raw)
        if (matches.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val segments = ArrayList<ReferenceSegment>(matches.size * 2 + 1)
        var origCursor = 0
        var transCursor = 0

        val transformed = buildAnnotatedString {
            for (match in matches) {
                if (match.start > origCursor) {
                    val plain = raw.substring(origCursor, match.start)
                    append(plain)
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
                append(tail)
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
