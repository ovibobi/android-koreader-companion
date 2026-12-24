package io.github.woxakv.koreadercompanion.data.local.pdf

import android.content.Context
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreadercompanion.core.coroutines.DispatcherProvider
import io.github.woxakv.koreadercompanion.data.local.cover.BookFormatDetector
import io.github.woxakv.koreadercompanion.data.local.cover.CoverImageProcessor
import io.github.woxakv.koreadercompanion.data.local.cover.PdfCoverCacheKey
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SAF-facing PDF cover data source. [PdfRenderer][android.graphics.pdf.PdfRenderer]
 * needs a seekable file descriptor, so the content:// stream is copied to a
 * temp file in the app cache dir, rendered, and the temp file is deleted.
 *
 * Rendered covers are cached in memory keyed by path + mtime + size so the
 * periodic widget refresh does not re-copy/re-render the same PDF every time;
 * a replaced/edited book changes the key and renders fresh.
 */
@Singleton
class PdfCoverDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatcherProvider: DispatcherProvider,
) {

    private val cacheLock = Any()
    private val cache = LinkedHashMap<PdfCoverCacheKey, ByteArray>()

    /**
     * Reads the first bytes of [documentFile] to check for the `%PDF-` magic.
     * Used when the filename extension doesn't say "pdf" (renamed/extensionless
     * PDFs). Any read failure simply means "not detected as PDF".
     */
    suspend fun hasPdfMagic(documentFile: DocumentFile): Boolean = withContext(dispatcherProvider.io) {
        runCatching {
            val stream = context.contentResolver.openInputStream(documentFile.uri) ?: return@runCatching false
            stream.use { input ->
                val header = ByteArray(BookFormatDetector.PDF_MAGIC_LENGTH)
                var read = 0
                while (read < header.size) {
                    val count = input.read(header, read, header.size - read)
                    if (count <= 0) break
                    read += count
                }
                BookFormatDetector.hasPdfMagic(header.copyOf(read))
            }
        }.getOrDefault(false)
    }

    /**
     * Extracts the cover of a SAF-resolved PDF book, caching by
     * [bookFilePath] + `DocumentFile` mtime/size.
     */
    suspend fun extractCoverBytes(documentFile: DocumentFile, bookFilePath: String): ByteArray? {
        val key = runCatching {
            PdfCoverCacheKey.of(
                bookFilePath = bookFilePath,
                lastModifiedMillis = documentFile.lastModified(),
                sizeBytes = documentFile.length(),
            )
        }.getOrNull()
        if (key != null) {
            synchronized(cacheLock) { cache[key] }?.let { return it }
        }

        val rendered = withContext(dispatcherProvider.io) {
            val bytes = renderCoverFromDocument(documentFile)
            if (bytes != null) {
                runCatching { CoverImageProcessor.downsample(bytes) }.getOrDefault(bytes)
            } else {
                null
            }
        }
        if (key != null && rendered != null) {
            synchronized(cacheLock) {
                cache[key] = rendered
                while (cache.size > MAX_CACHE_ENTRIES) {
                    cache.remove(cache.keys.first())
                }
            }
        }
        return rendered
    }

    /**
     * Direct-file entry point for real PDF paths (used by instrumented tests
     * and useful for exercising the extractor with an owner-provided PDF).
     */
    suspend fun extractCoverBytesFromPdfFile(pdfFile: File): ByteArray? = withContext(dispatcherProvider.io) {
        val bytes = PdfCoverExtractor.extractCoverBytes(pdfFile) ?: return@withContext null
        runCatching { CoverImageProcessor.downsample(bytes) }.getOrDefault(bytes)
    }

    private fun renderCoverFromDocument(documentFile: DocumentFile): ByteArray? {
        val tempDir = File(context.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }
        val tempFile = try {
            File.createTempFile("cover_", ".pdf", tempDir)
        } catch (error: Exception) {
            Log.w(TAG, "Unable to create temp PDF file for cover rendering", error)
            return null
        }
        return try {
            val input = context.contentResolver.openInputStream(documentFile.uri)
            if (input == null) {
                Log.w(TAG, "Unable to open PDF stream for cover rendering")
                return null
            }
            input.use { source ->
                tempFile.outputStream().use { target -> source.copyTo(target) }
            }
            PdfCoverExtractor.extractCoverBytes(tempFile)
        } catch (error: Exception) {
            Log.w(TAG, "Unable to copy PDF to temp file for cover rendering", error)
            null
        } finally {
            tempFile.delete()
        }
    }

    private companion object {
        const val TAG = "PdfCoverDataSource"
        const val TEMP_DIR_NAME = "pdf-cover"
        const val MAX_CACHE_ENTRIES = 4
    }
}
