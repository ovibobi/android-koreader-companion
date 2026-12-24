package io.github.woxakv.koreadercompanion.data.local.cover

import kotlin.math.roundToInt

/**
 * Pure geometry for sizing a rendered PDF page bitmap: preserve the page's
 * aspect ratio and cap the longest side at [maxDimensionPx], matching the
 * existing cover thumbnail expectations (~480 px max).
 */
object PdfCoverSizing {

    fun targetDimensions(pageWidth: Int, pageHeight: Int, maxDimensionPx: Int): Pair<Int, Int>? {
        if (pageWidth <= 0 || pageHeight <= 0 || maxDimensionPx <= 0) return null
        val longestSide = maxOf(pageWidth, pageHeight)
        val scale = if (longestSide <= maxDimensionPx) {
            1.0
        } else {
            maxDimensionPx.toDouble() / longestSide
        }
        val width = (pageWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (pageHeight * scale).roundToInt().coerceAtLeast(1)
        return width to height
    }
}
