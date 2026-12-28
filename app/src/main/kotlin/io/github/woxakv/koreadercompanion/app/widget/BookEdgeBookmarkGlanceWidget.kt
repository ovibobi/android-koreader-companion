package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import io.github.woxakv.koreadercompanion.core.result.Try
import io.github.woxakv.koreadercompanion.domain.error.isSetupIssue
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.toUi
import io.github.woxakv.koreadercompanion.presentation.widget.BookEdgeBookmarkWidgetContent

private const val BOOK_EDGE_BOOKMARK_SETUP_MESSAGE = "Open KOReader Companion to set up"

/**
 * Book Edge Bookmark widget: a separate additional colour widget based on the
 * Book Edge design, showing only the current page number in gold on the
 * dark-green ribbon bookmark (no percentage bubble, no total pages, no gold
 * trim/accents). Lives in :app like the other GlanceAppWidgets so it can use
 * actionStartActivity<MainActivity>() and the shared widget tap trampoline.
 * Existing widgets (including the original Book Edge widget) are untouched.
 */
class BookEdgeBookmarkGlanceWidget(
    private val getCurrentBook: GetCurrentBookUseCase,
) : GlanceAppWidget() {

    // Exact recomposes for the real granted size so LocalSize (read in
    // BookEdgeBookmarkWidgetContent to pick the layout/font sizes and
    // regenerate the book bitmap) reflects reality.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val result = runCatching { getCurrentBook() }.getOrNull()
        val book = (result as? Try.Success)?.value?.toUi()
        val emptyStateMessage = (result as? Try.Failure)?.error
            ?.takeUnless { it.isSetupIssue() }
            ?.message
            ?: BOOK_EDGE_BOOKMARK_SETUP_MESSAGE

        provideContent {
            BookEdgeBookmarkWidgetContent(
                book = book,
                onClick = actionStartActivity(widgetBookTapIntent(context, book)),
                emptyStateMessage = emptyStateMessage,
            )
        }
    }
}
