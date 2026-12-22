package net.wastu.memoize.ui

import android.os.Build
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.LeadingMarginSpan
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.ceil
import kotlin.math.roundToInt

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.wastu.memoize.data.TextMatch

/** Read-only native paragraphs share editor spans without Compose's extra paragraph breaks. */
@Composable
internal fun MarkdownPreviewText(source: String, matches: List<TextMatch>, style: TextStyle,
    color: Color, maxLines: Int, fullSource: String = source, sourceOffset: Int = 0,
    onToggleTask: ((SourceEdit) -> Unit)? = null,
    onLinkClick: ((LinkTapInfo) -> Unit)? = null) {
    val end = (sourceOffset + source.length.coerceAtMost(512)).coerceAtMost(fullSource.length)
    // Small windows style during composition so wrapped list items never draw without their indent.
    val immediate = remember(fullSource, sourceOffset, end) {
        if (end <= 32_768) sourceOffset to windowStyles(fullSource, "", sourceOffset, end) else null
    }
    val deferred by produceState<Pair<Int, DisplayStyles>?>(null, fullSource, sourceOffset, end) {
        if (immediate == null) value = sourceOffset to withContext(Dispatchers.Default) { sourceStyles(fullSource, "", sourceOffset, end) }
    }
    val parsed = immediate ?: deferred
    val display = if (parsed != null && parsed.first == sourceOffset && parsed.second.input == fullSource)
        previewSourceStyles(parsed.second, source, sourceOffset) else DisplayStyles(source, "", emptyList())
    val projected = remember(display, matches) { projectPreview(display, matches) }
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val sizePx = with(density) { style.fontSize.toPx() }
    val lineHeightPx = with(density) { style.lineHeight.toPx() }
    AndroidView(modifier = Modifier.fillMaxWidth().clipToBounds(), factory = { context ->
        PreviewTextView(context).apply {
            includeFontPadding = false
            isFocusable = false
            setPadding(0, 0, 0, 0)
            ellipsize = TextUtils.TruncateAt.END
        }
    }, update = { view ->
        view.maxLines = maxLines
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
        if (Build.VERSION.SDK_INT >= 34) {
            view.setLineHeight(TypedValue.COMPLEX_UNIT_PX, lineHeightPx)
        } else {
            view.setLineHeight(lineHeightPx.roundToInt())
        }
        view.letterSpacing = style.letterSpacing.value / style.fontSize.value
        view.typeface = sourceTypeface()
        view.setTextColor(color.toArgb())
        view.text = nativeMarkdownPreview(projected.display, colors, projected.matches, view.paint)
        var downX = 0f
        var downY = 0f
        var downTime = 0L
        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    downTime = event.eventTime
                    false
                }
                android.view.MotionEvent.ACTION_UP -> {
                    val slop = android.view.ViewConfiguration.get(view.context).scaledTouchSlop
                    if (kotlin.math.abs(event.x - downX) <= slop && kotlin.math.abs(event.y - downY) <= slop &&
                        event.eventTime - downTime < android.view.ViewConfiguration.getLongPressTimeout()
                    ) {
                        val layout = view.layout
                        if (layout != null) {
                            val y = event.y.toInt()
                            if (y in 0 until layout.height) {
                                val line = layout.getLineForVertical(y)
                                val x = event.x
                                if (x >= layout.getLineLeft(line) && x <= layout.getLineRight(line)) {
                                    val offset = layout.getOffsetForHorizontal(line, x)
                                    val originalOffset = projected.toSourceOffset(offset)
                                    if (onToggleTask != null) taskToggleAt(fullSource, sourceOffset + originalOffset)?.let {
                                        onToggleTask(it)
                                        view.performClick()
                                        return@setOnTouchListener true
                                    }
                                    val link = projected.linkAt(offset)
                                        ?.let { hit -> hit.copy(range = TextMatch(sourceOffset + hit.range.start, sourceOffset + hit.range.end)) }
                                    if (link != null) {
                                        if (onLinkClick != null) {
                                            val loc = IntArray(2)
                                            view.getLocationInWindow(loc)
                                            onLinkClick(LinkTapInfo(link, loc[0] + event.x, loc[1] + event.y))
                                        } else {
                                            openUrlInBrowser(view.context, link.url)
                                        }
                                        view.performClick()
                                        return@setOnTouchListener true
                                    }
                                }
                            }
                        }
                    }
                    false
                }
                else -> false
            }
        }
    })
}

