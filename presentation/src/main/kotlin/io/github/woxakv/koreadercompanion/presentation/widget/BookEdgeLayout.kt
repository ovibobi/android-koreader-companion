package io.github.woxakv.koreadercompanion.presentation.widget

import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import java.util.Locale
import kotlin.math.floor
import kotlin.math.min

/**
 * Pure layout / sizing / typography and label logic for the Book Edge widget
 * (owner-approved Variant A mockup:
 * `.cache/book-edge-concept/pixel-perfect/variants-a-css/variant-a.html`).
 *
 * The approved HTML/CSS is the visual source of truth. On the web the book is
 * sized as `width: min(92vw, 1660px)` and `height: clamp(160px, 46vh, 420px)`
 * inside a presentation frame; those pixel clamps are for a 1737x440 / 880x440
 * desktop viewport, not dp for a home-screen widget cell. The proportions of
 * every element (spine / hinge / cover panel / covers / pages / ribbon /
 * columns / fonts) are translated directly from the CSS container-query and
 * percentage values:
 *
 * - Book: 92% of the widget width minus the right bubble gutter, centered
 *   horizontally; height is 95% of
 *   the widget height, capped so the book never gets chunkier than the 880x440
 *   mock's 4:1 aspect (bookH <= bookW / 4). At 4x1 (250x72 dp) this is the
 *   mock's ~230x57.5 dp book; at the 266x109 dp box Pixel Launcher grants on
 *   the test emulator the book stays 4:1 and is vertically centered, matching
 *   the transparent mock whose book is only 46vh tall inside its frame.
 * - Left section: width = min(15.8% of book width, 106% of book height)
 *   (the CSS clamp lower/upper pixel bounds do not apply at widget scale).
 *   Hinge = 7.8% of the left section (min 1.5 dp), spine = remainder.
 *   Cover-art panel = inset 5.5% top / 5.5% right / 7.5% bottom / 7% left.
 * - Right part: hard-cover boards = 7.1% of book height, fore-edge overhang =
 *   6.2%, board lap under the hinge = 1.1%. Pages fill the space between the
 *   boards up to `bookRight - overhang` (straight fore-edge).
 * - Fonts mirror `clamp(..., min(cqw, cqh), ...)` as a min of the width and
 *   height proportional terms, with small legibility floors for Android's
 *   serif (`Noto Serif`) at 3x1 / 40 dp floor; 2x1 uses a compact policy.
 * - Pages layout mirrors the HTML flex row:
 *   `page-text (flex: 1)` | `ribbon (height 45% pagesH, aspect .72)` |
 *   `inside-progress (content-sized)`, with the same percentage paddings and
 *   gaps. The ribbon therefore sits between the text and progress columns, as
 *   in the approved HTML (it is not progress-positioned there: tests at 8%,
 *   67% and 100% keep it in the same slot).
 * - Owner follow-up (bubble pass): the percentage moved outside the pages,
 *   right of the book, as a small white speech bubble with a black border,
 *   bold black sans-serif text and a left-pointing caret touching the pages'
 *   fore-edge. The book is narrowed slightly to reserve the right gutter
 *   (`bubbleFont * 4.25 + 14dp`, as the approved bubble mock). The bubble is
 *   vertically centred on the green/cream fill boundary, clamped to 2%..98%
 *   of the pages height (it may overlap the top/bottom cover boards near the
 *   extremes and is kept inside the widget box). The inside right column now
 *   only holds the fixed current/total page numbers.
 * - Owner follow-up (progress pass): the green page fill now starts at the top
 *   of the page block and fills down to `progressFraction * pagesHeight`
 *   (cream below, with the dark boundary line between), instead of the fixed
 *   55.3% split in the original mock. The large percentage rides that fill
 *   boundary vertically, clamped to a safe travel zone between the current
 *   page number fixed at the top-right of the pages and the total page number
 *   fixed at the bottom-right (the compact v9 edge-bar arrangement, moved
 *   into the right side of the page block). The old combined "current /
 *   total" line under the percentage is gone.
 * - Missing author/time/pages are omitted (Mihon etc.); 2x1 (< 150 dp wide)
 *   is a compact policy (title + percentage + ribbon, omitting author, time
 *   and page numbers), matching the concept README's 2x1 compact table.
 * - Empty state (`showProgress = false`) hides ribbon and progress column so
 *   the setup message can use the full page width.
 * - Per-instance resize mode ([BookEdgeResizeMode], saved per appWidgetId and
 *   chosen in the widget's own configuration Activity):
 *   [BookEdgeResizeMode.KEEP_ASPECT_RATIO] is the original behaviour above.
 *   [BookEdgeResizeMode.WIDTH_ONLY] freezes the vertical scale, typography,
 *   spine/cover panel, boards, pages height and ribbon to what Keep aspect
 *   ratio produces at the instance's baseline width ([resizeBaselineWidthDp],
 *   captured when Width only is selected or first rendered) for the current
 *   granted cell height, while the book width, boards, pages width and text
 *   column flex with the granted widget width; the book stays centred both
 *   ways. At the same cell size where the baseline was captured the two modes
 *   are identical in height and scale; when the width changes Width only keeps
 *   that height/scale and only the width flexes. Taller/shorter cells keep the
 *   keep-aspect height cap behaviour evaluated at the baseline width.
 *
 * All values are dp / sp; bitmap density is chosen separately in
 * [bookEdgeBitmapSize].
 */

