package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BookEdgeBookmarkRendererTest {

    private fun layout(
        widthDp: Float = 250f,
        heightDp: Float = 72f,
        hasAuthor: Boolean = true,
        hasTime: Boolean = true,
        hasPages: Boolean = true,
        pageNumberTextWidthDp: Float = 16f,
        progressFraction: Float = 0.67f,
        showProgress: Boolean = true,
    ): BookEdgeBookmarkLayout = bookEdgeBookmarkLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = hasAuthor,
        hasTime = hasTime,
        hasPages = hasPages,
        pageNumberTextWidthDp = pageNumberTextWidthDp,
        progressFraction = progressFraction,
        showProgress = showProgress,
    )

    private fun pixel(bitmap: Bitmap, layout: BookEdgeBookmarkLayout, xDp: Float, yDp: Float): Int {
        val book = layout.book
        val x = (xDp * bitmap.width / book.widthDp).toInt().coerceIn(0, bitmap.width - 1)
        val y = (yDp * bitmap.height / book.heightDp).toInt().coerceIn(0, bitmap.height - 1)
        return bitmap.getPixel(x, y)
    }

    @Test
    fun `full-cell book is opaque across the removed bubble gutter and transparent outside`() {
        val l = layout(260.8f, 108.8f)
        val bitmap = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)
        val book = l.book

        // Cell margins and corners stay transparent.
        assertEquals(0, Color.alpha(pixel(bitmap, l, 0.2f, 0.5f)))
        assertEquals(0, Color.alpha(pixel(bitmap, l, 0.2f, book.heightDp - 0.5f)))
        assertEquals(0, Color.alpha(pixel(bitmap, l, book.widthDp - 0.2f, book.heightDp - 0.5f)))

        // The old Book Edge bubble gutter is now part of the pages/book.
        val old = bookEdgeLayout(
            widthDp = 260.8f,
            heightDp = 108.8f,
            hasAuthor = true,
            hasTime = true,
            hasPages = true,
            percentTextWidthDp = 16f,
            pageNumbersTextWidthDp = 26f,
            progressFraction = 0.67f,
        )
        val gutterX = old.bookLeftDp + old.bookWidthDp + 6f
        val probeY = book.pagesTopDp + book.pagesHeightDp * 0.25f
        assertTrue("probe should be in new full-width book", gutterX < book.pagesRightDp)
        val gutterPixel = pixel(bitmap, l, gutterX, probeY)
        assertEquals(0xFF, Color.alpha(gutterPixel))
        assertTrue("pages green fill fills former gutter", Color.green(gutterPixel) > Color.red(gutterPixel))

        // Straight right page edge: opaque inside, transparent just outside at mid-height.
        val edgeY = book.pagesTopDp + book.pagesHeightDp * 0.2f
        assertEquals(0xFF, Color.alpha(pixel(bitmap, l, book.pagesRightDp - 1.5f, edgeY)))
        assertEquals(0, Color.alpha(pixel(bitmap, l, book.pagesRightDp + 1f, edgeY)))
    }

    @Test
    fun `no white percentage bubble is drawn anywhere in the bitmap`() {
        listOf(0.22f, 0.67f, 0.96f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            assertFalse("progress=$progress showPercent", l.book.showPercent)
            assertEquals(0f, l.book.bubbleBodyWidthDp, 0.001f)
            assertEquals(0f, l.book.bubbleBodyHeightDp, 0.001f)
            val bitmap = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)

            // The removed bubble was an opaque pure-white pill with a black
            // border; the book materials never produce opaque pure white.
            var whitePixels = 0
            var y = 0
            while (y < bitmap.height) {
                var x = 0
                while (x < bitmap.width) {
                    val c = bitmap.getPixel(x, y)
                    if (Color.alpha(c) > 250 &&
                        Color.red(c) > 248 &&
                        Color.green(c) > 248 &&
                        Color.blue(c) > 248
                    ) {
                        whitePixels++
                    }
                    x++
                }
                y++
            }
            assertEquals("progress=$progress white bubble pixels", 0, whitePixels)
        }
    }

    @Test
    fun `ribbon is plain dark green with no gold trim hairlines rule or baked number`() {
        listOf(0.22f, 0.67f, 0.70f, 0.75f, 0.90f, 0.96f, 0.99f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val bitmap = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)
            val label = "progress=$progress"
            assertTrue(label, book.showRibbon)
            assertTrue(label, l.showPageNumber)
            assertEquals(label, progress >= BOOK_EDGE_BOOKMARK_FLIP_THRESHOLD, book.ribbonFlipped)

            // Optically dark green ribbon interior, including top edge (no
            // gilded trim) and side edges (no gold hairlines) and centre (no
            // gold rule/baked num) across the full-width body above the notch.
            val xStart = book.ribbonLeftDp + book.ribbonWidthDp * 0.15f
            val xEnd = book.ribbonLeftDp + book.ribbonWidthDp * 0.85f
            val yStart = book.ribbonTopDp + 0.2f
            val yEnd = book.ribbonTopDp + book.ribbonHeightDp * 0.70f
            var warmGold = 0
            var brightWarm = 0
            var y = yStart
            while (y <= yEnd) {
                var x = xStart
                while (x <= xEnd) {
                    val c = pixel(bitmap, l, x, y)
                    if (Color.alpha(c) == 0xFF) {
                        val r = Color.red(c)
                        val g = Color.green(c)
                        val b = Color.blue(c)
                        if (r > 130 && r > g + 15 && g > b + 25) warmGold++
                        if (r > 180 && g > 150 && b > 80) brightWarm++
                    }
                    x += 0.2f
                }
                y += 0.15f
            }
            assertEquals("$label gold trim/accent pixels", 0, warmGold)
            assertEquals("$label bright warm pixels", 0, brightWarm)

            // Topmost ribbon row is still dark green (plain ribbon top, not gold).
            val topCenter = pixel(
                bitmap,
                l,
                book.ribbonLeftDp + book.ribbonWidthDp * 0.5f,
                book.ribbonTopDp + 0.7f,
            )
            assertEquals(label, 0xFF, Color.alpha(topCenter))
            val topBrightness = Color.red(topCenter) + Color.green(topCenter) + Color.blue(topCenter)
            assertTrue("$label plain dark top, was $topBrightness", topBrightness < 300)
            assertTrue("$label top green-ish", Color.green(topCenter) >= Color.blue(topCenter))

            // Ribbon is widened per Option A compared with the Book Edge layout.
            val old = bookEdgeLayout(
                widthDp = 260.8f,
                heightDp = 108.8f,
                hasAuthor = true,
                hasTime = true,
                hasPages = true,
                percentTextWidthDp = 16f,
                pageNumbersTextWidthDp = 26f,
                progressFraction = progress,
            )
            assertTrue(label, book.ribbonWidthDp > old.ribbonWidthDp * 1.1f)
        }
    }

    @Test
    fun `below 70 percent ribbon hangs down with top edge on the boundary and V-notch at bottom`() {
        listOf(0.22f, 0.50f, 0.67f, 0.69f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val bitmap = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)
            val label = "progress=$progress"
            val x = book.ribbonLeftDp + book.ribbonWidthDp * 0.5f

            assertFalse(label, book.ribbonFlipped)
            assertEquals(label, book.fillBottomDp, book.ribbonTopDp, 0.001f)
            assertTrue(label, book.showRibbon)
            assertTrue(label, book.ribbonHeightDp > 1f)
            assertTrue(label, l.showPageNumber)
            val below = book.pagesBottomDp - book.fillBottomDp
            val gap = book.pagesHeightDp * 0.046f
            val expectedH = minOf(
                book.pagesHeightDp * 0.45f,
                if (below > gap) below - gap else below,
            )
            assertEquals(label, expectedH, book.ribbonHeightDp, 0.001f)

            val above = pixel(bitmap, l, x, book.fillBottomDp - 2f)
            assertEquals(label, 0xFF, Color.alpha(above))
            assertTrue("$label above boundary green", Color.green(above) > Color.red(above))

            val inside = pixel(
                bitmap,
                l,
                x,
                book.ribbonTopDp + minOf(1.2f, book.ribbonHeightDp * 0.35f),
            )
            assertEquals(label, 0xFF, Color.alpha(inside))
            val brightness = Color.red(inside) + Color.green(inside) + Color.blue(inside)
            assertTrue("$label ribbon dark, brightness=$brightness", brightness < 260)
            assertTrue("$label ribbon green-ish", Color.green(inside) >= Color.blue(inside))

            // Hanging ribbon keeps its bottom V-notch: near the bottom the
            // centre is open cream while the side edge is still ribbon.
            val notchY = book.ribbonTopDp + book.ribbonHeightDp * 0.80f
            val notchCenter = pixel(bitmap, l, x, notchY)
            assertEquals(label, 0xFF, Color.alpha(notchCenter))
            val notchCenterBrightness =
                Color.red(notchCenter) + Color.green(notchCenter) + Color.blue(notchCenter)
            assertTrue(
                "$label notch centre should be cream, brightness=$notchCenterBrightness",
                notchCenterBrightness > 420,
            )
            val notchSide = pixel(
                bitmap,
                l,
                book.ribbonLeftDp + book.ribbonWidthDp * 0.12f,
                notchY,
            )
            assertEquals(label, 0xFF, Color.alpha(notchSide))
            val notchSideBrightness =
                Color.red(notchSide) + Color.green(notchSide) + Color.blue(notchSide)
            assertTrue(
                "$label notch side should be dark ribbon, brightness=$notchSideBrightness",
                notchSideBrightness < 260,
            )
        }
    }

    @Test
    fun `at or above 70 percent ribbon flips - bottom edge on boundary and V-notch at top`() {
        listOf(0.70f, 0.75f, 0.90f, 0.96f, 0.99f).forEach { progress ->
            val l = layout(260.8f, 108.8f, progressFraction = progress)
            val book = l.book
            val bitmap = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)
            val label = "progress=$progress"

            assertTrue(label, book.ribbonFlipped)
            assertTrue(label, book.showRibbon)
            assertTrue(label, l.showPageNumber)
            assertTrue(label, book.showCurrentPage)
            assertEquals(label, book.pagesHeightDp * 0.45f, book.ribbonHeightDp, 0.001f)
            assertEquals(label, book.fillBottomDp, book.ribbonTopDp + book.ribbonHeightDp, 0.001f)
            assertTrue(label, book.ribbonTopDp < book.fillBottomDp)
            assertTrue(label, book.ribbonTopDp >= book.pagesTopDp - 0.001f)

            // Bottom edge (straight) sits on the fill boundary: just above it
            // the ribbon is dark green; just below it is the cream page.
            val bottomX = book.ribbonLeftDp + book.ribbonWidthDp * 0.25f
            val aboveBottom = pixel(bitmap, l, bottomX, book.fillBottomDp - 1.2f)
            assertEquals(label, 0xFF, Color.alpha(aboveBottom))
            val bottomBrightness =
                Color.red(aboveBottom) + Color.green(aboveBottom) + Color.blue(aboveBottom)
            assertTrue("$label flipped ribbon bottom dark, brightness=$bottomBrightness", bottomBrightness < 260)
            assertTrue(label, Color.green(aboveBottom) >= Color.blue(aboveBottom))
            if (progress <= 0.96f) {
                val belowBoundary = pixel(bitmap, l, bottomX, book.fillBottomDp + 1.2f)
                assertEquals(label, 0xFF, Color.alpha(belowBoundary))
                val belowBrightness =
                    Color.red(belowBoundary) + Color.green(belowBoundary) + Color.blue(belowBoundary)
                assertTrue(
                    "$label below boundary should be cream, brightness=$belowBrightness",
                    belowBrightness > 420,
                )
            }

            // Inverted V-notch at the top: the centre column just under the
            // apex is ribbon, while the top corners show the green page fill.
            val topCenter = pixel(
                bitmap,
                l,
                book.ribbonLeftDp + book.ribbonWidthDp * 0.5f,
                book.ribbonTopDp + minOf(1.5f, book.ribbonHeightDp * 0.05f),
            )
            assertEquals(label, 0xFF, Color.alpha(topCenter))
            val topCenterBrightness =
                Color.red(topCenter) + Color.green(topCenter) + Color.blue(topCenter)
            assertTrue("$label top centre apex dark ribbon, brightness=$topCenterBrightness", topCenterBrightness < 260)
            val topCorner = pixel(
                bitmap,
                l,
                book.ribbonLeftDp + book.ribbonWidthDp * 0.08f,
                book.ribbonTopDp + book.ribbonHeightDp * 0.02f,
            )
            assertEquals(label, 0xFF, Color.alpha(topCorner))
            val topCornerBrightness =
                Color.red(topCorner) + Color.green(topCorner) + Color.blue(topCorner)
            assertTrue(
                "$label top corner should be green fill outside the notch, brightness=$topCornerBrightness",
                topCornerBrightness > 200 && topCornerBrightness > topCenterBrightness + 60,
            )
            assertTrue(label, Color.green(topCorner) >= Color.blue(topCorner))
        }
    }

    @Test
    fun `cover art crops into the panel and coverless fallback keeps the gold open-book icon`() {
        val l = layout(250f, 72f)
        val cover = Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888)
        cover.eraseColor(Color.MAGENTA)
        val withCover = renderBookEdgeBookmarkBackground(l, density = 2f, cover = cover)
        val panelCenter = pixel(
            withCover,
            l,
            l.book.coverPanelLeftDp + l.book.coverPanelWidthDp * 0.55f,
            l.book.coverPanelTopDp + l.book.coverPanelHeightDp * 0.5f,
        )
        assertEquals(0xFF, Color.alpha(panelCenter))
        assertTrue("cover art visible", Color.red(panelCenter) > 180 && Color.blue(panelCenter) > 150)
        assertTrue("cover art magenta", Color.green(panelCenter) < 120)

        val coverless = renderBookEdgeBookmarkBackground(l, density = 2f, cover = null)
        var goldPixels = 0
        val left = l.book.coverPanelLeftDp
        val top = l.book.coverPanelTopDp
        val right = left + l.book.coverPanelWidthDp
        val bottom = top + l.book.coverPanelHeightDp
        var y = top
        while (y < bottom) {
            var x = left
            while (x < right) {
                val c = pixel(coverless, l, x, y)
                if (Color.alpha(c) == 0xFF &&
                    Color.red(c) > 150 &&
                    Color.red(c) > Color.green(c) + 15 &&
                    Color.green(c) > Color.blue(c) + 20
                ) {
                    goldPixels++
                }
                x += 0.25f
            }
            y += 0.25f
        }
        assertTrue("expected gold embossed icon pixels, found $goldPixels", goldPixels > 20)
    }

    @Test
    fun `all target sizes render an opaque book on transparent bitmap with ribbon geometry valid`() {
        listOf(
            Triple(110f, 72f, 2.625f),
            Triple(180f, 72f, 2.625f),
            Triple(266.2857f, 108.95238f, 2.625f),
            Triple(250f, 40f, 2.625f),
            Triple(500f, 72f, 2.625f),
        ).forEach { (w, h, density) ->
            val l = layout(widthDp = w, heightDp = h)
            val book = l.book
            val bitmap = renderBookEdgeBookmarkBackground(l, density = density, cover = null)
            val label = "${w}x$h"
            assertEquals(label, 0, Color.alpha(pixel(bitmap, l, 0.2f, 0.2f)))
            val center = pixel(
                bitmap,
                l,
                book.pagesLeftDp + book.pagesWidthDp * 0.4f,
                book.pagesTopDp + book.pagesHeightDp * 0.6f,
            )
            assertEquals(label, 0xFF, Color.alpha(center))
            val spine = pixel(bitmap, l, book.bookLeftDp + book.spineWidthDp * 0.5f, book.bookTopDp + book.bookHeightDp * 0.5f)
            assertEquals(label, 0xFF, Color.alpha(spine))
            assertTrue(label, book.bookLeftDp + book.bookWidthDp <= w + 0.001f)
            assertTrue(label, book.ribbonLeftDp >= book.pagesLeftDp)
            assertTrue(label, book.ribbonLeftDp + book.ribbonWidthDp <= book.pagesRightDp + 0.001f)
        }
    }

    @Test
    fun `flipped ribbon renders inside the page block at 2-col narrow and other sizes`() {
        listOf(
            Triple(110f, 40f, 2.625f),
            Triple(110f, 72f, 2.625f),
            Triple(180f, 72f, 2.625f),
            Triple(266.2857f, 108.95238f, 2.625f),
            Triple(500f, 72f, 2.625f),
        ).forEach { (w, h, density) ->
            val label = "${w}x$h"
            listOf(0.70f, 0.96f).forEach { progress ->
                val l = layout(widthDp = w, heightDp = h, progressFraction = progress)
                val book = l.book
                val bitmap = renderBookEdgeBookmarkBackground(l, density = density, cover = null)
                val pLabel = "$label progress=$progress"
                assertTrue(pLabel, book.ribbonFlipped)
                assertTrue(pLabel, l.showPageNumber)
                assertEquals(pLabel, book.fillBottomDp, book.ribbonTopDp + book.ribbonHeightDp, 0.001f)
                assertTrue(pLabel, book.ribbonTopDp >= book.pagesTopDp - 0.001f)
                assertTrue(
                    pLabel,
                    book.ribbonTopDp + book.ribbonHeightDp <= book.pagesBottomDp + 0.001f,
                )
                val bottom = pixel(
                    bitmap,
                    l,
                    book.ribbonLeftDp + book.ribbonWidthDp * 0.25f,
                    book.fillBottomDp - 0.8f,
                )
                assertEquals(pLabel, 0xFF, Color.alpha(bottom))
                val bottomBrightness = Color.red(bottom) + Color.green(bottom) + Color.blue(bottom)
                assertTrue(pLabel, bottomBrightness < 260)
                val top = pixel(
                    bitmap,
                    l,
                    book.ribbonLeftDp + book.ribbonWidthDp * 0.5f,
                    book.ribbonTopDp + 1f,
                )
                assertEquals(pLabel, 0xFF, Color.alpha(top))
                val topBrightness = Color.red(top) + Color.green(top) + Color.blue(top)
                assertTrue(pLabel, topBrightness < 260)
            }
        }
    }

    @Test
    fun `empty state renders book with no ribbon or bubble in the gutter`() {
        val empty = layout(
            hasAuthor = false,
            hasTime = false,
            hasPages = false,
            pageNumberTextWidthDp = 0f,
            progressFraction = 0f,
            showProgress = false,
        )
        val bitmap = renderBookEdgeBookmarkBackground(empty, density = 2f, cover = null)
        assertFalse(empty.showPageNumber)
        assertFalse(empty.book.showRibbon)
        assertFalse(empty.book.showPercent)
        // Book still fills the cell width (no right gutter), transparent outside.
        assertEquals(0, Color.alpha(pixel(bitmap, empty, 0.2f, empty.book.heightDp * 0.5f)))
        val pages = pixel(
            bitmap,
            empty,
            empty.book.pagesLeftDp + empty.book.pagesWidthDp * 0.5f,
            empty.book.pagesTopDp + empty.book.pagesHeightDp * 0.5f,
        )
        assertEquals(0xFF, Color.alpha(pages))
    }
}
