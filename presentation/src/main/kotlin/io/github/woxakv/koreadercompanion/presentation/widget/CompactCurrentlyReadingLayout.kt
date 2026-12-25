package io.github.woxakv.koreadercompanion.presentation.widget

/**
 * Pure layout/sizing and compact-label logic for the compact 1-row
 * Currently Reading widget, implementing the owner-approved v9 design
 * (mockup reference: compact-widget-v9/README.md and overview.html).
 *
 * v9 summary:
 * - Opaque white card (#FFFFFFFF) with left corners rounded 11 dp and
 *   square right corners, closed by one uninterrupted 1 dp black outer
 *   border drawn inside the widget bounds.
 * - Full-height right edge progress bar flush to the right/top/bottom edges:
 *   #E0E0E0 track + black fill from top to bottom, current page fixed at the
 *   top, total pages fixed at the bottom, and a white percentage pill riding
 *   the fill boundary inside a safe travel zone between the fixed labels.
 * - Size classes are chosen from the real granted size (SizeMode.Exact +
 *   LocalSize): 1x1 fallback (cover + bar only; no title/author/time), 2x1,
 *   3x1, 4x1, 5x1+ at typical height (>= 56 dp), with a 40 dp "floor" spec
 *   below 56 dp. The floor keeps all fields per the v9 exact table at its
 *   tiny 6.2-9 sp sizes; if device QA finds that too tight, dropping
 *   author/time at the floor is the first tuning lever noted in the mockup.
 *   A 1x1 at 40 dp collapses to bar fill/numbers only (no cover/text), as
 *   the mockup notes cover + numbers do not fit there. Taller vertical
 *   grants keep the full-height bar and center the cover/middle text
 *   vertically.
 * - The title may wrap (end-ellipsized) up to 3 lines on typical-height
 *   boxes, using the extra vertical space launchers often grant; the max
 *   line count is derived from the actual granted height, the title/detail
 *   font sizes and whether author/time are present, so author and time-left
 *   stay visible and the block never exceeds the card's usable height.
 *   Floor (40 dp) boxes are capped at 2 lines and normally show 1 with both
 *   author and time present; 1x1 still omits the middle text entirely.
 * - Missing cover expands the middle text column left; missing author/time
 *   (e.g. Mihon) are omitted; 4+ digit current pages shrink one sp per extra
 *   digit so they fit the bar text box (4x1: 12 sp -> 11 sp).
 *
 * All numbers below are transcribed from the v9 README's exact dp/sp tables.
 */
internal enum class CompactV9SizeClass {
    X1,
    X2,
    X3,
    X4,
    X5,
}

internal data class CompactV9SizeSpec(
    val sizeClass: CompactV9SizeClass,
    val isFloor: Boolean,
    val leftPadDp: Float,
    val coverWidthDp: Float,
    val coverHeightDp: Float,
    val coverCornerRadiusDp: Float,
    val coverStrokeDp: Float,
    val coverTextGapDp: Float,
    val textBarGapDp: Float,
    val titleFontSp: Float,
    val detailFontSp: Float,
    val titleAuthorGapDp: Float,
    val authorTimeGapDp: Float,
    val barWidthDp: Float,
    val barPadXDp: Float,
    val topPadDp: Float,
    val bottomPadDp: Float,
    val currentFontSp: Float,
    val totalFontSp: Float,
    val percentFontSp: Float,
    val percentPadXDp: Float,
    val percentPadYDp: Float,
    val gapPillDp: Float,
    val showsCover: Boolean,
    val showsMiddleText: Boolean,
)

