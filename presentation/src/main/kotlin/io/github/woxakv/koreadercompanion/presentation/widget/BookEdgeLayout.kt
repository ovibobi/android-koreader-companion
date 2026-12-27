package io.github.woxakv.koreadercompanion.presentation.widget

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
 * - Book: fills the granted cell minus the small 1% breathing space, the
 *   bottom/top 2% margin and the right bubble gutter. Height scales with the
 *   granted cell height; width flexes with the granted width while height,
 *   typography, cover/spine, boards, pages height, ribbon and bubble scale
 *   stay tied to the granted height (baseline width
 *   [BOOK_EDGE_BASELINE_WIDTH_DP] for type/cover scale).
 * - Left section: width = min(15.8% of book width, 106% of book height)
 *   (the CSS clamp lower/upper pixel bounds do not apply at widget scale).
 *   Hinge = 7.8% of the left section (min 1.5 dp), spine = remainder.
 *   Cover-art panel = inset 5.5% top / 5.5% right / 7.5% bottom / 7% left.
 * - Right part: hard-cover boards = 7.1% of book height, fore-edge overhang =
 *   6.2%, board lap under the hinge = 1.1%. Pages fill the space between the
 *   boards up to `bookRight - overhang` (straight fore-edge).
 * - Fonts mirror `clamp(..., min(cqw, cqh), ...)` as a min of the width and
 *   height proportional terms at the fixed 4x1 baseline, with small
 *   legibility floors for Android's serif (`Noto Serif`).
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
 *   (`bubbleFont * 3.6 + 3dp`, enough for the 3-digit percentage pill and
 *   caret). The bubble is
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
 * - Missing author/time/pages are omitted (Mihon etc.).
 * - Empty state (`showProgress = false`) hides ribbon and progress column so
 *   the setup message can use the full page width.
 *
 * All values are dp / sp; bitmap density is chosen separately in
 * [bookEdgeBitmapSize].
 */

internal const val BOOK_EDGE_BOOK_WIDTH_FRACTION = 0.99f
internal const val BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION = 0.98f
/** Designed default 4x1 reference cell for type/cover proportions. */
internal const val BOOK_EDGE_BASELINE_WIDTH_DP = 250f
internal const val BOOK_EDGE_BASELINE_HEIGHT_DP = 72f
/** Extra typography growth per dp of height above the 4x1 reference. */
internal const val BOOK_EDGE_HEIGHT_FONT_GAIN = 1.75f
internal const val BOOK_EDGE_TITLE_LINE_HEIGHT_FACTOR = 1.34f
internal const val BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR = 1.35f
internal const val BOOK_EDGE_MAX_TITLE_LINES = 2
internal const val BOOK_EDGE_AUTHOR_TRACKING = "\u200A" // hair space ≈ letter-spacing .16em
internal const val BOOK_EDGE_BUBBLE_FONT_WIDTH_FRACTION = 0.024f
internal const val BOOK_EDGE_BUBBLE_FONT_HEIGHT_FRACTION = 0.058f
internal const val BOOK_EDGE_BUBBLE_FONT_MIN_SP = 10.5f
/** Keep the outside percentage pill compact/small like the approved mock. */
internal const val BOOK_EDGE_BUBBLE_FONT_MAX_SP = 13f
internal data class BookEdgeFonts(
    val titleFontSp: Float,
    val authorFontSp: Float,
    val timeFontSp: Float,
    val percentFontSp: Float,
    val pagesCountFontSp: Float,
)

