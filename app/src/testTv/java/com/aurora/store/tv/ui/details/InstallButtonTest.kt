/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import com.aurora.store.data.model.AppState
import org.junit.Assert.assertEquals
import org.junit.Test

class InstallButtonTest {
    @Test
    fun queuedAndDownloadingAppsCanBeCancelled() {
        listOf(AppState.Queued, AppState.Downloading(40f, 1024, 60)).forEach { state ->
            assertEquals(InstallLabel.CANCEL, installButtonLabel(state))
            assertEquals(listOf("cancel"), actionsFor(state))
        }
    }

    @Test
    fun installationAndPreparationIgnoreRemoteClicks() {
        listOf(AppState.Installing(0f), AppState.Verifying, AppState.Purchasing).forEach { state ->
            assertEquals(InstallLabel.INSTALLING, installButtonLabel(state))
            assertEquals(emptyList<String>(), actionsFor(state))
        }
    }

    @Test
    fun installedAppOpens() {
        val state = AppState.Installed("1.0", 1)
        assertEquals(InstallLabel.OPEN, installButtonLabel(state))
        assertEquals(listOf("open"), actionsFor(state))
    }

    @Test
    fun updateUsesTheInstallPipeline() {
        assertEquals(InstallLabel.UPDATE, installButtonLabel(AppState.Updatable))
        assertEquals(listOf("install"), actionsFor(AppState.Updatable))
    }

    @Test
    fun notInstalledAndFailedAppsCanInstallOrRetry() {
        listOf(AppState.Unavailable, AppState.Error("Download failed")).forEach { state ->
            assertEquals(InstallLabel.INSTALL, installButtonLabel(state))
            assertEquals(listOf("install"), actionsFor(state))
        }
    }

    @Test
    fun loadingDoesNotStartADownload() {
        assertEquals(emptyList<String>(), actionsFor(AppState.Loading))
    }

    private fun actionsFor(state: AppState): List<String> =
        mutableListOf<String>().also { actions ->
            handleInstallButtonClick(
                state,
                onInstall = { actions.add("install") },
                onCancel = { actions.add("cancel") },
                onOpen = { actions.add("open") }
            )
        }
}
