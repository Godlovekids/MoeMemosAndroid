package me.mudkip.moememos.ui.component

import android.net.Uri
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.mikepenz.markdown.coil3.Coil3ImageTransformerImpl
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownCheckBox
import com.mikepenz.markdown.compose.elements.highlightedCodeBlock
import com.mikepenz.markdown.compose.elements.highlightedCodeFence
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans
import com.mikepenz.markdown.compose.extendedspans.RoundedCornerSpanPainter
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.model.markdownExtendedSpans
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.utils.EntityConverter
import me.mudkip.moememos.ui.theme.memoReferenceLinkDark
import me.mudkip.moememos.ui.theme.memoReferenceLinkLight
import me.mudkip.moememos.ui.theme.memoTagBgDark
import me.mudkip.moememos.ui.theme.memoTagBgLight
import me.mudkip.moememos.ui.theme.memoTagTextDark
import me.mudkip.moememos.ui.theme.memoTagTextLight
import me.mudkip.moememos.util.MEMO_LINK_DISPLAY_TEXT
import me.mudkip.moememos.util.MEMO_LINK_PREFIX
import me.mudkip.moememos.util.findCustomTagMatches
import me.mudkip.moememos.util.findMemoReferenceMatches
import me.mudkip.moememos.util.getCustomTagName
import me.mudkip.moememos.util.isCustomTagSupportedNode
import me.mudkip.moememos.util.parseMemoIdFromUri
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.getTextInNode
import com.mikepenz.markdown.m3.Markdown as M3Markdown

