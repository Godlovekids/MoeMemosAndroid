package me.mudkip.moememos.ui.page.memos

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import me.mudkip.moememos.ui.component.ActionIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.ext.icon
import me.mudkip.moememos.ext.popBackStackIfLifecycleIsResumed
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ext.titleResource
import me.mudkip.moememos.ui.component.DeletedMemoPlaceholderCard
import me.mudkip.moememos.ui.component.LocalMemoRelationSheetController
import me.mudkip.moememos.ui.component.MemoCardShape
import me.mudkip.moememos.ui.component.MemoContent
import me.mudkip.moememos.ui.component.MemoRelationDetailCard
import me.mudkip.moememos.ui.component.MemoRelationSectionDivider
import me.mudkip.moememos.ui.component.MemosCardActionButton
import me.mudkip.moememos.ui.component.PinnedMemoBadge
import me.mudkip.moememos.ui.component.memoCardBorder
import me.mudkip.moememos.util.formatMemoFullTime
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoDetailPage(
    navController: NavHostController,
    memoIdentifier: String
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    MemoDetailContent(memoIdentifier) {
        navController.popBackStackIfLifecycleIsResumed(lifecycleOwner)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemoDetailContent(memoIdentifier: String, onBack: () -> Unit) {
    val layoutDirection = LocalLayoutDirection.current
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val relationSheetController = LocalMemoRelationSheetController.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val relationsIndex = memosViewModel.relationsIndex
    val memo = remember(relationsIndex, memosViewModel.memos.toList(), memoIdentifier) {
        memosViewModel.memos.firstOrNull { it.identifier == memoIdentifier }
            ?: relationsIndex.findMemo(memoIdentifier)
    }
    val outgoingIds = remember(relationsIndex, memoIdentifier) {
        relationsIndex.outgoingIds(memoIdentifier)
    }
    val incomingIds = remember(relationsIndex, memoIdentifier) {
        relationsIndex.incomingIds(memoIdentifier)
    }
    var hadMemo by rememberSaveable(memoIdentifier) { mutableStateOf(false) }

    LaunchedEffect(memo?.identifier) {
        when {
            memo != null -> hadMemo = true
            hadMemo -> onBack()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = R.string.memo.string,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                },
                navigationIcon = {
                    ActionIconButton(label = R.string.back.string, onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = R.string.back.string)
                    }
                },
                actions = {
                    memo?.let { MemosCardActionButton(it) }
                }
            )
        }
    ) { innerPadding ->
        if (memo == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(text = R.string.memo_not_found.string)
            }
            return@Scaffold
        }

        val darkTheme = isSystemInDarkTheme()
        val formattedFullTime = remember(memo.date) { formatMemoFullTime(memo.date) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection)
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = MemoCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = memoCardBorder(pinned = memo.pinned),
                shadowElevation = if (darkTheme) 0.dp else 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 8.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (memo.pinned) {
                            PinnedMemoBadge()
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = formattedFullTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        if (currentAccount !is Account.Local && memo.needsSync) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = R.string.memo_sync_pending.string,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(16.dp),
                            )
                        }
                        if (userStateViewModel.currentUser?.defaultVisibility != memo.visibility) {
                            Icon(
                                imageVector = memo.visibility.icon,
                                contentDescription = stringResource(memo.visibility.titleResource),
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(16.dp)
                            )
                        }
                    }

                    MemoContent(
                        memo = memo,
                        selectable = true,
                        checkboxChange = { checked, startOffset, endOffset ->
                            scope.launch {
                                var text = memo.content.substring(startOffset, endOffset)
                                text = if (checked) {
                                    text.replace("[ ]", "[x]")
                                } else {
                                    text.replace("[x]", "[ ]")
                                }
                                memosViewModel.editMemo(
                                    memo.identifier,
                                    memo.content.replaceRange(startOffset, endOffset, text),
                                    memo.resources,
                                    memo.visibility
                                )
                            }
                        },
                        onMemoClick = { targetId ->
                            relationSheetController?.openFocus(targetId)
                        }
                    )
                }
            }

            if (outgoingIds.isNotEmpty() || incomingIds.isNotEmpty()) {
                val relatedCardColor = MaterialTheme.colorScheme.surfaceContainerLow
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (outgoingIds.isNotEmpty()) {
                        MemoRelationSectionDivider(
                            text = if (outgoingIds.size == 1) {
                                stringResource(R.string.referencing_following_memo_one)
                            } else {
                                stringResource(R.string.referencing_following_memos, outgoingIds.size)
                            }
                        )
                        outgoingIds.forEach { targetId ->
                            val targetMemo = relationsIndex.findMemo(targetId)
                            if (targetMemo != null) {
                                MemoRelationDetailCard(
                                    memo = targetMemo,
                                    showRelationsFooter = true,
                                    containerColor = relatedCardColor,
                                    onClick = { relationSheetController?.openFocus(targetMemo.identifier) },
                                    onMemoLinkClick = { nextId -> relationSheetController?.openFocus(nextId) },
                                    onOpenOutgoing = { relationSheetController?.openOutgoing(targetMemo.identifier) },
                                    onOpenIncoming = { relationSheetController?.openIncoming(targetMemo.identifier) },
                                )
                            } else {
                                DeletedMemoPlaceholderCard(
                                    containerColor = relatedCardColor
                                )
                            }
                        }
                    }

                    if (incomingIds.isNotEmpty()) {
                        MemoRelationSectionDivider(
                            text = if (incomingIds.size == 1) {
                                stringResource(R.string.referenced_by_following_memo_one)
                            } else {
                                stringResource(R.string.referenced_by_following_memos, incomingIds.size)
                            }
                        )
                        incomingIds.forEach { sourceId ->
                            val sourceMemo = relationsIndex.findMemo(sourceId)
                            if (sourceMemo != null) {
                                MemoRelationDetailCard(
                                    memo = sourceMemo,
                                    showRelationsFooter = true,
                                    containerColor = relatedCardColor,
                                    onClick = { relationSheetController?.openFocus(sourceMemo.identifier) },
                                    onMemoLinkClick = { nextId -> relationSheetController?.openFocus(nextId) },
                                    onOpenOutgoing = { relationSheetController?.openOutgoing(sourceMemo.identifier) },
                                    onOpenIncoming = { relationSheetController?.openIncoming(sourceMemo.identifier) },
                                )
                            } else {
                                DeletedMemoPlaceholderCard(
                                    containerColor = relatedCardColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(innerPadding.calculateBottomPadding() + 16.dp))
        }
    }
}