/** Taps on links and task boxes are reported through performClick for accessibility services. */
private class PreviewTextView(context: android.content.Context) : TextView(context) {
    override fun performClick(): Boolean = super.performClick()
}

internal fun ColorScheme.sourceSyntaxColor(active: Boolean = false): Color =
    onSurfaceVariant.copy(alpha = if (active) 0.85f else 0.60f)

internal fun nativeMarkdownPreview(display: DisplayStyles, colors: ColorScheme,
    matches: List<TextMatch>, paint: TextPaint): SpannableString {
    val palette = SourcePalette(colors.primary.toArgb(), colors.secondary.toArgb(), colors.tertiary.toArgb(),
        colors.surfaceContainerHigh.toArgb(), colors.onTertiaryContainer.toArgb(), colors.tertiaryContainer.toArgb(),
        colors.sourceSyntaxColor().toArgb())
    return SpannableString(display.input.toString()).apply {
        display.ranges.forEach { styled ->
            sourceStyleSpans(styled.style, palette).forEach {
                setSpan(it, styled.range.start, styled.range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        matches.forEach { match ->
            sourceStyleSpans(SourceStyle.SEARCH, palette).forEach {
                setSpan(it, match.start, match.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        display.lists.forEach { paragraph ->
            val width = ceil(Layout.getDesiredWidth(this, paragraph.range.start, paragraph.contentStart, paint)).toInt()
            setSpan(LeadingMarginSpan.Standard(0, width), paragraph.range.start, paragraph.range.end, Spanned.SPAN_PARAGRAPH)
        }
    }
}

/** Project source offsets without reinterpreting clipped Markdown or changing visible text. */
internal fun previewSourceStyles(display: DisplayStyles, source: String, offset: Int): DisplayStyles {
    val end = offset + source.length
    val ranges = display.ranges.mapNotNull { styled ->
        val start = maxOf(offset, styled.range.start)
        val stop = minOf(end, styled.range.end)
        if (start < stop) StyledRange(TextMatch(start - offset, stop - offset), styled.style) else null
    }
    val lists = display.lists.mapNotNull { paragraph ->
        val start = maxOf(offset, paragraph.range.start)
        val stop = minOf(end, paragraph.range.end)
        if (start < stop) ListParagraph(TextMatch(start - offset, stop - offset),
            (paragraph.contentStart - offset).coerceIn(start - offset, stop - offset)) else null
    }
    val linkDisplays = display.linkDisplays.mapNotNull { link ->
        if (link.fullRange.start < offset || link.fullRange.end > end) return@mapNotNull null
        LinkDisplay(
            fullRange = TextMatch(link.fullRange.start - offset, link.fullRange.end - offset),
            labelRange = TextMatch(link.labelRange.start - offset, link.labelRange.end - offset),
            hiddenRanges = link.hiddenRanges.map { TextMatch(it.start - offset, it.end - offset) },
            url = link.url,
            title = link.title,
            isMarkdownLink = link.isMarkdownLink,
        )
    }
    return DisplayStyles(source, display.query, ranges, lists, linkDisplays)
}

internal data class ProjectedPreview(
    val display: DisplayStyles,
    val matches: List<TextMatch>,
    private val displayToSource: IntArray,
    private val linkTargets: List<Pair<TextMatch, LinkHit>>,
) {
    fun toSourceOffset(displayOffset: Int): Int {
        if (displayToSource.isEmpty()) return 0
        return displayToSource[displayOffset.coerceIn(0, displayToSource.lastIndex)]
    }

    fun linkAt(displayOffset: Int): LinkHit? =
        linkTargets.firstOrNull { (range, _) -> displayOffset in range.start until range.end }?.second
}

/** Hide Markdown link punctuation and destination URL in previews while preserving tap/search/task mapping. */
internal fun projectPreview(display: DisplayStyles, matches: List<TextMatch>): ProjectedPreview {
    val source = display.input.toString()
    val visibleLinks = display.linkDisplays.filter { link ->
        matches.none { m -> link.hiddenRanges.any { h -> m.start < h.end && m.end > h.start } }
    }
    val hidden = visibleLinks.flatMap { it.hiddenRanges }.sortedBy { it.start }
    if (hidden.isEmpty()) {
        val bareTargets = display.ranges.filter { it.style == SourceStyle.LINK }.map {
            val raw = source.substring(it.range.start.coerceIn(0, source.length), it.range.end.coerceIn(0, source.length))
            it.range to parseLinkHit(raw, it.range)
        }
        return ProjectedPreview(display, matches, IntArray(source.length + 1) { it }, bareTargets)
    }

    val out = StringBuilder(source.length)
    val srcToDisp = IntArray(source.length + 1)
    val dispToSrc = ArrayList<Int>(source.length + 1)
    var cursor = 0
    for (h in hidden) {
        val hStart = h.start.coerceIn(cursor, source.length)
        val hEnd = h.end.coerceIn(hStart, source.length)
        for (i in cursor until hStart) {
            srcToDisp[i] = out.length
            dispToSrc.add(i)
            out.append(source[i])
        }
        for (i in hStart until hEnd) {
            srcToDisp[i] = out.length
        }
        cursor = hEnd
    }
    for (i in cursor until source.length) {
        srcToDisp[i] = out.length
        dispToSrc.add(i)
        out.append(source[i])
    }
    srcToDisp[source.length] = out.length
    dispToSrc.add(source.length)

    val outText = out.toString()
    val projectedRanges = display.ranges.mapNotNull { styled ->
        val s = srcToDisp[styled.range.start.coerceIn(0, source.length)]
        val e = srcToDisp[styled.range.end.coerceIn(0, source.length)]
        if (s < e) StyledRange(TextMatch(s, e), styled.style) else null
    }
    val projectedMatches = matches.mapNotNull { m ->
        val s = srcToDisp[m.start.coerceIn(0, source.length)]
        val e = srcToDisp[m.end.coerceIn(0, source.length)]
        if (s < e) TextMatch(s, e) else null
    }
    val projectedLists = display.lists.mapNotNull { p ->
        val s = srcToDisp[p.range.start.coerceIn(0, source.length)]
        val e = srcToDisp[p.range.end.coerceIn(0, source.length)]
        val c = srcToDisp[p.contentStart.coerceIn(0, source.length)].coerceIn(s, e)
        if (s < e) ListParagraph(TextMatch(s, e), c) else null
    }
    val linkTargets = ArrayList<Pair<TextMatch, LinkHit>>()
    val hiddenFullRanges = visibleLinks.map { it.fullRange }.toSet()
    for (link in visibleLinks) {
        val s = srcToDisp[link.labelRange.start.coerceIn(0, source.length)]
        val e = srcToDisp[link.labelRange.end.coerceIn(0, source.length)]
        if (s < e) {
            linkTargets += TextMatch(s, e) to LinkHit(link.url, link.title, link.fullRange, link.isMarkdownLink)
        }
    }
    for (styled in display.ranges) {
        if (styled.style == SourceStyle.LINK && styled.range !in hiddenFullRanges) {
            val s = srcToDisp[styled.range.start.coerceIn(0, source.length)]
            val e = srcToDisp[styled.range.end.coerceIn(0, source.length)]
            if (s < e) {
                val raw = source.substring(styled.range.start.coerceIn(0, source.length), styled.range.end.coerceIn(0, source.length))
                linkTargets += TextMatch(s, e) to parseLinkHit(raw, styled.range)
            }
        }
    }
    return ProjectedPreview(
        display = DisplayStyles(outText, display.query, projectedRanges, projectedLists),
        matches = projectedMatches,
        displayToSource = dispToSrc.toIntArray(),
        linkTargets = linkTargets,
    )
}

/** Search spans come last so matches keep their readable colors over Markdown styling. */
internal fun markdownPreview(display: DisplayStyles, colors: ColorScheme, matches: List<TextMatch>): AnnotatedString {
    val source = display.input.toString()
    val search = SpanStyle(background = colors.tertiaryContainer, color = colors.onTertiaryContainer)
    return AnnotatedString.Builder(source).apply {
        display.ranges.forEach { styled ->
            val span = when (styled.style) {
                SourceStyle.HEADING -> SpanStyle(color = colors.primary, fontWeight = FontWeight.Bold)
                SourceStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                SourceStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                SourceStyle.CODE -> SpanStyle(color = colors.secondary, background = colors.surfaceContainerHigh)
                SourceStyle.TAG -> SpanStyle(color = colors.tertiary)
                SourceStyle.LINK -> SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)
                SourceStyle.SYNTAX -> SpanStyle(color = colors.sourceSyntaxColor(), fontWeight = FontWeight.Normal, fontStyle = FontStyle.Normal)
                SourceStyle.SEARCH -> search
            }
            addStyle(span, styled.range.start, styled.range.end)
        }
        matches.forEach { match -> addStyle(search, match.start, match.end) }
    }.toAnnotatedString()
}
