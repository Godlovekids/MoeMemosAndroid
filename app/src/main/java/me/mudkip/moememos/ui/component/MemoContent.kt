package me.mudkip.moememos.ui.component

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.mudkip.moememos.R
import me.mudkip.moememos.data.local.entity.ResourceEntity
import me.mudkip.moememos.data.model.MemoRepresentable
import me.mudkip.moememos.data.model.ResourceRepresentable
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ui.media.MediaViewerActivity
import me.mudkip.moememos.ui.page.common.LocalRootNavController
import me.mudkip.moememos.ui.page.common.RouteName
import me.mudkip.moememos.util.extractPreviewContent
import me.mudkip.moememos.util.toPlainSummary
import me.mudkip.moememos.viewmodel.LocalMemos
import me.mudkip.moememos.viewmodel.LocalUserState
import java.net.URLEncoder
import kotlin.math.ceil

internal const val PREVIEW_MAX_IMAGES = 6

internal data class MemoImageGridPlan(
    val visibleCount: Int,
    val overflowCount: Int,
    val columns: Int,
    val aspectRatio: Float,
)

internal fun computeMemoImageGridPlan(
    totalImages: Int,
    previewMode: Boolean,
    maxPreviewImages: Int = PREVIEW_MAX_IMAGES,
): MemoImageGridPlan {
    if (totalImages <= 0) {
        return MemoImageGridPlan(visibleCount = 0, overflowCount = 0, columns = 1, aspectRatio = 1f)
    }
    val visibleCount = if (previewMode) minOf(totalImages, maxPreviewImages.coerceAtLeast(1)) else totalImages
    val overflowCount = (totalImages - visibleCount).coerceAtLeast(0)
    return when (visibleCount) {
        1 -> MemoImageGridPlan(visibleCount = 1, overflowCount = overflowCount, columns = 1, aspectRatio = 16f / 10f)
        2 -> MemoImageGridPlan(visibleCount = 2, overflowCount = overflowCount, columns = 2, aspectRatio = 1.15f)
        4 -> MemoImageGridPlan(visibleCount = 4, overflowCount = overflowCount, columns = 2, aspectRatio = 1f)
        else -> MemoImageGridPlan(visibleCount = visibleCount, overflowCount = overflowCount, columns = 3, aspectRatio = 1f)
    }
}

@Composable
fun MemoContent(
    memo: MemoRepresentable,
    previewMode: Boolean = false,
    checkboxChange: (checked: Boolean, startOffset: Int, endOffset: Int) -> Unit = { _, _, _ -> },
    onViewMore: (() -> Unit)? = null,
    selectable: Boolean = false,
    onTagClick: ((String) -> Unit)? = null,
    onMemoClick: ((String) -> Unit)? = null,
) {
    val rootNavController = LocalRootNavController.current
    val (text, previewed) = remember(memo.content, previewMode) {
        if (previewMode) {
            extractPreviewContent(markdownText = memo.content)
        } else {
            Pair(memo.content, false)
        }
    }
    val handleTagClick = remember(rootNavController, onTagClick) {
        onTagClick ?: { tag ->
            rootNavController.navigate("${RouteName.TAG}/${URLEncoder.encode(tag, "UTF-8")}") {
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
    ) {
        if (text.isNotBlank()) {
            Markdown(
                text,
                imageBaseUrl = LocalUserState.current.host,
                checkboxChange = checkboxChange,
                selectable = selectable,
                compactHeadings = previewMode,
                onTagClick = handleTagClick,
                onMemoClick = onMemoClick,
            )
        }

        MemoResourceContent(
            memo = memo,
            hasTextAbove = text.isNotBlank(),
            previewMode = previewMode,
        )
        memo.location?.let {
            Spacer(modifier = Modifier.height(8.dp))
            MemoLocationRow(it)
        }

        if (previewed && onViewMore != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row {
                Text(
                    text = R.string.view_more.string,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onViewMore)
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
fun MemoResourceContent(
    memo: MemoRepresentable,
    hasTextAbove: Boolean = true,
    previewMode: Boolean = false,
) {
    val context = LocalContext.current
    val memosViewModel = LocalMemos.current
    val refPrefix = stringResource(R.string.reference_label)
    val deletedLabel = stringResource(R.string.memo_deleted)
    val captionText = remember(memo.content, memosViewModel.relationsIndex, refPrefix, deletedLabel) {
        toPlainSummary(
            text = memo.content,
            resolveContent = { id -> memosViewModel.findMemo(id)?.content },
            refPrefix = refPrefix,
            deletedLabel = deletedLabel,
            collapseWhitespace = false,
        )
    }
    val imageList = remember(memo.resources) {
        memo.resources.filter { it.mimeType?.startsWith("image/") == true }
    }
    val imageUrls = remember(imageList) {
        imageList.map { resource -> resource.localUri ?: resource.uri }
    }
    fun openImageViewer(index: Int) {
        context.startActivity(
            Intent(context, MediaViewerActivity::class.java).apply {
                putExtra(MediaViewerActivity.EXTRA_IMAGE_URLS, imageUrls.toTypedArray())
                putExtra(MediaViewerActivity.EXTRA_INITIAL_INDEX, index)
                putExtra(MediaViewerActivity.EXTRA_CAPTION, captionText)
            }
        )
    }

    val plan = remember(imageList.size, previewMode) {
        computeMemoImageGridPlan(totalImages = imageList.size, previewMode = previewMode)
    }

    if (plan.visibleCount > 0) {
        if (hasTextAbove) {
            Spacer(modifier = Modifier.height(8.dp))
        }
        val gridSpacing = 6.dp
        if (plan.columns == 1) {
            MemoImageTile(
                resource = imageList.first(),
                cornerRadius = 12.dp,
                overflowCount = plan.overflowCount,
                onClick = { openImageViewer(0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .aspectRatio(plan.aspectRatio),
            )
        } else {
            val rows = ceil(plan.visibleCount.toFloat() / plan.columns).toInt()
            Column(verticalArrangement = Arrangement.spacedBy(gridSpacing)) {
                for (rowIndex in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    ) {
                        for (colIndex in 0 until plan.columns) {
                            val index = rowIndex * plan.columns + colIndex
                            if (index < plan.visibleCount) {
                                val isLastVisible = index == plan.visibleCount - 1
                                MemoImageTile(
                                    resource = imageList[index],
                                    cornerRadius = 10.dp,
                                    overflowCount = if (isLastVisible) plan.overflowCount else 0,
                                    onClick = { openImageViewer(index) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(plan.aspectRatio),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    val otherResources = remember(memo.resources) {
        memo.resources.filterNot { it.mimeType?.startsWith("image/") == true }
    }
    if (otherResources.isNotEmpty()) {
        if (hasTextAbove || plan.visibleCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
        }
        otherResources.forEach { resource ->
            Attachment(resource)
        }
    }
}

@Composable
private fun MemoImageTile(
    resource: ResourceRepresentable,
    cornerRadius: Dp,
    overflowCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileShape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(tileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, tileShape)
    ) {
        MemoImage(
            url = resource.localUri ?: resource.uri,
            modifier = Modifier.fillMaxSize(),
            resourceIdentifier = (resource as? ResourceEntity)?.identifier,
            onClick = onClick,
        )
        if (overflowCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$overflowCount",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            blurRadius = 8f,
                        ),
                    ),
                    color = Color.White,
                )
            }
        }
    }
}
