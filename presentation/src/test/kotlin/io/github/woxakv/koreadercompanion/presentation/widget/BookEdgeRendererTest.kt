package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap
import android.graphics.Color
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BookEdgeRendererTest {

    private fun layout(
        widthDp: Float = 250f,
        heightDp: Float = 72f,
        hasAuthor: Boolean = true,
        hasTime: Boolean = true,
        hasPages: Boolean = true,
        progressFraction: Float = 0.67f,
        showProgress: Boolean = true,
        resizeMode: BookEdgeResizeMode = BookEdgeResizeMode.KEEP_ASPECT_RATIO,
        resizeBaselineWidthDp: Float = widthDp,
    ): BookEdgeLayout = bookEdgeLayout(
        widthDp = widthDp,
        heightDp = heightDp,
        hasAuthor = hasAuthor,
        hasTime = hasTime,
        hasPages = hasPages,
        percentTextWidthDp = 16f,
        currentPageTextWidthDp = 12f,
        totalPageTextWidthDp = 12f,
        progressFraction = progressFraction,
        showProgress = showProgress,
        resizeMode = resizeMode,
        resizeBaselineWidthDp = resizeBaselineWidthDp,
    )

    private fun pixel(bitmap: Bitmap, layout: BookEdgeLayout, xDp: Float, yDp: Float): Int {
        val x = (xDp * bitmap.width / layout.widthDp).toInt().coerceIn(0, bitmap.width - 1)
        val y = (yDp * bitmap.height / layout.heightDp).toInt().coerceIn(0, bitmap.height - 1)
        return bitmap.getPixel(x, y)
    }

    private fun expectedBookWidth(w: Float, bubbleFontSp: Float): Float =
        (w * BOOK_EDGE_BOOK_WIDTH_FRACTION - bookEdgeBubbleGutter(bubbleFontSp))
            .coerceAtLeast(w * 0.25f)

    @Test
    fun `bitmap size stays within binder-safe caps for every size and tall grants`() {
        val cases = listOf(
            Triple(72f, 72f, 3f),
            Triple(110f, 72f, 2.625f),
            Triple(180f, 72f, 2.625f),
            Triple(250f, 72f, 2.625f),
            Triple(266f, 109f, 2.625f),
            Triple(250f, 40f, 2.625f),
            Triple(500f, 72f, 2.625f),
            Triple(500f, 300f, 4f),
        )
        cases.forEach { (widthDp, heightDp, density) ->
            val size = bookEdgeBitmapSize(widthDp, heightDp, density)
            val label = "${widthDp}x${heightDp}@${density}x"
            assertTrue(label, size.widthPx in 1..BOOK_EDGE_MAX_BITMAP_DIMENSION_PX)
            assertTrue(label, size.heightPx in 1..BOOK_EDGE_MAX_BITMAP_DIMENSION_PX)
            assertTrue(label, size.widthPx * size.heightPx <= BOOK_EDGE_MAX_BITMAP_PIXELS)
        }
        // Small raw size is kept at native density.
        val small = bookEdgeBitmapSize(250f, 72f, 1f)
        assertEquals(250, small.widthPx)
        assertEquals(72, small.heightPx)
        assertEquals(1f, small.scale, 0.001f)
    }

    @Test
    fun `transparent outside the silhouette and opaque book materials inside`() {
        val l = layout()
        val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)

        // Corners and the area around the book are fully transparent.
        assertEquals(0, Color.alpha(pixel(bitmap, l, 0.5f, 0.5f)))
        assertEquals(0, Color.alpha(pixel(bitmap, l, 249f, 71f)))
        assertEquals(0, Color.alpha(pixel(bitmap, l, 249f, 36f)))

        // Spine leather strip above the cover-art panel (dark green).
        val leather = pixel(bitmap, l, l.bookLeftDp + l.spineWidthDp * 0.5f, l.bookTopDp + l.bookHeightDp * 0.02f)
        assertEquals(0xFF, Color.alpha(leather))
        assertTrue("leather should be dark green", Color.green(leather) >= Color.blue(leather))

        // Cover panel is opaque (fallback leather + gold icon) and the pages
        // interior is opaque.
        val panel = pixel(
            bitmap,
            l,
            l.coverPanelLeftDp + l.coverPanelWidthDp * 0.5f,
            l.coverPanelTopDp + l.coverPanelHeightDp * 0.55f,
        )
        assertEquals(0xFF, Color.alpha(panel))
        val pages = pixel(bitmap, l, l.pagesLeftDp + l.pagesWidthDp * 0.3f, l.pagesTopDp + l.pagesHeightDp * 0.8f)
        assertEquals(0xFF, Color.alpha(pages))

        // Top cover board is opaque and overhangs past the straight page edge,
        // while the mid-height area under the overhang stays transparent.
        val overhangX = l.pagesRightDp + l.overhangDp * 0.5f
        val board = pixel(bitmap, l, overhangX, l.bookTopDp + l.boardHeightDp * 0.5f)
        assertEquals(0xFF, Color.alpha(board))
        val underOverhang = pixel(bitmap, l, overhangX, l.pagesTopDp + l.pagesHeightDp * 0.2f)
        assertEquals(0, Color.alpha(underOverhang))

        // Straight right page edge: opaque just inside, transparent just outside
        // at mid-height.
        val edgeProbeY = l.pagesTopDp + l.pagesHeightDp * 0.2f
        val insideEdge = pixel(bitmap, l, l.pagesRightDp - 1.5f, edgeProbeY)
        assertEquals(0xFF, Color.alpha(insideEdge))
        val outsideEdge = pixel(bitmap, l, l.pagesRightDp + 1f, edgeProbeY)
        assertEquals(0, Color.alpha(outsideEdge))
    }

    @Test
    fun `outside percentage bubble is a white pill with black border and left caret on the fill boundary`() {
        listOf(0.22f, 0.67f, 0.96f).forEach { progress ->
            val l = layout(progressFraction = progress)
            val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)
            val label = "progress=$progress"
            assertTrue(label, l.showPercent)
            assertTrue(label, l.bubbleBodyWidthDp > 0f)
            assertEquals(label, l.fillBottomDp, l.bubbleCenterDp, 0.001f)

            // White pill interior (text is native Glance, not baked here).
            val centerX = l.bubbleBodyLeftDp + l.bubbleBodyWidthDp * 0.5f
            val pill = pixel(bitmap, l, centerX, l.bubbleCenterDp)
            assertEquals(label, 0xFF, Color.alpha(pill))
            assertTrue(label, Color.red(pill) > 235 && Color.green(pill) > 235 && Color.blue(pill) > 235)

            // Black border at the top edge of the pill.
            val border = pixel(
                bitmap,
                l,
                centerX,
                l.bubbleBodyTopDp + l.bubbleBorderWidthDp * 0.2f,
            )
            assertTrue(label, Color.red(border) < 80 && Color.green(border) < 80 && Color.blue(border) < 80)

            // Left-pointing caret: white interior halfway from apex to base.
            val caretMid = (l.bubbleApexXDp + l.bubbleCaretBaseXDp) / 2f
            val caret = pixel(bitmap, l, caretMid, l.bubbleCenterDp)
            assertEquals(label, 0xFF, Color.alpha(caret))
            assertTrue(label, Color.red(caret) > 235 && Color.green(caret) > 235 && Color.blue(caret) > 235)
            // Apex touches the pages fore-edge.
            assertEquals(label, l.pagesRightDp, l.bubbleApexXDp, 0.001f)
        }
    }

    @Test
    fun `empty state hides the outside percentage bubble`() {
        val empty = layout(hasAuthor = false, hasTime = false, hasPages = false, showProgress = false)
        val bitmap = renderBookEdgeBackground(empty, density = 2f, cover = null)
        assertEquals(0f, empty.bubbleBodyWidthDp, 0.001f)
        // Right gutter area stays transparent in the empty state.
        val x = empty.widthDp - 2f
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            assertEquals(0, Color.alpha(pixel(bitmap, empty, x, empty.heightDp * frac)))
        }
    }

    @Test
    fun `pages green fill follows progress with cream below the fill boundary`() {
        val l = layout()
        val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)
        val x = l.pagesLeftDp + l.pagesWidthDp * 0.3f
        val upper = pixel(bitmap, l, x, l.pagesTopDp + l.pagesHeightDp * 0.25f)
        val lower = pixel(bitmap, l, x, l.pagesTopDp + l.pagesHeightDp * 0.82f)

        // At 67% the green fill covers the top 67% of the pages: 25% is olive
        // green (G dominant), 82% is cream (bright warm).
        assertTrue("upper green", Color.green(upper) > Color.red(upper))
        assertTrue("lower cream", Color.red(lower) > Color.blue(lower))
        assertTrue("cream is brighter", Color.red(lower) > Color.red(upper) + 40)
        assertTrue(Color.green(lower) > Color.green(upper) + 20)
    }

    @Test
    fun `green fill height changes with the completion percentage`() {
        val low = layout(progressFraction = 0.25f)
        val high = layout(progressFraction = 0.75f)
        val lowBitmap = renderBookEdgeBackground(low, density = 2f, cover = null)
        val highBitmap = renderBookEdgeBackground(high, density = 2f, cover = null)
        val x = low.pagesLeftDp + low.pagesWidthDp * 0.3f
        // 40% down the pages: below the 25% fill -> cream; inside the 75% fill -> green.
        val probeY = low.pagesTopDp + low.pagesHeightDp * 0.40f
        val lowPixel = pixel(lowBitmap, low, x, probeY)
        val highPixel = pixel(highBitmap, high, x, probeY)
        assertTrue("25% fill: 40% down should be cream", Color.red(lowPixel) > Color.green(lowPixel))
        assertTrue("75% fill: 40% down should be green", Color.green(highPixel) > Color.red(highPixel))

        // 0% is all cream; 100% is all green.
        val zero = layout(progressFraction = 0f)
        val full = layout(progressFraction = 1f)
        val zeroBitmap = renderBookEdgeBackground(zero, density = 2f, cover = null)
        val fullBitmap = renderBookEdgeBackground(full, density = 2f, cover = null)
        val topY = zero.pagesTopDp + zero.pagesHeightDp * 0.20f
        val zeroPixel = pixel(zeroBitmap, zero, x, topY)
        val fullPixel = pixel(fullBitmap, full, x, topY)
        assertTrue("0% fill top should be cream", Color.red(zeroPixel) > Color.green(zeroPixel))
        assertTrue("100% fill top should be green", Color.green(fullPixel) > Color.red(fullPixel))
    }

    @Test
    fun `cover art is cropped into the rounded-left panel and stays out of the leather`() {
        val l = layout()
        val cover = Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888)
        cover.eraseColor(Color.MAGENTA)
        val bitmap = renderBookEdgeBackground(l, density = 2f, cover = cover)

        val panelCenter = pixel(
            bitmap,
            l,
            l.coverPanelLeftDp + l.coverPanelWidthDp * 0.55f,
            l.coverPanelTopDp + l.coverPanelHeightDp * 0.5f,
        )
        assertEquals(0xFF, Color.alpha(panelCenter))
        assertTrue("cover art should be visible", Color.red(panelCenter) > 180 && Color.blue(panelCenter) > 150)
        assertTrue("cover art magenta", Color.green(panelCenter) < 120)

        // Just above the panel inset is still leather, not cover art.
        val leather = pixel(
            bitmap,
            l,
            l.coverPanelLeftDp + l.coverPanelWidthDp * 0.5f,
            l.bookTopDp + l.coverPanelTopDp.minus(l.bookTopDp) * 0.35f,
        )
        assertTrue("above panel not magenta", !(Color.red(leather) > 180 && Color.blue(leather) > 150))
    }

    @Test
    fun `coverless fallback keeps leather spine and draws the gold embossed open-book icon`() {
        val l = layout()
        val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)

        // Scan the inset panel for warm gold icon pixels (R > G > B, bright).
        var goldPixels = 0
        val left = l.coverPanelLeftDp
        val top = l.coverPanelTopDp
        val right = left + l.coverPanelWidthDp
        val bottom = top + l.coverPanelHeightDp
        var y = top
        while (y < bottom) {
            var x = left
            while (x < right) {
                val c = pixel(bitmap, l, x, y)
                if (Color.alpha(c) == 0xFF && Color.red(c) > 150 && Color.red(c) > Color.green(c) + 15 && Color.green(c) > Color.blue(c) + 20) {
                    goldPixels++
                }
                x += 0.25f
            }
            y += 0.25f
        }
        assertTrue("expected gold embossed icon pixels, found $goldPixels", goldPixels > 20)
    }

    @Test
    fun `ribbon renders dark green at the approved between-columns position and is hidden in empty state`() {
        val normal = layout()
        val empty = layout(hasAuthor = false, hasTime = false, hasPages = false, showProgress = false)
        val normalBitmap = renderBookEdgeBackground(normal, density = 2f, cover = null)
        val emptyBitmap = renderBookEdgeBackground(empty, density = 2f, cover = null)

        val rx = normal.ribbonLeftDp + normal.ribbonWidthDp * 0.5f
        val ry = normal.ribbonTopDp + normal.ribbonHeightDp * 0.25f
        val ribbon = pixel(normalBitmap, normal, rx, ry)
        assertEquals(0xFF, Color.alpha(ribbon))
        val ribbonBrightness = Color.red(ribbon) + Color.green(ribbon) + Color.blue(ribbon)
        assertTrue("ribbon should be dark green, was $ribbonBrightness", ribbonBrightness < 220)
        assertTrue("ribbon green-ish", Color.green(ribbon) >= Color.blue(ribbon))

        // Same coordinate in the empty-state render is page material, not ribbon.
        val emptyPixel = pixel(emptyBitmap, normal, rx, ry)
        val emptyBrightness = Color.red(emptyPixel) + Color.green(emptyPixel) + Color.blue(emptyPixel)
        assertTrue("empty state should show pages at ribbon position, was $emptyBrightness", emptyBrightness > 320)
    }

    @Test
    fun `ribbon top edge sits on the green fill boundary at 22 67 and 96 percent progress`() {
        listOf(0.22f, 0.67f, 0.96f).forEach { progress ->
            val l = layout(progressFraction = progress)
            val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)
            val label = "progress=$progress"
            val x = l.ribbonLeftDp + l.ribbonWidthDp * 0.5f

            assertEquals(label, l.fillBottomDp, l.ribbonTopDp, 0.001f)
            assertTrue(label, l.showRibbon)
            assertTrue(label, l.ribbonHeightDp > 1f)

            // Just above the boundary at the ribbon column: green page fill.
            val above = pixel(bitmap, l, x, l.fillBottomDp - 2f)
            assertEquals(label, 0xFF, Color.alpha(above))
            assertTrue(
                "$label above boundary should be green, was $above",
                Color.green(above) > Color.red(above),
            )

            // Just inside the ribbon top at the same x: dark green ribbon.
            val inside = pixel(
                bitmap,
                l,
                x,
                l.ribbonTopDp + minOf(1.2f, l.ribbonHeightDp * 0.35f),
            )
            assertEquals(label, 0xFF, Color.alpha(inside))
            val brightness = Color.red(inside) + Color.green(inside) + Color.blue(inside)
            assertTrue("$label ribbon should be dark, brightness=$brightness", brightness < 260)
            assertTrue("$label ribbon green-ish", Color.green(inside) >= Color.blue(inside))
        }
    }

    @Test
    fun `all target sizes render an opaque book on a transparent bitmap`() {
        listOf(
            Triple(110f, 72f, 2.625f),
            Triple(180f, 72f, 2.625f),
            Triple(266f, 109f, 2.625f),
            Triple(250f, 40f, 2.625f),
            Triple(500f, 72f, 2.625f),
        ).forEach { (w, h, density) ->
            val l = layout(widthDp = w, heightDp = h)
            val bitmap = renderBookEdgeBackground(l, density = density, cover = null)
            val label = "${w}x$h"
            assertEquals(label, 0, Color.alpha(pixel(bitmap, l, 0.5f, 0.5f)))
            val center = pixel(
                bitmap,
                l,
                l.pagesLeftDp + l.pagesWidthDp * 0.4f,
                l.pagesTopDp + l.pagesHeightDp * 0.6f,
            )
            assertEquals(label, 0xFF, Color.alpha(center))
            val spine = pixel(bitmap, l, l.bookLeftDp + l.spineWidthDp * 0.5f, l.bookTopDp + l.bookHeightDp * 0.5f)
            assertEquals(label, 0xFF, Color.alpha(spine))
            val coverArt = pixel(
                bitmap,
                l,
                l.coverPanelLeftDp + l.coverPanelWidthDp * 0.5f,
                l.coverPanelTopDp + l.coverPanelHeightDp * 0.5f,
            )
            assertEquals(label, 0xFF, Color.alpha(coverArt))
        }
    }

    @Test
    fun `width only renders a stretched-width fixed-height book across widths and tall cells`() {
        val layouts = listOf(
            layout(widthDp = 110f, resizeMode = BookEdgeResizeMode.WIDTH_ONLY, resizeBaselineWidthDp = 250f),
            layout(widthDp = 250f, resizeMode = BookEdgeResizeMode.WIDTH_ONLY, resizeBaselineWidthDp = 250f),
            layout(widthDp = 500f, resizeMode = BookEdgeResizeMode.WIDTH_ONLY, resizeBaselineWidthDp = 250f),
            layout(
                widthDp = 266f,
                heightDp = 109f,
                resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
                resizeBaselineWidthDp = 250f,
            ),
        )
        layouts.forEach { l ->
            val label = "${l.widthDp}x${l.heightDp}"
            val bitmap = renderBookEdgeBackground(l, density = 2f, cover = null)
            val cx = l.pagesLeftDp + l.pagesWidthDp * 0.5f
            val midY = l.bookTopDp + l.bookHeightDp * 0.5f

            // Fixed-height book vertically centred: opaque covers at the
            // baseline top/bottom, transparent just outside them.
            if (l.bookTopDp >= 3f) {
                assertEquals(label, 0, Color.alpha(pixel(bitmap, l, cx, l.bookTopDp - 2.5f)))
            }
            if (l.bookTopDp + l.bookHeightDp <= l.heightDp - 3f) {
                assertEquals(label, 0, Color.alpha(pixel(bitmap, l, cx, l.bookTopDp + l.bookHeightDp + 2.5f)))
            }
            assertEquals(
                label,
                0xFF,
                Color.alpha(pixel(bitmap, l, cx, l.bookTopDp + l.boardHeightDp * 0.5f)),
            )
            assertEquals(
                label,
                0xFF,
                Color.alpha(pixel(bitmap, l, cx, l.bookTopDp + l.bookHeightDp - l.boardHeightDp * 0.5f)),
            )
            assertEquals(label, 0xFF, Color.alpha(pixel(bitmap, l, cx, midY)))

            // Width flexes: spine starts at bookLeft, pages end at pagesRight.
            assertEquals(label, 0, Color.alpha(pixel(bitmap, l, l.bookLeftDp - 2.5f, midY)))
            assertEquals(
                label,
                0xFF,
                Color.alpha(pixel(bitmap, l, l.bookLeftDp + l.spineWidthDp * 0.5f, midY)),
            )
            val rightProbeY = l.pagesTopDp + l.pagesHeightDp * 0.2f
            assertEquals(label, 0xFF, Color.alpha(pixel(bitmap, l, l.pagesRightDp - 1.5f, rightProbeY)))
            assertEquals(label, 0, Color.alpha(pixel(bitmap, l, l.pagesRightDp + 2.5f, rightProbeY)))
        }

        // Direct contrast at 500x72: keep-aspect fills the height (book top
        // ~1.8 dp) while width-only keeps the 4x1 baseline (book top 7.25 dp),
        // so a pixel at y=3 dp is opaque only in keep-aspect.
        val keep = layout(widthDp = 500f, heightDp = 72f)
        val widthOnly = layout(
            widthDp = 500f,
            heightDp = 72f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 250f,
        )
        val keepBitmap = renderBookEdgeBackground(keep, density = 2f, cover = null)
        val widthOnlyBitmap = renderBookEdgeBackground(widthOnly, density = 2f, cover = null)
        val x = keep.pagesLeftDp + keep.pagesWidthDp * 0.5f
        assertEquals(0xFF, Color.alpha(pixel(keepBitmap, keep, x, 3f)))
        assertEquals(0, Color.alpha(pixel(widthOnlyBitmap, widthOnly, x, 3f)))
    }

    @Test
    fun `width only matches keep aspect height at the same cell and preserves it when narrowed`() {
        // Owner's wide-cell case: Keep aspect ratio is ~82 dp tall at 355x109;
        // Width only selected at that size must match it, then keep that height
        // when the widget is narrowed to 172 dp.
        val wideKeep = layout(widthDp = 355f, heightDp = 109f)
        val wideWidthOnly = layout(
            widthDp = 355f,
            heightDp = 109f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 355f,
        )
        val narrowKeep = layout(widthDp = 172f, heightDp = 109f)
        val narrowWidthOnly = layout(
            widthDp = 172f,
            heightDp = 109f,
            resizeMode = BookEdgeResizeMode.WIDTH_ONLY,
            resizeBaselineWidthDp = 355f,
        )

        assertEquals(wideKeep.bookHeightDp, wideWidthOnly.bookHeightDp, 0.001f)
        assertEquals(wideKeep.bookHeightDp, 0.23f * 355f, 0.001f)
        assertEquals(wideWidthOnly.bookHeightDp, narrowWidthOnly.bookHeightDp, 0.001f)
        assertTrue(narrowWidthOnly.bookHeightDp > narrowKeep.bookHeightDp * 1.5f)
        assertEquals(
            expectedBookWidth(172f, wideWidthOnly.percentFontSp),
            narrowWidthOnly.bookWidthDp,
            0.001f,
        )

        val wideBitmap = renderBookEdgeBackground(wideWidthOnly, density = 2f, cover = null)
        val narrowBitmap = renderBookEdgeBackground(narrowWidthOnly, density = 2f, cover = null)
        val narrowKeepBitmap = renderBookEdgeBackground(narrowKeep, density = 2f, cover = null)
        val x = narrowWidthOnly.pagesLeftDp + narrowWidthOnly.pagesWidthDp * 0.5f
        assertTrue(wideWidthOnly.bookTopDp < narrowKeep.bookTopDp)
        // At the shared top of the book, Width only is opaque while keep-aspect
        // at 172 dp is still transparent (its book is much shorter).
        assertEquals(
            0xFF,
            Color.alpha(pixel(narrowBitmap, narrowWidthOnly, x, narrowWidthOnly.bookTopDp + 1f)),
        )
        assertEquals(
            0,
            Color.alpha(pixel(narrowKeepBitmap, narrowKeep, x, narrowWidthOnly.bookTopDp + 1f)),
        )
        // Top/bottom transparent boundaries of the wide baseline stay intact.
        assertEquals(0, Color.alpha(pixel(wideBitmap, wideWidthOnly, x, wideWidthOnly.bookTopDp - 2f)))
        assertEquals(
            0,
            Color.alpha(
                pixel(
                    narrowBitmap,
                    narrowWidthOnly,
                    x,
                    narrowWidthOnly.bookTopDp + narrowWidthOnly.bookHeightDp + 2f,
                ),
            ),
        )
    }
}
