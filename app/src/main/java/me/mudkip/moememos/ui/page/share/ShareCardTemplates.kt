package me.mudkip.moememos.ui.page.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import me.mudkip.moememos.R
import me.mudkip.moememos.data.model.CalendarVariant
import me.mudkip.moememos.data.model.GlassVariant
import me.mudkip.moememos.data.model.PeachVariant
import me.mudkip.moememos.data.model.ShareCardConfig
import me.mudkip.moememos.data.model.ShareCardFontSize
import me.mudkip.moememos.data.model.ShareCardTemplate
import me.mudkip.moememos.data.model.ShareImageDisplayMode
import me.mudkip.moememos.util.ShareCardDateInfo
import me.mudkip.moememos.util.ShareCardParsedContent
import me.mudkip.moememos.util.buildShareCardAnnotatedBody
import me.mudkip.moememos.util.computeShareImageGridPlan
import kotlin.math.ceil

data class ShareCardData(
    val parsedContent: ShareCardParsedContent,
    val dateInfo: ShareCardDateInfo,
    val authorName: String,
    val memoCount: Int,
    val activeDays: Int,
    val imageUrls: List<String>,
)

internal data class PeachPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val ink: Color,
    val sub: Color,
    val line: Color,
)

internal fun PeachVariant.palette(): PeachPalette = when (this) {
    PeachVariant.APRICOT -> PeachPalette(
        bgTop = Color(0xFFF9DFDC),
        bgBottom = Color(0xFFF5DDC7),
        ink = Color(0xFF5A3829),
        sub = Color(0xFFC48A6C),
        line = Color(0xFFD49E82),
    )
    PeachVariant.SAGE -> PeachPalette(
        bgTop = Color(0xFFE2F1E8),
        bgBottom = Color(0xFFEEF4EA),
        ink = Color(0xFF253D30),
        sub = Color(0xFF6A937C),
        line = Color(0xFF9ABAA8),
    )
    PeachVariant.MIST -> PeachPalette(
        bgTop = Color(0xFFE2ECFA),
        bgBottom = Color(0xFFECEFF8),
        ink = Color(0xFF24344D),
        sub = Color(0xFF6F88B0),
        line = Color(0xFF9EB3D4),
    )
}

internal data class CalendarPalette(
    val bg: Color,
    val ink: Color,
    val sub: Color,
    val line: Color,
    val tagBg: Color,
)

internal fun CalendarVariant.palette(): CalendarPalette = when (this) {
    CalendarVariant.BUTTER -> CalendarPalette(
        bg = Color(0xFFEEDCA3),
        ink = Color(0xFF3B3014),
        sub = Color(0xFF7F682B),
        line = Color(0xFFC4AD64),
        tagBg = Color(0x1F826823),
    )
    CalendarVariant.FOREST -> CalendarPalette(
        bg = Color(0xFFD6E4D9),
        ink = Color(0xFF1E3326),
        sub = Color(0xFF4C6E58),
        line = Color(0xFF9BB6A3),
        tagBg = Color(0x1A2A543A),
    )
    CalendarVariant.PAPER -> CalendarPalette(
        bg = Color(0xFFF4F1EA),
        ink = Color(0xFF26231F),
        sub = Color(0xFF7A7268),
        line = Color(0xFFD2C9BC),
        tagBg = Color(0x14504637),
    )
}

internal data class GlassPalette(
    val start: Color,
    val mid: Color,
    val end: Color,
    val tagBg: Color,
    val tagText: Color,
)

internal fun GlassVariant.palette(): GlassPalette = when (this) {
    GlassVariant.MINT -> GlassPalette(
        start = Color(0xFFA9EBD0),
        mid = Color(0xFFDFF5F2),
        end = Color(0xFFB9D6FF),
        tagBg = Color(0xFFE6F8EF),
        tagText = Color(0xFF0E7A45),
    )
    GlassVariant.SUNSET -> GlassPalette(
        start = Color(0xFFFBD3CB),
        mid = Color(0xFFFBEBD2),
        end = Color(0xFFE3D4FA),
        tagBg = Color(0xFFFDF0EB),
        tagText = Color(0xFFB85A3A),
    )
    GlassVariant.DUSK -> GlassPalette(
        start = Color(0xFFC9D8FF),
        mid = Color(0xFFECE9FA),
        end = Color(0xFFF9D9EA),
        tagBg = Color(0xFFEEF3FE),
        tagText = Color(0xFF3F6ED0),
    )
}

