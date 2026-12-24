package io.github.woxakv.koreadercompanion.data.local.cover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PdfCoverSizingTest {

    @Test
    fun `portrait page is scaled to fit max dimension preserving aspect ratio`() {
        assertEquals(320 to 480, PdfCoverSizing.targetDimensions(600, 900, 480))
        assertEquals(339 to 480, PdfCoverSizing.targetDimensions(1000, 1414, 480))
    }

    @Test
    fun `landscape page is capped by width`() {
        assertEquals(480 to 320, PdfCoverSizing.targetDimensions(900, 600, 480))
    }

    @Test
    fun `small page is not upscaled`() {
        assertEquals(120 to 180, PdfCoverSizing.targetDimensions(120, 180, 480))
    }

    @Test
    fun `invalid dimensions or max size yield null`() {
        assertNull(PdfCoverSizing.targetDimensions(0, 100, 480))
        assertNull(PdfCoverSizing.targetDimensions(100, -1, 480))
        assertNull(PdfCoverSizing.targetDimensions(100, 100, 0))
    }
}
