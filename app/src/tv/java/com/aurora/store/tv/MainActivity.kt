/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.getPackageName
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.composition.LocalUI
import com.aurora.store.compose.composition.UI
import com.aurora.store.compose.navigation.Screen as PhoneScreen
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.providers.NetworkProvider
import com.aurora.store.data.receiver.MigrationReceiver
import com.aurora.store.tv.navigation.Navigation
import com.aurora.store.tv.navigation.resolveStartDestination
import com.aurora.store.tv.theme.Theme
import com.aurora.store.util.Preferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var networkProvider: NetworkProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        MigrationReceiver.runMigrationsIfRequired(this)
        super.onCreate(savedInstanceState)

        val introCompleted = Preferences.getBoolean(this, Preferences.PREFERENCE_INTRO)
        val startDestination = resolveStartDestination(introCompleted = introCompleted)
        intent.setExtrasClassLoader(PhoneScreen::class.java.classLoader)
        val screen = IntentCompat.getParcelableExtra(
            intent,
            PhoneScreen.PARCEL_KEY,
            PhoneScreen::class.java
        )
        val initialPackageName = when {
            screen is PhoneScreen.AppDetails -> screen.packageName
            screen != null -> null
            // External VIEW links belong to DeepLinkConfirmActivity. Only its confirmed parcel
            // should open details here; do not introduce another URI entry point.
            intent.action == Intent.ACTION_VIEW -> null
            else -> intent.getPackageName()
        }?.takeIf { it.isNotBlank() }

        setContent {
            val networkStatus by networkProvider.status.collectAsStateWithLifecycle(
                initialValue = NetworkStatus.AVAILABLE
            )
            Theme {
                CompositionLocalProvider(
                    LocalUI provides UI.TV,
                    LocalNetworkStatus provides networkStatus
                ) {
                    Navigation(
                        startDestination = startDestination,
                        initialPackageName = initialPackageName
                    )
                }
            }
        }
    }
}
