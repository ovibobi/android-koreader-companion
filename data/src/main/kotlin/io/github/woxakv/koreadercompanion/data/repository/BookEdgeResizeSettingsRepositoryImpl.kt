package io.github.woxakv.koreadercompanion.data.repository

import io.github.woxakv.koreadercompanion.data.local.datastore.BookEdgeResizeSettingsLocalDataSource
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import io.github.woxakv.koreadercompanion.domain.repository.BookEdgeResizeSettingsRepository
import javax.inject.Inject

class BookEdgeResizeSettingsRepositoryImpl @Inject constructor(
    private val localDataSource: BookEdgeResizeSettingsLocalDataSource,
) : BookEdgeResizeSettingsRepository {

    override suspend fun getResizeMode(appWidgetId: Int): BookEdgeResizeMode =
        localDataSource.getResizeMode(appWidgetId)

    override suspend fun setResizeMode(appWidgetId: Int, mode: BookEdgeResizeMode) =
        localDataSource.setResizeMode(appWidgetId, mode)

    override suspend fun getResizeBaselineWidth(appWidgetId: Int): Float? =
        localDataSource.getResizeBaselineWidth(appWidgetId)

    override suspend fun setResizeBaselineWidth(appWidgetId: Int, widthDp: Float?) =
        localDataSource.setResizeBaselineWidth(appWidgetId, widthDp)
}
