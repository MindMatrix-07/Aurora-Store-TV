/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.tv.ui.commons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.aurora.gplayapi.model.App
import com.aurora.store.util.TvAppPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
@HiltViewModel
class TvCatalogViewModel @Inject constructor(
    factory: com.aurora.store.data.providers.WebCatalogClientFactory
) : ViewModel() {
    val client = factory.create(com.aurora.gplayapi.web.PlayFormFactor.TV)
}

/** Observe changes without killing the process or waiting for an unrelated recomposition. */
@Composable
fun rememberTvOnly(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(TvAppPolicy.enabled(context)) }
    DisposableEffect(context) {
        val prefs = com.aurora.store.util.Preferences.getPrefs(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener {
                _,
                key
            ->
            if (key == TvAppPolicy.KEY) enabled = TvAppPolicy.enabled(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        enabled = TvAppPolicy.enabled(context)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}

@Composable
fun tvCatalogApps(apps: List<App>, fromTvStream: Boolean = false): List<App> {
    if (!rememberTvOnly()) return apps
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
