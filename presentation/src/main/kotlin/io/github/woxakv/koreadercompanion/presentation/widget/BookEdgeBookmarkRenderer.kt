package io.github.woxakv.koreadercompanion.presentation.widget

import android.graphics.Bitmap

/**
 * Background bitmap rendering for the NEW separate Book Edge Bookmark widget.
 *
 * Reuses the untouched Book Edge [renderBookEdgeBackground] renderer: the
 * [BookEdgeBookmarkLayout.book] passed here has `showPercent = false` and zero
 * bubble geometry, so no percentage bubble is drawn, and the ribbon is the
 * plain dark-green Book Edge ribbon (no gold trim, side hairlines or rule).
 * The renderer-visible differences are the wider ribbon geometry and the
 * 70%-progress upward flip computed by [bookEdgeBookmarkLayout] (the shared
 * renderer branches only when `ribbonFlipped` is set, so Book Edge stays
 * unchanged). The gold page number is native Glance text overlaid in
 * [BookEdgeBookmarkWidgetContent], not baked into this bitmap.
 */
internal fun renderBookEdgeBookmarkBackground(
    layout: BookEdgeBookmarkLayout,
    density: Float,
    cover: Bitmap?,
): Bitmap = renderBookEdgeBackground(layout.book, density, cover)
