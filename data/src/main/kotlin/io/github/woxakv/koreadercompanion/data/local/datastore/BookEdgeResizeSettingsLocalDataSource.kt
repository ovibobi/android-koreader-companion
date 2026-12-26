package io.github.woxakv.koreadercompanion.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

    suspend fun getResizeMode(appWidgetId: Int): BookEdgeResizeMode {
        if (appWidgetId <= 0) return BookEdgeResizeMode.DEFAULT
        val stored = dataStore.data.first()[keyFor(appWidgetId)] ?: return BookEdgeResizeMode.DEFAULT
        return runCatching { BookEdgeResizeMode.valueOf(stored) }
            .getOrDefault(BookEdgeResizeMode.DEFAULT)
    }

    suspend fun setResizeMode(appWidgetId: Int, mode: BookEdgeResizeMode) {
        if (appWidgetId <= 0) return
        dataStore.edit { it[keyFor(appWidgetId)] = mode.name }
    }
}
