package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Canvas bitmap rendering for the Book Edge widget (owner-approved Variant A).
 *
 * Draws the whole skeuomorphic book on a fully transparent bitmap: hard-cover
 * boards with cream-sage lip highlights, the layered green→cream page block
 * with fine page rules, the dark-green leather spine with its inset rounded-
 * left cover-art panel (real cover art center-cropped into it, or the
 * leather + gold embossed open-book icon fallback), the gold hinge/leather
 * lip strip, and the V-notch ribbon bookmark between the text and progress
 * columns. Every pixel outside the book silhouette stays transparent so the
 * launcher wallpaper shows around it (no card / background).
 *
 * Title, author, time left and the percentage are native Glance Text overlaid
 * on top. The outside page numbers are drawn into this bitmap so they can
 * carry a crisp dark outline (plus hard drop shadow) over the transparent
 * gutter, keeping them legible on both light and dark wallpaper.
 *
 * Bitmaps are capped to binder-safe dimensions (max 480 px per side and max
 * 110,000 pixels, i.e. <= ~430 KB ARGB_8888) and regenerated on
 * LocalSize/progress/cover changes. Flat material gradients tolerate the
 * downscale; all text stays native.
 */
internal data class BookEdgeBitmapSize(
    val widthPx: Int,
    val heightPx: Int,
    val scale: Float,
)

internal const val BOOK_EDGE_MAX_BITMAP_DIMENSION_PX = 480
internal const val BOOK_EDGE_MAX_BITMAP_PIXELS = 110_000

internal fun bookEdgeBitmapSize(widthDp: Float, heightDp: Float, density: Float): BookEdgeBitmapSize {
    val rawWidth = widthDp.coerceAtLeast(1f) * density.coerceAtLeast(0.1f)
    val rawHeight = heightDp.coerceAtLeast(1f) * density.coerceAtLeast(0.1f)
    val dimensionScale = BOOK_EDGE_MAX_BITMAP_DIMENSION_PX / maxOf(rawWidth, rawHeight)
    val pixelScale = sqrt(
        BOOK_EDGE_MAX_BITMAP_PIXELS.toDouble() / (rawWidth.toDouble() * rawHeight.toDouble()),
    ).toFloat()
    val scale = min(1f, min(dimensionScale, pixelScale))
    val widthPx = floor(rawWidth * scale).toInt().coerceAtLeast(1)
    val heightPx = floor(rawHeight * scale).toInt().coerceAtLeast(1)
    return BookEdgeBitmapSize(widthPx = widthPx, heightPx = heightPx, scale = scale)
}

internal fun renderBookEdgeBackground(
    layout: BookEdgeLayout,
    density: Float,
    cover: Bitmap?,
    pageNumbersText: String? = null,
): Bitmap {
    val widthDp = layout.widthDp.coerceAtLeast(1f)
    val heightDp = layout.heightDp.coerceAtLeast(1f)
    val size = bookEdgeBitmapSize(widthDp, heightDp, density)
    val bitmap = Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.save()
    canvas.scale(size.widthPx / widthDp, size.heightPx / heightDp)

    drawPages(canvas, layout)
    if (layout.showRibbon) {
        drawRibbon(canvas, layout)
    }
    drawTopCoverShadow(canvas, layout)
    drawCoverBoard(canvas, layout, top = true)
    drawCoverBoard(canvas, layout, top = false)
    drawSpine(canvas, layout)
    drawCoverPanel(canvas, layout, cover)
    drawSpineFrame(canvas, layout)
    drawHinge(canvas, layout)
    drawHingeShadow(canvas, layout)
    if (layout.showPercent) {
        drawBubble(canvas, layout)
    }
    if (layout.showCurrentPage && layout.showTotalPage && pageNumbersText != null) {
        drawPageNumbers(canvas, layout, pageNumbersText)
    }

    canvas.restore()
    return bitmap
}

private fun fillPaint(shader: Shader? = null, color: Int = 0): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    if (shader != null) {
        this.shader = shader
    } else {
        this.color = color
    }
}

private fun strokePaint(color: Int, width: Float, shader: Shader? = null): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        if (shader != null) {
            this.shader = shader
        } else {
            this.color = color
        }
    }

private fun linearGradient(
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    colors: IntArray,
    stops: FloatArray? = null,
): Shader = LinearGradient(x0, y0, x1, y1, colors, stops, Shader.TileMode.CLAMP)

/** CSS-style angle gradient across [rect] (`0deg` up, `90deg` right, `180deg` down). */
private fun angleGradient(
    rect: RectF,
    cssAngleDegrees: Float,
    colors: IntArray,
    stops: FloatArray? = null,
): Shader {
    val radians = Math.toRadians(cssAngleDegrees.toDouble())
    val dx = sin(radians).toFloat()
    val dy = -cos(radians).toFloat()
    val cx = rect.centerX()
    val cy = rect.centerY()
    val halfLen = (kotlin.math.abs(rect.width() * dx) + kotlin.math.abs(rect.height() * dy)) / 2f
    return LinearGradient(
        cx - dx * halfLen,
        cy - dy * halfLen,
        cx + dx * halfLen,
        cy + dy * halfLen,
        colors,
        stops,
        Shader.TileMode.CLAMP,
    )
}

