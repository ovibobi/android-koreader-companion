package io.github.woxakv.koreadercompanion.domain.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookTitleCandidatesTest {

    @Test
    fun `filename fallback strips the last extension`() {
        assertEquals("My Book", BookTitleCandidates.fileNameWithoutLastExtension("/storage/emulated/0/Books/My Book.epub"))
        assertEquals("My.Book", BookTitleCandidates.fileNameWithoutLastExtension("/storage/emulated/0/Books/My.Book.pdf"))
        assertEquals("L'Attentat", BookTitleCandidates.fileNameWithoutLastExtension("/storage/emulated/0/Books/L'Attentat.PDF"))
    }

    @Test
    fun `filename fallback handles names without extension and blank input`() {
        assertEquals("Book", BookTitleCandidates.fileNameWithoutLastExtension("/books/Book"))
        assertEquals("Book", BookTitleCandidates.fileNameWithoutLastExtension("Book"))
        assertNull(BookTitleCandidates.fileNameWithoutLastExtension(""))
        assertNull(BookTitleCandidates.fileNameWithoutLastExtension("/books/"))
        assertNull(BookTitleCandidates.fileNameWithoutLastExtension(".pdf"))
    }

    @Test
    fun `candidates include opf title filename fallback and sidecar display title`() {
        val candidates = BookTitleCandidates.forOpenBook(
            epubTitle = "Original Title",
            bookFilePath = "/storage/emulated/0/Books/Original Title.epub",
            sidecarDisplayTitle = "Edited Title",
        )
        assertEquals(listOf("Original Title", "Edited Title"), candidates)
        assertTrue(BookTitleMatcher.matchesAny(candidates, "Edited Title"))
    }

    @Test
    fun `candidates for a PDF without opf title use filename and sidecar title`() {
        val candidates = BookTitleCandidates.forOpenBook(
            epubTitle = null,
            bookFilePath = "/storage/emulated/0/Books/My Book.pdf",
            sidecarDisplayTitle = null,
        )
        assertEquals(listOf("My Book"), candidates)
        assertTrue(BookTitleMatcher.matchesAny(candidates, "My Book"))
    }

    @Test
    fun `blank candidates are omitted`() {
        val candidates = BookTitleCandidates.forOpenBook(
            epubTitle = "  ",
            bookFilePath = "/storage/emulated/0/Books/My Book.pdf",
            sidecarDisplayTitle = "",
        )
        assertEquals(listOf("My Book"), candidates)
    }
}