fun ShareCardTemplate.usesSharpOuterCorners(): Boolean = when (this) {
    ShareCardTemplate.PEACH,
    ShareCardTemplate.RECEIPT,
    ShareCardTemplate.CALENDAR,
    ShareCardTemplate.FRAME,
    ShareCardTemplate.GRID -> true
    ShareCardTemplate.EMERALD,
    ShareCardTemplate.DARK,
    ShareCardTemplate.GLASS -> false
}

private fun ShareCardFontSize.bodyMetrics(scale: Float = 1f): Pair<TextUnit, TextUnit> {
    val base = when (this) {
        ShareCardFontSize.SMALL -> 13.8f
        ShareCardFontSize.MEDIUM -> 15.5f
        ShareCardFontSize.LARGE -> 17.5f
    } * scale
    return base.sp to (base * 1.76f).sp
}

@Composable
fun ShareCardRenderer(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (config.template) {
        ShareCardTemplate.PEACH -> PeachShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.EMERALD -> EmeraldShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.RECEIPT -> ReceiptShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.CALENDAR -> CalendarShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.FRAME -> FrameShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.DARK -> DarkAuroraShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.GRID -> GridJournalShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
        ShareCardTemplate.GLASS -> GlassShareCard(data, config, imageLoader, onImageLoadingChange, modifier)
    }
}

