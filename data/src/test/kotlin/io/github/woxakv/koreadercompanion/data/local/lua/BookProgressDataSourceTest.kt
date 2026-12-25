package io.github.woxakv.koreadercompanion.data.local.lua

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.luaj.vm2.LuaTable

class BookProgressDataSourceTest {

    @Test
    fun `doc_props display_title is read from sidecar table`() {
        val table = LuaTable().apply {
            set("doc_props", LuaTable().apply { set("display_title", "Edited Title") })
        }
        assertEquals("Edited Title", BookProgressDataSource.displayTitleFromTable(table))
    }

    @Test
    fun `custom_props overrides doc_props`() {
        val table = LuaTable().apply {
            set("doc_props", LuaTable().apply { set("display_title", "Original Title") })
            set("custom_props", LuaTable().apply { set("title", "Custom Title") })
        }
        assertEquals("Custom Title", BookProgressDataSource.displayTitleFromTable(table))
    }

    @Test
    fun `falls back to doc_props title when display_title missing`() {
        val table = LuaTable().apply {
            set("doc_props", LuaTable().apply { set("title", "Raw Title") })
        }
        assertEquals("Raw Title", BookProgressDataSource.displayTitleFromTable(table))
    }

    @Test
    fun `missing or blank sidecar titles yield null`() {
        assertNull(BookProgressDataSource.displayTitleFromTable(LuaTable()))
        val blank = LuaTable().apply {
            set("doc_props", LuaTable().apply { set("display_title", "   ") })
        }
        assertNull(BookProgressDataSource.displayTitleFromTable(blank))
    }

    @Test
    fun `progress reads percent_finished last_page and doc_pages together`() {
        val table = LuaTable().apply {
            set("percent_finished", 0.429667)
            set("last_page", 168)
            set("doc_pages", 391)
        }

        assertEquals(
            SidecarProgress(percentFinished = 0.429667, lastPage = 168, docPages = 391),
            BookProgressDataSource.progressFromTable(table),
        )
    }

    @Test
    fun `progress leaves missing or non-numeric keys null`() {
        assertEquals(
            SidecarProgress(percentFinished = null, lastPage = null, docPages = null),
            BookProgressDataSource.progressFromTable(LuaTable()),
        )
        val wrongTypes = LuaTable().apply {
            set("percent_finished", "not a number")
            set("last_page", "168")
            set("doc_pages", LuaTable())
        }
        val progress = BookProgressDataSource.progressFromTable(wrongTypes)
        assertNull(progress.percentFinished)
        assertNull(progress.lastPage)
        assertNull(progress.docPages)
    }

    @Test
    fun `progress parses numeric doubles and preserves out-of-range raw values for the resolver`() {
        val table = LuaTable().apply {
            set("percent_finished", 1.25)
            set("last_page", 999)
            set("doc_pages", 0)
        }

        val progress = BookProgressDataSource.progressFromTable(table)

        assertEquals(1.25, progress.percentFinished!!, 0.0)
        // Raw values are preserved; resolveSidecarPagePosition clamps
        // last_page and rejects non-positive doc_pages.
        assertEquals(999, progress.lastPage)
        assertEquals(0, progress.docPages)

        val luaIntegerLastPage = LuaTable().apply {
            set("last_page", 168.0)
            set("doc_pages", 391.0)
        }
        val integerProgress = BookProgressDataSource.progressFromTable(luaIntegerLastPage)
        assertEquals(168, integerProgress.lastPage)
        assertEquals(391, integerProgress.docPages)
    }
}
