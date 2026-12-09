/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.navigation

import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.aurora.store.AuroraApp
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.commons.PermissionRationaleScreen
import com.aurora.store.compose.ui.dispenser.DispenserScreen
import com.aurora.store.compose.ui.preferences.NotificationPreferenceScreen
import com.aurora.store.compose.ui.preferences.UIPreferenceScreen
import com.aurora.store.compose.ui.preferences.installation.InstallationPreferenceScreen
import com.aurora.store.compose.ui.preferences.installation.InstallerScreen
import com.aurora.store.compose.ui.preferences.language.LanguagePreferenceScreen
import com.aurora.store.compose.ui.preferences.network.NetworkPreferenceScreen
import com.aurora.store.compose.ui.preferences.security.SecurityPreferenceScreen
import com.aurora.store.compose.ui.preferences.updates.SourceFiltersScreen
import com.aurora.store.compose.ui.preferences.updates.UpdatesPreferenceScreen
import com.aurora.store.compose.ui.spoof.SpoofScreen
import com.aurora.store.data.event.AuthEvent
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.tv.ui.accounts.AccountsScreen
import com.aurora.store.tv.ui.details.AppDetailsScreen
import com.aurora.store.tv.ui.downloads.DownloadsScreen
import com.aurora.store.tv.ui.home.AboutSection
import com.aurora.store.tv.ui.home.HomeScreen
import com.aurora.store.tv.ui.login.GoogleLoginScreen
import com.aurora.store.tv.ui.login.LoginScreen
import com.aurora.store.tv.ui.onboarding.OnboardingScreen
import com.aurora.store.tv.ui.settings.SettingsScreen
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TvNavigationEntryPoint {
    fun authProvider(): AuthProvider
}

/**
 * Navigation display for TV screens.
 * Mirrors the phone [NavDisplay] call shape from NavDisplay.kt.
 */
