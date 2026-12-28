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
 * - 70% flip rule (owner-approved): below [BOOK_EDGE_BOOKMARK_FLIP_THRESHOLD]
 *   the ribbon hangs DOWN from the green/cream fill boundary and shrinks to
 *   fit the remaining cream space, exactly as before (page number hidden when
 *   its ribbon body no longer fits it). At/above 70% the ribbon FLIPS: its
 *   bottom edge sits on the fill boundary and it extends UPWARD into the
 *   green filled area at full reference length (`45% pagesH`), with the
 *   V-notch at the top. The gold page number stays upright/centred and is
 *   visible from 70% through 100% (no hidden stub); the ribbon stays plain
 *   dark green with no gold trim/hairlines/rule.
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
/** Owner-approved flip threshold: at/above 70% the ribbon flips upward. */
internal const val BOOK_EDGE_BOOKMARK_FLIP_THRESHOLD = 0.70f
/** Flipped ribbon V-notch depth from the top edge (inverted notch). */
internal const val BOOK_EDGE_BOOKMARK_FLIPPED_NOTCH_FRACTION = 0.28f
/** Flipped ribbon number box padding (top / bottom of the flipped ribbon). */
internal const val BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_TOP_PAD_FRACTION = 0.20f
internal const val BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_BOTTOM_PAD_FRACTION = 0.08f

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

    // Ribbon: fore-edge, Option A width with a fit-for-text minimum. Below 70%
    // it hangs DOWN from the green fill boundary (height rule unchanged from
    // Book Edge); at/above 70% it FLIPS so its bottom edge sits on the fill
    // boundary and it extends UPWARD at full reference length.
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
    val ribbonFlipped = showProgress && progress >= BOOK_EDGE_BOOKMARK_FLIP_THRESHOLD
    val ribbonH: Float
    val ribbonTop: Float
    if (ribbonFlipped) {
        // At/above 70% the ribbon overlaps the green filled area: bottom edge
        // on the fill boundary, full-length upward (no shrink/stub).
        ribbonH = referenceRibbonH.coerceAtLeast(0f)
        ribbonTop = fillBottom - ribbonH
    } else {
        val belowBoundary = (pagesBottom - fillBottom).coerceAtLeast(0f)
        val availableBelow = if (belowBoundary > ribbonBottomGap) {
            belowBoundary - ribbonBottomGap
        } else {
            belowBoundary
        }
        ribbonH = min(referenceRibbonH, availableBelow).coerceAtLeast(0f)
        ribbonTop = fillBottom
    }
    val showRibbon = showProgress && ribbonH >= 1f

    // Page number centred horizontally on the ribbon and vertically in the
    // usable ribbon body. Hanging (below 70%): Option A padding-bottom 22%,
    // small top padding ~.14em above the bottom V-notch. Flipped (>=70%):
    // top padding 20% / bottom padding 8% of ribbon height (inverted V-notch
    // at the top), number stays upright.
    val numberTopPad: Float
    val numberBottomPad: Float
    if (ribbonFlipped) {
        numberTopPad = ribbonH * BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_TOP_PAD_FRACTION
        numberBottomPad = ribbonH * BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_BOTTOM_PAD_FRACTION
    } else {
        numberTopPad = pageNumberFontSp * scale *
            BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM
        numberBottomPad = ribbonH * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_BOTTOM_PAD_FRACTION
    }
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
        ribbonFlipped = ribbonFlipped,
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