internal data class BookEdgeLayout(
    val widthDp: Float,
    val heightDp: Float,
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
 * Typography proportional to the granted cell height, derived from the 4x1
 * reference proportions at 250x72 dp. Resizing width leaves these sizes
 * unchanged; taller cells scale them up proportionally. The outside
 * percentage bubble is deliberately decoupled from the boosted title/detail
 * scale and uses the smaller pre-boost height scale. Geometry is independent
 * of the progress column content width, so callers can call this first,
 * measure the percentage / page-number strings with Paint, then call
 * [bookEdgeLayout].
 */
internal fun bookEdgeFonts(heightDp: Float): BookEdgeFonts {
    val height = heightDp.coerceAtLeast(1f)
    val heightScale = 1f +
        (height / BOOK_EDGE_BASELINE_HEIGHT_DP - 1f) *
        BOOK_EDGE_HEIGHT_FONT_GAIN
    val bubbleScale = height / BOOK_EDGE_BASELINE_HEIGHT_DP
    val basePercent = BOOK_EDGE_BUBBLE_FONT_MIN_SP
    val baselineBookW = bookEdgeBookWidth(BOOK_EDGE_BASELINE_WIDTH_DP, basePercent)
    val bookH = BOOK_EDGE_BASELINE_HEIGHT_DP * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION
    val leftW = bookEdgeLeftWidth(baselineBookW, bookH)
    val pagesW = (baselineBookW - leftW - bookH * 0.062f).coerceAtLeast(1f)
    val pagesH = (bookH - 2f * bookH * 0.071f).coerceAtLeast(1f)

    val rawTitle = min(pagesW * 0.046f, pagesH * 0.311f)
    val rawAuthor = min(pagesW * 0.0275f, pagesH * 0.176f)
    val rawTime = min(pagesW * 0.0235f, pagesH * 0.150f)
    val rawPagesCount = min(pagesW * 0.0335f, pagesH * 0.213f)
    val baseTitle = maxOf(rawTitle, 8f).coerceAtMost(24f)
    val baseAuthor = maxOf(rawAuthor, 4.4f).coerceAtMost(13f)
    val baseTime = maxOf(rawTime, 4.2f).coerceAtMost(11f)
    val basePagesCount = maxOf(rawPagesCount, 5.2f).coerceAtMost(16f)

    return BookEdgeFonts(
        titleFontSp = (baseTitle * heightScale).coerceIn(8f, 24f),
        authorFontSp = (baseAuthor * heightScale).coerceIn(4.4f, 13f),
        timeFontSp = (baseTime * heightScale).coerceIn(4.2f, 11f),
        percentFontSp = (basePercent * bubbleScale).coerceIn(
            BOOK_EDGE_BUBBLE_FONT_MIN_SP,
            BOOK_EDGE_BUBBLE_FONT_MAX_SP,
        ),
        pagesCountFontSp = (basePagesCount * heightScale).coerceIn(5.2f, 16f),
    )
}

/** Right gutter reserved for the outside percentage bubble. */
internal fun bookEdgeBubbleGutter(fontSp: Float): Float = fontSp * 3.4f

private fun bookEdgeBookWidth(widthDp: Float, bubbleFontSp: Float): Float =
    (widthDp * BOOK_EDGE_BOOK_WIDTH_FRACTION - bookEdgeBubbleGutter(bubbleFontSp))
        .coerceAtLeast(widthDp * 0.25f)

private fun bookEdgeLeftWidth(bookWidthDp: Float, bookHeightDp: Float): Float =
    min(bookWidthDp * 0.158f, bookHeightDp * 1.06f).coerceAtMost(bookWidthDp * 0.35f)

private fun bookEdgeHingeWidth(leftWidthDp: Float): Float =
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
): BookEdgeLayout {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)
    val fonts = bookEdgeFonts(h)
    // Glance Text sizes are in sp and grow with the system font scale, while
    // layout coordinates are dp. Fold fontScale into the vertical line-box
    // estimates so the height-derived title line clamp and vertical centring
    // stay accurate when the user has a larger system font.
    val scale = fontScale.coerceIn(0.5f, 3f)

    // Height and vertical geometry fill the granted cell height; only the
    // horizontal book, pages and text extents flex with the granted width.
    val bookW = bookEdgeBookWidth(w, fonts.percentFontSp)
    val baselineBookW = bookEdgeBookWidth(BOOK_EDGE_BASELINE_WIDTH_DP, fonts.percentFontSp)
    val bookH = h * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION
    // Keep the baseline cover/spine width while the book flexes, except when
    // the granted width is so narrow that the gutter leaves less than the
    // normal 35% cap for the left section.
    val leftW = bookEdgeLeftWidth(baselineBookW, bookH).coerceAtMost(bookW * 0.35f)
    val bookLeft = (w - bookW - bookEdgeBubbleGutter(fonts.percentFontSp))
        .coerceAtLeast(0f) / 2f
    val bookTop = (h - bookH) / 2f

    val hingeW = bookEdgeHingeWidth(leftW)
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
    val showPageNumbers = showProgress && hasPages
    val showCurrentPage = showPageNumbers
    val showTotalPage = showPageNumbers
    val showAuthor = hasAuthor
    val showTime = hasTime

    // Inside progress column: content-sized (measured current/total page
    // numbers plus a small safety cushion so Glance never ellipsizes them)
    // and 1% left / 3.2% right padding, capped at 55% of the page width so a
    // narrow grant still leaves the text column usable.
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
    val pageNumberSlack = if (showPageNumbers) {
        maxOf(2f, pageNumberMaxWidth * 0.12f)
    } else {
        0f
    }
    val progressContent = pageNumberMaxWidth + pageNumberSlack
    val progressColW = if (showProgress) {
        val maxCol = (pagesW * 0.55f).coerceAtLeast(1f)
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
    val ribbonMarginLeft = pagesW * 0.006f
    val ribbonMarginRight = pagesW * 0.010f
    // Vertical gap under the ribbon (original CSS 1.2% of pages width ≈ 4.6%
    // of pages height at the reference); height-based so it stays fixed in
    // When pages width flexes.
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
    val bubbleTextSlack = if (showPercent) {
        maxOf(1.5f, percentTextWidthDp.coerceAtLeast(0f) * 0.08f)
    } else {
        0f
    }
    val bubbleBodyW = if (showPercent) {
        percentTextWidthDp.coerceAtLeast(0f) + bubbleTextSlack +
            2f * bubblePadH + 2f * bubbleBorder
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