@Composable
fun Navigation(startDestination: Screen, initialPackageName: String? = null) {
    val backStack = rememberNavBackStack(startDestination)
    var pendingPackageName by rememberSaveable {
        mutableStateOf(initialPackageName?.takeIf { it.isNotBlank() })
    }
    val context = LocalContext.current

    fun navigateTo(destination: Screen) {
        if (backStack.lastOrNull() != destination) backStack.add(destination)
    }

    fun navigatePreference(destination: Destination) {
        val page = when (destination) {
            is Destination.PermissionRationale -> PreferencePage.PERMISSIONS
            Destination.InstallationPreference -> PreferencePage.INSTALLATION
            Destination.Installer -> PreferencePage.INSTALLER
            Destination.LanguagePreference -> PreferencePage.LANGUAGES
            Destination.UIPreference -> PreferencePage.UI
            Destination.NotificationPreference -> PreferencePage.NOTIFICATIONS
            Destination.NetworkPreference -> PreferencePage.NETWORK
            Destination.UpdatesPreference -> PreferencePage.UPDATES
            Destination.SourceFilters -> PreferencePage.SOURCE_FILTERS
            Destination.SecurityPreference -> PreferencePage.SECURITY
            Destination.Dispenser -> PreferencePage.DISPENSER
            Destination.Spoof -> PreferencePage.SPOOF_MANAGER
            is Destination.Splash -> {
                backStack.clear()
                backStack.add(Screen.Login)
                return
            }
            else -> return
        }
        navigateTo(Screen.Preference(page))
    }

    fun showHomeAfterLogin() {
        backStack.clear()
        backStack.add(Screen.Home)
        pendingPackageName?.let { backStack.add(Screen.AppDetails(it)) }
        pendingPackageName = null
    }

    // Send the user back to Login whenever a ViewModel reports the saved Play token was rejected
    // (e.g. a 401 while loading app details). Login doubles as the splash: it re-validates against
    // Play and rebuilds the auth bundle, then auto-advances to Home. Mirrors the phone NavDisplay.
    LaunchedEffect(Unit) {
        AuroraApp.events.authEvent.collect { event ->
            if (event is AuthEvent.SessionExpired) {
                // The login ViewModel already owns revalidation while this route is visible.
                if (backStack.lastOrNull() is Screen.Login ||
                    backStack.lastOrNull() is Screen.GoogleLogin ||
                    backStack.lastOrNull() is Screen.Onboarding
                ) {
                    return@collect
                }
                (backStack.lastOrNull() as? Screen.AppDetails)?.let {
                    pendingPackageName = it.packageName
                }
                EntryPointAccessors.fromApplication(context, TvNavigationEntryPoint::class.java)
                    .authProvider().recordSessionRejection()
                backStack.clear()
                backStack.add(Screen.Login)
            }
        }
    }

    NavDisplay(
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = {
            slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                initialOffsetX = { it }
            ) togetherWith slideOutHorizontally(targetOffsetX = { -it })
        },
        popTransitionSpec = {
            slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                initialOffsetX = { -it }
            ) togetherWith slideOutHorizontally(targetOffsetX = { it })
        },
        predictivePopTransitionSpec = {
            slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                initialOffsetX = { -it }
            ) togetherWith slideOutHorizontally(targetOffsetX = { it })
        },
        entryProvider = entryProvider {
            entry<Screen.Onboarding> {
                OnboardingScreen(
                    onFinished = {
                        backStack.clear()
                        backStack.add(Screen.Login)
                    }
                )
            }

            entry<Screen.Login> {
                LoginScreen(
                    onGoogleLogin = { navigateTo(Screen.GoogleLogin()) },
                    onLoggedIn = {
                        // A repeated auth emission must not reset navigation or push twice.
                        if (backStack.lastOrNull() is Screen.Login) {
                            showHomeAfterLogin()
                        }
                    }
                )
            }

            entry<Screen.Home> {
                HomeScreen(
                    onSettings = { navigateTo(Screen.Settings) },
                    onAccounts = { navigateTo(Screen.Accounts) },
                    onAppClick = { pkg ->
                        val destination = Screen.AppDetails(pkg)
                        if (backStack.lastOrNull() != destination) backStack.add(destination)
                    }
                )
            }

            entry<Screen.AppDetails> { key ->
                AppDetailsScreen(
                    packageName = key.packageName,
                    onBack = { backStack.removeLastOrNull() },
                    onDownloads = { navigateTo(Screen.Downloads) }
                )
            }

            entry<Screen.Settings> {
                SettingsScreen(
                    onNavigateTo = ::navigatePreference,
                    onDownloads = { navigateTo(Screen.Downloads) },
                    onAccounts = { navigateTo(Screen.Accounts) },
                    onAbout = { navigateTo(Screen.About) }
                )
            }

            entry<Screen.Preference> { key ->
                when (key.page) {
                    PreferencePage.PERMISSIONS -> PermissionRationaleScreen(
                        requiredPermissions = PermissionType.entries.toSet()
                    )
                    PreferencePage.INSTALLATION -> InstallationPreferenceScreen(
                        ::navigatePreference
                    )
                    PreferencePage.INSTALLER -> InstallerScreen()
                    PreferencePage.LANGUAGES -> LanguagePreferenceScreen(
                        onNavigateTo = ::navigatePreference
                    )
                    PreferencePage.UI -> UIPreferenceScreen()
                    PreferencePage.NOTIFICATIONS -> NotificationPreferenceScreen()
                    PreferencePage.NETWORK -> NetworkPreferenceScreen(::navigatePreference)
                    PreferencePage.UPDATES -> UpdatesPreferenceScreen(
                        onNavigateTo = ::navigatePreference
                    )
                    PreferencePage.SOURCE_FILTERS -> SourceFiltersScreen()
                    PreferencePage.SECURITY -> SecurityPreferenceScreen()
                    PreferencePage.DISPENSER -> DispenserScreen()
                    PreferencePage.SPOOF_MANAGER -> SpoofScreen(onNavigateTo = ::navigatePreference)
                }
            }

            entry<Screen.Downloads> {
                DownloadsScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onAppClick = { navigateTo(Screen.AppDetails(it)) }
                )
            }

            entry<Screen.Accounts> {
                AccountsScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onGoogleLogin = { navigateTo(Screen.GoogleLogin(addAccount = true)) }
                )
            }

            entry<Screen.GoogleLogin> { key ->
                GoogleLoginScreen(
                    addAccount = key.addAccount,
                    onBack = { backStack.removeLastOrNull() },
                    onComplete = {
                        if (backStack.lastOrNull() == key) {
                            if (key.addAccount) {
                                backStack.removeLastOrNull()
                            } else {
                                showHomeAfterLogin()
                            }
                        }
                    }
                )
            }

            entry<Screen.About> {
                AboutSection(onBack = { backStack.removeLastOrNull() })
            }
        }
    )
}
