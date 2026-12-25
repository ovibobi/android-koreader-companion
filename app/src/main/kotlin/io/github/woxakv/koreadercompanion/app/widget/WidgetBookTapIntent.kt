package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import android.content.Intent
import io.github.woxakv.koreadercompanion.presentation.currentlyreading.CurrentBookUi

/**
 * Shared tap-intent builder for every currently-reading widget variant
 * (Currently Reading, Combined's book row, All Sources' KOReader row, and
 * future variants like the compact widget). Applies the user's
 * Returns the stable [WidgetBookTapActivity] trampoline intent, carrying the
 * book URI but no setting-dependent target. The current widget tap setting is
 * resolved at tap time inside the trampoline, so changing the setting applies
 * immediately to existing widgets instead of waiting for a widget refresh.
 */
internal fun widgetBookTapIntent(
    context: Context,
    book: CurrentBookUi?,
): Intent =
    WidgetBookTapActivity.intent(context, book?.openInKoreaderUri)
