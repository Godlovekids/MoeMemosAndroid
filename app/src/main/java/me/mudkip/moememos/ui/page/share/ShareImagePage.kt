package me.mudkip.moememos.ui.page.share

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.Account
import me.mudkip.moememos.data.model.CalendarVariant
import me.mudkip.moememos.data.model.GlassVariant
import me.mudkip.moememos.data.model.PeachVariant
import me.mudkip.moememos.data.model.ShareCardConfig
import me.mudkip.moememos.data.model.ShareCardFontSize
import me.mudkip.moememos.data.model.ShareCardTemplate
import me.mudkip.moememos.data.model.ShareImageDisplayMode
import me.mudkip.moememos.data.model.displayName
import me.mudkip.moememos.ext.popBackStackIfLifecycleIsResumed
import me.mudkip.moememos.ext.settingsDataStore
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ui.component.ActionIconButton
import me.mudkip.moememos.ui.component.BottomSheetDragHandle
import me.mudkip.moememos.ui.component.BottomSheetTopShape
import me.mudkip.moememos.ui.page.account.EditLocalUsernameDialog
import me.mudkip.moememos.util.formatShareCardDate
import me.mudkip.moememos.util.launchImageShareChooser
import me.mudkip.moememos.util.launchPlainTextShareChooser
import me.mudkip.moememos.util.parseShareCardContent
import me.mudkip.moememos.util.saveShareBitmapToGallery
import me.mudkip.moememos.util.toPlainSummary
import me.mudkip.moememos.util.writeShareBitmapToCache
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState
import timber.log.Timber

private enum class ExportAction {
    SAVE,
    SHARE,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalCoilApi::class)
