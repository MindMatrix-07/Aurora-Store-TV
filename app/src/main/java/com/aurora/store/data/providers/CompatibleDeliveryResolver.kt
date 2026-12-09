/*
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.providers

import com.aurora.gplayapi.PlayClient
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppSource
import com.aurora.gplayapi.net.HttpEngine
import com.aurora.gplayapi.session.DefaultPlaySessions
import com.aurora.store.util.DeviceCompatibilityProfile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CompatibleDeliveryResolver @Inject constructor(
    private val engine: HttpEngine,
    private val spoofProvider: SpoofProvider
) {
    companion object {
        internal fun canRetry(app: App, allowed: Boolean): Boolean = allowed &&
            app.versionCode <= 0 &&
            app.source == AppSource.GET_ITEMS &&
            app.restrictionCode == 6 &&
            app.isFree
    }

    data class Result(val app: App, val client: PlayClient)
    private var cached: Pair<String, PlayClient>? = null

    @Synchronized private fun compatibleClient(tvOnly: Boolean): PlayClient? {
        val profile =
            DeviceCompatibilityProfile.forCatalog(spoofProvider.nativeDeviceProperties, tvOnly)
                ?: return null
        val locale = spoofProvider.locale
        val languages = spoofProvider.additionalLocales
        val key =
            profile.fingerprint + locale.toLanguageTag() +
                languages.joinToString { it.toLanguageTag() }
        cached?.takeIf { it.first == key }?.let { return it.second }
        return PlayClient(engine, DefaultPlaySessions(engine, profile, locale, languages)).also {
            cached = key to it
        }
    }

    suspend fun resolve(
        packageName: String,
        client: PlayClient,
        allowCompatibility: Boolean,
        tvOnly: Boolean = false
    ): Result {
        val native = client.apps.details(packageName)
        // Only a device-compatibility refusal with missing version metadata qualifies.
        if (!canRetry(native, allowCompatibility)) {
            return Result(native, client)
        }
        val compatible = compatibleClient(tvOnly) ?: return Result(native, client)
        val retry = compatible.apps.details(packageName)
        return if (retry.packageName == packageName &&
            retry.versionCode > 0 &&
            retry.restrictionCode == 1
        ) {
            Result(retry, compatible)
        } else {
            Result(native, client)
        }
    }
}