@Composable
fun Markdown(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    imageBaseUrl: String? = null,
    checkboxChange: ((checked: Boolean, startOffset: Int, endOffset: Int) -> Unit)? = null,
    selectable: Boolean = false,
    compactHeadings: Boolean = false,
    onTagClick: ((tag: String) -> Unit)? = null,
    onMemoClick: ((memoId: String) -> Unit)? = null,
) {
    fun withOptionalTextAlign(style: TextStyle): TextStyle {
        return if (textAlign == null) style else style.copy(textAlign = textAlign)
    }

    val bodyTextStyle = withOptionalTextAlign(MaterialTheme.typography.bodyLarge)
    val h1TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 19.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.headlineLarge
    )
    val h2TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 17.5.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.headlineMedium
    )
    val h3TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
        else MaterialTheme.typography.headlineSmall
    )
    val h4TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 15.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold)
        else MaterialTheme.typography.titleLarge
    )
    val h5TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
        else MaterialTheme.typography.titleMedium
    )
    val h6TextStyle = withOptionalTextAlign(
        if (compactHeadings) bodyTextStyle.copy(fontSize = 14.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
        else MaterialTheme.typography.titleSmall
    )
    val uriHandler = LocalUriHandler.current
    val darkTheme = isSystemInDarkTheme()
    val tagTextColor = if (darkTheme) memoTagTextDark else memoTagTextLight
    val tagBgColor = if (darkTheme) memoTagBgDark else memoTagBgLight
    val tagLinkStyle = TextLinkStyles(
        style = SpanStyle(
            color = tagTextColor,
            background = tagBgColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.None,
        )
    )
    val memoLinkColor = if (darkTheme) memoReferenceLinkDark else memoReferenceLinkLight
    val memoLinkStyle = TextLinkStyles(
        style = SpanStyle(
            color = memoLinkColor,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.None,
        )
    )
    val tagLinkListener = remember(uriHandler, onTagClick, onMemoClick) {
        LinkInteractionListener { link ->
            val url = (link as? LinkAnnotation.Url)?.url ?: return@LinkInteractionListener
            if (url.startsWith(TAG_LINK_PREFIX)) {
                onTagClick?.invoke(Uri.decode(url.removePrefix(TAG_LINK_PREFIX)))
                return@LinkInteractionListener
            }
            val memoId = parseMemoIdFromUri(url)
            if (memoId != null) {
                onMemoClick?.invoke(memoId)
                return@LinkInteractionListener
            }
            uriHandler.openUri(url)
        }
    }
    val interceptedUriHandler = remember(uriHandler, onTagClick, onMemoClick) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.startsWith(TAG_LINK_PREFIX)) {
                    onTagClick?.invoke(Uri.decode(uri.removePrefix(TAG_LINK_PREFIX)))
                    return
                }
                val memoId = parseMemoIdFromUri(uri)
                if (memoId != null) {
                    onMemoClick?.invoke(memoId)
                    return
                }
                uriHandler.openUri(uri)
            }
        }
    }
    val imageTransformer = remember(imageBaseUrl) {
        object : ImageTransformer {
            @Composable
            override fun transform(link: String): ImageData {
                return Coil3ImageTransformerImpl.transform(resolveMarkdownImageLink(link, imageBaseUrl))
            }

            @Composable
            override fun intrinsicSize(painter: Painter): Size {
                return Coil3ImageTransformerImpl.intrinsicSize(painter)
            }
        }
    }
    val markdownState = rememberMarkdownState(
        content = text,
        retainState = true
    )

    val markdownContent: @Composable () -> Unit = {
        M3Markdown(
            markdownState = markdownState,
            modifier = modifier,
            imageTransformer = imageTransformer,
            extendedSpans = markdownExtendedSpans {
                remember {
                    ExtendedSpans(
                        RoundedCornerSpanPainter(
                            cornerRadius = 6.sp,
                            padding = RoundedCornerSpanPainter.TextPaddingValues(
                                horizontal = 5.sp,
                                vertical = 1.5.sp,
                            ),
                        )
                    )
                }
            },
            typography = markdownTypography(
                h1 = h1TextStyle,
                h2 = h2TextStyle,
                h3 = h3TextStyle,
                h4 = h4TextStyle,
                h5 = h5TextStyle,
                h6 = h6TextStyle,
                text = bodyTextStyle,
                paragraph = bodyTextStyle,
                ordered = bodyTextStyle,
                bullet = bodyTextStyle,
                list = bodyTextStyle
            ),
            annotator = markdownAnnotator(
                config = markdownAnnotatorConfig(eolAsNewLine = true),
                annotate = { content, child ->
                    if (child.type == MarkdownElementTypes.INLINE_LINK) {
                        val linkSource = child.getTextInNode(content).toString()
                        val refMatch = findMemoReferenceMatches(linkSource)
                            .singleOrNull { it.start == 0 && it.endExclusive == linkSource.length }
                        if (refMatch != null) {
                            withLink(
                                LinkAnnotation.Url(
                                    url = MEMO_LINK_PREFIX + refMatch.memoId,
                                    styles = memoLinkStyle,
                                    linkInteractionListener = tagLinkListener,
                                )
                            ) {
                                append(MEMO_LINK_DISPLAY_TEXT)
                            }
                            return@markdownAnnotator true
                        }
                        return@markdownAnnotator false
                    }
                    if (child.type != MarkdownTokenTypes.TEXT) {
                        return@markdownAnnotator false
                    }
                    if (!isCustomTagSupportedNode(child)) {
                        return@markdownAnnotator false
                    }
                    val source = child.getTextInNode(content).toString()
                    val tags = findCustomTagMatches(source).toList()
                    if (tags.isEmpty()) {
                        return@markdownAnnotator false
                    }

                    var cursor = 0
                    tags.forEach { match ->
                        val start = match.range.first
                        val endInclusive = match.range.last
                        if (start > cursor) {
                            append(
                                EntityConverter.replaceEntities(
                                    source.substring(cursor, start),
                                    processEntities = false,
                                    processEscapes = true
                                )
                            )
                        }
                        val tagRaw = getCustomTagName(match)
                        withLink(
                            LinkAnnotation.Url(
                                url = TAG_LINK_PREFIX + Uri.encode(tagRaw),
                                styles = tagLinkStyle,
                                linkInteractionListener = tagLinkListener
                            )
                        ) {
                            append(match.value)
                        }
                        cursor = endInclusive + 1
                    }
                    if (cursor < source.length) {
                        append(
                            EntityConverter.replaceEntities(
                                source.substring(cursor),
                                processEntities = false,
                                processEscapes = true
                            )
                        )
                    }
                    true
                }
            ),
            components = markdownComponents(
                codeFence = highlightedCodeFence,
                codeBlock = highlightedCodeBlock,
                checkbox = {
                    val node = it.node
                    MarkdownCheckBox(
                        content = it.content,
                        node = it.node,
                        style = it.typography.text,
                        checkedIndicator = { checked, modifier ->
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = if (checkboxChange != null) {
                                        { checkboxChange(!checked, node.startOffset, node.endOffset) }
                                    } else {
                                        null
                                    },
                                    modifier = modifier.semantics {
                                        role = Role.Checkbox
                                        stateDescription = if (checked) "Checked" else "Unchecked"
                                    },
                                )
                            }
                        }
                    )
                }
            )
        )
    }

    CompositionLocalProvider(LocalUriHandler provides interceptedUriHandler) {
        if (selectable) {
            SelectionContainer {
                markdownContent()
            }
        } else {
            markdownContent()
        }
    }
}

private fun resolveMarkdownImageLink(link: String, imageBaseUrl: String?): String {
    val uri = link.toUri()
    if (uri.scheme != null || imageBaseUrl.isNullOrBlank()) {
        return link
    }
    return imageBaseUrl.toUri().buildUpon().path(link).build().toString()
}

private const val TAG_LINK_PREFIX = "moememos://tag/"
