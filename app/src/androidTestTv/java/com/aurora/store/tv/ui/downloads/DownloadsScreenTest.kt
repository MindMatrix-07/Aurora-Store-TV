/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.downloads

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.data.model.DownloadStatus
import com.aurora.store.data.room.download.Download
import com.aurora.store.tv.theme.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadsScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun liveStatusSwitchesFromCancelToRetryAndTouchInvokesCorrectAction() {
        var download by mutableStateOf(
            Download(
                packageName = "example.app", versionCode = 1, offerType = 0, isInstalled = false,
                displayName = "Example app", iconURL = "", size = 1024, id = 1,
                status = DownloadStatus.DOWNLOADING, progress = 42, speed = 100, timeRemaining = 1,
                totalFiles = 1,
                downloadedFiles = 0,
                fileList = emptyList(),
                sharedLibs = emptyList()
            )
        )
        var cancellations = 0
        var retries = 0
        composeRule.setContent {
            Theme {
                DownloadsContent(
                    downloads = listOf(download),
                    onBack = {},
                    onAppClick = {},
                    onCancel = { cancellations++ },
                    onRetry = { retries++ },
                    onInstall = {},
                    onClearFinished = {}
                )
            }
        }
        composeRule.onNodeWithText("42%", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_cancel)).performTouchInput {
            click()
        }
        composeRule.runOnIdle {
            assertEquals(1, cancellations)
            download = download.copy(status = DownloadStatus.FAILED)
        }
        composeRule.onNodeWithText(context.getString(R.string.action_retry)).performTouchInput {
            click()
        }
        composeRule.runOnIdle { assertEquals(1, retries) }
    }
}
