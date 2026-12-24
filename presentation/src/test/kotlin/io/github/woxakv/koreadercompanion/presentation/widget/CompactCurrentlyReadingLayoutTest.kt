package io.github.woxakv.koreadercompanion.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactCurrentlyReadingLayoutTest {

    @Test
    fun `3x1 at 72 dp uses narrow three-band Option C layout`() {
        val spec = compactWidgetLayoutSpec(widthDp = 180f, heightDp = 72f)

        assertEquals(CompactWidgetLayoutMode.THREE_BAND, spec.mode)
        assertTrue(spec.narrow)
        assertEquals(6f, spec.horizontalPaddingDp)
        assertEquals(3f, spec.verticalPaddingDp)
        assertEquals(36f, spec.coverWidthDp)
        assertEquals(54f, spec.coverHeightDp)
        assertEquals(4f, spec.coverCornerRadiusDp)
        assertEquals(8f, spec.coverGapDp)
        assertEquals(14f, spec.titleFontSizeSp)
        assertEquals(10f, spec.detailFontSizeSp)
        assertEquals(11f, spec.percentFontSizeSp)
        assertTrue(spec.percentBold)
        assertEquals(4f, spec.barHeightDp)
        assertEquals(12f, spec.emptyStateFontSizeSp)
    }

    @Test
    fun `4x1 and 5x1 at 72 dp use full-width three-band Option C layout`() {
        listOf(250f, 320f).forEach { width ->
            val spec = compactWidgetLayoutSpec(widthDp = width, heightDp = 72f)

            assertEquals(CompactWidgetLayoutMode.THREE_BAND, spec.mode)
            assertFalse(spec.narrow)
            assertEquals(36f, spec.coverWidthDp)
            assertEquals(54f, spec.coverHeightDp)
            assertEquals(14f, spec.titleFontSizeSp)
            assertEquals(11f, spec.detailFontSizeSp)
            assertEquals(11f, spec.percentFontSizeSp)
            assertEquals(4f, spec.barHeightDp)
        }
    }

    @Test
    fun `height threshold of 56 dp switches to comfortable Option C`() {
        val spec = compactWidgetLayoutSpec(widthDp = 180f, heightDp = 56f)

        assertEquals(CompactWidgetLayoutMode.THREE_BAND, spec.mode)
    }

    @Test
    fun `4x1 and 5x1 at 40 dp use variant B tight field columns`() {
        listOf(250f, 320f).forEach { width ->
            val spec = compactWidgetLayoutSpec(widthDp = width, heightDp = 40f)

            assertEquals(CompactWidgetLayoutMode.FIELD_COLUMNS, spec.mode)
            assertFalse(spec.narrow)
            assertEquals(20f, spec.coverWidthDp)
            assertEquals(30f, spec.coverHeightDp)
            assertEquals(3f, spec.coverCornerRadiusDp)
            assertEquals(5f, spec.coverGapDp)
            assertEquals(11f, spec.titleFontSizeSp)
            assertEquals(10f, spec.detailFontSizeSp)
            assertEquals(10f, spec.percentFontSizeSp)
            assertTrue(spec.percentBold)
            assertEquals(3f, spec.barHeightDp)
            assertEquals(10f, spec.emptyStateFontSizeSp)
        }
    }

    @Test
    fun `3x1 at 40 dp uses the minimal 4-field fallback`() {
        val spec = compactWidgetLayoutSpec(widthDp = 180f, heightDp = 40f)

        assertEquals(CompactWidgetLayoutMode.MINIMAL, spec.mode)
        assertTrue(spec.narrow)
        assertEquals(20f, spec.coverWidthDp)
        assertEquals(30f, spec.coverHeightDp)
        assertEquals(3f, spec.coverCornerRadiusDp)
        assertEquals(5f, spec.coverGapDp)
        assertEquals(11f, spec.titleFontSizeSp)
        assertEquals(10f, spec.detailFontSizeSp)
        assertEquals(10f, spec.percentFontSizeSp)
        assertFalse(spec.percentBold)
        assertEquals(3f, spec.barHeightDp)
        assertEquals(10f, spec.emptyStateFontSizeSp)
    }

    @Test
    fun `compact percent label drops the Read suffix but keeps the value`() {
        assertEquals("54%", compactPercentLabel("54% Read"))
        assertEquals("3%", compactPercentLabel("3% Read"))
        assertEquals("100%", compactPercentLabel("100% Read"))
        assertEquals("54%", compactPercentLabel("54%"))
    }

    @Test
    fun `compact time label replaces remaining with left`() {
        assertEquals("2h 38m left", compactTimeRemainingLabel("2h 38m remaining"))
        assertEquals("45m left", compactTimeRemainingLabel("45m remaining"))
        assertEquals("2h 38m left", compactTimeRemainingLabel("2h 38m left"))
    }

    @Test
    fun `compact position label uses slash form and is omitted without a total`() {
        assertEquals("Page 198/364", compactPositionLabel("Page", 198, 364))
        assertEquals("Chapter 1120/1140", compactPositionLabel("Chapter", 1120, 1140))
        assertNull(compactPositionLabel("Page", 0, 0))
        assertNull(compactPositionLabel("Page", 5, -1))
    }
}
