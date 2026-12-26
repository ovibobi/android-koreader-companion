package io.github.woxakv.koreadercompanion.domain.usecase

import io.github.woxakv.koreadercompanion.domain.repository.BookEdgeResizeSettingsRepository

class SetBookEdgeResizeBaselineUseCase(
    private val repository: BookEdgeResizeSettingsRepository,
) {
    suspend operator fun invoke(appWidgetId: Int, widthDp: Float?) =
        repository.setResizeBaselineWidth(appWidgetId, widthDp)
}
