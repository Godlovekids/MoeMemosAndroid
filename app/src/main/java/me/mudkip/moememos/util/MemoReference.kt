package me.mudkip.moememos.util

import me.mudkip.moememos.data.local.entity.MemoEntity
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes

const val MEMO_LINK_PREFIX = "moememos://memo/"
const val MEMO_LINK_DISPLAY_TEXT = "MEMO ▶"

private val memoReferencePattern = Regex("""\[MEMO\]\(moememos://memo/([^)\s]+)\)""")

private val memoReferenceExcludedTypes = setOf(
    MarkdownElementTypes.CODE_BLOCK,
    MarkdownElementTypes.CODE_FENCE,
    MarkdownElementTypes.CODE_SPAN,
    MarkdownTokenTypes.CODE_LINE,
    MarkdownTokenTypes.CODE_FENCE_CONTENT,
)

private val markdownLinePrefixPattern = Regex("""^(#{1,6}\s+|-\s+\[[ xX]\]\s+|[-*+]\s+|\d+\.\s+|>\s+)+""")
private val multiWhitespacePattern = Regex("""\s+""")

data class MemoReferenceMatch(
    val memoId: String,
    val range: IntRange,
) {
    val start: Int get() = range.first
    val endExclusive: Int get() = range.last + 1
}

fun buildMemoReferenceToken(memoId: String): String = "[MEMO]($MEMO_LINK_PREFIX$memoId)"

fun parseMemoIdFromUri(uri: String): String? {
    if (!uri.startsWith(MEMO_LINK_PREFIX)) return null
    val id = uri.removePrefix(MEMO_LINK_PREFIX)
    return id.takeIf { it.isNotBlank() }
}

/**
 * Finds all valid memo reference tokens `[MEMO](moememos://memo/<id>)` in [text],
 * skipping occurrences inside Markdown code blocks and inline code spans.
 */
fun findMemoReferenceMatches(text: String): List<MemoReferenceMatch> {
    if (!text.contains(MEMO_LINK_PREFIX)) return emptyList()
    val candidates = memoReferencePattern.findAll(text).toList()
    if (candidates.isEmpty()) return emptyList()

    val parsedTree = parseMarkdown(text)
    return candidates.mapNotNull { match ->
        val node = parsedTree.findNodeAtPosition(match.range.first)
        if (node != null && hasAncestorOfType(node, memoReferenceExcludedTypes)) {
            null
        } else {
            MemoReferenceMatch(
                memoId = match.groupValues[1],
                range = match.range,
            )
        }
    }
}

/**
 * Extracts distinct referenced memo IDs in appearance order.
 */
fun extractMemoReferenceIds(text: String): List<String> {
    val matches = findMemoReferenceMatches(text)
    if (matches.isEmpty()) return emptyList()
    val seen = LinkedHashSet<String>(matches.size)
    for (match in matches) {
        seen.add(match.memoId)
    }
    return seen.toList()
}

/**
 * Removes memo reference tokens so full-text search never matches hidden memo UUIDs.
 */
fun stripMemoReferences(text: String): String {
    if (!text.contains(MEMO_LINK_PREFIX)) return text
    val matches = findMemoReferenceMatches(text)
    if (matches.isEmpty()) return text
    return replaceRanges(text, matches) { "" }
}

/**
 * Extracts a short single-line snippet (by Unicode code points) from memo content,
 * removing embedded reference tokens and common Markdown line prefixes.
 */
