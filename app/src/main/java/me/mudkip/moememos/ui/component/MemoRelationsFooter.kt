package me.mudkip.moememos.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.mudkip.moememos.R
import me.mudkip.moememos.data.local.entity.MemoEntity
import me.mudkip.moememos.util.toFooterPreviewText
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val RelationFooterDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd")

@Composable
fun MemoRelationsFooter(
    memoId: String,
    outgoingIds: List<String>,
    incomingIds: List<String>,
    findMemo: (String) -> MemoEntity?,
    onOpenOutgoing: () -> Unit,
    onOpenIncoming: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (outgoingIds.isEmpty() && incomingIds.isEmpty()) return

    var outgoingExpanded by rememberSaveable(memoId) { mutableStateOf(false) }
    var incomingExpanded by rememberSaveable(memoId) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 15.dp, end = 15.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (outgoingIds.size == 1) {
            MemoRelationFooterRow(
                isOutgoing = true,
                targetMemo = findMemo(outgoingIds.first()),
                onClick = onOpenOutgoing,
            )
        } else if (outgoingIds.size >= 2) {
            MemoRelationToggleHeader(
                label = stringResource(R.string.reference_count, outgoingIds.size),
                expanded = outgoingExpanded,
                onClick = { outgoingExpanded = !outgoingExpanded },
            )
            if (outgoingExpanded) {
                outgoingIds.forEach { targetId ->
                    MemoRelationFooterRow(
                        isOutgoing = true,
                        targetMemo = findMemo(targetId),
                        onClick = onOpenOutgoing,
                    )
                }
            }
        }

        if (outgoingIds.isNotEmpty() && incomingIds.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (incomingIds.size == 1) {
            MemoRelationFooterRow(
                isOutgoing = false,
                targetMemo = findMemo(incomingIds.first()),
                onClick = onOpenIncoming,
            )
        } else if (incomingIds.size >= 2) {
            MemoRelationToggleHeader(
                label = stringResource(R.string.referenced_by_count, incomingIds.size),
                expanded = incomingExpanded,
                onClick = { incomingExpanded = !incomingExpanded },
            )
            if (incomingExpanded) {
                incomingIds.forEach { sourceId ->
                    MemoRelationFooterRow(
                        isOutgoing = false,
                        targetMemo = findMemo(sourceId),
                        onClick = onOpenIncoming,
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoRelationToggleHeader(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun MemoRelationFooterRow(
    isOutgoing: Boolean,
    targetMemo: MemoEntity?,
    onClick: () -> Unit,
) {
    val deletedText = stringResource(R.string.memo_deleted)
    val archivedTag = stringResource(R.string.archived)
    val onlyRefsFormat = stringResource(R.string.only_references_summary)

    val lineText = remember(targetMemo, deletedText, archivedTag, onlyRefsFormat) {
        if (targetMemo == null) {
            deletedText
        } else {
            val dateStr = RelationFooterDateFormatter.format(
                targetMemo.date.atZone(ZoneId.systemDefault())
            )
            val summary = toFooterPreviewText(targetMemo.content) { count ->
                String.format(onlyRefsFormat, count)
            }
            val archivedPrefix = if (targetMemo.archived) "[$archivedTag] " else ""
            if (summary.isNotEmpty()) {
                "$dateStr: $archivedPrefix$summary"
            } else {
                "$dateStr: $archivedPrefix$deletedText"
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isOutgoing) Icons.Filled.NorthWest else Icons.Filled.SouthEast,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(11.dp),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = lineText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
