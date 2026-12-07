package me.mudkip.moememos.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.local.entity.MemoEntity
import me.mudkip.moememos.ui.page.common.LocalRootNavController
import me.mudkip.moememos.ui.page.common.RouteName
import me.mudkip.moememos.viewmodel.LocalMemos
import java.net.URLEncoder

enum class MemoRelationSheetMode {
    FOCUS,
    OUTGOING,
    INCOMING,
}

data class MemoRelationSheetNode(
    val memoId: String,
    val mode: MemoRelationSheetMode,
)

@Stable
class MemoRelationSheetController {
    val stack = mutableStateListOf<MemoRelationSheetNode>()

    val currentNode: MemoRelationSheetNode?
        get() = stack.lastOrNull()

    val canNavigateBack: Boolean
        get() = stack.size > 1

    fun openFocus(memoId: String) {
        push(MemoRelationSheetNode(memoId, MemoRelationSheetMode.FOCUS))
    }

    fun openOutgoing(memoId: String) {
        push(MemoRelationSheetNode(memoId, MemoRelationSheetMode.OUTGOING))
    }

    fun openIncoming(memoId: String) {
        push(MemoRelationSheetNode(memoId, MemoRelationSheetMode.INCOMING))
    }

    private fun push(node: MemoRelationSheetNode) {
        if (stack.lastOrNull() == node) return
        stack.add(node)
    }

    fun navigateBack() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else {
            stack.clear()
        }
    }

    fun dismiss() {
        stack.clear()
    }
}

