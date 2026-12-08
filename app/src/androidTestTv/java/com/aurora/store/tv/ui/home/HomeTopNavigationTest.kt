/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.tv.theme.Theme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.android.awaitFrame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeTopNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val sectionSelections = mutableListOf<HomeSection>()
    private var settingsActivations = 0
    private var lastHeaderFocus: String? = null

    @Before
    fun setUp() {
        composeRule.setContent {
            var section by remember { mutableStateOf(HomeSection.APPS) }
            val tabFocus = remember { HomeSection.entries.associateWith { FocusRequester() } }
            val settingsFocus = remember { FocusRequester() }

            Theme {
                HomeTopNavigation(
                    section = section,
                    tabFocus = tabFocus,
                    settingsFocus = settingsFocus,
                    onHeaderFocus = { lastHeaderFocus = it },
                    onSection = {
                        // This is the boundary at which the parent can start loading a section.
                        sectionSelections += it
                        section = it
                    },
                    onSettings = { settingsActivations++ }
                )
            }

            LaunchedEffect(Unit) {
                awaitFrame()
                tabFocus.getValue(HomeSection.APPS).requestFocus()
            }
        }

        tab(HomeSection.APPS).assertIsDisplayed().assertIsFocused()
        assertSelected(HomeSection.APPS)
        assertCallbacks()
    }

    @Test
    fun rightMovesFocusToGamesAndOnlyCenterChangesSelection() {
        tab(HomeSection.APPS).performKeyInput { pressKey(Key.DirectionRight) }

        tab(HomeSection.GAMES).assertIsDisplayed().assertIsFocused().assertIsNotSelected()
        assertSelected(HomeSection.APPS)
        assertCallbacks()
        composeRule.runOnIdle {
            assertThat(lastHeaderFocus).isEqualTo(HomeSection.GAMES.name)
        }

        tab(HomeSection.GAMES).performKeyInput { pressKey(Key.DirectionCenter) }

        tab(HomeSection.GAMES).assertIsFocused()
        assertSelected(HomeSection.GAMES)
        assertCallbacks(HomeSection.GAMES)
    }

    @Test
    fun rightTraversesGamesAndUpdatesAndCenterOnSettingsOnlyOpensSettings() {
        tab(HomeSection.APPS).performKeyInput { pressKey(Key.DirectionRight) }
        tab(HomeSection.GAMES).assertIsDisplayed().assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionRight) }
        tab(HomeSection.UPDATES).assertIsDisplayed().assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.onNodeWithContentDescription(context.getString(R.string.tv_settings_accounts))
            .assertIsFocused().performKeyInput { pressKey(Key.DirectionRight) }
        settings().assertIsDisplayed().assertIsFocused()
        assertSelected(HomeSection.APPS)
        assertCallbacks()
        composeRule.runOnIdle {
            assertThat(lastHeaderFocus).isEqualTo("settings")
        }

        settings().performKeyInput { pressKey(Key.DirectionCenter) }

        assertSelected(HomeSection.APPS)
        assertCallbacks(settingsCount = 1)
        settings().assertIsFocused().performKeyInput { pressKey(Key.DirectionLeft) }
        composeRule.onNodeWithContentDescription(context.getString(R.string.tv_settings_accounts))
            .assertIsFocused().performKeyInput { pressKey(Key.DirectionLeft) }
        tab(HomeSection.UPDATES).assertIsFocused()
        assertCallbacks(settingsCount = 1)
    }

    @Test
    fun leftReachesSearchAndCenterSelectsItThenRightReturnsToApps() {
        tab(HomeSection.APPS).performKeyInput { pressKey(Key.DirectionLeft) }

        tab(HomeSection.SEARCH).assertIsDisplayed().assertIsFocused().assertIsNotSelected()
        assertSelected(HomeSection.APPS)
        assertCallbacks()
        composeRule.runOnIdle {
            assertThat(lastHeaderFocus).isEqualTo(HomeSection.SEARCH.name)
        }

        tab(HomeSection.SEARCH).performKeyInput { pressKey(Key.DirectionCenter) }
        assertSelected(HomeSection.SEARCH)
        assertCallbacks(HomeSection.SEARCH)

        tab(HomeSection.SEARCH).performKeyInput { pressKey(Key.DirectionRight) }
        tab(HomeSection.APPS).assertIsDisplayed().assertIsFocused().assertIsNotSelected()
        assertSelected(HomeSection.SEARCH)
        assertCallbacks(HomeSection.SEARCH)

        tab(HomeSection.APPS).performKeyInput { pressKey(Key.DirectionCenter) }
        assertSelected(HomeSection.APPS)
        assertCallbacks(HomeSection.SEARCH, HomeSection.APPS)
    }

    private fun tab(section: HomeSection) =
        composeRule.onNodeWithText(context.getString(section.title))

    private fun settings() =
        composeRule.onNodeWithContentDescription(context.getString(R.string.title_settings))

    private fun assertSelected(selected: HomeSection) {
        HomeSection.entries.forEach { section ->
            if (section == selected) {
                tab(section).assertIsSelected()
            } else {
                tab(section).assertIsNotSelected()
            }
        }
    }

    private fun assertCallbacks(vararg sections: HomeSection, settingsCount: Int = 0) {
        composeRule.runOnIdle {
            assertThat(sectionSelections).containsExactlyElementsIn(sections.toList()).inOrder()
            assertThat(settingsActivations).isEqualTo(settingsCount)
        }
    }
}
