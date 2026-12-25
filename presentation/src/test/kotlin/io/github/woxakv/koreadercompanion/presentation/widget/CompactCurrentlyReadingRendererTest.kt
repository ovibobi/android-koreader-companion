package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CompactCurrentlyReadingRendererTest {

    @Test
    fun `bitmap size stays within binder-safe caps for every size and tall grants`() {
        val cases = listOf(
            Triple(72f, 72f, 3f),
            Triple(110f, 72f, 3f),
            Triple(180f, 72f, 3f),
            Triple(250f, 72f, 4f),
            Triple(320f, 72f, 4f),
            Triple(320f, 40f, 4f),
            Triple(250f, 144f, 3f),
            Triple(570f, 300f, 4f),
        )
        cases.forEach { (widthDp, heightDp, density) ->
            val size = compactV9BitmapSize(widthDp, heightDp, density)
            val label = "${widthDp}x${heightDp}@${density}x"
            assertTrue(label, size.widthPx in 1..COMPACT_V9_MAX_BITMAP_DIMENSION_PX)
            assertTrue(label, size.heightPx in 1..COMPACT_V9_MAX_BITMAP_DIMENSION_PX)
            assertTrue(label, size.widthPx * size.heightPx <= COMPACT_V9_MAX_BITMAP_PIXELS)
        }
        // Small raw size is kept at native density.
        val small = compactV9BitmapSize(72f, 72f, 2f)
        assertEquals(144, small.widthPx)
        assertEquals(144, small.heightPx)
        assertEquals(1f, small.scale, 0.001f)
    }

    @Test
    fun `renders silhouette border bar fill track and pill plate`() {
        val layout = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 21.21f,
            progressFraction = 0.39f,
            hasCover = true,
        )
        val bitmap = renderCompactV9Background(layout, density = 2f)
        assertEquals(500, bitmap.width)
        assertEquals(144, bitmap.height)

        fun pixel(xDp: Float, yDp: Float): Int =
            bitmap.getPixel((xDp * 2f).toInt().coerceIn(0, bitmap.width - 1), (yDp * 2f).toInt().coerceIn(0, bitmap.height - 1))

        // Pixels outside the two rounded-left arcs stay transparent.
        assertEquals(0, Color.alpha(pixel(0f, 0f)))
        assertEquals(0, Color.alpha(pixel(0f, 71.5f)))
        // Right corners are square and enclosed by the uninterrupted outer border.
        assertEquals(Color.BLACK, pixel(249.5f, 0f))
        assertEquals(Color.BLACK, pixel(249.5f, 71.5f))
        assertEquals(Color.BLACK, pixel(249.5f, 36f))
        // Top/left/bottom border segments over the card and the bar.
        assertEquals(Color.BLACK, pixel(235f, 0.5f))
        assertEquals(Color.BLACK, pixel(235f, 71.5f))
        assertEquals(Color.BLACK, pixel(0.5f, 36f))
        // Card interior is fully opaque white (#FFFFFFFF).
        val card = pixel(60f, 36f)
        assertEquals(0xFF, Color.alpha(card))
        assertEquals(255, Color.red(card))
        assertEquals(255, Color.green(card))
        assertEquals(255, Color.blue(card))
        // Bar: black fill above the boundary, #E0E0E0 track below it.
        assertEquals(Color.BLACK, pixel(235f, 10f))
        assertEquals(COMPACT_V9_TRACK_COLOR, pixel(235f, 50f))
        // Pill plate rides the boundary and covers the fill/track with white.
        assertEquals(COMPACT_V9_PILL_COLOR, pixel(235f, 28f))
    }

    @Test
    fun `low progress still renders track border and top-clamped pill`() {
        val layout = compactV9Layout(
            widthDp = 180f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "3%",
            percentTextWidthDp = 12f,
            progressFraction = 0.03f,
            hasCover = true,
        )
        val bitmap = renderCompactV9Background(layout, density = 2f)

        fun pixel(xDp: Float, yDp: Float): Int =
            bitmap.getPixel((xDp * 2f).toInt().coerceIn(0, bitmap.width - 1), (yDp * 2f).toInt().coerceIn(0, bitmap.height - 1))

        // 3% = 2.16 dp fill; border + track keep the bar enclosed and visible.
        val barX = layout.barX
        assertEquals(Color.BLACK, pixel(barX + 14f, 1.2f))
        assertEquals(COMPACT_V9_TRACK_COLOR, pixel(barX + 14f, 10f))
        assertEquals(Color.BLACK, pixel(179.5f, 36f))
        // Pill center clamps to the top safe limit (24.8375 dp), clear of the fill edge.
        assertEquals(COMPACT_V9_PILL_COLOR, pixel(barX + 14f, layout.pillCenterDp))
    }

    @Test
    fun `empty background draws rounded-left card and continuous border without bar`() {
        val bitmap = renderCompactV9EmptyBackground(widthDp = 250f, heightDp = 72f, density = 2f)

        fun pixel(xDp: Float, yDp: Float): Int =
            bitmap.getPixel((xDp * 2f).toInt().coerceIn(0, bitmap.width - 1), (yDp * 2f).toInt().coerceIn(0, bitmap.height - 1))

        assertEquals(0, Color.alpha(pixel(0f, 0f)))
        assertEquals(Color.BLACK, pixel(249.5f, 36f))
        assertEquals(Color.BLACK, pixel(125f, 0.5f))
        val card = pixel(125f, 36f)
        assertEquals(0xFF, Color.alpha(card))
        assertEquals(255, Color.red(card))
    }

    @Test
    fun `cover frame draws a black rounded outline inside the bitmap`() {
        val cover = Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888)
        cover.eraseColor(Color.WHITE)

        val framed = cover.withRoundedFrame(radiusPx = 4f, strokeWidthPx = 2f)

        assertEquals(40, framed.width)
        assertEquals(60, framed.height)
        assertEquals(Color.BLACK, framed.getPixel(20, 0))
        assertEquals(Color.WHITE, framed.getPixel(20, 20))
    }
}
