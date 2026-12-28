package io.github.woxakv.koreadercompanion.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookEdgeLayoutTest {

    private fun layout(
        widthDp: Float,
        heightDp: Float,
        hasAuthor: Boolean = true,
        hasTime: Boolean = true,
        hasPages: Boolean = true,
        percentTextWidthDp: Float = 16f,
        pageNumbersTextWidthDp: Float = 26f,
        progressFraction: Float = 0.67f,
        showProgress: Boolean = true,
        fontScale: Float = 1f,
    ): BookEdgeLayout = bookEdgeLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = hasAuthor,
        hasTime = hasTime,
        hasPages = hasPages,
        percentTextWidthDp = percentTextWidthDp,
        pageNumbersTextWidthDp = pageNumbersTextWidthDp,
        progressFraction = progressFraction,
        showProgress = showProgress,
        fontScale = fontScale,
    )

    private fun assertInside(label: String, inner: Float, outerStart: Float, outerEnd: Float) {
        assertTrue("$label: $inner < $outerStart", inner >= outerStart - 0.001f)
        assertTrue("$label: $inner > $outerEnd", inner <= outerEnd + 0.001f)
    }

    private fun expectedBookWidth(
        w: Float,
        bubbleFontSp: Float,
    ): Float =
        (w * BOOK_EDGE_BOOK_WIDTH_FRACTION - bookEdgeBubbleGutter(bubbleFontSp))
            .coerceAtLeast(w * 0.25f)

    private fun expectedBookLeft(
        w: Float,
        bookW: Float,
        bubbleFontSp: Float,
    ): Float =
        (w - bookW - bookEdgeBubbleGutter(bubbleFontSp)).coerceAtLeast(0f) / 2f

    private fun expectedBubbleCenter(l: BookEdgeLayout, clampedProgress: Float): Float {
        val maxTop = (l.heightDp - l.bubbleBodyHeightDp).coerceAtLeast(0f)
        val top = (l.pagesTopDp + l.pagesHeightDp * clampedProgress - l.bubbleBodyHeightDp / 2f)
            .coerceIn(0f, maxTop)
        return top + l.bubbleBodyHeightDp / 2f
    }

    private fun assertBubble(l: BookEdgeLayout, label: String = "") {
        assertTrue("$label showPercent", l.showPercent)
        assertTrue("$label body width", l.bubbleBodyWidthDp > 0f)
        assertTrue("$label body height", l.bubbleBodyHeightDp > 0f)
        assertTrue("$label body left", l.bubbleBodyLeftDp >= 0f)
        assertTrue("$label body top", l.bubbleBodyTopDp >= 0f)
        assertTrue("$label body right", l.bubbleBodyLeftDp + l.bubbleBodyWidthDp <= l.widthDp + 0.001f)
        assertTrue("$label body bottom", l.bubbleBodyTopDp + l.bubbleBodyHeightDp <= l.heightDp + 0.001f)
        assertTrue("$label apex left of body", l.bubbleApexXDp < l.bubbleBodyLeftDp)
        assertTrue("$label caret base", l.bubbleCaretBaseXDp > l.bubbleApexXDp)
        assertTrue("$label caret height", l.bubbleCaretHalfHeightDp > 0f)
        assertEquals("$label body centre", l.bubbleBodyTopDp + l.bubbleBodyHeightDp / 2f, l.bubbleCenterDp, 0.001f)
    }

    private fun assertPageNumbersInsideBubble(l: BookEdgeLayout, label: String = "", scale: Float = 1f) {
        assertTrue("$label showPageNumbers", l.showCurrentPage && l.showTotalPage)
        assertEquals(
            "$label pages line font is 0.50em of percentage",
            l.percentFontSp * BOOK_EDGE_BUBBLE_PAGES_FONT_SCALE,
            l.pagesCountFontSp,
            0.001f,
        )
        assertTrue(
            "$label pages gap inside pill",
            l.bubblePagesGapDp > 0f,
        )
        val fs = l.percentFontSp * scale
        val border = (fs * 0.05f).coerceIn(1.2f, 2f)
        val expectedHeight = fs * 1f +
            l.bubblePagesGapDp +
            l.pagesCountFontSp * 1.05f * scale +
            2f * (fs * 0.24f) +
            2f * border
        assertEquals("$label two-line pill height", expectedHeight, l.bubbleBodyHeightDp, 0.001f)
    }

    private fun assertSingleLineBubbleHeight(l: BookEdgeLayout, label: String = "", scale: Float = 1f) {
        val fs = l.percentFontSp * scale
        val border = (fs * 0.05f).coerceIn(1.2f, 2f)
        val expectedHeight = fs * 1f + 2f * (fs * 0.24f) + 2f * border
        assertEquals(label, expectedHeight, l.bubbleBodyHeightDp, 0.001f)
        assertEquals(label, 0f, l.bubblePagesGapDp, 0.001f)
    }

    private fun assertBubbleFitsCell(l: BookEdgeLayout, label: String = "") {
        assertBubble(l, label)
        assertTrue(
            "$label body inside cell width",
            l.bubbleBodyLeftDp + l.bubbleBodyWidthDp <= l.widthDp + 0.001f,
        )
        assertTrue(
            "$label body inside cell height",
            l.bubbleBodyTopDp + l.bubbleBodyHeightDp <= l.heightDp + 0.001f,
        )
        assertEquals("$label apex on pages fore-edge", l.pagesRightDp, l.bubbleApexXDp, 0.001f)
    }

    @Test
    fun `4x1 baseline geometry matches the approved proportions`() {
        val l = layout(250f, 72f, progressFraction = 0.67f)
        val fonts = bookEdgeFonts(72f)
        val bookW = expectedBookWidth(250f, fonts.percentFontSp)
        val bookLeft = expectedBookLeft(250f, bookW, fonts.percentFontSp)
        val bookH = 72f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION
        val bookTop = (72f - bookH) / 2f

        assertEquals(250f, BOOK_EDGE_BASELINE_WIDTH_DP, 0.001f)
        assertEquals(bookW, l.bookWidthDp, 0.001f)
        assertEquals(bookLeft, l.bookLeftDp, 0.001f)
        assertEquals(bookH, l.bookHeightDp, 0.001f)
        assertEquals(bookTop, l.bookTopDp, 0.001f)

        val left = bookW * 0.23f
        assertEquals(left, l.leftWidthDp, 0.001f)
        val hinge = left * 0.078f
        assertEquals(hinge, l.hingeWidthDp, 0.001f)
        assertEquals(left - hinge, l.spineWidthDp, 0.001f)
        assertEquals(bookLeft + left - hinge, l.hingeLeftDp, 0.001f)

        assertEquals(bookLeft + l.spineWidthDp * 0.07f, l.coverPanelLeftDp, 0.001f)
        assertEquals(bookTop + bookH * 0.055f, l.coverPanelTopDp, 0.001f)
        assertEquals(l.spineWidthDp * 0.875f, l.coverPanelWidthDp, 0.001f)
        assertEquals(bookH * 0.87f, l.coverPanelHeightDp, 0.001f)

        val board = bookH * 0.071f
        val overhang = bookH * 0.062f
        val lap = bookH * 0.011f
        assertEquals(board, l.boardHeightDp, 0.001f)
        assertEquals(overhang, l.overhangDp, 0.001f)
        assertEquals(lap, l.lapDp, 0.001f)
        assertEquals(bookLeft + left, l.pagesLeftDp, 0.001f)
        assertEquals(bookLeft + bookW - overhang, l.pagesRightDp, 0.001f)
        assertEquals(bookTop + board, l.pagesTopDp, 0.001f)
        assertEquals(bookTop + bookH - board, l.pagesBottomDp, 0.001f)
        assertEquals(l.pagesLeftDp - lap, l.topCoverLeftDp, 0.001f)
        assertEquals(bookLeft + bookW, l.topCoverLeftDp + l.topCoverWidthDp, 0.001f)
        assertEquals(l.pagesBottomDp, l.bottomCoverTopDp, 0.001f)

        assertTrue(fonts.titleFontSp >= 8f)
        assertTrue(fonts.authorFontSp >= 4.4f)
        assertTrue(fonts.timeFontSp >= 4.2f)
        assertEquals(10.5f, fonts.percentFontSp, 0.001f)
        assertEquals(5.25f, fonts.pagesCountFontSp, 0.001f)
        assertEquals(fonts.titleFontSp, l.titleFontSp, 0.001f)
        assertEquals(fonts.authorFontSp, l.authorFontSp, 0.001f)
        assertEquals(fonts.timeFontSp, l.timeFontSp, 0.001f)
        assertEquals(fonts.percentFontSp, l.percentFontSp, 0.001f)
        assertEquals(fonts.pagesCountFontSp, l.pagesCountFontSp, 0.001f)

        assertTrue(l.showAuthor)
        assertTrue(l.showTime)
        assertTrue(l.showCurrentPage)
        assertTrue(l.showTotalPage)
        assertTrue(l.showPercent)
        assertTrue(l.showRibbon)
        assertEquals(2, l.titleMaxLines)

        val pagesW = l.pagesWidthDp
        val pagesH = l.pagesHeightDp

        assertEquals(0.67f, l.progressFraction, 0.001f)
        assertEquals(l.pagesTopDp + pagesH * 0.67f, l.fillBottomDp, 0.001f)

        assertPageNumbersInsideBubble(l, "4x1")

        assertBubbleFitsCell(l, "4x1")
        assertEquals(l.pagesRightDp, l.bubbleApexXDp, 0.001f)
        assertEquals(l.fillBottomDp, l.bubbleCenterDp, 0.001f)
        assertInside("pages left", l.pagesLeftDp, l.bookLeftDp, l.bookLeftDp + l.bookWidthDp)
        assertInside("pages right", l.pagesRightDp, l.pagesLeftDp, l.bookLeftDp + l.bookWidthDp)
        assertTrue(l.textWidthDp > 0f)
        assertTrue(l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
        assertInside("text top", l.textTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside("text bottom", l.textTopDp + l.textBlockHeightDp, l.pagesTopDp, l.pagesBottomDp + 0.001f)
    }

    @Test
    fun `width flexes while height typography and cover scale stay fixed`() {
        val reference = layout(250f, 72f)
        listOf(110f, 180f, 250f, 500f).forEach { w ->
            val l = layout(w, 72f)
            val label = "width $w"
            assertEquals(
                label,
                expectedBookWidth(w, reference.percentFontSp),
                l.bookWidthDp,
                0.001f,
            )
            assertEquals(label, 72f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, l.bookHeightDp, 0.001f)
            assertEquals(label, (72f - l.bookHeightDp) / 2f, l.bookTopDp, 0.001f)
            assertEquals(label, reference.coverPanelHeightDp, l.coverPanelHeightDp, 0.001f)
            assertEquals(label, reference.boardHeightDp, l.boardHeightDp, 0.001f)
            assertEquals(label, reference.pagesHeightDp, l.pagesHeightDp, 0.001f)
            assertEquals(label, reference.titleFontSp, l.titleFontSp, 0.001f)
            assertEquals(label, reference.authorFontSp, l.authorFontSp, 0.001f)
            assertEquals(label, reference.timeFontSp, l.timeFontSp, 0.001f)
            assertEquals(label, reference.percentFontSp, l.percentFontSp, 0.001f)
            assertEquals(label, reference.pagesCountFontSp, l.pagesCountFontSp, 0.001f)
            assertEquals(label, reference.ribbonWidthDp, l.ribbonWidthDp, 0.001f)
            assertTrue(label, l.pagesWidthDp > 0f)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.showAuthor && l.showTime && l.showCurrentPage && l.showTotalPage)
            assertBubble(l, label)
            assertPageNumbersInsideBubble(l, label)
        }
        val narrow = layout(110f, 72f)
        val wide = layout(500f, 72f)
        assertTrue("pages flex wider", wide.pagesWidthDp > narrow.pagesWidthDp)
        assertTrue("text flexes wider", wide.textWidthDp > narrow.textWidthDp)
        assertTrue("spine capped on narrow grant", narrow.leftWidthDp <= narrow.bookWidthDp * 0.35f + 0.001f)
    }

    @Test
    fun `taller cells fill the height and scale vertical geometry while type stays width-independent`() {
        val normal = layout(250f, 72f)
        val tall = layout(250f, 109f)
        val veryTall = layout(250f, 200f)
        assertEquals(109f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, tall.bookHeightDp, 0.001f)
        assertEquals(200f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, veryTall.bookHeightDp, 0.001f)
        assertEquals((109f - tall.bookHeightDp) / 2f, tall.bookTopDp, 0.001f)
        assertEquals(109f / 2f, tall.pagesTopDp + tall.pagesHeightDp / 2f, 0.001f)
        assertEquals(tall.bookHeightDp * 0.87f, tall.coverPanelHeightDp, 0.001f)
        assertEquals(tall.bookHeightDp * 0.071f, tall.boardHeightDp, 0.001f)
        assertEquals(tall.bookHeightDp - 2f * tall.boardHeightDp, tall.pagesHeightDp, 0.001f)
        assertTrue(tall.pagesHeightDp > normal.pagesHeightDp)
        assertTrue(tall.ribbonWidthDp > normal.ribbonWidthDp)

        val tallNarrow = layout(110f, 109f)
        val tallWide = layout(500f, 109f)
        assertEquals(tall.bookHeightDp, tallNarrow.bookHeightDp, 0.001f)
        assertEquals(tall.bookHeightDp, tallWide.bookHeightDp, 0.001f)
        assertEquals(tall.titleFontSp, tallNarrow.titleFontSp, 0.001f)
        assertEquals(tall.titleFontSp, tallWide.titleFontSp, 0.001f)
        assertEquals(tall.authorFontSp, tallNarrow.authorFontSp, 0.001f)
        assertEquals(tall.percentFontSp, tallNarrow.percentFontSp, 0.001f)
        assertEquals(tall.coverPanelHeightDp, tallNarrow.coverPanelHeightDp, 0.001f)
        assertEquals(tall.coverPanelHeightDp, tallWide.coverPanelHeightDp, 0.001f)
    }

    @Test
    fun `green fill and percentage position track progress monotonically`() {
        val progressValues = listOf(0f, 0.08f, 0.25f, 0.5f, 0.67f, 0.96f, 1f)
        val layouts = progressValues.map { p -> layout(250f, 72f, progressFraction = p) }
        progressValues.forEachIndexed { index, p ->
            val l = layouts[index]
            val label = "progress=$p"
            assertEquals(label, p, l.progressFraction, 0.0001f)
            assertEquals(label, l.pagesTopDp + l.pagesHeightDp * p, l.fillBottomDp, 0.001f)
            assertBubble(l, label)
            assertEquals(label, l.pagesRightDp, l.bubbleApexXDp, 0.001f)
            val clamped = p.coerceIn(0.02f, 0.98f)
            assertEquals(label, expectedBubbleCenter(l, clamped), l.bubbleCenterDp, 0.001f)
        }
        val half = layouts[progressValues.indexOf(0.5f)]
        assertEquals(half.fillBottomDp, half.bubbleCenterDp, 0.001f)
        layouts.zipWithNext { a, b ->
            assertTrue(b.bubbleCenterDp >= a.bubbleCenterDp - 0.001f)
        }
        assertTrue(layouts.last().bubbleCenterDp > layouts.first().bubbleCenterDp)
        assertEquals(0f, layout(250f, 72f, progressFraction = -0.5f).progressFraction, 0.001f)
        assertEquals(1f, layout(250f, 72f, progressFraction = 1.7f).progressFraction, 0.001f)
    }

    @Test
    fun `mihon no author and no time omits lines and uses freed height`() {
        val l = layout(250f, 72f, hasAuthor = false, hasTime = false)
        assertFalse(l.showAuthor)
        assertFalse(l.showTime)
        assertTrue(l.showCurrentPage)
        assertTrue(l.showTotalPage)
        assertEquals(0f, l.titleNextGapDp, 0.001f)
        assertEquals(0f, l.authorTimeGapDp, 0.001f)
        assertEquals(2, l.titleMaxLines)
        val titleBlock = 2f * l.titleFontSp * BOOK_EDGE_TITLE_LINE_HEIGHT_FACTOR
        assertEquals(titleBlock, l.textBlockHeightDp, 0.001f)
        assertEquals(l.pagesTopDp + (l.pagesHeightDp - titleBlock) / 2f, l.textTopDp, 0.001f)
    }

    @Test
    fun `no total pages hides the bubble page numbers line but keeps percentage and ribbon`() {
        val withPages = layout(250f, 72f, hasPages = true)
        val withoutPages = layout(250f, 72f, hasPages = false)
        assertTrue(withPages.showCurrentPage && withPages.showTotalPage)
        assertFalse(withoutPages.showCurrentPage)
        assertFalse(withoutPages.showTotalPage)
        assertTrue(withoutPages.showPercent)
        assertTrue(withoutPages.showRibbon)
        assertTrue(withoutPages.showAuthor)
        assertSingleLineBubbleHeight(withoutPages, "no pages")
        assertTrue(withoutPages.bubbleBodyHeightDp < withPages.bubbleBodyHeightDp)
        assertTrue(withoutPages.textWidthDp >= withPages.textWidthDp)
        assertBubble(withoutPages, "no pages")
        assertEquals(withPages.bubbleCenterDp, withoutPages.bubbleCenterDp, 0.001f)
    }

    @Test
    fun `empty state hides ribbon and progress and gives text the full page width`() {
        val normal = layout(250f, 72f)
        val empty = layout(
            250f,
            72f,
            hasAuthor = false,
            hasTime = false,
            hasPages = false,
            progressFraction = 0f,
            showProgress = false,
        )
        assertFalse(empty.showRibbon)
        assertFalse(empty.showPercent)
        assertFalse(empty.showCurrentPage)
        assertFalse(empty.showTotalPage)
        assertEquals(0f, empty.bubblePagesGapDp, 0.001f)
        assertEquals(0f, empty.progressFraction, 0.001f)
        assertEquals(empty.pagesTopDp, empty.fillBottomDp, 0.001f)
        assertTrue(empty.textWidthDp > normal.textWidthDp)
        assertTrue(empty.textLeftDp >= empty.pagesLeftDp)
        assertTrue(empty.textLeftDp + empty.textWidthDp <= empty.pagesRightDp + 0.001f)
        assertTrue(empty.textBlockHeightDp <= empty.pagesHeightDp + 0.001f)
        assertEquals(0f, empty.bubbleBodyWidthDp, 0.001f)
    }

    @Test
    fun `ribbon sits at the fore-edge after the text inside the pages`() {
        listOf(250f to 72f, 500f to 72f, 180f to 40f, 110f to 72f).forEach { (w, h) ->
            val l = layout(w, h)
            val label = "${w}x$h"
            val pagesW = l.pagesWidthDp
            val pagesH = l.pagesHeightDp
            val referenceH = pagesH * 0.45f
            val referenceW = referenceH * 0.72f
            val gap = pagesH * 0.046f
            val below = l.pagesBottomDp - l.fillBottomDp
            val expectedH = minOf(referenceH, if (below > gap) below - gap else below)
            assertEquals(label, referenceW, l.ribbonWidthDp, 0.001f)
            assertEquals(label, l.fillBottomDp, l.ribbonTopDp, 0.001f)
            assertEquals(label, expectedH, l.ribbonHeightDp, 0.001f)
            assertTrue(label, l.showRibbon)
            assertTrue(label, l.ribbonHeightDp > 0f)
            assertEquals(
                label,
                l.pagesRightDp - pagesW * 0.010f,
                l.ribbonLeftDp + l.ribbonWidthDp,
                0.001f,
            )
            assertTrue(label, l.ribbonLeftDp >= l.pagesLeftDp)
            assertTrue(label, l.ribbonLeftDp + l.ribbonWidthDp <= l.pagesRightDp + 0.001f)
            assertTrue(label, l.textLeftDp + l.textWidthDp <= l.ribbonLeftDp + 0.001f)
            assertPageNumbersInsideBubble(l, label)
        }
    }

    @Test
    fun `ribbon top edge aligns exactly with the green fill boundary at all progress values`() {
        listOf(0f, 0.08f, 0.22f, 0.5f, 0.67f, 0.96f, 0.999f, 1f).forEach { progress ->
            val l = layout(250f, 72f, progressFraction = progress)
            val label = "progress=$progress"
            val pagesH = l.pagesHeightDp
            val referenceH = pagesH * 0.45f
            val gap = pagesH * 0.046f
            val below = l.pagesBottomDp - l.fillBottomDp
            val expectedH = minOf(referenceH, if (below > gap) below - gap else below)
            assertEquals(label, l.pagesTopDp + pagesH * progress, l.fillBottomDp, 0.001f)
            assertEquals(label, l.fillBottomDp, l.ribbonTopDp, 0.001f)
            assertEquals(label, l.ribbonWidthDp, referenceH * 0.72f, 0.001f)
            assertEquals(label, expectedH, l.ribbonHeightDp, 0.001f)
            assertTrue(label, l.ribbonTopDp + l.ribbonHeightDp <= l.pagesBottomDp + 0.001f)
            if (progress >= 0.999f) {
                assertTrue(label, l.ribbonHeightDp < 1f)
                assertFalse(label, l.showRibbon)
            } else {
                assertTrue(label, l.showRibbon)
            }
        }
    }

    @Test
    fun `nil-width and 1x1 grants stay finite and positive`() {
        listOf(1f to 1f, 72f to 72f, 110f to 40f, 500f to 300f).forEach { (w, h) ->
            val l = layout(w, h)
            val label = "${w}x$h"
            assertTrue(label, l.bookWidthDp > 0f)
            assertTrue(label, l.bookHeightDp > 0f)
            assertTrue(label, l.pagesWidthDp > 0f)
            assertTrue(label, l.pagesHeightDp > 0f)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.titleMaxLines in 1..2)
            assertTrue(label, l.titleFontSp > 0f)
            assertTrue(label, l.percentFontSp > 0f)
            assertTrue(label, l.bubblePagesGapDp.isFinite())
            assertTrue(label, l.bubbleCenterDp.isFinite())
            assertTrue(label, l.bubbleBodyWidthDp.isFinite())
            assertTrue(label, l.bubbleBodyLeftDp >= 0f)
            assertTrue(label, l.bubbleBodyTopDp >= 0f)
            if (l.bubbleBodyWidthDp <= l.widthDp) {
                assertTrue(label, l.bubbleBodyLeftDp + l.bubbleBodyWidthDp <= l.widthDp + 0.001f)
            }
        }
    }

    @Test
    fun `fonts scale with cell height and are unchanged by width`() {
        val base = bookEdgeFonts(72f)
        assertTrue(base.titleFontSp >= 8f)
        assertTrue(base.authorFontSp >= 4.4f)
        assertTrue(base.timeFontSp >= 4.2f)
        assertEquals(10.5f, base.percentFontSp, 0.001f)
        assertEquals(5.25f, base.pagesCountFontSp, 0.001f)

        val tallFonts = bookEdgeFonts(109f)
        val tallScale = 1f + (109f / 72f - 1f) * BOOK_EDGE_HEIGHT_FONT_GAIN
        assertEquals(9.6f, base.titleFontSp, 0.001f)
        assertEquals(6.3f, base.timeFontSp, 0.001f)
        assertEquals(
            (base.titleFontSp * tallScale).coerceAtMost(24f * BOOK_EDGE_TITLE_FONT_SCALE),
            tallFonts.titleFontSp,
            0.001f,
        )
        assertEquals((base.authorFontSp * tallScale).coerceAtMost(13f), tallFonts.authorFontSp, 0.001f)
        assertEquals(
            (base.timeFontSp * tallScale).coerceAtMost(11f * BOOK_EDGE_TIME_FONT_SCALE),
            tallFonts.timeFontSp,
            0.001f,
        )
        val bubbleScale = 109f / 72f
        assertEquals(
            (base.percentFontSp * bubbleScale).coerceAtMost(BOOK_EDGE_BUBBLE_FONT_MAX_SP),
            tallFonts.percentFontSp,
            0.001f,
        )
        assertTrue(tallFonts.percentFontSp < tallFonts.titleFontSp)
        assertTrue(tallFonts.percentFontSp < (base.percentFontSp * tallScale))
        assertEquals(tallFonts.percentFontSp * BOOK_EDGE_BUBBLE_PAGES_FONT_SCALE, tallFonts.pagesCountFontSp, 0.001f)
        assertTrue(tallFonts.titleFontSp > base.titleFontSp)
        assertTrue(tallFonts.authorFontSp > base.authorFontSp)
        assertTrue(tallFonts.timeFontSp > base.timeFontSp)
        assertTrue(tallFonts.percentFontSp > base.percentFontSp)
        assertTrue(tallFonts.pagesCountFontSp > base.pagesCountFontSp)

        val tallNarrow = layout(110f, 109f)
        val tallWide = layout(500f, 109f)
        assertEquals(tallFonts.titleFontSp, tallNarrow.titleFontSp, 0.001f)
        assertEquals(tallFonts.titleFontSp, tallWide.titleFontSp, 0.001f)
        assertEquals(tallFonts.authorFontSp, tallWide.authorFontSp, 0.001f)
        assertEquals(tallFonts.timeFontSp, tallWide.timeFontSp, 0.001f)
        assertEquals(tallFonts.percentFontSp, tallWide.percentFontSp, 0.001f)
        assertEquals(tallFonts.pagesCountFontSp, tallWide.pagesCountFontSp, 0.001f)
    }

    @Test
    fun `page numbers fit inside the bubble for short and four digit ranges`() {
        val l = layout(
            250f,
            109f,
            percentTextWidthDp = 26f,
            pageNumbersTextWidthDp = 27f,
        )
        assertBubbleFitsCell(l, "412 615")
        assertPageNumbersInsideBubble(l, "412 615")
        assertTrue(l.bubbleBodyWidthDp >= 27f)
        assertTrue(l.textWidthDp > 0f)
        assertTrue(l.textLeftDp + l.textWidthDp <= l.ribbonLeftDp + 0.001f)

        val midRange = layout(
            250f,
            109f,
            percentTextWidthDp = 26f,
            pageNumbersTextWidthDp = 24f,
        )
        assertBubbleFitsCell(midRange, "193 391")
        assertPageNumbersInsideBubble(midRange, "193 391")

        val fourDigit = layout(
            250f,
            109f,
            percentTextWidthDp = 26f,
            pageNumbersTextWidthDp = 35f,
        )
        assertBubbleFitsCell(fourDigit, "four digit numbers")
        assertPageNumbersInsideBubble(fourDigit, "four digit numbers")
        assertTrue(fourDigit.bubbleBodyWidthDp >= 35f)
        val veryWide = layout(
            250f,
            109f,
            percentTextWidthDp = 26f,
            pageNumbersTextWidthDp = 40f,
        )
        assertBubbleFitsCell(veryWide, "very wide numbers")
        assertTrue(veryWide.bubbleBodyWidthDp >= 40f)

        val bubble = layout(250f, 109f, percentTextWidthDp = 34f)
        assertTrue(bubble.bubbleBodyWidthDp > 34f)
        assertTrue(bubble.bubbleBodyLeftDp + bubble.bubbleBodyWidthDp <= bubble.widthDp + 0.001f)
    }

    @Test
    fun `larger system font scale reduces title lines so text still fits`() {
        val normal = layout(180f, 72f)
        val large = layout(180f, 72f, fontScale = 1.3f)
        assertTrue(large.titleMaxLines <= normal.titleMaxLines)
        assertTrue(large.textBlockHeightDp <= large.pagesHeightDp + 0.001f)
        assertTrue(large.textTopDp >= large.pagesTopDp - 0.001f)
        assertBubble(large, "large font")
    }

    @Test
    fun `percent label strips Read suffix and trims`() {
        assertEquals("67%", bookEdgePercentLabel("67% Read"))
        assertEquals("100%", bookEdgePercentLabel("100% Read"))
        assertEquals("0%", bookEdgePercentLabel("0% Read"))
        assertEquals("67%", bookEdgePercentLabel("67%"))
        assertEquals("67%", bookEdgePercentLabel(" 67% Read "))
    }

    @Test
    fun `time left label matches the compact 7h 33m left form`() {
        assertEquals("7h 33m left", bookEdgeTimeLabel("7h 33m remaining"))
        assertEquals("45m left", bookEdgeTimeLabel("45m remaining"))
        assertEquals("12h 45m left", bookEdgeTimeLabel("12h 45m remaining"))
        assertEquals("7h 33m left", bookEdgeTimeLabel(" 7h 33m remaining "))
        assertEquals("custom", bookEdgeTimeLabel("custom"))
        assertNull(bookEdgeTimeLabel(null))
        assertNull(bookEdgeTimeLabel("   "))
    }

    @Test
    fun `author label is tracked uppercase with word gaps kept`() {
        val label = bookEdgeAuthorLabel("Patrick Rothfuss")
        assertNotNull(label)
        assertEquals("P\u200AA\u200AT\u200AR\u200AI\u200AC\u200AK R\u200AO\u200AT\u200AH\u200AF\u200AU\u200AS\u200AS", label)
        assertEquals("A", bookEdgeAuthorLabel("a"))
        assertEquals("A\u200AB", bookEdgeAuthorLabel("ab"))
        assertEquals("A B", bookEdgeAuthorLabel("a b"))
        assertNull(bookEdgeAuthorLabel(null))
        assertNull(bookEdgeAuthorLabel("  "))
        assertEquals("A B C", bookEdgeAuthorLabel("A B C"))
    }

    @Test
    fun `page number labels are single numbers and hidden when total is unknown`() {
        assertEquals("412", bookEdgePageNumberLabel(412, 615))
        assertEquals("615", bookEdgePageNumberLabel(615, 615))
        assertEquals("0", bookEdgePageNumberLabel(0, 10))
        assertEquals("0", bookEdgePageNumberLabel(-3, 10))
        assertNull(bookEdgePageNumberLabel(5, 0))
        assertNull(bookEdgePageNumberLabel(5, -1))
    }
}
