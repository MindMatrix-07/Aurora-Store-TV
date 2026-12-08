/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.compose.ui.preferences.security.SecurityPreferenceScreen
import com.aurora.store.tv.theme.Theme
import com.aurora.store.tv.ui.commons.rememberTvOnly
import com.aurora.store.util.Preferences
import com.aurora.store.util.TvAppPolicy
import org.junit.After
import org.junit.Rule
import org.junit.Test

class TvModeSwitchTest {
    @get:Rule val composeRule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val original = TvAppPolicy.enabled(context)

    @After fun restorePreference() {
        Preferences.getPrefs(context).edit().putBoolean(TvAppPolicy.KEY, original).commit()
    }

    @Test fun toggleUpdatesObserversInBothDirectionsWithoutLeavingTheScreen() {
        Preferences.getPrefs(context).edit().putBoolean(TvAppPolicy.KEY, false).commit()
        composeRule.setContent {
            Theme {
                Column {
                    Text(
                        if (rememberTvOnly()) "TV catalog selected" else "General catalog selected"
                    )
                    SecurityPreferenceScreen()
                }
            }
        }
        val toggle = composeRule.onNodeWithText(context.getString(R.string.tv_only_title))
        toggle.performClick()
        composeRule.onNodeWithText("TV catalog selected").assertIsDisplayed()
        toggle.performClick()
        composeRule.onNodeWithText("General catalog selected").assertIsDisplayed()
    }
}
