package io.github.woxakv.koreadercompanion.data.local.cover

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/**
 * Shared post-processing for extracted cover bytes, used by both the EPUB and
 * PDF cover paths so they produce the same downsample/JPEG representation.
 */
internal object CoverImageProcessor {

    const val DEFAULT_MAX_DIMENSION_PX = 480

    /**
     * Real book covers can be a full-page-resolution JPEG/PNG (easily
     * 1000px+ and several hundred KB to a few MB), but this is only ever
     * shown at a small thumbnail size. Beyond wasted memory, an
     * undownsampled bitmap embedded in the widget's RemoteViews can exceed
     * the binder transaction size limit - which fails intermittently rather
     * than obviously, showing up as "the cover disappears on a later
     * (background) refresh" even though it worked the first time.
     */
    fun downsample(rawBytes: ByteArray, maxDimensionPx: Int = DEFAULT_MAX_DIMENSION_PX): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return rawBytes

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= maxDimensionPx || bounds.outHeight / (sampleSize * 2) >= maxDimensionPx) {
            sampleSize *= 2
        }

        val bitmap = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: return rawBytes

        return encodeJpeg(bitmap)
    }

    fun encodeJpeg(bitmap: Bitmap, quality: Int = 85): ByteArray =
        ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            output.toByteArray()
        }
}
