/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.util

import android.content.Context
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.ContentType
import com.aurora.gplayapi.web.PlayFormFactor
import com.aurora.gplayapi.web.WebPlayClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object TvAppPolicy {
    const val KEY = "TV_APPS_ONLY"
    private val tvPackages = MutableStateFlow<Set<String>>(emptySet())
    val knownTvPackages = tvPackages.asStateFlow()
    private val catalogLock = Mutex()
    private var refreshAfter = 0L

    fun enabled(context: Context) = Preferences.getBoolean(context, KEY, false)

    fun formFactor(tvBuild: Boolean, tvOnly: Boolean): PlayFormFactor =
        if (tvBuild && tvOnly) PlayFormFactor.TV else PlayFormFactor.PHONE

    // Only call for results returned by a TV-form-factor stream, never phone search results.
    fun rememberTvApps(apps: List<App>) {
        val packages = apps.map { it.packageName }.filter { it.isNotBlank() }
        tvPackages.update { it + packages }
    }

    fun isKnownTvApp(app: App): Boolean = app.packageName in tvPackages.value || hasTvSurface(app)

    fun hasTvSurface(app: App): Boolean = hasTvSurface(app.deviceSurfaces)
    fun hasTvSurface(surfaces: List<com.aurora.gplayapi.model.DeviceSurface>): Boolean =
        surfaces.any {
            it.name.equals("TV", true) ||
                it.name.equals("Android TV", true) ||
                it.name.equals("Google TV", true) ||
                Regex("(?i)(?:form_factor|device)=tv(?:[&#]|$)").containsMatchIn(it.browseUrl)
        }

    /** Search/charts are phone-only APIs: intersect them with Play's TV catalog. */
    suspend fun accepts(app: App, client: WebPlayClient): Boolean {
        if (isKnownTvApp(app)) return true
        catalogLock.withLock {
            if (System.currentTimeMillis() < refreshAfter) return@withLock
            try {
                // The shared client requests TV streams while this preference is enabled.
                for (category in listOf(ContentType.APPLICATION, ContentType.GAME)) {
                    var bundle = client.streams.categoryStream(category)
                    rememberTvApps(bundle.clusters.flatMap { it.apps })
                    repeat(2) {
                        val next = bundle.next ?: return@repeat
                        bundle = client.streams.next(next)
                        rememberTvApps(bundle.clusters.flatMap { it.apps })
                    }
                }
                refreshAfter = System.currentTimeMillis() + 10 * 60_000L
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Retain positive evidence, but retry transient failures; never cache false per app.
                refreshAfter = System.currentTimeMillis() + 10_000L
            }
        }
        return isKnownTvApp(app)
    }
}
