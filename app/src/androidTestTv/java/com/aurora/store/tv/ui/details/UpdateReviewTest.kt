/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.tv.theme.Theme
import com.aurora.store.tv.ui.commons.Button
import com.aurora.store.util.Preferences
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateReviewTest {
    @get:Rule val composeRule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val keys =
        listOf(
            Preferences.PREFERENCE_UPDATES_WARN_PERMISSIONS,
            Preferences.PREFERENCE_UPDATES_WARN_TRACKERS
        )
    private lateinit var previous: List<Boolean?>

    @Before fun setUp() {
        val prefs = Preferences.getPrefs(context)
        previous = keys.map { if (prefs.contains(it)) prefs.getBoolean(it, false) else null }
        prefs.edit().putBoolean(keys[0], true).putBoolean(keys[1], false).commit()
    }

    @After fun restore() {
        val editor = Preferences.getPrefs(context).edit()
        keys.forEachIndexed { index, key ->
            val value = previous[index]
            if (value == null) editor.remove(key) else editor.putBoolean(key, value)
        }
        editor.commit()
    }

    @Test fun declinedPermissionCannotEnqueueAndNextAttemptCanBeApproved() {
        var enqueued = 0
        composeRule.setContent {
            Theme {
                val review = rememberUpdateReview { _, _ -> emptyList() }
                Button(onClick = {
                    review(
                        listOf(
                            UpdateReviewTarget("example.app", listOf("android.permission.CAMERA"))
                        )
                    ) {
                        enqueued++
                    }
                }) { Text("Review update") }
            }
        }
        composeRule.onNodeWithText("Review update").performClick()
        composeRule.onNodeWithText(context.getString(R.string.action_cancel)).performClick()
        composeRule.runOnIdle { assertEquals(0, enqueued) }
        composeRule.onNodeWithText("Review update").performClick()
        composeRule.onNodeWithText(context.getString(R.string.action_update_anyway)).performClick()
        composeRule.runOnIdle { assertEquals(1, enqueued) }
    }
}
