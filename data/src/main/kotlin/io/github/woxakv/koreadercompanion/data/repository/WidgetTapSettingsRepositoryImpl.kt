package io.github.woxakv.koreadercompanion.data.repository

import io.github.woxakv.koreadercompanion.data.local.datastore.WidgetTapSettingsLocalDataSource
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.github.woxakv.koreadercompanion.domain.repository.WidgetTapSettingsRepository
import javax.inject.Inject

class WidgetTapSettingsRepositoryImpl @Inject constructor(
    private val localDataSource: WidgetTapSettingsLocalDataSource,
) : WidgetTapSettingsRepository {

    override suspend fun getTapAction(): WidgetTapAction = localDataSource.getTapAction()

    override suspend fun setTapAction(action: WidgetTapAction) = localDataSource.setTapAction(action)
}
