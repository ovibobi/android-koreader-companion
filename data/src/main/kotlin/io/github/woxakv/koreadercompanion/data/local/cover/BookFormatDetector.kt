package io.github.woxakv.koreadercompanion.data.local.cover

/**
 * Pure book-format detection. PDF is recognized either by extension or by
 * the `%PDF-` header magic (so a renamed/extensionless PDF still works and a
 * `.pdf`-named corrupt file still goes down the graceful-null PDF path).
 */
object BookFormatDetector {

    private val PDF_MAGIC = "%PDF-".toByteArray(Charsets.US_ASCII)
    const val PDF_MAGIC_LENGTH = 5

    fun hasPdfExtension(bookFilePath: String): Boolean {
        val fileName = bookFilePath.substringAfterLast('/')
        val lastDot = fileName.lastIndexOf('.')
        if (lastDot < 0) return false
        return fileName.substring(lastDot + 1).equals("pdf", ignoreCase = true)
    }

    fun hasPdfMagic(headerBytes: ByteArray?): Boolean {
        if (headerBytes == null || headerBytes.size < PDF_MAGIC.size) return false
        return PDF_MAGIC.indices.all { headerBytes[it] == PDF_MAGIC[it] }
    }

    fun isPdf(bookFilePath: String?, headerBytes: ByteArray?): Boolean =
        (bookFilePath != null && hasPdfExtension(bookFilePath)) || hasPdfMagic(headerBytes)
}
