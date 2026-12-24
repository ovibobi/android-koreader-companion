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
}
