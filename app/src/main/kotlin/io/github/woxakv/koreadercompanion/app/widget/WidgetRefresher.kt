package io.github.woxakv.koreadercompanion.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeModeUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetMergedDailyReadingStatsUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetMihonCurrentBookUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetReadingStatsSummaryUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetStatsSourceFilterUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.SetBookEdgeResizeBaselineUseCase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single shared implementation of "refresh every bound widget now".
 *
 * Used by both the WorkManager [WidgetRefreshWorker] (the 15-minute fallback
 * and app-open immediate requests) and [WidgetLiveRefresh] (in-process
 * screen-on/unlock/home-press events and the screen-on ticker). Keeping one
 * implementation and one [refreshMutex] means an event-driven refresh and a
 * WorkManager refresh can never run their Glance compositions concurrently
 * against the same cached statistics DB/cover files.
 */
@Singleton
class WidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getCurrentBook: GetCurrentBookUseCase,
    private val getReadingStatsSummary: GetReadingStatsSummaryUseCase,
    private val getMergedDailyReadingStats: GetMergedDailyReadingStatsUseCase,
    private val getStatsSourceFilter: GetStatsSourceFilterUseCase,
    private val getMihonCurrentBook: GetMihonCurrentBookUseCase,
    private val getBookEdgeResizeMode: GetBookEdgeResizeModeUseCase,
    private val getBookEdgeResizeBaseline: GetBookEdgeResizeBaselineUseCase,
    private val setBookEdgeResizeBaseline: SetBookEdgeResizeBaselineUseCase,
) {

    suspend fun refreshAllWidgets() {
        refreshMutex.withLock {
            // No widgets bound: avoid copying/reading the stats DB and covers
            // for nothing (notably on the in-process ticker).
            if (!hasAnyWidget(context)) return@withLock

            val manager = GlanceAppWidgetManager(context)

            val currentlyReading = CurrentlyReadingGlanceWidget(getCurrentBook)
            manager.getGlanceIds(CurrentlyReadingGlanceWidget::class.java)
                .forEach { id -> currentlyReading.update(context, id) }

            val compactCurrentlyReading = CompactCurrentlyReadingGlanceWidget(getCurrentBook)
            manager.getGlanceIds(CompactCurrentlyReadingGlanceWidget::class.java)
                .forEach { id -> compactCurrentlyReading.update(context, id) }

            val bookEdge = BookEdgeGlanceWidget(
                getCurrentBook,
                getBookEdgeResizeMode,
                getBookEdgeResizeBaseline,
                setBookEdgeResizeBaseline,
            )
            manager.getGlanceIds(BookEdgeGlanceWidget::class.java)
                .forEach { id -> bookEdge.update(context, id) }

            val mihonCurrentlyReading = MihonCurrentlyReadingGlanceWidget(getMihonCurrentBook)
            manager.getGlanceIds(MihonCurrentlyReadingGlanceWidget::class.java)
                .forEach { id -> mihonCurrentlyReading.update(context, id) }

            val stats = StatsGlanceWidget(getReadingStatsSummary, getMergedDailyReadingStats, getStatsSourceFilter)
            manager.getGlanceIds(StatsGlanceWidget::class.java)
                .forEach { id -> stats.update(context, id) }

            val calendarGridGraph = CalendarGridGraphGlanceWidget(getMergedDailyReadingStats, getStatsSourceFilter)
            manager.getGlanceIds(CalendarGridGraphGlanceWidget::class.java)
                .forEach { id -> calendarGridGraph.update(context, id) }

            val combined = CombinedGlanceWidget(
                getCurrentBook,
                getReadingStatsSummary,
                getMergedDailyReadingStats,
                getStatsSourceFilter,
            )
            manager.getGlanceIds(CombinedGlanceWidget::class.java)
                .forEach { id ->
                    // Clears any in-flight "Loading..." state (set by
                    // WidgetManualRefreshAction) now that the refresh it
                    // was waiting on has actually completed - unconditional
                    // for every combined widget, not just a manually-tapped
                    // one, so a stuck flag from a killed process self-heals
                    // on the very next refresh cycle regardless of cause.
                    updateAppWidgetState(context, id) { prefs ->
                        prefs[IS_REFRESHING_KEY] = false
                    }
                    combined.update(context, id)
                }

            val allSources = AllSourcesGlanceWidget(
                getCurrentBook,
                getMihonCurrentBook,
                getReadingStatsSummary,
                getMergedDailyReadingStats,
                getStatsSourceFilter,
            )
            manager.getGlanceIds(AllSourcesGlanceWidget::class.java)
                .forEach { id ->
                    // Clears any in-flight "Loading..." state (set by
                    // AllSourcesManualRefreshAction) now that the refresh it
                    // was waiting on has actually completed - unconditional
                    // for every AllSources widget, not just a manually-tapped
                    // one, so a stuck flag from a killed process self-heals
                    // on the very next refresh cycle regardless of cause.
                    updateAppWidgetState(context, id) { prefs ->
                        prefs[IS_REFRESHING_KEY] = false
                    }
                    allSources.update(context, id)
                }
        }
    }

    companion object {
        internal val refreshMutex = Mutex()

        private val widgetReceivers = listOf(
            CurrentlyReadingWidgetReceiver::class.java,
            CompactCurrentlyReadingWidgetReceiver::class.java,
            BookEdgeWidgetReceiver::class.java,
            MihonCurrentlyReadingWidgetReceiver::class.java,
            StatsWidgetReceiver::class.java,
            CalendarGridGraphWidgetReceiver::class.java,
            CombinedWidgetReceiver::class.java,
            AllSourcesWidgetReceiver::class.java,
        )

        /** True if at least one of this app's eight widget types is placed. */
        fun hasAnyWidget(context: Context): Boolean {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return false
            return widgetReceivers.any { receiver ->
                appWidgetManager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
            }
        }
    }
}
