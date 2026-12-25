package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Canvas bitmap rendering for the v9 compact widget: opaque white card
 * silhouette (rounded-left 11 dp, square-right), right edge progress bar
 * track/fill, percentage pill plate, and the uninterrupted 1 dp black outer
 * border drawn last on top of everything. Native Glance Text is overlaid on
 * top for title/author/time/current/total/percentage for crisp, scalable
 * type. Only pixels outside the two rounded-left corner arcs stay
 * transparent so the rounded silhouette renders cleanly; the card fill
 * itself is fully opaque (no wallpaper show-through).
 *
 * Bitmaps are deliberately capped to binder-safe dimensions (max 560 px per
 * side and max 120,000 pixels, i.e. <= ~480 KB ARGB_8888) and regenerated on
 * LocalSize/progress changes; flat shapes tolerate the downscale, while all
 * text stays native.
 */
internal data class CompactV9BitmapSize(
    val widthPx: Int,
    val heightPx: Int,
    val scale: Float,
)

internal const val COMPACT_V9_MAX_BITMAP_DIMENSION_PX = 560
internal const val COMPACT_V9_MAX_BITMAP_PIXELS = 120_000

internal val COMPACT_V9_CARD_COLOR = 0xFFFFFFFF.toInt()
internal val COMPACT_V9_TRACK_COLOR = 0xFFE0E0E0.toInt()
internal val COMPACT_V9_PILL_COLOR = 0xFFFDFDFB.toInt()
internal val COMPACT_V9_BORDER_COLOR = 0xFF000000.toInt()

internal fun compactV9BitmapSize(widthDp: Float, heightDp: Float, density: Float): CompactV9BitmapSize {
    val rawWidth = widthDp.coerceAtLeast(1f) * density.coerceAtLeast(0.1f)
    val rawHeight = heightDp.coerceAtLeast(1f) * density.coerceAtLeast(0.1f)
    val dimensionScale = COMPACT_V9_MAX_BITMAP_DIMENSION_PX / maxOf(rawWidth, rawHeight)
    val pixelScale = sqrt(
        COMPACT_V9_MAX_BITMAP_PIXELS.toDouble() / (rawWidth.toDouble() * rawHeight.toDouble()),
    ).toFloat()
    val scale = min(1f, min(dimensionScale, pixelScale))
    val widthPx = floor(rawWidth * scale).toInt().coerceAtLeast(1)
    val heightPx = floor(rawHeight * scale).toInt().coerceAtLeast(1)
    return CompactV9BitmapSize(widthPx = widthPx, heightPx = heightPx, scale = scale)
}

internal fun renderCompactV9Background(layout: CompactV9Layout, density: Float): Bitmap {
    val widthDp = layout.widthDp.coerceAtLeast(1f)
    val heightDp = layout.heightDp.coerceAtLeast(1f)
    val size = compactV9BitmapSize(widthDp, heightDp, density)
    val bitmap = Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.save()
    canvas.scale(size.widthPx / widthDp, size.heightPx / heightDp)

    drawCard(canvas, widthDp, heightDp)

    val silhouette = silhouettePath(widthDp, heightDp, COMPACT_V9_CORNER_RADIUS_DP)
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COMPACT_V9_TRACK_COLOR
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COMPACT_V9_BORDER_COLOR
        style = Paint.Style.FILL
    }
    canvas.save()
    canvas.clipPath(silhouette)
    canvas.drawRect(layout.barX, 0f, widthDp, heightDp, trackPaint)
    canvas.drawRect(layout.barX, 0f, widthDp, layout.fillBottomDp, fillPaint)
    canvas.restore()

    if (layout.percentText.isNotEmpty() && layout.pillWidthDp > 0f && layout.pillHeightDp > 0f) {
        drawPill(canvas, layout)
    }

    drawOuterBorder(canvas, widthDp, heightDp)

    canvas.restore()
    return bitmap
}

