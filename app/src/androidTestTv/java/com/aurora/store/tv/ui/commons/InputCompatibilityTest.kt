/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.commons

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aurora.store.tv.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InputCompatibilityTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun wideButtonKeepsBoundsOnFocusAndAcceptsRealPointerTap() {
        var clicks = 0
        composeRule.setContent {
            Theme {
                Button(onClick = {
                    clicks++
                }, modifier = Modifier.fillMaxWidth()) { Text("Finish") }
            }
        }
        val action = composeRule.onNodeWithText("Finish")
        val before = action.fetchSemanticsNode().boundsInRoot
        action.performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        composeRule.waitForIdle()
        assertEquals(before, action.fetchSemanticsNode().boundsInRoot)
        action.performTouchInput { click() }
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }
}
