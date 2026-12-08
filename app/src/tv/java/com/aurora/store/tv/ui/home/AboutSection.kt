/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.aurora.extensions.browse
import com.aurora.store.BuildConfig
import com.aurora.store.R
import com.aurora.store.tv.ui.commons.Button

@Composable
internal fun AboutSection(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Button(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        }
        item {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        }
        item { Text("${BuildConfig.VERSION_NAME} · ${BuildConfig.APPLICATION_ID}") }
        item { Text(stringResource(R.string.tv_fork_notice)) }
        item { Text(stringResource(R.string.about_aurora_store_summary)) }
        item { Text("TV fork maintainer and developer: Mindmatrix-07") }
        item {
            Button(onClick = {
                context.browse("https://github.com/MindMatrix-07/Aurora-Store-TV")
            }) {
                Text("GitHub · Aurora Store TV")
            }
        }
        item { Text(stringResource(R.string.tv_license_notice)) }
        item {
            Button(onClick = { context.browse("https://www.gnu.org/licenses/gpl-3.0.html") }) {
                Text(stringResource(R.string.menu_license))
            }
        }
        item {
            Button(onClick = { context.browse("https://gitlab.com/AuroraOSS/AuroraStore") }) {
                Text(stringResource(R.string.tv_upstream_source))
            }
        }
    }
}
