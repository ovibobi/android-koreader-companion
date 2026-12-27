package io.github.woxakv.koreadercompanion.presentation.widget

import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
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
        currentPageTextWidthDp: Float = 12f,
        totalPageTextWidthDp: Float = 12f,
        progressFraction: Float = 0.67f,
        showProgress: Boolean = true,
        fontScale: Float = 1f,
        resizeMode: BookEdgeResizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO,
        resizeBaselineWidthDp: Float = widthDp,
    ): BookEdgeLayout = bookEdgeLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = hasAuthor,
        hasTime = hasTime,
        hasPages = hasPages,
        percentTextWidthDp = percentTextWidthDp,
        currentPageTextWidthDp = currentPageTextWidthDp,
        totalPageTextWidthDp = totalPageTextWidthDp,
        progressFraction = progressFraction,
        showProgress = showProgress,
        fontScale = fontScale,
        resizeMode = resizeMode,
        resizeBaselineWidthDp = resizeBaselineWidthDp,
    )

    private fun assertInside(label: String, inner: Float, outerStart: Float, outerEnd: Float) {
        assertTrue("$label: $inner < $outerStart", inner >= outerStart - 0.001f)
        assertTrue("$label: $inner > $outerEnd", inner <= outerEnd + 0.001f)
    }

    private fun expectedBubbleFontSp(w: Float, h: Float, compact: Boolean = w < BOOK_EDGE_COMPACT_MAX_WIDTH_DP): Float =
        maxOf(
            minOf(w * BOOK_EDGE_BUBBLE_FONT_WIDTH_FRACTION, h * BOOK_EDGE_BUBBLE_FONT_HEIGHT_FRACTION),
            if (compact) BOOK_EDGE_BUBBLE_COMPACT_FONT_MIN_SP else BOOK_EDGE_BUBBLE_FONT_MIN_SP,
        ).coerceAtMost(BOOK_EDGE_BUBBLE_FONT_MAX_SP)

    private fun expectedBookWidth(w: Float, bubbleFontSp: Float): Float =
        (w * BOOK_EDGE_BOOK_WIDTH_FRACTION - bookEdgeBubbleGutter(bubbleFontSp))
            .coerceAtLeast(w * 0.25f)

    private fun expectedBookLeft(w: Float, bookW: Float, bubbleFontSp: Float): Float =
        (w - bookW - bookEdgeBubbleGutter(bubbleFontSp)).coerceAtLeast(0f) / 2f

    private fun expectedBubbleCenter(l: BookEdgeLayout, clampedProgress: Float): Float {
        val top = (l.pagesTopDp + l.pagesHeightDp * clampedProgress - l.bubbleBodyHeightDp / 2f)
            .coerceIn(0f, (l.heightDp - l.bubbleBodyHeightDp).coerceAtLeast(0f))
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

    @Test
    fun `4x1 default geometry matches the approved mock proportions`() {
        val l = layout(250f, 72f, progressFraction = 0.67f)
        val bubbleFont = expectedBubbleFontSp(250f, 72f)
        val bookW = expectedBookWidth(250f, bubbleFont)
        val bookLeft = expectedBookLeft(250f, bookW, bubbleFont)
        val bookH = 72f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION
        val bookTop = (72f - bookH) / 2f

        // Book: fills width minus the outside bubble gutter and full height,
        // anchored near the left edge with a tiny outer margin.
        assertEquals(bookW, l.bookWidthDp, 0.001f)
        assertEquals(bookLeft, l.bookLeftDp, 0.001f)
        assertEquals(bookH, l.bookHeightDp, 0.001f)
        assertEquals(bookTop, l.bookTopDp, 0.001f)

        // Left section: min(15.8% bookW, 106% bookH); hinge 7.8% of it.
        val left = bookW * 0.158f
        assertEquals(left, l.leftWidthDp, 0.001f)
        val hinge = left * 0.078f
        assertEquals(hinge, l.hingeWidthDp, 0.001f)
        assertEquals(left - hinge, l.spineWidthDp, 0.001f)
        assertEquals(bookLeft + left - hinge, l.hingeLeftDp, 0.001f)

        // Cover-art panel inset 5.5% top / 5.5% right / 7.5% bottom / 7% left
        // of the leather spine.
        assertEquals(bookLeft + l.spineWidthDp * 0.07f, l.coverPanelLeftDp, 0.001f)
        assertEquals(bookTop + bookH * 0.055f, l.coverPanelTopDp, 0.001f)
        assertEquals(l.spineWidthDp * 0.875f, l.coverPanelWidthDp, 0.001f)
        assertEquals(bookH * 0.87f, l.coverPanelHeightDp, 0.001f)

        // Right part: board 7.1%, overhang 6.2%, lap 1.1% of book height.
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

        // Fonts from min(cqw, cqh) of the pages container (with Android floors).
        val pagesW = l.pagesWidthDp
        val pagesH = l.pagesHeightDp
        assertEquals(maxOf(minOf(pagesW * 0.046f, pagesH * 0.311f), 8f), l.titleFontSp, 0.001f)
        assertEquals(maxOf(minOf(pagesW * 0.0275f, pagesH * 0.176f), 4.4f), l.authorFontSp, 0.001f)
        assertEquals(maxOf(minOf(pagesW * 0.0235f, pagesH * 0.150f), 4.2f), l.timeFontSp, 0.001f)
        assertEquals(bubbleFont, l.percentFontSp, 0.001f)
        assertEquals(maxOf(minOf(pagesW * 0.0335f, pagesH * 0.213f), 5.2f), l.pagesCountFontSp, 0.001f)

        assertTrue(l.showAuthor)
        assertTrue(l.showTime)
        assertTrue(l.showCurrentPage)
        assertTrue(l.showTotalPage)
        assertTrue(l.showPercent)
        assertTrue(l.showRibbon)
        assertFalse(l.compact)
        assertEquals(2, l.titleMaxLines)

        // Inside right column holds only the page numbers (max 12 dp) plus
        // 1% left + 3.2% right padding.
        val expectedCol = 12f + pagesW * 0.01f + pagesW * 0.032f
        assertEquals(expectedCol, l.progressColumnWidthDp, 0.001f)
        assertEquals(l.pagesRightDp - expectedCol, l.progressColumnLeftDp, 0.001f)
        assertEquals(l.progressColumnLeftDp + pagesW * 0.01f, l.progressContentLeftDp, 0.001f)

        // Green fill boundary follows progress: fillBottom = 67% down the pages.
        assertEquals(0.67f, l.progressFraction, 0.001f)
        assertEquals(l.pagesTopDp + pagesH * 0.67f, l.fillBottomDp, 0.001f)

        // Current page is pinned top-right, total page bottom-right.
        val numberLineH = l.pagesCountFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR
        assertEquals(numberLineH, l.pageNumberLineHeightDp, 0.001f)
        val cornerPad = (pagesH * 0.03f).coerceIn(0.8f, 5f)
        assertEquals(l.pagesTopDp + cornerPad, l.currentPageTopDp, 0.001f)
        assertEquals(l.pagesBottomDp - cornerPad - numberLineH, l.totalPageTopDp, 0.001f)
        assertTrue(l.currentPageTopDp + numberLineH <= l.totalPageTopDp + 0.001f)

        // Percentage moved outside right: white speech bubble with its caret
        // apex on the pages fore-edge, vertically centred on the fill boundary.
        assertBubble(l, "4x1")
        assertEquals(l.pagesRightDp, l.bubbleApexXDp, 0.001f)
        assertEquals(l.fillBottomDp, l.bubbleCenterDp, 0.001f)

        // Everything stays inside the pages / widget box.
        assertInside("pages left", l.pagesLeftDp, l.bookLeftDp, l.bookLeftDp + l.bookWidthDp)
        assertInside("pages right", l.pagesRightDp, l.pagesLeftDp, l.bookLeftDp + l.bookWidthDp)
        assertTrue(l.textWidthDp > 0f)
        assertTrue(l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
        assertInside("text top", l.textTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside("text bottom", l.textTopDp + l.textBlockHeightDp, l.pagesTopDp, l.pagesBottomDp + 0.001f)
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
            assertEquals(
                label,
                expectedBubbleCenter(l, clamped),
                l.bubbleCenterDp,
                0.001f,
            )
        }

        // Clamped 2%..98% of the pages height at the ends, kept inside the
        // widget box, and free to ride the fill boundary in the middle.
        assertEquals(
            expectedBubbleCenter(layouts.first(), 0.02f),
            layouts.first().bubbleCenterDp,
            0.001f,
        )
        assertEquals(
            expectedBubbleCenter(layouts.last(), 0.98f),
            layouts.last().bubbleCenterDp,
            0.001f,
        )
        val half = layouts[progressValues.indexOf(0.5f)]
        assertEquals(half.fillBottomDp, half.bubbleCenterDp, 0.001f)

        // Monotonic non-decreasing travel with reading progress.
        layouts.zipWithNext { a, b ->
            assertTrue(
                "progress ${a.progressFraction} -> ${b.progressFraction}",
                b.bubbleCenterDp >= a.bubbleCenterDp - 0.001f,
            )
        }
        assertTrue(layouts.last().bubbleCenterDp > layouts.first().bubbleCenterDp)
        // Progress is clamped defensively into 0..1.
        assertEquals(0f, layout(250f, 72f, progressFraction = -0.5f).progressFraction, 0.001f)
        assertEquals(1f, layout(250f, 72f, progressFraction = 1.7f).progressFraction, 0.001f)
    }

    @Test
    fun `floor 40dp height keeps all fields and clamps title to one line`() {
        val l = layout(250f, 40f)

        // Book fills 98% of the 40 dp height and the width minus the gutter.
        assertEquals(expectedBookWidth(250f, expectedBubbleFontSp(250f, 40f)), l.bookWidthDp, 0.001f)
        assertEquals(40f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, l.bookHeightDp, 0.001f)
        assertEquals(40f * (1f - BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION) / 2f, l.bookTopDp, 0.001f)
        assertTrue(l.titleFontSp >= 8f)
        assertTrue(l.authorFontSp >= 4.4f)
        assertTrue(l.timeFontSp >= 4.2f)
        assertTrue(l.percentFontSp >= 10.5f)
        assertTrue(l.pagesCountFontSp >= 5.2f)
        assertEquals(1, l.titleMaxLines)
        assertTrue(l.showAuthor)
        assertTrue(l.showTime)
        assertTrue(l.showCurrentPage)
        assertTrue(l.showTotalPage)
        assertTrue(l.showRibbon)
        assertTrue(l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
        assertBubble(l, "40dp")
        assertInside("current page top", l.currentPageTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside("total page top", l.totalPageTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertEquals(l.pagesTopDp + l.pagesHeightDp * 0.67f, l.fillBottomDp, 0.001f)
        assertEquals(l.fillBottomDp, l.bubbleCenterDp, 0.001f)
    }

    @Test
    fun `wide 500dp uses the height term where it binds and scales type up`() {
        val l = layout(
            500f,
            72f,
            percentTextWidthDp = 34f,
            currentPageTextWidthDp = 30f,
            totalPageTextWidthDp = 28f,
        )

        assertEquals(
            expectedBookWidth(500f, expectedBubbleFontSp(500f, 72f)),
            l.bookWidthDp,
            0.001f,
        )
        // Fills 98% of the 72 dp cell height.
        assertEquals(72f * BOOK_EDGE_BOOK_MAX_HEIGHT_FRACTION, l.bookHeightDp, 0.001f)
        val pagesW = l.pagesWidthDp
        val pagesH = l.pagesHeightDp
        // The outside bubble uses the mock viewport terms, hitting its
        // legibility floor at 500x72.
        assertEquals(10.5f, l.percentFontSp, 0.001f)
        assertEquals(minOf(pagesW * 0.046f, pagesH * 0.311f), l.titleFontSp, 0.001f)
        assertTrue(l.titleFontSp > 15f)
        // Cap: progress column may use at most 45% of pages width.
        assertTrue(l.progressColumnWidthDp <= pagesW * 0.45f + 0.001f)
        // Android's system-serif line box (~1.34x sp; Glance has no lineHeight)
        // is taller than the mock's CSS 1.02, so at this wide/shorter grant the
        // height-derived clamp uses one title line instead of clipping two.
        assertEquals(1, l.titleMaxLines)
        assertTrue(l.showCurrentPage && l.showTotalPage)
    }

    @Test
    fun `2x1 uses compact policy omitting author time and page numbers`() {
        val l = layout(110f, 72f)

        assertTrue(l.compact)
        assertTrue(l.showPercent)
        assertTrue(l.showRibbon)
        assertFalse(l.showAuthor)
        assertFalse(l.showTime)
        assertFalse(l.showCurrentPage)
        assertFalse(l.showTotalPage)
        assertEquals(7f, l.titleFontSp, 0.001f)
        assertEquals(10f, l.percentFontSp, 0.001f)
        // No author/time lines -> title can take both mock lines.
        assertEquals(2, l.titleMaxLines)
        assertTrue(l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
        // 2x1 is still fully contained in the widget.
        assertTrue(l.textWidthDp > 0f)
        assertTrue(l.progressColumnWidthDp > 0f)
        assertBubble(l, "2x1")
        assertEquals(l.fillBottomDp, l.bubbleCenterDp, 0.001f)
    }

    @Test
    fun `3x1 typical and floor keep full fields inside the page block`() {
        listOf(72f, 40f).forEach { height ->
            val l = layout(180f, height)
            val label = "180x$height"
            assertFalse(label, l.compact)
            assertTrue(label, l.showAuthor && l.showTime && l.showCurrentPage && l.showTotalPage)
            assertTrue(label, l.titleFontSp >= 8f)
            assertTrue(label, l.authorFontSp >= 4.4f)
            assertTrue(label, l.timeFontSp >= 4.2f)
            assertTrue(label, l.titleMaxLines in 1..2)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
            assertInside("$label text top", l.textTopDp, l.pagesTopDp, l.pagesBottomDp)
            assertInside("$label text bottom", l.textTopDp + l.textBlockHeightDp, l.pagesTopDp, l.pagesBottomDp + 0.001f)
            assertBubble(l, label)
            assertEquals(label, l.pagesRightDp, l.bubbleApexXDp, 0.001f)
            assertEquals(label, l.fillBottomDp, l.bubbleCenterDp, 0.001f)
            assertTrue(label, l.currentPageTopDp + l.pageNumberLineHeightDp <= l.totalPageTopDp + 0.001f)
            assertInside("$label total page", l.totalPageTopDp + l.pageNumberLineHeightDp, l.pagesTopDp, l.pagesBottomDp + 0.001f)
        }
    }

    @Test
    fun `mihon no author and no time omits lines and uses the freed height`() {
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
    fun `no total pages hides corner page numbers but keeps percentage and ribbon`() {
        val withPages = layout(250f, 72f, hasPages = true)
        val withoutPages = layout(250f, 72f, hasPages = false)

        assertTrue(withPages.showCurrentPage && withPages.showTotalPage)
        assertFalse(withoutPages.showCurrentPage)
        assertFalse(withoutPages.showTotalPage)
        assertTrue(withoutPages.showPercent)
        assertTrue(withoutPages.showRibbon)
        assertTrue(withoutPages.showAuthor)
        // A narrower progress column gives the text more room.
        assertTrue(withoutPages.progressColumnWidthDp <= withPages.progressColumnWidthDp)
        assertTrue(withoutPages.textWidthDp >= withPages.textWidthDp)
        // The outside bubble geometry is independent of the corner labels.
        assertBubble(withoutPages, "no pages")
        assertEquals(withPages.bubbleCenterDp, withoutPages.bubbleCenterDp, 0.001f)
        assertEquals(withPages.bubbleBodyLeftDp, withoutPages.bubbleBodyLeftDp, 0.001f)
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
        assertEquals(0f, empty.progressColumnWidthDp, 0.001f)
        assertEquals(0f, empty.progressFraction, 0.001f)
        // No progress -> no green fill (all cream pages).
        assertEquals(empty.pagesTopDp, empty.fillBottomDp, 0.001f)
        assertTrue(empty.textWidthDp > normal.textWidthDp)
        assertTrue(empty.textLeftDp >= empty.pagesLeftDp)
        assertTrue(empty.textLeftDp + empty.textWidthDp <= empty.pagesRightDp + 0.001f)
        assertTrue(empty.textBlockHeightDp <= empty.pagesHeightDp + 0.001f)
        assertEquals(0f, empty.bubbleBodyWidthDp, 0.001f)
    }

    @Test
    fun `ribbon sits between the text and progress columns inside the pages`() {
        listOf(
            Triple(250f, 72f, true),
            Triple(500f, 72f, true),
            Triple(180f, 40f, true),
            Triple(110f, 72f, false),
        ).forEach { (w, h, _) ->
            val l = layout(w, h)
            val label = "${w}x$h"
            val pagesW = l.pagesWidthDp
            val pagesH = l.pagesHeightDp

            // Reference width 45% * .72 pages height; top edge on the green
            // fill boundary; height fits the cream space below it.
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
                l.progressColumnLeftDp - pagesW * 0.024f,
                l.ribbonLeftDp + l.ribbonWidthDp,
                0.001f,
            )

            // Ordered left -> right: text column | left margin | ribbon |
            // right margin | progress column. Nothing overlaps.
            assertTrue(label, l.ribbonLeftDp >= l.pagesLeftDp)
            assertTrue(label, l.ribbonLeftDp + l.ribbonWidthDp <= l.progressColumnLeftDp + 0.001f)
            assertTrue(label, l.textLeftDp + l.textWidthDp <= l.ribbonLeftDp + 0.001f)
            assertTrue(label, l.textLeftDp >= l.pagesLeftDp)
            assertTrue(label, l.ribbonTopDp >= l.pagesTopDp)
            assertTrue(label, l.ribbonTopDp + l.ribbonHeightDp <= l.pagesBottomDp + 0.001f)
            assertTrue(label, l.progressContentLeftDp + l.progressContentWidthDp <= l.pagesRightDp + 0.001f)
            // The mock ribbon sits near the right end of the pages, between
            // the text and percentage columns.
            assertTrue(label, l.ribbonLeftDp > l.pagesLeftDp + pagesW * 0.55f)
        }
    }

    @Test
    fun `ribbon top edge aligns exactly with the green fill boundary at all progress values`() {
        listOf(0f, 0.08f, 0.22f, 0.5f, 0.67f, 0.96f, 0.999f, 1f).forEach { progress ->
            val l = layout(250f, 72f, progressFraction = progress)
            val label = "progress=$progress"
            val pagesH = l.pagesHeightDp
            val referenceH = pagesH * 0.45f
            val referenceW = referenceH * 0.72f
            val gap = pagesH * 0.046f
            val below = l.pagesBottomDp - l.fillBottomDp
            val expectedH = minOf(referenceH, if (below > gap) below - gap else below)

            assertEquals(label, l.pagesTopDp + pagesH * progress, l.fillBottomDp, 0.001f)
            // The ribbon's top edge is the same y as the green fill boundary
            // (and the dark boundary line starts at that same y).
            assertEquals(label, l.fillBottomDp, l.ribbonTopDp, 0.001f)
            // Reference width stays fixed so it remains a visible marker even
            // when the cream area is tiny.
            assertEquals(label, referenceW, l.ribbonWidthDp, 0.001f)
            assertEquals(label, expectedH, l.ribbonHeightDp, 0.001f)
            assertTrue(label, l.ribbonTopDp >= l.pagesTopDp - 0.001f)
            assertTrue(label, l.ribbonTopDp + l.ribbonHeightDp <= l.pagesBottomDp + 0.001f)
            if (progress >= 0.999f) {
                // No room for a 1dp marker at ~100%: the ribbon is hidden.
                assertTrue(label, l.ribbonHeightDp < 1f)
                assertFalse(label, l.showRibbon)
            } else {
                assertTrue(label, l.showRibbon)
            }
        }

        // 22% has plenty of cream below -> full 45% ribbon hanging from the
        // boundary; 67% shrinks to the remaining cream (minus bottom gap);
        // 96% fills the tiny remaining cream area but is still visible.
        val at22 = layout(250f, 72f, progressFraction = 0.22f)
        assertEquals(at22.pagesHeightDp * 0.45f, at22.ribbonHeightDp, 0.001f)
        val at67 = layout(250f, 72f, progressFraction = 0.67f)
        assertEquals(
            at67.pagesBottomDp - at67.fillBottomDp - at67.pagesHeightDp * 0.046f,
            at67.ribbonHeightDp,
            0.001f,
        )
        val at96 = layout(250f, 72f, progressFraction = 0.96f)
        assertEquals(at96.pagesBottomDp - at96.fillBottomDp, at96.ribbonHeightDp, 0.001f)
        assertTrue(at96.showRibbon)
        assertTrue(at96.ribbonHeightDp > 1f)
        assertEquals(0.67f, at67.progressFraction, 0.001f)
    }

    @Test
    fun `width only keeps ribbon top aligned to fill boundary with fixed reference width`() {
        listOf(110f to 72f, 266f to 109f, 500f to 72f).forEach { (w, h) ->
            val l = layout(
                w,
                h,
                progressFraction = 0.67f,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = 250f,
            )
            val label = "${w}x$h"
            assertEquals(label, l.fillBottomDp, l.ribbonTopDp, 0.001f)
            assertEquals(label, l.pagesHeightDp * 0.45f * 0.72f, l.ribbonWidthDp, 0.001f)
            assertEquals(
                label,
                l.pagesBottomDp - l.fillBottomDp - l.pagesHeightDp * 0.046f,
                l.ribbonHeightDp,
                0.001f,
            )
            assertTrue(label, l.ribbonTopDp + l.ribbonHeightDp <= l.pagesBottomDp + 0.001f)
            assertTrue(label, l.showRibbon)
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
            assertTrue(label, l.progressContentWidthDp > 0f)
            assertTrue(label, l.titleFontSp.isFinite())
            assertTrue(label, l.bubbleCenterDp.isFinite())
            assertTrue(label, l.bubbleBodyWidthDp.isFinite())
            assertTrue(label, l.bubbleBodyLeftDp >= 0f)
            assertTrue(label, l.bubbleBodyTopDp >= 0f)
            if (l.bubbleBodyWidthDp <= l.widthDp) {
                assertTrue(label, l.bubbleBodyLeftDp + l.bubbleBodyWidthDp <= l.widthDp + 0.001f)
            }
            assertTrue(label, l.booksHeightSanity())
        }
    }

    private fun BookEdgeLayout.booksHeightSanity(): Boolean =
        bookTopDp >= -0.001f &&
            bookTopDp + bookHeightDp <= heightDp + 0.001f &&
            pagesTopDp <= pagesBottomDp &&
            pagesLeftDp <= pagesRightDp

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
        // Already-spaced caps do not gain tracking around the spaces.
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

    @Test
    fun `fonts expose compact and full floors and caps`() {
        val compact = bookEdgeFonts(110f, 72f)
        assertTrue(compact.compact)
        assertEquals(7f, compact.titleFontSp, 0.001f)
        assertEquals(10f, compact.percentFontSp, 0.001f)

        val tiny = bookEdgeFonts(180f, 40f)
        assertFalse(tiny.compact)
        assertTrue(tiny.titleFontSp >= 8f)
        assertTrue(tiny.authorFontSp >= 4.4f)
        assertTrue(tiny.timeFontSp >= 4.2f)
        assertTrue(tiny.percentFontSp >= 10.5f)
        assertTrue(tiny.pagesCountFontSp >= 5.2f)

        val huge = bookEdgeFonts(1200f, 400f)
        assertEquals(24f, huge.titleFontSp, 0.001f)
        assertEquals(23.2f, huge.percentFontSp, 0.001f)
        assertEquals(13f, huge.authorFontSp, 0.001f)
        assertEquals(11f, huge.timeFontSp, 0.001f)
        assertEquals(16f, huge.pagesCountFontSp, 0.001f)
    }

    @Test
    fun `larger system font scale reduces title lines so text still fits`() {
        val normal = layout(180f, 72f)
        val large = layout(180f, 72f, fontScale = 2f)

        assertEquals(2, normal.titleMaxLines)
        assertEquals(1, large.titleMaxLines)
        assertTrue(large.textBlockHeightDp <= large.pagesHeightDp + 0.001f)
        assertTrue(large.textTopDp >= large.pagesTopDp - 0.001f)
        assertTrue(large.textBlockHeightDp <= normal.pagesHeightDp)
        // The bubble grows with the system font but still stays inside the
        // widget and centred on the fill boundary.
        assertBubble(large, "large font")
        assertEquals(large.fillBottomDp, large.bubbleCenterDp, 0.001f)
    }

    @Test
    fun `width only at the 4x1 reference matches keep aspect geometry and type`() {
        val keep = layout(250f, 72f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val widthOnly = layout(
            250f,
            72f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )

        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, widthOnly.resizeMode)
        assertEquals(250f, widthOnly.resizeBaselineWidthDp, 0.001f)
        assertEquals(keep.bookWidthDp, widthOnly.bookWidthDp, 0.001f)
        assertEquals(keep.bookHeightDp, widthOnly.bookHeightDp, 0.001f)
        assertEquals(keep.bookLeftDp, widthOnly.bookLeftDp, 0.001f)
        assertEquals(keep.bookTopDp, widthOnly.bookTopDp, 0.001f)
        assertEquals(keep.leftWidthDp, widthOnly.leftWidthDp, 0.001f)
        assertEquals(keep.hingeWidthDp, widthOnly.hingeWidthDp, 0.001f)
        assertEquals(keep.coverPanelWidthDp, widthOnly.coverPanelWidthDp, 0.001f)
        assertEquals(keep.coverPanelHeightDp, widthOnly.coverPanelHeightDp, 0.001f)
        assertEquals(keep.boardHeightDp, widthOnly.boardHeightDp, 0.001f)
        assertEquals(keep.pagesHeightDp, widthOnly.pagesHeightDp, 0.001f)
        assertEquals(keep.ribbonWidthDp, widthOnly.ribbonWidthDp, 0.001f)
        assertEquals(keep.ribbonHeightDp, widthOnly.ribbonHeightDp, 0.001f)
        assertEquals(keep.titleFontSp, widthOnly.titleFontSp, 0.001f)
        assertEquals(keep.authorFontSp, widthOnly.authorFontSp, 0.001f)
        assertEquals(keep.timeFontSp, widthOnly.timeFontSp, 0.001f)
        assertEquals(keep.percentFontSp, widthOnly.percentFontSp, 0.001f)
        assertEquals(keep.pagesCountFontSp, widthOnly.pagesCountFontSp, 0.001f)
        assertEquals(keep.titleMaxLines, widthOnly.titleMaxLines)
        assertEquals(keep.showAuthor, widthOnly.showAuthor)
        assertEquals(keep.showTime, widthOnly.showTime)
        assertEquals(keep.showCurrentPage, widthOnly.showCurrentPage)
        assertEquals(keep.showTotalPage, widthOnly.showTotalPage)
        assertEquals(keep.bubbleBodyTopDp, widthOnly.bubbleBodyTopDp, 0.001f)
        assertEquals(keep.bubbleCenterDp, widthOnly.bubbleCenterDp, 0.001f)
        assertEquals(keep.bubbleBodyLeftDp, widthOnly.bubbleBodyLeftDp, 0.001f)
    }

    @Test
    fun `width only keeps cover panel and fonts fixed across widths while height fills the cell`() {
        val reference = layout(250f, 72f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val cases = listOf(
            110f to 72f,
            172f to 72f,
            250f to 72f,
            320f to 72f,
            500f to 72f,
            266f to 109f,
            500f to 109f,
            250f to 200f,
        )
        var previousTextWidth = -1f
        cases.filter { it.second == 72f }.forEach { (w, h) ->
            val l = layout(
                w,
                h,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = 250f,
            )
            val label = "${w}x$h"

            // Width flexes: book and pages grow with the granted width.
            assertEquals(
                label,
                expectedBookWidth(w, reference.percentFontSp),
                l.bookWidthDp,
                0.001f,
            )
            val bookLeft = expectedBookLeft(w, l.bookWidthDp, l.percentFontSp)
            assertEquals(label, bookLeft + l.leftWidthDp, l.pagesLeftDp, 0.001f)
            assertEquals(
                label,
                bookLeft + l.bookWidthDp - l.overhangDp,
                l.pagesRightDp,
                0.001f,
            )
            val expectedLeft = reference.leftWidthDp.coerceAtMost(l.bookWidthDp * 0.35f)
            assertEquals(label, expectedLeft, l.leftWidthDp, 0.001f)
            val expectedHinge = (expectedLeft * 0.078f)
                .coerceAtLeast(minOf(1.5f, expectedLeft * 0.25f))
                .coerceAtMost(expectedLeft * 0.25f)
            assertEquals(label, expectedHinge, l.hingeWidthDp, 0.001f)
            assertEquals(label, expectedLeft - expectedHinge, l.spineWidthDp, 0.001f)
            assertEquals(label, (expectedLeft - expectedHinge) * 0.875f, l.coverPanelWidthDp, 0.001f)
            assertEquals(label, (l.pagesRightDp - l.pagesLeftDp), l.pagesWidthDp, 0.001f)
            if (w > 250f) {
                assertTrue(label, l.pagesWidthDp > reference.pagesWidthDp)
            }
            assertTrue(label, l.textWidthDp > previousTextWidth)
            previousTextWidth = l.textWidthDp

            // Height/cover/fonts stay at the 4x1 / 72 dp baseline.
            assertEquals(label, reference.bookHeightDp, l.bookHeightDp, 0.001f)
            assertEquals(label, reference.coverPanelHeightDp, l.coverPanelHeightDp, 0.001f)
            assertEquals(label, reference.boardHeightDp, l.boardHeightDp, 0.001f)
            assertEquals(label, reference.overhangDp, l.overhangDp, 0.001f)
            assertEquals(label, reference.lapDp, l.lapDp, 0.001f)
            assertEquals(label, reference.pagesHeightDp, l.pagesHeightDp, 0.001f)
            assertEquals(label, reference.ribbonWidthDp, l.ribbonWidthDp, 0.001f)
            assertEquals(label, reference.ribbonHeightDp, l.ribbonHeightDp, 0.001f)
            assertEquals(label, reference.titleFontSp, l.titleFontSp, 0.001f)
            assertEquals(label, reference.authorFontSp, l.authorFontSp, 0.001f)
            assertEquals(label, reference.timeFontSp, l.timeFontSp, 0.001f)
            assertEquals(label, reference.percentFontSp, l.percentFontSp, 0.001f)
            assertEquals(label, reference.pagesCountFontSp, l.pagesCountFontSp, 0.001f)
            assertEquals(label, reference.titleMaxLines, l.titleMaxLines)
            assertFalse(label, l.compact)
            assertTrue(label, l.showAuthor && l.showTime && l.showCurrentPage && l.showTotalPage)
        }

        // Taller cells fill the granted height while keeping the baseline
        // width scale and typography, centred vertically.
        listOf(266f to 109f, 500f to 109f, 250f to 200f).forEach { (w, h) ->
            val l = layout(
                w,
                h,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = 250f,
            )
            val label = "${w}x$h"
            val baseline = layout(250f, h, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
            assertEquals(label, baseline.bookHeightDp, l.bookHeightDp, 0.001f)
            assertEquals(label, baseline.pagesHeightDp, l.pagesHeightDp, 0.001f)
            assertEquals(label, baseline.titleFontSp, l.titleFontSp, 0.001f)
            assertEquals(label, baseline.authorFontSp, l.authorFontSp, 0.001f)
            assertEquals(label, baseline.timeFontSp, l.timeFontSp, 0.001f)
            assertEquals(label, baseline.percentFontSp, l.percentFontSp, 0.001f)
            assertEquals(label, baseline.pagesCountFontSp, l.pagesCountFontSp, 0.001f)
            assertEquals(label, baseline.titleMaxLines, l.titleMaxLines)
            assertEquals(label, (h - baseline.bookHeightDp) / 2f, l.bookTopDp, 0.001f)
            assertEquals(label, h / 2f, l.pagesTopDp + l.pagesHeightDp / 2f, 0.001f)
            assertTrue(label, l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.booksHeightSanity())
            assertBubble(l, label)
        }
    }

    @Test
    fun `width only keeps all fields at 2x1 narrow width without compact omission`() {
        val reference = layout(250f, 72f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val l = layout(
            110f,
            72f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )

        assertFalse(l.compact)
        assertTrue(l.showAuthor && l.showTime && l.showCurrentPage && l.showTotalPage)
        assertTrue(l.showPercent && l.showRibbon)
        // Fixed baseline type even at narrow width (not compact 7/10 sp).
        assertEquals(reference.titleFontSp, l.titleFontSp, 0.001f)
        assertEquals(reference.percentFontSp, l.percentFontSp, 0.001f)
        assertEquals(reference.bookHeightDp, l.bookHeightDp, 0.001f)
        assertTrue(l.pagesWidthDp > 0f)
        assertTrue(l.textWidthDp > 0f)
        assertTrue(l.progressContentWidthDp > 0f)
        assertTrue(l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
        assertInside("text left", l.textLeftDp, l.pagesLeftDp, l.pagesRightDp)
        assertInside("progress", l.progressContentLeftDp, l.pagesLeftDp, l.pagesRightDp)
        assertTrue(l.progressContentLeftDp + l.progressContentWidthDp <= l.pagesRightDp + 0.001f)
        assertBubble(l, "width only 2x1")
        assertTrue(l.titleMaxLines in 1..2)
        assertTrue(l.booksHeightSanity())
    }

    @Test
    fun `width only at a shorter cell matches keep aspect height cap and typography`() {
        // Owner bug: a granted cell below 72 dp used to uniformly shrink Width
        // only. Now it matches Keep aspect ratio at the same cell size (fills
        // 98% of the cell height) and stays that height when narrowed.
        val keepFloor = layout(250f, 40f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val floor = layout(
            250f,
            40f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )

        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, floor.resizeMode)
        assertEquals(0.98f * 40f, floor.bookHeightDp, 0.001f)
        assertEquals(keepFloor.bookHeightDp, floor.bookHeightDp, 0.001f)
        assertEquals(keepFloor.bookTopDp, floor.bookTopDp, 0.001f)
        assertEquals(keepFloor.pagesHeightDp, floor.pagesHeightDp, 0.001f)
        assertEquals(keepFloor.leftWidthDp, floor.leftWidthDp, 0.001f)
        assertEquals(keepFloor.coverPanelWidthDp, floor.coverPanelWidthDp, 0.001f)
        assertEquals(keepFloor.coverPanelHeightDp, floor.coverPanelHeightDp, 0.001f)
        assertEquals(keepFloor.boardHeightDp, floor.boardHeightDp, 0.001f)
        assertEquals(keepFloor.ribbonWidthDp, floor.ribbonWidthDp, 0.001f)
        assertEquals(keepFloor.titleFontSp, floor.titleFontSp, 0.001f)
        assertEquals(keepFloor.authorFontSp, floor.authorFontSp, 0.001f)
        assertEquals(keepFloor.percentFontSp, floor.percentFontSp, 0.001f)
        assertEquals(keepFloor.pagesCountFontSp, floor.pagesCountFontSp, 0.001f)
        assertTrue(floor.bookTopDp >= 0f)
        assertTrue(floor.bookTopDp + floor.bookHeightDp <= 40f + 0.001f)
        assertTrue(floor.textBlockHeightDp <= floor.pagesHeightDp + 0.001f)
        assertTrue(floor.titleMaxLines in 1..2)
        assertBubble(floor, "width only floor")
        assertTrue(floor.booksHeightSanity())

        val narrowed = layout(
            180f,
            40f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )
        assertEquals(floor.bookHeightDp, narrowed.bookHeightDp, 0.001f)
        assertEquals(floor.titleFontSp, narrowed.titleFontSp, 0.001f)
        assertEquals(
            expectedBookWidth(180f, floor.percentFontSp),
            narrowed.bookWidthDp,
            0.001f,
        )
        assertTrue(narrowed.booksHeightSanity())
    }

    @Test
    fun `width only matches keep aspect geometry and type exactly at the same cell size`() {
        // Owner bug: at the same widget size the two modes must look identical
        // in height, cover size and typography; they only differ in how width
        // resizes. With baseline width == granted width every layout field is
        // identical.
        listOf(
            110f to 72f,
            172f to 72f,
            250f to 72f,
            266f to 109f,
            355f to 109f,
            355f to 72f,
            320f to 100f,
            250f to 60f,
            180f to 40f,
            110f to 40f,
        ).forEach { (w, h) ->
            val label = "${w}x$h"
            val keep = layout(w, h, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
            val widthOnly = layout(
                w,
                h,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = w,
            )
            assertEquals(label, w, widthOnly.resizeBaselineWidthDp, 0.001f)
            assertEquals(label, keep.copy(resizeMode = BookEdgeResizeMode.WIDTH_ONLY), widthOnly)
        }
    }

    @Test
    fun `width only holds the wide cell height and scale while width flexes`() {
        // Owner's wide 4x1-like case: 355x109 Keep aspect ratio fills the cell
        // height (~107 dp) with larger cover/fonts. Width only selected there
        // matches it, then keeps that height/scale when resized to any width.
        val baselineW = 355f
        val h = 109f
        val baselineKeep = layout(baselineW, h, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val baselineWidthOnly = layout(
            baselineW,
            h,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = baselineW,
        )
        assertEquals(baselineKeep.copy(resizeMode = BookEdgeResizeMode.WIDTH_ONLY), baselineWidthOnly)
        assertEquals(0.98f * h, baselineKeep.bookHeightDp, 0.001f)
        assertTrue(baselineKeep.bookHeightDp > 57.5f)
        assertTrue(baselineKeep.titleFontSp > 8.74f)
        assertTrue(baselineKeep.leftWidthDp > 36.34f)

        listOf(110f, 172f, 266f, 500f).forEach { w ->
            val l = layout(
                w,
                h,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = baselineW,
            )
            val label = "${w}x$h vs ${baselineW}x$h"
            assertEquals(label, baselineKeep.bookHeightDp, l.bookHeightDp, 0.001f)
            val expectedLeft = baselineKeep.leftWidthDp.coerceAtMost(l.bookWidthDp * 0.35f)
            val expectedHinge = (expectedLeft * 0.078f)
                .coerceAtLeast(minOf(1.5f, expectedLeft * 0.25f))
                .coerceAtMost(expectedLeft * 0.25f)
            assertEquals(label, expectedLeft, l.leftWidthDp, 0.001f)
            assertEquals(label, expectedHinge, l.hingeWidthDp, 0.001f)
            assertEquals(label, expectedLeft - expectedHinge, l.spineWidthDp, 0.001f)
            assertEquals(label, (expectedLeft - expectedHinge) * 0.875f, l.coverPanelWidthDp, 0.001f)
            assertEquals(label, baselineKeep.coverPanelHeightDp, l.coverPanelHeightDp, 0.001f)
            assertEquals(label, baselineKeep.boardHeightDp, l.boardHeightDp, 0.001f)
            assertEquals(label, baselineKeep.overhangDp, l.overhangDp, 0.001f)
            assertEquals(label, baselineKeep.lapDp, l.lapDp, 0.001f)
            assertEquals(label, baselineKeep.pagesHeightDp, l.pagesHeightDp, 0.001f)
            assertEquals(label, baselineKeep.ribbonWidthDp, l.ribbonWidthDp, 0.001f)
            assertEquals(label, baselineKeep.ribbonHeightDp, l.ribbonHeightDp, 0.001f)
            assertEquals(label, baselineKeep.titleFontSp, l.titleFontSp, 0.001f)
            assertEquals(label, baselineKeep.authorFontSp, l.authorFontSp, 0.001f)
            assertEquals(label, baselineKeep.timeFontSp, l.timeFontSp, 0.001f)
            assertEquals(label, baselineKeep.percentFontSp, l.percentFontSp, 0.001f)
            assertEquals(label, baselineKeep.pagesCountFontSp, l.pagesCountFontSp, 0.001f)
            assertEquals(label, baselineKeep.titleMaxLines, l.titleMaxLines)
            assertEquals(label, baselineKeep.compact, l.compact)
            assertEquals(label, baselineKeep.textBlockHeightDp, l.textBlockHeightDp, 0.001f)
            // Width flexes with the granted cell; vertical position stays centred.
            assertEquals(
                label,
                expectedBookWidth(w, baselineKeep.percentFontSp),
                l.bookWidthDp,
                0.001f,
            )
            assertEquals(
                label,
                expectedBookLeft(w, l.bookWidthDp, baselineKeep.percentFontSp),
                l.bookLeftDp,
                0.001f,
            )
            assertEquals(label, (h - baselineKeep.bookHeightDp) / 2f, l.bookTopDp, 0.001f)
            assertEquals(label, l.bookLeftDp + l.leftWidthDp, l.pagesLeftDp, 0.001f)
            assertEquals(
                label,
                l.bookLeftDp + l.bookWidthDp - l.overhangDp,
                l.pagesRightDp,
                0.001f,
            )
            assertTrue(label, l.pagesWidthDp > 0f)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
            assertTrue(label, l.booksHeightSanity())
            assertBubble(l, label)
        }

        // Also verify the short-cell regime from the owner's screenshot:
        // 355x60 Keep aspect ratio fills 98% of cell height (58.8 dp),
        // and Width only keeps that height/type when narrowed to 172 dp.
        val shortKeep = layout(baselineW, 60f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val shortNarrow = layout(
            172f,
            60f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = baselineW,
        )
        assertEquals(0.98f * 60f, shortKeep.bookHeightDp, 0.001f)
        assertEquals(shortKeep.bookHeightDp, shortNarrow.bookHeightDp, 0.001f)
        assertEquals(shortKeep.titleFontSp, shortNarrow.titleFontSp, 0.001f)
        assertEquals(shortKeep.percentFontSp, shortNarrow.percentFontSp, 0.001f)
        assertEquals(
            expectedBookWidth(172f, shortKeep.percentFontSp),
            shortNarrow.bookWidthDp,
            0.001f,
        )
        assertTrue(shortKeep.titleFontSp > 8.74f)
        assertTrue(shortNarrow.booksHeightSanity())
    }

    @Test
    fun `width only empty and mihon states keep fixed baseline and full page text width`() {
        val normal = layout(
            250f,
            72f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )
        val mihon = layout(
            250f,
            72f,
            hasAuthor = false,
            hasTime = false,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )
        val empty = layout(
            250f,
            72f,
            hasAuthor = false,
            hasTime = false,
            hasPages = false,
            progressFraction = 0f,
            showProgress = false,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )

        assertFalse(mihon.showAuthor || mihon.showTime)
        assertTrue(mihon.showCurrentPage && mihon.showTotalPage)
        assertFalse(empty.showRibbon || empty.showPercent || empty.showCurrentPage || empty.showTotalPage)
        assertEquals(0f, empty.progressColumnWidthDp, 0.001f)
        assertEquals(empty.pagesTopDp, empty.fillBottomDp, 0.001f)
        assertTrue(empty.textWidthDp > normal.textWidthDp)
        assertEquals(normal.bookHeightDp, empty.bookHeightDp, 0.001f)
        assertEquals(normal.titleFontSp, empty.titleFontSp, 0.001f)
        assertTrue(empty.textLeftDp >= empty.pagesLeftDp)
        assertTrue(empty.textLeftDp + empty.textWidthDp <= empty.pagesRightDp + 0.001f)
        assertTrue(empty.textBlockHeightDp <= empty.pagesHeightDp + 0.001f)
    }

}
