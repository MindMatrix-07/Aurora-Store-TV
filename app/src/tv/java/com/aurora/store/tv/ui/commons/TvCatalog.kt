/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.commons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.web.WebPlayClient
import com.aurora.store.util.TvAppPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
@HiltViewModel
class TvCatalogViewModel @Inject constructor(val client: WebPlayClient) : ViewModel()

@Composable
fun tvCatalogApps(apps: List<App>, fromTvStream: Boolean = false): List<App> {
    if (!TvAppPolicy.enabled(LocalContext.current)) return apps
    if (fromTvStream) {
        TvAppPolicy.rememberTvApps(apps)
        return apps
    }
    val model: TvCatalogViewModel = hiltViewModel()
    return produceState<List<App>>(emptyList(), apps, model) {
        value = emptyList()
        value = withContext(Dispatchers.IO) {
            coroutineScope {
                apps.map { app ->
                    async { if (TvAppPolicy.accepts(app, model.client)) app else null }
                }.awaitAll().filterNotNull()
            }
        }
    }.value
}
