package io.github.woxakv.koreadercompanion.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode

/** Glance per-widget state key for the Width only baseline width (dp). */
internal val BookEdgeBaselineWidthKey =
    floatPreferencesKey(BookEdgeResizeMode.BASELINE_WIDTH_STATE_KEY)

internal fun Preferences.bookEdgeBaselineWidthOrNull(): Float? =
    this[BookEdgeBaselineWidthKey]?.takeIf { it.isFinite() && it > 0f }

/**
 * Returns the widget width (dp) Glance will render this instance at. Uses the
 * same AppWidget options source as Glance's SizeMode.Exact; called while
 * first rendering Width only (or when selecting it) to capture the baseline
 * that makes Width only match Keep aspect ratio's height/scale at the current
 * cell size.
 */
internal suspend fun currentBookEdgeWidgetWidthDp(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
): Float? {
    val sizes = runCatching {
        GlanceAppWidgetManager(context).getAppWidgetSizes(glanceId)
    }.getOrNull()
    val fromGlance = sizes?.firstOrNull()?.width?.value?.takeIf { it.isFinite() && it > 0f }
    if (fromGlance != null) return fromGlance
    val options = runCatching {
        AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
    }.getOrNull() ?: return null
    return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        .takeIf { it > 0 }
        ?.toFloat()
        ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            .takeIf { it > 0 }
            ?.toFloat()
}
