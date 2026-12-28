package io.github.woxakv.koreadercompanion.presentation.widget

import kotlin.math.floor
import kotlin.math.min

/**
 * Pure layout / sizing / typography logic for the NEW separate Book Edge
 * Bookmark Glance widget (owner request: "just gold colour for the page
 * numbers, leave the rest as it was, no gold accents").
 *
 * This widget is a variant of the current Book Edge design and reuses the
 * same vertical geometry, left artwork panel, hard covers, pages, title
 * (1.2x) / author / time-left (1.5x) typography, green fill, transparent
 * background and width-only height behaviour. Only these visual changes are
 * applied here (the existing Book Edge widget/layout/renderer/content files
 * are left untouched):
 *
 * - The outside percentage speech bubble is gone, and the right bubble gutter
 *   with it: the book fills the full granted cell width (99% width, 0.5%
 *   margin each side) instead of reserving space for the bubble.
 * - Only the current page number is shown, centred on the dark-green ribbon
 *   bookmark at the fore-edge. There are no total pages and no outside page
 *   numbers, and the ribbon itself stays plain dark green (no gold trim, side
 *   hairlines, rule or other gold accents - see [BookEdgeBookmarkRenderer]).
 * - The ribbon is slightly widened per Option A (34dp at the 108.8dp reference
 *   cell height instead of ~29.6dp, i.e. `1.147` times the Book Edge ribbon
 *   width) and, if needed, widened further so the current page text fits
 *   horizontally with small padding (3-4 digit pages fit at reference scale;
 *   width still scales with height and flexes with the granted width).
 * - The gold serif page number is ~11.2sp at the 108.8dp reference cell
 *   height (down from rough Option A's 14sp) and follows the same
 *   height-derived typography scale as the title/author/time, with the same
 *   5.2..16 sp floors/ceilings as Book Edge's old page-number font. It is a
 *   native Glance Text overlay (see [BookEdgeBookmarkWidgetContent]); the
 *   bitmap renderer never bakes the number into the ribbon.
 * - Near-100% stub rule: the ribbon height still follows Book Edge's rule
 *   (`min(45% pagesH, available cream space below the fill boundary)`), so at
 *   very high progress it shrinks to a stub. The page number is hidden
 *   (`showPageNumber = false`) whenever the ribbon's usable body above the
 *   V-notch cannot fit the number line vertically (or the measured number
 *   does not fit the ribbon width). The ribbon itself remains rendered while
 *   `showRibbon` is true, so the high-progress state matches Book Edge.
 * - Empty state (`showProgress = false`) hides the ribbon/number and gives the
 *   setup message the full pages width, exactly like Book Edge.
 */
internal const val BOOK_EDGE_BOOKMARK_REFERENCE_HEIGHT_DP = 108.8f
/** Option A refined: smaller gold serif number (11.2dp at the reference cell). */
internal const val BOOK_EDGE_BOOKMARK_PAGE_FONT_REFERENCE_SP = 11.2f
internal const val BOOK_EDGE_BOOKMARK_PAGE_FONT_MIN_SP = 5.2f
internal const val BOOK_EDGE_BOOKMARK_PAGE_FONT_MAX_SP = 16f
/** Option A ribbon width: 34dp vs Book Edge's ~29.64dp at the 108.8dp reference. */
internal const val BOOK_EDGE_BOOKMARK_RIBBON_WIDTH_FACTOR = 1.147f
internal const val BOOK_EDGE_BOOKMARK_RIBBON_TEXT_HORIZONTAL_PAD_EM = 0.35f
internal const val BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM = 0.14f
internal const val BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_BOTTOM_PAD_FRACTION = 0.22f
internal const val BOOK_EDGE_BOOKMARK_MAX_RIBBON_WIDTH_FRACTION_OF_PAGES = 0.55f
/** Gold accent tone reused from Book Edge's hinge / embossed icon palette. */
internal const val BOOK_EDGE_BOOKMARK_PAGE_COLOR_ARGB = 0xFFF0DA9E

private val BOOK_EDGE_BOOKMARK_REFERENCE_HEIGHT_SCALE =
    1f +
        (BOOK_EDGE_BOOKMARK_REFERENCE_HEIGHT_DP / BOOK_EDGE_BASELINE_HEIGHT_DP - 1f) *
        BOOK_EDGE_HEIGHT_FONT_GAIN