val LocalMemoRelationSheetController = compositionLocalOf<MemoRelationSheetController?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoRelationSheetHost(
    controller: MemoRelationSheetController,
) {
    val node = controller.currentNode ?: return
    val memosViewModel = LocalMemos.current
    val rootNavController = LocalRootNavController.current
    val relationsIndex = memosViewModel.relationsIndex
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentMemo = remember(relationsIndex, node.memoId) {
        relationsIndex.findMemo(node.memoId)
    }
    val outgoingIds = remember(relationsIndex, node.memoId) {
        relationsIndex.outgoingIds(node.memoId)
    }
    val incomingIds = remember(relationsIndex, node.memoId) {
        relationsIndex.incomingIds(node.memoId)
    }

    val handleTagClick: (String) -> Unit = { tag ->
        controller.dismiss()
        rootNavController.navigate("${RouteName.TAG}/${URLEncoder.encode(tag, "UTF-8")}") {
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = { controller.dismiss() },
        sheetState = sheetState,
        dragHandle = null,
        shape = BottomSheetTopShape,
        containerColor = MaterialTheme.colorScheme.background,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        BackHandler {
            controller.navigateBack()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            BottomSheetDragHandle()

            // Top header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (controller.canNavigateBack) {
                                controller.navigateBack()
                            } else {
                                controller.dismiss()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (controller.canNavigateBack) {
                            Icons.AutoMirrored.Filled.ArrowBack
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = stringResource(
                            if (controller.canNavigateBack) R.string.back else R.string.close
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.memo_detail),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )

                if (controller.canNavigateBack) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { controller.dismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(32.dp))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Primary memo card
                item(key = "primary-${node.memoId}") {
                    if (currentMemo != null) {
                        MemoRelationDetailCard(
                            memo = currentMemo,
                            showRelationsFooter = false,
                            onTagClick = handleTagClick,
                            onMemoLinkClick = { targetId -> controller.openFocus(targetId) },
                            onOpenOutgoing = { controller.openOutgoing(currentMemo.identifier) },
                            onOpenIncoming = { controller.openIncoming(currentMemo.identifier) },
                        )
                    } else {
                        DeletedMemoPlaceholderCard()
                    }
                }

                val showOutgoing = (node.mode == MemoRelationSheetMode.OUTGOING || node.mode == MemoRelationSheetMode.FOCUS) &&
                    outgoingIds.isNotEmpty()
                val showIncoming = (node.mode == MemoRelationSheetMode.INCOMING || node.mode == MemoRelationSheetMode.FOCUS) &&
                    incomingIds.isNotEmpty()

                if (showOutgoing) {
                    item(key = "outgoing-divider-${node.memoId}") {
                        MemoRelationSectionDivider(
                            text = if (outgoingIds.size == 1) {
                                stringResource(R.string.referencing_following_memo_one)
                            } else {
                                stringResource(R.string.referencing_following_memos, outgoingIds.size)
                            }
                        )
                    }
                    items(outgoingIds, key = { "out-${node.memoId}-$it" }) { targetId ->
                        val targetMemo = relationsIndex.findMemo(targetId)
                        if (targetMemo != null) {
                            MemoRelationDetailCard(
                                memo = targetMemo,
                                showRelationsFooter = true,
                                onTagClick = handleTagClick,
                                onMemoLinkClick = { nextId -> controller.openFocus(nextId) },
                                onOpenOutgoing = { controller.openOutgoing(targetMemo.identifier) },
                                onOpenIncoming = { controller.openIncoming(targetMemo.identifier) },
                            )
                        } else {
                            DeletedMemoPlaceholderCard()
                        }
                    }
                }

                if (showIncoming) {
                    item(key = "incoming-divider-${node.memoId}") {
                        MemoRelationSectionDivider(
                            text = if (incomingIds.size == 1) {
                                stringResource(R.string.referenced_by_following_memo_one)
                            } else {
                                stringResource(R.string.referenced_by_following_memos, incomingIds.size)
                            }
                        )
                    }
                    items(incomingIds, key = { "in-${node.memoId}-$it" }) { sourceId ->
                        val sourceMemo = relationsIndex.findMemo(sourceId)
                        if (sourceMemo != null) {
                            MemoRelationDetailCard(
                                memo = sourceMemo,
                                showRelationsFooter = true,
                                onTagClick = handleTagClick,
                                onMemoLinkClick = { nextId -> controller.openFocus(nextId) },
                                onOpenOutgoing = { controller.openOutgoing(sourceMemo.identifier) },
                                onOpenIncoming = { controller.openIncoming(sourceMemo.identifier) },
                            )
                        } else {
                            DeletedMemoPlaceholderCard()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemoRelationSectionDivider(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
fun DeletedMemoPlaceholderCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
) {
    Surface(
        shape = MemoCardShape,
        color = containerColor,
        border = memoCardBorder(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.memo_deleted),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
        )
    }
}

@Composable
fun MemoRelationDetailCard(
    memo: MemoEntity,
    showRelationsFooter: Boolean,
    onTagClick: ((String) -> Unit)? = null,
    onMemoLinkClick: ((String) -> Unit)? = null,
    onOpenOutgoing: (() -> Unit)? = null,
    onOpenIncoming: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    modifier: Modifier = Modifier,
) {
    val memosViewModel = LocalMemos.current
    val scope = rememberCoroutineScope()
    val relationsIndex = memosViewModel.relationsIndex
    val outgoingIds = remember(relationsIndex, memo.identifier) {
        relationsIndex.outgoingIds(memo.identifier)
    }
    val incomingIds = remember(relationsIndex, memo.identifier) {
        relationsIndex.incomingIds(memo.identifier)
    }
    val dateText = rememberMemoSmartTime(memo.date)

    Surface(
        shape = MemoCardShape,
        color = containerColor,
        border = memoCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .clip(MemoCardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
                if (memo.archived) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.archived),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!memo.archived) {
                    MemosCardActionButton(memo)
                }
            }

            MemoContent(
                memo = memo,
                previewMode = false,
                selectable = false,
                checkboxChange = { checked, startOffset, endOffset ->
                    if (!memo.archived) {
                        scope.launch {
                            var updated = memo.content.substring(startOffset, endOffset)
                            updated = if (checked) {
                                updated.replace("[ ]", "[x]")
                            } else {
                                updated.replace("[x]", "[ ]")
                            }
                            memosViewModel.editMemo(
                                memo.identifier,
                                memo.content.replaceRange(startOffset, endOffset, updated),
                                memo.resources,
                                memo.visibility,
                            )
                        }
                    }
                },
                onTagClick = onTagClick,
                onMemoClick = onMemoLinkClick,
            )

            if (showRelationsFooter && (outgoingIds.isNotEmpty() || incomingIds.isNotEmpty())) {
                val footerRowBg = if (containerColor == MaterialTheme.colorScheme.surfaceContainerLow) {
                    MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
                MemoRelationsFooter(
                    memoId = memo.identifier,
                    outgoingIds = outgoingIds,
                    incomingIds = incomingIds,
                    findMemo = { id -> relationsIndex.findMemo(id) },
                    onOpenOutgoing = { onOpenOutgoing?.invoke() },
                    onOpenIncoming = { onOpenIncoming?.invoke() },
                    rowContainerColor = footerRowBg,
                )
            }
        }
    }
}
