package io.github.woxakv.koreadercompanion.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reuses the same DataStore<Preferences> singleton instance as
 * StorageAccessLocalDataSource (see data/local/saf) - just another key on it,
 * not a new DataStore.
 */
@Singleton
class WidgetTapSettingsLocalDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val key = stringPreferencesKey("widget_tap_action")

    suspend fun getTapAction(): WidgetTapAction {
        val stored = dataStore.data.first()[key] ?: return WidgetTapAction.DEFAULT
        // Falls back to the default rather than crashing on a corrupt/old value.
        return runCatching { WidgetTapAction.valueOf(stored) }.getOrDefault(WidgetTapAction.DEFAULT)
    }

    suspend fun setTapAction(action: WidgetTapAction) {
        dataStore.edit { it[key] = action.name }
    }
}
