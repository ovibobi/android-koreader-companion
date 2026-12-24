package io.github.woxakv.koreadercompanion.data.local.pdf

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.documentfile.provider.DocumentFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.woxakv.koreadercompanion.core.coroutines.StandardDispatcherProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * On-device proof that [PdfCoverExtractor] renders page 1 of a real PDF with
 * [PdfRenderer], handles bad inputs gracefully, and that [PdfCoverDataSource]
 * caches and cleans up temp files. The PDF is generated with framework
 * [PdfDocument], so no binary fixture is committed.
 */
@RunWith(AndroidJUnit4::class)
class PdfCoverExtractorInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun writeSyntheticPdf(file: File): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(600, 900, 1).create()
        val page = document.startPage(pageInfo)
        page.canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.RED
            style = Paint.Style.FILL
        }
        page.canvas.drawRect(150f, 300f, 450f, 600f, paint)
        document.finishPage(page)
        FileOutputStream(file).use { output -> document.writeTo(output) }
        document.close()
        return file
    }

    @Test
    fun rendersPageOneAtThumbnailSizeOnWhiteBackground() {
        val pdf = writeSyntheticPdf(File(context.cacheDir, "pdf-cover-extractor-test.pdf"))
        try {
            assertTrue(pdf.readBytes().take(5).toByteArray().contentEquals("%PDF-".toByteArray()))

            val bytes = PdfCoverExtractor.extractCoverBytes(pdf)

            assertNotNull(bytes)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes!!.size, bounds)
            assertTrue("width=${bounds.outWidth}", bounds.outWidth in 300..340)
            assertTrue("height=${bounds.outHeight}", bounds.outHeight in 460..490)

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            assertNotNull(bitmap)
            try {
                val center = bitmap!!.getPixel(bitmap.width / 2, bitmap.height / 2)
                assertTrue("center should be red, was ${Integer.toHexString(center)}", Color.red(center) > 150 &&
                    Color.green(center) < 100 && Color.blue(center) < 100)
                val corner = bitmap.getPixel(2, 2)
                assertTrue("corner should be white, was ${Integer.toHexString(corner)}", Color.red(corner) > 200 &&
                    Color.green(corner) > 200 && Color.blue(corner) > 200)
            } finally {
                bitmap.recycle()
            }
        } finally {
            pdf.delete()
        }
    }

    @Test
    fun emptyCorruptAndNonPdfFilesReturnNullWithoutCrashing() {
        val empty = File(context.cacheDir, "empty.pdf").apply { writeBytes(ByteArray(0)) }
        val corrupt = File(context.cacheDir, "corrupt.pdf").apply { writeText("%PDF-1.7 not a real pdf") }
        val notPdf = File(context.cacheDir, "not-pdf.txt").apply { writeText("hello") }
        try {
            assertNull(PdfCoverExtractor.extractCoverBytes(empty))
            assertNull(PdfCoverExtractor.extractCoverBytes(corrupt))
            assertNull(PdfCoverExtractor.extractCoverBytes(notPdf))
        } finally {
            empty.delete()
            corrupt.delete()
            notPdf.delete()
        }
    }

    @Test
    fun dataSourceReadsViaDocumentFileCachesResultAndDeletesTempFile() = runBlocking {
        val pdf = writeSyntheticPdf(File(context.cacheDir, "pdf-cover-datasource-test.pdf"))
        try {
            val documentFile = DocumentFile.fromFile(pdf)
            val dataSource = PdfCoverDataSource(context, StandardDispatcherProvider())
            val cacheKeyPath = pdf.absolutePath

            val first = dataSource.extractCoverBytes(documentFile, cacheKeyPath)
            assertNotNull(first)
            val second = dataSource.extractCoverBytes(documentFile, cacheKeyPath)
            // Cache hit returns the exact same in-memory instance (no re-render).
            assertSame(first, second)

            val tempDir = File(context.cacheDir, "pdf-cover")
            assertTrue(tempDir.listFiles()?.isEmpty() != false)

            assertTrue(dataSource.hasPdfMagic(documentFile))
            val notPdf = File(context.cacheDir, "magic-check.txt").apply { writeText("nope") }
            try {
                assertFalse(dataSource.hasPdfMagic(DocumentFile.fromFile(notPdf)))
            } finally {
                notPdf.delete()
            }
        } finally {
            pdf.delete()
        }
    }
}
