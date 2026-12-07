/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.tv.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun remoteTraversesOriginalCategoriesAndOpensInstallation() {
        var destination: Destination? = null
        composeRule.setContent {
            Theme {
                SettingsScreen(onNavigateTo = {
                    destination = it
                }, onAccounts = {}, onAbout = {}, onDownloads = {})
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.onboarding_title_permissions))
            .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
            .performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithText(context.getString(R.string.title_installation)).assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle { assertEquals(Destination.InstallationPreference, destination) }
    }

    @Test
    fun touchCanOpenEveryUpstreamSettingsCategory() {
        var destination: Destination? = null
        composeRule.setContent {
            Theme {
                SettingsScreen(onNavigateTo = {
                    destination = it
                }, onAccounts = {}, onAbout = {}, onDownloads = {})
            }
        }
        listOf(
            R.string.title_installation to Destination.InstallationPreference,
            R.string.title_languages to Destination.LanguagePreference,
            R.string.pref_ui_title to Destination.UIPreference,
            R.string.title_notifications to Destination.NotificationPreference,
            R.string.pref_network_title to Destination.NetworkPreference,
            R.string.title_updates to Destination.UpdatesPreference,
            R.string.title_security to Destination.SecurityPreference
        ).forEach { (label, expected) ->
            composeRule.onNodeWithText(context.getString(label)).performScrollTo().performClick()
            composeRule.runOnIdle { assertEquals(expected, destination) }
        }
    }
}
