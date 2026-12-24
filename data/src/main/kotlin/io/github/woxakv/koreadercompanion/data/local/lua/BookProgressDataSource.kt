package io.github.woxakv.koreadercompanion.data.local.lua

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import org.luaj.vm2.LuaTable
import javax.inject.Inject

class BookProgressDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val luaChunkLoader: LuaChunkLoader,
) {
    suspend fun readPercentFinished(documentFile: DocumentFile): Double? {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return null
        val table = stream.use { luaChunkLoader.loadTable(it, "metadata.lua") }
        val value = table.get("percent_finished")
        return if (value.isnil()) null else value.todouble()
    }

    /**
     * Unlike `percent_finished`, `status` isn't a flat top-level key - it
     * lives nested inside the sidecar's `summary` sub-table, e.g.
     * `["summary"] = { ["status"] = "reading", ... }`. Both levels need their
     * own nil guard: the sidecar may have no `summary` table at all, or a
     * `summary` table without a `status` key inside it.
     */
    suspend fun readStatus(documentFile: DocumentFile): String? {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return null
        val table = stream.use { luaChunkLoader.loadTable(it, "metadata.lua") }
        val summary = table.get("summary")
        if (summary.isnil()) return null
        val status = summary.get("status")
        return if (status.isnil()) null else status.tojstring()
    }

    /**
     * KOReader's stats DB title comes from `doc_props.display_title`, which
     * honors custom metadata edits (`custom_props`) and otherwise falls back
     * to the document's own title. Reading it from the sidecar gives the
     * exact title KOReader used, which matters when it differs from the
     * EPUB OPF title (or for PDFs, which have no OPF title at all).
     */
    suspend fun readDisplayTitle(documentFile: DocumentFile): String? {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return null
        val table = stream.use { luaChunkLoader.loadTable(it, "metadata.lua") }
        return displayTitleFromTable(table)
    }

    companion object {
        /**
         * Pure table lookup, ordered custom-overrides-first like KOReader's
         * `custom_props[prop_key] or original_props[prop_key]`. Nil/non-string
         * or blank values fall through to the next candidate.
         */
        fun displayTitleFromTable(table: LuaTable): String? {
            val candidates = listOf(
                lookupString(table, "custom_props", "display_title"),
                lookupString(table, "custom_props", "title"),
                lookupString(table, "doc_props", "display_title"),
                lookupString(table, "doc_props", "title"),
            )
            return candidates.firstOrNull { it != null }
        }

        private fun lookupString(table: LuaTable, section: String, key: String): String? {
            val subTable = table.get(section)
            if (!subTable.istable()) return null
            val value = subTable.get(key)
            if (value.isnil()) return null
            return value.tojstring().trim().ifBlank { null }
        }
    }
}
