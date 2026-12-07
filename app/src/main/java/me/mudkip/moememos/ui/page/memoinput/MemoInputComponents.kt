package me.mudkip.moememos.ui.page.memoinput

import android.content.ClipData
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.KeyboardTab
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Attachment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.local.entity.ResourceEntity
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.model.MemoLocation
import me.mudkip.moememos.data.model.MemoVisibility
import me.mudkip.moememos.ext.icon
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ext.titleResource
import me.mudkip.moememos.ui.component.ActionIconButton
import me.mudkip.moememos.ui.component.Attachment
import me.mudkip.moememos.ui.component.InputImage
import me.mudkip.moememos.ui.component.MemoLocationRow
import me.mudkip.moememos.ui.theme.tagSuggestionPopupBgDark
import me.mudkip.moememos.ui.theme.tagSuggestionPopupBgLight
import me.mudkip.moememos.viewmodel.MemoInputViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemoInputTopBar(
    isEditMode: Boolean,
    canSubmit: Boolean,
    onClose: () -> Unit,
    onSubmit: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        title = {
            if (!isEditMode) {
                Text(
                    text = R.string.compose.string,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        },
        navigationIcon = {
            ActionIconButton(label = stringResource(R.string.close), onClick = onClose) {
                Icon(
                    imageVector = if (isEditMode) Icons.AutoMirrored.Filled.ArrowBack else Icons.Filled.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        actions = {
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .height(34.dp)
                    .width(54.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        if (canSubmit) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                    .clickable(enabled = canSubmit, onClick = onSubmit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.post),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    )
}

@Composable
private fun FormattingButtons(
    onFormat: (MarkdownFormat) -> Unit,
) {
    MarkdownFormat.entries
        .filter {
            it != MarkdownFormat.BOLD &&
                it != MarkdownFormat.BULLET &&
                it != MarkdownFormat.NUMBERED
        }
        .forEach { format ->
            ActionIconButton(label = format.label, onClick = { onFormat(format) }) {
                when (format) {
                    MarkdownFormat.ITALIC -> Icon(Icons.Outlined.FormatItalic, contentDescription = format.label)
                    MarkdownFormat.STRIKETHROUGH -> Icon(Icons.Outlined.FormatStrikethrough, contentDescription = format.label)
                    MarkdownFormat.H1, MarkdownFormat.H2, MarkdownFormat.H3 -> Text(
                        text = format.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Unit
                }
            }
        }
}

@Composable
internal fun MemoInputBottomBar(
    currentAccount: Account?,
    currentVisibility: MemoVisibility,
    showSpaceVisibility: Boolean,
    visibilityMenuExpanded: Boolean,
    onVisibilityExpandedChange: (Boolean) -> Unit,
    onVisibilitySelected: (MemoVisibility) -> Unit,
    onHashTagClick: () -> Unit,
    onToggleTodoItem: () -> Unit,
    onPickImage: () -> Unit,
    onPickAttachment: () -> Unit,
    onTakePhoto: () -> Unit,
    onFormat: (MarkdownFormat) -> Unit,
    currentListState: CurrentListState = CurrentListState(),
    onToggleBulletList: () -> Unit = { onFormat(MarkdownFormat.BULLET) },
    onToggleOrderedList: () -> Unit = { onFormat(MarkdownFormat.NUMBERED) },
    onIndentList: () -> Unit = {},
    onOutdentList: () -> Unit = {},
    dismissPopups: Boolean = false,
    showLocation: Boolean = false,
    onLocationClick: () -> Unit = {},
    showMemoReference: Boolean = false,
    onMemoReferenceClick: () -> Unit = {},
    showInlineSend: Boolean = false,
    canSubmit: Boolean = false,
    onSubmit: () -> Unit = {},
    applyNavigationBarsPadding: Boolean = true,
) {
    var showMoreTools by remember { mutableStateOf(false) }
    var showListPopup by remember { mutableStateOf(false) }
    val moreScrollState = rememberScrollState()
    val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
    val activeChipColor = MaterialTheme.colorScheme.surfaceVariant
    val isBulletOrOrdered = currentListState.activeKind == ActiveListKind.BULLET ||
        currentListState.activeKind == ActiveListKind.ORDERED

    LaunchedEffect(dismissPopups) {
        if (dismissPopups) {
            showListPopup = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .then(
                if (applyNavigationBarsPadding) {
                    Modifier.windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                } else {
                    Modifier
                }
            )
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )

        // Expandable secondary row for camera, attachment, location, visibility & extra markdown formats
        if (showMoreTools) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(moreScrollState)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (currentAccount !is Account.Local) {
                    Box {
                        DropdownMenu(
                            expanded = visibilityMenuExpanded,
                            onDismissRequest = { onVisibilityExpandedChange(false) },
                            properties = PopupProperties(focusable = false)
                        ) {
                            MemoVisibility.entries
                                .filter { it != MemoVisibility.SPACE || showSpaceVisibility }
                                .forEach { visibility ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(visibility.titleResource)) },
                                        onClick = {
                                            onVisibilitySelected(visibility)
                                            onVisibilityExpandedChange(false)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                visibility.icon,
                                                contentDescription = stringResource(visibility.titleResource)
                                            )
                                        },
                                        trailingIcon = {
                                            if (currentVisibility == visibility) {
                                                Icon(Icons.Outlined.Check, contentDescription = null)
                                            }
                                        }
                                    )
                                }
                        }
                        ActionIconButton(
                            label = stringResource(currentVisibility.titleResource),
                            onClick = { onVisibilityExpandedChange(!visibilityMenuExpanded) }
                        ) {
                            Icon(
                                currentVisibility.icon,
                                contentDescription = stringResource(currentVisibility.titleResource),
                                tint = iconTint,
                            )
                        }
                    }
                }

                ActionIconButton(label = stringResource(R.string.add_task), onClick = onToggleTodoItem) {
                    Icon(
                        Icons.Outlined.CheckBox,
                        contentDescription = stringResource(R.string.add_task),
                        tint = if (currentListState.activeKind == ActiveListKind.TODO) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            iconTint
                        },
                    )
                }

                ActionIconButton(label = stringResource(R.string.take_photo), onClick = onTakePhoto) {
                    Icon(
                        Icons.Outlined.PhotoCamera,
                        contentDescription = stringResource(R.string.take_photo),
                        tint = iconTint,
                    )
                }

                ActionIconButton(label = stringResource(R.string.attachment), onClick = onPickAttachment) {
                    Icon(
                        Icons.Outlined.Attachment,
                        contentDescription = stringResource(R.string.attachment),
                        tint = iconTint,
                    )
                }

                if (showLocation) {
                    ActionIconButton(label = stringResource(R.string.memo_location), onClick = onLocationClick) {
                        Icon(
                            Icons.Outlined.LocationOn,
                            contentDescription = stringResource(R.string.memo_location),
                            tint = iconTint,
                        )
                    }
                }

                FormattingButtons(onFormat = onFormat)
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
        }

        // Primary flomo-style compact toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIconButton(
                label = stringResource(R.string.tag),
                onClick = {
                    showListPopup = false
                    showMoreTools = false
                    onHashTagClick()
                },
            ) {
                Icon(
                    Icons.Outlined.Tag,
                    contentDescription = stringResource(R.string.tag),
                    tint = iconTint,
                )
            }

            if (showMemoReference) {
                ActionIconButton(
                    label = stringResource(R.string.link_memo),
                    onClick = {
                        showListPopup = false
                        onMemoReferenceClick()
                    },
                ) {
                    Icon(
                        Icons.Outlined.AlternateEmail,
                        contentDescription = stringResource(R.string.link_memo),
                        tint = iconTint,
                    )
                }
            }

            ActionIconButton(
                label = stringResource(R.string.add_image),
                onClick = {
                    showListPopup = false
                    onPickImage()
                },
            ) {
                Icon(
                    Icons.Outlined.Image,
                    contentDescription = stringResource(R.string.add_image),
                    tint = iconTint,
                )
            }

            ToolbarVerticalDivider()

            ActionIconButton(
                label = MarkdownFormat.BOLD.label,
                onClick = {
                    showListPopup = false
                    onFormat(MarkdownFormat.BOLD)
                },
            ) {
                Icon(
                    Icons.Outlined.FormatBold,
                    contentDescription = MarkdownFormat.BOLD.label,
                    tint = iconTint,
                )
            }

            Box(contentAlignment = Alignment.Center) {
                if (showListPopup) {
                    ListFormatPopup(
                        currentListState = currentListState,
                        onBulletClick = onToggleBulletList,
                        onOrderedClick = onToggleOrderedList,
                        onIndentClick = onIndentList,
                        onOutdentClick = onOutdentList,
                        onDismiss = { showListPopup = false },
                    )
                }
                ActionIconButton(
                    label = stringResource(R.string.list_tools),
                    onClick = {
                        showMoreTools = false
                        if (showListPopup) {
                            showListPopup = false
                        } else {
                            if (currentListState.activeKind == null) {
                                onToggleBulletList()
                            }
                            showListPopup = true
                        }
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (showListPopup || isBulletOrOrdered) activeChipColor
                                else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (currentListState.activeKind == ActiveListKind.ORDERED) {
                                Icons.Outlined.FormatListNumbered
                            } else {
                                Icons.AutoMirrored.Outlined.FormatListBulleted
                            },
                            contentDescription = stringResource(R.string.list_tools),
                            tint = if (showListPopup || isBulletOrOrdered) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                iconTint
                            },
                        )
                    }
                }
            }

            ActionIconButton(
                label = stringResource(R.string.more_tools),
                onClick = {
                    showListPopup = false
                    showMoreTools = !showMoreTools
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showMoreTools) activeChipColor else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.MoreHoriz,
                        contentDescription = stringResource(R.string.more_tools),
                        tint = if (showMoreTools) MaterialTheme.colorScheme.onSurface else iconTint,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (showInlineSend) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(34.dp)
                        .width(58.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (canSubmit) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                        .clickable(enabled = canSubmit, onClick = onSubmit),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.post),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListFormatPopup(
    currentListState: CurrentListState,
    onBulletClick: () -> Unit,
    onOrderedClick: () -> Unit,
    onIndentClick: () -> Unit,
    onOutdentClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    val gapPx = with(density) { 10.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val positionProvider = remember(gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val anchorCenterX = anchorBounds.left + anchorBounds.width / 2
                val rawX = anchorCenterX - popupContentSize.width / 2
                val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                val x = rawX.coerceIn(marginPx, maxX)
                val y = (anchorBounds.top - gapPx - popupContentSize.height).coerceAtLeast(marginPx)
                return IntOffset(x, y)
            }
        }
    }
    val containerColor = if (darkTheme) tagSuggestionPopupBgDark else tagSuggestionPopupBgLight
    val borderColor = if (darkTheme) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val activeBg = if (darkTheme) Color(0xFF26292D) else MaterialTheme.colorScheme.surfaceVariant
    val activeIconColor = if (darkTheme) Color(0xFFF2F4F7) else MaterialTheme.colorScheme.onSurface
    val normalIconColor = if (darkTheme) Color(0xFFD0D5DD) else MaterialTheme.colorScheme.onSurfaceVariant

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = containerColor,
            border = BorderStroke(0.5.dp, borderColor),
            shadowElevation = if (darkTheme) 12.dp else 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ListPopupActionButton(
                    icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                    label = stringResource(R.string.bullet_list),
                    selected = currentListState.activeKind == ActiveListKind.BULLET,
                    enabled = true,
                    activeBg = activeBg,
                    activeTint = activeIconColor,
                    normalTint = normalIconColor,
                    onClick = onBulletClick,
                )
                ListPopupActionButton(
                    icon = Icons.Outlined.FormatListNumbered,
                    label = stringResource(R.string.numbered_list),
                    selected = currentListState.activeKind == ActiveListKind.ORDERED,
                    enabled = true,
                    activeBg = activeBg,
                    activeTint = activeIconColor,
                    normalTint = normalIconColor,
                    onClick = onOrderedClick,
                )
                ListPopupActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardTab,
                    label = stringResource(R.string.indent_list),
                    selected = false,
                    enabled = currentListState.canIndent,
                    activeBg = activeBg,
                    activeTint = activeIconColor,
                    normalTint = normalIconColor,
                    onClick = onIndentClick,
                )
                ListPopupActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardTab,
                    label = stringResource(R.string.outdent_list),
                    selected = false,
                    enabled = currentListState.canOutdent,
                    activeBg = activeBg,
                    activeTint = activeIconColor,
                    normalTint = normalIconColor,
                    mirrorHorizontal = true,
                    onClick = onOutdentClick,
                )
            }
        }
    }
}

