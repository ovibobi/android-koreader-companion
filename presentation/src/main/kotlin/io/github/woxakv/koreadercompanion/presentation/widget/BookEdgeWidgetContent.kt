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

// Colour widget palette from variant-a.html — fixed day/night (not monochrome).
private val BookEdgeTitleColor = ColorProvider(day = Color(0xFF15190A), night = Color(0xFF15190A))
private val BookEdgeAuthorColor = ColorProvider(day = Color(0xFF161A0B), night = Color(0xFF161A0B))
private val BookEdgeTimeColor = ColorProvider(day = Color(0xFF242A17), night = Color(0xFF242A17))
private val BookEdgeBubbleTextColor = ColorProvider(day = Color(0xFF111111), night = Color(0xFF111111))
private val BookEdgePagesColor = ColorProvider(day = Color(0xFF202510), night = Color(0xFF202510))
private val BookEdgeEmptyColor = ColorProvider(day = Color(0xFF15190A), night = Color(0xFF15190A))

private fun bookEdgeTextStyle(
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
 * Pure Glance content for the Book Edge widget (owner-approved Variant A).
 *
 * One transparent Canvas-rendered background bitmap draws the book materials
 * (hard-cover boards, layered pages with fine rules and a top-down green fill
 * that follows reading progress, leather spine + inset rounded-left cover-art
 * panel or gold embossed open-book fallback, gold hinge, V-notch ribbon).
 * Native Glance serif Text overlays the dynamic fields: title (up to 2
 * lines), tracked-caps author, time left, the percentage in the outside-right
 * white speech bubble riding the fill boundary, and the current page
 * (top-right) / total pages (bottom-right) fixed in the right column like the
 * compact widget. Layout/sizing comes from
 * [bookEdgeLayout] using the real granted [LocalSize] (SizeMode.Exact). The
 * book fills the granted height and width (minus the bubble gutter); resizing
 * width flexes the book/pages/text while height, type and cover scale stay
 * fixed for that cell height.
 *
 * Missing author/time (e.g. Mihon) are omitted; a null book renders the book
 * with the no-cover icon fallback and the setup message on the pages.
 */
@Composable
fun BookEdgeWidgetContent(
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
            bookEdgeLayout(
                widthDp = widthDp,
                heightDp = heightDp,
                hasAuthor = false,
                hasTime = false,
                hasPages = false,
                percentTextWidthDp = 0f,
                currentPageTextWidthDp = 0f,
                totalPageTextWidthDp = 0f,
                progressFraction = 0f,
                showProgress = false,
                fontScale = fontScale,
            )
        }
        val background = remember(layout, density) {
            renderBookEdgeBackground(layout, density, cover = null)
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
                    .padding(start = layout.textLeftDp.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = emptyStateMessage,
                    style = bookEdgeTextStyle(BookEdgeEmptyColor, layout.titleFontSp),
                    maxLines = 2,
                    modifier = GlanceModifier.width(layout.textWidthDp.dp),
                )
            }
        }
        return
    }

    val fonts = remember(heightDp) {
        bookEdgeFonts(heightDp)
    }
    val percentText = remember(book.percentLabel) { bookEdgePercentLabel(book.percentLabel) }
    val timeLabel = remember(book.timeRemainingLabel) { bookEdgeTimeLabel(book.timeRemainingLabel) }
    val authorLabel = remember(book.author) { bookEdgeAuthorLabel(book.author) }
    val currentPageText = remember(book.currentPage, book.totalPages) {
        bookEdgePageNumberLabel(book.currentPage, book.totalPages)
    }
    val totalPageText = remember(book.totalPages) {
        bookEdgePageNumberLabel(book.totalPages, book.totalPages)
    }
    val percentTextWidthDp = remember(percentText, fonts.percentFontSp, scaledDensity, density) {
        measureBookEdgeSansBoldWidthDp(percentText, fonts.percentFontSp, scaledDensity, density)
    }
    val currentPageTextWidthDp = remember(currentPageText, fonts.pagesCountFontSp, scaledDensity, density) {
        currentPageText?.let {
            measureBookEdgeSerifWidthDp(it, fonts.pagesCountFontSp, scaledDensity, density)
        } ?: 0f
    }
    val totalPageTextWidthDp = remember(totalPageText, fonts.pagesCountFontSp, scaledDensity, density) {
        totalPageText?.let {
            measureBookEdgeSerifWidthDp(it, fonts.pagesCountFontSp, scaledDensity, density)
        } ?: 0f
    }
    val layout = remember(
        widthDp,
        heightDp,
        authorLabel != null,
        timeLabel != null,
        currentPageText != null,
        totalPageText != null,
        percentTextWidthDp,
        currentPageTextWidthDp,
        totalPageTextWidthDp,
        book.progressFraction,
        fontScale,
    ) {
        bookEdgeLayout(
            widthDp = widthDp,
            heightDp = heightDp,
            hasAuthor = authorLabel != null,
            hasTime = timeLabel != null,
            hasPages = currentPageText != null && totalPageText != null,
            percentTextWidthDp = percentTextWidthDp,
            currentPageTextWidthDp = currentPageTextWidthDp,
            totalPageTextWidthDp = totalPageTextWidthDp,
            progressFraction = book.progressFraction,
            fontScale = fontScale,
        )
    }
    val background = remember(layout, density, book.coverBitmap) {
        renderBookEdgeBackground(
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

        // Printed page text: title / tracked-caps author / time left. The book
        // (and therefore the pages block) is vertically centered in the
        // widget, so centring the actual Glance text block in the full height
        // centres it inside the pages using real TextView line metrics (one
        // or two title lines) instead of a reserved two-line estimate.
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(start = layout.textLeftDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.width(layout.textWidthDp.dp)) {
                Text(
                    text = book.title,
                    style = bookEdgeTextStyle(BookEdgeTitleColor, layout.titleFontSp),
                    maxLines = layout.titleMaxLines,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
                if (layout.showAuthor && authorLabel != null) {
                    if (layout.titleNextGapDp > 0f) {
                        Spacer(GlanceModifier.height(layout.titleNextGapDp.dp))
                    }
                    Text(
                        text = authorLabel,
                        style = bookEdgeTextStyle(BookEdgeAuthorColor, layout.authorFontSp),
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
                if (layout.showTime && timeLabel != null) {
                    val gap = if (layout.showAuthor && authorLabel != null) {
                        layout.authorTimeGapDp
                    } else {
                        layout.titleNextGapDp
                    }
                    if (gap > 0f) {
                        Spacer(GlanceModifier.height(gap.dp))
                    }
                    Text(
                        text = timeLabel,
                        style = bookEdgeTextStyle(BookEdgeTimeColor, layout.timeFontSp),
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Right inside page column: current page fixed top-right and total
        // page fixed bottom-right (the percentage moved outside right).
        if (layout.showCurrentPage && currentPageText != null) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.progressContentLeftDp.dp, top = layout.currentPageTopDp.dp),
            ) {
                Text(
                    text = currentPageText,
                    style = bookEdgeTextStyle(
                        BookEdgePagesColor,
                        layout.pagesCountFontSp,
                        TextAlign.Center,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.width(layout.progressContentWidthDp.dp),
                )
            }
        }
        if (layout.showTotalPage && totalPageText != null) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.progressContentLeftDp.dp, top = layout.totalPageTopDp.dp),
            ) {
                Text(
                    text = totalPageText,
                    style = bookEdgeTextStyle(
                        BookEdgePagesColor,
                        layout.pagesCountFontSp,
                        TextAlign.Center,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.width(layout.progressContentWidthDp.dp),
                )
            }
        }
        // Outside-right percentage speech bubble: the pill/caret shape is in
        // the bitmap, the bold sans-serif label is native Glance text centred
        // in the pill body.
        if (layout.showPercent && percentText.isNotEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = layout.bubbleBodyLeftDp.dp, top = layout.bubbleBodyTopDp.dp),
            ) {
                Box(
                    modifier = GlanceModifier
                        .width(layout.bubbleBodyWidthDp.dp)
                        .height(layout.bubbleBodyHeightDp.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = percentText,
                        style = TextStyle(
                            color = BookEdgeBubbleTextColor,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = layout.percentFontSp.sp,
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

private fun measureBookEdgeSerifWidthDp(
    text: String,
    fontSp: Float,
    scaledDensity: Float,
    density: Float,
): Float {
    return measureBookEdgeWidthDp(text, fontSp, scaledDensity, density, Typeface.SERIF)
}

private fun measureBookEdgeSansBoldWidthDp(
    text: String,
    fontSp: Float,
    scaledDensity: Float,
    density: Float,
): Float {
    return measureBookEdgeWidthDp(
        text,
        fontSp,
        scaledDensity,
        density,
        Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD),
    )
}

private fun measureBookEdgeWidthDp(
    text: String,
    fontSp: Float,
    scaledDensity: Float,
    density: Float,
    typeface: Typeface,
): Float {
    if (text.isEmpty()) return 0f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = fontSp * scaledDensity
    }
    return paint.measureText(text) / density.coerceAtLeast(0.1f)
}
