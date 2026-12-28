package io.github.woxakv.koreadercompanion.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookEdgeBookmarkLayoutTest {

    private fun layout(
        widthDp: Float,
        heightDp: Float,
        hasAuthor: Boolean = true,
        hasTime: Boolean = true,
        hasPages: Boolean = true,
        pageNumberTextWidthDp: Float = 16f,
        progressFraction: Float = 0.67f,
        showProgress: Boolean = true,
        fontScale: Float = 1f,
    ): BookEdgeBookmarkLayout = bookEdgeBookmarkLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = hasAuthor,
        hasTime = hasTime,
        hasPages = hasPages,
        pageNumberTextWidthDp = pageNumberTextWidthDp,
        progressFraction = progressFraction,
        showProgress = showProgress,
        fontScale = fontScale,
    )

    private fun existingLayout(
        widthDp: Float,
        heightDp: Float,
        progressFraction: Float = 0.67f,
        fontScale: Float = 1f,
    ): BookEdgeLayout = bookEdgeLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = true,
        hasTime = true,
        hasPages = true,
        percentTextWidthDp = 16f,
        pageNumbersTextWidthDp = 26f,
        progressFraction = progressFraction,
        fontScale = fontScale,
    )

    private fun assertInside(label: String, inner: Float, outerStart: Float, outerEnd: Float) {
        assertTrue("$label: $inner < $outerStart", inner >= outerStart - 0.001f)
        assertTrue("$label: $inner > $outerEnd", inner <= outerEnd + 0.001f)
    }

    @Test
    fun `full-cell width geometry removes bubble gutter while vertical geometry matches Book Edge`() {
        listOf(250f to 72f, 260.8f to 108.8f).forEach { (w, h) ->
            val l = layout(w, h)
            val book = l.book
            val old = existingLayout(w, h)
            val label = "${w}x$h"

            assertEquals(label, w, book.widthDp, 0.001f)
            assertEquals(label, h, book.heightDp, 0.001f)
            assertEquals(label, w * BOOK_EDGE_BOOK_WIDTH_FRACTION, book.bookWidthDp, 0.001f)
            assertEquals(label, (w - book.bookWidthDp) / 2f, book.bookLeftDp, 0.001f)
            assertEquals(label, book.bookLeftDp, w * 0.005f, 0.001f)
            assertEquals(label, w * 0.995f, book.bookLeftDp + book.bookWidthDp, 0.001f)
            assertTrue(label, book.bookWidthDp > old.bookWidthDp)

            // Left artwork panel, hard covers and page block height stay
            // identical to Book Edge at the same cell height.
            assertEquals(label, old.leftWidthDp, book.leftWidthDp, 0.001f)
            assertEquals(label, old.hingeWidthDp, book.hingeWidthDp, 0.001f)
            assertEquals(label, old.spineWidthDp, book.spineWidthDp, 0.001f)
            assertEquals(label, old.coverPanelHeightDp, book.coverPanelHeightDp, 0.001f)
            assertEquals(label, old.coverPanelWidthDp, book.coverPanelWidthDp, 0.001f)
            assertEquals(label, old.boardHeightDp, book.boardHeightDp, 0.001f)
            assertEquals(label, old.overhangDp, book.overhangDp, 0.001f)
            assertEquals(label, old.pagesTopDp, book.pagesTopDp, 0.001f)
            assertEquals(label, old.pagesBottomDp, book.pagesBottomDp, 0.001f)
            assertEquals(label, old.pagesHeightDp, book.pagesHeightDp, 0.001f)
            assertEquals(label, old.bookTopDp, book.bookTopDp, 0.001f)
            assertEquals(label, old.bookHeightDp, book.bookHeightDp, 0.001f)
            assertEquals(label, old.titleFontSp, book.titleFontSp, 0.001f)
            assertEquals(label, old.authorFontSp, book.authorFontSp, 0.001f)
            assertEquals(label, old.timeFontSp, book.timeFontSp, 0.001f)
            assertTrue(label, book.pagesWidthDp > old.pagesWidthDp)
            assertEquals(label, book.bookLeftDp + book.bookWidthDp - book.overhangDp, book.pagesRightDp, 0.001f)
            assertInside(label + " pages", book.pagesRightDp, book.pagesLeftDp, book.bookLeftDp + book.bookWidthDp)
        }
    }

    @Test
    fun `bubble and total page overlays are removed from the Book Edge layout`() {
        val l = layout(250f, 72f)
        val book = l.book
        assertFalse(book.showPercent)
        assertFalse(book.showTotalPage)
        assertTrue(l.showPageNumber)
        assertTrue(book.showCurrentPage)
        assertEquals(0f, book.percentFontSp, 0.001f)
        assertEquals(0f, book.bubbleBodyLeftDp, 0.001f)
        assertEquals(0f, book.bubbleBodyTopDp, 0.001f)
        assertEquals(0f, book.bubbleBodyWidthDp, 0.001f)
        assertEquals(0f, book.bubbleBodyHeightDp, 0.001f)
        assertEquals(0f, book.bubbleApexXDp, 0.001f)
        assertEquals(0f, book.bubbleCaretBaseXDp, 0.001f)
        assertEquals(0f, book.bubbleCaretHalfHeightDp, 0.001f)
        assertEquals(0f, book.bubbleBorderWidthDp, 0.001f)
        assertEquals(0f, book.bubblePagesGapDp, 0.001f)
        assertEquals(0f, book.bubbleCenterDp, 0.001f)
        // Title/author/time text uses the full-cell pages block up to the ribbon.
        assertTrue(book.textWidthDp > 0f)
        assertTrue(book.textLeftDp + book.textWidthDp <= book.ribbonLeftDp + 0.001f)
    }

    @Test
    fun `page number font is 11_2sp at the 108_8dp reference and scales with height only`() {
        val reference = bookEdgeBookmarkPageFontSp(108.8f)
        assertEquals(11.2f, reference, 0.01f)
        val base = bookEdgeBookmarkPageFontSp(72f)
        assertTrue(base in 5.2f..6.5f)
        assertEquals(base, layout(250f, 72f).pageNumberFontSp, 0.001f)
        assertEquals(base, layout(500f, 72f).pageNumberFontSp, 0.001f)
        assertEquals(reference, layout(110f, 108.8f).pageNumberFontSp, 0.001f)
        assertEquals(reference, layout(500f, 108.8f).pageNumberFontSp, 0.001f)
        val tall = bookEdgeBookmarkPageFontSp(200f)
        assertTrue(tall > reference)
        assertEquals(BOOK_EDGE_BOOKMARK_PAGE_FONT_MIN_SP, bookEdgeBookmarkPageFontSp(40f), 0.001f)
        assertEquals(BOOK_EDGE_BOOKMARK_PAGE_FONT_MAX_SP, bookEdgeBookmarkPageFontSp(500f), 0.001f)
        assertEquals(11.2f, layout(250f, 108.8f).book.pagesCountFontSp, 0.01f)
        // Reuses the existing Book Edge title/author/time fonts unchanged.
        val old = existingLayout(250f, 72f)
        assertEquals(old.titleFontSp, layout(250f, 72f).book.titleFontSp, 0.001f)
        assertEquals(old.authorFontSp, layout(250f, 72f).book.authorFontSp, 0.001f)
        assertEquals(old.timeFontSp, layout(250f, 72f).book.timeFontSp, 0.001f)
    }

    @Test
    fun `gold page number colour is the widget gold accent and readable on dark green`() {
        val color = BOOK_EDGE_BOOKMARK_PAGE_COLOR_ARGB
        assertEquals(0xFFF0DA9E, color)
        val r = ((color shr 16) and 0xFF).toInt()
        val g = ((color shr 8) and 0xFF).toInt()
        val b = (color and 0xFF).toInt()
        assertTrue("warm gold", r > g && g > b)
        assertTrue("bright gold on dark ribbon", r > 200 && g > 190)
    }

    @Test
    fun `ribbon sits at the fore-edge on the fill boundary and is widened per Option A`() {
        listOf(250f to 72f, 260.8f to 108.8f, 500f to 72f, 110f to 72f).forEach { (w, h) ->
            val l = layout(w, h)
            val book = l.book
            val old = existingLayout(w, h)
            val label = "${w}x$h"
            val pagesH = book.pagesHeightDp
            val referenceH = pagesH * 0.45f
            val gap = pagesH * 0.046f
            val below = book.pagesBottomDp - book.fillBottomDp
            val expectedH = minOf(referenceH, if (below > gap) below - gap else below)

            assertEquals(label, book.fillBottomDp, book.ribbonTopDp, 0.001f)
            assertEquals(label, expectedH, book.ribbonHeightDp, 0.001f)
            assertEquals(label, book.pagesTopDp + pagesH * 0.67f, book.fillBottomDp, 0.001f)
            assertFalse(label, book.ribbonFlipped)
            assertTrue(label, book.showRibbon)
            assertTrue(label, book.ribbonHeightDp > 1f)
            assertEquals(
                label,
                book.pagesRightDp - book.pagesWidthDp * 0.010f,
                book.ribbonLeftDp + book.ribbonWidthDp,
                0.001f,
            )
            assertTrue(label, book.ribbonLeftDp >= book.pagesLeftDp)
            assertTrue(label, book.ribbonLeftDp + book.ribbonWidthDp <= book.pagesRightDp + 0.001f)
            assertTrue(label, book.textLeftDp + book.textWidthDp <= book.ribbonLeftDp + 0.001f)
            assertTrue(label, book.ribbonWidthDp > old.ribbonWidthDp * 1.1f)
        }
        val reference = layout(260.8f, 108.8f).book
        assertEquals(34f, reference.ribbonWidthDp, 0.15f)
    }

    @Test
    fun `page number box is centred on the ribbon above the notch`() {
        listOf(0.22f, 0.67f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val label = "progress=$progress"
            assertTrue(label, l.showPageNumber)
            assertTrue(label, book.showCurrentPage)
            assertFalse(label, book.ribbonFlipped)
            assertEquals(label, book.ribbonLeftDp, l.pageNumberLeftDp, 0.001f)
            assertEquals(label, book.ribbonWidthDp, l.pageNumberWidthDp, 0.001f)
            val expectedTop = book.ribbonTopDp +
                l.pageNumberFontSp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM
            assertEquals(label, expectedTop, l.pageNumberTopDp, 0.001f)
            val expectedHeight = book.ribbonHeightDp -
                l.pageNumberFontSp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM -
                book.ribbonHeightDp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_BOTTOM_PAD_FRACTION
            assertEquals(label, expectedHeight, l.pageNumberHeightDp, 0.001f)
            assertTrue(label, l.pageNumberHeightDp >= l.pageNumberFontSp * 1.05f)
            assertEquals(
                label,
                l.pageNumberLeftDp + l.pageNumberWidthDp / 2f,
                book.ribbonLeftDp + book.ribbonWidthDp / 2f,
                0.001f,
            )
            // Box sits in the full-width ribbon body above the V-notch.
            assertTrue(label, l.pageNumberTopDp + l.pageNumberHeightDp <= book.ribbonTopDp + book.ribbonHeightDp * 0.78f + 0.001f)
        }
    }

    @Test
    fun `flip threshold is 70 percent - below 70 hangs down and shrinks`() {
        listOf(0.0f, 0.22f, 0.50f, 0.67f, 0.69f, 0.699f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val label = "progress=$progress"
            val pagesH = book.pagesHeightDp
            val below = book.pagesBottomDp - book.fillBottomDp
            val gap = pagesH * 0.046f
            val expectedH = minOf(
                pagesH * 0.45f,
                if (below > gap) below - gap else below,
            )
            assertFalse(label, book.ribbonFlipped)
            assertEquals(label, book.fillBottomDp, book.ribbonTopDp, 0.001f)
            assertEquals(label, expectedH, book.ribbonHeightDp, 0.001f)
            if (expectedH >= 1f) {
                assertTrue(label, book.showRibbon)
            }
            // Hanging ribbon body still uses the existing top/bottom padding.
            val expectedTop = book.ribbonTopDp +
                l.pageNumberFontSp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM
            assertEquals(label, expectedTop, l.pageNumberTopDp, 0.001f)
            val expectedHeight = book.ribbonHeightDp -
                l.pageNumberFontSp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_TOP_PAD_EM -
                book.ribbonHeightDp * BOOK_EDGE_BOOKMARK_RIBBON_NUMBER_BOTTOM_PAD_FRACTION
            assertEquals(label, expectedHeight, l.pageNumberHeightDp, 0.001f)
            // 69% is the last hanging step: ~24.2 dp at the reference cell.
            if (progress == 0.69f) {
                assertEquals(24.15f, book.ribbonHeightDp, 0.1f)
                assertTrue(label, l.showPageNumber)
            }
        }
    }

    @Test
    fun `at or above 70 percent ribbon flips - bottom on boundary and extends upward at full length`() {
        listOf(0.70f, 0.75f, 0.90f, 0.96f, 0.99f, 1f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val label = "progress=$progress"
            val pagesH = book.pagesHeightDp
            assertTrue(label, book.ribbonFlipped)
            assertTrue(label, book.showRibbon)
            assertTrue(label, book.showCurrentPage)
            assertTrue(label, l.showPageNumber)
            assertEquals(label, pagesH * 0.45f, book.ribbonHeightDp, 0.001f)
            assertEquals(label, book.fillBottomDp, book.ribbonTopDp + book.ribbonHeightDp, 0.001f)
            assertTrue(label, book.ribbonTopDp < book.fillBottomDp)
            assertTrue(label, book.ribbonTopDp >= book.pagesTopDp - 0.001f)
            assertTrue(
                label,
                book.ribbonTopDp + book.ribbonHeightDp <= book.pagesBottomDp + 0.001f,
            )
            // Flipped number box: top padding 20%, bottom padding 8%, centred
            // horizontally and upright (no rotation) on the ribbon.
            assertEquals(label, book.ribbonLeftDp, l.pageNumberLeftDp, 0.001f)
            assertEquals(label, book.ribbonWidthDp, l.pageNumberWidthDp, 0.001f)
            val expectedTop = book.ribbonTopDp +
                book.ribbonHeightDp * BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_TOP_PAD_FRACTION
            assertEquals(label, expectedTop, l.pageNumberTopDp, 0.001f)
            val expectedHeight = book.ribbonHeightDp *
                (1f - BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_TOP_PAD_FRACTION -
                    BOOK_EDGE_BOOKMARK_FLIPPED_NUMBER_BOTTOM_PAD_FRACTION)
            assertEquals(label, expectedHeight, l.pageNumberHeightDp, 0.001f)
            assertTrue(label, l.pageNumberHeightDp >= l.pageNumberFontSp * 1.05f)
            assertTrue(
                label,
                l.pageNumberTopDp + l.pageNumberHeightDp <= book.ribbonTopDp + book.ribbonHeightDp + 0.001f,
            )
        }
    }

    @Test
    fun `ribbon length steps up at the 70 percent flip from hanging to full 45 percent`() {
        val hanging = layout(260.8f, 108.8f, progressFraction = 0.69f)
        val flipped = layout(260.8f, 108.8f, progressFraction = 0.70f)
        val pagesH = flipped.book.pagesHeightDp
        assertEquals(pagesH * 0.264f, hanging.book.ribbonHeightDp, 0.01f)
        assertEquals(pagesH * 0.45f, flipped.book.ribbonHeightDp, 0.01f)
        assertEquals(41.17f, flipped.book.ribbonHeightDp, 0.1f)
        assertTrue(flipped.book.ribbonHeightDp > hanging.book.ribbonHeightDp * 1.7f)
        // Same ribbon width/left edge on both sides of the flip.
        assertEquals(hanging.book.ribbonLeftDp, flipped.book.ribbonLeftDp, 0.001f)
        assertEquals(hanging.book.ribbonWidthDp, flipped.book.ribbonWidthDp, 0.001f)
        assertEquals(flipped.pageNumberLeftDp, flipped.book.ribbonLeftDp, 0.001f)
    }

    @Test
    fun `flip rule holds across 2-col narrow and other granted widths and heights`() {
        listOf(
            110f to 40f,
            110f to 72f,
            110f to 109f,
            172f to 109f,
            180f to 72f,
            250f to 40f,
            250f to 72f,
            266.2857f to 108.95238f,
            500f to 72f,
            500f to 300f,
        ).forEach { (w, h) ->
            val label = "${w}x$h"
            val below = layout(w, h, progressFraction = 0.69f)
            val flipped = layout(w, h, progressFraction = 0.70f)
            val nearEnd = layout(w, h, progressFraction = 0.96f)
            assertFalse(label, below.book.ribbonFlipped)
            assertEquals(label, below.book.fillBottomDp, below.book.ribbonTopDp, 0.001f)
            assertTrue(label, flipped.book.ribbonFlipped)
            assertTrue(label, flipped.showPageNumber)
            assertEquals(
                label,
                flipped.book.pagesHeightDp * 0.45f,
                flipped.book.ribbonHeightDp,
                0.001f,
            )
            assertEquals(
                label,
                flipped.book.fillBottomDp,
                flipped.book.ribbonTopDp + flipped.book.ribbonHeightDp,
                0.001f,
            )
            assertTrue(label, flipped.book.ribbonTopDp >= flipped.book.pagesTopDp - 0.001f)
            assertTrue(label, nearEnd.showPageNumber)
            assertTrue(label, nearEnd.book.ribbonFlipped)
            assertTrue(label, nearEnd.pageNumberHeightDp >= nearEnd.pageNumberFontSp * 1.05f)
            assertTrue(
                label,
                flipped.pageNumberLeftDp + flipped.pageNumberWidthDp <= w + 0.001f,
            )
        }
    }

    @Test
    fun `ribbon widens to fit four-digit page numbers within the cell`() {
        val fontSp = bookEdgeBookmarkPageFontSp(108.8f)
        val pad = fontSp * BOOK_EDGE_BOOKMARK_RIBBON_TEXT_HORIZONTAL_PAD_EM
        val l = layout(
            widthDp = 260.8f,
            heightDp = 108.8f,
            pageNumberTextWidthDp = 40f,
        )
        val book = l.book
        assertTrue(l.showPageNumber)
        assertTrue("ribbon fits text", book.ribbonWidthDp >= 40f + 2f * pad - 0.001f)
        assertTrue(book.ribbonWidthDp <= book.pagesWidthDp * BOOK_EDGE_BOOKMARK_MAX_RIBBON_WIDTH_FRACTION_OF_PAGES + 0.001f)
        assertTrue(book.ribbonLeftDp >= book.pagesLeftDp)
        assertTrue(book.ribbonLeftDp + book.ribbonWidthDp <= book.pagesRightDp + 0.001f)
        assertTrue(book.textWidthDp > 0f)
        assertTrue(book.textLeftDp + book.textWidthDp <= book.ribbonLeftDp + 0.001f)
    }

    @Test
    fun `oversized or unmeasured number hides instead of overflowing the ribbon`() {
        // Large system font at 67%: the number line no longer fits vertically.
        val largeFont = layout(260.8f, 108.8f, fontScale = 3f)
        assertFalse(largeFont.showPageNumber)
        assertTrue(largeFont.book.showRibbon)

        // Text wider than the capped ribbon hides horizontally.
        val hugeText = layout(
            widthDp = 110f,
            heightDp = 72f,
            pageNumberTextWidthDp = 200f,
        )
        assertFalse(hugeText.showPageNumber)
        assertTrue(hugeText.book.ribbonWidthDp <= hugeText.book.pagesWidthDp * BOOK_EDGE_BOOKMARK_MAX_RIBBON_WIDTH_FRACTION_OF_PAGES + 0.001f)
    }

    @Test
    fun `missing author time or pages omit only those elements`() {
        val mihon = layout(250f, 72f, hasAuthor = false, hasTime = false)
        assertFalse(mihon.book.showAuthor)
        assertFalse(mihon.book.showTime)
        assertTrue(mihon.book.showCurrentPage)
        assertTrue(mihon.showPageNumber)
        assertEquals(0f, mihon.book.titleNextGapDp, 0.001f)
        assertEquals(0f, mihon.book.authorTimeGapDp, 0.001f)

        val noPages = layout(250f, 72f, hasPages = false)
        assertFalse(noPages.showPageNumber)
        assertFalse(noPages.book.showCurrentPage)
        assertFalse(noPages.book.showTotalPage)
        assertTrue(noPages.book.showRibbon)
        assertTrue(noPages.book.ribbonWidthDp > 0f)
        assertTrue(noPages.book.textWidthDp > 0f)
    }

    @Test
    fun `empty state hides ribbon and number and gives text the full pages width`() {
        val normal = layout(250f, 72f)
        val empty = layout(
            widthDp = 250f,
            heightDp = 72f,
            hasAuthor = false,
            hasTime = false,
            hasPages = false,
            pageNumberTextWidthDp = 0f,
            progressFraction = 0f,
            showProgress = false,
        )
        val book = empty.book
        assertFalse(empty.showPageNumber)
        assertFalse(book.showRibbon)
        assertFalse(book.showPercent)
        assertFalse(book.showCurrentPage)
        assertFalse(book.showTotalPage)
        assertEquals(0f, book.progressFraction, 0.001f)
        assertEquals(book.pagesTopDp, book.fillBottomDp, 0.001f)
        assertTrue(book.textWidthDp > normal.book.textWidthDp)
        assertTrue(book.textLeftDp >= book.pagesLeftDp)
        assertTrue(book.textLeftDp + book.textWidthDp <= book.pagesRightDp + 0.001f)
        assertEquals(0f, empty.pageNumberHeightDp, 0.001f)
    }

    @Test
    fun `width flexes pages while height typography and cover stay fixed`() {
        val reference = layout(250f, 72f)
        listOf(110f, 180f, 250f, 500f).forEach { w ->
            val l = layout(w, 72f)
            val label = "width $w"
            val book = l.book
            assertEquals(label, 72f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, book.bookHeightDp, 0.001f)
            assertEquals(label, reference.book.coverPanelHeightDp, book.coverPanelHeightDp, 0.001f)
            assertEquals(label, reference.book.boardHeightDp, book.boardHeightDp, 0.001f)
            assertEquals(label, reference.book.pagesHeightDp, book.pagesHeightDp, 0.001f)
            assertEquals(label, reference.book.titleFontSp, book.titleFontSp, 0.001f)
            assertEquals(label, reference.book.authorFontSp, book.authorFontSp, 0.001f)
            assertEquals(label, reference.book.timeFontSp, book.timeFontSp, 0.001f)
            assertEquals(label, reference.pageNumberFontSp, l.pageNumberFontSp, 0.001f)
            assertEquals(label, reference.book.ribbonWidthDp, book.ribbonWidthDp, 0.001f)
            assertTrue(label, book.pagesWidthDp > 0f)
            assertTrue(label, book.textWidthDp > 0f)
            assertTrue(label, l.showPageNumber)
            assertTrue(label, book.showRibbon)
        }
        val narrow = layout(110f, 72f).book
        val wide = layout(500f, 72f).book
        assertTrue("pages flex wider", wide.pagesWidthDp > narrow.pagesWidthDp)
        assertTrue("text flexes wider", wide.textWidthDp > narrow.textWidthDp)
        assertTrue("spine capped on narrow grant", narrow.leftWidthDp <= narrow.bookWidthDp * 0.35f + 0.001f)
    }

    @Test
    fun `tall grants fill height and scale vertical geometry consistently`() {
        val normal = layout(250f, 72f)
        val tall = layout(250f, 109f)
        val veryTall = layout(250f, 200f)
        assertEquals(109f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, tall.book.bookHeightDp, 0.001f)
        assertEquals(200f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, veryTall.book.bookHeightDp, 0.001f)
        assertEquals(109f / 2f, tall.book.pagesTopDp + tall.book.pagesHeightDp / 2f, 0.001f)
        assertEquals(tall.book.bookHeightDp * 0.87f, tall.book.coverPanelHeightDp, 0.001f)
        assertEquals(tall.book.bookHeightDp * 0.071f, tall.book.boardHeightDp, 0.001f)
        assertEquals(tall.book.bookHeightDp - 2f * tall.book.boardHeightDp, tall.book.pagesHeightDp, 0.001f)
        assertTrue(tall.book.pagesHeightDp > normal.book.pagesHeightDp)
        assertTrue(tall.book.ribbonWidthDp > normal.book.ribbonWidthDp)
        assertTrue(tall.pageNumberFontSp > normal.pageNumberFontSp)
        assertTrue(tall.showPageNumber)
    }

    @Test
    fun `tiny and large grants stay finite and inside the cell`() {
        listOf(
            1f to 1f,
            72f to 72f,
            110f to 40f,
            250f to 40f,
            266.2857f to 108.95238f,
            500f to 300f,
        ).forEach { (w, h) ->
            val l = layout(w, h)
            val book = l.book
            val label = "${w}x$h"
            assertTrue(label, book.bookWidthDp > 0f)
            assertTrue(label, book.bookHeightDp > 0f)
            assertTrue(label, book.pagesWidthDp > 0f)
            assertTrue(label, book.pagesHeightDp > 0f)
            assertTrue(label, book.textWidthDp > 0f)
            assertTrue(label, l.pageNumberFontSp > 0f)
            assertTrue(label, l.pageNumberLeftDp.isFinite())
            assertTrue(label, l.pageNumberTopDp.isFinite())
            assertTrue(label, l.pageNumberWidthDp.isFinite())
            assertTrue(label, l.pageNumberHeightDp.isFinite())
            assertTrue(label, l.pageNumberLeftDp >= 0f)
            assertTrue(label, l.pageNumberTopDp >= 0f)
            assertTrue(label, l.pageNumberLeftDp + l.pageNumberWidthDp <= w + 0.001f)
            assertTrue(label, book.ribbonLeftDp >= book.pagesLeftDp - 0.001f)
            assertTrue(label, book.ribbonLeftDp + book.ribbonWidthDp <= book.pagesRightDp + 0.001f)
            assertTrue(label, book.showPercent.not())
            assertTrue(label, book.showTotalPage.not())
        }
    }
}
