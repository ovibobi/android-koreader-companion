package io.github.woxakv.koreadercompanion.app.widget

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.sync.Mutex

private const val TAG = "WidgetRefreshWorker"

@HiltWorker
class WidgetRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val widgetRefresher: WidgetRefresher,
) : CoroutineWorker(context, params) {

    companion object {
        // Kept as an alias so existing callers/tests referring to the
        // worker's mutex still serialize against WidgetRefresher.
        internal val refreshMutex: Mutex = WidgetRefresher.refreshMutex
    }

    override suspend fun doWork(): Result =
        try {
            widgetRefresher.refreshAllWidgets()
            Result.success()
        } catch (t: Throwable) {
            Log.e(TAG, "Widget refresh failed, will retry", t)
            Result.retry()
        }
}
