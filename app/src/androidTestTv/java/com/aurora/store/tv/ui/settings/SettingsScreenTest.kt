/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aurora.store.R
import com.aurora.store.data.model.UpdateMode
import com.aurora.store.tv.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var state by mutableStateOf(
        SettingsState(mode = UpdateMode.DISABLED, intervalHours = 5)
    )
    private var backCount = 0
    private var accountCount = 0
    private var aboutCount = 0
    private var permissionCount = 0
    private var modeChanges = 0
    private var intervalChanges = 0

    @Before
    fun setUp() {
        composeRule.setContent {
            Theme {
                SettingsContent(
                    state = state,
                    onBack = { backCount++ },
                    onAccounts = { accountCount++ },
                    onAbout = { aboutCount++ },
                    onMode = {
                        state = state.copy(mode = it)
                        modeChanges++
                    },
                    onInterval = {
                        state = state.copy(intervalHours = it)
                        intervalChanges++
                    },
                    onUnmetered = { state = state.copy(unmeteredOnly = it) },
                    onIdle = { state = state.copy(requiresIdle = it) },
                    onBattery = { state = state.copy(batteryNotLow = it) },
                    onAutoDelete = { state = state.copy(autoDelete = it) },
                    onInstallPermission = { permissionCount++ },
                    onBatteryPermission = { permissionCount++ },
                    onNotificationPermission = { permissionCount++ }
                )
            }
        }
    }

    @Test
    fun remoteCanChooseCheckOnlyAndFocusReturnsToMode() {
        row(R.string.tv_settings_mode).assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.onNodeWithText(selected(R.string.tv_settings_mode_off)).assertIsFocused()
            .performKeyInput {
                repeat(3) { pressKey(Key.DirectionDown) }
                pressKey(Key.DirectionCenter)
            }
        row(R.string.tv_settings_mode).assertIsFocused()
        composeRule.runOnIdle {
            assertEquals(UpdateMode.CHECK_ONLY, state.mode)
            assertEquals(1, modeChanges)
        }
    }

    @Test
    fun backDismissesChooserWithoutChangingSavedModeOrLeavingSettings() {
        row(R.string.tv_settings_mode).performKeyInput { pressKey(Key.DirectionCenter) }
        pressBack()
        row(R.string.tv_settings_mode).assertIsFocused()
        composeRule.runOnIdle {
            assertEquals(0, modeChanges)
            assertEquals(0, backCount)
        }
        pressBack()
        composeRule.runOnIdle { assertEquals(1, backCount) }
    }

    @Test
    fun customIntervalIsUntouchedOnCancelAndRemoteCanPickNewPreset() {
        row(R.string.tv_settings_mode).performKeyInput { pressKey(Key.DirectionDown) }
        row(R.string.tv_settings_interval).assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        pressBack()
        row(R.string.tv_settings_interval).assertIsFocused()
        composeRule.runOnIdle {
            assertEquals(5, state.intervalHours)
            assertEquals(0, intervalChanges)
        }
        row(R.string.tv_settings_interval).performKeyInput { pressKey(Key.DirectionCenter) }
        row(R.string.pref_updates_check_frequency_3h).assertIsFocused()
            .performKeyInput {
                pressKey(Key.DirectionDown)
                pressKey(Key.DirectionCenter)
            }
        row(R.string.tv_settings_interval).assertIsFocused()
        composeRule.runOnIdle {
            assertEquals(6, state.intervalHours)
            assertEquals(1, intervalChanges)
        }
    }

    @Test
    fun remoteCanEditRestrictionsWhileUpdatesAreOff() {
        row(R.string.tv_settings_mode).performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionCenter)
        }
        row(R.string.tv_settings_unmetered).assertIsFocused()
        composeRule.runOnIdle {
            assertFalse(state.unmeteredOnly)
            assertEquals(UpdateMode.DISABLED, state.mode)
        }
    }

    @Test
    fun lazyListReachesParentLinksAndPermissionsRequireIntentionalAction() {
        composeRule.runOnIdle { assertEquals(0, permissionCount) }
        activateRow(R.string.tv_settings_accounts)
        activateRow(R.string.tv_settings_about)
        activateRow(R.string.tv_settings_install_permission)
        composeRule.runOnIdle {
            assertEquals(1, accountCount)
            assertEquals(1, aboutCount)
            assertEquals(1, permissionCount)
        }
    }

    @Test
    fun externalStateChangeUpdatesVisibleValues() {
        composeRule.runOnIdle { state = state.copy(mode = UpdateMode.CHECK_ONLY) }
        row(R.string.tv_settings_mode_check).assertExists()
        composeRule.runOnIdle { assertEquals(0, modeChanges) }
    }

    private fun row(id: Int) = composeRule.onNodeWithText(context.getString(id))

    private fun selected(id: Int) =
        context.getString(R.string.tv_settings_selected, context.getString(id))

    private fun activateRow(id: Int) {
        row(id).performScrollTo()
            .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
            .performKeyInput { pressKey(Key.DirectionCenter) }
    }
}