@Composable
fun ShareImagePage(
    navController: NavHostController,
    memoIdentifier: String,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val currentAccount by userStateViewModel.currentAccount.collectAsStateWithLifecycle()

    val memosSnapshot = memosViewModel.memos.toList()
    val resourcesKey = remember(memosSnapshot) { memosSnapshot.map { it.resources } }
    val relationsIndex = memosViewModel.relationsIndex
    val memo = remember(memosSnapshot, resourcesKey, relationsIndex, memoIdentifier) {
        memosSnapshot.firstOrNull { it.identifier == memoIdentifier }
            ?: relationsIndex.findMemo(memoIdentifier)
    }

    var config by remember { mutableStateOf(ShareCardConfig()) }
    LaunchedEffect(currentAccount?.accountKey()) {
        val settings = context.settingsDataStore.data.first()
        val stored = settings.usersList
            .firstOrNull { it.accountKey == settings.currentUser }
            ?.settings
            ?.shareCardConfig
        if (stored != null) {
            config = stored
        }
    }

    fun updateConfig(transform: (ShareCardConfig) -> ShareCardConfig) {
        val next = transform(config)
        if (next == config) return
        config = next
        scope.launch(Dispatchers.IO) {
            context.settingsDataStore.updateData { existing ->
                val index = existing.usersList.indexOfFirst { it.accountKey == existing.currentUser }
                if (index == -1) return@updateData existing
                val users = existing.usersList.toMutableList()
                val user = users[index]
                users[index] = user.copy(
                    settings = user.settings.copy(shareCardConfig = next)
                )
                existing.copy(usersList = users)
            }
        }
    }

    var pickerOpen by remember { mutableStateOf(false) }
    var optionsSheetOpen by remember { mutableStateOf(false) }
    var editUsernameDialogOpen by remember { mutableStateOf(false) }
    var activeExport by remember { mutableStateOf<ExportAction?>(null) }
    val loadingImages = remember { mutableStateMapOf<String, Boolean>() }

    BackHandler(enabled = pickerOpen) {
        pickerOpen = false
    }

    val graphicsLayer = rememberGraphicsLayer()
    val imageLoader = remember(context, userStateViewModel.okHttpClient) {
        ImageLoader.Builder(context)
            .components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { userStateViewModel.okHttpClient }
                    )
                )
            }
            .build()
    }

    fun runExport(action: ExportAction) {
        if (activeExport != null) return
        if (loadingImages.values.any { it }) {
            Toast.makeText(context, R.string.share_image_waiting_images.string, Toast.LENGTH_SHORT).show()
            return
        }
        activeExport = action
        scope.launch {
            try {
                // Ensure the latest composed card frame is recorded before extracting the bitmap.
                withFrameNanos { }
                val imageBitmap = graphicsLayer.toImageBitmap()
                val androidBitmap = imageBitmap.asAndroidBitmap()
                if (androidBitmap.width <= 0 || androidBitmap.height <= 0) {
                    throw IllegalStateException("Empty share card bitmap")
                }
                when (action) {
                    ExportAction.SAVE -> {
                        saveShareBitmapToGallery(context, androidBitmap)
                            .onSuccess {
                                Toast.makeText(context, R.string.share_image_saved.string, Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { error ->
                                Timber.w(error, "Failed to save share image")
                                Toast.makeText(context, R.string.share_image_save_failed.string, Toast.LENGTH_SHORT).show()
                            }
                    }
                    ExportAction.SHARE -> {
                        writeShareBitmapToCache(context, androidBitmap)
                            .onSuccess { uri ->
                                launchImageShareChooser(context, uri)
                            }
                            .onFailure { error ->
                                Timber.w(error, "Failed to share image")
                                Toast.makeText(context, R.string.share_image_share_failed.string, Toast.LENGTH_SHORT).show()
                            }
                    }
                }
            } catch (error: Throwable) {
                Timber.w(error, "Share card export failed")
                val msg = if (action == ExportAction.SAVE) {
                    R.string.share_image_save_failed.string
                } else {
                    R.string.share_image_share_failed.string
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } finally {
                activeExport = null
            }
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runExport(ExportAction.SAVE)
        } else {
            Toast.makeText(context, R.string.share_image_storage_permission_denied.string, Toast.LENGTH_SHORT).show()
        }
    }

    fun requestSaveImage() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                return
            }
        }
        runExport(ExportAction.SAVE)
    }

    val isLocalAccount = currentAccount is Account.Local
    val localRawName = (currentAccount as? Account.Local)?.info?.name.orEmpty()
    val localFallbackName = stringResource(R.string.local_account)
    val authorName = when (val account = currentAccount) {
        is Account.Local -> account.info.displayName(localFallbackName)
        else -> userStateViewModel.currentUser?.name?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.moe_memos)
    }

    val refPrefix = stringResource(R.string.reference_label)
    val deletedLabel = stringResource(R.string.memo_deleted)
    val shareablePlainText = remember(memo?.content, relationsIndex, refPrefix, deletedLabel) {
        memo?.let {
            toPlainSummary(
                text = it.content,
                resolveContent = { id -> memosViewModel.findMemo(id)?.content },
                refPrefix = refPrefix,
                deletedLabel = deletedLabel,
                collapseWhitespace = false,
            )
        }.orEmpty()
    }

    val cardData = remember(
        memo?.identifier,
        memo?.date,
        memo?.resources,
        shareablePlainText,
        config.showTags,
        authorName,
        memosViewModel.memos.size,
        memosViewModel.statistics.totalActiveDays,
    ) {
        memo?.let { entity ->
            val parsed = parseShareCardContent(
                resolvedContent = shareablePlainText,
                showTags = config.showTags,
            )
            val dateInfo = formatShareCardDate(entity.date)
            val imageUrls = entity.resources
                .filter { it.mimeType?.startsWith("image/") == true }
                .map { it.localUri ?: it.uri }
            ShareCardData(
                parsedContent = parsed,
                dateInfo = dateInfo,
                authorName = authorName,
                memoCount = memosViewModel.memos.size,
                activeDays = memosViewModel.statistics.totalActiveDays,
                imageUrls = imageUrls,
            )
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
                        text = stringResource(R.string.share_image_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    ActionIconButton(
                        label = stringResource(R.string.back),
                        onClick = { navController.popBackStackIfLifecycleIsResumed(lifecycleOwner) },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    if (cardData != null) {
                        ActionIconButton(
                            label = stringResource(R.string.share_image_options),
                            onClick = { optionsSheetOpen = true },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = null,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (cardData != null) {
                ShareImageBottomPanel(
                    config = config,
                    pickerOpen = pickerOpen,
                    activeExport = activeExport,
                    dayText = cardData.dateInfo.day,
                    monthDayText = "${cardData.dateInfo.month}/${cardData.dateInfo.day}",
                    onOpenPicker = { pickerOpen = true },
                    onClosePicker = { pickerOpen = false },
                    onSelectTemplate = { tpl -> updateConfig { it.copy(template = tpl) } },
                    onSelectPeachVariant = { v -> updateConfig { it.copy(peachVariant = v) } },
                    onSelectCalendarVariant = { v -> updateConfig { it.copy(calendarVariant = v) } },
                    onSelectGlassVariant = { v -> updateConfig { it.copy(glassVariant = v) } },
                    onSaveImage = ::requestSaveImage,
                    onShareImage = { runExport(ExportAction.SHARE) },
                    onSharePlainText = { launchPlainTextShareChooser(context, shareablePlainText) },
                )
            }
        },
    ) { innerPadding ->
        if (cardData == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.memo_not_found),
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            return@Scaffold
        }

        val outerCorner = if (config.template.usesSharpOuterCorners()) 2.dp else 18.dp
        val previewShape = RoundedCornerShape(outerCorner)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val minStageHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .defaultMinSize(minHeight = minStageHeight)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = previewShape,
                            ambientColor = Color.Black.copy(alpha = 0.16f),
                            spotColor = Color.Black.copy(alpha = 0.16f),
                        )
                        .clip(previewShape),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(graphicsLayer)
                            },
                    ) {
                        ShareCardRenderer(
                            data = cardData,
                            config = config,
                            imageLoader = imageLoader,
                            onImageLoadingChange = { url, isLoading ->
                                if (isLoading) {
                                    loadingImages[url] = true
                                } else {
                                    loadingImages.remove(url)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (optionsSheetOpen && cardData != null) {
        ShareImageOptionsSheet(
            config = config,
            authorName = authorName,
            isLocalAccount = isLocalAccount,
            totalImageCount = cardData.imageUrls.size,
            onDismiss = { optionsSheetOpen = false },
            onUpdateConfig = ::updateConfig,
            onEditLocalUsername = {
                optionsSheetOpen = false
                editUsernameDialogOpen = true
            },
        )
    }

    if (editUsernameDialogOpen && isLocalAccount) {
        EditLocalUsernameDialog(
            initialName = localRawName,
            onConfirm = { newName ->
                editUsernameDialogOpen = false
                scope.launch {
                    userStateViewModel.updateLocalAccountName(newName)
                }
            },
            onDismiss = { editUsernameDialogOpen = false },
        )
    }
}

@Composable
private fun ShareImageBottomPanel(
    config: ShareCardConfig,
    pickerOpen: Boolean,
    activeExport: ExportAction?,
    dayText: String,
    monthDayText: String,
    onOpenPicker: () -> Unit,
    onClosePicker: () -> Unit,
    onSelectTemplate: (ShareCardTemplate) -> Unit,
    onSelectPeachVariant: (PeachVariant) -> Unit,
    onSelectCalendarVariant: (CalendarVariant) -> Unit,
    onSelectGlassVariant: (GlassVariant) -> Unit,
    onSaveImage: () -> Unit,
    onShareImage: () -> Unit,
    onSharePlainText: () -> Unit,
) {
    Surface(
        shape = BottomSheetTopShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            AnimatedContent(
                targetState = pickerOpen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "share-bottom-panel",
            ) { isPicker ->
                if (!isPicker) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShareCircleAction(
                            label = stringResource(R.string.share_action_change_template),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            enabled = activeExport == null,
                            onClick = onOpenPicker,
                            modifier = Modifier.weight(1f),
                        ) {
                            TemplateRingsIcon(
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        ShareCircleAction(
                            label = stringResource(R.string.share_action_save_image),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            enabled = activeExport == null,
                            loading = activeExport == ExportAction.SAVE,
                            onClick = onSaveImage,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        ShareCircleAction(
                            label = stringResource(R.string.share_action_share_image),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            labelColor = MaterialTheme.colorScheme.primary,
                            emphasizeLabel = true,
                            enabled = activeExport == null,
                            loading = activeExport == ExportAction.SHARE,
                            onClick = onShareImage,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        ShareCircleAction(
                            label = stringResource(R.string.share_action_plain_text),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            enabled = activeExport == null,
                            onClick = onSharePlainText,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Subject,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(Unit) {
                        val selectedIdx = ShareCardTemplate.entries.indexOf(config.template)
                        if (selectedIdx > 0) {
                            listState.scrollToItem((selectedIdx - 1).coerceAtLeast(0))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        TemplateVariantRow(
                            config = config,
                            onSelectPeachVariant = onSelectPeachVariant,
                            onSelectCalendarVariant = onSelectCalendarVariant,
                            onSelectGlassVariant = onSelectGlassVariant,
                        )

                        LazyRow(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(ShareCardTemplate.entries, key = { it.name }) { template ->
                                ShareTemplateThumbnailItem(
                                    template = template,
                                    config = config,
                                    selected = config.template == template,
                                    dayText = dayText,
                                    monthDayText = monthDayText,
                                    onClick = { onSelectTemplate(template) },
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClosePicker)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.confirm),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateVariantRow(
    config: ShareCardConfig,
    onSelectPeachVariant: (PeachVariant) -> Unit,
    onSelectCalendarVariant: (CalendarVariant) -> Unit,
    onSelectGlassVariant: (GlassVariant) -> Unit,
) {
    when (config.template) {
        ShareCardTemplate.PEACH -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeachVariant.entries.forEach { variant ->
                    val p = variant.palette()
                    val labelRes = when (variant) {
                        PeachVariant.APRICOT -> R.string.share_variant_peach_apricot
                        PeachVariant.SAGE -> R.string.share_variant_peach_sage
                        PeachVariant.MIST -> R.string.share_variant_peach_mist
                    }
                    VariantChip(
                        label = stringResource(labelRes),
                        swatchBrush = Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)),
                        selected = config.peachVariant == variant,
                        onClick = { onSelectPeachVariant(variant) },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        ShareCardTemplate.CALENDAR -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalendarVariant.entries.forEach { variant ->
                    val c = variant.palette()
                    val labelRes = when (variant) {
                        CalendarVariant.BUTTER -> R.string.share_variant_calendar_butter
                        CalendarVariant.FOREST -> R.string.share_variant_calendar_forest
                        CalendarVariant.PAPER -> R.string.share_variant_calendar_paper
                    }
                    VariantChip(
                        label = stringResource(labelRes),
                        swatchBrush = Brush.linearGradient(listOf(c.bg, c.bg)),
                        selected = config.calendarVariant == variant,
                        onClick = { onSelectCalendarVariant(variant) },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        ShareCardTemplate.GLASS -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassVariant.entries.forEach { variant ->
                    val g = variant.palette()
                    val labelRes = when (variant) {
                        GlassVariant.MINT -> R.string.share_variant_glass_mint
                        GlassVariant.SUNSET -> R.string.share_variant_glass_sunset
                        GlassVariant.DUSK -> R.string.share_variant_glass_dusk
                    }
                    VariantChip(
                        label = stringResource(labelRes),
                        swatchBrush = Brush.linearGradient(listOf(g.start, g.end)),
                        selected = config.glassVariant == variant,
                        onClick = { onSelectGlassVariant(variant) },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        else -> Unit
    }
}

@Composable
private fun VariantChip(
    label: String,
    swatchBrush: Brush,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = CircleShape
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .border(if (selected) 1.2.dp else 0.7.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(swatchBrush)
                .border(0.6.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = textColor,
        )
    }
}

@Composable
private fun ShareCircleAction(
    label: String,
    containerColor: Color,
    contentColor: Color,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    emphasizeLabel: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = contentColor,
                )
            } else {
                icon()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (emphasizeLabel) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TemplateRingsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.6.dp.toPx())
        val r = size.minDimension * 0.21f
        drawCircle(
            color = color,
            radius = r,
            center = Offset(size.width * 0.50f, size.height * 0.36f),
            style = stroke,
        )
        drawCircle(
            color = color.copy(alpha = 0.65f),
            radius = r,
            center = Offset(size.width * 0.37f, size.height * 0.60f),
            style = stroke,
        )
        drawCircle(
            color = color.copy(alpha = 0.42f),
            radius = r,
            center = Offset(size.width * 0.63f, size.height * 0.60f),
            style = stroke,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareImageOptionsSheet(
    config: ShareCardConfig,
    authorName: String,
    isLocalAccount: Boolean,
    totalImageCount: Int,
    onDismiss: () -> Unit,
    onUpdateConfig: ((ShareCardConfig) -> ShareCardConfig) -> Unit,
    onEditLocalUsername: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = BottomSheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            BottomSheetDragHandle()
            Text(
                text = stringResource(R.string.share_image_options),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )

            // Display switches
            OptionSectionLabel(stringResource(R.string.share_opt_section_display))

            ShareOptionSwitchRow(
                title = stringResource(R.string.share_opt_show_author),
                subtitle = authorName,
                checked = config.showAuthor,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showAuthor = v) } },
                extraAction = if (isLocalAccount) {
                    {
                        TextButton(
                            onClick = onEditLocalUsername,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.edit),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                } else {
                    null
                },
            )
            ShareOptionSwitchRow(
                title = stringResource(R.string.share_opt_show_date),
                checked = config.showDate,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showDate = v) } },
            )
            ShareOptionSwitchRow(
                title = stringResource(R.string.share_opt_show_tags),
                checked = config.showTags,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showTags = v) } },
            )
            ShareOptionSwitchRow(
                title = stringResource(R.string.share_opt_show_stats),
                subtitle = "MEMOS · DAYS",
                checked = config.showStats,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showStats = v) } },
            )
            ShareOptionSwitchRow(
                title = stringResource(R.string.share_opt_show_brand),
                subtitle = "MoeMemos",
                checked = config.showBrand,
                onCheckedChange = { v -> onUpdateConfig { it.copy(showBrand = v) } },
            )

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(14.dp))

            // Image display mode selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.share_opt_section_images),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (totalImageCount > 0) {
                    Text(
                        text = stringResource(R.string.share_opt_images_count, totalImageCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            SegmentedOptionRow(
                options = listOf(
                    ShareImageDisplayMode.ALL to stringResource(R.string.share_opt_images_all),
                    ShareImageDisplayMode.UP_TO_6 to stringResource(R.string.share_opt_images_6),
                    ShareImageDisplayMode.UP_TO_9 to stringResource(R.string.share_opt_images_9),
                    ShareImageDisplayMode.NONE to stringResource(R.string.share_opt_images_none),
                ),
                selected = config.imageDisplayMode,
                onSelect = { mode -> onUpdateConfig { it.copy(imageDisplayMode = mode) } },
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Spacer(Modifier.height(16.dp))

            // Font size selector
            OptionSectionLabel(stringResource(R.string.share_opt_section_font_size))
            Spacer(Modifier.height(6.dp))
            SegmentedOptionRow(
                options = listOf(
                    ShareCardFontSize.SMALL to stringResource(R.string.share_opt_font_small),
                    ShareCardFontSize.MEDIUM to stringResource(R.string.share_opt_font_medium),
                    ShareCardFontSize.LARGE to stringResource(R.string.share_opt_font_large),
                ),
                selected = config.fontSize,
                onSelect = { size -> onUpdateConfig { it.copy(fontSize = size) } },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun OptionSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
}

@Composable
private fun ShareOptionSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    extraAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (extraAction != null) {
            extraAction()
            Spacer(Modifier.width(4.dp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest
                        else Color.Transparent
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 0.7.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(9.dp),
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
