package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.woxakv.koreadercompanion.core.result.Try
import io.github.woxakv.koreadercompanion.domain.error.isSetupIssue
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeModeUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.SetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.toUi
import io.github.woxakv.koreadercompanion.presentation.widget.BookEdgeWidgetContent

private const val BOOK_EDGE_SETUP_MESSAGE = "Open KOReader Companion to set up"
private const val TAG = "BookEdgeGlanceWidget"

/**
 * Book Edge widget (owner-approved Variant A): a separate colour widget that
 * shows the current KOReader book as a book seen from the edge on a
 * transparent background. Lives in :app like the other GlanceAppWidgets so it
 * can use actionStartActivity<MainActivity>() and the shared widget tap
 * trampoline. Existing widgets are untouched.
 */
class BookEdgeGlanceWidget(
    private val getCurrentBook: GetCurrentBookUseCase,
    private val getBookEdgeResizeMode: GetBookEdgeResizeModeUseCase,
    private val getBookEdgeResizeBaseline: GetBookEdgeResizeBaselineUseCase,
    private val setBookEdgeResizeBaseline: SetBookEdgeResizeBaselineUseCase,
) : GlanceAppWidget() {

    // Exact recomposes for the real granted size so LocalSize (read in
    // BookEdgeWidgetContent to pick the layout/font sizes and regenerate the
    // book bitmap) reflects reality.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Per-instance configuration Activity stores the mode keyed by the
        // launcher's appWidgetId; unconfigured/legacy instances fall back to
        // the original Keep aspect ratio behaviour.
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(0)
        val glanceState = runCatching {
            getAppWidgetState<Preferences>(
                context,
                PreferencesGlanceStateDefinition,
                id,
            )
        }.getOrNull()
        val resizeMode = glanceState
            ?.get(stringPreferencesKey(BookEdgeResizeMode.STATE_KEY))
            ?.let(BookEdgeResizeMode::fromStoredValue)
            ?: runCatching { getBookEdgeResizeMode(appWidgetId) }.getOrNull()
            ?: BookEdgeResizeMode.DEFAULT
        var baselineWidthDp = glanceState?.bookEdgeBaselineWidthOrNull()
            ?: runCatching { getBookEdgeResizeBaseline(appWidgetId) }.getOrNull()
                ?.takeIf { it.isFinite() && it > 0f }
        if (resizeMode == BookEdgeResizeMode.WIDTH_ONLY && baselineWidthDp == null) {
            // First Width only render (e.g. first-add after config Activity):
            // freeze the baseline width to the cell width Glance is rendering
            // now, so this first frame matches Keep aspect ratio height/scale.
            val widthDp = currentBookEdgeWidgetWidthDp(context, id, appWidgetId)
            if (widthDp != null) {
                baselineWidthDp = widthDp
                runCatching { setBookEdgeResizeBaseline(appWidgetId, widthDp) }
                    .onFailure { Log.w(TAG, "Failed to save Book Edge baseline", it) }
                runCatching {
                    updateAppWidgetState(context, id) { prefs ->
                        prefs[BookEdgeBaselineWidthKey] = widthDp
                    }
                }.onFailure { Log.w(TAG, "Failed to save Book Edge baseline in Glance state", it) }
            } else {
                Log.w(TAG, "No widget width available to save Book Edge baseline (id=$appWidgetId)")
            }
        }
        val result = runCatching { getCurrentBook() }.getOrNull()
        val book = (result as? Try.Success)?.value?.toUi()
        val emptyStateMessage = (result as? Try.Failure)?.error
            ?.takeUnless { it.isSetupIssue() }
            ?.message
            ?: BOOK_EDGE_SETUP_MESSAGE

        provideContent {
            BookEdgeWidgetContent(
                book = book,
                onClick = actionStartActivity(widgetBookTapIntent(context, book)),
                emptyStateMessage = emptyStateMessage,
                resizeMode = resizeMode,
                resizeBaselineWidthDp = baselineWidthDp,
            )
        }
    }
}
