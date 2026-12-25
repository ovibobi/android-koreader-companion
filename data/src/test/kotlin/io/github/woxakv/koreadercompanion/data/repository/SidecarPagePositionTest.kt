package io.github.woxakv.koreadercompanion.data.repository

import io.github.woxakv.koreadercompanion.data.local.lua.SidecarProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SidecarPagePositionTest {

    @Test
    fun `prefers last_page and doc_pages for paged documents`() {
        val position = resolveSidecarPagePosition(
            SidecarProgress(percentFinished = 144.0 / 391.0, lastPage = 168, docPages = 391),
            statsPages = 364,
        )
        assertEquals(SidecarPagePosition(currentPage = 168, totalPages = 391), position)
    }

    @Test
    fun `clamps last_page to 1 through totalPages`() {
        assertEquals(
            SidecarPagePosition(391, 391),
            resolveSidecarPagePosition(SidecarProgress(null, lastPage = 500, docPages = 391), 364),
        )
        assertEquals(
            SidecarPagePosition(1, 391),
            resolveSidecarPagePosition(SidecarProgress(null, lastPage = 0, docPages = 391), 364),
        )
        assertEquals(
            SidecarPagePosition(1, 391),
            resolveSidecarPagePosition(SidecarProgress(null, lastPage = -4, docPages = 391), 364),
        )
    }

    @Test
    fun `falls back to percent_finished scaled by totalPages when last_page is missing`() {
        assertEquals(
            SidecarPagePosition(168, 391),
            resolveSidecarPagePosition(SidecarProgress(0.43, lastPage = null, docPages = 391), 364),
        )
        assertEquals(
            SidecarPagePosition(182, 364),
            resolveSidecarPagePosition(SidecarProgress(0.5, lastPage = null, docPages = null), 364),
        )
    }

    @Test
    fun `rejects implausible doc_pages and uses statistics pages`() {
        assertEquals(
            SidecarPagePosition(168, 364),
            resolveSidecarPagePosition(SidecarProgress(0.43, lastPage = 168, docPages = 0), 364),
        )
        assertEquals(
            SidecarPagePosition(168, 364),
            resolveSidecarPagePosition(SidecarProgress(0.43, lastPage = 168, docPages = -8), 364),
        )
        // last_page is clamped against the fallback statistics page count.
        assertEquals(
            SidecarPagePosition(364, 364),
            resolveSidecarPagePosition(SidecarProgress(null, lastPage = 500, docPages = 0), 364),
        )
    }

    @Test
    fun `returns null when no sidecar position or no valid page count exists`() {
        assertNull(resolveSidecarPagePosition(null, 364))
        assertNull(resolveSidecarPagePosition(SidecarProgress(null, null, null), 364))
        assertNull(resolveSidecarPagePosition(SidecarProgress(null, null, 391), 364))
        assertNull(resolveSidecarPagePosition(SidecarProgress(0.5, lastPage = 10, docPages = null), 0))
    }
}
