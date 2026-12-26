package io.github.woxakv.koreadercompanion.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.woxakv.koreadercompanion.designsystem.components.FilterChipRow
import io.github.woxakv.koreadercompanion.designsystem.theme.EinkTheme
import io.github.woxakv.koreadercompanion.domain.model.BookEdgeResizeMode
import io.github.woxakv.koreadercompanion.domain.scheduler.WidgetRefreshScheduler
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeModeUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.GetCurrentBookUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.SetBookEdgeResizeBaselineUseCase
import io.github.woxakv.koreadercompanion.domain.usecase.SetBookEdgeResizeModeUseCase
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "BookEdgeWidgetConfig"

/**
 * Extracts the launcher-assigned appWidgetId from the configuration Intent.
 * Missing/invalid ids map to [AppWidgetManager.INVALID_APPWIDGET_ID].
 */
internal fun bookEdgeConfigWidgetId(intent: Intent?): Int {
    if (intent == null) return AppWidgetManager.INVALID_APPWIDGET_ID
    val id = intent.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID,
    )
    return if (id > 0) id else AppWidgetManager.INVALID_APPWIDGET_ID
}

/** RESULT_OK data carrying the widget id back to the launcher. */
internal fun bookEdgeConfigResultIntent(appWidgetId: Int): Intent =
    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

/**
 * Per-instance configuration Activity for the "KOReader - Book edge" widget
 * (declared with `android:configure` and `widgetFeatures="reconfigurable"`).
 *
 * Launched by the launcher when the widget is added and, on launchers that
 * expose it (Android 9+ widget features), when the widget is reconfigured
 * later. Saves the selected resize mode for this appWidgetId only and
 * refreshes this widget; Cancel/back returns RESULT_CANCELED so a first-add
 * is not placed and an existing widget keeps its previous mode. This setting
 * is deliberately not in the app-wide Config screen and affects no other
 * widget.
 */
