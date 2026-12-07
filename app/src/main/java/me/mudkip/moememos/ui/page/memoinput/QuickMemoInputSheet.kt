package me.mudkip.moememos.ui.page.memoinput

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.sandwich.suspendOnSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.mudkip.moememos.MoeMemosFileProvider
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.model.MemoLocationChange
import me.mudkip.moememos.data.model.MemoVisibility
import me.mudkip.moememos.ext.suspendOnErrorMessage
import me.mudkip.moememos.ui.component.BottomSheetDragHandle
import me.mudkip.moememos.ui.component.BottomSheetTopShape
import me.mudkip.moememos.ui.theme.memoReferenceLinkDark
import me.mudkip.moememos.ui.theme.memoReferenceLinkLight
import me.mudkip.moememos.ui.theme.memoTagTextDark
import me.mudkip.moememos.ui.theme.memoTagTextLight
import me.mudkip.moememos.util.buildEditorReferenceLabel
import me.mudkip.moememos.util.extractCustomTags
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState
import me.mudkip.moememos.viewmodel.MemoInputViewModel

private const val QuickMaxSelectableImages = 100

@Composable
fun QuickMemoInputSheet(
    onDismiss: () -> Unit,
    viewModel: MemoInputViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val anchorTracker = remember { TagAnchorTracker() }
    val editorScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = remember { SnackbarHostState() }
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()

    val isLocalAccount = currentAccount is Account.Local
    val defaultVisibility = userStateViewModel.currentUser?.defaultVisibility ?: MemoVisibility.PRIVATE
    var currentVisibility by remember { mutableStateOf(defaultVisibility) }
    var text by remember { mutableStateOf(TextFieldValue("")) }
    var locationState by remember { mutableStateOf(MemoLocationChange(null)) }
    var initialized by remember { mutableStateOf(false) }
    var pendingInitialScrollToEnd by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var draftSavedOnDismiss by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showReferencePicker by remember { mutableStateOf(false) }
    var atTriggerIndex by remember { mutableStateOf<Int?>(null) }
    var visibilityMenuExpanded by remember { mutableStateOf(false) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }

    val validMimeTypePrefixes = remember { setOf("text/") }
    val darkTheme = isSystemInDarkTheme()
    val referenceHighlightColor = if (darkTheme) memoReferenceLinkDark else memoReferenceLinkLight
    val tagHighlightColor = if (darkTheme) memoTagTextDark else memoTagTextLight
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val editorMarkdownStyle = remember(onSurfaceColor) {
        EditorMarkdownStyle(
            syntaxColor = onSurfaceColor.copy(alpha = 0.28f),
            listMarkerColor = onSurfaceColor.copy(alpha = 0.78f),
        )
    }
    val deletedMemoLabel = stringResource(R.string.memo_deleted)
    val referenceFallbackLabel = stringResource(R.string.reference_label)
    val relationsIndex = memosViewModel.relationsIndex
    val referenceVisualTransformation = remember(
        relationsIndex,
        referenceHighlightColor,
        tagHighlightColor,
        editorMarkdownStyle,
        deletedMemoLabel,
        referenceFallbackLabel,
    ) {
        MemoReferenceVisualTransformation(
            resolveLabel = { refId ->
                buildEditorReferenceLabel(
                    targetContent = relationsIndex.findMemo(refId)?.content,
                    deletedLabel = deletedMemoLabel,
                    emptyLabel = referenceFallbackLabel,
                )
            },
            highlightColor = referenceHighlightColor,
            tagHighlightColor = tagHighlightColor,
            markdownStyle = editorMarkdownStyle,
        )
    }
    val currentListState = remember(text) { inspectCurrentListLine(text) }
    val activeTagQuery = remember(text) { detectActiveTagInput(text) }
    val suggestedTags = remember(memosViewModel.tags.toList(), activeTagQuery) {
        if (activeTagQuery == null) emptyList()
        else filterTagSuggestions(memosViewModel.tags.toList(), activeTagQuery.query)
    }
    val transformedTagAnchorOffset = remember(text.text, activeTagQuery?.hashIndex, referenceVisualTransformation) {
        activeTagQuery?.let { query ->
            resolveTransformedOffset(text.text, query.hashIndex, referenceVisualTransformation)
        } ?: 0
    }

    fun uploadImages(uris: List<Uri>) = coroutineScope.launch {
        uris.take(QuickMaxSelectableImages).forEach { uri ->
            viewModel.upload(uri, null).suspendOnErrorMessage { message ->
                snackbarState.showSnackbar(message)
            }
        }
        delay(200)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    val pickImages = rememberLauncherForActivityResult(
        PickMultipleVisualMedia(QuickMaxSelectableImages)
    ) { uris ->
        if (uris.isNotEmpty()) uploadImages(uris)
    }

    val takePhoto = rememberLauncherForActivityResult(TakePicture()) { success ->
        if (success) {
            photoImageUri?.let { uploadImages(listOf(it)) }
        }
    }

    val pickAttachment = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let {
            coroutineScope.launch {
                viewModel.upload(it, null).suspendOnErrorMessage { message ->
                    snackbarState.showSnackbar(message)
                }
                delay(200)
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
    }

    fun submit() = coroutineScope.launch {
        val tags = extractCustomTags(text.text)
        viewModel.createMemo(text.text, currentVisibility, tags.toList(), locationState.value).suspendOnSuccess {
            submitted = true
            text = TextFieldValue("")
            locationState = MemoLocationChange(null)
            viewModel.updateDraft("", null)
            viewModel.resetComposer()
            memosViewModel.refreshLocalSnapshot()
            memosViewModel.loadTags()
            onDismiss()
        }.suspendOnErrorMessage { message ->
            snackbarState.showSnackbar(message)
        }
    }

    fun saveDraftIfNeeded() {
        if (!submitted && initialized && !draftSavedOnDismiss) {
            draftSavedOnDismiss = true
            viewModel.updateDraft(text.text, locationState.value)
        }
    }

    fun handleDismiss() {
        saveDraftIfNeeded()
        viewModel.resetComposer()
        onDismiss()
    }

    LaunchedEffect(Unit) {
        viewModel.resetComposer()
        memosViewModel.loadTags()
        viewModel.awaitPendingDraft()
        val draftText = viewModel.draft.first().orEmpty()
        val draftLoc = viewModel.draftLocation.first()
        if (draftText.isNotEmpty()) {
            text = TextFieldValue(draftText, TextRange(draftText.length))
            pendingInitialScrollToEnd = true
        }
        if (draftLoc != null) {
            locationState = MemoLocationChange(draftLoc)
        }
        initialized = true
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    ScrollToBottomOnInitEffect(
        scrollState = editorScrollState,
        enabled = pendingInitialScrollToEnd,
        onFinished = { pendingInitialScrollToEnd = false },
    )

    DisposableEffect(Unit) {
        onDispose {
            saveDraftIfNeeded()
            viewModel.resetComposer()
        }
    }

    val showTagSuggestions = activeTagQuery != null && suggestedTags.isNotEmpty()

    Dialog(
        onDismissRequest = { handleDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                window.setBackgroundDrawableResource(android.R.color.transparent)
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                window.setDimAmount(0f)
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.attributes.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                @Suppress("DEPRECATION")
                val softInputMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                } else {
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                }
                window.setSoftInputMode(softInputMode)
                val controller = WindowInsetsControllerCompat(window, dialogView)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (darkTheme) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleDismiss() },
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .imePadding()
                    .onGloballyPositioned { coords ->
                        anchorTracker.overlayOriginInWindow = coords.positionInWindow()
                    }
            ) {
                Surface(
                    shape = BottomSheetTopShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = if (darkTheme) 0.dp else 12.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTapGestures {
                                runCatching { focusRequester.requestFocus() }
                            }
                        },
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        BottomSheetDragHandle()
                        SnackbarHost(hostState = snackbarState)

                        MemoInputEditor(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            text = text,
                            onTextChange = { updated ->
                                if (
                                    pendingInitialScrollToEnd &&
                                    (updated.text != text.text || updated.selection != TextRange(updated.text.length))
                                ) {
                                    pendingInitialScrollToEnd = false
                                }
                                val normalized = normalizeReferenceEdit(text, updated)
                                if (isLocalAccount) {
                                    val triggerIndex = detectAtTrigger(text, normalized)
                                    if (triggerIndex != null) {
                                        text = normalized
                                        atTriggerIndex = triggerIndex
                                        showReferencePicker = true
                                        return@MemoInputEditor
                                    }
                                }
                                handleListBackspace(text, normalized)?.let { handled ->
                                    text = handled
                                    return@MemoInputEditor
                                }
                                if (isSingleEnterInsertion(text, normalized)) {
                                    val handled = handleEnterInText(text)
                                    if (handled != null) {
                                        text = handled
                                        return@MemoInputEditor
                                    }
                                }
                                text = normalized
                            },
                            focusRequester = focusRequester,
                            validMimeTypePrefixes = validMimeTypePrefixes,
                            onDroppedText = { dropped ->
                                val appended = text.text + dropped
                                text = TextFieldValue(appended, TextRange(appended.length))
                            },
                            uploadResources = viewModel.uploadResources.toList(),
                            inputViewModel = viewModel,
                            location = locationState.value,
                            onLocationClick = { showLocationDialog = true },
                            visualTransformation = referenceVisualTransformation,
                            compactMode = true,
                            anchorTracker = anchorTracker,
                            scrollState = editorScrollState,
                        )

                        MemoInputBottomBar(
                            currentAccount = currentAccount,
                            currentVisibility = currentVisibility,
                            showSpaceVisibility = false,
                            visibilityMenuExpanded = visibilityMenuExpanded,
                            onVisibilityExpandedChange = { visibilityMenuExpanded = it },
                            onVisibilitySelected = { currentVisibility = it },
                            onHashTagClick = {
                                text = insertHashTag(text)
                                runCatching { focusRequester.requestFocus() }
                            },
                            onToggleTodoItem = {
                                text = toggleTodoItemInText(text)
                                runCatching { focusRequester.requestFocus() }
                            },
                            onPickImage = {
                                pickImages.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                            },
                            onPickAttachment = { pickAttachment.launch(arrayOf("*/*")) },
                            onTakePhoto = {
                                try {
                                    val uri = MoeMemosFileProvider.getImageUri(context)
                                    photoImageUri = uri
                                    takePhoto.launch(uri)
                                } catch (e: ActivityNotFoundException) {
                                    coroutineScope.launch {
                                        snackbarState.showSnackbar(
                                            e.localizedMessage ?: context.getString(R.string.unable_to_take_picture)
                                        )
                                    }
                                }
                            },
                            showLocation = initialized && (currentAccount is Account.Local || currentAccount is Account.MemosV1),
                            onLocationClick = { showLocationDialog = true },
                            showMemoReference = initialized && isLocalAccount,
                            onMemoReferenceClick = {
                                atTriggerIndex = null
                                showReferencePicker = true
                            },
                            onFormat = { format ->
                                text = applyMarkdownFormatToText(text, format)
                                runCatching { focusRequester.requestFocus() }
                            },
                            currentListState = currentListState,
                            onToggleBulletList = {
                                text = applyMarkdownFormatToText(text, MarkdownFormat.BULLET)
                                runCatching { focusRequester.requestFocus() }
                            },
                            onToggleOrderedList = {
                                text = applyMarkdownFormatToText(text, MarkdownFormat.NUMBERED)
                                runCatching { focusRequester.requestFocus() }
                            },
                            onIndentList = {
                                text = indentListLine(text)
                                runCatching { focusRequester.requestFocus() }
                            },
                            onOutdentList = {
                                text = outdentListLine(text)
                                runCatching { focusRequester.requestFocus() }
                            },
                            dismissPopups = showTagSuggestions,
                            showInlineSend = true,
                            canSubmit = initialized && (text.text.isNotEmpty() || viewModel.uploadResources.isNotEmpty()),
                            onSubmit = { submit() },
                            applyNavigationBarsPadding = true,
                        )
                    }
                }

                if (showTagSuggestions) {
                    AnchoredTagSuggestionOverlay(
                        tags = suggestedTags,
                        transformedAnchorOffset = transformedTagAnchorOffset,
                        anchorTracker = anchorTracker,
                        onTagClick = { selectedTag ->
                            text = applyTagSuggestion(text, activeTagQuery, selectedTag)
                            runCatching { focusRequester.requestFocus() }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    if (showLocationDialog) {
        MemoLocationDialog(
            location = locationState.value,
            onConfirm = {
                locationState = MemoLocationChange(it)
                showLocationDialog = false
            },
            onDismiss = { showLocationDialog = false }
        )
    }

    if (showReferencePicker) {
        MemoReferencePickerSheet(
            memos = memosViewModel.memos.toList(),
            excludeMemoId = null,
            resolveMemoContent = { refId -> memosViewModel.findMemo(refId)?.content },
            onSelect = { selectedMemo ->
                text = insertMemoReference(text, selectedMemo.identifier, atTriggerIndex)
                showReferencePicker = false
                atTriggerIndex = null
                coroutineScope.launch {
                    delay(150)
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                }
            },
            onDismiss = {
                showReferencePicker = false
                atTriggerIndex = null
                coroutineScope.launch {
                    delay(150)
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                }
            },
        )
    }
}
