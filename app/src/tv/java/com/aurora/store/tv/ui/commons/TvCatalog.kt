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
import com.aurora.store.data.providers.DeviceCompatibilityFilter
import com.aurora.store.data.providers.DeviceCompatibilityFilter.Verdict
import com.aurora.store.data.providers.WebCatalogClientFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
@HiltViewModel
class TvCatalogViewModel @Inject constructor(
    factory: WebCatalogClientFactory,
    val compatibility: DeviceCompatibilityFilter
) : ViewModel() {
    val client = factory.create(com.aurora.gplayapi.web.PlayFormFactor.TV)
}

/** Observe changes without killing the process or waiting for an unrelated recomposition. */
@Composable
private fun rememberBooleanPreference(key: String): Boolean {
    val context = LocalContext.current
    var enabled by remember(context, key) {
        mutableStateOf(com.aurora.store.util.Preferences.getBoolean(context, key, false))
    }
    DisposableEffect(context, key) {
        val prefs = com.aurora.store.util.Preferences.getPrefs(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key) enabled = prefs.getBoolean(key, false)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        enabled = prefs.getBoolean(key, false)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}

@Composable
fun rememberTvOnly(): Boolean = rememberBooleanPreference(TvAppPolicy.KEY)

@Composable
fun rememberDeviceCompatibleOnly(): Boolean = rememberBooleanPreference(
    DeviceCompatibilityFilter.KEY
)

data class CatalogApps(
    val apps: List<App>,
    val checking: Boolean = false,
    val unverified: Boolean = false,
    val deviceOnly: Boolean = false
)

/** Emit approved batches in order, so loading more results never reorders existing cards. */
@Composable
fun filteredCatalogApps(
    apps: List<App>,
    fromTvStream: Boolean = false,
    retry: Int = 0
): CatalogApps {
    val tvOnly = rememberTvOnly()
    val deviceOnly = rememberDeviceCompatibleOnly()
    if (tvOnly && fromTvStream) TvAppPolicy.rememberTvApps(apps)
    if (!deviceOnly && (!tvOnly || fromTvStream)) return CatalogApps(apps)
    val model: TvCatalogViewModel = hiltViewModel()
    return produceState(
        CatalogApps(emptyList(), checking = apps.isNotEmpty(), deviceOnly = deviceOnly),
        apps, tvOnly, deviceOnly, fromTvStream, model, retry
    ) {
        val unique = apps.distinctBy { it.packageName }
        val packages = unique.map { it.packageName }.toSet()
        val accepted = value.apps.filter { it.packageName in packages }
            .associateBy { it.packageName }.toMutableMap()
        val verified = mutableSetOf<String>()
        var unknown = false
        val batches = unique.chunked(4)
        value = CatalogApps(value.apps.filter { it.packageName in packages }, checking = batches.isNotEmpty(), deviceOnly = deviceOnly)
        for ((index, batch) in batches.withIndex()) {
            val results = withContext(Dispatchers.IO) {
                coroutineScope {
                    batch.map { app ->
                        async {
                            val verdict = when {
                                tvOnly && !fromTvStream && !TvAppPolicy.accepts(app, model.client) ->
                                    Verdict.UNAVAILABLE
                                deviceOnly -> model.compatibility.assess(app, tvOnly)
                                else -> Verdict.AVAILABLE
                            }
                            app to verdict
                        }
                    }.awaitAll()
                }
            }
            for ((app, verdict) in results) {
                if (verdict == Verdict.AVAILABLE) {
                    accepted[app.packageName] = app
                    verified += app.packageName
                } else accepted.remove(app.packageName)
            }
            unknown = unknown || results.any {
                it.second == Verdict.UNVERIFIED
            }
            val unavailableConnection = results.all {
                it.second == Verdict.UNVERIFIED
            }
            if (unavailableConnection) accepted.keys.retainAll(verified)
            value = CatalogApps(
                unique.mapNotNull { accepted[it.packageName] },
                index < batches.lastIndex && !unavailableConnection, unknown, deviceOnly
            )
            if (unavailableConnection) break
        }
    }.value
}
