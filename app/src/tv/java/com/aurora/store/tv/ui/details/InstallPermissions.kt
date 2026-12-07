/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.aurora.store.R
import com.aurora.store.compose.composable.PermissionList
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.providers.PermissionProvider
import com.aurora.store.tv.ui.commons.Button

/** Gate both details and bulk updates on the same installation prerequisites as the phone UI. */
@Composable
internal fun rememberInstallWithPermissions(): (Boolean, () -> Unit) -> Unit {
    val context = LocalContext.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var needsObb by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    fun permitted(obb: Boolean): Boolean =
        PermissionProvider.isGranted(context, PermissionType.INSTALL_UNKNOWN_APPS) &&
            (!obb || PermissionProvider.isGranted(context, PermissionType.STORAGE_MANAGER))

    if (pendingAction != null) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
        val permissions = remember(needsObb, refresh) {
            PermissionProvider.getAllKnownPermissions(context).filter {
                it.type == PermissionType.INSTALL_UNKNOWN_APPS ||
                    (
                        needsObb &&
                            it.type in setOf(
                                PermissionType.STORAGE_MANAGER,
                                PermissionType.EXTERNAL_STORAGE
                            )
                        )
            }
        }
        Dialog(onDismissRequest = { pendingAction = null }) {
            Surface(Modifier.width(dimensionResource(R.dimen.tv_dialog_width))) {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp)
                        .padding(dimensionResource(R.dimen.spacing_large)),
                    verticalArrangement = Arrangement.spacedBy(
                        dimensionResource(R.dimen.spacing_medium)
                    )
                ) {
                    Text(stringResource(R.string.permissions_required))
                    PermissionList(
                        modifier = Modifier.weight(1f),
                        permissions = permissions,
                        onPermissionCallback = { refresh++ }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(
                            dimensionResource(R.dimen.spacing_medium)
                        )
                    ) {
                        Button(onClick = { pendingAction = null }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(
                            enabled = permitted(needsObb),
                            onClick = {
                                val action = pendingAction
                                pendingAction = null
                                action?.invoke()
                            }
                        ) { Text(stringResource(R.string.action_next)) }
                    }
                }
            }
        }
    }

    return { obb, action ->
        if (permitted(obb)) {
            action()
        } else {
            needsObb = obb
            pendingAction = action
        }
    }
}