@Composable
private fun ListPopupActionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    activeBg: Color,
    activeTint: Color,
    normalTint: Color,
    mirrorHorizontal: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> normalTint.copy(alpha = 0.28f)
        selected -> activeTint
        else -> normalTint
    }
    Box(
        modifier = Modifier
            .size(width = 42.dp, height = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .then(if (mirrorHorizontal) Modifier.graphicsLayer { scaleX = -1f } else Modifier),
        )
    }
}

@Composable
private fun ToolbarVerticalDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(16.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    )
}

@Stable
internal class TagAnchorTracker {
    var textLayoutResult by mutableStateOf<TextLayoutResult?>(null)
    var editorViewportInWindow by mutableStateOf<Rect?>(null)
    var overlayOriginInWindow by mutableStateOf(Offset.Unspecified)
    var scrollState by mutableStateOf<ScrollState?>(null)
    var contentStartPaddingPx by mutableFloatStateOf(0f)
    var contentTopPaddingPx by mutableFloatStateOf(0f)
}

private fun Modifier.verticalScrollbar(
    scrollState: ScrollState,
    color: Color,
    width: Dp = 3.dp,
    minThumbHeight: Dp = 28.dp,
    endPadding: Dp = 4.dp,
    verticalPadding: Dp = 8.dp,
): Modifier = drawWithContent {
    drawContent()
    val maxScroll = scrollState.maxValue
    if (maxScroll <= 0) return@drawWithContent
    val viewportHeight = size.height
    val vPadPx = verticalPadding.toPx()
    val trackHeight = (viewportHeight - vPadPx * 2f).coerceAtLeast(0f)
    if (trackHeight <= 0f) return@drawWithContent
    val contentHeight = viewportHeight + maxScroll
    val thumbHeight = (trackHeight * (viewportHeight / contentHeight))
        .coerceIn(minThumbHeight.toPx().coerceAtMost(trackHeight), trackHeight)
    val scrollFraction = (scrollState.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
    val thumbTop = vPadPx + (trackHeight - thumbHeight) * scrollFraction
    val barWidthPx = width.toPx()
    val radiusPx = barWidthPx / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width - endPadding.toPx() - barWidthPx, thumbTop),
        size = Size(barWidthPx, thumbHeight),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MemoInputEditor(
    modifier: Modifier = Modifier,
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    focusRequester: FocusRequester,
    validMimeTypePrefixes: Set<String>,
    onDroppedText: (String) -> Unit,
    uploadResources: List<ResourceEntity>,
    inputViewModel: MemoInputViewModel,
    location: MemoLocation? = null,
    onLocationClick: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    timestampHeader: String? = null,
    compactMode: Boolean = false,
    anchorTracker: TagAnchorTracker? = null,
    scrollState: ScrollState = rememberScrollState(),
) {
    val imageResources = remember(uploadResources) {
        uploadResources.filter { it.mimeType?.startsWith("image/") == true }
    }
    val attachmentResources = remember(uploadResources) {
        uploadResources.filterNot { it.mimeType?.startsWith("image/") == true }
    }
    val scrollbarAlpha by animateFloatAsState(
        targetValue = if (scrollState.isScrollInProgress) 0.45f else 0.22f,
        label = "editorScrollbarAlpha",
    )
    val scrollbarColor = MaterialTheme.colorScheme.onSurface.copy(alpha = scrollbarAlpha)
    val horizontalPadding = 20.dp
    val verticalPadding = if (compactMode) 14.dp else 10.dp
    val density = LocalDensity.current
    val latestText by rememberUpdatedState(text)
    val bottomTolerancePx = with(density) { 24.dp.roundToPx() }

    // Keep the editor pinned to the bottom when viewport shrinks (IME, image bar, extra toolbar, location)
    // or text expands at the end, only if the user was already near the bottom with cursor at the end.
    LaunchedEffect(scrollState) {
        var isDragging = false
        launch {
            scrollState.interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is DragInteraction.Start -> isDragging = true
                    is DragInteraction.Stop, is DragInteraction.Cancel -> isDragging = false
                }
            }
        }
        var lastValidMax = -1
        var lastValue = 0
        snapshotFlow { scrollState.maxValue to scrollState.value }
            .collect { (max, value) ->
                if (max == Int.MAX_VALUE) return@collect
                val grew = lastValidMax >= 0 && max > lastValidMax
                val wasNearBottom = lastValidMax >= 0 &&
                    lastValue >= (lastValidMax - bottomTolerancePx).coerceAtLeast(0)
                val cursorAtEnd = latestText.selection.collapsed &&
                    latestText.selection.end == latestText.text.length
                if (grew && wasNearBottom && cursorAtEnd && !isDragging && value < max) {
                    scrollState.scrollTo(max)
                    lastValidMax = max
                    lastValue = max
                } else {
                    lastValidMax = max
                    lastValue = value
                }
            }
    }

    if (anchorTracker != null) {
        val startPadPx = with(density) { horizontalPadding.toPx() }
        val topPadPx = with(density) { verticalPadding.toPx() }
        SideEffect {
            anchorTracker.scrollState = scrollState
            anchorTracker.contentStartPaddingPx = startPadPx
            anchorTracker.contentTopPaddingPx = topPadPx
        }
    }

    Column(
        modifier
            .then(if (compactMode) Modifier.fillMaxWidth() else Modifier.fillMaxHeight())
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .dragAndDropTarget(
                shouldStartDragAndDrop = accept@{ startEvent ->
                    startEvent
                        .mimeTypes()
                        .any { eventMimeType ->
                            validMimeTypePrefixes.any(eventMimeType::startsWith)
                        }
                },
                target = object : DragAndDropTarget {
                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        val androidDragEvent = event.toAndroidDragEvent()
                        val concatText = androidDragEvent.clipData
                            .textList()
                            .fold("") { acc, droppedText ->
                                if (acc.isNotBlank()) {
                                    acc.trimEnd { it == '\n' } + "\n\n" + droppedText.trimStart { it == '\n' }
                                } else {
                                    droppedText
                                }
                            }
                        onDroppedText(concatText)
                        return true
                    }
                }
            )
    ) {
        if (!timestampHeader.isNullOrBlank()) {
            Text(
                text = timestampHeader,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 6.dp),
            )
        }

        val editorBoxModifier = if (compactMode) {
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 120.dp)
                .onGloballyPositioned { coords ->
                    anchorTracker?.editorViewportInWindow = coords.boundsInWindow()
                }
                .verticalScrollbar(scrollState, scrollbarColor)
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coords ->
                    anchorTracker?.editorViewportInWindow = coords.boundsInWindow()
                }
                .verticalScrollbar(scrollState, scrollbarColor)
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        }

        Box(modifier = editorBoxModifier) {
            if (text.text.isEmpty()) {
                Text(
                    text = R.string.any_thoughts.string,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                onTextLayout = { layoutResult ->
                    anchorTracker?.textLayoutResult = layoutResult
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (compactMode) Modifier.heightIn(min = 92.dp) else Modifier)
                    .focusRequester(focusRequester),
            )
        }

        location?.let {
            MemoLocationRow(it, Modifier.padding(horizontal = 20.dp, vertical = 4.dp), onClick = onLocationClick)
        }

        if (imageResources.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .height(80.dp)
                    .padding(
                        start = 15.dp,
                        end = 15.dp,
                        bottom = if (attachmentResources.isEmpty()) 12.dp else 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(imageResources, key = { it.identifier }) { resource ->
                    InputImage(resource = resource, inputViewModel = inputViewModel)
                }
            }
        }

        if (attachmentResources.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .padding(start = 15.dp, end = 15.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(attachmentResources, key = { it.identifier }) { resource ->
                    Attachment(
                        resource = resource,
                        onRemove = { inputViewModel.deleteResource(resource.identifier) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ScrollToBottomOnInitEffect(
    scrollState: ScrollState,
    enabled: Boolean,
    windowMillis: Long = 1000L,
    onFinished: () -> Unit,
) {
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        val dragWatcher = launch {
            scrollState.interactionSource.interactions.collect { interaction ->
                if (interaction is DragInteraction.Start) {
                    onFinished()
                }
            }
        }
        val scrollFollower = launch {
            snapshotFlow { scrollState.maxValue to scrollState.value }
                .collect { (max, current) ->
                    if (max in 1 until Int.MAX_VALUE && current < max) {
                        scrollState.scrollTo(max)
                    }
                }
        }
        try {
            delay(windowMillis)
            onFinished()
        } finally {
            dragWatcher.cancel()
            scrollFollower.cancel()
        }
    }
}

@Composable
internal fun SaveChangesDialog(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_changes_title)) },
        text = { Text(stringResource(R.string.save_changes_message)) },
        confirmButton = {
            Button(onClick = onSave) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Button(onClick = onDiscard) {
                Text(stringResource(R.string.discard))
            }
        }
    )
}

private val BlockParentVerticalScrollConnection = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset(0f, available.y)

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity = Velocity(0f, available.y)
}

