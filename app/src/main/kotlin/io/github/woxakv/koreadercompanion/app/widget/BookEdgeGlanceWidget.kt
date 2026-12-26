package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import io.github.woxakv.koreadercompanion.core.result.Try
import io.github.woxakv.koreadercompanion.domain.error.isSetupIssue
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeModeUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.toUi
import io.github.woxakv.koreadercompanion.presentation.widget.BookEdgeWidgetContent

private const val BOOK_EDGE_SETUP_MESSAGE = "Open KOReader Companion to set up"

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
        val resizeMode = runCatching { getBookEdgeResizeMode(appWidgetId) }.getOrNull()
            ?: BookEdgeResizeMode.DEFAULT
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
            )
        }
    }
}
