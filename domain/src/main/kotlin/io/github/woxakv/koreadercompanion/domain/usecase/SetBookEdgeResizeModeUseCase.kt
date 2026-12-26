package io.github.woxakv.koreadercompanion.domain.usecase

import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import io.github.woxakv.koreadercompanion.domain.repository.BookEdgeResizeSettingsRepository

class SetBookEdgeResizeModeUseCase(
    private val repository: BookEdgeResizeSettingsRepository,
) {
    suspend operator fun invoke(appWidgetId: Int, mode: BookEdgeResizeMode) =
        repository.setResizeMode(appWidgetId, mode)
}