internal data class CompactV9Layout(
    val spec: CompactV9SizeSpec,
    val widthDp: Float,
    val heightDp: Float,
    val progressFraction: Float,
    val coverVisible: Boolean,
    val coverX: Float,
    val coverY: Float,
    val middleTextVisible: Boolean,
    val textX: Float,
    val textWidthDp: Float,
    val titleMaxLines: Int,
    val barX: Float,
    val barWidthDp: Float,
    val barTextX: Float,
    val boxWidthDp: Float,
    val currentText: String?,
    val totalText: String?,
    val percentText: String,
    val currentFontSp: Float,
    val totalFontSp: Float,
    val percentFontSp: Float,
    val currentTopDp: Float,
    val totalTopDp: Float,
    val currentLineHeightDp: Float,
    val totalLineHeightDp: Float,
    val fillBottomDp: Float,
    val pillWidthDp: Float,
    val pillHeightDp: Float,
    val pillLeftDp: Float,
    val pillTopDp: Float,
    val pillCenterDp: Float,
    val safeTopDp: Float,
    val safeBottomDp: Float,
    val currentIsWhite: Boolean,
    val totalIsWhite: Boolean,
)

internal const val COMPACT_V9_CORNER_RADIUS_DP = 11f
internal const val COMPACT_V9_BORDER_WIDTH_DP = 1f
internal const val COMPACT_V9_PILL_STROKE_DP = 0.8f
internal const val COMPACT_V9_FLOOR_MAX_HEIGHT_DP = 56f
internal const val COMPACT_V9_WIDTH_X1_MAX_DP = 90f
internal const val COMPACT_V9_WIDTH_X2_MAX_DP = 145f
internal const val COMPACT_V9_WIDTH_X3_MAX_DP = 215f
internal const val COMPACT_V9_WIDTH_X4_MAX_DP = 285f
internal const val COMPACT_V9_BAR_LINE_HEIGHT = 1.05f
// Glance Text maps to a normal TextView with default font padding; measured
// on-device line boxes at density 420dpi are ~1.33-1.35x the sp size, not the
// 1.15x CSS mock line-height. Use conservative factors so wrapped title
// lines never clip against the card edges.
internal const val COMPACT_V9_TITLE_LINE_HEIGHT_FACTOR = 1.34f
internal const val COMPACT_V9_DETAIL_LINE_HEIGHT_FACTOR = 1.35f
internal const val COMPACT_V9_MAX_TITLE_LINES = 3
internal const val COMPACT_V9_FLOOR_MAX_TITLE_LINES = 2

