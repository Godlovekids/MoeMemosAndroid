package me.mudkip.moememos.ui.page.memoinput

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.sandwich.suspendOnSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.mudkip.moememos.MoeMemosFileProvider
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.model.MemoLocation
import me.mudkip.moememos.data.model.MemoLocationChange
import me.mudkip.moememos.data.model.MemoVisibility
import me.mudkip.moememos.data.model.ShareContent
import me.mudkip.moememos.ext.popBackStackIfLifecycleIsResumed
import me.mudkip.moememos.ext.suspendOnErrorMessage
import me.mudkip.moememos.ui.page.common.LocalRootNavController
import me.mudkip.moememos.ui.theme.memoReferenceLinkDark
import me.mudkip.moememos.ui.theme.memoReferenceLinkLight
import me.mudkip.moememos.ui.theme.memoTagTextDark
import me.mudkip.moememos.ui.theme.memoTagTextLight
import me.mudkip.moememos.util.buildEditorReferenceLabel
import me.mudkip.moememos.util.extractCustomTags
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState
import me.mudkip.moememos.viewmodel.MemoInputViewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val MaxSelectableImages = 100
private val EditHeaderDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@Composable
fun MemoInputPage(
    viewModel: MemoInputViewModel = hiltViewModel(),
    memoIdentifier: String? = null,
    shareContent: ShareContent? = null
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val anchorTracker = remember { TagAnchorTracker() }
    val editorScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = remember { SnackbarHostState() }
    val navController = LocalRootNavController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()
    val memo = remember { memosViewModel.memos.toList().find { it.identifier == memoIdentifier } }
    // What the editor was loaded from: `memo`, replaced by the database row once it is read (the list
    // copy above is not refreshed while a push or sync runs, so it can be older).
    var baseline by remember { mutableStateOf(memo) }
    val autosaveEnabled by viewModel.autosaveEnabled.collectAsStateWithLifecycle(initialValue = false)
    var autosaveIdentifier by rememberSaveable { mutableStateOf(memoIdentifier ?: memo?.identifier) }
    var editorRestored by rememberSaveable { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    var pendingInitialScrollToEnd by remember { mutableStateOf(false) }
    var autosaveDirty by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    var initialContent by remember { mutableStateOf(memo?.content ?: "") }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(memo?.content ?: "", TextRange(memo?.content?.length ?: 0)))
    }
    var locationState by rememberSaveable(stateSaver = Saver<MemoLocationChange, String>(
        save = { Json.encodeToString(it.value) },
        restore = { MemoLocationChange(Json.decodeFromString<MemoLocation?>(it)) }
    )) { mutableStateOf(MemoLocationChange(memo?.location)) }
    var showLocationDialog by rememberSaveable { mutableStateOf(false) }
    var showReferencePicker by remember { mutableStateOf(false) }
    var atTriggerIndex by remember { mutableStateOf<Int?>(null) }
    var visibilityMenuExpanded by remember { mutableStateOf(false) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }
    var showExitConfirmation by remember { mutableStateOf(false) }

    val isLocalAccount = currentAccount is Account.Local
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

    val defaultVisibility = userStateViewModel.currentUser?.defaultVisibility ?: MemoVisibility.PRIVATE
    var currentVisibility by rememberSaveable { mutableStateOf(memo?.visibility ?: defaultVisibility) }

    val validMimeTypePrefixes = remember {
        setOf("text/")
    }

    // An existing memo nothing was changed in. Autosave must not write it back on Send/Back: if the
    // text is older than the database (see `baseline`), writing it would revert newer changes.
    fun isUntouchedExistingMemo(): Boolean {
        val base = baseline ?: return false
        return !autosaveDirty &&
            text.text == base.content &&
            currentVisibility == base.visibility &&
            locationState.value == base.location &&
            viewModel.uploadResources.size == base.resources.size
    }

    fun submit() = coroutineScope.launch {
        val tags = extractCustomTags(text.text)

        if (autosaveEnabled && isUntouchedExistingMemo()) {
            exiting = true
            navController.popBackStack()
            return@launch
        }

        if (autosaveEnabled) {
            viewModel.flushAutosave(text.text, currentVisibility, tags.toList(), clearDraftOnCreate = shareContent == null, location = locationState.value).suspendOnSuccess {
                exiting = true
                memosViewModel.refreshLocalSnapshot()
                memosViewModel.loadTags()
                navController.popBackStack()
            }.suspendOnErrorMessage { message ->
                snackbarState.showSnackbar(message)
            }
            return@launch
        }

        baseline?.let {
            viewModel.editMemo(it.identifier, text.text, currentVisibility, tags.toList(), locationState.value).suspendOnSuccess {
                memosViewModel.refreshLocalSnapshot()
                memosViewModel.loadTags()
                navController.popBackStack()
            }.suspendOnErrorMessage { message ->
                snackbarState.showSnackbar(message)
            }
            return@launch
        }

        viewModel.createMemo(text.text, currentVisibility, tags.toList(), locationState.value).suspendOnSuccess {
            exiting = true
            text = TextFieldValue("")
            locationState = MemoLocationChange(null)
            viewModel.updateDraft("")
            memosViewModel.refreshLocalSnapshot()
            memosViewModel.loadTags()
            navController.popBackStack()
        }.suspendOnErrorMessage { message ->
            snackbarState.showSnackbar(message)
        }
    }

    fun handleExit() {
        if (autosaveEnabled) {
            coroutineScope.launch {
                // Only a row this editor created may be discarded. `memo` is also null when editing a
                // memo the list has not loaded (e.g. after process death); that memo must not be deleted.
                val autosaveRow = viewModel.autosaveIdentifier
                val ownsAutosaveRow = autosaveRow == null || autosaveRow != memoIdentifier
                if (ownsAutosaveRow && text.text.isEmpty() && viewModel.uploadResources.isEmpty()) {
                    viewModel.discardEmptyAutosave()
                } else if (!isUntouchedExistingMemo()) {
                    viewModel.flushAutosave(
                        text.text,
                        currentVisibility,
                        extractCustomTags(text.text).toList(),
                        clearDraftOnCreate = shareContent == null,
                        location = locationState.value
                    )
                }
                exiting = true
                memosViewModel.refreshLocalSnapshot()
                navController.popBackStackIfLifecycleIsResumed(lifecycleOwner)
            }
            return
        }
        if (text.text != initialContent || locationState.value != baseline?.location || currentVisibility != (baseline?.visibility ?: defaultVisibility) || viewModel.uploadResources.size != (baseline?.resources?.size ?: 0)) {
            showExitConfirmation = true
        } else {
            navController.popBackStackIfLifecycleIsResumed(lifecycleOwner)
        }
    }

    fun uploadImages(uris: List<Uri>) = coroutineScope.launch {
        uris.take(MaxSelectableImages).forEach { uri ->
            viewModel.upload(uri, autosaveIdentifier ?: memo?.identifier).suspendOnErrorMessage { message ->
                snackbarState.showSnackbar(message)
            }
        }
        delay(300)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    fun uploadImage(uri: Uri) {
        uploadImages(listOf(uri))
    }

    val pickImages = rememberLauncherForActivityResult(
        PickMultipleVisualMedia(MaxSelectableImages)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uploadImages(uris)
        }
    }

    val takePhoto = rememberLauncherForActivityResult(TakePicture()) { success ->
        if (success) {
            photoImageUri?.let { uploadImage(it) }
        }
    }

    val pickAttachment = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        uri?.let {
            coroutineScope.launch {
                viewModel.upload(it, autosaveIdentifier ?: memo?.identifier).suspendOnErrorMessage { message ->
                    snackbarState.showSnackbar(message)
                }
                delay(200)
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
    }

    BackHandler {
        handleExit()
    }

    val timestampHeader = remember(baseline?.date, memoIdentifier) {
        if (memoIdentifier != null) {
            baseline?.date?.let { EditHeaderDateFormatter.format(it.atZone(ZoneId.systemDefault())) }
        } else {
            null
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            MemoInputTopBar(
                isEditMode = memoIdentifier != null,
                canSubmit = initialized && (text.text.isNotEmpty() || viewModel.uploadResources.isNotEmpty()),
                onClose = { handleExit() },
                onSubmit = { submit() }
            )
        },
        bottomBar = {
            MemoInputBottomBar(
                currentAccount = currentAccount,
                currentVisibility = currentVisibility,
                showSpaceVisibility = memo?.visibility == MemoVisibility.SPACE,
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
                onPickAttachment = {
                    pickAttachment.launch(arrayOf("*/*"))
                },
                onTakePhoto = {
                    try {
                        val uri = MoeMemosFileProvider.getImageUri(navController.context)
                        photoImageUri = uri
                        takePhoto.launch(uri)
                    } catch (e: ActivityNotFoundException) {
                        coroutineScope.launch {
                            snackbarState.showSnackbar(e.localizedMessage ?: navController.context.getString(R.string.unable_to_take_picture))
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
                dismissPopups = activeTagQuery != null && suggestedTags.isNotEmpty(),
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarState)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coords ->
                    anchorTracker.overlayOriginInWindow = coords.positionInWindow()
                },
        ) {
            MemoInputEditor(
                modifier = Modifier.fillMaxSize(),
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
                onDroppedText = { droppedText ->
                    val appended = text.text + droppedText
                    text = TextFieldValue(appended, TextRange(appended.length))
                },
                uploadResources = viewModel.uploadResources.toList(),
                inputViewModel = viewModel,
                location = locationState.value,
                onLocationClick = { showLocationDialog = true },
                visualTransformation = referenceVisualTransformation,
                timestampHeader = timestampHeader,
                anchorTracker = anchorTracker,
                scrollState = editorScrollState,
            )

            if (activeTagQuery != null && suggestedTags.isNotEmpty()) {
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

    if (showReferencePicker) {
        MemoReferencePickerSheet(
            memos = memosViewModel.memos.toList(),
            excludeMemoId = autosaveIdentifier ?: memoIdentifier ?: baseline?.identifier,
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

    if (showExitConfirmation) {
        SaveChangesDialog(
            onSave = {
                showExitConfirmation = false
                submit()
            },
            onDiscard = {
                showExitConfirmation = false
                exiting = true
                text = TextFieldValue("")
                locationState = MemoLocationChange(null)
                if (memoIdentifier == null && shareContent == null) viewModel.updateDraft("")
                navController.popBackStackIfLifecycleIsResumed(lifecycleOwner)
            },
            onDismiss = {
                showExitConfirmation = false
            }
        )
    }

    LaunchedEffect(Unit) {
        memosViewModel.loadTags()
        viewModel.autosaveIdentifier = autosaveIdentifier
        viewModel.uploadResources.clear()
        val initialRow = memo ?: (memoIdentifier ?: autosaveIdentifier)?.let { viewModel.loadMemo(it) }
        when {
            initialRow != null -> {
                viewModel.uploadResources.addAll(initialRow.resources)
                initialContent = initialRow.content
                // Adopt the database row if the list copy was stale and nothing was edited yet
                val fresh = viewModel.loadMemo(initialRow.identifier) ?: initialRow
                if (!editorRestored && (memo == null || isUntouchedExistingMemo())) {
                    baseline = fresh
                    initialContent = fresh.content
                    currentVisibility = fresh.visibility
                    locationState = MemoLocationChange(fresh.location)
                    viewModel.uploadResources.clear()
                    viewModel.uploadResources.addAll(fresh.resources)
                    text = TextFieldValue(fresh.content, TextRange(fresh.content.length))
                }
                baseline = fresh
            }

            shareContent != null && !editorRestored -> {
                text = TextFieldValue(shareContent.text, TextRange(shareContent.text.length))
                for (item in shareContent.images) {
                    uploadImage(item)
                }
            }

            else -> {
                // After process death with an autosaved row, the restored text is newer than the draft
                if (autosaveIdentifier == null && !editorRestored) {
                    viewModel.awaitPendingDraft()
                    if (locationState.value == null) locationState = MemoLocationChange(viewModel.draftLocation.first())
                    viewModel.draft.first()?.let {
                        text = TextFieldValue(it, TextRange(it.length))
                    }
                }
            }
        }
        editorRestored = true
        initialized = true
        if (text.text.isNotEmpty() && text.selection == TextRange(text.text.length)) {
            pendingInitialScrollToEnd = true
        }
        delay(300)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    ScrollToBottomOnInitEffect(
        scrollState = editorScrollState,
        enabled = pendingInitialScrollToEnd,
        windowMillis = 1200L,
        onFinished = { pendingInitialScrollToEnd = false },
    )

    // Restarts per change; a restart cancels a previous run still waiting for the autosave mutex,
    // so at most one write runs and one (the newest) waits.
    LaunchedEffect(initialized, autosaveEnabled, text.text, currentVisibility, locationState.value, viewModel.uploadResources.size) {
        if (!initialized || !autosaveEnabled) {
            return@LaunchedEffect
        }
        autosaveIdentifier = autosaveIdentifier ?: viewModel.autosaveIdentifier
        if (autosaveIdentifier == null && text.text.isEmpty() && viewModel.uploadResources.isEmpty()) {
            return@LaunchedEffect
        }
        if (isUntouchedExistingMemo()) {
            return@LaunchedEffect
        }
        autosaveDirty = true
        viewModel.autosave(
            text.text,
            currentVisibility,
            extractCustomTags(text.text).toList(),
            clearDraftOnCreate = shareContent == null,
            location = locationState.value
        ).suspendOnSuccess {
            autosaveIdentifier = data.identifier
        }
    }

    // Leaving the app: rewrite the latest text and push it now. The deferred push only lives as long
    // as the process, and the app lock tears this page down on return without calling handleExit.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && autosaveEnabled && autosaveDirty && !exiting) {
                viewModel.flushAutosaveInBackground(
                    text.text,
                    currentVisibility,
                    extractCustomTags(text.text).toList(),
                    clearDraftOnCreate = shareContent == null,
                    location = locationState.value
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (autosaveEnabled) {
                // Already flushed by submit/handleExit; a system-initiated dispose leaves needsSync
                // set, so the deferred push or the next sync uploads the row.
                return@onDispose
            }
            if (memoIdentifier == null && baseline == null && shareContent == null && initialized && !exiting) {
                viewModel.updateDraft(text.text, locationState.value)
            }
        }
    }
}
