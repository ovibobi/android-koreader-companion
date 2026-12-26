package io.github.woxakv.koreadercompanion.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reuses the same DataStore<Preferences> singleton instance as the other
 * settings, storing one key per Book Edge appWidgetId so each widget instance
 * keeps its own resize mode. Missing/blank/corrupt values fall back to
 * [BookEdgeResizeMode.DEFAULT] (Keep aspect ratio).
 */
@Singleton
class BookEdgeResizeSettingsLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private fun keyFor(appWidgetId: Int) =
        stringPreferencesKey("book_edge_resize_mode_$appWidgetId")

    private fun baselineKeyFor(appWidgetId: Int) =
        floatPreferencesKey("book_edge_resize_baseline_width_$appWidgetId")

    suspend fun getResizeMode(appWidgetId: Int): BookEdgeResizeMode {
        if (appWidgetId <= 0) return BookEdgeResizeMode.DEFAULT
        val stored = dataStore.data.first()[keyFor(appWidgetId)] ?: return BookEdgeResizeMode.DEFAULT
        return BookEdgeResizeMode.fromStoredValue(stored)
    }

    suspend fun setResizeMode(appWidgetId: Int, mode: BookEdgeResizeMode) {
        if (appWidgetId <= 0) return
        dataStore.edit { it[keyFor(appWidgetId)] = mode.name }
    }

    suspend fun getResizeBaselineWidth(appWidgetId: Int): Float? {
        if (appWidgetId <= 0) return null
        return dataStore.data.first()[baselineKeyFor(appWidgetId)]
            ?.takeIf { it.isFinite() && it > 0f }
    }

    suspend fun setResizeBaselineWidth(appWidgetId: Int, widthDp: Float?) {
        if (appWidgetId <= 0) return
        dataStore.edit { prefs ->
            if (widthDp != null && widthDp.isFinite() && widthDp > 0f) {
                prefs[baselineKeyFor(appWidgetId)] = widthDp
            } else {
                prefs.remove(baselineKeyFor(appWidgetId))
            }
        }
    }
}
