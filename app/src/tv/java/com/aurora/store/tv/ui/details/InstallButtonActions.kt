/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import com.aurora.store.data.model.AppState

enum class InstallLabel { INSTALL, CANCEL, INSTALLING, OPEN, UPDATE }

fun installButtonLabel(state: AppState): InstallLabel = when (state) {
    is AppState.Installed -> InstallLabel.OPEN
    is AppState.Updatable -> InstallLabel.UPDATE
    is AppState.Installing, is AppState.Verifying, is AppState.Purchasing -> InstallLabel.INSTALLING
    is AppState.Downloading, is AppState.Queued -> InstallLabel.CANCEL
    else -> InstallLabel.INSTALL
}

internal fun handleInstallButtonClick(
    state: AppState,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit
) {
    if (state is AppState.Loading) return
    when (installButtonLabel(state)) {
        InstallLabel.CANCEL -> onCancel()
        InstallLabel.OPEN -> onOpen()
        // These stages cannot be interrupted or restarted by a remote click.
        InstallLabel.INSTALLING -> Unit
        else -> onInstall()
    }
}
