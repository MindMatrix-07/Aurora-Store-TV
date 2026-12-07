/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composable.PermissionUpdateWarningDialog
import com.aurora.store.compose.composable.TrackerUpdateWarningDialog
import com.aurora.store.data.model.ExodusTracker
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

internal data class UpdateReviewTarget(val packageName: String, val permissions: List<String>)

/** Shares the upstream warning policy for individual installs and sequential bulk review. */
@Composable
internal fun rememberUpdateReview(
    getNewTrackers: suspend (String, Long) -> List<ExodusTracker>
): (List<UpdateReviewTarget>, (Set<String>) -> Unit) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trackerLookup by rememberUpdatedState(getNewTrackers)
    var busy by remember { mutableStateOf(false) }
    var permissionPrompt by remember {
        mutableStateOf<Pair<List<String>, CompletableDeferred<Boolean>>?>(null)
    }
    var trackerPrompt by remember {
        mutableStateOf<Pair<List<ExodusTracker>, CompletableDeferred<Boolean>>?>(null)
    }
    permissionPrompt?.let { (permissions, answer) ->
        PermissionUpdateWarningDialog(
            permissions = permissions,
            onConfirm = { answer.complete(true) },
            onDismiss = { answer.complete(false) }
        )
    }
    trackerPrompt?.let { (trackers, answer) ->
        TrackerUpdateWarningDialog(
            trackers = trackers,
            onConfirm = { answer.complete(true) },
            onDismiss = { answer.complete(false) }
        )
    }
    return { targets, onApproved ->
        if (!busy) {
            busy = true
            scope.launch {
                try {
                    val approved = mutableSetOf<String>()
                    for (target in targets.distinctBy { it.packageName }) {
                        if (Preferences.getBoolean(
                                context,
                                Preferences.PREFERENCE_UPDATES_WARN_PERMISSIONS,
                                false
                            ) &&
                            target.permissions.isNotEmpty()
                        ) {
                            val answer = CompletableDeferred<Boolean>()
                            permissionPrompt = target.permissions to answer
                            val allow = answer.await()
                            permissionPrompt = null
                            if (!allow) continue
                        }
                        if (Preferences.getBoolean(
                                context,
                                Preferences.PREFERENCE_UPDATES_WARN_TRACKERS,
                                false
                            )
                        ) {
                            val trackers = trackerLookup(
                                target.packageName,
                                PackageUtil.getInstalledVersionCode(context, target.packageName)
                            )
                            if (trackers.isNotEmpty()) {
                                val answer = CompletableDeferred<Boolean>()
                                trackerPrompt = trackers to answer
                                val allow = answer.await()
                                trackerPrompt = null
                                if (!allow) continue
                            }
                        }
                        approved += target.packageName
                    }
                    if (approved.isNotEmpty()) onApproved(approved)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    context.toast(R.string.tv_load_error)
                } finally {
                    permissionPrompt = null
                    trackerPrompt = null
                    busy = false
                }
            }
        }
    }
}