/**
 * Result of the Book Edge Bookmark layout: the base [BookEdgeLayout] used by
 * the shared Book Edge renderer (with bubble fields zeroed / `showPercent =
 * false`) plus the ribbon-centred page-number geometry.
 */
internal data class BookEdgeBookmarkLayout(
    val book: BookEdgeLayout,
    val pageNumberFontSp: Float,
    val showPageNumber: Boolean,
    val pageNumberLeftDp: Float,
    val pageNumberTopDp: Float,
    val pageNumberWidthDp: Float,
    val pageNumberHeightDp: Float,
)

/**
 * Page-number font derived from the granted cell height so it matches the
 * reference 11.2sp at 108.8dp height and scales with the rest of the Book Edge
 * typography (width-independent, 5.2..16 sp bounds like Book Edge's former
 * page-number font).
 */
internal fun bookEdgeBookmarkPageFontSp(heightDp: Float): Float {
    val height = heightDp.coerceAtLeast(1f)
    val heightScale = 1f +
        (height / BOOK_EDGE_BASELINE_HEIGHT_DP - 1f) * BOOK_EDGE_HEIGHT_FONT_GAIN
    val base = BOOK_EDGE_BOOKMARK_PAGE_FONT_REFERENCE_SP /
        BOOK_EDGE_BOOKMARK_REFERENCE_HEIGHT_SCALE
    return (base * heightScale).coerceIn(
        BOOK_EDGE_BOOKMARK_PAGE_FONT_MIN_SP,
        BOOK_EDGE_BOOKMARK_PAGE_FONT_MAX_SP,
    )
}

