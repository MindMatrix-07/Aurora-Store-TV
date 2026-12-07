/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.data.model.AppState
import com.aurora.store.tv.ui.commons.Button

@Composable
fun InstallButton(
    state: AppState,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    canInstall: Boolean = true
) {
    val label = installButtonLabel(state)
    val text = when (label) {
        InstallLabel.INSTALL -> stringResource(R.string.action_install)
        InstallLabel.CANCEL -> stringResource(R.string.action_cancel)
        InstallLabel.INSTALLING -> stringResource(R.string.action_installing)
        InstallLabel.OPEN -> stringResource(R.string.action_open)
        InstallLabel.UPDATE -> stringResource(R.string.action_update)
    }
    Button(
        onClick = {
            handleInstallButtonClick(state, onInstall, onCancel, onOpen)
        },
        modifier = modifier,
        enabled = state !is AppState.Loading &&
            (
                label == InstallLabel.OPEN ||
                    label == InstallLabel.CANCEL ||
                    label == InstallLabel.INSTALLING ||
                    canInstall
                )
    ) { Text(text) }
}
