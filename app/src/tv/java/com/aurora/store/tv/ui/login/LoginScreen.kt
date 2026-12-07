/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.login

import android.accounts.AccountManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.providers.AccountProvider
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.util.CertUtil.GOOGLE_ACCOUNT_TYPE
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.viewmodel.auth.AuthViewModel
import kotlinx.coroutines.android.awaitFrame

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onGoogleLogin: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val activity = LocalActivity.current
    val onLoggedInState by rememberUpdatedState(onLoggedIn)
    var choosingAccount by remember { mutableStateOf(false) }
    var chooserError by remember { mutableStateOf(false) }
    val canMicroGLogin = PackageUtil.hasSupportedMicroGVariant(context) &&
        Preferences.getBoolean(context, Preferences.PREFERENCE_MICROG_AUTH, true)
    val accountChooser = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        choosingAccount = false
        val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (!email.isNullOrBlank()) {
            viewModel.buildMicroGAuthData(email, null, activity, onError = {})
        }
    }

    LaunchedEffect(viewModel) { viewModel.checkSession() }

    // Navigate only once the session is verified. Mirrors SplashScreen.kt, which treats
    // Available/Verifying as transient loading states and advances only on Valid/SignedIn.
    LaunchedEffect(authState) {
        when (val state = authState) {
            AuthState.Valid, AuthState.SignedIn -> onLoggedInState()
            is AuthState.PendingAccountManager -> viewModel.buildMicroGAuthData(
                email = state.email,
                oldToken = state.token,
                activity = activity,
                onError = {}
            )
            else -> Unit
        }
    }

    // A button is only composed when not in a loading state; focus it once it (re)appears.
    val showsButton = authState is AuthState.Unavailable ||
        authState is AuthState.SignedOut ||
        authState is AuthState.Failed
    LaunchedEffect(showsButton) {
        if (showsButton) {
            // Wait a frame so the focus node is attached before requesting focus.
            awaitFrame()
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimensionResource(R.dimen.tv_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.spacing_large),
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.app_name))
        if (chooserError) Text(stringResource(R.string.failed_to_generate_session))

        when (val state = authState) {
            is AuthState.Init,
            is AuthState.PendingAccountManager,
            is AuthState.Valid,
            is AuthState.SignedIn,
            is AuthState.Fetching,
            is AuthState.Available,
            is AuthState.Verifying -> CircularProgressIndicator()
            is AuthState.Failed -> {
                Text(state.status)
                Button(
                    onClick = {
                        viewModel.authProvider.clearSessionRejections()
                        if (AccountProvider.isLoggedIn(context)) {
                            viewModel.retry()
                        } else {
                            viewModel.buildAnonymousAuthData()
                        }
                    },
                    modifier = Modifier.focusRequester(focusRequester)
                ) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            // Anonymous login remains available alongside the personal sign-in action below.
            else -> Button(
                onClick = { viewModel.buildAnonymousAuthData() },
                modifier = Modifier.focusRequester(focusRequester)
            ) {
                Text(stringResource(R.string.account_add_anonymous))
            }
        }

        if (showsButton) {
            if (authState is AuthState.Failed) {
                Button(onClick = {
                    viewModel.authProvider.clearSessionRejections()
                    viewModel.buildAnonymousAuthData()
                }) { Text(stringResource(R.string.account_add_anonymous)) }
            }
            Button(
                enabled = !choosingAccount,
                onClick = {
                    chooserError = false
                    viewModel.authProvider.clearSessionRejections()
                    if (canMicroGLogin) {
                        try {
                            choosingAccount = true
                            accountChooser.launch(
                                AccountManager.newChooseAccountIntent(
                                    null,
                                    null,
                                    arrayOf(GOOGLE_ACCOUNT_TYPE),
                                    null,
                                    null,
                                    null,
                                    null
                                )
                            )
                        } catch (_: Exception) {
                            choosingAccount = false
                            chooserError = true
                        }
                    } else {
                        onGoogleLogin()
                    }
                }
            ) { Text(stringResource(R.string.account_add_google)) }
        }
    }
}