private fun drawEllipticalRadial(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    color: Int,
    fadeColor: Int,
    stop: Float,
) {
    if (rx <= 0f || ry <= 0f) return
    canvas.save()
    canvas.translate(cx, cy)
    canvas.scale(rx, ry)
    val shader = RadialGradient(
        0f,
        0f,
        1f,
        intArrayOf(color, fadeColor),
        floatArrayOf(0f, stop),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(0f, 0f, 1f, fillPaint(shader))
    canvas.restore()
}

private fun withAlpha(color: Int, alphaFraction: Float): Int {
    val a = ((color ushr 24) and 0xFF) * alphaFraction.coerceIn(0f, 1f)
    return (color and 0x00FFFFFF) or (a.roundToInt().coerceIn(0, 255) shl 24)
}

private fun drawNoise(
    canvas: Canvas,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    seed: Int,
    count: Int,
    radius: Float,
    color: Int,
    alpha: Int,
) {
    if (right <= left || bottom <= top || count <= 0) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = alpha.coerceIn(0, 255)
    }
    var state = seed
    repeat(count) {
        state = state * 1664525 + 1013904223
        val fx = ((state ushr 8) and 0xFFFF) / 65535f
        state = state * 1664525 + 1013904223
        val fy = ((state ushr 8) and 0xFFFF) / 65535f
        canvas.drawCircle(left + fx * (right - left), top + fy * (bottom - top), radius, paint)
    }
}

// ---------------------------------------------------------------------------
// Pages, rules, top-cover shadow, ribbon
// ---------------------------------------------------------------------------

private fun drawPages(canvas: Canvas, layout: BookEdgeLayout) {
    val l = layout.pagesLeftDp
    val t = layout.pagesTopDp
    val r = layout.pagesRightDp
    val b = layout.pagesBottomDp
    if (r <= l || b <= t) return
    val rect = RectF(l, t, r, b)
    val h = layout.pagesHeightDp
    val w = layout.pagesWidthDp

    canvas.save()
    canvas.clipRect(rect)

    // Owner follow-up: the CSS green→cream split is no longer fixed at 55.3%.
    // The green fill grows down from the top of the pages to progressFraction
    // of the page height, with the cream lower part beneath it and the mock's
    // dark boundary line between the two (green gradient stops scaled over the
    // filled region, cream gradient stops scaled over the remaining region).
    val progress = layout.progressFraction.coerceIn(0f, 1f)
    val fillBottom = t + h * progress
    val lineH = maxOf(0.22f, h * 0.003f)
    if (progress > 0.001f) {
        canvas.drawRect(
            RectF(l, t, r, fillBottom),
            fillPaint(
                linearGradient(
                    l, t, l, fillBottom,
                    intArrayOf(
                        0xFF727D4B.toInt(),
                        0xFF87915E.toInt(),
                        0xFF9AA36F.toInt(),
                    ),
                    floatArrayOf(0f, 0.543f, 1f),
                ),
            ),
        )
        if (progress < 0.999f) {
            canvas.drawRect(
                l, fillBottom, r, min(b, fillBottom + lineH),
                fillPaint(color = 0xFF4E5530.toInt()),
            )
        }
    }
    if (progress < 0.999f) {
        val creamTop = if (progress > 0.001f) {
            min(b, fillBottom + lineH)
        } else {
            t
        }
        if (b > creamTop) {
            canvas.drawRect(
                RectF(l, creamTop, r, b),
                fillPaint(
                    linearGradient(
                        l, creamTop, l, b,
                        intArrayOf(
                            0xFFEFE2C3.toInt(),
                            0xFFE8D7B7.toInt(),
                            0xFFE5D3B2.toInt(),
                            0xFFD9C5A4.toInt(),
                        ),
                        floatArrayOf(0f, 0.138f, 0.50f, 1f),
                    ),
                ),
            )
        }
    }

    // Fine page rules: repeating every 9.2% of pages height (dark 0-0.65%,
    // light 4.6-5.1%) at 62% group opacity, exactly the CSS ::before layer.
    val period = h * 0.092f
    if (period > 0.4f) {
        val darkH = h * 0.0065f
        val lightH = h * 0.005f
        val lightTopOffset = h * 0.046f
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF282C16.toInt()
            alpha = (255 * 0.24f * 0.62f).roundToInt()
        }
        val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF6EED0.toInt()
            alpha = (255 * 0.18f * 0.62f).roundToInt()
        }
        var y = t
        var guard = 0
        while (y < b && guard < 80) {
            if (darkH > 0.02f) {
                canvas.drawRect(l, y, r, min(b, y + darkH), darkPaint)
            }
            val lightTop = y + lightTopOffset
            if (lightTop < b && lightH > 0.02f) {
                canvas.drawRect(l, lightTop, r, min(b, lightTop + lightH), lightPaint)
            }
            y += period
            guard++
        }
    }

    // Paper fiber noise (subtle, deterministic).
    val noiseCount = (w * h * 0.012f).toInt().coerceIn(12, 110)
    val dot = min(0.35f, maxOf(0.16f, h * 0.006f))
    drawNoise(canvas, l, t, r, b, seed = 0x17A3, count = noiseCount, radius = dot, color = 0xFFFFFFFF.toInt(), alpha = 15)
    drawNoise(canvas, l, t, r, b, seed = 0x3F11, count = noiseCount, radius = dot, color = 0xFF000000.toInt(), alpha = 20)

    // Inset shadows: top highlight, left spine shadow, bottom edge shadow.
    val topHi = min(h * 0.03f, 1.4f)
    if (topHi > 0f) {
        canvas.drawRect(
            l, t, r, t + topHi,
            fillPaint(
                linearGradient(
                    l, t, l, t + topHi,
                    intArrayOf(withAlpha(0xFFDCE2C4.toInt(), 0.5f), withAlpha(0xFFDCE2C4.toInt(), 0f)),
                ),
            ),
        )
    }
    val leftShadowW = maxOf(2.5f, w * 0.04f).coerceAtMost(w * 0.25f)
    canvas.drawRect(
        l, t, l + leftShadowW, b,
        fillPaint(
            linearGradient(
                l, t, l + leftShadowW, t,
                intArrayOf(withAlpha(0xFF070B05.toInt(), 0.35f), withAlpha(0xFF070B05.toInt(), 0f)),
            ),
        ),
    )
    val bottomShadowH = maxOf(1.4f, h * 0.045f).coerceAtMost(h * 0.25f)
    canvas.drawRect(
        l, b - bottomShadowH, r, b,
        fillPaint(
            linearGradient(
                l, b - bottomShadowH, l, b,
                intArrayOf(withAlpha(0xFF3A301C.toInt(), 0f), withAlpha(0xFF3A301C.toInt(), 0.45f)),
            ),
        ),
    )

    canvas.restore()
}

