package io.github.woxakv.koreadercompanion.domain.usecase

import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.github.woxakv.koreadercompanion.domain.repository.WidgetTapSettingsRepository

class GetWidgetTapActionUseCase(
    private val repository: WidgetTapSettingsRepository,
) {
    suspend operator fun invoke(): WidgetTapAction = repository.getTapAction()
}