fun extractMemoSnippet(content: String, maxCodePoints: Int = 8): String {
    val cleaned = stripMemoReferences(content)
        .lineSequence()
        .map { it.trim().replace(markdownLinePrefixPattern, "").trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .replace(multiWhitespacePattern, " ")
        .trim()
    if (cleaned.isEmpty()) return ""
    return truncateByCodePoints(cleaned, maxCodePoints)
}

/**
 * Builds the compact label shown in the editor for a referenced memo, e.g. `@原本我以为我已…`.
 */
fun buildEditorReferenceLabel(
    targetContent: String?,
    deletedLabel: String,
    emptyLabel: String,
    maxCodePoints: Int = 8,
): String {
    if (targetContent == null) return "@$deletedLabel"
    val snippet = extractMemoSnippet(targetContent, maxCodePoints)
    return if (snippet.isEmpty()) "@$emptyLabel" else "@$snippet"
}

/**
 * Builds single-line preview text for relation footer rows (strips raw reference links).
 */
fun toFooterPreviewText(
    content: String,
    onlyRefsFallback: (Int) -> String,
): String {
    val cleaned = stripMemoReferences(content)
        .replace(multiWhitespacePattern, " ")
        .trim()
    if (cleaned.isNotEmpty()) return cleaned
    val refCount = extractMemoReferenceIds(content).size
    return if (refCount > 0) onlyRefsFallback(refCount) else ""
}

/**
 * Replaces memo reference tokens with human-readable text for widgets, share, copy, and captions.
 */
fun toPlainSummary(
    text: String,
    resolveContent: (memoId: String) -> String?,
    refPrefix: String,
    deletedLabel: String,
    collapseWhitespace: Boolean = false,
    maxSnippetCodePoints: Int = 12,
): String {
    val replaced = if (!text.contains(MEMO_LINK_PREFIX)) {
        text
    } else {
        val matches = findMemoReferenceMatches(text)
        if (matches.isEmpty()) {
            text
        } else {
            replaceRanges(text, matches) { match ->
                val targetContent = resolveContent(match.memoId)
                if (targetContent == null) {
                    "[$deletedLabel]"
                } else {
                    val snippet = extractMemoSnippet(targetContent, maxSnippetCodePoints)
                    if (snippet.isEmpty()) "[$refPrefix]" else "[$refPrefix: $snippet]"
                }
            }
        }
    }
    return if (collapseWhitespace) {
        replaced.replace(multiWhitespacePattern, " ").trim()
    } else {
        replaced
    }
}

/**
 * Returns true if typing `@` or full-width `＠` at [atIndex] should open the memo reference picker.
 * Avoids triggering inside email addresses (when preceded by an ASCII letter or digit),
 * while allowing triggers directly after Chinese/CJK text, punctuation, whitespace, or line start.
 */
fun shouldTriggerAt(text: String, atIndex: Int): Boolean {
    if (atIndex !in text.indices) return false
    val ch = text[atIndex]
    if (ch != '@' && ch != '＠') return false
    if (atIndex == 0) return true
    val prev = text[atIndex - 1]
    val isAsciiAlphaNum = prev in 'a'..'z' || prev in 'A'..'Z' || prev in '0'..'9'
    return !isAsciiAlphaNum
}

private fun replaceRanges(
    text: String,
    matches: List<MemoReferenceMatch>,
    replacement: (MemoReferenceMatch) -> String,
): String {
    val sb = StringBuilder(text.length)
    var cursor = 0
    for (match in matches) {
        if (match.start > cursor) {
            sb.append(text, cursor, match.start)
        }
        sb.append(replacement(match))
        cursor = match.endExclusive
    }
    if (cursor < text.length) {
        sb.append(text, cursor, text.length)
    }
    return sb.toString()
}

private fun truncateByCodePoints(text: String, maxCodePoints: Int): String {
    if (maxCodePoints <= 0) return ""
    var count = 0
    var index = 0
    while (index < text.length) {
        val cp = text.codePointAt(index)
        if (count == maxCodePoints) {
            return text.substring(0, index) + "…"
        }
        count++
        index += Character.charCount(cp)
    }
    return text
}

data class MemoRelationsIndex(
    val memoById: Map<String, MemoEntity> = emptyMap(),
    val outgoing: Map<String, List<String>> = emptyMap(),
    val incoming: Map<String, List<String>> = emptyMap(),
) {
    fun findMemo(id: String): MemoEntity? = memoById[id]
    fun outgoingIds(memoId: String): List<String> = outgoing[memoId].orEmpty()
    fun incomingIds(memoId: String): List<String> = incoming[memoId].orEmpty()
}

/**
 * Builds in-memory lookup & bidirectional relation maps from active and archived memos.
 * - Self-references are excluded.
 * - Duplicate references to the same target are deduplicated while preserving order.
 * - Outgoing keeps deleted target IDs so the UI can render a "Memo deleted" placeholder.
 * - Incoming is ordered by referencing memo creation time descending.
 */
fun buildMemoRelationsIndex(
    activeMemos: List<MemoEntity>,
    archivedMemos: List<MemoEntity> = emptyList(),
): MemoRelationsIndex {
    val memoById = LinkedHashMap<String, MemoEntity>(activeMemos.size + archivedMemos.size)
    for (memo in archivedMemos) {
        if (!memo.isDeleted) {
            memoById[memo.identifier] = memo
        }
    }
    for (memo in activeMemos) {
        if (!memo.isDeleted) {
            memoById[memo.identifier] = memo
        }
    }

    val outgoing = HashMap<String, List<String>>()
    val incomingRaw = HashMap<String, MutableList<MemoEntity>>()

    for (memo in memoById.values) {
        val refs = extractMemoReferenceIds(memo.content)
            .filter { it != memo.identifier }
        if (refs.isEmpty()) continue
        outgoing[memo.identifier] = refs
        for (targetId in refs) {
            incomingRaw.getOrPut(targetId) { ArrayList() }.add(memo)
        }
    }

    val incoming = incomingRaw.mapValues { (_, list) ->
        list.sortedByDescending { it.date }.map { it.identifier }
    }

    return MemoRelationsIndex(
        memoById = memoById,
        outgoing = outgoing,
        incoming = incoming,
    )
}
