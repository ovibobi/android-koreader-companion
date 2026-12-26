package io.github.woxakv.koreadercompanion.domain.usecase

import io.github.woxakv.koreadercompanion.domain.repository.BookEdgeResizeSettingsRepository

class GetBookEdgeResizeBaselineUseCase(
    private val repository: BookEdgeResizeSettingsRepository,
) {
    suspend operator fun invoke(appWidgetId: Int): Float? =
        repository.getResizeBaselineWidth(appWidgetId)
}
