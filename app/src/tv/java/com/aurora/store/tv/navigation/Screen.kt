/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Destinations for TV navigation in Compose
 */
@Serializable
sealed class Screen : NavKey {

    @Serializable
    data object Onboarding : Screen()

    @Serializable
    data object Login : Screen()

    @Serializable
    data object Home : Screen()

    @Serializable
    data object Settings : Screen()

    @Serializable
    data class Preference(val page: PreferencePage) : Screen()

    @Serializable
    data object Downloads : Screen()

    @Serializable
    data object Accounts : Screen()

    @Serializable
    data object About : Screen()

    @Serializable
    data class GoogleLogin(val addAccount: Boolean = false) : Screen()

    @Serializable
    data class AppDetails(val packageName: String) : Screen()
}

@Serializable
enum class PreferencePage {
    PERMISSIONS,
    INSTALLATION,
    INSTALLER,
    LANGUAGES,
    UI,
    NOTIFICATIONS,
    NETWORK,
    UPDATES,
    SOURCE_FILTERS,
    SECURITY,
    DISPENSER,
    SPOOF_MANAGER
}
