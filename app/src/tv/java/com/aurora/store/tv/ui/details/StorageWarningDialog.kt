/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.aurora.store.R
import com.aurora.store.data.model.StorageRequirement

@Composable
fun StorageWarningDialog(requirement: StorageRequirement, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val required = Formatter.formatShortFileSize(context, requirement.required)
    val available = Formatter.formatShortFileSize(context, requirement.available)
    val description = requirement.appName?.let {
        stringResource(R.string.insufficient_storage_desc, it, required, available)
    } ?: pluralStringResource(
        R.plurals.insufficient_storage_desc_multiple,
        requirement.appCount,
        requirement.appCount,
        required,
        available
    )
    InstallErrorDialog(
        displayName = stringResource(R.string.insufficient_storage_title),
        iconUrl = null,
        error = description + "\n\n" + stringResource(
            R.string.insufficient_storage_hint,
            Formatter.formatShortFileSize(context, requirement.shortfall)
        ),
        extra = null,
        onDismiss = onDismiss
    )
}
