/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.login

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.data.model.AuthState
import com.aurora.store.data.providers.AccountProvider
import com.aurora.store.viewmodel.auth.AuthViewModel
import kotlinx.coroutines.android.awaitFrame

@Composable
fun LoginScreen(onLoggedIn: () -> Unit, viewModel: AuthViewModel = hiltViewModel()) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val activity = LocalActivity.current
    val onLoggedInState by rememberUpdatedState(onLoggedIn)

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
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.app_name))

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
            // New TV sessions use anonymous login; saved sessions are checked above.
            else -> Button(
                onClick = { viewModel.buildAnonymousAuthData() },
                modifier = Modifier.focusRequester(focusRequester)
            ) {
                Text(stringResource(R.string.account_add_anonymous))
            }
        }
    }
}
