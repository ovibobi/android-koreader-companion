package io.github.woxakv.koreadercompanion.data.local.cover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PdfCoverCacheKeyTest {

    @Test
    fun `same path mtime and size yield equal keys`() {
        val first = PdfCoverCacheKey.of("/books/Foo.pdf", 1234L, 5678L)
        val second = PdfCoverCacheKey.of("/books/Foo.pdf", 1234L, 5678L)
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `changing path mtime or size invalidates the key`() {
        val base = PdfCoverCacheKey.of("/books/Foo.pdf", 1234L, 5678L)
        assertNotEquals(base, PdfCoverCacheKey.of("/books/Bar.pdf", 1234L, 5678L))
        assertNotEquals(base, PdfCoverCacheKey.of("/books/Foo.pdf", 1235L, 5678L))
        assertNotEquals(base, PdfCoverCacheKey.of("/books/Foo.pdf", 1234L, 5679L))
    }
}
