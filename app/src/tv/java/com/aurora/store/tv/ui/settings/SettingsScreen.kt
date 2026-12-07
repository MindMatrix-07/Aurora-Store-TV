/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.data.model.UpdateMode
import com.aurora.store.tv.viewmodel.SettingsViewModel
import kotlinx.coroutines.android.awaitFrame

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAccounts: () -> Unit,
    onAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingMode by rememberSaveable { mutableStateOf<String?>(null) }

    fun finishPermissionRequest() {
        viewModel.refresh()
        val requested = pendingMode?.let { name -> UpdateMode.entries.find { it.name == name } }
        pendingMode = null
        if (requested != null && !viewModel.setMode(requested)) {
            Toast.makeText(
                context,
                R.string.tv_settings_permission_required,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val systemLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { finishPermissionRequest() }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { finishPermissionRequest() }

    // No request is launched on entry or resume. These reads also catch changes made in Android Settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    fun openSystemSettings(vararg intents: Intent) {
        for (intent in intents) {
            try {
                systemLauncher.launch(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // OEM TV firmware often omits app-specific settings pages; try the general page.
            } catch (_: SecurityException) {
                // Some OEMs export only the general settings page.
            }
        }
        pendingMode = null
        Toast.makeText(context, R.string.tv_settings_unavailable, Toast.LENGTH_LONG).show()
    }

    fun openNotifications() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            )
        }
        openSystemSettings(
            intent,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openBatterySettings() {
        openSystemSettings(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                "package:${context.packageName}".toUri()
            ),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    SettingsContent(
        state = state,
        onBack = onBack,
        onAccounts = onAccounts,
        onAbout = onAbout,
        onMode = { mode ->
            if (!viewModel.setMode(mode)) {
                pendingMode = mode.name
                when (mode) {
                    UpdateMode.CHECK_AND_NOTIFY -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotifications()
                        }
                    }
                    UpdateMode.CHECK_AND_INSTALL -> openBatterySettings()
                    else -> pendingMode = null
                }
            }
        },
        onInterval = viewModel::setInterval,
        onUnmetered = viewModel::setUnmeteredOnly,
        onIdle = viewModel::setRequiresIdle,
        onBattery = viewModel::setBatteryNotLow,
        onAutoDelete = viewModel::setAutoDelete,
        onInstallPermission = {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    "package:${context.packageName}".toUri()
                )
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
            openSystemSettings(
                intent,
                Intent(Settings.ACTION_SECURITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
        },
        onBatteryPermission = { openBatterySettings() },
        onNotificationPermission = { openNotifications() }
    )
}

private enum class Choice { MODE, INTERVAL }

/** Stateless settings content allows remote interaction tests without real workers or permission prompts. */
@Composable
internal fun SettingsContent(
    state: SettingsState,
    onBack: () -> Unit,
    onAccounts: () -> Unit,
    onAbout: () -> Unit,
    onMode: (UpdateMode) -> Unit,
    onInterval: (Int) -> Unit,
    onUnmetered: (Boolean) -> Unit,
    onIdle: (Boolean) -> Unit,
    onBattery: (Boolean) -> Unit,
    onAutoDelete: (Boolean) -> Unit,
    onInstallPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onNotificationPermission: () -> Unit
) {
    var choice by rememberSaveable { mutableStateOf<Choice?>(null) }
    val modeFocus = remember { FocusRequester() }
    val intervalFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var returnToInterval by rememberSaveable { mutableStateOf(false) }
    val modeLabels = listOf(
        stringResource(R.string.tv_settings_mode_off),
        stringResource(R.string.tv_settings_mode_notify),
        stringResource(R.string.tv_settings_mode_install),
        stringResource(R.string.tv_settings_mode_check)
    )
    val intervalLabels = stringArrayResource(R.array.pref_updates_check_frequency_options).toList()

    BackHandler(onBack = onBack)
    LaunchedEffect(choice) {
        if (choice == null) {
            // A restored destination can have its list scrolled beyond the focus target.
            listState.scrollToItem(if (returnToInterval) 2 else 0)
            awaitFrame()
            if (returnToInterval) intervalFocus.requestFocus() else modeFocus.requestFocus()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(dimensionResource(R.dimen.tv_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.tv_settings_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = onBack) { Text(stringResource(R.string.tv_settings_back)) }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(8.dp)
        ) {
            item(key = "mode") {
                SettingRow(
                    title = stringResource(R.string.tv_settings_mode),
                    value = modeLabels[state.mode.ordinal],
                    modifier = Modifier.focusRequester(modeFocus),
                    onClick = {
                        returnToInterval = false
                        choice = Choice.MODE
                    }
                )
            }
            item(key = "mode-description") { Text(stringResource(R.string.tv_settings_mode_desc)) }
            item(key = "interval") {
                SettingRow(
                    title = stringResource(R.string.tv_settings_interval),
                    value = stringResource(R.string.tv_settings_hours, state.intervalHours),
                    modifier = Modifier.focusRequester(intervalFocus),
                    onClick = {
                        returnToInterval = true
                        choice = Choice.INTERVAL
                    }
                )
            }
            item(key = "restrictions-description") {
                Text(stringResource(R.string.tv_settings_restrictions_desc))
            }
            item(key = "unmetered") {
                ToggleRow(
                    stringResource(R.string.tv_settings_unmetered),
                    state.unmeteredOnly,
                    onUnmetered
                )
            }
            item(key = "idle") {
                ToggleRow(stringResource(R.string.tv_settings_idle), state.requiresIdle, onIdle)
            }
            item(key = "battery") {
                ToggleRow(
                    stringResource(R.string.tv_settings_battery),
                    state.batteryNotLow,
                    onBattery
                )
            }
            item(key = "delete") {
                ToggleRow(
                    stringResource(R.string.tv_settings_delete),
                    state.autoDelete,
                    onAutoDelete
                )
            }
            item(key = "permission-heading") {
                Text(
                    stringResource(R.string.tv_settings_permissions),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            item(key = "permission-description") {
                Text(stringResource(R.string.tv_settings_permission_desc))
            }
            item(key = "install-permission") {
                PermissionRow(
                    R.string.tv_settings_install_permission,
                    state.canInstall,
                    onInstallPermission
                )
            }
            item(key = "battery-permission") {
                PermissionRow(
                    R.string.tv_settings_battery_permission,
                    state.batteryExempt,
                    onBatteryPermission
                )
            }
            item(key = "notification-permission") {
                PermissionRow(
                    R.string.tv_settings_notification_permission,
                    state.notificationsEnabled,
                    onNotificationPermission
                )
            }
            item(key = "accounts") {
                Button(onClick = onAccounts, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.tv_settings_accounts))
                }
            }
            item(key = "about") {
                Button(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.tv_settings_about))
                }
            }
        }
    }

    when (choice) {
        Choice.MODE -> ChoiceDialog(
            title = stringResource(R.string.tv_settings_mode),
            labels = modeLabels,
            selectedIndex = state.mode.ordinal,
            onSelect = { index ->
                choice = null
                onMode(UpdateMode.entries[index])
            },
            onDismiss = { choice = null }
        )
        Choice.INTERVAL -> ChoiceDialog(
            title = stringResource(R.string.tv_settings_interval),
            labels = intervalLabels,
            selectedIndex = updateIntervalHours.indexOf(state.intervalHours),
            onSelect = { index ->
                choice = null
                onInterval(updateIntervalHours[index])
            },
            onDismiss = { choice = null }
        )
        null -> Unit
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val value = stringResource(if (checked) R.string.tv_settings_on else R.string.tv_settings_off)
    SettingRow(
        title = title,
        value = value,
        modifier = Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
            stateDescription = value
        },
        onClick = { onChange(!checked) }
    )
}

@Composable
private fun PermissionRow(titleId: Int, granted: Boolean, onClick: () -> Unit) {
    SettingRow(
        title = stringResource(titleId),
        value = stringResource(
            if (granted) R.string.tv_settings_granted else R.string.tv_settings_not_granted
        ),
        onClick = onClick
    )
}

@Composable
private fun SettingRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            pressedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            pressedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(
                BorderStroke(3.dp, MaterialTheme.colorScheme.border),
                shape = shape
            )
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialIndex = selectedIndex.coerceAtLeast(0)
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    itemsIndexed(labels) { index, label ->
                        Button(
                            onClick = { onSelect(index) },
                            modifier = Modifier.fillMaxWidth().then(
                                if (index ==
                                    initialIndex
                                ) {
                                    Modifier.focusRequester(focus)
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            Text(
                                if (index ==
                                    selectedIndex
                                ) {
                                    stringResource(R.string.tv_settings_selected, label)
                                } else {
                                    label
                                }
                            )
                        }
                    }
                }
                Button(onClick = onDismiss) { Text(stringResource(R.string.tv_settings_back)) }
            }
        }
        LaunchedEffect(Unit) {
            awaitFrame()
            focus.requestFocus()
        }
    }
}