internal const val BOOK_EDGE_BOOK_WIDTH_FRACTION = 0.92f
internal const val BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION = 0.95f
/** Book width / height floor: the 880x440 mock's book is 810x202 (4:1). */
internal const val BOOK_EDGE_MIN_BOOK_ASPECT = 4f
internal const val BOOK_EDGE_COMPACT_MAX_WIDTH_DP = 150f
internal const val BOOK_EDGE_TITLE_LINE_HEIGHT_FACTOR = 1.34f
internal const val BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR = 1.35f
internal const val BOOK_EDGE_MAX_TITLE_LINES = 2
internal const val BOOK_EDGE_AUTHOR_TRACKING = "\u200A" // hair space ≈ letter-spacing .16em
internal const val BOOK_EDGE_BUBBLE_FONT_WIDTH_FRACTION = 0.024f
internal const val BOOK_EDGE_BUBBLE_FONT_HEIGHT_FRACTION = 0.058f
internal const val BOOK_EDGE_BUBBLE_FONT_MIN_SP = 10.5f
internal const val BOOK_EDGE_BUBBLE_COMPACT_FONT_MIN_SP = 10f
internal const val BOOK_EDGE_BUBBLE_FONT_MAX_SP = 30f
internal data class BookEdgeFonts(
    val titleFontSp: Float,
    val authorFontSp: Float,
    val timeFontSp: Float,
    val percentFontSp: Float,
    val pagesCountFontSp: Float,
    val compact: Boolean,
)

internal data class BookEdgeLayout(
    val widthDp: Float,
    val heightDp: Float,
    val resizeMode: BookEdgeResizeMode,
    val resizeBaselineWidthDp: Float,
    val bookLeftDp: Float,
    val bookTopDp: Float,
    val bookWidthDp: Float,
    val bookHeightDp: Float,
    val leftWidthDp: Float,
    val spineWidthDp: Float,
    val hingeLeftDp: Float,
    val hingeWidthDp: Float,
    val coverPanelLeftDp: Float,
    val coverPanelTopDp: Float,
    val coverPanelWidthDp: Float,
    val coverPanelHeightDp: Float,
    val boardHeightDp: Float,
    val overhangDp: Float,
    val lapDp: Float,
    val pagesLeftDp: Float,
    val pagesTopDp: Float,
    val pagesWidthDp: Float,
    val pagesHeightDp: Float,
    val pagesRightDp: Float,
    val pagesBottomDp: Float,
    val topCoverLeftDp: Float,
    val topCoverWidthDp: Float,
    val bottomCoverTopDp: Float,
    val ribbonLeftDp: Float,
    val ribbonTopDp: Float,
    val ribbonWidthDp: Float,
    val ribbonHeightDp: Float,
    val showRibbon: Boolean,
    val textLeftDp: Float,
    val textTopDp: Float,
    val textWidthDp: Float,
    val textBlockHeightDp: Float,
    val titleFontSp: Float,
    val authorFontSp: Float,
    val timeFontSp: Float,
    val percentFontSp: Float,
    val pagesCountFontSp: Float,
    val titleMaxLines: Int,
    val showAuthor: Boolean,
    val showTime: Boolean,
    val showCurrentPage: Boolean,
    val showTotalPage: Boolean,
    val showPercent: Boolean,
    val compact: Boolean,
    val titleNextGapDp: Float,
    val authorTimeGapDp: Float,
    val progressColumnLeftDp: Float,
    val progressColumnWidthDp: Float,
    val progressContentLeftDp: Float,
    val progressContentWidthDp: Float,
    val progressFraction: Float,
    val fillBottomDp: Float,
    val bubbleBodyLeftDp: Float,
    val bubbleBodyTopDp: Float,
    val bubbleBodyWidthDp: Float,
    val bubbleBodyHeightDp: Float,
    val bubbleApexXDp: Float,
    val bubbleCaretBaseXDp: Float,
    val bubbleCaretHalfHeightDp: Float,
    val bubbleCenterDp: Float,
    val bubbleBorderWidthDp: Float,
    val currentPageTopDp: Float,
    val totalPageTopDp: Float,
    val pageNumberLineHeightDp: Float,
)

