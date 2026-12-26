package io.github.woxakv.koreadercompanion.domain.model

/**
 * Per-widget-instance resize behaviour for the separate Book Edge widget.
 *
 * Only the "KOReader - Book edge" widget reads this setting; other widgets
 * keep their existing sizing behaviour.
 *
 * - [KEEP_ASPECT_RATIO]: the original behaviour. The book/layout scales with
 *   the granted widget box, keeping the mock's 4:1 book aspect (capped by the
 *   granted height when the widget is shorter/wider).
 * - [WIDTH_ONLY]: the book's height, cover art/panel, spine, ribbon and all
 *   text sizes stay fixed to the 4x1 / 72 dp reference baseline while the
 *   book width, boards, pages and text column flex with the granted width.
 *   Taller cells do not grow the book/text (it stays vertically centred); if
 *   the granted height is below the 72 dp reference (e.g. the 40 dp floor)
 *   the baseline scales down uniformly so nothing overflows.
 */
enum class BookEdgeResizeMode {
    KEEP_ASPECT_RATIO,
    WIDTH_ONLY,
    ;

    companion object {
        /**
         * Key used in Glance's per-widget Preferences state (and mirrored in
         * the app DataStore keyed by appWidgetId) so the mode is stored for
         * the exact widget instance being rendered.
         */
        const val STATE_KEY = "book_edge_resize_mode"

        /**
         * Key for the per-widget Width only baseline width (dp): the widget
         * width at which Width only was selected/first rendered. Width only
         * freezes its vertical scale/typography/cover to what Keep aspect
         * ratio produces at this width for the current cell height.
         */
        const val BASELINE_WIDTH_STATE_KEY = "book_edge_resize_baseline_width"

        /** Preserves the pre-setting behaviour for unconfigured widgets. */
        val DEFAULT = KEEP_ASPECT_RATIO

        /** Parses a stored enum name, falling back to [DEFAULT] when invalid. */
        fun fromStoredValue(value: String?): BookEdgeResizeMode =
            runCatching { value?.let(::valueOf) }.getOrNull() ?: DEFAULT
    }
}
