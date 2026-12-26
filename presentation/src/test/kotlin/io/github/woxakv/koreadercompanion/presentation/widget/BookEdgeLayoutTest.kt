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

    private fun BookEdgeLayout.percentLineHeightDp(): Float =
        percentFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR

    @Test
    fun `4x1 default geometry matches the approved mock proportions`() {
        val l = layout(250f, 72f, progressFraction = 0.67f)

        // Book: 92% of width, 4:1 aspect cap (the 880x440 mock's book aspect),
        // vertically centered inside the transparent widget.
        assertEquals(230f, l.bookWidthDp, 0.001f)
        assertEquals(10f, l.bookLeftDp, 0.001f)
        assertEquals(57.5f, l.bookHeightDp, 0.001f)
        assertEquals(7.25f, l.bookTopDp, 0.001f)

        // Left section: min(15.8% bookW, 106% bookH); hinge 7.8% of it.
        val left = 230f * 0.158f
        assertEquals(left, l.leftWidthDp, 0.001f)
        val hinge = left * 0.078f
        assertEquals(hinge, l.hingeWidthDp, 0.001f)
        assertEquals(left - hinge, l.spineWidthDp, 0.001f)
        assertEquals(10f + left - hinge, l.hingeLeftDp, 0.001f)

        // Cover-art panel inset 5.5% top / 5.5% right / 7.5% bottom / 7% left
        // of the leather spine.
        assertEquals(10f + l.spineWidthDp * 0.07f, l.coverPanelLeftDp, 0.001f)
        assertEquals(7.25f + 57.5f * 0.055f, l.coverPanelTopDp, 0.001f)
        assertEquals(l.spineWidthDp * 0.875f, l.coverPanelWidthDp, 0.001f)
        assertEquals(57.5f * 0.87f, l.coverPanelHeightDp, 0.001f)

        // Right part: board 7.1%, overhang 6.2%, lap 1.1% of book height.
        val board = 57.5f * 0.071f
        val overhang = 57.5f * 0.062f
        val lap = 57.5f * 0.011f
        assertEquals(board, l.boardHeightDp, 0.001f)
        assertEquals(overhang, l.overhangDp, 0.001f)
        assertEquals(lap, l.lapDp, 0.001f)
        assertEquals(10f + left, l.pagesLeftDp, 0.001f)
        assertEquals(240f - overhang, l.pagesRightDp, 0.001f)
        assertEquals(7.25f + board, l.pagesTopDp, 0.001f)
        assertEquals(7.25f + 57.5f - board, l.pagesBottomDp, 0.001f)
        assertEquals(l.pagesLeftDp - lap, l.topCoverLeftDp, 0.001f)
        assertEquals(240f, l.topCoverLeftDp + l.topCoverWidthDp, 0.001f)
        assertEquals(l.pagesBottomDp, l.bottomCoverTopDp, 0.001f)

        // Fonts from min(cqw, cqh) of the pages container (with Android floors).
        val pagesW = l.pagesWidthDp
        val pagesH = l.pagesHeightDp
        assertEquals(minOf(pagesW * 0.046f, pagesH * 0.311f), l.titleFontSp, 0.001f)
        assertEquals(minOf(pagesW * 0.0275f, pagesH * 0.176f), l.authorFontSp, 0.001f)
        assertEquals(minOf(pagesW * 0.0235f, pagesH * 0.150f), l.timeFontSp, 0.001f)
        assertEquals(minOf(pagesW * 0.069f, pagesH * 0.438f), l.percentFontSp, 0.001f)
        assertEquals(minOf(pagesW * 0.0335f, pagesH * 0.213f), l.pagesCountFontSp, 0.001f)

        assertTrue(l.showAuthor)
        assertTrue(l.showTime)
        assertTrue(l.showCurrentPage)
        assertTrue(l.showTotalPage)
        assertTrue(l.showPercent)
        assertTrue(l.showRibbon)
        assertFalse(l.compact)
        assertEquals(2, l.titleMaxLines)

        // Progress column: 1% left + 3.2% right padding around the measured
        // widest content (max(percent 16, current 12, total 12) = 16 dp).
        val expectedCol = 16f + pagesW * 0.01f + pagesW * 0.032f
        assertEquals(expectedCol, l.progressColumnWidthDp, 0.001f)
        assertEquals(l.pagesRightDp - expectedCol, l.progressColumnLeftDp, 0.001f)
        assertEquals(l.progressColumnLeftDp + pagesW * 0.01f, l.progressContentLeftDp, 0.001f)

        // Green fill boundary follows progress: fillBottom = 67% down the pages.
        assertEquals(0.67f, l.progressFraction, 0.001f)
        assertEquals(l.pagesTopDp + pagesH * 0.67f, l.fillBottomDp, 0.001f)

        // Current page is pinned top-right, total page bottom-right, and the
        // percentage rides the fill boundary inside its safe travel zone.
        val numberLineH = l.pagesCountFontSp * BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR
        assertEquals(numberLineH, l.pageNumberLineHeightDp, 0.001f)
        val cornerPad = (pagesH * 0.03f).coerceIn(0.8f, 5f)
        val safeGap = (pagesH * 0.012f).coerceIn(0.5f, 2.5f)
        val pctLineH = l.percentLineHeightDp()
        assertEquals(l.pagesTopDp + cornerPad, l.currentPageTopDp, 0.001f)
        assertEquals(l.pagesBottomDp - cornerPad - numberLineH, l.totalPageTopDp, 0.001f)
        assertEquals(
            l.pagesTopDp + cornerPad + numberLineH + safeGap + pctLineH / 2f,
            l.percentSafeTopDp,
            0.001f,
        )
        assertEquals(
            l.pagesBottomDp - cornerPad - numberLineH - safeGap - pctLineH / 2f,
            l.percentSafeBottomDp,
            0.001f,
        )
        assertEquals(
            l.fillBottomDp.coerceIn(l.percentSafeTopDp, l.percentSafeBottomDp),
            l.percentCenterDp,
            0.001f,
        )
        // At 67% the boundary is below the safe zone, so the percentage clamps
        // just above the total-page number (the v9-style safe zone).
        assertEquals(l.percentSafeBottomDp, l.percentCenterDp, 0.001f)
        assertEquals(l.percentCenterDp - pctLineH / 2f, l.percentTopDp, 0.001f)
        assertInside("percent top", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside("percent bottom", l.percentTopDp + pctLineH, l.pagesTopDp, l.pagesBottomDp + 0.001f)
        // Corner labels do not overlap the percentage band.
        assertTrue(l.currentPageTopDp + numberLineH <= l.percentTopDp + 0.001f)
        assertTrue(l.percentTopDp + pctLineH <= l.totalPageTopDp + 0.001f)
        assertTrue(l.currentPageTopDp + numberLineH <= l.totalPageTopDp + 0.001f)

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
            assertTrue(label, l.percentCenterDp >= l.percentSafeTopDp - 0.001f)
            assertTrue(label, l.percentCenterDp <= l.percentSafeBottomDp + 0.001f)
            assertTrue(label, l.percentTopDp >= l.currentPageTopDp + l.pageNumberLineHeightDp - 0.001f)
            assertTrue(
                label,
                l.percentTopDp + l.percentLineHeightDp() <= l.totalPageTopDp + 0.001f,
            )
        }

        // Clamped at the ends and free to ride the boundary in the middle.
        assertEquals(layouts.first().percentSafeTopDp, layouts.first().percentCenterDp, 0.001f)
        assertEquals(layouts.last().percentSafeBottomDp, layouts.last().percentCenterDp, 0.001f)
        val half = layouts[progressValues.indexOf(0.5f)]
        assertTrue(half.fillBottomDp in half.percentSafeTopDp..half.percentSafeBottomDp)
        assertEquals(half.fillBottomDp, half.percentCenterDp, 0.001f)

        // Monotonic non-decreasing travel with reading progress.
        layouts.zipWithNext { a, b ->
            assertTrue(
                "progress ${a.progressFraction} -> ${b.progressFraction}",
                b.percentCenterDp >= a.percentCenterDp - 0.001f,
            )
        }
        assertTrue(layouts.last().percentCenterDp > layouts.first().percentCenterDp)
        // Progress is clamped defensively into 0..1.
        assertEquals(0f, layout(250f, 72f, progressFraction = -0.5f).progressFraction, 0.001f)
        assertEquals(1f, layout(250f, 72f, progressFraction = 1.7f).progressFraction, 0.001f)
    }

    @Test
    fun `floor 40dp height keeps all fields and clamps title to one line`() {
        val l = layout(250f, 40f)

        // Height-limited: book 38 dp tall (95% of 40), width still 230 dp.
        assertEquals(230f, l.bookWidthDp, 0.001f)
        assertEquals(38f, l.bookHeightDp, 0.001f)
        assertEquals(1f, l.bookTopDp, 0.001f)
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
        assertInside("percent top", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside(
            "percent bottom",
            l.percentTopDp + l.percentLineHeightDp(),
            l.pagesTopDp,
            l.pagesBottomDp + 0.001f,
        )
        assertInside("current page top", l.currentPageTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertInside("total page top", l.totalPageTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertEquals(l.pagesTopDp + l.pagesHeightDp * 0.67f, l.fillBottomDp, 0.001f)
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

        assertEquals(460f, l.bookWidthDp, 0.001f)
        // 95% of 72 = 68.4 < bookW/4 = 115 -> height-limited.
        assertEquals(68.4f, l.bookHeightDp, 0.001f)
        val pagesW = l.pagesWidthDp
        val pagesH = l.pagesHeightDp
        // Percent is height-term bound at 500x72 (43.8% pagesH < 6.9% pagesW).
        assertEquals(pagesH * 0.438f, l.percentFontSp, 0.001f)
        assertTrue(l.percentFontSp > 24f)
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
        // Without corner page numbers the percentage can still travel between
        // the small corner margins (limited by its own large line box).
        assertTrue(l.percentSafeBottomDp - l.percentSafeTopDp > l.pagesHeightDp * 0.25f)
        assertTrue(l.percentTopDp + l.percentLineHeightDp() <= l.pagesBottomDp + 0.001f)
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
            assertInside("$label percent top", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
            assertTrue(label, l.percentTopDp + l.percentLineHeightDp() <= l.totalPageTopDp + 0.001f)
            assertTrue(label, l.currentPageTopDp + l.pageNumberLineHeightDp <= l.percentTopDp + 0.001f)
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
        // No corner labels -> wider percentage safe travel zone.
        assertTrue(
            withoutPages.percentSafeBottomDp - withoutPages.percentSafeTopDp >=
                withPages.percentSafeBottomDp - withPages.percentSafeTopDp,
        )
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
            assertTrue(label, l.percentCenterDp.isFinite())
            assertTrue(label, l.percentSafeBottomDp >= l.percentSafeTopDp - 0.001f)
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
        assertEquals(34f, huge.percentFontSp, 0.001f)
        assertEquals(13f, huge.authorFontSp, 0.001f)
        assertEquals(11f, huge.timeFontSp, 0.001f)
        assertEquals(16f, huge.pagesCountFontSp, 0.001f)
    }

    @Test
    fun `larger system font scale reduces title lines so text still fits`() {
        val normal = layout(180f, 72f)
        val large = layout(180f, 72f, fontScale = 1.3f)

        assertEquals(2, normal.titleMaxLines)
        assertEquals(1, large.titleMaxLines)
        assertTrue(large.textBlockHeightDp <= large.pagesHeightDp + 0.001f)
        assertTrue(large.textTopDp >= large.pagesTopDp - 0.001f)
        assertTrue(large.percentTopDp >= large.pagesTopDp - 0.001f)
        assertTrue(large.textBlockHeightDp <= normal.pagesHeightDp)
        // Larger corner numbers and percentage still keep the percent inside
        // the pages and non-overlapping with the corner labels.
        assertTrue(large.percentTopDp + large.percentLineHeightDp() <= large.totalPageTopDp + 0.001f)
        assertTrue(large.currentPageTopDp + large.pageNumberLineHeightDp <= large.percentTopDp + 0.001f)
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
        assertEquals(keep.percentTopDp, widthOnly.percentTopDp, 0.001f)
        assertEquals(keep.percentCenterDp, widthOnly.percentCenterDp, 0.001f)
    }

    @Test
    fun `width only keeps book height cover panel and fonts fixed across widths and tall cells`() {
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
            assertEquals(label, w * BOOK_EDGE_BOOK_WIDTH_FRACTION, l.bookWidthDp, 0.001f)
            assertEquals(label, (w - l.bookWidthDp) / 2f + l.leftWidthDp, l.pagesLeftDp, 0.001f)
            assertEquals(
                label,
                (w - l.bookWidthDp) / 2f + l.bookWidthDp - l.overhangDp,
                l.pagesRightDp,
                0.001f,
            )
            assertEquals(label, reference.leftWidthDp, l.leftWidthDp, 0.001f)
            assertEquals(label, (l.pagesRightDp - l.pagesLeftDp), l.pagesWidthDp, 0.001f)
            if (w > 250f) {
                assertTrue(label, l.pagesWidthDp > reference.pagesWidthDp)
            }
            assertTrue(label, l.textWidthDp > previousTextWidth)
            previousTextWidth = l.textWidthDp

            // Height/cover/fonts stay at the 4x1 / 72 dp baseline.
            assertEquals(label, reference.bookHeightDp, l.bookHeightDp, 0.001f)
            assertEquals(label, reference.hingeWidthDp, l.hingeWidthDp, 0.001f)
            assertEquals(label, reference.spineWidthDp, l.spineWidthDp, 0.001f)
            assertEquals(label, reference.coverPanelWidthDp, l.coverPanelWidthDp, 0.001f)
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

        // Taller cells keep the same baseline and simply centre it vertically.
        listOf(266f to 109f, 500f to 109f, 250f to 200f).forEach { (w, h) ->
            val l = layout(
                w,
                h,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = 250f,
            )
            val label = "${w}x$h"
            assertEquals(label, reference.bookHeightDp, l.bookHeightDp, 0.001f)
            assertEquals(label, reference.pagesHeightDp, l.pagesHeightDp, 0.001f)
            assertEquals(label, reference.titleFontSp, l.titleFontSp, 0.001f)
            assertEquals(label, reference.percentFontSp, l.percentFontSp, 0.001f)
            assertEquals(label, (h - reference.bookHeightDp) / 2f, l.bookTopDp, 0.001f)
            assertEquals(label, h / 2f, l.pagesTopDp + l.pagesHeightDp / 2f, 0.001f)
            assertTrue(label, l.textBlockHeightDp <= l.pagesHeightDp + 0.001f)
            assertTrue(label, l.textWidthDp > 0f)
            assertTrue(label, l.booksHeightSanity())
            assertInside(label + " percent", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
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
        assertInside("percent", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
        assertTrue(l.titleMaxLines in 1..2)
        assertTrue(l.booksHeightSanity())
    }

    @Test
    fun `width only at a shorter cell matches keep aspect height cap and typography`() {
        // Owner bug: a granted cell below 72 dp used to uniformly shrink Width
        // only. Now it matches Keep aspect ratio at the same cell size (fills
        // 95% of the cell height) and stays that height when narrowed.
        val keepFloor = layout(250f, 40f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val floor = layout(
            250f,
            40f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )

        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, floor.resizeMode)
        assertEquals(0.95f * 40f, floor.bookHeightDp, 0.001f)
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
        assertInside("percent", floor.percentTopDp, floor.pagesTopDp, floor.pagesBottomDp)
        assertTrue(floor.booksHeightSanity())

        val narrowed = layout(
            180f,
            40f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )
        assertEquals(floor.bookHeightDp, narrowed.bookHeightDp, 0.001f)
        assertEquals(floor.titleFontSp, narrowed.titleFontSp, 0.001f)
        assertEquals(180f * BOOK_EDGE_BOOK_WIDTH_FRACTION, narrowed.bookWidthDp, 0.001f)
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
        // Owner's wide 4x1-like case: 355x109 Keep aspect ratio is ~82 dp tall
        // with larger cover/fonts. Width only selected there matches it, then
        // keeps that height/scale when resized to any width.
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
        assertEquals(0.23f * baselineW, baselineKeep.bookHeightDp, 0.001f)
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
            assertEquals(label, baselineKeep.leftWidthDp, l.leftWidthDp, 0.001f)
            assertEquals(label, baselineKeep.hingeWidthDp, l.hingeWidthDp, 0.001f)
            assertEquals(label, baselineKeep.spineWidthDp, l.spineWidthDp, 0.001f)
            assertEquals(label, baselineKeep.coverPanelWidthDp, l.coverPanelWidthDp, 0.001f)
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
            assertEquals(label, w * BOOK_EDGE_BOOK_WIDTH_FRACTION, l.bookWidthDp, 0.001f)
            assertEquals(label, (w - l.bookWidthDp) / 2f, l.bookLeftDp, 0.001f)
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
            assertInside(label + " percent", l.percentTopDp, l.pagesTopDp, l.pagesBottomDp)
        }

        // Also verify the height-limited short-cell regime from the owner's
        // screenshot: 355x60 Keep aspect ratio fills 95% of cell height (57 dp),
        // and Width only keeps that height/type when narrowed to 172 dp.
        val shortKeep = layout(baselineW, 60f, resizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        val shortNarrow = layout(
            172f,
            60f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = baselineW,
        )
        assertEquals(0.95f * 60f, shortKeep.bookHeightDp, 0.001f)
        assertEquals(shortKeep.bookHeightDp, shortNarrow.bookHeightDp, 0.001f)
        assertEquals(shortKeep.titleFontSp, shortNarrow.titleFontSp, 0.001f)
        assertEquals(shortKeep.percentFontSp, shortNarrow.percentFontSp, 0.001f)
        assertEquals(172f * BOOK_EDGE_BOOK_WIDTH_FRACTION, shortNarrow.bookWidthDp, 0.001f)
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