internal fun compactV9SizeSpec(widthDp: Float, heightDp: Float): CompactV9SizeSpec {
    val isFloor = heightDp < COMPACT_V9_FLOOR_MAX_HEIGHT_DP
    val sizeClass = when {
        widthDp < COMPACT_V9_WIDTH_X1_MAX_DP -> CompactV9SizeClass.X1
        widthDp < COMPACT_V9_WIDTH_X2_MAX_DP -> CompactV9SizeClass.X2
        widthDp < COMPACT_V9_WIDTH_X3_MAX_DP -> CompactV9SizeClass.X3
        widthDp < COMPACT_V9_WIDTH_X4_MAX_DP -> CompactV9SizeClass.X4
        else -> CompactV9SizeClass.X5
    }

    if (isFloor) {
        return when (sizeClass) {
            CompactV9SizeClass.X1 -> CompactV9SizeSpec(
                sizeClass = sizeClass,
                isFloor = true,
                leftPadDp = 4f,
                coverWidthDp = 22f,
                coverHeightDp = 33f,
                coverCornerRadiusDp = 2f,
                coverStrokeDp = 0.75f,
                coverTextGapDp = 2.5f,
                textBarGapDp = 3f,
                titleFontSp = 8.5f,
                detailFontSp = 7f,
                titleAuthorGapDp = 1f,
                authorTimeGapDp = 0.5f,
                barWidthDp = 24f,
                barPadXDp = 2f,
                topPadDp = 4f,
                bottomPadDp = 4f,
                currentFontSp = 8.5f,
                totalFontSp = 7f,
                percentFontSp = 7.5f,
                percentPadXDp = 1.2f,
                percentPadYDp = 1.2f,
                gapPillDp = 0.8f,
                // 40x40 is too small for cover + numbers: collapse to the
                // edge bar fill/numbers only (documented, not mocked in v9).
                showsCover = false,
                showsMiddleText = false,
            )
            CompactV9SizeClass.X2 -> floorSpec(
                sizeClass = sizeClass,
                coverWidthDp = 16f,
                coverHeightDp = 24f,
                titleFontSp = 8f,
                detailFontSp = 7f,
                barWidthDp = 19f,
                barPadXDp = 1.5f,
                currentFontSp = 7.5f,
                totalFontSp = 6.2f,
                percentFontSp = 7f,
            )
            CompactV9SizeClass.X3 -> floorSpec(
                sizeClass = sizeClass,
                coverWidthDp = 18f,
                coverHeightDp = 27f,
                titleFontSp = 8.5f,
                detailFontSp = 7f,
                barWidthDp = 22f,
                barPadXDp = 1.5f,
                currentFontSp = 8f,
                totalFontSp = 6.5f,
                percentFontSp = 7.5f,
            )
            CompactV9SizeClass.X4 -> floorSpec(
                sizeClass = sizeClass,
                coverWidthDp = 18f,
                coverHeightDp = 27f,
                titleFontSp = 8.5f,
                detailFontSp = 7.5f,
                barWidthDp = 24f,
                barPadXDp = 1.5f,
                currentFontSp = 8.5f,
                totalFontSp = 6.8f,
                percentFontSp = 8f,
            )
            CompactV9SizeClass.X5 -> floorSpec(
                sizeClass = sizeClass,
                coverWidthDp = 18f,
                coverHeightDp = 27f,
                titleFontSp = 8.5f,
                detailFontSp = 7.5f,
                barWidthDp = 26f,
                barPadXDp = 1.5f,
                currentFontSp = 9f,
                totalFontSp = 6.8f,
                percentFontSp = 8f,
            )
        }
    }

    return when (sizeClass) {
        CompactV9SizeClass.X1 -> CompactV9SizeSpec(
            sizeClass = sizeClass,
            isFloor = false,
            leftPadDp = 5.5f,
            coverWidthDp = 22f,
            coverHeightDp = 33f,
            coverCornerRadiusDp = 2f,
            coverStrokeDp = 0.75f,
            coverTextGapDp = 4f,
            textBarGapDp = 3f,
            titleFontSp = 9f,
            detailFontSp = 7.5f,
            titleAuthorGapDp = 1.4f,
            authorTimeGapDp = 0.8f,
            barWidthDp = 24f,
            barPadXDp = 2f,
            topPadDp = 5f,
            bottomPadDp = 5f,
            currentFontSp = 10f,
            totalFontSp = 8.5f,
            percentFontSp = 9.5f,
            percentPadXDp = 1.5f,
            percentPadYDp = 1.8f,
            gapPillDp = 1.5f,
            showsCover = true,
            showsMiddleText = false,
        )
        CompactV9SizeClass.X2 -> typicalSpec(
            sizeClass = sizeClass,
            coverWidthDp = 18f,
            coverHeightDp = 27f,
            titleFontSp = 9f,
            detailFontSp = 7.5f,
            barWidthDp = 24f,
            currentFontSp = 9f,
            totalFontSp = 8f,
            percentFontSp = 8.5f,
        )
        CompactV9SizeClass.X3 -> typicalSpec(
            sizeClass = sizeClass,
            coverWidthDp = 36f,
            coverHeightDp = 54f,
            titleFontSp = 13f,
            detailFontSp = 10f,
            barWidthDp = 28f,
            currentFontSp = 11f,
            totalFontSp = 8.5f,
            percentFontSp = 9.5f,
        )
        CompactV9SizeClass.X4 -> typicalSpec(
            sizeClass = sizeClass,
            coverWidthDp = 36f,
            coverHeightDp = 54f,
            titleFontSp = 14f,
            detailFontSp = 11f,
            barWidthDp = 30f,
            currentFontSp = 12f,
            totalFontSp = 9f,
            percentFontSp = 10.5f,
        )
        CompactV9SizeClass.X5 -> typicalSpec(
            sizeClass = sizeClass,
            coverWidthDp = 36f,
            coverHeightDp = 54f,
            titleFontSp = 15f,
            detailFontSp = 11f,
            barWidthDp = 32f,
            currentFontSp = 12.5f,
            totalFontSp = 9f,
            percentFontSp = 11f,
        )
    }
}

