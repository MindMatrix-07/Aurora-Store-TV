/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.util
import android.content.Context
import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.model.App
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
object TvAppPolicy {
    const val KEY = "TV_APPS_ONLY"
    private val known = ConcurrentHashMap<String, Boolean>()
    private val requests = Semaphore(4)
    fun enabled(context: Context) = Preferences.getBoolean(context, KEY, false)
    fun hasTvSurface(app: App): Boolean = hasTvSurface(app.deviceSurfaces)
    fun hasTvSurface(surfaces: List<com.aurora.gplayapi.model.DeviceSurface>): Boolean =
        surfaces.any {
            it.name.equals("TV", true) ||
                it.name.equals("Android TV", true) ||
                it.name.equals("Google TV", true) ||
                Regex("(?i)(?:form_factor|device)=tv(?:[&#]|$)").containsMatchIn(it.browseUrl)
        }
    suspend fun accepts(app: App, client: PlayClient): Boolean {
        if (hasTvSurface(app)) return true
        known[app.packageName]?.let { return it }
        return requests.withPermit {
            known[app.packageName] ?: try {
                hasTvSurface(client.apps.details(app.packageName)).also {
                    known[app.packageName] =
                        it
                }
            } catch (
                cancelled: CancellationException
            ) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
        }
    }
}
