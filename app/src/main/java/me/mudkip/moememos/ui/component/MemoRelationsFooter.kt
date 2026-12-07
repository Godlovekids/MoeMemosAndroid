package me.mudkip.moememos.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.mudkip.moememos.R
import me.mudkip.moememos.data.local.entity.MemoEntity
import me.mudkip.moememos.ui.theme.memoTagBgDark
import me.mudkip.moememos.ui.theme.memoTagBgLight
import me.mudkip.moememos.ui.theme.memoTagTextDark
import me.mudkip.moememos.ui.theme.memoTagTextLight
import me.mudkip.moememos.util.toFooterPreviewText
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val RelationFooterSameYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MM-dd")
private val RelationFooterFullDateFormatter: DateTimeFormatter =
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
    rowContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    if (outgoingIds.isEmpty() && incomingIds.isEmpty()) return

    var outgoingExpanded by rememberSaveable(memoId) { mutableStateOf(false) }
    var incomingExpanded by rememberSaveable(memoId) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (outgoingIds.size == 1) {
            MemoRelationFooterRow(
                isOutgoing = true,
                targetMemo = findMemo(outgoingIds.first()),
                onClick = onOpenOutgoing,
                rowContainerColor = rowContainerColor,
            )
        } else if (outgoingIds.size >= 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(rowContainerColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MemoRelationToggleHeader(
                    isOutgoing = true,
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
                            nested = true,
                            rowContainerColor = rowContainerColor,
                        )
                    }
                }
            }
        }

        if (incomingIds.size == 1) {
            MemoRelationFooterRow(
                isOutgoing = false,
                targetMemo = findMemo(incomingIds.first()),
                onClick = onOpenIncoming,
                rowContainerColor = rowContainerColor,
            )
        } else if (incomingIds.size >= 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(rowContainerColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MemoRelationToggleHeader(
                    isOutgoing = false,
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
                            nested = true,
                            rowContainerColor = rowContainerColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelationDirectionBadge(isOutgoing: Boolean) {
    val dark = isSystemInDarkTheme()
    val bgColor = if (isOutgoing) {
        if (dark) memoTagBgDark else memoTagBgLight
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (isOutgoing) {
        if (dark) memoTagTextDark else memoTagTextLight
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isOutgoing) Icons.Filled.NorthWest else Icons.Filled.SouthEast,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(11.dp),
        )
    }
}

@Composable
private fun MemoRelationToggleHeader(
    isOutgoing: Boolean,
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RelationDirectionBadge(isOutgoing = isOutgoing)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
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
    nested: Boolean = false,
    rowContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val deletedText = stringResource(R.string.memo_deleted)
    val archivedTag = stringResource(R.string.archived)
    val onlyRefsFormat = stringResource(R.string.only_references_summary)

    val currentYear = LocalDate.now().year
    val lineText = remember(targetMemo, currentYear, deletedText, archivedTag, onlyRefsFormat) {
        if (targetMemo == null) {
            deletedText
        } else {
            val zoned = targetMemo.date.atZone(ZoneId.systemDefault())
            val formatter = if (zoned.year == currentYear) {
                RelationFooterSameYearFormatter
            } else {
                RelationFooterFullDateFormatter
            }
            val dateStr = formatter.format(zoned)
            val summary = toFooterPreviewText(targetMemo.content) { count ->
                String.format(onlyRefsFormat, count)
            }
            val archivedPrefix = if (targetMemo.archived) "[$archivedTag] " else ""
            if (summary.isNotEmpty()) {
                "$dateStr · $archivedPrefix$summary"
            } else {
                "$dateStr · $archivedPrefix$deletedText"
            }
        }
    }

    val containerModifier = if (nested) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(start = 26.dp, top = 3.dp, bottom = 3.dp, end = 2.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowContainerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    }

    Row(
        modifier = containerModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!nested) {
            RelationDirectionBadge(isOutgoing = isOutgoing)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = lineText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