private fun typicalSpec(
    sizeClass: CompactV9SizeClass,
    coverWidthDp: Float,
    coverHeightDp: Float,
    titleFontSp: Float,
    detailFontSp: Float,
    barWidthDp: Float,
    currentFontSp: Float,
    totalFontSp: Float,
    percentFontSp: Float,
): CompactV9SizeSpec = CompactV9SizeSpec(
    sizeClass = sizeClass,
    isFloor = false,
    leftPadDp = 5.5f,
    coverWidthDp = coverWidthDp,
    coverHeightDp = coverHeightDp,
    coverCornerRadiusDp = 2f,
    coverStrokeDp = 0.75f,
    coverTextGapDp = 4f,
    textBarGapDp = 3f,
    titleFontSp = titleFontSp,
    detailFontSp = detailFontSp,
    titleAuthorGapDp = 1.4f,
    authorTimeGapDp = 0.8f,
    barWidthDp = barWidthDp,
    barPadXDp = 2f,
    topPadDp = 5f,
    bottomPadDp = 5f,
    currentFontSp = currentFontSp,
    totalFontSp = totalFontSp,
    percentFontSp = percentFontSp,
    percentPadXDp = 1.5f,
    percentPadYDp = 1.8f,
    gapPillDp = 1.5f,
    showsCover = true,
    showsMiddleText = true,
)

private fun floorSpec(
    sizeClass: CompactV9SizeClass,
    coverWidthDp: Float,
    coverHeightDp: Float,
    titleFontSp: Float,
    detailFontSp: Float,
    barWidthDp: Float,
    barPadXDp: Float,
    currentFontSp: Float,
    totalFontSp: Float,
    percentFontSp: Float,
): CompactV9SizeSpec = CompactV9SizeSpec(
    sizeClass = sizeClass,
    isFloor = true,
    leftPadDp = 4f,
    coverWidthDp = coverWidthDp,
    coverHeightDp = coverHeightDp,
    coverCornerRadiusDp = 2f,
    coverStrokeDp = 0.75f,
    coverTextGapDp = 2.5f,
    textBarGapDp = 3f,
    titleFontSp = titleFontSp,
    detailFontSp = detailFontSp,
    titleAuthorGapDp = 1f,
    authorTimeGapDp = 0.5f,
    barWidthDp = barWidthDp,
    barPadXDp = barPadXDp,
    topPadDp = 4f,
    bottomPadDp = 4f,
    currentFontSp = currentFontSp,
    totalFontSp = totalFontSp,
    percentFontSp = percentFontSp,
    percentPadXDp = 1.2f,
    percentPadYDp = 1.2f,
    gapPillDp = 0.8f,
    showsCover = true,
    showsMiddleText = true,
)

/** 4+ digit current pages shrink one sp per extra digit (4x1: 12 -> 11 sp). */
internal fun compactV9CurrentFontSp(baseFontSp: Float, currentText: String?): Float {
    val extraDigits = ((currentText?.length ?: 0) - 3).coerceAtLeast(0)
    return (baseFontSp - extraDigits).coerceAtLeast(6f)
}

