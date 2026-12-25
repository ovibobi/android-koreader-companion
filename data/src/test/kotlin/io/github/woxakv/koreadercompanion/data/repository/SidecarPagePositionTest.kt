package io.github.woxakv.koreadercompanion.data.repository

import io.github.woxakv.koreadercompanion.data.local.lua.SidecarProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SidecarPagePositionTest {

    @Test
    fun `matches KOReader status bar page when a sliver of the next page is visible`() {
        // Continuous scroll mode: sidecar last_page = getTopPage() = 160,
        // footer pageno/current_page = 161, percent_finished = 161/391.
        val position = resolveSidecarPagePosition(
            SidecarProgress(percentFinished = 161.0 / 391.0, lastPage = 160, docPages = 391),
            statsPages = 364,
        )
        assertEquals(SidecarPagePosition(currentPage = 161, totalPages = 391), position)
        assertEquals(
            SidecarPagePosition(currentPage = 161, totalPages = 391),
            resolveSidecarPagePosition(
                SidecarProgress(percentFinished = 161.0 / 391.0, lastPage = 160, docPages = null),
                statsPages = 391,
            ),
        )
    }

    @Test
    fun `falls back to last_page when percent_finished is missing and clamps it`() {
        assertEquals(
            SidecarPagePosition(168, 391),
            resolveSidecarPagePosition(SidecarProgress(null, lastPage = 168, docPages = 391), 364),
        )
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
    fun `uses percent_finished scaled by totalPages when last_page is missing or agrees`() {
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
            resolveSidecarPagePosition(SidecarProgress(168.0 / 364.0, lastPage = 168, docPages = 0), 364),
        )
        assertEquals(
            SidecarPagePosition(168, 364),
            resolveSidecarPagePosition(SidecarProgress(168.0 / 364.0, lastPage = 168, docPages = -8), 364),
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
