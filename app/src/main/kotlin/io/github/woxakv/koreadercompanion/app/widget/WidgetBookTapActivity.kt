package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreadercompanion.app.MainActivity
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.github.woxakv.koreadercompanion.domain.usecase.GetWidgetTapActionUseCase
import io.github.woxakv.koreadercompanion.presentation.util.bookTapIntent
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "WidgetBookTapActivity"

/**
 * Transparent trampoline behind every currently-reading widget's book tap.
 *
 * The widget click intent is deliberately the same regardless of the user's
 * widget tap setting, and resolves the setting here at tap time instead.
 * Baking the setting into the widget's click PendingIntent (the previous
 * implementation) left already-placed widgets opening the old target until a
 * delayed WorkManager refresh happened to replace their click intent, and
 * PendingIntent/RemoteViews updates on the launcher are not guaranteed to
 * land immediately. Reading the persisted setting here means a setting change
 * applies to every existing widget on the very next tap, with no refresh
 * required; the refresh worker still runs to refresh book data and migrate
 * widgets placed by older builds to this trampoline intent.
 */
@AndroidEntryPoint
class WidgetBookTapActivity : ComponentActivity() {

    @Inject
    lateinit var getWidgetTapAction: GetWidgetTapActionUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated instance (rotation/process restore) must not re-run the
        // tap and launch a second activity.
        if (savedInstanceState != null) {
            finish()
            return
        }

        val bookContentUriString = intent?.getStringExtra(EXTRA_BOOK_CONTENT_URI)
        lifecycleScope.launch {
            val tapAction = runCatching { getWidgetTapAction() }
                .getOrNull()
                ?: WidgetTapAction.DEFAULT
            val target = resolveWidgetBookTapTarget(
                context = this@WidgetBookTapActivity,
                bookContentUriString = bookContentUriString,
                tapAction = tapAction,
            )
            runCatching { startActivity(target) }
                .onFailure { error ->
                    Log.e(TAG, "Failed to open widget tap target: $target", error)
                }
            finish()
        }
    }

    companion object {
        const val EXTRA_BOOK_CONTENT_URI = "book_content_uri"

        /**
         * Intent for the widget's click action: always targets this
         * trampoline with the book URI (if any), never a setting-dependent
         * final destination.
         */
        fun intent(context: Context, bookContentUriString: String?): Intent =
            Intent(context, WidgetBookTapActivity::class.java)
                .putExtra(EXTRA_BOOK_CONTENT_URI, bookContentUriString)
    }
}

/**
 * Resolves the final intent for a widget book tap from the current setting.
 * Extracted from [WidgetBookTapActivity] so the tap-time resolution is
 * unit-testable without launching an Activity.
 */
internal fun resolveWidgetBookTapTarget(
    context: Context,
    bookContentUriString: String?,
    tapAction: WidgetTapAction,
): Intent =
    bookTapIntent(context, bookContentUriString, tapAction)
        ?: Intent(context, MainActivity::class.java)
