package io.github.woxakv.koreadercompanion.data.local.cover

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFormatDetectorTest {

    @Test
    fun `pdf extension is detected case-insensitively`() {
        assertTrue(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo.pdf"))
        assertTrue(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo.PDF"))
        assertTrue(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo.PdF"))
    }

    @Test
    fun `non-pdf extensions and names are not pdf by extension`() {
        assertFalse(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo.epub"))
        assertFalse(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo.pdfx"))
        assertFalse(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/pdf"))
        assertFalse(BookFormatDetector.hasPdfExtension("/storage/emulated/0/Books/Foo"))
    }

    @Test
    fun `pdf magic header is detected`() {
        assertTrue(BookFormatDetector.hasPdfMagic("%PDF-1.7\n".toByteArray()))
        assertTrue(BookFormatDetector.hasPdfMagic("%PDF-".toByteArray()))
        assertFalse(BookFormatDetector.hasPdfMagic("%PDF".toByteArray()))
        assertFalse(BookFormatDetector.hasPdfMagic("PK\u0003\u0004".toByteArray()))
        assertFalse(BookFormatDetector.hasPdfMagic(ByteArray(0)))
        assertFalse(BookFormatDetector.hasPdfMagic(null))
    }

    @Test
    fun `isPdf accepts extension or magic`() {
        assertTrue(BookFormatDetector.isPdf("/books/renamed.pdf", null))
        assertTrue(BookFormatDetector.isPdf("/books/renamed.bin", "%PDF-1.4".toByteArray()))
        assertFalse(BookFormatDetector.isPdf("/books/Book.epub", "PK\u0003\u0004".toByteArray()))
        assertFalse(BookFormatDetector.isPdf(null, null))
    }
}
