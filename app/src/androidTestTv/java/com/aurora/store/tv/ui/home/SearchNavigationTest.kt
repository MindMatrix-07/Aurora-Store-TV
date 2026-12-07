/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aurora.store.tv.theme.Theme
import com.aurora.store.tv.ui.commons.Button
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchNavigationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun downLeavesSearchTextFieldAndSelectOpensResultOnce() {
        var opens = 0
        var hides = 0
        composeRule.setContent {
            val resultsFocus = remember { FocusRequester() }
            Theme {
                Column {
                    OutlinedTextField(
                        value = "spotify",
                        onValueChange = {},
                        singleLine = true,
                        modifier = Modifier.searchResultsNavigation(true, resultsFocus) { hides++ }
                    )
                    Column(Modifier.focusRequester(resultsFocus).focusGroup()) {
                        Button(onClick = { opens++ }) { Text("Spotify result") }
                    }
                }
            }
        }
        composeRule.onNodeWithText("spotify")
            .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
            .performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithText("Spotify result").assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        composeRule.runOnIdle {
            assertEquals(1, opens)
            assertEquals(1, hides)
        }
    }
}