private fun drawRibbon(canvas: Canvas, layout: BookEdgeLayout) {
    val x = layout.ribbonLeftDp
    val y = layout.ribbonTopDp
    val w = layout.ribbonWidthDp
    val h = layout.ribbonHeightDp
    if (w <= 0f || h <= 0f) return
    val notchY = y + h * 0.72f

    canvas.save()
    canvas.clipRect(
        layout.pagesLeftDp,
        layout.pagesTopDp,
        layout.pagesRightDp,
        layout.pagesBottomDp,
    )
    val path = Path().apply {
        moveTo(x, y)
        lineTo(x + w, y)
        lineTo(x + w, y + h)
        lineTo(x + w / 2f, notchY)
        lineTo(x, y + h)
        close()
    }
    val rect = RectF(x, y, x + w, y + h)

    // CSS filter: drop-shadow(2px 3px 2px rgba(10,10,4,.5)) — scaled to ribbon width.
    val shadowDx = w * 0.035f
    val shadowDy = w * 0.053f
    val shadowBlur = maxOf(0.5f, w * 0.075f)
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(0xFF0A0A04.toInt(), 0.5f)
        maskFilter = BlurMaskFilter(shadowBlur, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.save()
    canvas.translate(shadowDx, shadowDy)
    canvas.drawPath(path, shadowPaint)
    canvas.restore()

    // linear-gradient(105deg, #374D38 0%, #243828 16%, #1B2A1B 46%, #152216 78%, #0B130C 100%)
    val ribbonShader = angleGradient(
        rect,
        105f,
        intArrayOf(
            0xFF374D38.toInt(),
            0xFF243828.toInt(),
            0xFF1B2A1B.toInt(),
            0xFF152216.toInt(),
            0xFF0B130C.toInt(),
        ),
        floatArrayOf(0f, 0.16f, 0.46f, 0.78f, 1f),
    )
    canvas.drawPath(path, fillPaint(ribbonShader))

    // ::before texture (dots + diagonal hatch at 80% opacity) clipped to ribbon.
    canvas.save()
    canvas.clipPath(path)
    drawNoise(canvas, x, y, x + w, y + h, seed = 0x5B21, count = 16, radius = 0.18f, color = 0xFFB4C3A5.toInt(), alpha = 28)
    val hatchPaint = strokePaint(withAlpha(0xFFFFFFFF.toInt(), 0.04f * 0.8f), maxOf(0.25f, w * 0.025f))
    var hatchX = x - h
    while (hatchX < x + w + h) {
        canvas.drawLine(hatchX, y + h, hatchX + h, y, hatchPaint)
        hatchX += maxOf(1.6f, w * 0.28f)
    }
    // ::after top sheen: rounded highlight bar at top 1.5%, height 9%.
    val sheenRect = RectF(x + w * 0.05f, y + h * 0.015f, x + w * 0.95f, y + h * 0.105f)
    canvas.drawOval(
        sheenRect,
        fillPaint(
            linearGradient(
                sheenRect.left, sheenRect.top, sheenRect.left, sheenRect.bottom,
                intArrayOf(withAlpha(0xFF96A58C.toInt(), 0.5f), withAlpha(0xFF96A58C.toInt(), 0f)),
            ),
        ),
    )
    canvas.restore()
    canvas.restore()
}

private fun drawTopCoverShadow(canvas: Canvas, layout: BookEdgeLayout) {
    val l = layout.pagesLeftDp
    val t = layout.pagesTopDp
    val r = layout.pagesRightDp
    val b = layout.pagesBottomDp
    val boardH = layout.boardHeightDp
    if (boardH <= 0f || r <= l || b <= t) return
    // box-shadow: 0 calc(board-h * .48) calc(board-h * .32) rgba(7,11,4,.5)
    val shadowH = min(b - t, boardH * 1.35f)
    if (shadowH <= 0f) return
    canvas.save()
    canvas.clipRect(l, t, r, b)
    canvas.drawRect(
        l, t, r, t + shadowH,
        fillPaint(
            linearGradient(
                l, t, l, t + shadowH,
                intArrayOf(withAlpha(0xFF070B04.toInt(), 0.5f), withAlpha(0xFF070B04.toInt(), 0f)),
            ),
        ),
    )
    canvas.restore()
}

// ---------------------------------------------------------------------------
// Hard-cover boards
// ---------------------------------------------------------------------------

private fun coverBoardPath(left: Float, top: Float, width: Float, height: Float): Path {
    val r = min(height / 2f, width / 2f).coerceAtLeast(0f)
    val radii = floatArrayOf(
        0f, 0f, // top-left (square, tucked under the hinge)
        r, r, // top-right (rounded right end)
        r, r, // bottom-right
        0f, 0f, // bottom-left
    )
    return Path().apply {
        addRoundRect(RectF(left, top, left + width, top + height), radii, Path.Direction.CW)
    }
}

private fun drawCoverBoard(canvas: Canvas, layout: BookEdgeLayout, top: Boolean) {
    val left = layout.topCoverLeftDp
    val width = layout.topCoverWidthDp
    val height = layout.boardHeightDp
    val y = if (top) layout.bookTopDp else layout.bottomCoverTopDp
    if (width <= 0f || height <= 0f) return
    val path = coverBoardPath(left, y, width, height)
    val rect = RectF(left, y, left + width, y + height)

    // linear-gradient(to bottom, #2B2F1E 0 4%, #8E9673 4% 9%, #D9DEC0 9% 20%,
    // #D4D9B7 20% 27%, #A6AD83 27% 38%, #B5BC92 38% 45%, #A2AA81 45% 52%,
    // #818960 52% 68%, #7C8557 68% 79%, #7B8255 79% 86%, #5A5F3D 86% 93%,
    // #3D4227 93% 100%)
    val colors = intArrayOf(
        0xFF2B2F1E.toInt(), 0xFF2B2F1E.toInt(),
        0xFF8E9673.toInt(), 0xFF8E9673.toInt(),
        0xFFD9DEC0.toInt(), 0xFFD9DEC0.toInt(),
        0xFFD4D9B7.toInt(), 0xFFD4D9B7.toInt(),
        0xFFA6AD83.toInt(), 0xFFA6AD83.toInt(),
        0xFFB5BC92.toInt(), 0xFFB5BC92.toInt(),
        0xFFA2AA81.toInt(), 0xFFA2AA81.toInt(),
        0xFF818960.toInt(), 0xFF818960.toInt(),
        0xFF7C8557.toInt(), 0xFF7C8557.toInt(),
        0xFF7B8255.toInt(), 0xFF7B8255.toInt(),
        0xFF5A5F3D.toInt(), 0xFF5A5F3D.toInt(),
        0xFF3D4227.toInt(), 0xFF3D4227.toInt(),
    )
    val stops = floatArrayOf(
        0f, 0.04f, 0.0401f, 0.09f, 0.0901f, 0.20f, 0.2001f, 0.27f, 0.2701f, 0.38f,
        0.3801f, 0.45f, 0.4501f, 0.52f, 0.5201f, 0.68f, 0.6801f, 0.79f, 0.7901f, 0.86f,
        0.8601f, 0.93f, 0.9301f, 1f,
    )
    canvas.drawPath(path, fillPaint(linearGradient(left, y, left, y + height, colors, stops)))

    canvas.save()
    canvas.clipPath(path)

    // Grain: 45deg hatch (opacity .6) + sparse dot noise.
    if (height >= 2.4f) {
        val hatchPaint = strokePaint(withAlpha(0xFFFFFFFF.toInt(), 0.045f * 0.6f), maxOf(0.25f, height * 0.035f))
        val spacing = maxOf(1.8f, height * 0.55f)
        var hx = left - height
        while (hx < left + width) {
            canvas.drawLine(hx, y + height, hx + height, y, hatchPaint)
            hx += spacing
        }
    }
    val noiseCount = (width * height * 0.02f).toInt().coerceIn(8, 90)
    drawNoise(canvas, left, y, left + width, y + height, seed = if (top) 0x2C19 else 0x71E3, count = noiseCount, radius = 0.22f, color = 0xFF000000.toInt(), alpha = 24)

    // Inset highlight top edge (rgba(250,250,235,.36) 1px) and dark underside
    // (rgba(0,0,0,.45) 2px blur).
    val topLine = min(1.2f, height * 0.14f)
    canvas.drawRect(
        left, y, left + width, y + topLine,
        fillPaint(
            linearGradient(
                left, y, left, y + topLine,
                intArrayOf(withAlpha(0xFFFAFAEB.toInt(), 0.36f), withAlpha(0xFFFAFAEB.toInt(), 0f)),
            ),
        ),
    )
    val underside = min(height * 0.32f, 4.5f)
    canvas.drawRect(
        left, y + height - underside, left + width, y + height,
        fillPaint(
            linearGradient(
                left, y + height - underside, left, y + height,
                intArrayOf(withAlpha(0xFF000000.toInt(), 0f), withAlpha(0xFF000000.toInt(), 0.45f)),
            ),
        ),
    )
    canvas.restore()

    // box-shadow: 0 0 0 1px rgba(4,6,1,.92) outer outline.
    canvas.drawPath(path, strokePaint(withAlpha(0xFF040601.toInt(), 0.92f), maxOf(0.6f, min(1f, height * 0.12f))))
}

// ---------------------------------------------------------------------------
// Leather spine + inset cover-art panel + gold hinge
// ---------------------------------------------------------------------------

private fun spinePath(left: Float, top: Float, width: Float, height: Float): Path {
    // border-radius: 42% 0 0 42% / 38% 0 0 38%
    val rx = width * 0.42f
    val ry = height * 0.38f
    val radii = floatArrayOf(
        rx, ry, // top-left
        0f, 0f, // top-right
        0f, 0f, // bottom-right
        rx, ry, // bottom-left
    )
    return Path().apply {
        addRoundRect(RectF(left, top, left + width, top + height), radii, Path.Direction.CW)
    }
}

private fun drawSpine(canvas: Canvas, layout: BookEdgeLayout) {
    val left = layout.bookLeftDp
    val top = layout.bookTopDp
    val width = layout.spineWidthDp
    val height = layout.bookHeightDp
    if (width <= 0f || height <= 0f) return
    val rect = RectF(left, top, left + width, top + height)
    val path = spinePath(left, top, width, height)

    canvas.save()
    canvas.clipPath(path)

    // linear-gradient(160deg, #2b3b26, #1b2818 55%, #101a0f)
    canvas.drawRect(
        rect,
        fillPaint(
            angleGradient(
                rect,
                160f,
                intArrayOf(0xFF2B3B26.toInt(), 0xFF1B2818.toInt(), 0xFF101A0F.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
            ),
        ),
    )

    // radial-gradient(120% 100% at 22% 12%, rgba(108,128,90,.55), transparent 52%)
    drawEllipticalRadial(
        canvas,
        left + width * 0.22f,
        top + height * 0.12f,
        width * 1.20f,
        height * 1.00f,
        color = withAlpha(0xFF6C805A.toInt(), 0.55f),
        fadeColor = withAlpha(0xFF6C805A.toInt(), 0f),
        stop = 0.52f,
    )
    // radial-gradient(90% 90% at 78% 90%, rgba(4,9,4,.72), transparent 60%)
    drawEllipticalRadial(
        canvas,
        left + width * 0.78f,
        top + height * 0.90f,
        width * 0.90f,
        height * 0.90f,
        color = withAlpha(0xFF040904.toInt(), 0.72f),
        fadeColor = withAlpha(0xFF040904.toInt(), 0f),
        stop = 0.60f,
    )

    // Leather pebble grain.
    val noiseCount = (width * height * 0.02f).toInt().coerceIn(10, 70)
    drawNoise(canvas, left, top, left + width, top + height, seed = 0x4D02, count = noiseCount, radius = 0.22f, color = 0xFFE6F0D7.toInt(), alpha = 18)
    drawNoise(canvas, left, top, left + width, top + height, seed = 0x1B77, count = noiseCount, radius = 0.24f, color = 0xFF000000.toInt(), alpha = 56)

    // Inset shadows: top highlight, left sheen, right/bottom deep shadows.
    val topHi = maxOf(1f, height * 0.012f).coerceAtMost(3f)
    canvas.drawRect(
        left, top, left + width, top + topHi,
        fillPaint(
            linearGradient(
                left, top, left, top + topHi,
                intArrayOf(withAlpha(0xFFD2DCC3.toInt(), 0.30f), withAlpha(0xFFD2DCC3.toInt(), 0f)),
            ),
        ),
    )
    val leftHi = maxOf(0.8f, width * 0.035f)
    canvas.drawRect(
        left, top, left + leftHi, top + height,
        fillPaint(
            linearGradient(
                left, top, left + leftHi, top,
                intArrayOf(withAlpha(0xFF8CA082.toInt(), 0.22f), withAlpha(0xFF8CA082.toInt(), 0f)),
            ),
        ),
    )
    val rightSh = maxOf(2f, width * 0.16f)
    canvas.drawRect(
        left + width - rightSh, top, left + width, top + height,
        fillPaint(
            linearGradient(
                left + width - rightSh, top, left + width, top,
                intArrayOf(withAlpha(0xFF000000.toInt(), 0f), withAlpha(0xFF000000.toInt(), 0.50f)),
            ),
        ),
    )
    val bottomSh = maxOf(2f, height * 0.09f)
    canvas.drawRect(
        left, top + height - bottomSh, left + width, top + height,
        fillPaint(
            linearGradient(
                left, top + height - bottomSh, left, top + height,
                intArrayOf(withAlpha(0xFF000000.toInt(), 0f), withAlpha(0xFF000000.toInt(), 0.55f)),
            ),
        ),
    )

    canvas.restore()
}

private fun coverPanelPath(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
): Path {
    // border-radius: 38% 5% 5% 38% / 36% 5% 5% 36%
    val lx = width * 0.38f
    val ly = height * 0.36f
    val rx = width * 0.05f
    val ry = height * 0.05f
    val radii = floatArrayOf(
        lx, ly, // top-left
        rx, ry, // top-right
        rx, ry, // bottom-right
        lx, ly, // bottom-left
    )
    return Path().apply {
        addRoundRect(RectF(left, top, left + width, top + height), radii, Path.Direction.CW)
    }
}

private fun drawCoverPanel(canvas: Canvas, layout: BookEdgeLayout, cover: Bitmap?) {
    val left = layout.coverPanelLeftDp
    val top = layout.coverPanelTopDp
    val width = layout.coverPanelWidthDp
    val height = layout.coverPanelHeightDp
    if (width <= 0f || height <= 0f) return
    val rect = RectF(left, top, left + width, top + height)
    val path = coverPanelPath(left, top, width, height)

    // Drop shadow behind the panel (clipped to the spine silhouette so it
    // cannot leak onto the transparent background).
    val spine = spinePath(
        layout.bookLeftDp,
        layout.bookTopDp,
        layout.spineWidthDp,
        layout.bookHeightDp,
    )
    canvas.save()
    canvas.clipPath(spine)
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(0xFF000000.toInt(), 0.65f)
        maskFilter = BlurMaskFilter(maxOf(0.6f, width * 0.09f), BlurMaskFilter.Blur.NORMAL)
    }
    canvas.save()
    canvas.translate(0f, height * 0.04f)
    canvas.drawPath(path, shadowPaint)
    canvas.restore()
    canvas.restore()

    canvas.save()
    canvas.clipPath(path)

    if (cover != null && cover.width > 0 && cover.height > 0) {
        drawCenterCroppedBitmap(canvas, cover, rect)
        // Cover art inner shadow (rgba(0,0,0,.5) inset 0 0 12px).
        val inner = maxOf(2f, min(width, height) * 0.12f)
        canvas.drawRect(
            left, top, left + width, top + inner,
            fillPaint(
                linearGradient(
                    left, top, left, top + inner,
                    intArrayOf(withAlpha(0xFF000000.toInt(), 0.45f), withAlpha(0xFF000000.toInt(), 0f)),
                ),
            ),
        )
        canvas.drawRect(
            left, top + height - inner, left + width, top + height,
            fillPaint(
                linearGradient(
                    left, top + height - inner, left, top + height,
                    intArrayOf(withAlpha(0xFF000000.toInt(), 0f), withAlpha(0xFF000000.toInt(), 0.45f)),
                ),
            ),
        )
    } else {
        // No cover art (e.g. PDF before covers): leather spine with a gold
        // embossed open-book icon in the inset panel.
        canvas.drawRect(
            rect,
            fillPaint(
                angleGradient(
                    rect,
                    145f,
                    intArrayOf(0xFF243820.toInt(), 0xFF182714.toInt(), 0xFF0D160C.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                ),
            ),
        )
        drawEllipticalRadial(
            canvas,
            left + width * 0.5f,
            top + height * 0.48f,
            width * 0.75f,
            height * 0.60f,
            color = withAlpha(0xFF000000.toInt(), 0.35f),
            fadeColor = withAlpha(0xFF000000.toInt(), 0f),
            stop = 0.75f,
        )
        drawOpenBookIcon(canvas, rect)
    }

    // ::after overlays on the cover panel: warm glow + diagonal light sheen.
    drawEllipticalRadial(
        canvas,
        left + width * 0.58f,
        top + height * 0.58f,
        width * 0.90f,
        height * 0.80f,
        color = withAlpha(0xFFF0D39A.toInt(), 0.16f),
        fadeColor = withAlpha(0xFFF0D39A.toInt(), 0f),
        stop = 0.60f,
    )
    canvas.drawRect(
        rect,
        fillPaint(
            angleGradient(
                rect,
                155f,
                intArrayOf(withAlpha(0xFFFFF8DC.toInt(), 0.07f), withAlpha(0xFFFFF8DC.toInt(), 0f)),
                floatArrayOf(0f, 0.36f),
            ),
        ),
    )
    // Inset rim shadow.
    val rim = maxOf(1.2f, min(width, height) * 0.06f)
    canvas.drawRect(
        left, top, left + width, top + rim,
        fillPaint(
            linearGradient(
                left, top, left, top + rim,
                intArrayOf(withAlpha(0xFF050C07.toInt(), 0.5f), withAlpha(0xFF050C07.toInt(), 0f)),
            ),
        ),
    )
    canvas.drawRect(
        left, top + height - rim, left + width, top + height,
        fillPaint(
            linearGradient(
                left, top + height - rim, left, top + height,
                intArrayOf(withAlpha(0xFF050C07.toInt(), 0f), withAlpha(0xFF050C07.toInt(), 0.5f)),
            ),
        ),
    )
    canvas.restore()

    // CSS box-shadow rings: 1px dark at the panel edge + 2px gold outside it.
    canvas.drawPath(path, strokePaint(withAlpha(0xFFD8BE87.toInt(), 0.32f), maxOf(1.2f, min(width, height) * 0.045f)))
    canvas.drawPath(path, strokePaint(withAlpha(0xFF070E08.toInt(), 0.96f), maxOf(0.8f, min(width, height) * 0.025f)))
}

private fun drawCenterCroppedBitmap(canvas: Canvas, bitmap: Bitmap, dst: RectF) {
    val bw = bitmap.width
    val bh = bitmap.height
    if (bw <= 0 || bh <= 0 || dst.width() <= 0f || dst.height() <= 0f) return
    val srcAspect = bw.toFloat() / bh.toFloat()
    val dstAspect = dst.width() / dst.height()
    val src: Rect = if (srcAspect > dstAspect) {
        val cropW = (bh * dstAspect).roundToInt().coerceIn(1, bw)
        val left = (bw - cropW) / 2
        Rect(left, 0, left + cropW, bh)
    } else {
        val cropH = (bw / dstAspect).roundToInt().coerceIn(1, bh)
        val top = (bh - cropH) / 2
        Rect(0, top, bw, top + cropH)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(bitmap, src, dst, paint)
}

private fun drawOpenBookIcon(canvas: Canvas, panel: RectF) {
    val s = min(panel.width() * 0.66f, panel.height() * 0.46f)
    if (s <= 1f) return
    val cx = panel.centerX()
    val cy = panel.centerY()
    val half = s / 2f

    fun pagePath(mirror: Boolean): Path {
        val dir = if (mirror) 1f else -1f
        return Path().apply {
            moveTo(cx, cy - 0.30f * s)
            cubicTo(
                cx + dir * 0.16f * s, cy - 0.40f * s,
                cx + dir * 0.36f * s, cy - 0.42f * s,
                cx + dir * 0.50f * s, cy - 0.36f * s,
            )
            lineTo(cx + dir * 0.50f * s, cy + 0.30f * s)
            cubicTo(
                cx + dir * 0.34f * s, cy + 0.25f * s,
                cx + dir * 0.16f * s, cy + 0.28f * s,
                cx, cy + 0.38f * s,
            )
            close()
        }
    }

    val goldShader = LinearGradient(
        cx - half, cy - half, cx + half, cy + half,
        intArrayOf(
            0xFFF7E9C0.toInt(),
            0xFFE2C17F.toInt(),
            0xFFD0A75E.toInt(),
            0xFF9C7740.toInt(),
        ),
        floatArrayOf(0f, 0.42f, 0.75f, 1f),
        Shader.TileMode.CLAMP,
    )

    // Emboss shadow first, then gold leaves.
    val embossShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(0xFF040804.toInt(), 0.7f)
        style = Paint.Style.FILL
    }
    canvas.save()
    canvas.translate(0.05f * s, 0.07f * s)
    canvas.drawPath(pagePath(false), embossShadow)
    canvas.drawPath(pagePath(true), embossShadow)
    canvas.restore()

    val gold = fillPaint(goldShader)
    canvas.drawPath(pagePath(false), gold)
    canvas.drawPath(pagePath(true), gold)

    // Page lines + center crease.
    val crease = strokePaint(withAlpha(0xFF8A6936.toInt(), 0.7f), maxOf(0.35f, s * 0.035f))
    canvas.drawLine(cx, cy - 0.29f * s, cx, cy + 0.37f * s, crease)
    val linePaint = strokePaint(withAlpha(0xFF8A6936.toInt(), 0.5f), maxOf(0.28f, s * 0.025f))
    for (dir in listOf(-1f, 1f)) {
        canvas.drawLine(cx + dir * 0.14f * s, cy - 0.20f * s, cx + dir * 0.42f * s, cy - 0.23f * s, linePaint)
        canvas.drawLine(cx + dir * 0.14f * s, cy - 0.04f * s, cx + dir * 0.42f * s, cy - 0.07f * s, linePaint)
        canvas.drawLine(cx + dir * 0.14f * s, cy + 0.12f * s, cx + dir * 0.36f * s, cy + 0.09f * s, linePaint)
    }
    // Emboss highlight on the upper leaf edges.
    val highlight = strokePaint(withAlpha(0xFFF7E8C2.toInt(), 0.55f), maxOf(0.3f, s * 0.022f))
    canvas.drawLine(cx - 0.49f * s, cy - 0.35f * s, cx - 0.05f * s, cy - 0.29f * s, highlight)
    canvas.drawLine(cx + 0.49f * s, cy - 0.35f * s, cx + 0.05f * s, cy - 0.29f * s, highlight)
}

private fun drawSpineFrame(canvas: Canvas, layout: BookEdgeLayout) {
    val left = layout.bookLeftDp
    val top = layout.bookTopDp
    val width = layout.spineWidthDp
    val height = layout.bookHeightDp
    if (width <= 0f || height <= 0f) return
    val path = spinePath(left, top, width, height)
    // ::before { inset 0 0 0 1px rgba(2,5,2,.85) }, plus inner top light.
    canvas.drawPath(path, strokePaint(withAlpha(0xFF020502.toInt(), 0.85f), maxOf(0.7f, min(1f, width * 0.05f))))
}

private fun drawHinge(canvas: Canvas, layout: BookEdgeLayout) {
    val left = layout.hingeLeftDp
    val top = layout.bookTopDp
    val width = layout.hingeWidthDp
    val height = layout.bookHeightDp
    if (width <= 0f || height <= 0f) return
    val rect = RectF(left, top, left + width, top + height)

    // linear-gradient(to right, #090C02 0 6%, #3E3318 8% 14%, #F0DA9E 18% 27%,
    // #D8B774 28% 38%, #9E7E42 40% 48%, #0A0F06 52% 56%, #202C19 56% 78%,
    // #3A482E 78% 90%, #0A0F06 92% 100%)
    val colors = intArrayOf(
        0xFF090C02.toInt(), 0xFF090C02.toInt(),
        0xFF3E3318.toInt(), 0xFF3E3318.toInt(),
        0xFFF0DA9E.toInt(), 0xFFF0DA9E.toInt(),
        0xFFD8B774.toInt(), 0xFFD8B774.toInt(),
        0xFF9E7E42.toInt(), 0xFF9E7E42.toInt(),
        0xFF0A0F06.toInt(), 0xFF0A0F06.toInt(),
        0xFF202C19.toInt(), 0xFF202C19.toInt(),
        0xFF3A482E.toInt(), 0xFF3A482E.toInt(),
        0xFF0A0F06.toInt(), 0xFF0A0F06.toInt(),
    )
    val stops = floatArrayOf(
        0f, 0.06f,
        0.0801f, 0.14f,
        0.1801f, 0.27f,
        0.2801f, 0.38f,
        0.4001f, 0.48f,
        0.5201f, 0.56f,
        0.5601f, 0.78f,
        0.7801f, 0.90f,
        0.9201f, 1f,
    )
    canvas.drawRect(rect, fillPaint(linearGradient(left, top, left + width, top, colors, stops)))

    canvas.save()
    canvas.clipRect(rect)

    // ::before highlight line at 23% horizontal.
    canvas.drawRect(
        rect,
        fillPaint(
            linearGradient(
                left, top, left + width, top,
                intArrayOf(
                    withAlpha(0xFFFFF4CC.toInt(), 0f),
                    withAlpha(0xFFFFF4CC.toInt(), 0.28f),
                    withAlpha(0xFFFFF4CC.toInt(), 0f),
                ),
                floatArrayOf(0.18f, 0.23f, 0.31f),
            ),
        ),
    )
    // inset 0 10px 8px rgba(255,248,215,.14) top and inset 0 -10px 9px dark bottom.
    val topSh = maxOf(1.5f, height * 0.10f).coerceAtMost(8f)
    canvas.drawRect(
        left, top, left + width, top + topSh,
        fillPaint(
            linearGradient(
                left, top, left, top + topSh,
                intArrayOf(withAlpha(0xFFFFF8D7.toInt(), 0.14f), withAlpha(0xFFFFF8D7.toInt(), 0f)),
            ),
        ),
    )
    val bottomSh = maxOf(1.5f, height * 0.10f).coerceAtMost(8f)
    canvas.drawRect(
        left, top + height - bottomSh, left + width, top + height,
        fillPaint(
            linearGradient(
                left, top + height - bottomSh, left, top + height,
                intArrayOf(withAlpha(0xFF000000.toInt(), 0f), withAlpha(0xFF000000.toInt(), 0.5f)),
            ),
        ),
    )
    canvas.restore()
}

private fun drawHingeShadow(canvas: Canvas, layout: BookEdgeLayout) {
    val hingeRight = layout.hingeLeftDp + layout.hingeWidthDp
    val top = layout.bookTopDp
    val height = layout.bookHeightDp
    val width = maxOf(1.2f, layout.pagesWidthDp * 0.02f).coerceAtMost(4f)
    if (hingeRight >= layout.pagesRightDp || height <= 0f) return
    canvas.drawRect(
        hingeRight, top, min(layout.pagesRightDp, hingeRight + width), top + height,
        fillPaint(
            linearGradient(
                hingeRight, top, hingeRight + width, top,
                intArrayOf(withAlpha(0xFF000000.toInt(), 0.35f), withAlpha(0xFF000000.toInt(), 0f)),
            ),
        ),
    )
}

/**
 * Outside-right percentage speech bubble: white capsule pill with a black
 * border and a left-pointing caret whose apex touches the pages fore-edge at
 * [BookEdgeLayout.bubbleCenterDp] (the green/cream fill boundary).
 */
private fun drawBubble(canvas: Canvas, layout: BookEdgeLayout) {
    val left = layout.bubbleBodyLeftDp
    val top = layout.bubbleBodyTopDp
    val width = layout.bubbleBodyWidthDp
    val height = layout.bubbleBodyHeightDp
    if (width <= 0f || height <= 0f) return
    val radius = min(width, height) / 2f
    val body = Path().apply {
        addRoundRect(
            RectF(left, top, left + width, top + height),
            radius,
            radius,
            Path.Direction.CW,
        )
    }
    val cy = layout.bubbleCenterDp
    val caretHalf = layout.bubbleCaretHalfHeightDp
    val caretBase = layout.bubbleCaretBaseXDp
    val caret = Path().apply {
        moveTo(layout.bubbleApexXDp, cy)
        lineTo(caretBase, cy - caretHalf)
        lineTo(caretBase, cy + caretHalf)
        close()
    }
    val path = Path().apply {
        op(body, caret, Path.Op.UNION)
    }

    // box-shadow: 0 1px 2px rgba(0,0,0,.28)
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(0xFF000000.toInt(), 0.28f)
        maskFilter = BlurMaskFilter(maxOf(0.5f, layout.bubbleBorderWidthDp * 1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    canvas.save()
    canvas.translate(0f, maxOf(0.6f, layout.bubbleBorderWidthDp))
    canvas.drawPath(path, shadowPaint)
    canvas.restore()

    canvas.drawPath(path, fillPaint(color = 0xFFFFFFFF.toInt()))
    canvas.drawPath(
        path,
        strokePaint(0xFF111111.toInt(), layout.bubbleBorderWidthDp).apply {
            strokeJoin = Paint.Join.ROUND
        },
    )
}

/**
 * Combined "current / total" page numbers stacked under the outside bubble.
 * White serif glyphs with a crisp solid near-black outline and a subtle hard
 * drop shadow, so the numbers stay legible on both light and dark wallpaper
 * behind the transparent gutter.
 */
private fun drawPageNumbers(canvas: Canvas, layout: BookEdgeLayout, text: String) {
    val width = layout.pageNumbersWidthDp
    val height = layout.pageNumbersHeightDp
    if (text.isEmpty() || width <= 0f || height <= 0f) return
    val textSize = (layout.pageNumberLineHeightDp / BOOK_EDGE_DETAIL_LINE_HEIGHT_FACTOR).coerceAtLeast(1f)
    val cx = layout.pageNumbersLeftDp + width / 2f
    val cy = layout.pageNumbersTopDp + height / 2f

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        this.textSize = textSize
        letterSpacing = 0.04f
        textAlign = Paint.Align.CENTER
        color = 0xFFFFFFFF.toInt()
    }
    val metrics = textPaint.fontMetrics
    val baseline = cy - (metrics.ascent + metrics.descent) / 2f

    // Hard drop shadow behind the outline (no blur, small downward offset).
    val shadowPaint = Paint(textPaint).apply {
        color = withAlpha(0xFF000000.toInt(), 0.5f)
    }
    canvas.drawText(text, cx, baseline + maxOf(0.4f, textSize * 0.09f), shadowPaint)

    // Crisp contour: stroke width ~0.16 em keeps a clean outline without
    // clogging digits like 391.
    val outlinePaint = Paint(textPaint).apply {
        style = Paint.Style.STROKE
        strokeWidth = textSize * 0.16f
        strokeJoin = Paint.Join.ROUND
        color = 0xFF0A0A08.toInt()
    }
    canvas.drawText(text, cx, baseline, outlinePaint)
    canvas.drawText(text, cx, baseline, textPaint)
}