@Composable
internal fun AnchoredTagSuggestionOverlay(
    tags: List<String>,
    transformedAnchorOffset: Int,
    anchorTracker: TagAnchorTracker,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            TagSuggestionCard(
                tags = tags,
                onTagClick = onTagClick,
            )
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val measurable = measurables.firstOrNull()
            ?: return@Layout layout(constraints.maxWidth, constraints.maxHeight) {}

        val containerWidth = constraints.maxWidth
        val containerHeight = constraints.maxHeight
        val marginH = 16.dp.roundToPx()
        val topMargin = 8.dp.roundToPx()
        val gap = 12.dp.roundToPx()
        val minPopupWidth = 220.dp.roundToPx()
        val maxPopupWidth = 340.dp.roundToPx()
        val maxCardHeight = 280.dp.roundToPx()
        val minAboveHeight = 64.dp.roundToPx()

        val textLayout = anchorTracker.textLayoutResult
        val viewport = anchorTracker.editorViewportInWindow
        val overlayOrigin = anchorTracker.overlayOriginInWindow
        val scrollOffset = anchorTracker.scrollState?.value ?: 0

        if (textLayout != null && viewport != null && overlayOrigin.isSpecified) {
            val safeOffset = transformedAnchorOffset.coerceIn(0, textLayout.layoutInput.text.length)
            val hashRect = textLayout.getCursorRect(safeOffset)
            val vpLeft = viewport.left - overlayOrigin.x
            val vpTop = viewport.top - overlayOrigin.y
            val vpBottom = viewport.bottom - overlayOrigin.y
            val anchorX = (vpLeft + anchorTracker.contentStartPaddingPx + hashRect.left).roundToInt()
            val anchorTop = (vpTop + anchorTracker.contentTopPaddingPx - scrollOffset + hashRect.top).roundToInt()
            val anchorBottom = (vpTop + anchorTracker.contentTopPaddingPx - scrollOffset + hashRect.bottom).roundToInt()

            val popupConstraint = computeTagPopupConstraint(
                containerWidth = containerWidth,
                anchorTop = anchorTop,
                anchorBottom = anchorBottom,
                viewportTop = vpTop.roundToInt(),
                viewportBottom = vpBottom.roundToInt(),
                horizontalMargin = marginH,
                topMargin = topMargin,
                gap = gap,
                minWidth = minPopupWidth,
                maxWidth = maxPopupWidth,
                maxHeight = maxCardHeight,
                minAboveHeight = minAboveHeight,
            )
            val placeable = measurable.measure(
                Constraints(
                    minWidth = popupConstraint.popupWidth,
                    maxWidth = popupConstraint.popupWidth,
                    minHeight = 0,
                    maxHeight = popupConstraint.maxPopupHeight,
                )
            )
            val (x, y) = computeTagPopupPosition(
                containerWidth = containerWidth,
                containerHeight = containerHeight,
                anchorX = anchorX,
                constraint = popupConstraint,
                measuredWidth = placeable.width,
                measuredHeight = placeable.height,
                horizontalMargin = marginH,
                topMargin = topMargin,
                gap = gap,
            )
            layout(containerWidth, containerHeight) {
                placeable.placeRelative(x, y)
            }
        } else {
            val availableWidth = (containerWidth - marginH * 2).coerceAtLeast(0)
            val fallbackWidth = (containerWidth * 0.80f).roundToInt()
                .coerceIn(minPopupWidth.coerceAtMost(availableWidth), maxPopupWidth)
                .coerceAtMost(availableWidth)
            val fallbackBottomGap = 64.dp.roundToPx()
            val fallbackMaxHeight = (containerHeight - topMargin - fallbackBottomGap)
                .coerceIn(0, maxCardHeight)
            val placeable = measurable.measure(
                Constraints(
                    minWidth = fallbackWidth,
                    maxWidth = fallbackWidth,
                    minHeight = 0,
                    maxHeight = fallbackMaxHeight,
                )
            )
            val y = (containerHeight - fallbackBottomGap - placeable.height).coerceAtLeast(topMargin)
            layout(containerWidth, containerHeight) {
                placeable.placeRelative(marginH, y)
            }
        }
    }
}

@Composable
internal fun TagSuggestionCard(
    tags: List<String>,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor = if (darkTheme) tagSuggestionPopupBgDark else tagSuggestionPopupBgLight
    val borderColor = if (darkTheme) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }
    val hashColor = if (darkTheme) Color(0xFFD0D5DD) else MaterialTheme.colorScheme.onSurfaceVariant
    val labelColor = if (darkTheme) Color(0xFFF2F4F7) else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor),
        shadowElevation = if (darkTheme) 12.dp else 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp)
            .nestedScroll(BlockParentVerticalScrollConnection)
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            items(tags, key = { it }) { tag ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTagClick(tag) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = hashColor,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.bodyLarge,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun ClipData.textList(): List<String> {
    return (0 until itemCount)
        .mapNotNull(::getItemAt)
        .mapNotNull { it.text?.toString() }
}