/**
 * Font sizes derived from the CSS container-query terms
 * `min(cqw, cqh)` (width and height percentages of the pages container),
 * with legibility floors/caps for Android sp. Geometry is independent of the
 * progress column content width, so callers can call this first, measure the
 * percentage / page-number strings with Paint, then call [bookEdgeLayout].
 */
internal fun bookEdgeFonts(
    widthDp: Float,
    heightDp: Float,
    resizeMode: BookEdgeResizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO,
    resizeBaselineWidthDp: Float = widthDp,
): BookEdgeFonts {
    if (resizeMode == BookEdgeResizeMode.WIDTH_ONLY) {
        // Match Keep aspect ratio's typography at the baseline width / actual
        // cell height so the two modes are identical at the same size where
        // Width only was chosen; resizing width leaves these fonts fixed.
        return bookEdgeKeepAspectFonts(
            resizeBaselineWidthDp.coerceAtLeast(1f),
            heightDp,
        )
    }
    return bookEdgeKeepAspectFonts(widthDp, heightDp)
}

private fun bookEdgeKeepAspectFonts(widthDp: Float, heightDp: Float): BookEdgeFonts {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)
    val compact = w < BOOK_EDGE_COMPACT_MAX_WIDTH_DP
    val rawPercent = min(
        w * BOOK_EDGE_BUBBLE_FONT_WIDTH_FRACTION,
        h * BOOK_EDGE_BUBBLE_FONT_HEIGHT_FRACTION,
    )
    val percentFontSp = maxOf(
        rawPercent,
        if (compact) BOOK_EDGE_BUBBLE_COMPACT_FONT_MIN_SP else BOOK_EDGE_BUBBLE_FONT_MIN_SP,
    ).coerceAtMost(BOOK_EDGE_BUBBLE_FONT_MAX_SP)
    val bookW = bookEdgeBookWidth(w, percentFontSp)
    val bookH = keepAspectBookHeight(w * BOOK_EDGE_BOOK_WIDTH_FRACTION, h)
    val leftW = keepAspectLeftWidth(bookW, bookH)
    val pagesW = (bookW - leftW - bookH * 0.062f).coerceAtLeast(1f)
    val pagesH = (bookH - 2f * bookH * 0.071f).coerceAtLeast(1f)

    val rawTitle = min(pagesW * 0.046f, pagesH * 0.311f)
    val rawAuthor = min(pagesW * 0.0275f, pagesH * 0.176f)
    val rawTime = min(pagesW * 0.0235f, pagesH * 0.150f)
    val rawPagesCount = min(pagesW * 0.0335f, pagesH * 0.213f)

    return BookEdgeFonts(
        titleFontSp = maxOf(rawTitle, if (compact) 7f else 8f).coerceAtMost(24f),
        authorFontSp = maxOf(rawAuthor, 4.4f).coerceAtMost(13f),
        timeFontSp = maxOf(rawTime, 4.2f).coerceAtMost(11f),
        percentFontSp = percentFontSp,
        pagesCountFontSp = maxOf(rawPagesCount, 5.2f).coerceAtMost(16f),
        compact = compact,
    )
}

/** Right gutter reserved for the outside percentage bubble (mock formula). */
internal fun bookEdgeBubbleGutter(fontSp: Float): Float = fontSp * 4.25f + 14f

private fun bookEdgeBookWidth(widthDp: Float, bubbleFontSp: Float): Float =
    (widthDp * BOOK_EDGE_BOOK_WIDTH_FRACTION - bookEdgeBubbleGutter(bubbleFontSp))
        .coerceAtLeast(widthDp * 0.25f)

