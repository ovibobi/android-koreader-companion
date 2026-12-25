package io.github.woxakv.koreadercompanion.presentation.widget

import io.github.woxakv.koreadercompanion.presentation.currentlyreading.formatPercentLabel
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactCurrentlyReadingLayoutTest {

    private data class CanonicalSpecCase(
        val widthDp: Float,
        val heightDp: Float,
        val sizeClass: CompactV9SizeClass,
        val isFloor: Boolean,
        val coverWidthDp: Float,
        val coverHeightDp: Float,
        val coverX: Float,
        val coverY: Float,
        val titleFontSp: Float,
        val detailFontSp: Float,
        val barWidthDp: Float,
        val boxWidthDp: Float,
        val currentFontSp: Float,
        val totalFontSp: Float,
        val percentFontSp: Float,
        val textX: Float?,
        val textWidthDp: Float?,
        val titleMaxLines: Int,
    )

    private val canonicalCases = listOf(
        CanonicalSpecCase(72f, 72f, CompactV9SizeClass.X1, false, 22f, 33f, 5.5f, 19.5f, 9f, 7.5f, 24f, 20f, 10f, 8.5f, 9.5f, null, null, 0),
        CanonicalSpecCase(110f, 72f, CompactV9SizeClass.X2, false, 18f, 27f, 5.5f, 22.5f, 9f, 7.5f, 24f, 20f, 9f, 8f, 8.5f, 27.5f, 55.5f, 3),
        CanonicalSpecCase(180f, 72f, CompactV9SizeClass.X3, false, 36f, 54f, 5.5f, 9f, 13f, 10f, 28f, 24f, 11f, 8.5f, 9.5f, 45.5f, 103.5f, 2),
        CanonicalSpecCase(250f, 72f, CompactV9SizeClass.X4, false, 36f, 54f, 5.5f, 9f, 14f, 11f, 30f, 26f, 12f, 9f, 10.5f, 45.5f, 171.5f, 2),
        CanonicalSpecCase(320f, 72f, CompactV9SizeClass.X5, false, 36f, 54f, 5.5f, 9f, 15f, 11f, 32f, 28f, 12.5f, 9f, 11f, 45.5f, 239.5f, 1),
        CanonicalSpecCase(110f, 40f, CompactV9SizeClass.X2, true, 16f, 24f, 4f, 8f, 8f, 7f, 19f, 16f, 7.5f, 6.2f, 7f, 22.5f, 65.5f, 1),
        CanonicalSpecCase(180f, 40f, CompactV9SizeClass.X3, true, 18f, 27f, 4f, 6.5f, 8.5f, 7f, 22f, 19f, 8f, 6.5f, 7.5f, 24.5f, 130.5f, 1),
        CanonicalSpecCase(250f, 40f, CompactV9SizeClass.X4, true, 18f, 27f, 4f, 6.5f, 8.5f, 7.5f, 24f, 21f, 8.5f, 6.8f, 8f, 24.5f, 198.5f, 1),
        CanonicalSpecCase(320f, 40f, CompactV9SizeClass.X5, true, 18f, 27f, 4f, 6.5f, 8.5f, 7.5f, 26f, 23f, 9f, 6.8f, 8f, 24.5f, 266.5f, 1),
    )

    @Test
    fun `all canonical typical and floor size classes match the v9 table`() {
        canonicalCases.forEach { case ->
            val layout = compactV9Layout(
                widthDp = case.widthDp,
                heightDp = case.heightDp,
                currentPage = 156,
                totalPages = 391,
                percentText = "39%",
                percentTextWidthDp = 12f,
                progressFraction = 0.39f,
                hasCover = true,
            )
            val spec = layout.spec
            val label = "${case.sizeClass} ${case.widthDp}x${case.heightDp}"

            assertEquals(label, case.sizeClass, spec.sizeClass)
            assertEquals(label, case.isFloor, spec.isFloor)
            assertEquals(label, case.coverWidthDp, spec.coverWidthDp, 0.001f)
            assertEquals(label, case.coverHeightDp, spec.coverHeightDp, 0.001f)
            assertEquals(label, case.coverX, layout.coverX, 0.001f)
            assertEquals(label, case.coverY, layout.coverY, 0.001f)
            assertEquals(label, case.titleFontSp, spec.titleFontSp, 0.001f)
            assertEquals(label, case.detailFontSp, spec.detailFontSp, 0.001f)
            assertEquals(label, case.barWidthDp, layout.barWidthDp, 0.001f)
            assertEquals(label, case.boxWidthDp, layout.boxWidthDp, 0.001f)
            assertEquals(label, case.currentFontSp, layout.currentFontSp, 0.001f)
            assertEquals(label, case.totalFontSp, layout.totalFontSp, 0.001f)
            assertEquals(label, case.percentFontSp, layout.percentFontSp, 0.001f)
            assertTrue(label, layout.coverVisible)
            assertEquals(label, case.widthDp - case.barWidthDp, layout.barX, 0.001f)
            assertEquals(label, layout.barX + (case.barWidthDp - case.boxWidthDp) / 2f, layout.barTextX, 0.001f)
            if (case.sizeClass == CompactV9SizeClass.X1) {
                assertFalse(label, layout.middleTextVisible)
                assertEquals(label, 0, layout.titleMaxLines)
            } else {
                assertTrue(label, layout.middleTextVisible)
                assertEquals(label, case.textX!!, layout.textX, 0.001f)
                assertEquals(label, case.textWidthDp!!, layout.textWidthDp, 0.001f)
                assertEquals(label, case.titleMaxLines, layout.titleMaxLines)
            }
        }
    }

    @Test
    fun `title max lines follow height buckets and reserve space for author and time`() {
        fun lines(
            widthDp: Float,
            heightDp: Float,
            hasAuthor: Boolean = true,
            hasTimeRemaining: Boolean = true,
        ) = compactV9Layout(
            widthDp = widthDp,
            heightDp = heightDp,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 12f,
            progressFraction = 0.39f,
            hasCover = true,
            hasAuthor = hasAuthor,
            hasTimeRemaining = hasTimeRemaining,
        ).titleMaxLines

        // 4x1 typical: 14sp title, 11sp author/time; usable height = h - 2dp border.
        // 1 line fits from 56 dp; 2 lines at 72 dp; 3 lines from 91 dp
        // (the medium_phone 3x1/1-row grant is ~109 dp -> 3 lines).
        assertEquals(1, lines(250f, 56f))
        assertEquals(1, lines(250f, 71f))
        assertEquals(2, lines(250f, 72f))
        assertEquals(2, lines(250f, 90f))
        assertEquals(3, lines(250f, 91f))
        assertEquals(3, lines(250f, 109f))
        assertEquals(3, lines(250f, 300f))

        // Other size classes have their own font-size-dependent thresholds.
        assertEquals(2, lines(180f, 83f)) // 3x1: 13sp title, 10sp details -> 3 lines from 84 dp
        assertEquals(3, lines(180f, 84f))
        assertEquals(2, lines(110f, 60f)) // 2x1: 9sp title, 7.5sp details -> 3 lines from 61 dp
        assertEquals(3, lines(110f, 61f))
        assertEquals(1, lines(320f, 72f)) // 5x1: 15sp title needs 75 dp for 2 lines
        assertEquals(1, lines(320f, 74f))
        assertEquals(2, lines(320f, 75f))
        assertEquals(2, lines(320f, 94f))
        assertEquals(3, lines(320f, 95f))

        // 40 dp floor keeps author/time and stays at 1 title line; with no
        // details (Mihon) it can use 2 lines but is capped below typical 3.
        assertEquals(1, lines(250f, 40f))
        assertEquals(1, lines(110f, 40f))
        assertEquals(2, lines(250f, 40f, hasAuthor = false, hasTimeRemaining = false))
        assertEquals(2, lines(110f, 40f, hasAuthor = false, hasTimeRemaining = false))

        // Mihon / missing details free space for more title lines at typical height.
        assertEquals(3, lines(250f, 72f, hasAuthor = false, hasTimeRemaining = false))
        assertEquals(2, lines(250f, 72f, hasAuthor = true, hasTimeRemaining = false))
        assertEquals(3, lines(250f, 90f, hasAuthor = true, hasTimeRemaining = false))

        // 1x1 renders no title at all.
        assertEquals(0, lines(72f, 72f))
    }

    @Test
    fun `long title can wrap to three lines at comfortable height without crowding details`() {
        val longTitle = "The Time Paradox: The New Psychology of Time That Will Change Your Life"
        assertTrue(longTitle.length > 40)

        val comfortable = compactV9Layout(
            widthDp = 266f,
            heightDp = 109f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 20f,
            progressFraction = 0.39f,
            hasCover = true,
            hasAuthor = true,
            hasTimeRemaining = true,
        )
        assertEquals(CompactV9SizeClass.X4, comfortable.spec.sizeClass)
        assertEquals(3, comfortable.titleMaxLines)
        assertTrue(comfortable.middleTextVisible)
        // The conservative line-height budget for 3 title lines + author +
        // time must fit inside the card's usable height (height - 2dp border).
        val titleLineHeightDp =
            comfortable.spec.titleFontSp * COMPACT_V9_TITLE_LINE_HEIGHT_FACTOR
        val detailLineHeightDp =
            comfortable.spec.detailFontSp * COMPACT_V9_DETAIL_LINE_HEIGHT_FACTOR
        val blockHeightDp = 3f * titleLineHeightDp +
            comfortable.spec.titleAuthorGapDp +
            2f * detailLineHeightDp +
            comfortable.spec.authorTimeGapDp
        assertTrue(
            blockHeightDp <= comfortable.heightDp - 2f * COMPACT_V9_BORDER_WIDTH_DP,
        )

        // At the canonical 72dp reference the same long title wraps to 2
        // lines (still above the old single-line limit) with details visible.
        val reference = compactV9Layout(
            widthDp = 266f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 20f,
            progressFraction = 0.39f,
            hasCover = true,
            hasAuthor = true,
            hasTimeRemaining = true,
        )
        assertEquals(2, reference.titleMaxLines)
    }

    @Test
    fun `pill geometry and colour follow the 4x1 reference at 39 percent`() {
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

        assertEquals(28.08f, layout.fillBottomDp, 0.001f)
        assertEquals(26.4125f, layout.safeTopDp, 0.001f)
        assertEquals(48.7375f, layout.safeBottomDp, 0.001f)
        assertEquals(28.08f, layout.pillCenterDp, 0.001f)
        assertEquals(24.21f, layout.pillWidthDp, 0.01f)
        assertEquals(14.625f, layout.pillHeightDp, 0.01f)
        assertEquals(20.7675f, layout.pillTopDp, 0.01f)
        assertEquals(222.895f, layout.pillLeftDp, 0.01f)
        assertEquals(5f, layout.currentTopDp, 0.001f)
        assertEquals(57.55f, layout.totalTopDp, 0.001f)
        assertEquals(12f, layout.currentFontSp, 0.001f)
        assertEquals(9f, layout.totalFontSp, 0.001f)
        assertEquals(10.5f, layout.percentFontSp, 0.001f)
        assertTrue(layout.currentIsWhite)
        assertFalse(layout.totalIsWhite)
        assertEquals("156", layout.currentText)
        assertEquals("391", layout.totalText)
    }

    @Test
    fun `3x1 72dp pill travels and clamps at 8 39 72 96 and 99 percent`() {
        fun layoutAt(progress: Float) = compactV9Layout(
            widthDp = 180f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "${(progress * 100).roundToInt()}%",
            percentTextWidthDp = 19.19f,
            progressFraction = progress,
            hasCover = true,
        )

        // 8%: fill 5.76 dp, pill clamps to top safe limit (just below current page).
        val at8 = layoutAt(0.08f)
        assertEquals(24.8375f, at8.safeTopDp, 0.001f)
        assertEquals(49.7875f, at8.safeBottomDp, 0.001f)
        assertEquals(5.76f, at8.fillBottomDp, 0.001f)
        assertEquals(24.8375f, at8.pillCenterDp, 0.001f)
        assertFalse(at8.currentIsWhite)
        assertFalse(at8.totalIsWhite)

        // 39%: pill rides the fill boundary at 28.08 dp.
        val at39 = layoutAt(0.39f)
        assertEquals(28.08f, at39.pillCenterDp, 0.001f)
        assertEquals(22.19f, at39.pillWidthDp, 0.01f)
        assertTrue(at39.currentIsWhite)
        assertFalse(at39.totalIsWhite)

        // 72%: pill clamps to bottom safe limit (just above total pages).
        val at72 = layoutAt(0.72f)
        assertEquals(51.84f, at72.fillBottomDp, 0.001f)
        assertEquals(49.7875f, at72.pillCenterDp, 0.001f)
        assertTrue(at72.currentIsWhite)
        assertFalse(at72.totalIsWhite)

        // 96% and 99%: pill stays clamped bottom; total page turns white.
        listOf(0.96f, 0.99f).forEach { progress ->
            val atHigh = layoutAt(progress)
            assertEquals(49.7875f, atHigh.pillCenterDp, 0.001f)
            assertTrue(atHigh.currentIsWhite)
            assertTrue(atHigh.totalIsWhite)
        }
    }

    @Test
    fun `3x1 40dp floor clamps at 39 percent and uses floor safe zone`() {
        val layout = compactV9Layout(
            widthDp = 180f,
            heightDp = 40f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 15.15f,
            progressFraction = 0.39f,
            hasCover = true,
        )

        assertEquals(CompactV9SizeClass.X3, layout.spec.sizeClass)
        assertTrue(layout.spec.isFloor)
        assertEquals(18.3375f, layout.safeTopDp, 0.001f)
        assertEquals(23.2375f, layout.safeBottomDp, 0.001f)
        assertEquals(15.6f, layout.fillBottomDp, 0.001f)
        assertEquals(18.3375f, layout.pillCenterDp, 0.001f)
        assertEquals(17.55f, layout.pillWidthDp, 0.01f)
        assertEquals(10.275f, layout.pillHeightDp, 0.01f)
        assertTrue(layout.currentIsWhite)
        assertFalse(layout.totalIsWhite)

        val at3 = compactV9Layout(
            widthDp = 180f,
            heightDp = 40f,
            currentPage = 156,
            totalPages = 391,
            percentText = "3%",
            percentTextWidthDp = 15.15f,
            progressFraction = 0.03f,
            hasCover = true,
        )
        assertEquals(1.2f, at3.fillBottomDp, 0.001f)
        assertEquals(18.3375f, at3.pillCenterDp, 0.001f)
        assertFalse(at3.currentIsWhite)
        assertFalse(at3.totalIsWhite)

        val at96 = compactV9Layout(
            widthDp = 180f,
            heightDp = 40f,
            currentPage = 156,
            totalPages = 391,
            percentText = "96%",
            percentTextWidthDp = 15.15f,
            progressFraction = 0.96f,
            hasCover = true,
        )
        assertEquals(38.4f, at96.fillBottomDp, 0.001f)
        assertEquals(23.2375f, at96.pillCenterDp, 0.001f)
        assertTrue(at96.currentIsWhite)
        assertTrue(at96.totalIsWhite)
    }

    @Test
    fun `no cover expands the middle text column left to the bar gap`() {
        val layout = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 21.21f,
            progressFraction = 0.39f,
            hasCover = false,
        )

        assertFalse(layout.coverVisible)
        assertEquals(5.5f, layout.textX, 0.001f)
        assertEquals(211.5f, layout.textWidthDp, 0.001f)
        assertEquals(220f, layout.barX, 0.001f)
    }

    @Test
    fun `mihon 4-digit current page shrinks one sp at 4x1`() {
        val layout = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 1120,
            totalPages = 1140,
            percentText = "3%",
            percentTextWidthDp = 15f,
            progressFraction = 0.03f,
            hasCover = true,
        )

        assertEquals("1120", layout.currentText)
        assertEquals("1140", layout.totalText)
        assertEquals(11f, layout.currentFontSp, 0.001f)
        assertEquals(9f, layout.totalFontSp, 0.001f)
        assertEquals(26.4125f - 1.05f, layout.safeTopDp, 0.001f)
        assertEquals(26.4125f - 1.05f, layout.pillCenterDp, 0.001f)
        assertFalse(layout.currentIsWhite)
        assertFalse(layout.totalIsWhite)
        assertEquals(11f, compactV9CurrentFontSp(12f, "1120"), 0.001f)
        assertEquals(12f, compactV9CurrentFontSp(12f, "156"), 0.001f)
        assertEquals(10f, compactV9CurrentFontSp(12f, "12345"), 0.001f)
    }

    @Test
    fun `missing total pages omits both bar numbers and still places the pill`() {
        val layout = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 0,
            totalPages = 0,
            percentText = "50%",
            percentTextWidthDp = 21.21f,
            progressFraction = 0.5f,
            hasCover = true,
        )

        assertNull(layout.currentText)
        assertNull(layout.totalText)
        assertEquals(13.8125f, layout.safeTopDp, 0.001f)
        assertEquals(58.1875f, layout.safeBottomDp, 0.001f)
        assertEquals(36f, layout.pillCenterDp, 0.001f)
        assertFalse(layout.currentIsWhite)
        assertFalse(layout.totalIsWhite)
    }

    @Test
    fun `1x1 fallback omits title author and time and 1x1 40dp also omits cover`() {
        val typical = compactV9Layout(
            widthDp = 72f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 19.19f,
            progressFraction = 0.39f,
            hasCover = true,
        )
        assertEquals(CompactV9SizeClass.X1, typical.spec.sizeClass)
        assertFalse(typical.middleTextVisible)
        assertTrue(typical.coverVisible)
        assertEquals(22f, typical.spec.coverWidthDp, 0.001f)
        assertEquals(33f, typical.spec.coverHeightDp, 0.001f)
        assertEquals(19.5f, typical.coverY, 0.001f)
        assertEquals(48f, typical.barX, 0.001f)
        assertEquals(24f, typical.barWidthDp, 0.001f)
        assertEquals(20f, typical.boxWidthDp, 0.001f)
        assertEquals(23.7875f, typical.safeTopDp, 0.001f)
        assertEquals(49.7875f, typical.safeBottomDp, 0.001f)

        val floor = compactV9Layout(
            widthDp = 40f,
            heightDp = 40f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 10f,
            progressFraction = 0.39f,
            hasCover = true,
        )
        assertEquals(CompactV9SizeClass.X1, floor.spec.sizeClass)
        assertTrue(floor.spec.isFloor)
        assertFalse(floor.coverVisible)
        assertFalse(floor.middleTextVisible)
        assertEquals("156", floor.currentText)
        assertEquals("391", floor.totalText)
        assertEquals(16f, floor.barX, 0.001f)
        assertEquals(24f, floor.barWidthDp, 0.001f)
    }

    @Test
    fun `size thresholds and taller vertical grants use expected classes`() {
        assertEquals(CompactV9SizeClass.X1, compactV9SizeSpec(89f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X2, compactV9SizeSpec(90f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X2, compactV9SizeSpec(144f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X3, compactV9SizeSpec(145f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X3, compactV9SizeSpec(214f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X4, compactV9SizeSpec(215f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X4, compactV9SizeSpec(284f, 72f).sizeClass)
        assertEquals(CompactV9SizeClass.X5, compactV9SizeSpec(285f, 72f).sizeClass)
        assertTrue(compactV9SizeSpec(180f, 55.9f).isFloor)
        assertFalse(compactV9SizeSpec(180f, 56f).isFloor)

        // Taller vertical grant keeps the typical 4x1 spec, centers the cover
        // and stretches the bar/fill/pill travel to the real granted height.
        val tall = compactV9Layout(
            widthDp = 250f,
            heightDp = 144f,
            currentPage = 156,
            totalPages = 391,
            percentText = "39%",
            percentTextWidthDp = 21.21f,
            progressFraction = 0.39f,
            hasCover = true,
        )
        assertEquals(CompactV9SizeClass.X4, tall.spec.sizeClass)
        assertFalse(tall.spec.isFloor)
        assertEquals((144f - 54f) / 2f, tall.coverY, 0.001f)
        assertEquals(144f * 0.39f, tall.fillBottomDp, 0.001f)
        assertEquals(144f - 5f - 9f * 1.05f, tall.totalTopDp, 0.001f)
    }

    @Test
    fun `progress is clamped and 0 and 100 percent place pill at safe limits`() {
        val zero = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "0%",
            percentTextWidthDp = 15f,
            progressFraction = -0.2f,
            hasCover = true,
        )
        assertEquals(0f, zero.progressFraction, 0.001f)
        assertEquals(0f, zero.fillBottomDp, 0.001f)
        assertEquals(zero.safeTopDp, zero.pillCenterDp, 0.001f)
        assertFalse(zero.currentIsWhite)
        assertFalse(zero.totalIsWhite)

        val full = compactV9Layout(
            widthDp = 250f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "100%",
            percentTextWidthDp = 25f,
            progressFraction = 1.4f,
            hasCover = true,
        )
        assertEquals(1f, full.progressFraction, 0.001f)
        assertEquals(72f, full.fillBottomDp, 0.001f)
        assertEquals(full.safeBottomDp, full.pillCenterDp, 0.001f)
        assertTrue(full.currentIsWhite)
        assertTrue(full.totalIsWhite)
    }

    @Test
    fun `pill width is clamped to the bar text box for long percentages`() {
        val layout = compactV9Layout(
            widthDp = 72f,
            heightDp = 72f,
            currentPage = 156,
            totalPages = 391,
            percentText = "100%",
            percentTextWidthDp = 80f,
            progressFraction = 1f,
            hasCover = true,
        )
        assertEquals(layout.boxWidthDp, layout.pillWidthDp, 0.001f)
        assertEquals(layout.barX + (layout.barWidthDp - layout.boxWidthDp) / 2f, layout.pillLeftDp, 0.001f)
    }

    @Test
    fun `compact labels keep the values and use v9 wording`() {
        assertEquals("39%", compactPercentLabel("39% Read"))
        assertEquals("3%", compactPercentLabel("3% Read"))
        assertEquals("100%", compactPercentLabel("100% Read"))
        assertEquals("39%", compactPercentLabel("39%"))
        // Same rounded percent as KOReader's Book status: 168/391 -> 43%.
        assertEquals("43%", compactPercentLabel(formatPercentLabel(168f / 391f)))
        assertEquals("7h 33m left", compactTimeRemainingLabel("7h 33m remaining"))
        assertEquals("45m left", compactTimeRemainingLabel("45m remaining"))
        assertEquals("7h 33m left", compactTimeRemainingLabel("7h 33m left"))
    }
}