internal fun renderCompactV9EmptyBackground(widthDp: Float, heightDp: Float, density: Float): Bitmap {
    val safeWidth = widthDp.coerceAtLeast(1f)
    val safeHeight = heightDp.coerceAtLeast(1f)
    val size = compactV9BitmapSize(safeWidth, safeHeight, density)
    val bitmap = Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.save()
    canvas.scale(size.widthPx / safeWidth, size.heightPx / safeHeight)
    drawCard(canvas, safeWidth, safeHeight)
    drawOuterBorder(canvas, safeWidth, safeHeight)
    canvas.restore()
    return bitmap
}

private fun drawCard(canvas: Canvas, widthDp: Float, heightDp: Float) {
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COMPACT_V9_CARD_COLOR
        style = Paint.Style.FILL
    }
    canvas.drawPath(silhouettePath(widthDp, heightDp, COMPACT_V9_CORNER_RADIUS_DP), cardPaint)
}

private fun drawPill(canvas: Canvas, layout: CompactV9Layout) {
    val stroke = COMPACT_V9_PILL_STROKE_DP
    val radius = layout.pillHeightDp / 2f
    val rect = RectF(
        layout.pillLeftDp,
        layout.pillTopDp,
        layout.pillLeftDp + layout.pillWidthDp,
        layout.pillTopDp + layout.pillHeightDp,
    )
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COMPACT_V9_PILL_COLOR
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(rect, radius, radius, fillPaint)

    val inset = stroke / 2f
    val strokeRect = RectF(
        rect.left + inset,
        rect.top + inset,
        rect.right - inset,
        rect.bottom - inset,
    )
    if (strokeRect.width() > 0f && strokeRect.height() > 0f) {
        val strokeRadius = (layout.pillHeightDp - stroke).coerceAtLeast(0f) / 2f
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COMPACT_V9_BORDER_COLOR
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawRoundRect(strokeRect, strokeRadius, strokeRadius, strokePaint)
    }
}

private fun drawOuterBorder(canvas: Canvas, widthDp: Float, heightDp: Float) {
    val stroke = COMPACT_V9_BORDER_WIDTH_DP
    val inset = stroke / 2f
    val borderPath = silhouettePath(
        width = (widthDp - stroke).coerceAtLeast(0.1f),
        height = (heightDp - stroke).coerceAtLeast(0.1f),
        radius = (COMPACT_V9_CORNER_RADIUS_DP - inset).coerceAtLeast(0f),
        left = inset,
        top = inset,
    )
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COMPACT_V9_BORDER_COLOR
        style = Paint.Style.STROKE
        strokeWidth = stroke
    }
    canvas.drawPath(borderPath, borderPaint)
}

private fun silhouettePath(
    width: Float,
    height: Float,
    radius: Float,
    left: Float = 0f,
    top: Float = 0f,
): Path {
    val safeRadius = radius.coerceAtMost(min(width, height) / 2f).coerceAtLeast(0f)
    val radii = floatArrayOf(
        safeRadius, safeRadius, // top-left
        0f, 0f, // top-right (square)
        0f, 0f, // bottom-right (square)
        safeRadius, safeRadius, // bottom-left
    )
    return Path().apply {
        addRoundRect(RectF(left, top, left + width, top + height), radii, Path.Direction.CW)
    }
}

/**
 * Draws a 0.75 dp rounded black frame inside an already rounded/cropped cover
 * bitmap, matching the v9 "2 dp radius, 0.75 dp black frame" cover spec while
 * reusing the existing [croppedWithRoundedCorners] bitmap helper.
 */
internal fun Bitmap.withRoundedFrame(radiusPx: Float, strokeWidthPx: Float): Bitmap {
    if (width <= 0 || height <= 0 || strokeWidthPx <= 0f) return this
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    canvas.drawBitmap(this, 0f, 0f, null)
    val inset = strokeWidthPx / 2f
    val pathRadius = (radiusPx - inset).coerceAtLeast(0f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
    }
    canvas.drawRoundRect(
        RectF(inset, inset, width - inset, height - inset),
        pathRadius,
        pathRadius,
        paint,
    )
    return output
}
