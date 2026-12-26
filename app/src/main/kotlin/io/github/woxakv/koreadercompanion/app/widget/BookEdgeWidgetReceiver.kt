package io.github.woxakv.koreadercompanion.app.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeModeUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.SetBookEdgeResizeBaselineUseCase
import javax.inject.Inject

@AndroidEntryPoint
class BookEdgeWidgetReceiver : GlanceAppWidgetReceiver() {

    @Inject
    lateinit var getCurrentBook: GetCurrentBookUseCase

    @Inject
    lateinit var getBookEdgeResizeMode: GetBookEdgeResizeModeUseCase

    @Inject
    lateinit var getBookEdgeResizeBaseline: GetBookEdgeResizeBaselineUseCase

    @Inject
    lateinit var setBookEdgeResizeBaseline: SetBookEdgeResizeBaselineUseCase

    override val glanceAppWidget: GlanceAppWidget
        get() = BookEdgeGlanceWidget(
            getCurrentBook,
            getBookEdgeResizeMode,
            getBookEdgeResizeBaseline,
            setBookEdgeResizeBaseline,
        )
}
