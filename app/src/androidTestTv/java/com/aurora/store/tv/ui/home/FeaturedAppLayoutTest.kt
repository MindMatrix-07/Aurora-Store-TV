/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.tv.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FeaturedAppLayoutTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun actionStaysAtTheSameHeightForShortAndLongTitlesAtDifferentFontScales() {
        val title = mutableStateOf("Disney+")
        val scale = mutableStateOf(1f)
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, scale.value)) {
                Theme {
                    Box(Modifier.width(960.dp)) {
                        FeaturedApp(
                            App(
                                packageName = "test.featured.app",
                                displayName = title.value,
                                developerName = "Publisher"
                            ),
                            {}
                        )
                    }
                }
            }
        }
        val label = InstrumentationRegistry.getInstrumentation().targetContext.getString(
            R.string.tv_view_app
        )
        for (fontScale in listOf(1f, 1.3f)) {
            composeRule.runOnIdle {
                scale.value = fontScale
                title.value = "Disney+"
            }
            val action = composeRule.onNodeWithText(label)
            action.assertHeightIsAtLeast(48.dp)
            val short = action.fetchSemanticsNode().boundsInRoot
            composeRule.runOnIdle { title.value = "Plex: Find Movies & TV Shows" }
            action.assertHeightIsAtLeast(48.dp)
            val long = action.fetchSemanticsNode().boundsInRoot
            assertEquals(short.top, long.top, 1f)
            assertEquals(short.height, long.height, 1f)
        }
    }
}
