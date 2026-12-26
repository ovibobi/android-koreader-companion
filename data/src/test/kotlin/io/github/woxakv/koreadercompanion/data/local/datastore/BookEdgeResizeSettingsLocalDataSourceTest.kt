package io.github.woxakv.koreadercompanion.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class BookEdgeResizeSettingsLocalDataSourceTest {

    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("book_edge_resize_settings_test", ".preferences_pb")
        file.deleteOnExit()
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private fun newDataSource(dataStore: DataStore<Preferences> = newDataStore()): BookEdgeResizeSettingsLocalDataSource =
        BookEdgeResizeSettingsLocalDataSource(dataStore)

    @Test
    fun `getResizeMode on a fresh store defaults to keep aspect ratio`() = runTest {
        val dataSource = newDataSource()

        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(42))
    }

    @Test
    fun `setResizeMode followed by getResizeMode round-trips per appWidgetId`() = runTest {
        val dataSource = newDataSource()

        dataSource.setResizeMode(42, BookEdgeResizeMode.WIDTH_ONLY)
        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, dataSource.getResizeMode(42))

        dataSource.setResizeMode(42, BookEdgeResizeMode.KEEP_ASPECT_RATIO)
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(42))
    }

    @Test
    fun `two widget instances keep independent resize modes`() = runTest {
        val dataSource = newDataSource()

        dataSource.setResizeMode(7, BookEdgeResizeMode.WIDTH_ONLY)
        dataSource.setResizeMode(9, BookEdgeResizeMode.KEEP_ASPECT_RATIO)

        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, dataSource.getResizeMode(7))
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(9))
        // A third, never-configured instance defaults without touching others.
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(11))
    }

    @Test
    fun `invalid or corrupt entries fall back to the default and are ignored on write`() = runTest {
        val dataStore = newDataStore()
        dataStore.edit {
            it[stringPreferencesKey("book_edge_resize_mode_5")] = "NOT_A_REAL_MODE"
        }
        val dataSource = newDataSource(dataStore)

        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(5))
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(0))
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(-3))

        dataSource.setResizeMode(0, BookEdgeResizeMode.WIDTH_ONLY)
        dataSource.setResizeMode(-3, BookEdgeResizeMode.WIDTH_ONLY)
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(0))
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, dataSource.getResizeMode(-3))
    }

    @Test
    fun `baseline width round-trips per widget and clears with null`() = runTest {
        val dataSource = newDataSource()

        assertNull(dataSource.getResizeBaselineWidth(42))

        dataSource.setResizeBaselineWidth(42, 355f)
        dataSource.setResizeBaselineWidth(43, 172f)
        assertEquals(355f, dataSource.getResizeBaselineWidth(42)!!, 0.001f)
        assertEquals(172f, dataSource.getResizeBaselineWidth(43)!!, 0.001f)

        dataSource.setResizeBaselineWidth(42, null)
        assertNull(dataSource.getResizeBaselineWidth(42))
        assertEquals(172f, dataSource.getResizeBaselineWidth(43)!!, 0.001f)
    }

    @Test
    fun `invalid baseline widths are ignored and non-positive writes clear the key`() = runTest {
        val dataSource = newDataSource()

        dataSource.setResizeBaselineWidth(0, 250f)
        dataSource.setResizeBaselineWidth(-1, 250f)
        assertNull(dataSource.getResizeBaselineWidth(0))
        assertNull(dataSource.getResizeBaselineWidth(-1))

        dataSource.setResizeBaselineWidth(8, 266f)
        dataSource.setResizeBaselineWidth(8, 0f)
        assertNull(dataSource.getResizeBaselineWidth(8))

        dataSource.setResizeBaselineWidth(8, 266f)
        dataSource.setResizeBaselineWidth(8, Float.NaN)
        assertNull(dataSource.getResizeBaselineWidth(8))

        dataSource.setResizeBaselineWidth(8, Float.POSITIVE_INFINITY)
        assertNull(dataSource.getResizeBaselineWidth(8))
    }
}