@AndroidEntryPoint
class BookEdgeWidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var getCurrentBook: GetCurrentBookUseCase

    @Inject
    lateinit var getBookEdgeResizeMode: GetBookEdgeResizeModeUseCase

    @Inject
    lateinit var setBookEdgeResizeMode: SetBookEdgeResizeModeUseCase

    @Inject
    lateinit var getBookEdgeResizeBaseline: GetBookEdgeResizeBaselineUseCase

    @Inject
    lateinit var setBookEdgeResizeBaseline: SetBookEdgeResizeBaselineUseCase

    @Inject
    lateinit var widgetRefreshScheduler: WidgetRefreshScheduler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Default until Save explicitly overrides it; back/dismiss leaves the
        // launcher with RESULT_CANCELED (no widget added on first placement).
        setResult(RESULT_CANCELED)
        val appWidgetId = bookEdgeConfigWidgetId(intent)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContent {
            EinkTheme {
                val loadedMode by produceState<BookEdgeResizeMode?>(
                    initialValue = null,
                    key1 = appWidgetId,
                ) {
                    value = readStoredMode(appWidgetId)
                }
                loadedMode?.let { initialMode ->
                    BookEdgeWidgetConfigScreen(
                        initialMode = initialMode,
                        onSave = { selected -> saveAndFinish(appWidgetId, selected) },
                        onCancel = {
                            setResult(RESULT_CANCELED)
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun saveAndFinish(appWidgetId: Int, mode: BookEdgeResizeMode) {
        lifecycleScope.launch {
            val glanceId = runCatching {
                GlanceAppWidgetManager(applicationContext).getGlanceIdBy(appWidgetId)
            }.getOrNull()
            val previousMode = readStoredMode(appWidgetId)
            val existingBaseline = readStoredBaseline(appWidgetId, glanceId)
            // Width only matches Keep aspect ratio's height/scale at the cell
            // size where it is chosen, then keeps that vertical baseline while
            // width flexes. Capture the current cell width when switching to
            // Width only (or when no baseline exists); re-saving Width only
            // keeps the existing baseline; switching back to Keep aspect
            // clears it so a later switch re-baselines at the new size.
            val baselineWidthDp: Float? = when {
                mode != BookEdgeResizeMode.WIDTH_ONLY -> null
                previousMode == BookEdgeResizeMode.WIDTH_ONLY &&
                    existingBaseline != null && existingBaseline > 0f -> existingBaseline
                glanceId != null -> currentBookEdgeWidgetWidthDp(
                    applicationContext,
                    glanceId,
                    appWidgetId,
                )
                else -> null
            }
            // Persist in both places: Glance's per-GlanceId Preferences state
            // is what the widget content reads first while rendering this exact
            // instance, and the DataStore key by appWidgetId is the durable
            // fallback/legacy lookup.
            val dataStoreSaved = runCatching {
                setBookEdgeResizeMode(appWidgetId, mode)
            }.onFailure { Log.w(TAG, "Failed to save Book Edge mode to DataStore", it) }.isSuccess
            val baselineDataStoreSaved = runCatching {
                setBookEdgeResizeBaseline(appWidgetId, baselineWidthDp)
            }.onFailure { Log.w(TAG, "Failed to save Book Edge baseline to DataStore", it) }.isSuccess
            val stateSaved = if (glanceId != null) {
                runCatching {
                    updateAppWidgetState(applicationContext, glanceId) { prefs ->
                        prefs[stringPreferencesKey(BookEdgeResizeMode.STATE_KEY)] = mode.name
                        if (baselineWidthDp != null) {
                            prefs[BookEdgeBaselineWidthKey] = baselineWidthDp
                        } else {
                            prefs.remove(BookEdgeBaselineWidthKey)
                        }
                    }
                }.onFailure { Log.w(TAG, "Failed to save Book Edge mode in Glance state", it) }.isSuccess
            } else {
                false
            }
            if (!dataStoreSaved && !stateSaved) {
                Log.e(TAG, "Book Edge resize mode was not saved anywhere (id=$appWidgetId, mode=$mode)")
            }
            if (!baselineDataStoreSaved && !stateSaved) {
                Log.e(TAG, "Book Edge baseline was not saved (id=$appWidgetId, baseline=$baselineWidthDp)")
            }
            if (glanceId != null && isWidgetBound(appWidgetId)) {
                // Reconfigure of an existing instance (or launchers that bind
                // before/while showing the config Activity): update it right
                // away so the launcher shows the new mode without waiting for
                // the scheduled refresh.
                runCatching {
                    BookEdgeGlanceWidget(
                        getCurrentBook,
                        getBookEdgeResizeMode,
                        getBookEdgeResizeBaseline,
                        setBookEdgeResizeBaseline,
                    )
                        .update(applicationContext, glanceId)
                }.onFailure { Log.w(TAG, "Failed to update Book Edge widget immediately", it) }
            }
            widgetRefreshScheduler.requestImmediateRefresh()
            setResult(RESULT_OK, bookEdgeConfigResultIntent(appWidgetId))
            finish()
        }
    }

    private suspend fun readStoredMode(appWidgetId: Int): BookEdgeResizeMode {
        val glanceId = runCatching {
            GlanceAppWidgetManager(applicationContext).getGlanceIdBy(appWidgetId)
        }.getOrNull()
        if (glanceId != null) {
            val glanceValue = runCatching {
                getAppWidgetState<Preferences>(
                    applicationContext,
                    PreferencesGlanceStateDefinition,
                    glanceId,
                )[stringPreferencesKey(BookEdgeResizeMode.STATE_KEY)]
            }.getOrNull()
            if (glanceValue != null) return BookEdgeResizeMode.fromStoredValue(glanceValue)
        }
        return runCatching { getBookEdgeResizeMode(appWidgetId) }
            .getOrDefault(BookEdgeResizeMode.DEFAULT)
    }

    private suspend fun readStoredBaseline(
        appWidgetId: Int,
        glanceId: androidx.glance.GlanceId?,
    ): Float? {
        if (glanceId != null) {
            val glanceValue = runCatching {
                getAppWidgetState<Preferences>(
                    applicationContext,
                    PreferencesGlanceStateDefinition,
                    glanceId,
                )[BookEdgeBaselineWidthKey]
            }.getOrNull()
            if (glanceValue != null && glanceValue.isFinite() && glanceValue > 0f) {
                return glanceValue
            }
        }
        return runCatching { getBookEdgeResizeBaseline(appWidgetId) }.getOrNull()
            ?.takeIf { it.isFinite() && it > 0f }
    }

    private fun isWidgetBound(appWidgetId: Int): Boolean = runCatching {
        val manager = AppWidgetManager.getInstance(applicationContext)
        manager.getAppWidgetIds(
            ComponentName(applicationContext, BookEdgeWidgetReceiver::class.java),
        ).contains(appWidgetId) || manager.getAppWidgetInfo(appWidgetId) != null
    }.getOrDefault(false)
}

@Composable
internal fun BookEdgeWidgetConfigScreen(
    initialMode: BookEdgeResizeMode,
    onSave: (BookEdgeResizeMode) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember(initialMode) { mutableStateOf(initialMode) }
    Column(modifier = modifier.fillMaxSize().padding(24.dp)) {
        Text("KOReader - Book edge", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose how this Book Edge widget behaves when you resize it. " +
                "This setting applies only to this widget instance; other widgets are unaffected.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(20.dp))
        Text("When resizing", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Keep aspect ratio: the whole book scales with the widget and keeps its shape.\n" +
                "Width only: matches the book's current height and scale, then only the width " +
                "changes when resized; cover art, ribbon and text sizes stay the same.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        FilterChipRow(
            options = listOf(
                BookEdgeResizeMode.KEEP_ASPECT_RATIO to "Keep aspect ratio",
                BookEdgeResizeMode.WIDTH_ONLY to "Width only",
            ),
            selected = selected,
            onSelected = { selected = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { onSave(selected) }) {
                Text("Save")
            }
            OutlinedButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    }
}
