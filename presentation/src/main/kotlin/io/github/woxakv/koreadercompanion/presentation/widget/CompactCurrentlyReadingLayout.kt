package io.github.woxakv.koreadercompanion.presentation.widget

/**
 * Layout selection and compact-label formatting for the 1-row "Option C"
 * compact Currently Reading widget.
 *
 * Pure Kotlin (no Glance/Android types) so the sizing thresholds and wording
 * rules can be unit-tested directly. The dimensions mirror the approved
 * mockup analysis (compact-widget-mockups/.cache/compact-widget/
 * dimensions-and-feasibility.md):
 *
 * - height >= 56 dp -> Variant C (three bands, title-first, comfortable mode)
 *   at 3x1/4x1/5x1. Narrow widths (< 210 dp, i.e. 3x1 = 180 dp) use 10 sp
 *   details and the compact time wording "2h 38m left" so author + time fit;
 *   4x1/5x1 keep 11 sp and the existing "2h 38m remaining".
 * - height < 56 dp and width >= 230 dp -> Variant B tight (field-columns
 *   strip) which is the mockup's reliable 40 dp fit at 4x1/5x1: all 7 fields
 *   with compact labels and 10-11 sp.
 * - height < 56 dp and width < 230 dp (3x1 at 40 dp, where the mockup notes
 *   all 7 fields cannot fit legibly) -> minimal fallback: cover, title,
 *   progress bar and percent ("54% Read"), mirroring Variant A tight's 4/7
 *   subset; author, time remaining and page/chapter position are omitted.
 */
internal enum class CompactWidgetLayoutMode {
    /** Variant C: cover + three bands (title / author+time / bar+percent+position). */
    THREE_BAND,

    /** Variant B tight: cover + [title/author] [bar/percent] [time/position]. */
    FIELD_COLUMNS,

    /** 3x1 at 40 dp fallback: cover + title + bar + percent only. */
    MINIMAL,
}

internal data class CompactWidgetLayoutSpec(
    val mode: CompactWidgetLayoutMode,
    val horizontalPaddingDp: Float,
    val verticalPaddingDp: Float,
    val coverWidthDp: Float,
    val coverHeightDp: Float,
    val coverCornerRadiusDp: Float,
    val coverGapDp: Float,
    val titleFontSizeSp: Float,
    val detailFontSizeSp: Float,
    val percentFontSizeSp: Float,
    val percentBold: Boolean,
    val barHeightDp: Float,
    val emptyStateFontSizeSp: Float,
    /** True for narrow (3x1) three-band and for the minimal fallback. */
    val narrow: Boolean,
)

internal const val COMPACT_THREE_BAND_MIN_HEIGHT_DP = 56f
internal const val COMPACT_FIELD_COLUMNS_MIN_WIDTH_DP = 230f
internal const val COMPACT_THREE_BAND_NARROW_WIDTH_DP = 210f

internal fun compactWidgetLayoutSpec(widthDp: Float, heightDp: Float): CompactWidgetLayoutSpec {
    if (heightDp >= COMPACT_THREE_BAND_MIN_HEIGHT_DP) {
        val narrow = widthDp < COMPACT_THREE_BAND_NARROW_WIDTH_DP
        return CompactWidgetLayoutSpec(
            mode = CompactWidgetLayoutMode.THREE_BAND,
            horizontalPaddingDp = 6f,
            verticalPaddingDp = 3f,
            coverWidthDp = 36f,
            coverHeightDp = 54f,
            coverCornerRadiusDp = 4f,
            coverGapDp = 8f,
            titleFontSizeSp = 14f,
            detailFontSizeSp = if (narrow) 10f else 11f,
            percentFontSizeSp = 11f,
            percentBold = true,
            barHeightDp = 4f,
            emptyStateFontSizeSp = 12f,
            narrow = narrow,
        )
    }
    if (widthDp >= COMPACT_FIELD_COLUMNS_MIN_WIDTH_DP) {
        return CompactWidgetLayoutSpec(
            mode = CompactWidgetLayoutMode.FIELD_COLUMNS,
            horizontalPaddingDp = 6f,
            verticalPaddingDp = 3f,
            coverWidthDp = 20f,
            coverHeightDp = 30f,
            coverCornerRadiusDp = 3f,
            coverGapDp = 5f,
            titleFontSizeSp = 11f,
            detailFontSizeSp = 10f,
            percentFontSizeSp = 10f,
            percentBold = true,
            barHeightDp = 3f,
            emptyStateFontSizeSp = 10f,
            narrow = false,
        )
    }
    return CompactWidgetLayoutSpec(
        mode = CompactWidgetLayoutMode.MINIMAL,
        horizontalPaddingDp = 6f,
        verticalPaddingDp = 3f,
        coverWidthDp = 20f,
        coverHeightDp = 30f,
        coverCornerRadiusDp = 3f,
        coverGapDp = 5f,
        titleFontSizeSp = 11f,
        detailFontSizeSp = 10f,
        percentFontSizeSp = 10f,
        percentBold = false,
        barHeightDp = 3f,
        emptyStateFontSizeSp = 10f,
        narrow = true,
    )
}

/** "54% Read" -> "54%" (same value, compact wording for the one-row layout). */
internal fun compactPercentLabel(percentLabel: String): String =
    percentLabel.removeSuffix(" Read")

/**
 * "2h 38m remaining" -> "2h 38m left"; "45m remaining" -> "45m left".
 * Anything not in the existing long form is passed through unchanged.
 */
internal fun compactTimeRemainingLabel(timeRemainingLabel: String): String =
    if (timeRemainingLabel.endsWith(" remaining")) {
        timeRemainingLabel.removeSuffix(" remaining") + " left"
    } else {
        timeRemainingLabel
    }

/**
 * "Page 198 of 364" -> "Page 198/364" (or "Chapter 1120/1140"), matching
 * the compact mockup wording. Null when there is no page/chapter total, so
 * callers omit the field entirely.
 */
internal fun compactPositionLabel(unitLabel: String, currentPage: Int, totalPages: Int): String? =
    if (totalPages > 0) "$unitLabel $currentPage/$totalPages" else null
