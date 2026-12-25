package io.github.woxakv.koreadercompanion.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class WidgetTapSettingsLocalDataSourceTest {

    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("widget_tap_settings_test", ".preferences_pb")
        file.deleteOnExit()
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private fun newDataSource(dataStore: DataStore<Preferences> = newDataStore()): WidgetTapSettingsLocalDataSource =
        WidgetTapSettingsLocalDataSource(dataStore)

    @Test
    fun `getTapAction on a fresh store defaults to opening the file`() = runTest {
        val dataSource = newDataSource()

        assertEquals(WidgetTapAction.OPEN_FILE, dataSource.getTapAction())
    }

    @Test
    fun `setTapAction followed by getTapAction round-trips`() = runTest {
        val dataSource = newDataSource()

        dataSource.setTapAction(WidgetTapAction.OPEN_KOREADER)
        assertEquals(WidgetTapAction.OPEN_KOREADER, dataSource.getTapAction())

        dataSource.setTapAction(WidgetTapAction.OPEN_FILE)
        assertEquals(WidgetTapAction.OPEN_FILE, dataSource.getTapAction())
    }

    @Test
    fun `a corrupt stored value falls back to the default`() = runTest {
        val dataStore = newDataStore()
        dataStore.edit { it[stringPreferencesKey("widget_tap_action")] = "NOT_A_REAL_ACTION" }
        val dataSource = newDataSource(dataStore)

        assertEquals(WidgetTapAction.OPEN_FILE, dataSource.getTapAction())
    }
}
