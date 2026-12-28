package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.CurrentBookUi

// Colour palette matches Book Edge (fixed day/night, not monochrome). The
// page number uses the widget's existing gold accent tone (#F0DA9E) on the
// plain dark-green ribbon; no other gold elements are added.
private val BookEdgeBookmarkTitleColor = ColorProvider(day = Color(0xFF15190A), night = Color(0xFF15190A))
private val BookEdgeBookmarkAuthorColor = ColorProvider(day = Color(0xFF161A0B), night = Color(0xFF161A0B))
private val BookEdgeBookmarkTimeColor = ColorProvider(day = Color(0xFF242A17), night = Color(0xFF242A17))
private val BookEdgeBookmarkPageColor = ColorProvider(
    day = Color(BOOK_EDGE_BOOKMARK_PAGE_COLOR_ARGB),
    night = Color(BOOK_EDGE_BOOKMARK_PAGE_COLOR_ARGB),
)
private val BookEdgeBookmarkEmptyColor = ColorProvider(day = Color(0xFF15190A), night = Color(0xFF15190A))

private fun bookEdgeBookmarkTextStyle(
    color: GlanceColorProvider,
    fontSp: Float,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(
    color = color,
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Normal,
    fontSize = fontSp.sp,
    textAlign = align,
)

/**
 * Pure Glance content for the NEW separate Book Edge Bookmark widget.
 *
 * Same transparent Canvas-rendered book as Book Edge (hard-cover boards,
 * layered pages with green progress fill, 23% leather spine + inset cover-art
 * panel or gold embossed open-book fallback, gold hinge, plain dark-green
 * ribbon at the fore-edge) with the percentage speech bubble and total/outside
 * page numbers removed. Native Glance serif Text overlays the title, author,
 * time left and ONLY the current page number in gold, centred on the widened
 * ribbon bookmark. Below 70% progress the ribbon hangs down from the fill
 * boundary and can shrink near 100%; at/above 70% it flips upward at full
 * length with the number always visible (see [bookEdgeBookmarkLayout]).
 */
@Composable
fun BookEdgeBookmarkWidgetContent(
    book: CurrentBookUi?,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier.fillMaxSize(),
    emptyStateMessage: String = "Open KOReader Companion to set up",
) {
    val size = LocalSize.current
    val widthDp = size.width.value
    val heightDp = size.height.value
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val fontScale = context.resources.configuration.fontScale
    val scaledDensity = density * fontScale
    if (book == null) {
        val layout = remember(
            widthDp,
            heightDp,
            fontScale,
        ) {
            bookEdgeBookmarkLayout(
                widthDp = widthDp,
                heightDp = heightDp,
                hasAuthor = false,
                hasTime = false,
                hasPages = false,
                pageNumberTextWidthDp = 0f,
                progressFraction = 0f,
                showProgress = false,
                fontScale = fontScale,
            )
        }
        val background = remember(layout, density) {
            renderBookEdgeBookmarkBackground(layout, density, cover = null)
        }
        Box(
            modifier = modifier.clickable(onClick),
            contentAlignment = Alignment.TopStart,
        ) {
            Image(
                provider = ImageProvider(background),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(start = layout.book.textLeftDp.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = emptyStateMessage,
                    style = bookEdgeBookmarkTextStyle(BookEdgeBookmarkEmptyColor, layout.book.titleFontSp),
                    maxLines = 2,
                    modifier = GlanceModifier.width(layout.book.textWidthDp.dp),
                )
            }
        }
        return
    }

    val pageNumberFontSp = remember(heightDp) {
        bookEdgeBookmarkPageFontSp(heightDp)
    }
    val timeLabel = remember(book.timeRemainingLabel) { bookEdgeTimeLabel(book.timeRemainingLabel) }
    val authorLabel = remember(book.author) { bookEdgeAuthorLabel(book.author) }
    val pageNumberText = remember(book.currentPage, book.totalPages) {
        bookEdgePageNumberLabel(book.currentPage, book.totalPages)
    }
    val pageNumberTextWidthDp = remember(
        pageNumberText,
        pageNumberFontSp,
        scaledDensity,
        density,
    ) {
        pageNumberText?.let {
            measureBookEdgeBookmarkSerifBoldWidthDp(
                it,
                pageNumberFontSp,
                scaledDensity,
                density,
            )
        } ?: 0f
    }
    val layout = remember(
        widthDp,
        heightDp,
        authorLabel != null,
        timeLabel != null,
        pageNumberText != null,
        pageNumberTextWidthDp,
        book.progressFraction,
        fontScale,
    ) {
        bookEdgeBookmarkLayout(
            widthDp = widthDp,
            heightDp = heightDp,
            hasAuthor = authorLabel != null,
            hasTime = timeLabel != null,
            hasPages = pageNumberText != null,
            pageNumberTextWidthDp = pageNumberTextWidthDp,
            progressFraction = book.progressFraction,
            fontScale = fontScale,
        )
    }
    val background = remember(layout, density, book.coverBitmap) {
        renderBookEdgeBookmarkBackground(
            layout = layout,
            density = density,
            cover = book.coverBitmap?.asAndroidBitmap(),
        )
    }

    Box(
        modifier = modifier.clickable(onClick),
        contentAlignment = Alignment.TopStart,
    ) {
        Image(
            provider = ImageProvider(background),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )

        // Printed page text: title / tracked-caps author / time left, same as
        // Book Edge (vertically centred in the full cell height).
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(start = layout.book.textLeftDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.width(layout.book.textWidthDp.dp)) {
                Text(
                    text = book.title,
                    style = bookEdgeBookmarkTextStyle(BookEdgeBookmarkTitleColor, layout.book.titleFontSp),
                    maxLines = layout.book.titleMaxLines,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
                if (layout.book.showAuthor && authorLabel != null) {
                    if (layout.book.titleNextGapDp > 0f) {
                        Spacer(GlanceModifier.height(layout.book.titleNextGapDp.dp))
                    }
                    Text(
                        text = authorLabel,
                        style = bookEdgeBookmarkTextStyle(BookEdgeBookmarkAuthorColor, layout.book.authorFontSp),
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
                if (layout.book.showTime && timeLabel != null) {
                    val gap = if (layout.book.showAuthor && authorLabel != null) {
                        layout.book.authorTimeGapDp
                    } else {
                        layout.book.titleNextGapDp
                    }
                    if (gap > 0f) {
                        Spacer(GlanceModifier.height(gap.dp))
                    }
                    Text(
                        text = timeLabel,
                        style = bookEdgeBookmarkTextStyle(BookEdgeBookmarkTimeColor, layout.book.timeFontSp),
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Current page number in gold serif, centred on the plain dark-green
        // ribbon bookmark (always visible on the flipped >=70% ribbon).
        if (layout.showPageNumber && pageNumberText != null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.pageNumberLeftDp.dp, top = layout.pageNumberTopDp.dp),
            ) {
                Box(
                    modifier = GlanceModifier
                        .width(layout.pageNumberWidthDp.dp)
                        .height(layout.pageNumberHeightDp.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pageNumberText,
                        style = TextStyle(
                            color = BookEdgeBookmarkPageColor,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = layout.pageNumberFontSp.sp,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun measureBookEdgeBookmarkSerifBoldWidthDp(
    text: String,
    fontSp: Float,
    scaledDensity: Float,
    density: Float,
): Float {
    if (text.isEmpty()) return 0f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textSize = fontSp * scaledDensity
    }
    return paint.measureText(text) / density.coerceAtLeast(0.1f)
}
