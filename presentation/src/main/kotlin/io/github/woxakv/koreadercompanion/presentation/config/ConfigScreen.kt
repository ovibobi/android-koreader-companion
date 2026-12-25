package io.github.woxakv.koreadercompanion.presentation.config

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.woxakv.koreadercompanion.designsystem.components.FilterChipRow
import io.github.woxakv.koreadercompanion.domain.model.WidgetTapAction
import io.github.woxakv.koreadercompanion.domain.repository.StorageTarget
import io.github.woxakv.koreadercompanion.presentation.navigation.StorageGrantUiState
import io.github.woxakv.koreadercompanion.presentation.onboarding.KOREADER_FOLDER_HINT_URI
import io.github.woxakv.koreadercompanion.presentation.onboarding.MIHON_FOLDER_HINT_URI
import io.github.woxakv.koreadercompanion.presentation.onboarding.STORAGE_ROOT_HINT_URI
import io.github.woxakv.koreadercompanion.presentation.onboarding.StorageGrantSection

@Composable
fun ConfigScreen(
    state: StorageGrantUiState,
    widgetTapAction: WidgetTapAction,
    onTreeSelected: (StorageTarget, String) -> Unit,
    onRevoke: (StorageTarget) -> Unit,
    onWidgetTapActionSelected: (WidgetTapAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Config-only, not part of StorageGrantUiState: battery-optimization
    // exemption isn't a storage grant and isn't shared with Onboarding (see
    // plan 015's near-duplicate-screens rationale in ConfigViewModel.kt).
    // Checked directly from the platform here rather than threaded through
    // ConfigViewModel, matching how FolderPickerButton/KoreaderLauncher
    // already do platform-tied work (Context/Intent) straight in the
    // presentation layer rather than behind a domain use case.
    var batteryOptimizationExempt by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryOptimizationExempt = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Storage access", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(24.dp))
        StorageGrantSection(
            index = 1,
            target = StorageTarget.KOREADER,
            name = "koreader",
            qualifierSuffix = null,
            granted = state.grants[StorageTarget.KOREADER] == true,
            hintUri = KOREADER_FOLDER_HINT_URI,
            onTreeSelected = onTreeSelected,
            onRevoke = onRevoke,
        )

        Spacer(Modifier.height(24.dp))
        StorageGrantSection(
            index = 2,
            target = StorageTarget.BOOKS,
            name = "Books",
            qualifierSuffix = null,
            granted = state.grants[StorageTarget.BOOKS] == true,
            hintUri = STORAGE_ROOT_HINT_URI,
            onTreeSelected = onTreeSelected,
            onRevoke = onRevoke,
        )

        Spacer(Modifier.height(24.dp))
        StorageGrantSection(
            index = 3,
            target = StorageTarget.MIHON,
            name = "Mihon",
            qualifierSuffix = null,
            granted = state.grants[StorageTarget.MIHON] == true,
            hintUri = MIHON_FOLDER_HINT_URI,
            onTreeSelected = onTreeSelected,
            onRevoke = onRevoke,
        )
        if (state.grants[StorageTarget.MIHON] == true && state.mihonGrantNarrow) {
            Spacer(Modifier.height(8.dp))
            Text("Re-grant the Mihon folder to also show manga cover art.", style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(24.dp))
        Column {
            Text("4. Widget tap", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "When tapping a widget's book: open KOReader directly, or open " +
                    "the book file and let Android choose an app. If KOReader isn't " +
                    "installed, open KOReader falls back to opening the file.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            FilterChipRow(
                options = listOf(
                    WidgetTapAction.OPEN_KOREADER to "Open KOReader",
                    WidgetTapAction.OPEN_FILE to "Open the file",
                ),
                selected = widgetTapAction,
                onSelected = onWidgetTapActionSelected,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!batteryOptimizationExempt) {
            Spacer(Modifier.height(24.dp))
            Column {
                Text("5. Background refresh", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Allow this app to run in the background so the widget keeps " +
                        "updating reliably, even when it isn't open.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    context.startActivity(requestIgnoreBatteryOptimizationsIntent(context))
                }) {
                    Text("Allow background refresh")
                }
            }
        }

        state.error?.let { error ->
            Spacer(Modifier.height(16.dp))
            Text(error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
