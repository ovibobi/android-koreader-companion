package io.github.woxakv.koreadercompanion.data.local.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.woxakv.koreadercompanion.data.local.cover.CoverImageProcessor
import io.github.woxakv.koreadercompanion.data.local.cover.PdfCoverSizing
import java.io.File

/**
 * Renders page 1 of a PDF file with Android's framework [PdfRenderer] and
 * returns it as JPEG bytes in the same representation the existing cover
 * pipeline consumes. Only page 1 is rendered; the page, renderer, descriptor
 * and any caller-owned temp file are always closed.
 *
 * Fails gracefully (returns null) for empty, corrupt, unreadable or
 * password-protected PDFs: [PdfRenderer] throws [SecurityException] for
 * encrypted/password-protected documents and [java.io.IOException] for
 * malformed ones, both caught here.
 */
object PdfCoverExtractor {

    private const val TAG = "PdfCoverExtractor"
    const val DEFAULT_MAX_DIMENSION_PX = CoverImageProcessor.DEFAULT_MAX_DIMENSION_PX

    fun extractCoverBytes(
        pdfFile: File,
        maxDimensionPx: Int = DEFAULT_MAX_DIMENSION_PX,
    ): ByteArray? {
        if (!pdfFile.isFile || pdfFile.length() == 0L) return null
        return try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val dimensions = PdfCoverSizing.targetDimensions(page.width, page.height, maxDimensionPx)
                            ?: return@use null
                        val (width, height) = dimensions
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            // PDF pages are typically transparent; fill white so
                            // blank areas don't render as black in the JPEG.
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            CoverImageProcessor.encodeJpeg(bitmap)
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Unable to render PDF cover for ${pdfFile.name}", error)
            null
        } catch (error: OutOfMemoryError) {
            Log.w(TAG, "Out of memory rendering PDF cover for ${pdfFile.name}", error)
            null
        }
    }
}
