/*
 * Modified for Aurora Store TV on 2026-12-07.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.api.TopChartType
import com.aurora.gplayapi.model.ContentType
import com.aurora.gplayapi.model.StreamCluster
import com.aurora.store.R
import com.aurora.store.data.model.ViewState
import com.aurora.store.tv.ui.commons.AppCard
import com.aurora.store.viewmodel.topchart.TopChartViewModel

/** Disabling For You switches to the upstream public chart instead of personalized streams. */
@Composable
internal fun TopChartsSection(category: ContentType, onAppClick: (String) -> Unit) {
    val viewModel: TopChartViewModel = hiltViewModel(key = "tv_chart_$category")
    val state by viewModel.state.collectAsStateWithLifecycle()
    var filterRetry by remember { mutableIntStateOf(0) }
    LaunchedEffect(category) { viewModel.getStreamCluster(category, TopChartType.TOP_SELLING_FREE) }
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp)) {
        Text(stringResource(R.string.tab_top_charts), Modifier.padding(vertical = 12.dp))
        when (val current = state) {
            is ViewState.Success<*> -> {
                val selection = com.aurora.store.tv.ui.commons.filteredCatalogApps(
                    (current.data as? StreamCluster)?.apps.orEmpty(), retry = filterRetry
                )
                val apps = selection.apps.distinctBy { it.packageName }
                if (selection.checking) {
                    Text(stringResource(R.string.device_compatible_checking))
                } else if (selection.unverified) {
                    Text(stringResource(R.string.device_compatible_unverified))
                    com.aurora.store.tv.ui.commons.Button(onClick = { filterRetry++ }) {
                        Text(stringResource(R.string.action_retry))
                    }
                } else if (apps.isEmpty()) {
                    Text(stringResource(if (selection.deviceOnly) R.string.device_compatible_empty else R.string.no_apps_available))
                }
                LazyVerticalGrid(
                    modifier = Modifier.weight(1f),
                    columns = GridCells.Adaptive(200.dp),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppCard(app, { onAppClick(app.packageName) }, Modifier.fillMaxWidth())
                    }
                }
            }
            is ViewState.Error -> TvStatus(
                stringResource(R.string.tv_load_error),
                stringResource(R.string.action_retry),
                onAction = { viewModel.getStreamCluster(category, TopChartType.TOP_SELLING_FREE) }
            )
            ViewState.Empty -> TvStatus(stringResource(R.string.no_apps_available))
            else -> CircularProgressIndicator()
        }
    }
}
