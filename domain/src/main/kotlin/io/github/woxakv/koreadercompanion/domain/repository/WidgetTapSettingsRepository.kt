package io.github.woxakv.koreadercompanion.domain.repository

import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction

/**
 * Persists the user's widget tap behavior so the setting selected in Config
 * is shared with every currently-reading widget instance.
 */
interface WidgetTapSettingsRepository {
    suspend fun getTapAction(): WidgetTapAction
    suspend fun setTapAction(action: WidgetTapAction)
}
