package io.github.woxakv.koreadercompanion.data.local.lua

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import org.luaj.vm2.LuaNumber
import org.luaj.vm2.LuaTable
import javax.inject.Inject

/**
 * Reading-position fields stored in a KOReader per-book sidecar. All three
 * keys are optional: `last_page` and `doc_pages` are written by
 * ReaderPaging:onSaveSettings for paged/fixed-layout documents (PDF, CBZ,
 * ...), while rolling documents (reflowable EPUB) only save
 * `percent_finished` (and `last_xpointer`). Missing or non-numeric keys stay
 * null so callers can apply their own fallbacks.
 */
data class SidecarProgress(
    val percentFinished: Double?,
    val lastPage: Int?,
    val docPages: Int?,
)

class BookProgressDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val luaChunkLoader: LuaChunkLoader,
) {
    /**
     * Reads `percent_finished`, `last_page` and `doc_pages` from one parse of
     * the sidecar file. Returns null only if the file cannot be opened;
     * individual missing keys are represented as null fields.
     */
    suspend fun readProgress(documentFile: DocumentFile): SidecarProgress? {
        val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return null
        val table = stream.use { luaChunkLoader.loadTable(it, "metadata.lua") }
        return progressFromTable(table)
    }

    suspend fun readPercentFinished(documentFile: DocumentFile): Double? =
        readProgress(documentFile)?.percentFinished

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
         * Pure table lookup for the reading-position keys. Number parsing is
         * deliberately unclamped: range checks / plausibility fallbacks belong
         * to the page-selection logic, and raw out-of-range values are still
         * useful for tests and diagnostics.
         */
        fun progressFromTable(table: LuaTable): SidecarProgress = SidecarProgress(
            percentFinished = (table.get("percent_finished") as? LuaNumber)?.todouble(),
            lastPage = lookupInt(table, "last_page"),
            docPages = lookupInt(table, "doc_pages"),
        )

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

        private fun lookupInt(table: LuaTable, key: String): Int? {
            // luaj's isnumber()/isstring() also accept numeric strings, so
            // match real Lua numbers (LuaInteger/LuaDouble) by type instead.
            return (table.get(key) as? LuaNumber)?.toint()
        }
    }
}