internal fun bookEdgeBookmarkLayout(
    widthDp: Float,
    heightDp: Float,
    hasAuthor: Boolean,
    hasTime: Boolean,
    hasPages: Boolean,
    pageNumberTextWidthDp: Float,
    progressFraction: Float,
    showProgress: Boolean = true,
    fontScale: Float = 1f,
): BookEdgeBookmarkLayout {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)
    val fonts = bookEdgeFonts(h)
    val pageNumberFontSp = bookEdgeBookmarkPageFontSp(h)
    val scale = fontScale.coerceIn(0.5f, 3f)

    // Full-cell width geometry: no bubble gutter, book fills 99% of the cell.
    val bookW = (w * BOOK_EDGE_BOOK_WIDTH_FRACTION).coerceAtLeast(w * 0.25f)
    val bookH = h * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION
    val bookLeft = (w - bookW).coerceAtLeast(0f) / 2f
    val bookTop = (h - bookH) / 2f

    // Keep the same baseline left/artwork panel width as Book Edge at this cell
    // height (the 23% baseline proportion, capped at 35% of the book width).
    // Book Edge derives its baseline width from the same height-scaled bubble
    // font; reuse that exact value so the cover/spine stay visually identical.
    val baselineBookW = (BOOK_EDGE_BASELINE_WIDTH_DP * BOOK_EDGE_BOOK_WIDTH_FRACTION -
        bookEdgeBubbleGutter(fonts.percentFontSp))
        .coerceAtLeast(BOOK_EDGE_BASELINE_WIDTH_DP * 0.25f)
    val leftW = min(
        baselineBookW * 0.23f,
        bookH * 1.06f,
    ).coerceAtMost(bookW * 0.35f)
    val hingeW = (leftW * 0.078f)
        .coerceAtLeast(min(1.5f, leftW * 0.25f))
        .coerceAtMost(leftW * 0.25f)
    val spineW = (leftW - hingeW).coerceAtLeast(0f)
    val hingeLeft = bookLeft + spineW

    val coverPanelLeft = bookLeft + spineW * 0.07f
    val coverPanelTop = bookTop + bookH * 0.055f
    val coverPanelWidth = (spineW * (1f - 0.07f - 0.055f)).coerceAtLeast(0f)
    val coverPanelHeight = (bookH * (1f - 0.055f - 0.075f)).coerceAtLeast(0f)

    val boardH = bookH * 0.071f
    val overhang = bookH * 0.062f
    val lap = bookH * 0.011f

    val pagesLeft = bookLeft + leftW
    val pagesRight = bookLeft + bookW - overhang
    val pagesTop = bookTop + boardH
    val pagesBottom = bookTop + bookH - boardH
    val pagesW = (pagesRight - pagesLeft).coerceAtLeast(1f)
    val pagesH = (pagesBottom - pagesTop).coerceAtLeast(1f)

    val topCoverLeft = pagesLeft - lap
    val topCoverWidth = (bookLeft + bookW - topCoverLeft).coerceAtLeast(1f)
    val bottomCoverTop = bookTop + bookH - boardH

    val progress = if (showProgress) progressFraction.coerceIn(0f, 1f) else 0f
    val fillBottom = pagesTop + pagesH * progress

    // Ribbon: fore-edge, top on the green fill boundary, Option A width with a
    // fit-for-text minimum. Height rule is unchanged from Book Edge.
    val referenceRibbonH = pagesH * 0.45f
    val optionARibbonW = referenceRibbonH * 0.72f * BOOK_EDGE_BOOKMARK_RIBBON_WIDTH_FACTOR
    val ribbonMarginLeft = pagesW * 0.006f
    val ribbonMarginRight = pagesW * 0.010f
    val ribbonBottomGap = pagesH * 0.046f
    val pageNumberTextPad = pageNumberFontSp * scale *
        BOOK_EDGE_BOOKMARK_RIBBON_TEXT_HORIZONTAL_PAD_EM
    val maxRibbonW = pagesW * BOOK_EDGE_BOOKMARK_MAX_RIBBON_WIDTH_FRACTION_OF_PAGES
    val showPageNumberCandidate = showProgress && hasPages
    val desiredRibbonW = if (showPageNumberCandidate) {
        maxOf(
            optionARibbonW,
            pageNumberTextWidthDp.coerceAtLeast(0f) + 2f * pageNumberTextPad,
        )
    } else {
        optionARibbonW
    }
    val ribbonW = desiredRibbonW.coerceAtMost(maxRibbonW)
    val ribbonRight = pagesRight - if (showProgress) ribbonMarginRight else 0f
    val ribbonLeft = if (showProgress) ribbonRight - ribbonW else 0f
    val belowBoundary = (pagesBottom - fillBottom).coerceAtLeast(0f)
    val availableBelow = if (belowBoundary > ribbonBottomGap) {
        belowBoundary - ribbonBottomGap
    } else {
        belowBoundary
    }
    val ribbonH = min(referenceRibbonH, availableBelow).coerceAtLeast(0f)
    val ribbonTop = fillBottom
    val showRibbon = showProgress && ribbonH >= 1f

    // Page number centred horizontally on the ribbon and vertically in the
    // usable ribbon body above the V-notch (Option A: padding-bottom 22%,
    // small top padding ~.14em, so it sits quietly above the notch).
    val numberTopPad = pageNumberFontSp * scale *
        BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM
    val numberBottomPad = ribbonH * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_BOTTOM_PAD_FRACTION
    val numberBoxHeight = (ribbonH - numberTopPad - numberBottomPad).coerceAtLeast(0f)
    val numberLineHeight = pageNumberFontSp * scale * 1.05f
    val numberFitsWidth = pageNumberTextWidthDp.coerceAtLeast(0f) <=
        (ribbonW - 2f * pageNumberTextPad).coerceAtLeast(0f) + 0.001f
    val showPageNumber = showRibbon &&
        showPageNumberCandidate &&
        numberFitsWidth &&
        numberBoxHeight >= numberLineHeight

    val pageTextBoxWidth = (if (showProgress) {
        pagesW - ribbonMarginLeft - ribbonW - ribbonMarginRight
    } else {
        pagesW
    }).coerceAtLeast(1f)
    val textPadLeft = pageTextBoxWidth * 0.065f
    val textPadRight = pageTextBoxWidth * 0.02f
    val textLeft = pagesLeft + textPadLeft
    val textWidth = (pageTextBoxWidth - textPadLeft - textPadRight).coerceAtLeast(1f)

    val titleLineH = fonts.titleFontSp * BOOK_EDGE_TITLE_LINE_HEIGHT_FACTOR * scale
    val authorLineH = fonts.authorFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR * scale
    val authorPadTop = pagesH * 0.007f
    val authorBoxH = authorLineH + authorPadTop
    val timeLineH = fonts.timeFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR * scale
    val lineGap = (pagesH * 0.013f).coerceIn(1f, 8f)
    val gapAfterTitle = if (hasAuthor || hasTime) lineGap else 0f
    val gapAfterAuthor = if (hasAuthor && hasTime) lineGap else 0f
    val detailsH = (if (hasAuthor) authorBoxH else 0f) +
        gapAfterTitle +
        gapAfterAuthor +
        (if (hasTime) timeLineH else 0f)
    val fitLines = if (titleLineH <= 0f) {
        1
    } else {
        floor(((pagesH - detailsH).coerceAtLeast(0f)) / titleLineH).toInt()
    }
    val titleMaxLines = fitLines.coerceIn(1, BOOK_EDGE_MAX_TITLE_LINES)
    val textBlockH = titleMaxLines * titleLineH + detailsH
    val textTop = pagesTop + ((pagesH - textBlockH) / 2f).coerceAtLeast(0f)

    val book = BookEdgeLayout(
        widthDp = w,
        heightDp = h,
        bookLeftDp = bookLeft,
        bookTopDp = bookTop,
        bookWidthDp = bookW,
        bookHeightDp = bookH,
        leftWidthDp = leftW,
        spineWidthDp = spineW,
        hingeLeftDp = hingeLeft,
        hingeWidthDp = hingeW,
        coverPanelLeftDp = coverPanelLeft,
        coverPanelTopDp = coverPanelTop,
        coverPanelWidthDp = coverPanelWidth,
        coverPanelHeightDp = coverPanelHeight,
        boardHeightDp = boardH,
        overhangDp = overhang,
        lapDp = lap,
        pagesLeftDp = pagesLeft,
        pagesTopDp = pagesTop,
        pagesWidthDp = pagesW,
        pagesHeightDp = pagesH,
        pagesRightDp = pagesRight,
        pagesBottomDp = pagesBottom,
        topCoverLeftDp = topCoverLeft,
        topCoverWidthDp = topCoverWidth,
        bottomCoverTopDp = bottomCoverTop,
        ribbonLeftDp = ribbonLeft,
        ribbonTopDp = ribbonTop,
        ribbonWidthDp = ribbonW,
        ribbonHeightDp = ribbonH,
        showRibbon = showRibbon,
        textLeftDp = textLeft,
        textTopDp = textTop,
        textWidthDp = textWidth,
        textBlockHeightDp = textBlockH,
        titleFontSp = fonts.titleFontSp,
        authorFontSp = fonts.authorFontSp,
        timeFontSp = fonts.timeFontSp,
        percentFontSp = 0f,
        pagesCountFontSp = pageNumberFontSp,
        titleMaxLines = titleMaxLines,
        showAuthor = hasAuthor,
        showTime = hasTime,
        showCurrentPage = showPageNumber,
        showTotalPage = false,
        showPercent = false,
        titleNextGapDp = gapAfterTitle,
        authorTimeGapDp = gapAfterAuthor,
        progressFraction = progress,
        fillBottomDp = fillBottom,
        bubbleBodyLeftDp = 0f,
        bubbleBodyTopDp = 0f,
        bubbleBodyWidthDp = 0f,
        bubbleBodyHeightDp = 0f,
        bubbleApexXDp = 0f,
        bubbleCaretBaseXDp = 0f,
        bubbleCaretHalfHeightDp = 0f,
        bubbleCenterDp = 0f,
        bubbleBorderWidthDp = 0f,
        bubblePagesGapDp = 0f,
    )

    return BookEdgeBookmarkLayout(
        book = book,
        pageNumberFontSp = pageNumberFontSp,
        showPageNumber = showPageNumber,
        pageNumberLeftDp = if (showRibbon) ribbonLeft else 0f,
        pageNumberTopDp = if (showRibbon) ribbonTop + numberTopPad else 0f,
        pageNumberWidthDp = if (showRibbon) ribbonW else 0f,
        pageNumberHeightDp = if (showRibbon) numberBoxHeight else 0f,
    )
}
