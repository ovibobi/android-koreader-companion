package io.github.woxakv.koreadercompanion.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BookEdgeWidgetConfigActivityTest {

    @Test
    fun `config intent widget id parses valid extra and rejects missing or invalid ids`() {
        val valid = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 42)
        assertEquals(42, bookEdgeConfigWidgetId(valid))

        assertEquals(AppWidgetManager.INVALID_APPWIDGET_ID, bookEdgeConfigWidgetId(null))
        assertEquals(AppWidgetManager.INVALID_APPWIDGET_ID, bookEdgeConfigWidgetId(Intent()))
        assertEquals(
            AppWidgetManager.INVALID_APPWIDGET_ID,
            bookEdgeConfigWidgetId(
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID),
            ),
        )
        assertEquals(
            AppWidgetManager.INVALID_APPWIDGET_ID,
            bookEdgeConfigWidgetId(Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -5)),
        )
    }

    @Test
    fun `config result intent carries the widget id back to the launcher`() {
        val result = bookEdgeConfigResultIntent(17)
        assertEquals(
            17,
            result.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID),
        )
    }

    @Test
    fun `stored resize mode values parse with a keep-aspect default`() {
        assertEquals("book_edge_resize_mode", BookEdgeResizeMode.STATE_KEY)
        assertEquals("book_edge_resize_baseline_width", BookEdgeResizeMode.BASELINE_WIDTH_STATE_KEY)
        assertEquals(BookEdgeResizeMode.WIDTH_ONLY, BookEdgeResizeMode.fromStoredValue("WIDTH_ONLY"))
        assertEquals(
            BookEdgeResizeMode.KEEP_ASPECT_RATIO,
            BookEdgeResizeMode.fromStoredValue("KEEP_ASPECT_RATIO"),
        )
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, BookEdgeResizeMode.fromStoredValue(null))
        assertEquals(BookEdgeResizeMode.KEEP_ASPECT_RATIO, BookEdgeResizeMode.fromStoredValue("BAD"))
    }
}
