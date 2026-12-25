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
import io.github.woxakv.koreadercompanion.presentation.widget.CompactCurrentlyReadingWidgetContent

private const val SETUP_MESSAGE = "Open KOReader Companion to set up"

/**
 * The concrete GlanceAppWidget lives in :app (not :presentation) because it
 * needs actionStartActivity<MainActivity>(), and MainActivity lives here.
 * Compact 1-row v9 peer of [CurrentlyReadingGlanceWidget], showing the same
 * current KOReader book fields with a full-height right edge progress bar.
 */
class CompactCurrentlyReadingGlanceWidget(
    private val getCurrentBook: GetCurrentBookUseCase,
) : GlanceAppWidget() {

    // Exact recomposes for the real granted size so LocalSize (read in
    // CompactCurrentlyReadingWidgetContent to choose the v9 size-class
    // layout and regenerate the background bitmap) reflects reality.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // getCurrentBook() already converts its own failures to Try.Failure,
        // but this stays defensive against anything unexpected (e.g. cover
        // bitmap decoding) so a bug here surfaces as the widget's normal
        // "not set up" fallback rather than leaving it frozen on stale data.
        val result = runCatching { getCurrentBook() }.getOrNull()
        val book = (result as? Try.Success)?.value?.toUi()
        // Only a genuinely never-configured error keeps the generic setup
        // prompt; every other failure surfaces its own message instead of
        // collapsing to that same misleading text (see KoreaderError.kt).
        val emptyStateMessage = (result as? Try.Failure)?.error
            ?.takeUnless { it.isSetupIssue() }
            ?.message
            ?: SETUP_MESSAGE

        provideContent {
            CompactCurrentlyReadingWidgetContent(
                book = book,
                onClick = actionStartActivity(widgetBookTapIntent(context, book)),
                emptyStateMessage = emptyStateMessage,
            )
        }
    }
}