internal fun compactV9Layout(
    widthDp: Float,
    heightDp: Float,
    currentPage: Int,
    totalPages: Int,
    percentText: String,
    percentTextWidthDp: Float,
    progressFraction: Float,
    hasCover: Boolean,
    hasAuthor: Boolean = true,
    hasTimeRemaining: Boolean = true,
): CompactV9Layout {
    val spec = compactV9SizeSpec(widthDp, heightDp)
    val progress = progressFraction.coerceIn(0f, 1f)
    val barWidthDp = spec.barWidthDp.coerceAtMost(widthDp.coerceAtLeast(1f))
    val barX = widthDp - barWidthDp
    val boxWidthDp = (barWidthDp - 2f * spec.barPadXDp).coerceAtLeast(1f)
    val barTextX = barX + spec.barPadXDp

    val coverVisible = spec.showsCover && hasCover
    val coverX = spec.leftPadDp
    val coverY = ((heightDp - spec.coverHeightDp) / 2f).coerceAtLeast(0f)

    val middleTextVisible = spec.showsMiddleText
    val textX = if (coverVisible) {
        spec.leftPadDp + spec.coverWidthDp + spec.coverTextGapDp
    } else {
        spec.leftPadDp
    }
    val textWidthDp = (barX - spec.textBarGapDp - textX).coerceAtLeast(0f)
    val titleMaxLines = compactV9TitleMaxLines(spec, heightDp, hasAuthor, hasTimeRemaining)

    val hasPosition = totalPages > 0
    val currentText = if (hasPosition) currentPage.toString() else null
    val totalText = if (hasPosition) totalPages.toString() else null
    val currentFontSp = compactV9CurrentFontSp(spec.currentFontSp, currentText)
    val totalFontSp = spec.totalFontSp
    val percentFontSp = spec.percentFontSp

    val currentLineHeightDp = currentFontSp * COMPACT_V9_BAR_LINE_HEIGHT
    val totalLineHeightDp = totalFontSp * COMPACT_V9_BAR_LINE_HEIGHT
    val currentTopDp = spec.topPadDp
    val totalTopDp = (heightDp - spec.bottomPadDp - totalLineHeightDp).coerceAtLeast(currentTopDp)

    val fillBottomDp = heightDp * progress
    val pillHeightDp = percentFontSp * COMPACT_V9_BAR_LINE_HEIGHT + 2f * spec.percentPadYDp
    val pillWidthDp = (percentTextWidthDp.coerceAtLeast(0f) + 2f * spec.percentPadXDp)
        .coerceIn(1f, boxWidthDp)
    val safeTopDp = if (currentText != null) {
        currentTopDp + currentLineHeightDp + spec.gapPillDp + pillHeightDp / 2f
    } else {
        spec.topPadDp + spec.gapPillDp + pillHeightDp / 2f
    }
    val rawSafeBottomDp = if (totalText != null) {
        totalTopDp - spec.gapPillDp - pillHeightDp / 2f
    } else {
        heightDp - spec.bottomPadDp - spec.gapPillDp - pillHeightDp / 2f
    }
    val safeBottomDp = rawSafeBottomDp.coerceAtLeast(safeTopDp)
    val pillCenterDp = fillBottomDp.coerceIn(safeTopDp, safeBottomDp)
    val pillTopDp = pillCenterDp - pillHeightDp / 2f
    val pillLeftDp = barX + (barWidthDp - pillWidthDp) / 2f

    val currentIsWhite = currentText != null &&
        currentTopDp + currentLineHeightDp / 2f <= fillBottomDp
    val totalIsWhite = totalText != null &&
        totalTopDp + totalLineHeightDp / 2f <= fillBottomDp

    return CompactV9Layout(
        spec = spec,
        widthDp = widthDp,
        heightDp = heightDp,
        progressFraction = progress,
        coverVisible = coverVisible,
        coverX = coverX,
        coverY = coverY,
        middleTextVisible = middleTextVisible,
        textX = textX,
        textWidthDp = textWidthDp,
        titleMaxLines = titleMaxLines,
        barX = barX,
        barWidthDp = barWidthDp,
        barTextX = barTextX,
        boxWidthDp = boxWidthDp,
        currentText = currentText,
        totalText = totalText,
        percentText = percentText,
        currentFontSp = currentFontSp,
        totalFontSp = totalFontSp,
        percentFontSp = percentFontSp,
        currentTopDp = currentTopDp,
        totalTopDp = totalTopDp,
        currentLineHeightDp = currentLineHeightDp,
        totalLineHeightDp = totalLineHeightDp,
        fillBottomDp = fillBottomDp,
        pillWidthDp = pillWidthDp,
        pillHeightDp = pillHeightDp,
        pillLeftDp = pillLeftDp,
        pillTopDp = pillTopDp,
        pillCenterDp = pillCenterDp,
        safeTopDp = safeTopDp,
        safeBottomDp = safeBottomDp,
        currentIsWhite = currentIsWhite,
        totalIsWhite = totalIsWhite,
    )
}

