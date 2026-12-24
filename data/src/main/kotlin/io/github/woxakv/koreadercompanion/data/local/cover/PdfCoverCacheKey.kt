package io.github.woxakv.koreadercompanion.data.local.cover

/**
 * Identifies a rendered PDF cover by the book's path plus its mtime/size, so
 * the periodic widget refresh reuses the rendered image for the same book and
 * automatically re-renders when the file at that path is replaced or edited.
 */
data class PdfCoverCacheKey(
    val bookFilePath: String,
    val lastModifiedMillis: Long,
    val sizeBytes: Long,
) {
    companion object {
        fun of(bookFilePath: String, lastModifiedMillis: Long, sizeBytes: Long): PdfCoverCacheKey =
            PdfCoverCacheKey(bookFilePath, lastModifiedMillis, sizeBytes)
    }
}
