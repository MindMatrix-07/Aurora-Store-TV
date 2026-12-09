/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.compose.composable.tvFocusOutline
import com.aurora.store.compose.navigation.Destination

/** Uses upstream settings and its real installer, language, network and update controllers. */
@Composable
fun SettingsScreen(
    onNavigateTo: (Destination) -> Unit,
    onAccounts: () -> Unit,
    onAbout: () -> Unit,
    onDownloads: () -> Unit
) {
    com.aurora.store.compose.ui.preferences.SettingsScreen(onNavigateTo = onNavigateTo) {
        item {
            ListItem(
                modifier = Modifier.tvFocusOutline().clickable { onNavigateTo(Destination.Spoof) },
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_spoof),
                        null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                headlineContent = { Text(stringResource(R.string.title_spoof_manager)) },
                supportingContent = { Text(stringResource(R.string.tv_spoof_summary)) }
            )
        }
        item {
            ListItem(
                modifier = Modifier.tvFocusOutline().clickable(onClick = onDownloads),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_download_manager),
                        null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                headlineContent = { Text(stringResource(R.string.action_filter_downloads)) }
            )
        }
        item {
            ListItem(
                modifier = Modifier.tvFocusOutline().clickable(onClick = onAccounts),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_account),
                        null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                headlineContent = { Text(stringResource(R.string.tv_settings_accounts)) }
            )
        }
        item {
            ListItem(
                modifier = Modifier.tvFocusOutline().clickable(onClick = onAbout),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.ic_menu_about),
                        null,
                        modifier = Modifier.size(24.dp)
                    )
                },
                headlineContent = { Text(stringResource(R.string.tv_settings_about)) }
            )
        }
    }
}
