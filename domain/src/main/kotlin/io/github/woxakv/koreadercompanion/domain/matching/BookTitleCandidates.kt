package io.github.woxakv.koreadercompanion.domain.matching

/**
 * Builds the list of titles that may identify the open book, mirroring
 * KOReader's `display_title` resolution: an EPUB's OPF title when present,
 * the filename without its last extension (KOReader's fallback), and the
 * custom/display title from the book's `.sdr` sidecar when available.
 *
 * Pure string logic so it can be unit tested without Android.
 */
object BookTitleCandidates {

    /**
     * Returns the basename of [bookFilePath] with its last extension stripped
     * (KOReader's `splitFileNameType` fallback). A name with no dot is
     * returned unchanged; blank/empty input yields null.
     */
    fun fileNameWithoutLastExtension(bookFilePath: String): String? {
        val fileName = bookFilePath.substringAfterLast('/')
        if (fileName.isBlank()) return null
        val lastDot = fileName.lastIndexOf('.')
        val withoutExtension = if (lastDot >= 0) fileName.substring(0, lastDot) else fileName
        return withoutExtension.trim().ifBlank { null }
    }

    fun forOpenBook(
        epubTitle: String?,
        bookFilePath: String,
        sidecarDisplayTitle: String?,
    ): List<String> = listOfNotNull(
        epubTitle?.trim()?.ifBlank { null },
        fileNameWithoutLastExtension(bookFilePath),
        sidecarDisplayTitle?.trim()?.ifBlank { null },
    ).distinct()
}
