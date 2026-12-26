package io.github.woxakv.koreadercompanion.domain.repository

import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode

/**
 * Persists each Book Edge widget instance's resize behaviour, keyed by the
 * launcher-assigned appWidgetId, so two Book Edge instances can use different
 * modes (and no other widget reads this setting).
 */
interface BookEdgeResizeSettingsRepository {
    suspend fun getResizeMode(appWidgetId: Int): BookEdgeResizeMode
    suspend fun setResizeMode(appWidgetId: Int, mode: BookEdgeResizeMode)
    suspend fun getResizeBaselineWidth(appWidgetId: Int): Float?
    /** Pass null to clear the stored baseline (e.g. switching back to Keep aspect ratio). */
    suspend fun setResizeBaselineWidth(appWidgetId: Int, widthDp: Float?)
}
