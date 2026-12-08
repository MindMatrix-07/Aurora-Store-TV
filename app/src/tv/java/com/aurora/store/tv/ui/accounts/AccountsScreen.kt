/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.accounts

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.tv.ui.commons.ActionIcon
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.tv.viewmodel.AccountAction
import com.aurora.store.tv.viewmodel.AccountConfirmation
import com.aurora.store.tv.viewmodel.AccountsError
import com.aurora.store.tv.viewmodel.AccountsViewModel
import com.aurora.store.tv.viewmodel.TvAccount
import com.aurora.store.util.RestartUtil
import kotlinx.coroutines.android.awaitFrame

/** Parent supplies a Google login route configured with addAccount=true. */
@Composable
fun AccountsScreen(onBack: () -> Unit, onGoogleLogin: () -> Unit) {
    val viewModel: AccountsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val backFocus = remember { FocusRequester() }
    val restartFocus = remember { FocusRequester() }
    val locked = state.busy || state.restartRequired

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.discoverDeviceAccounts() }
    BackHandler {
        when {
            state.confirmation != null -> viewModel.cancelConfirmation()
            !locked -> onBack()
        }
    }
    LaunchedEffect(locked, state.confirmation) {
        if (!locked && state.confirmation == null) {
            awaitFrame()
            runCatching { backFocus.requestFocus() }
        }
    }
    // A sticky state survives stop/start and configuration changes. Wait until reconciliation
    // has finished and the foreground Activity is resumed before rebuilding all singletons.
    LaunchedEffect(state.restartRequired, state.busy, state.error) {
        if (state.restartRequired && !state.busy && state.error == null) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                try {
                    RestartUtil.restart(context)
                } catch (_: Exception) {
                    viewModel.restartFailed()
                }
            }
        }
    }
    LaunchedEffect(state.restartRequired, state.busy) {
        if (state.restartRequired && !state.busy) {
            awaitFrame()
            runCatching { restartFocus.requestFocus() }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(dimensionResource(R.dimen.tv_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.tv_accounts_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
                if (!locked) {
                    ActionIcon(
                        R.drawable.ic_arrow_back,
                        stringResource(R.string.tv_accounts_back),
                        onBack,
                        Modifier.focusRequester(backFocus)
                    )
                }
            }
        }
        item(key = "status") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Choose the account used to browse and download apps.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (state.loading || state.busy) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.tv_accounts_working))
                }
                if (state.restartRequired) {
                    Text(stringResource(R.string.tv_accounts_restarting))
                    if (!state.busy) {
                        Button(
                            onClick = viewModel::prepareRestart,
                            modifier = Modifier.focusRequester(restartFocus)
                        ) { Text(stringResource(R.string.tv_accounts_restart)) }
                    }
                }
                state.error?.let { error ->
                    Text(
                        text = when (error) {
                            AccountsError.LOAD -> stringResource(R.string.tv_accounts_load_error)
                            AccountsError.ACTION -> stringResource(
                                R.string.tv_accounts_action_error
                            )
                            AccountsError.REFRESH -> stringResource(
                                R.string.tv_accounts_refresh_error,
                                state.refreshFailures
                            )
                            AccountsError.DEVICE -> stringResource(
                                R.string.tv_accounts_device_error
                            )
                            AccountsError.RESTART -> stringResource(
                                R.string.tv_accounts_restart_error
                            )
                        },
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    if (!locked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Button(onClick = viewModel::reload) {
                                Text(stringResource(R.string.tv_accounts_reload))
                            }
                            Button(onClick = viewModel::dismissError) {
                                Text(stringResource(R.string.tv_accounts_dismiss))
                            }
                        }
                    }
                }
                if (state.refreshed && state.refreshFailures == 0) {
                    Text(stringResource(R.string.tv_accounts_refreshed))
                }
                if (!state.loading && state.accounts.isEmpty()) {
                    Text(stringResource(R.string.tv_accounts_empty))
                }
            }
        }
        items(state.accounts, key = { "account:${it.id}" }) { account ->
            AccountRow(
                account = account,
                enabled = state.canAct,
                onDefault = { viewModel.requestDefault(account.id) },
                onRemove = { viewModel.requestRemoval(account.id) }
            )
        }
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(R.string.tv_accounts_add_title),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        enabled = state.canAct && state.accounts.isNotEmpty(),
                        onClick = { viewModel.refreshSessions(activity) }
                    ) { Text(stringResource(R.string.tv_accounts_refresh)) }
                    if (state.accounts.none { it.anonymous }) {
                        Button(enabled = state.canAct, onClick = viewModel::addAnonymous) {
                            Text(stringResource(R.string.tv_accounts_add_anonymous))
                        }
                    }
                    Button(enabled = state.canAct, onClick = onGoogleLogin) {
                        Text(stringResource(R.string.tv_accounts_add_google))
                    }
                }
                if (state.deviceSupported) {
                    Text(
                        stringResource(
                            if (state.deviceSupported) {
                                R.string.tv_accounts_device_hint
                            } else {
                                R.string.tv_accounts_device_unsupported
                            }
                        )
                    )
                }
                if (state.deviceSupported && state.availableDeviceEmails.isEmpty()) {
                    Text(stringResource(R.string.tv_accounts_no_device_accounts))
                }
            }
        }
        items(state.availableDeviceEmails, key = { "device:$it" }) { email ->
            Button(
                enabled = state.canAct,
                onClick = { viewModel.addDeviceAccount(email, activity) }
            ) { Text(stringResource(R.string.tv_accounts_add_device, email)) }
        }
        item(key = "signout") {
            Button(
                enabled = state.canAct && state.accounts.isNotEmpty(),
                onClick = viewModel::requestSignOutAll
            ) { Text(stringResource(R.string.tv_accounts_sign_out_all)) }
        }
    }

    state.confirmation?.let { confirmation ->
        ConfirmationDialog(
            confirmation = confirmation,
            onCancel = viewModel::cancelConfirmation,
            onConfirm = { viewModel.confirm(activity) }
        )
    }
}