/**
 * Maximum title lines that fit above the author/time lines inside the card:
 *
 * - usable height = granted height - 2dp (the 1dp outer border top/bottom);
 * - each detail line reserves detailFontSp * 1.35dp, plus the existing
 *   author/time gap when both are present (and the title/detail gap when at
 *   least one detail line exists);
 * - remaining height is divided by titleFontSp * 1.34dp;
 * - clamped to 1..3 on typical height, 1..2 on 40dp floor boxes, and 0 when
 *   the size class hides middle text (1x1).
 */
internal fun compactV9TitleMaxLines(
    spec: CompactV9SizeSpec,
    heightDp: Float,
    hasAuthor: Boolean,
    hasTimeRemaining: Boolean,
): Int {
    if (!spec.showsMiddleText) return 0
    val usableHeightDp = (heightDp - 2f * COMPACT_V9_BORDER_WIDTH_DP).coerceAtLeast(0f)
    val detailLineHeightDp = spec.detailFontSp * COMPACT_V9_DETAIL_LINE_HEIGHT_FACTOR
    val detailLines = (if (hasAuthor) 1 else 0) + (if (hasTimeRemaining) 1 else 0)
    val detailBlockHeightDp = detailLines * detailLineHeightDp +
        if (hasAuthor && hasTimeRemaining) spec.authorTimeGapDp else 0f
    val gapAboveDetailsDp = if (detailLines > 0) spec.titleAuthorGapDp else 0f
    val titleLineHeightDp = spec.titleFontSp * COMPACT_V9_TITLE_LINE_HEIGHT_FACTOR
    val availableForTitleDp =
        (usableHeightDp - gapAboveDetailsDp - detailBlockHeightDp).coerceAtLeast(0f)
    val fit = if (titleLineHeightDp <= 0f) 0 else (availableForTitleDp / titleLineHeightDp).toInt()
    val cap = if (spec.isFloor) COMPACT_V9_FLOOR_MAX_TITLE_LINES else COMPACT_V9_MAX_TITLE_LINES
    return fit.coerceIn(1, cap)
}

/**
 * "39% Read" -> "39%" (same rounded value, compact wording for the v9 pill).
 * Rounding itself happens in `CurrentBookUiMapper.formatPercentLabel`, so
 * the pill and the long-form card always agree.
 */
internal fun compactPercentLabel(percentLabel: String): String =
    percentLabel.removeSuffix(" Read")

/**
 * "7h 33m remaining" -> "7h 33m left"; "45m remaining" -> "45m left".
 * Anything not in the existing long form is passed through unchanged.
 */
internal fun compactTimeRemainingLabel(timeRemainingLabel: String): String =
    if (timeRemainingLabel.endsWith(" remaining")) {
        timeRemainingLabel.removeSuffix(" remaining") + " left"
    } else {
        timeRemainingLabel
    }