private fun keepAspectBookHeight(bookWidthDp: Float, heightDp: Float): Float =
    min(heightDp * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, bookWidthDp / BOOK_EDGE_MIN_BOOK_ASPECT)

private fun keepAspectLeftWidth(bookWidthDp: Float, bookHeightDp: Float): Float =
    min(bookWidthDp * 0.158f, bookHeightDp * 1.06f).coerceAtMost(bookWidthDp * 0.35f)

private fun keepAspectHingeWidth(leftWidthDp: Float): Float =
    (leftWidthDp * 0.078f)
        .coerceAtLeast(min(1.5f, leftWidthDp * 0.25f))
        .coerceAtMost(leftWidthDp * 0.25f)

internal fun bookEdgeLayout(
    widthDp: Float,
    heightDp: Float,
    hasAuthor: Boolean,
    hasTime: Boolean,
    hasPages: Boolean,
    percentTextWidthDp: Float,
    currentPageTextWidthDp: Float,
    totalPageTextWidthDp: Float,
    progressFraction: Float,
    showProgress: Boolean = true,
    fontScale: Float = 1f,
    resizeMode: BookEdgeResizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO,
    resizeBaselineWidthDp: Float = widthDp,
): BookEdgeLayout {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)
    val baselineW = if (resizeMode == BookEdgeResizeMode.WIDTH_ONLY) {
        resizeBaselineWidthDp.coerceAtLeast(1f)
    } else {
        w
    }
    val fonts = bookEdgeFonts(w, h, resizeMode, baselineW)
    // Glance Text sizes are in sp and grow with the system font scale, while
    // layout coordinates are dp. Fold fontScale into the vertical line-box
    // estimates so the height-derived title line clamp and vertical centring
    // stay accurate when the user has a larger system font.
    val scale = fontScale.coerceIn(0.5f, 3f)

    // Vertical/base geometry is computed from Keep aspect ratio at the
    // baseline width for the current granted height. For KEEP_ASPECT_RATIO the
    // baseline is the actual width; for WIDTH_ONLY the baseline width is fixed
    // and only the horizontal book/pages/text extents use actual `w`.
    val baseBookW = baselineW * BOOK_EDGE_BOOK_WIDTH_FRACTION
    val bookH = keepAspectBookHeight(baseBookW, h)
    val bookW = bookEdgeBookWidth(w, fonts.percentFontSp)
    val baselineBookW = bookEdgeBookWidth(baselineW, fonts.percentFontSp)
    // Width only keeps the baseline cover/spine width while the book flexes,
    // except when the granted width is so narrow that the gutter leaves less
    // than the normal 35% cap for the left section.
    val leftW = keepAspectLeftWidth(baselineBookW, bookH).coerceAtMost(bookW * 0.35f)
    val bookLeft = (w - bookW) / 2f
    val bookTop = (h - bookH) / 2f

    val hingeW = keepAspectHingeWidth(leftW)
    val spineW = (leftW - hingeW).coerceAtLeast(0f)
    val hingeLeft = bookLeft + spineW

    // Cover-art panel: `.cover-art { inset: 5.5% 5.5% 7.5% 7% }` relative to
    // the leather-spine box (top/bottom % of spine height, left/right % of
    // spine width).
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
    val showPercent = showProgress
    val showPageNumbers = showProgress && !fonts.compact && hasPages
    val showCurrentPage = showPageNumbers
    val showTotalPage = showPageNumbers
    val showAuthor = !fonts.compact && hasAuthor
    val showTime = !fonts.compact && hasTime

    // Inside progress column: content-sized (measured percentage and current /
    // total page numbers) plus 1% left / 3.2% right padding, capped at 45% of
    // the page width so a narrow grant still leaves room for the text column.
    val progressPadLeft = pagesW * 0.01f
    val progressPadRight = pagesW * 0.032f
    val pageNumberMaxWidth = if (showPageNumbers) {
        maxOf(
            currentPageTextWidthDp.coerceAtLeast(0f),
            totalPageTextWidthDp.coerceAtLeast(0f),
        )
    } else {
        0f
    }
    val progressContent = pageNumberMaxWidth
    val progressColW = if (showProgress) {
        val maxCol = (pagesW * 0.45f).coerceAtLeast(1f)
        (progressContent + progressPadLeft + progressPadRight).coerceIn(1f, maxCol)
    } else {
        0f
    }
    val progressColLeft = pagesRight - progressColW
    val progressContentLeft = progressColLeft + progressPadLeft
    val progressContentWidth = (progressColW - progressPadLeft - progressPadRight).coerceAtLeast(1f)

    // Green fill boundary (shared by the pages renderer and ribbon).
    val fillBottom = pagesTop + pagesH * progress

    // Ribbon: flex item between the page text and progress column. Its top
    // edge sits exactly on the green fill boundary (owner bug fix) and it
    // hangs down into the cream area. Height shrinks to fit the cream space
    // when progress is high (keeping the reference width so it stays visible
    // as a marker even at 96%).
    val referenceRibbonH = pagesH * 0.45f
    val referenceRibbonW = referenceRibbonH * 0.72f
    val ribbonMarginLeft = pagesW * 0.012f
    val ribbonMarginRight = pagesW * 0.024f
    // Vertical gap under the ribbon (original CSS 1.2% of pages width ≈ 4.6%
    // of pages height at the reference); height-based so it stays fixed in
    // Width only mode when pages width flexes.
    val ribbonBottomGap = pagesH * 0.046f
    val ribbonRight = progressColLeft - if (showPercent) ribbonMarginRight else 0f
    val ribbonLeft = if (showProgress) ribbonRight - referenceRibbonW else 0f
    val belowBoundary = (pagesBottom - fillBottom).coerceAtLeast(0f)
    val availableBelow = if (belowBoundary > ribbonBottomGap) {
        belowBoundary - ribbonBottomGap
    } else {
        belowBoundary
    }
    val ribbonH = min(referenceRibbonH, availableBelow).coerceAtLeast(0f)
    val ribbonW = referenceRibbonW
    val ribbonTop = fillBottom
    val showRibbon = showProgress && ribbonH >= 1f

    val pageTextBoxWidth = (if (showProgress) {
        pagesW - ribbonMarginLeft - ribbonW - ribbonMarginRight - progressColW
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
    val gapAfterTitle = if (showAuthor || showTime) lineGap else 0f
    val gapAfterAuthor = if (showAuthor && showTime) lineGap else 0f
    val detailsH = (if (showAuthor) authorBoxH else 0f) +
        gapAfterTitle +
        gapAfterAuthor +
        (if (showTime) timeLineH else 0f)
    val fitLines = if (titleLineH <= 0f) {
        1
    } else {
        floor(((pagesH - detailsH).coerceAtLeast(0f)) / titleLineH).toInt()
    }
    val titleMaxLines = fitLines.coerceIn(1, BOOK_EDGE_MAX_TITLE_LINES)
    val textBlockH = titleMaxLines * titleLineH + detailsH
    val textTop = pagesTop + ((pagesH - textBlockH) / 2f).coerceAtLeast(0f)

    // Owner follow-up: green fill grows from the top of the pages with
    // progress; the percentage now sits outside right in a white speech
    // bubble whose caret points at the pages fore-edge and whose centre rides
    // the fill boundary (clamped 2%..98% of the pages height).
    val numberLineH = fonts.pagesCountFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR * scale
    val cornerPad = (pagesH * 0.03f).coerceIn(0.8f, 5f)
    val currentPageTop = pagesTop + cornerPad
    val totalPageTop = (pagesBottom - cornerPad - numberLineH).coerceAtLeast(currentPageTop)

    val bubbleFs = fonts.percentFontSp * scale
    val bubbleBorder = (bubbleFs * 0.05f).coerceIn(1.2f, 2f)
    val bubblePadH = bubbleFs * 0.46f
    val bubblePadV = bubbleFs * 0.16f
    val bubbleLineH = bubbleFs * 1.05f
    val bubbleBodyH = if (showPercent) bubbleLineH + 2f * bubblePadV + 2f * bubbleBorder else 0f
    val bubbleBodyW = if (showPercent) {
        percentTextWidthDp.coerceAtLeast(0f) + 2f * bubblePadH + 2f * bubbleBorder
    } else {
        0f
    }
    val bubbleCaretW = if (showPercent) bubbleFs * 0.58f else 0f
    val bubbleCaretHalfH = if (showPercent) bubbleFs * 0.42f else 0f
    val bubbleCaretInset = (bubbleBodyH * 0.10f).coerceIn(1f, 2f)
    val rawBubbleCenter = pagesTop + pagesH * progress.coerceIn(0.02f, 0.98f)
    val bubbleTop = if (showPercent) {
        (rawBubbleCenter - bubbleBodyH / 2f).coerceIn(0f, (h - bubbleBodyH).coerceAtLeast(0f))
    } else {
        0f
    }
    val bubbleDesiredLeft = pagesRight + bubbleCaretW - bubbleCaretInset
    val bubbleMaxLeft = (w - bubbleBodyW - 1f).coerceAtLeast(0f)
    val bubbleBodyLeft = if (showPercent) {
        min(bubbleDesiredLeft, bubbleMaxLeft).coerceAtLeast(0f)
    } else {
        0f
    }
    val bubbleApexX = if (showPercent) {
        (bubbleBodyLeft - bubbleCaretW + bubbleCaretInset).coerceAtLeast(0f)
    } else {
        0f
    }
    val bubbleCaretBaseX = if (showPercent) bubbleApexX + bubbleCaretW else 0f
    val bubbleCenter = if (showPercent) bubbleTop + bubbleBodyH / 2f else pagesTop + pagesH / 2f

    return BookEdgeLayout(
        widthDp = w,
        heightDp = h,
        resizeMode = resizeMode,
        resizeBaselineWidthDp = baselineW,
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
        percentFontSp = fonts.percentFontSp,
        pagesCountFontSp = fonts.pagesCountFontSp,
        titleMaxLines = titleMaxLines,
        showAuthor = showAuthor,
        showTime = showTime,
        showCurrentPage = showCurrentPage,
        showTotalPage = showTotalPage,
        showPercent = showPercent,
        compact = fonts.compact,
        titleNextGapDp = gapAfterTitle,
        authorTimeGapDp = gapAfterAuthor,
        progressColumnLeftDp = progressColLeft,
        progressColumnWidthDp = progressColW,
        progressContentLeftDp = progressContentLeft,
        progressContentWidthDp = progressContentWidth,
        progressFraction = progress,
        fillBottomDp = fillBottom,
        bubbleBodyLeftDp = bubbleBodyLeft,
        bubbleBodyTopDp = bubbleTop,
        bubbleBodyWidthDp = bubbleBodyW,
        bubbleBodyHeightDp = bubbleBodyH,
        bubbleApexXDp = bubbleApexX,
        bubbleCaretBaseXDp = bubbleCaretBaseX,
        bubbleCaretHalfHeightDp = bubbleCaretHalfH,
        bubbleCenterDp = bubbleCenter,
        bubbleBorderWidthDp = bubbleBorder,
        currentPageTopDp = currentPageTop,
        totalPageTopDp = totalPageTop,
        pageNumberLineHeightDp = numberLineH,
    )
}

/** "67% Read" -> "67%" (CurrentBookUiMapper already rounds the percentage). */
internal fun bookEdgePercentLabel(percentLabel: String): String =
    percentLabel.trim().removeSuffix(" Read").trim()

/** "7h 33m remaining" -> "7h 33m left"; blank/null -> null. */
internal fun bookEdgeTimeLabel(timeRemainingLabel: String?): String? =
    timeRemainingLabel?.trim()?.takeIf { it.isNotEmpty() }?.let(::compactTimeRemainingLabel)

/**
 * Author rendered as tracked caps: the mock uses `text-transform: uppercase`
 * and `letter-spacing: .16em`. Glance TextStyle has no letter-spacing, so the
 * tracking is approximated with U+200A hair spaces between letters (spaces
 * between words stay ordinary spaces).
 */
internal fun bookEdgeAuthorLabel(author: String?): String? {
    val trimmed = author?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val upper = trimmed.uppercase(Locale.ROOT)
    return buildString {
        upper.forEachIndexed { index, c ->
            append(c)
            if (c != ' ' && index < upper.lastIndex && upper[index + 1] != ' ') {
                append(BOOK_EDGE_AUTHOR_TRACKING)
            }
        }
    }
}

/**
 * Single page number ("412" or "615") shown in the top-right / bottom-right
 * corners; null when the book has no page count (unknown total).
 */
internal fun bookEdgePageNumberLabel(page: Int, totalPages: Int): String? =
    if (totalPages > 0) page.coerceAtLeast(0).toString() else null