@Composable
private fun AccountRow(
    account: TvAccount,
    enabled: Boolean,
    onDefault: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_account), null, Modifier.size(40.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(accountLabel(account), style = MaterialTheme.typography.titleMedium)
                if (!account.anonymous && !account.name.isNullOrBlank()) {
                    Text(account.email, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    if (account.active) {
                        stringResource(R.string.tv_accounts_active)
                    } else if (account.anonymous) {
                        "Anonymous session"
                    } else {
                        "Google account"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!account.active) {
                    Button(enabled = enabled, onClick = onDefault) {
                        Text(stringResource(R.string.tv_accounts_set_default))
                    }
                }
                Button(enabled = enabled, onClick = onRemove) {
                    Text(stringResource(R.string.tv_accounts_remove))
                }
            }
        }
    }
}

@Composable
private fun accountLabel(account: TvAccount): String = if (account.anonymous) {
    stringResource(R.string.tv_accounts_anonymous)
} else {
    account.name?.takeIf { it.isNotBlank() } ?: account.email
}

@Composable
private fun ConfirmationDialog(
    confirmation: AccountConfirmation,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val cancelFocus = remember { FocusRequester() }
    val label = confirmation.account?.let { accountLabel(it) }.orEmpty()
    val message = when (confirmation.action) {
        AccountAction.SET_DEFAULT -> stringResource(R.string.tv_accounts_confirm_default, label)
        AccountAction.REMOVE -> stringResource(
            if (confirmation.account?.active == true) {
                R.string.tv_accounts_confirm_remove_active
            } else {
                R.string.tv_accounts_confirm_remove
            },
            label
        )
        AccountAction.SIGN_OUT_ALL -> stringResource(R.string.tv_accounts_confirm_sign_out)
    }
    Dialog(onDismissRequest = onCancel) {
        Surface(shape = RoundedCornerShape(16.dp)) {
            Column(
                modifier = Modifier.width(560.dp).heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()).padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    stringResource(R.string.tv_accounts_confirm_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(message)
                // The first focus target is always the safe action, including after recreation.
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Button(onClick = onCancel, modifier = Modifier.focusRequester(cancelFocus)) {
                        Text(stringResource(R.string.tv_accounts_cancel))
                    }
                    Button(onClick = onConfirm) {
                        Text(stringResource(R.string.tv_accounts_confirm))
                    }
                }
            }
        }
    }
    LaunchedEffect(confirmation) {
        awaitFrame()
        runCatching { cancelFocus.requestFocus() }
    }
}