@Composable
private fun ShareCardBodyText(
    bodyText: String,
    fontSize: ShareCardFontSize,
    color: Color,
    accentColor: Color,
    codeBgColor: Color,
    mutedColor: Color,
    fontFamily: FontFamily = FontFamily.SansSerif,
    letterSpacing: TextUnit = 0.2.sp,
    scale: Float = 1f,
) {
    if (bodyText.isBlank()) return
    val (size, lineHeight) = fontSize.bodyMetrics(scale)
    val annotated = remember(bodyText, accentColor, codeBgColor, mutedColor) {
        buildShareCardAnnotatedBody(
            bodyText = bodyText,
            accentColor = accentColor,
            codeBgColor = codeBgColor,
            mutedColor = mutedColor,
        )
    }
    Text(
        text = annotated,
        style = TextStyle(
            color = color,
            fontSize = size,
            lineHeight = lineHeight,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            letterSpacing = letterSpacing,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ShareCardImageGrid(
    imageUrls: List<String>,
    mode: ShareImageDisplayMode,
    cornerRadius: Dp,
    borderColor: Color,
    borderWidth: Dp = 0.6.dp,
    placeholderColor: Color,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val plan = remember(imageUrls.size, mode) {
        computeShareImageGridPlan(totalImages = imageUrls.size, mode = mode)
    }
    val visibleUrls = remember(imageUrls, plan.visibleCount) {
        if (plan.visibleCount <= 0) emptyList() else imageUrls.take(plan.visibleCount)
    }

    DisposableEffect(visibleUrls) {
        onDispose {
            visibleUrls.forEach { url -> onImageLoadingChange(url, false) }
        }
    }

    if (visibleUrls.isEmpty()) return

    val gridSpacing = 6.dp
    if (plan.columns == 1) {
        val url = visibleUrls.first()
        var aspect by remember(url) { mutableFloatStateOf(16f / 10f) }
        ShareCardImageTile(
            url = url,
            cornerRadius = cornerRadius,
            borderColor = borderColor,
            borderWidth = borderWidth,
            placeholderColor = placeholderColor,
            overflowCount = plan.overflowCount,
            imageLoader = imageLoader,
            onLoadingChange = { loading -> onImageLoadingChange(url, loading) },
            onNaturalAspect = { ratio -> aspect = ratio.coerceIn(0.68f, 2.0f) },
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspect),
        )
    } else {
        val rows = ceil(visibleUrls.size.toFloat() / plan.columns).toInt()
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gridSpacing),
        ) {
            for (rowIndex in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                ) {
                    for (colIndex in 0 until plan.columns) {
                        val index = rowIndex * plan.columns + colIndex
                        if (index < visibleUrls.size) {
                            val url = visibleUrls[index]
                            val isLastVisible = index == visibleUrls.lastIndex
                            ShareCardImageTile(
                                url = url,
                                cornerRadius = cornerRadius,
                                borderColor = borderColor,
                                borderWidth = borderWidth,
                                placeholderColor = placeholderColor,
                                overflowCount = if (isLastVisible) plan.overflowCount else 0,
                                imageLoader = imageLoader,
                                onLoadingChange = { loading -> onImageLoadingChange(url, loading) },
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

@Composable
private fun ShareCardImageTile(
    url: String,
    cornerRadius: Dp,
    borderColor: Color,
    borderWidth: Dp,
    placeholderColor: Color,
    overflowCount: Int,
    imageLoader: ImageLoader,
    onLoadingChange: (Boolean) -> Unit,
    onNaturalAspect: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)
    val request = remember(context, url) {
        ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(placeholderColor)
            .border(borderWidth, borderColor, shape),
    ) {
        AsyncImage(
            model = request,
            imageLoader = imageLoader,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onLoading = { onLoadingChange(true) },
            onSuccess = { state ->
                onLoadingChange(false)
                val img = state.result.image
                if (img.width > 0 && img.height > 0) {
                    onNaturalAspect?.invoke(img.width.toFloat() / img.height.toFloat())
                }
            },
            onError = { onLoadingChange(false) },
            modifier = Modifier.fillMaxSize(),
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
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f,
                        ),
                    ),
                )
            }
        }
    }
}

// region 01. 暖杏星芒 (参考图同款)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeachShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = config.peachVariant.palette()
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)))
            .padding(start = 26.dp, end = 26.dp, top = 30.dp, bottom = 28.dp),
    ) {
        if (config.showDate) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FourPointStarBadge(color = p.line, size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(max = 52.dp)
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(p.line.copy(alpha = 0.72f))
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = data.dateInfo.year,
                        style = TextStyle(
                            color = p.sub,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = "${data.dateInfo.month}.${data.dateInfo.day}",
                        style = TextStyle(
                            color = p.sub,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(max = 52.dp)
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(p.line.copy(alpha = 0.72f))
                    )
                    Spacer(Modifier.width(6.dp))
                    FourPointStarBadge(color = p.line, size = 18.dp)
                }
            }
        }

        ShareCardBodyText(
            bodyText = data.parsedContent.bodyText,
            fontSize = config.fontSize,
            color = p.ink,
            accentColor = p.sub,
            codeBgColor = Color.White.copy(alpha = 0.45f),
            mutedColor = p.ink.copy(alpha = 0.7f),
            letterSpacing = 0.35.sp,
        )

        if (hasImages) {
            if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
            ShareCardImageGrid(
                imageUrls = data.imageUrls,
                mode = config.imageDisplayMode,
                cornerRadius = 8.dp,
                borderColor = p.line.copy(alpha = 0.35f),
                placeholderColor = Color.White.copy(alpha = 0.38f),
                imageLoader = imageLoader,
                onImageLoadingChange = onImageLoadingChange,
            )
        }

        if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                data.parsedContent.tags.forEach { tag ->
                    Text(
                        text = "#$tag",
                        style = TextStyle(
                            color = p.sub,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.44f))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
        }

        if (hasFooter) {
            Spacer(Modifier.height(30.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (config.showAuthor && data.authorName.isNotBlank()) {
                    Text(
                        text = data.authorName,
                        style = TextStyle(
                            color = p.sub,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (config.showStats) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${data.memoCount} MEMOS · ${data.activeDays} DAYS",
                        style = TextStyle(
                            color = p.sub.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                if (config.showBrand) {
                    if (config.showAuthor || config.showStats) {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(1.6.dp)
                                .clip(CircleShape)
                                .background(p.line.copy(alpha = 0.82f))
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = "MoeMemos",
                        style = TextStyle(
                            color = p.sub,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun FourPointStarBadge(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        drawCircle(
            color = color,
            radius = r * 0.86f,
            style = Stroke(width = 1.dp.toPx()),
        )
        val outer = r * 0.52f
        val inner = r * 0.16f
        val path = Path().apply {
            moveTo(cx, cy - outer)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + outer, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + outer)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - outer, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 0.9.dp.toPx()),
        )
    }
}

// endregion

// region 02. 极简翡翠 (flomo Pro 主视觉)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmeraldShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0
    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFEFF3F6), Color(0xFFE6F4EC)),
                )
            )
            .padding(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = cardShape,
                    ambientColor = Color(0x160F172A),
                    spotColor = Color(0x160F172A),
                )
                .clip(cardShape)
                .background(Color.White)
                .border(0.7.dp, Color(0xFFE3E9EF), cardShape)
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp),
        ) {
            if (config.showDate) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFE6F8EF))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF18B86A))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${data.dateInfo.year}-${data.dateInfo.month}-${data.dateInfo.day} ${data.dateInfo.time}",
                            style = TextStyle(
                                color = Color(0xFF0E7A45),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                    Text(
                        text = "”",
                        style = TextStyle(
                            color = Color(0xFF18B86A).copy(alpha = 0.28f),
                            fontSize = 30.sp,
                            lineHeight = 28.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            ShareCardBodyText(
                bodyText = data.parsedContent.bodyText,
                fontSize = config.fontSize,
                color = Color(0xFF1E2329),
                accentColor = Color(0xFF18B86A),
                codeBgColor = Color(0xFFF1F4F8),
                mutedColor = Color(0xFF66707D),
            )

            if (hasImages) {
                if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
                ShareCardImageGrid(
                    imageUrls = data.imageUrls,
                    mode = config.imageDisplayMode,
                    cornerRadius = 12.dp,
                    borderColor = Color(0xFFE7EBF0),
                    placeholderColor = Color(0xFFF2F4F7),
                    imageLoader = imageLoader,
                    onImageLoadingChange = onImageLoadingChange,
                )
            }

            if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    data.parsedContent.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = TextStyle(
                                color = Color(0xFF4A78D6),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFEEF3FE))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (hasFooter) {
                Spacer(Modifier.height(22.dp))
                HorizontalDivider(thickness = 0.7.dp, color = Color(0xFFE9EDF2))
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (config.showAuthor && data.authorName.isNotBlank()) {
                            Text(
                                text = data.authorName,
                                style = TextStyle(
                                    color = Color(0xFF1E2329),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (config.showStats) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${data.memoCount} MEMOS · ${data.activeDays} DAYS",
                                style = TextStyle(
                                    color = Color(0xFF8A94A0),
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                    if (config.showBrand) {
                        Spacer(Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF18B86A)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "M",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "MoeMemos",
                                style = TextStyle(
                                    color = Color(0xFF5F6975),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

// endregion

// region 03. 灵感小票

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paperColor = Color(0xFFFCFCFA)
    val ink = Color(0xFF23272D)
    val dashColor = Color(0xFFCFD5DC)
    val subColor = Color(0xFF6C7480)
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFE6E9ED))
            .padding(horizontal = 18.dp, vertical = 18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ReceiptZigzagEdge(fill = paperColor, flip = false)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(paperColor)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (config.showBrand) "· MOEMEMOS ·" else "· THOUGHT RECEIPT ·",
                        style = TextStyle(
                            color = ink,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 2.2.sp,
                        ),
                    )
                    if (config.showDate) {
                        Spacer(Modifier.height(5.dp))
                        val dateText = "${data.dateInfo.year}/${data.dateInfo.month}/${data.dateInfo.day} ${data.dateInfo.time}"
                        val metaLine = if (config.showStats) {
                            "NO.${data.memoCount.toString().padStart(4, '0')}  |  $dateText"
                        } else {
                            dateText
                        }
                        Text(
                            text = metaLine,
                            style = TextStyle(
                                color = Color(0xFF7C8590),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                DashedHorizontalRule(color = dashColor)
                Spacer(Modifier.height(18.dp))

                ShareCardBodyText(
                    bodyText = data.parsedContent.bodyText,
                    fontSize = config.fontSize,
                    color = ink,
                    accentColor = Color(0xFF3F4650),
                    codeBgColor = Color(0xFFEFF2F5),
                    mutedColor = subColor,
                    scale = 0.96f,
                )

                if (hasImages) {
                    if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
                    ShareCardImageGrid(
                        imageUrls = data.imageUrls,
                        mode = config.imageDisplayMode,
                        cornerRadius = 4.dp,
                        borderColor = Color(0xFFE2E6EB),
                        borderWidth = 1.dp,
                        placeholderColor = Color(0xFFF0F2F5),
                        imageLoader = imageLoader,
                        onImageLoadingChange = onImageLoadingChange,
                    )
                }

                if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        data.parsedContent.tags.forEach { tag ->
                            Text(
                                text = "#$tag",
                                style = TextStyle(
                                    color = Color(0xFF5F6975),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                ),
                            )
                        }
                    }
                }

                if ((config.showAuthor && data.authorName.isNotBlank()) || config.showStats) {
                    Spacer(Modifier.height(16.dp))
                    DashedHorizontalRule(color = dashColor)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (config.showAuthor && data.authorName.isNotBlank()) {
                            ReceiptMetaRow("AUTHOR", data.authorName, subColor, ink, boldValue = true)
                        }
                        if (config.showStats) {
                            ReceiptMetaRow("TOTAL MEMOS", data.memoCount.toString(), subColor, subColor)
                            ReceiptMetaRow("ACTIVE DAYS", data.activeDays.toString(), subColor, subColor)
                            ReceiptMetaRow("CHARS", data.parsedContent.charCount.toString(), subColor, subColor)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(thickness = 1.dp, color = ink)
                Spacer(Modifier.height(12.dp))
                ReceiptBarcode(
                    color = ink,
                    modifier = Modifier
                        .width(164.dp)
                        .height(28.dp)
                        .align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(5.dp))
                val codeLabel = buildString {
                    append(data.dateInfo.year)
                    append(data.dateInfo.month)
                    append(data.dateInfo.day)
                    if (config.showStats) {
                        append('-')
                        append(data.memoCount)
                    }
                }
                Text(
                    text = codeLabel,
                    style = TextStyle(
                        color = Color(0xFF8A94A0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 2.4.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ReceiptZigzagEdge(fill = paperColor, flip = true)
        }
    }
}

@Composable
private fun ReceiptMetaRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    boldValue: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = labelColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontFeatureSettings = "tnum",
            ),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = TextStyle(
                color = valueColor,
                fontFamily = if (boldValue) FontFamily.SansSerif else FontFamily.Monospace,
                fontWeight = if (boldValue) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 10.5.sp,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DashedHorizontalRule(color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        val stroke = 1.dp.toPx()
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
        )
    }
}

@Composable
private fun ReceiptZigzagEdge(fill: Color, flip: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp),
    ) {
        val steps = 28
        val dx = size.width / steps
        val h = size.height
        val path = Path().apply {
            if (!flip) {
                moveTo(0f, h)
                for (i in 0..steps) {
                    val x = i * dx
                    val y = if (i % 2 == 0) h else 0f
                    lineTo(x, y)
                }
                lineTo(size.width, h)
                close()
            } else {
                moveTo(0f, 0f)
                for (i in 0..steps) {
                    val x = i * dx
                    val y = if (i % 2 == 0) 0f else h
                    lineTo(x, y)
                }
                lineTo(size.width, 0f)
                close()
            }
        }
        drawPath(path = path, color = fill)
    }
}

private val barcodeWeights = intArrayOf(
    2, 1, 3, 1, 2, 2, 1, 4, 1, 1, 2, 3, 1, 2, 1, 1, 3,
    2, 1, 2, 1, 4, 1, 2, 1, 3, 1, 1, 2, 2, 1, 3, 1, 2,
)

@Composable
private fun ReceiptBarcode(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val totalUnits = barcodeWeights.sum().toFloat()
        val unitWidth = size.width / totalUnits
        var x = 0f
        barcodeWeights.forEachIndexed { index, weight ->
            val w = weight * unitWidth
            if (index % 2 == 0) {
                drawRect(
                    color = color.copy(alpha = 0.84f),
                    topLeft = Offset(x, 0f),
                    size = androidx.compose.ui.geometry.Size(w, size.height),
                )
            }
            x += w
        }
    }
}

// endregion

// region 04. 单向日历

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = config.calendarVariant.palette()
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0
    val memosUnit = stringResource(R.string.share_card_memos_unit, data.memoCount)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.bg)
            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 22.dp),
    ) {
        if (config.showDate) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${data.dateInfo.monthEn} · ${data.dateInfo.year}",
                    style = TextStyle(
                        color = c.sub,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = data.dateInfo.weekday,
                    style = TextStyle(
                        color = c.sub,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            HorizontalDivider(thickness = 1.6.dp, color = c.ink)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = data.dateInfo.day,
                    style = TextStyle(
                        color = c.ink,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 58.sp,
                        lineHeight = 60.sp,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Spacer(Modifier.height(4.dp))
                val subDate = if (data.dateInfo.lunarLabel != null) {
                    "${data.dateInfo.lunarLabel} · ${data.dateInfo.time}"
                } else {
                    data.dateInfo.time
                }
                Text(
                    text = subDate,
                    style = TextStyle(
                        color = c.sub,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
            HorizontalDivider(thickness = 0.8.dp, color = c.line)
            Spacer(Modifier.height(3.dp))
            HorizontalDivider(thickness = 0.8.dp, color = c.line)
            Spacer(Modifier.height(18.dp))
        }

        ShareCardBodyText(
            bodyText = data.parsedContent.bodyText,
            fontSize = config.fontSize,
            color = c.ink,
            accentColor = c.sub,
            codeBgColor = c.tagBg,
            mutedColor = c.sub,
        )

        if (hasImages) {
            if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
            ShareCardImageGrid(
                imageUrls = data.imageUrls,
                mode = config.imageDisplayMode,
                cornerRadius = 6.dp,
                borderColor = c.line,
                borderWidth = 1.dp,
                placeholderColor = c.tagBg,
                imageLoader = imageLoader,
                onImageLoadingChange = onImageLoadingChange,
            )
        }

        if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                data.parsedContent.tags.forEach { tag ->
                    Text(
                        text = "#$tag",
                        style = TextStyle(
                            color = c.sub,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(c.tagBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        if (hasFooter) {
            Spacer(Modifier.height(26.dp))
            HorizontalDivider(thickness = 0.8.dp, color = c.line)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val leftMeta = buildList {
                    if (config.showAuthor && data.authorName.isNotBlank()) add(data.authorName)
                    if (config.showStats) add(memosUnit)
                }.joinToString(" · ")
                Text(
                    text = leftMeta,
                    style = TextStyle(
                        color = c.sub,
                        fontSize = 11.5.sp,
                        fontWeight = if (config.showAuthor) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (config.showBrand) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "MoeMemos",
                        style = TextStyle(
                            color = c.sub,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                        ),
                    )
                }
            }
        }
    }
}

// endregion

// region 05. 复古画框

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FrameShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val forest = Color(0xFF2E4738)
    val sub = Color(0xFF6B7D71)
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F1E8))
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.2.dp, forest)
                .padding(4.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, forest)
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
            ) {
                if (config.showDate) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${data.dateInfo.month} / ${data.dateInfo.day}",
                            style = TextStyle(
                                color = forest,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                letterSpacing = 3.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${data.dateInfo.year} · ${data.dateInfo.weekday}",
                            style = TextStyle(
                                color = sub,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                    HorizontalDivider(thickness = 0.7.dp, color = forest.copy(alpha = 0.28f))
                    Spacer(Modifier.height(18.dp))
                }

                ShareCardBodyText(
                    bodyText = data.parsedContent.bodyText,
                    fontSize = config.fontSize,
                    color = Color(0xFF232C26),
                    accentColor = forest,
                    codeBgColor = forest.copy(alpha = 0.08f),
                    mutedColor = sub,
                    fontFamily = FontFamily.Serif,
                    scale = 1.02f,
                )

                if (hasImages) {
                    if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .border(0.7.dp, forest.copy(alpha = 0.24f))
                            .padding(6.dp),
                    ) {
                        ShareCardImageGrid(
                            imageUrls = data.imageUrls,
                            mode = config.imageDisplayMode,
                            cornerRadius = 2.dp,
                            borderColor = forest.copy(alpha = 0.14f),
                            placeholderColor = Color(0xFFECE8DF),
                            imageLoader = imageLoader,
                            onImageLoadingChange = onImageLoadingChange,
                        )
                    }
                }

                if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        data.parsedContent.tags.forEach { tag ->
                            Text(
                                text = "#$tag",
                                style = TextStyle(
                                    color = Color(0xFF4F6B59),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.5.sp,
                                ),
                            )
                        }
                    }
                }

                if (hasFooter) {
                    Spacer(Modifier.height(26.dp))
                    HorizontalDivider(thickness = 0.7.dp, color = forest.copy(alpha = 0.25f))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (config.showAuthor && data.authorName.isNotBlank()) {
                                Text(
                                    text = "—— ${data.authorName}",
                                    style = TextStyle(
                                        color = forest,
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (config.showStats) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "${data.memoCount} MEMOS · ${data.activeDays} DAYS",
                                    style = TextStyle(
                                        color = Color(0xFF75877B),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                        if (config.showBrand) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "MOEMEMOS",
                                style = TextStyle(
                                    color = forest,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                ),
                                modifier = Modifier
                                    .border(0.9.dp, forest)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// endregion

// region 06. 暗夜极光

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DarkAuroraShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0
    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF111317))
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF32D583).copy(alpha = 0.22f),
                            Color(0xFF111317).copy(alpha = 0f),
                        ),
                        center = Offset(size.width * 0.22f, 0f),
                        radius = size.width * 0.82f,
                    )
                )
            }
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color(0xFF181B1F).copy(alpha = 0.90f))
                .border(0.8.dp, Color(0xFF2B323B), cardShape)
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "“",
                    style = TextStyle(
                        color = Color(0xFF32D583).copy(alpha = 0.88f),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        lineHeight = 34.sp,
                    ),
                )
                if (config.showDate) {
                    Text(
                        text = "${data.dateInfo.year}.${data.dateInfo.month}.${data.dateInfo.day}",
                        style = TextStyle(
                            color = Color(0xFF7E8896),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }

            ShareCardBodyText(
                bodyText = data.parsedContent.bodyText,
                fontSize = config.fontSize,
                color = Color(0xFFE7EBEF),
                accentColor = Color(0xFF32D583),
                codeBgColor = Color(0xFF252B34),
                mutedColor = Color(0xFF949EAA),
            )

            if (hasImages) {
                if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
                ShareCardImageGrid(
                    imageUrls = data.imageUrls,
                    mode = config.imageDisplayMode,
                    cornerRadius = 10.dp,
                    borderColor = Color(0xFF2D343E),
                    placeholderColor = Color(0xFF22272F),
                    imageLoader = imageLoader,
                    onImageLoadingChange = onImageLoadingChange,
                )
            }

            if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    data.parsedContent.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = TextStyle(
                                color = Color(0xFF85B2FF),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1B2A42))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (hasFooter) {
                Spacer(Modifier.height(24.dp))
                HorizontalDivider(thickness = 0.7.dp, color = Color(0xFF282E37))
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (config.showAuthor && data.authorName.isNotBlank()) {
                            Text(
                                text = data.authorName,
                                style = TextStyle(
                                    color = Color(0xFFE7EBEF),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (config.showStats) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${data.memoCount} MEMOS · ${data.activeDays} DAYS",
                                style = TextStyle(
                                    color = Color(0xFF757E8A),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                    if (config.showBrand) {
                        Spacer(Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(modifier = Modifier.size(12.dp)) {
                                drawCircle(
                                    color = Color(0xFF32D583).copy(alpha = 0.30f),
                                    radius = size.minDimension / 2f,
                                )
                                drawCircle(
                                    color = Color(0xFF32D583),
                                    radius = size.minDimension * 0.28f,
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "MoeMemos",
                                style = TextStyle(
                                    color = Color(0xFF99A2AE),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

// endregion

// region 07. 方格手账

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GridJournalShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFFAF8F3))
            .drawBehind {
                val step = 16.dp.toPx()
                val lineColor = Color(0x2EA89F8F)
                val stroke = 0.8.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), stroke)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), stroke)
                    y += step
                }
            }
            .border(0.7.dp, Color(0xFFE5DFD3))
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 24.dp),
    ) {
        // Washi tape accent
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .rotate(-1.8f)
                .width(74.dp)
                .height(17.dp)
                .background(Color(0x3818B86A))
                .drawBehind {
                    val edgeColor = Color(0x6618B86A)
                    val effect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
                    drawLine(edgeColor, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx(), pathEffect = effect)
                    drawLine(edgeColor, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = effect)
                },
        )
        Spacer(Modifier.height(16.dp))

        if (config.showDate) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x8AEEDBA6))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${data.dateInfo.year}.${data.dateInfo.month}.${data.dateInfo.day}",
                    style = TextStyle(
                        color = Color(0xFF5C544B),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = data.dateInfo.weekday,
                    style = TextStyle(
                        color = Color(0xFF5C544B).copy(alpha = 0.8f),
                        fontSize = 11.sp,
                    ),
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        ShareCardBodyText(
            bodyText = data.parsedContent.bodyText,
            fontSize = config.fontSize,
            color = Color(0xFF2D2926),
            accentColor = Color(0xFF2E6B4B),
            codeBgColor = Color(0x1E8C8378),
            mutedColor = Color(0xFF6B6258),
        )

        if (hasImages) {
            if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(16.dp))
            val polaroidShape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, polaroidShape, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
                    .clip(polaroidShape)
                    .background(Color.White)
                    .padding(6.dp),
            ) {
                ShareCardImageGrid(
                    imageUrls = data.imageUrls,
                    mode = config.imageDisplayMode,
                    cornerRadius = 4.dp,
                    borderColor = Color(0xFFEBE6DC),
                    placeholderColor = Color(0xFFF2EFE8),
                    imageLoader = imageLoader,
                    onImageLoadingChange = onImageLoadingChange,
                )
            }
        }

        if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                data.parsedContent.tags.forEach { tag ->
                    Text(
                        text = "#$tag",
                        style = TextStyle(
                            color = Color(0xFF2E6B4B),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier
                            .drawBehind {
                                drawRect(
                                    color = Color(0x5518B86A),
                                    topLeft = Offset(0f, size.height - 3.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(size.width, 2.5.dp.toPx()),
                                )
                            }
                            .padding(bottom = 2.dp),
                    )
                }
            }
        }

        if (hasFooter) {
            Spacer(Modifier.height(26.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                if (config.showAuthor && data.authorName.isNotBlank()) {
                    Text(
                        text = "—— ${data.authorName}",
                        style = TextStyle(
                            color = Color(0xFF3F3933),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val subLine = buildList {
                    if (config.showStats) add("${data.memoCount} MEMOS · ${data.activeDays} DAYS")
                    if (config.showBrand) add("MoeMemos")
                }.joinToString(" · ")
                if (subLine.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subLine,
                        style = TextStyle(
                            color = Color(0xFF8C8378),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }
    }
}

// endregion

// region 08. 弥散玻璃

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassShareCard(
    data: ShareCardData,
    config: ShareCardConfig,
    imageLoader: ImageLoader,
    onImageLoadingChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val g = config.glassVariant.palette()
    val hasFooter = config.showAuthor || config.showStats || config.showBrand
    val hasImages = computeShareImageGridPlan(data.imageUrls.size, config.imageDisplayMode).visibleCount > 0
    val cardShape = RoundedCornerShape(22.dp)
    val statsLine = stringResource(R.string.share_card_glass_stats, data.memoCount, data.activeDays)
    val initial = remember(data.authorName) {
        data.authorName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(g.start, g.mid, g.end),
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.55f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.55f,
                )
            }
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = cardShape,
                    ambientColor = Color(0x221F2D3D),
                    spotColor = Color(0x221F2D3D),
                )
                .clip(cardShape)
                .background(Color.White.copy(alpha = 0.85f))
                .border(1.dp, Color.White.copy(alpha = 0.94f), cardShape)
                .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xCCFF6B6B)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xDDFFD166)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xCC18B86A)))
                }
                if (config.showDate) {
                    Text(
                        text = "${data.dateInfo.year}/${data.dateInfo.month}/${data.dateInfo.day}",
                        style = TextStyle(
                            color = Color(0xFF6B7685),
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }

            ShareCardBodyText(
                bodyText = data.parsedContent.bodyText,
                fontSize = config.fontSize,
                color = Color(0xFF1E242B),
                accentColor = g.tagText,
                codeBgColor = Color(0x121E242B),
                mutedColor = Color(0xFF636E7C),
            )

            if (hasImages) {
                if (data.parsedContent.bodyText.isNotBlank()) Spacer(Modifier.height(14.dp))
                ShareCardImageGrid(
                    imageUrls = data.imageUrls,
                    mode = config.imageDisplayMode,
                    cornerRadius = 12.dp,
                    borderColor = Color.White.copy(alpha = 0.85f),
                    borderWidth = 1.dp,
                    placeholderColor = Color.White.copy(alpha = 0.55f),
                    imageLoader = imageLoader,
                    onImageLoadingChange = onImageLoadingChange,
                )
            }

            if (config.showTags && data.parsedContent.tags.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    data.parsedContent.tags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = TextStyle(
                                color = g.tagText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(g.tagBg)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (hasFooter) {
                Spacer(Modifier.height(22.dp))
                HorizontalDivider(thickness = 0.7.dp, color = Color(0x161E242B))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (config.showAuthor && data.authorName.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(g.tagBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initial,
                                    style = TextStyle(
                                        color = g.tagText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (config.showAuthor && data.authorName.isNotBlank()) {
                                Text(
                                    text = data.authorName,
                                    style = TextStyle(
                                        color = Color(0xFF1E242B),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (config.showStats) {
                                Text(
                                    text = statsLine,
                                    style = TextStyle(
                                        color = Color(0xFF7B8594),
                                        fontSize = 9.5.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                    if (config.showBrand) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "MoeMemos",
                            style = TextStyle(
                                color = Color(0xFF5F6975),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

// endregion
